package ai.antigem.ui.webstudio

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder

/** Viewport presets for the studio preview: CSS width + matching user agent. */
enum class StudioViewport(val label: String, val cssWidth: Int, val userAgent: String) {
    MOBILE(
        "Mobile", 390,
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    ),
    TABLET(
        "Tablet", 768,
        "Mozilla/5.0 (Linux; Android 14; Pixel Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    ),
    DESKTOP(
        "Desktop", 1280,
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    )
}

data class StudioJsError(val id: Long, val message: String, val source: String, val line: Int, val stack: String)
data class StudioFileDiff(val path: String, val diff: String)
data class StudioServerStatus(val running: Boolean = false, val port: Int = 8080, val root: String = "", val error: String? = null)

/** Snapshot state of the in-app WebDevStudio overlay (hosted in MainActivity's root Box, never a new Activity). */
object WebDevStudioState {
    var visible by mutableStateOf(false)
        private set
    var floating by mutableStateOf(false)
    var ratio by mutableStateOf(0.5f)
    var url by mutableStateOf("http://localhost:8080")
    var viewport by mutableStateOf(StudioViewport.MOBILE)
    var serverRoot by mutableStateOf("")
    var diffOpen by mutableStateOf(false)
    val errors = mutableStateListOf<StudioJsError>()
    var errorCount by mutableStateOf(0)
    var toast by mutableStateOf<String?>(null)

    /** Dedicated studio session key inside the shared BrowserSessionManager (kept alive across show/hide). */
    val studioTab: ai.antigem.ui.browser.BrowserTabSession by lazy {
        ai.antigem.ui.browser.BrowserTabSession(id = "anime_studio_tab", initialUrl = url, initialTitle = "WebDevStudio")
    }
    private var nextErrorId = 1L

    fun toggle() { visible = !visible }
    fun show() { visible = true }
    fun hide() { visible = false }

    fun addError(message: String, source: String, line: Int, stack: String) {
        if (message.isBlank()) return
        errors.add(0, StudioJsError(nextErrorId++, message.take(600), source.take(300), line, stack.take(1000)))
        while (errors.size > 40) errors.removeAt(errors.size - 1)
        errorCount = errors.size
    }

    fun clearErrors() {
        errors.clear()
        errorCount = 0
    }
}

/**
 * JS bridge: page errors (window.onerror / unhandledrejection / console.error) call [reportError]. Only pages on
 * localhost/127.0.0.1 (or file/home screens) are accepted, so a remote page can't feed the studio console.
 */
class StudioJsBridge(private val webView: WebView) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun reportError(message: String?, source: String?, line: Int, stack: String?) {
        val msg = message.orEmpty().trim()
        if (msg.isEmpty()) return
        main.post {
            val u = runCatching { webView.url }.getOrNull().orEmpty()
            val local = u.isBlank() || u.startsWith("http://localhost") || u.startsWith("http://127.0.0.1") ||
                u.startsWith("http://10.0.2.2") || u.startsWith("file://")
            if (local) WebDevStudioState.addError(msg, source.orEmpty(), line, stack.orEmpty())
        }
    }
}

/** The error/console hook injected once per page (idempotent via `__animeStudioHooked`). */
object StudioJs {
    const val HOOKS = """
(function() {
  if (window.__animeStudioHooked) return;
  window.__animeStudioHooked = true;
  function send(msg, src, line, stack) {
    try {
      if (window.AnimeStudioBridge) window.AnimeStudioBridge.reportError(String(msg || ''), String(src || location.href), line || 0, String(stack || ''));
    } catch (e) {}
  }
  window.addEventListener('error', function(e) {
    if (e) send(e.message || (e.error && e.error.message) || 'Script error', e.filename, e.lineno, e.error && e.error.stack);
  }, true);
  window.addEventListener('unhandledrejection', function(e) {
    var r = e && e.reason;
    send((r && (r.message || r)) || 'Unhandled promise rejection', location.href, 0, r && r.stack);
  });
  var orig = console.error;
  console.error = function() {
    try {
      var parts = [];
      for (var i = 0; i < arguments.length; i++) {
        var a = arguments[i];
        parts.push(a instanceof Error ? a.message : (typeof a === 'object' ? JSON.stringify(a) : String(a)));
      }
      send(parts.join(' '), location.href, 0, '');
    } catch (e) {}
    return orig.apply(console, arguments);
  };
})();
"""
}

/**
 * One-tap local dev server for the studio preview: a tiny static HTTP server bound to 127.0.0.1 that picks the next
 * free port when the requested one is busy and serves the chosen project folder (no network access, no extra deps).
 * It keeps a text snapshot of the folder at start so the Visual Diff Viewer can show what the AI changed.
 */
object StudioDevServer {
    private val _status = MutableStateFlow(StudioServerStatus())
    val status: StateFlow<StudioServerStatus> = _status.asStateFlow()

    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var worker: Thread? = null
    @Volatile private var baseline: Map<String, String> = emptyMap()

    fun start(rootPath: String, requestedPort: Int): Int {
        stop()
        val requested = requestedPort.coerceIn(1024, 65535)
        val rawDir = File(rootPath.trim().ifEmpty { "/" }).let { if (it.isFile) it.parentFile ?: it else it }
        if (!rawDir.isDirectory) {
            _status.value = StudioServerStatus(false, requested, rawDir.absolutePath, "folder not found")
            return -1
        }
        val dir = rawDir.canonicalFile
        var bound: ServerSocket? = null
        var port = requested
        var p = requested
        while (p <= 65535 && p <= requested + 30) {
            try {
                bound = ServerSocket(p, 16, InetAddress.getByName("127.0.0.1"))
                port = p
                break
            } catch (_: Throwable) {
                p++
            }
        }
        val socket = bound
        if (socket == null) {
            _status.value = StudioServerStatus(false, requested, dir.absolutePath, "no free port")
            return -1
        }
        baseline = snapshot(dir)
        serverSocket = socket
        _status.value = StudioServerStatus(true, port, dir.absolutePath, null)
        worker = Thread {
            while (!socket.isClosed) {
                val client = try { socket.accept() } catch (_: Throwable) { break }
                try {
                    handle(client, dir)
                } catch (_: Throwable) {
                } finally {
                    runCatching { client.close() }
                }
            }
        }.apply {
            isDaemon = true
            name = "anime-dev-server"
            start()
        }
        return port
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        worker?.interrupt()
        worker = null
        val old = _status.value
        if (old.running) _status.value = old.copy(running = false)
    }

    fun currentRoot(): String = _status.value.root

    private fun handle(client: Socket, dir: File) {
        runCatching { client.soTimeout = 3000 }
        val reader = client.getInputStream().bufferedReader(Charsets.UTF_8)
        val request = reader.readLine() ?: return
        val parts = request.split(' ')
        val method = parts.getOrNull(0) ?: "GET"
        val rawPath = parts.getOrNull(1) ?: "/"
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isEmpty()) break
        }
        val decoded = runCatching { URLDecoder.decode(rawPath.substringBefore('?'), "UTF-8") }.getOrDefault("/")
        val root = dir.canonicalFile
        var target = File(dir, decoded.trimStart('/')).canonicalFile
        if (target.isDirectory) target = File(target, "index.html")
        val out = client.getOutputStream()
        if (!target.path.startsWith(root.path + File.separator) && target.path != root.path || !target.isFile || !target.canRead()) {
            val indexPath = File(dir, "index.html").canonicalFile
            if (indexPath.isFile && !decoded.substringAfterLast('/').contains('.')) {
                serve(out, indexPath, method)
                return
            }
            val body = ("<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'>" +
                "<title>WebDevStudio</title><body style='font-family:monospace;background:#101216;color:#f2f4f8;padding:24px'>" +
                "<h2>WebDevStudio local server</h2><p>No file at <code>$decoded</code>. Add <code>index.html</code> to the server folder.</p>").toByteArray()
            write(out, 404, "Not Found", "text/html; charset=utf-8", body, method)
            return
        }
        val bytes = target.readBytes()
        write(out, 200, "OK", contentType(target), bytes, method)
    }

    private fun serve(out: java.io.OutputStream, file: File, method: String) {
        val bytes = file.readBytes()
        write(out, 200, "OK", contentType(file), bytes, method)
    }

    private fun contentType(file: File): String = when (file.extension.lowercase()) {
        "html", "htm" -> "text/html; charset=utf-8"
        "css" -> "text/css; charset=utf-8"
        "js", "mjs" -> "application/javascript; charset=utf-8"
        "json" -> "application/json; charset=utf-8"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "ico" -> "image/x-icon"
        "woff2" -> "font/woff2"
        "woff" -> "font/woff"
        "wasm" -> "application/wasm"
        "txt" -> "text/plain; charset=utf-8"
        else -> "application/octet-stream"
    }

    private fun write(out: java.io.OutputStream, code: Int, reason: String, type: String, body: ByteArray, method: String) {
        val head = "HTTP/1.1 $code $reason\r\nContent-Type: $type\r\nContent-Length: ${body.size}\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n"
        out.write(head.toByteArray())
        if (method != "HEAD") out.write(body)
        out.flush()
    }

    // ------------------------------------------------------------------ visual diff baseline

    private const val MAX_SNAPSHOT_FILES = 120
    private const val MAX_SNAPSHOT_BYTES = 256 * 1024L

    private fun snapshot(dir: File): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        try {
            dir.walkTopDown()
                .onEnter { it.name != "node_modules" && it.name != ".git" && !it.name.startsWith(".") }
                .filter { it.isFile && it.length() <= MAX_SNAPSHOT_BYTES && isText(it) }
                .take(MAX_SNAPSHOT_FILES)
                .forEach { f ->
                    runCatching { out[f.relativeTo(dir).path] = f.readText() }
                }
        } catch (_: Throwable) {
        }
        return out
    }

    private fun isText(f: File): Boolean = f.extension.lowercase() in setOf(
        "html", "htm", "css", "scss", "js", "mjs", "cjs", "ts", "tsx", "jsx", "json", "md", "txt", "svg", "xml", "yml", "yaml", "vue", "svelte"
    )

    /** Text files changed since the server started, as simple unified diffs for the visual viewer. Runs off the main thread. */
    fun diffsSinceStart(): List<StudioFileDiff> {
        val root = _status.value.root.let { if (it.isBlank()) return emptyList() else File(it) }
        if (!root.isDirectory) return emptyList()
        val old = baseline
        val now = snapshot(root)
        val keys = (old.keys + now.keys).sorted()
        val out = ArrayList<StudioFileDiff>()
        for (key in keys) {
            val a = old[key]
            val b = now[key]
            if (a == b) continue
            out += StudioFileDiff(key, unifiedDiff(key, a, b))
        }
        return out
    }

    /** Basic LCS diff (bounded so a huge generated file never stalls the UI thread; call on Dispatchers.IO). */
    private fun unifiedDiff(path: String, oldText: String?, newText: String?): String {
        val a = oldText?.lines()?.take(600) ?: emptyList()
        val b = newText?.lines()?.take(600) ?: emptyList()
        val n = a.size
        val m = b.size
        val sb = StringBuilder()
        sb.append("--- a/$path\n+++ b/$path\n")
        sb.append("@@ -1,${n} +1,${m} @@\n")
        if (n * m > 360_000) {
            // too big to align line by line: mark the whole file as rewritten
            a.forEach { sb.append('-').append(it).append('\n') }
            b.forEach { sb.append('+').append(it).append('\n') }
            return sb.toString()
        }
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                a[i] == b[j] -> { sb.append(' ').append(a[i]).append('\n'); i++; j++ }
                dp[i + 1][j] >= dp[i][j + 1] -> { sb.append('-').append(a[i]).append('\n'); i++ }
                else -> { sb.append('+').append(b[j]).append('\n'); j++ }
            }
        }
        while (i < n) { sb.append('-').append(a[i]).append('\n'); i++ }
        while (j < m) { sb.append('+').append(b[j]).append('\n'); j++ }
        return sb.toString()
    }
}
