package ai.antigem.data.webdev

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLEncoder
import java.util.Locale

/**
 * Tiny static HTTP server for WebDevStudio, bound to `127.0.0.1` on an OS-assigned port (`0`).
 *
 * - Serves either a single `.html` file (its parent folder is the asset root) or a whole project folder.
 * - Uses a dynamic port, so it can never collide with the app's isolated dev-server ports 1438/1439/8968.
 * - Every request sends `Cache-Control: no-store`, so a hard reload in the WebView always fetches fresh files.
 * - Path traversal is rejected after canonical resolution: the target must stay inside the canonical root.
 * - Pure JDK sockets: no extra dependency, no network interface other than loopback.
 */
class LocalStaticServer {

    data class Session(
        val rootDir: File,
        val entryRelativePath: String?,
        val port: Int,
        val baseUrl: String,
        val singleFile: Boolean
    )

    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var worker: Thread? = null
    @Volatile private var rootDir: File? = null
    @Volatile private var entryRelative: String? = null
    @Volatile private var singleFileMode = false

    @Volatile var session: Session? = null
        private set

    val isRunning: Boolean
        get() = serverSocket?.let { !it.isClosed } == true

    /** Starts serving [target] (file or directory). Stops any previous session first. Null on failure. */
    @Synchronized
    fun start(target: File): Session? {
        stop()
        val canonical = runCatching { target.canonicalFile }.getOrNull() ?: return null
        if (!canonical.exists()) return null
        val single = canonical.isFile
        val root = if (single) canonical.parentFile ?: return null else canonical
        if (!root.isDirectory) return null
        val entry = if (single) canonical.name else pickEntry(root)
        val socket = runCatching {
            ServerSocket(0, 24, InetAddress.getByName("127.0.0.1"))
        }.getOrNull() ?: return null
        val port = socket.localPort
        rootDir = root
        entryRelative = entry
        singleFileMode = single
        serverSocket = socket
        val newSession = Session(
            rootDir = root,
            entryRelativePath = entry,
            port = port,
            baseUrl = "http://127.0.0.1:$port/",
            singleFile = single
        )
        session = newSession
        worker = Thread({ acceptLoop(socket) }, "anigem-webdev-http").apply {
            isDaemon = true
            start()
        }
        return newSession
    }

    @Synchronized
    fun stop() {
        val socket = serverSocket
        serverSocket = null
        runCatching { socket?.close() }
        runCatching { worker?.interrupt() }
        worker = null
        session = null
    }

    private fun pickEntry(root: File): String? {
        if (File(root, "index.html").isFile) return "index.html"
        return root.listFiles()
            ?.filter { it.isFile && it.extension.lowercase(Locale.ROOT) in setOf("html", "htm") }
            ?.sortedBy { it.name.lowercase(Locale.ROOT) }
            ?.firstOrNull()
            ?.name
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (!socket.isClosed) {
            val client = try {
                socket.accept()
            } catch (_: Throwable) {
                break
            }
            try {
                handleClient(client)
            } catch (_: Throwable) {
                // One bad request must never take the server down.
            } finally {
                runCatching { client.close() }
            }
        }
    }

    private fun handleClient(client: Socket) {
        runCatching { client.soTimeout = 5000 }
        val input = client.getInputStream()
        val output = client.getOutputStream()
        val requestLine = readLine(input, 8192) ?: return
        // Drain headers (bounded) so the client sees a clean response.
        var headerCount = 0
        while (headerCount < 100) {
            val line = readLine(input, 8192) ?: break
            if (line.isEmpty()) break
            headerCount++
        }
        val parts = requestLine.split(' ')
        if (parts.size < 2) {
            writeSimple(output, 400, "Bad Request", "text/plain; charset=utf-8", "Bad Request", "GET")
            return
        }
        val method = parts[0].uppercase(Locale.ROOT)
        if (method != "GET" && method != "HEAD") {
            writeSimple(output, 405, "Method Not Allowed", "text/plain; charset=utf-8", "Method Not Allowed", method)
            return
        }
        val rawTarget = parts[1].substringBefore('?').substringBefore('#')
        val decoded = decodePath(rawTarget)
        if (decoded == null || decoded.indexOf('\u0000') >= 0) {
            writeSimple(output, 400, "Bad Request", "text/plain; charset=utf-8", "Bad Request", method)
            return
        }
        val root = rootDir
        if (root == null) {
            writeSimple(output, 503, "Service Unavailable", "text/plain; charset=utf-8", "Server not ready", method)
            return
        }
        val rootCanonical = runCatching { root.canonicalPath }.getOrNull()
        if (rootCanonical.isNullOrBlank()) {
            writeSimple(output, 500, "Internal Server Error", "text/plain; charset=utf-8", "Invalid root", method)
            return
        }
        val relative = decoded.trimStart('/')
        val targetRelative = when {
            relative.isEmpty() -> entryRelative ?: ""
            else -> relative
        }
        if (targetRelative.isEmpty()) {
            serveListingOr404(output, root, rootCanonical, "", method)
            return
        }
        val candidate = runCatching { File(root, targetRelative).canonicalFile }.getOrNull()
        if (candidate == null) {
            writeSimple(output, 400, "Bad Request", "text/plain; charset=utf-8", "Bad path", method)
            return
        }
        if (!isInsideRoot(rootCanonical, candidate.path)) {
            writeSimple(output, 403, "Forbidden", "text/plain; charset=utf-8", "Forbidden", method)
            return
        }
        if (candidate.isDirectory) {
            val index = File(candidate, "index.html")
            if (index.isFile) {
                serveFile(output, index, method)
            } else {
                val relDir = candidate.relativeTo(root).path.replace(File.separatorChar, '/')
                serveListingOr404(output, root, rootCanonical, relDir, method)
            }
            return
        }
        if (!candidate.isFile) {
            writeSimple(output, 404, "Not Found", "text/plain; charset=utf-8", "Not Found", method)
            return
        }
        serveFile(output, candidate, method)
    }

    private fun serveListingOr404(
        output: OutputStream,
        root: File,
        rootCanonical: String,
        relDir: String,
        method: String
    ) {
        if (singleFileMode) {
            writeSimple(output, 404, "Not Found", "text/plain; charset=utf-8", "Not Found", method)
            return
        }
        val dir = if (relDir.isEmpty()) root else File(root, relDir)
        if (!dir.isDirectory) {
            writeSimple(output, 404, "Not Found", "text/plain; charset=utf-8", "Not Found", method)
            return
        }
        val path = runCatching { dir.canonicalPath }.getOrNull()
        if (path == null || !isInsideRoot(rootCanonical, path)) {
            writeSimple(output, 403, "Forbidden", "text/plain; charset=utf-8", "Forbidden", method)
            return
        }
        val children = dir.listFiles()?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) }).orEmpty()
        val prefix = if (relDir.isEmpty()) "" else relDir.trim('/') + "/"
        val html = buildString {
            append("<!doctype html><html lang=\"vi\"><head><meta charset=\"utf-8\">")
            append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
            append("<title>WebDevStudio · /").append(escapeHtml(prefix)).append("</title>")
            append("<style>body{font:14px/1.5 ui-monospace,monospace;background:#12101e;color:#eceaf6;padding:20px}")
            append("a{color:#e6b86a;text-decoration:none}a:hover{text-decoration:underline}li{margin:6px 0}")
            append("</style></head><body><h3>/").append(escapeHtml(prefix)).append("</h3><ul>")
            if (prefix.isNotEmpty()) {
                val parent = prefix.trimEnd('/').substringBeforeLast('/', "")
                val href = if (parent.isEmpty()) "/" else "/" + encodeSegment(parent) + "/"
                append("<li><a href=\"").append(href).append("\">../</a></li>")
            }
            children.forEach { child ->
                val name = child.name + if (child.isDirectory) "/" else ""
                val href = "/" + prefix.split('/').filter { it.isNotEmpty() }.joinToString("/") { encodeSegment(it) }
                    .let { if (it.isEmpty()) "" else "$it/" } + encodeSegment(child.name) + if (child.isDirectory) "/" else ""
                append("<li><a href=\"").append(href).append("\">").append(escapeHtml(name)).append("</a></li>")
            }
            append("</ul></body></html>")
        }.toByteArray(Charsets.UTF_8)
        writeBytes(output, 200, "OK", "text/html; charset=utf-8", html, method)
    }

    private fun serveFile(output: OutputStream, file: File, method: String) {
        if (!file.isFile || !file.canRead()) {
            writeSimple(output, 404, "Not Found", "text/plain; charset=utf-8", "Not Found", method)
            return
        }
        val length = file.length().coerceAtLeast(0L)
        val mime = mimeTypeFor(file.extension.lowercase(Locale.ROOT))
        val head = responseHead(200, "OK", mime, length)
        output.write(head.toByteArray(Charsets.US_ASCII))
        if (method != "HEAD") {
            runCatching {
                file.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                    }
                }
            }
        }
        runCatching { output.flush() }
    }

    private fun writeSimple(output: OutputStream, code: Int, reason: String, mime: String, text: String, method: String) {
        writeBytes(output, code, reason, mime, text.toByteArray(Charsets.UTF_8), method)
    }

    private fun writeBytes(output: OutputStream, code: Int, reason: String, mime: String, body: ByteArray, method: String) {
        val head = responseHead(code, reason, mime, body.size.toLong())
        output.write(head.toByteArray(Charsets.US_ASCII))
        if (method != "HEAD") output.write(body)
        runCatching { output.flush() }
    }

    private fun responseHead(code: Int, reason: String, mime: String, length: Long): String = buildString {
        append("HTTP/1.1 ").append(code).append(' ').append(reason).append("\r\n")
        append("Content-Type: ").append(mime).append("\r\n")
        append("Content-Length: ").append(length).append("\r\n")
        append("Cache-Control: no-store, no-cache, must-revalidate\r\n")
        append("Pragma: no-cache\r\n")
        append("Expires: 0\r\n")
        append("X-Content-Type-Options: nosniff\r\n")
        append("Connection: close\r\n")
        append("\r\n")
    }

    private fun readLine(input: InputStream, max: Int): String? {
        val out = StringBuilder()
        var count = 0
        while (count < max) {
            val b = input.read()
            if (b < 0) return if (out.isEmpty()) null else out.toString()
            count++
            if (b == '\n'.code) break
            if (b != '\r'.code) out.append(b.toChar())
        }
        return out.toString()
    }

    private fun decodePath(raw: String): String? {
        val bytes = java.io.ByteArrayOutputStream(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '%') {
                if (i + 2 >= raw.length) return null
                val hex = raw.substring(i + 1, i + 3)
                val value = hex.toIntOrNull(16) ?: return null
                bytes.write(value)
                i += 3
            } else {
                val chunk = c.toString().toByteArray(Charsets.UTF_8)
                bytes.write(chunk, 0, chunk.size)
                i++
            }
        }
        return runCatching { String(bytes.toByteArray(), Charsets.UTF_8) }.getOrNull()
    }

    private fun encodeSegment(segment: String): String = runCatching {
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
    }.getOrDefault(segment)

    private fun escapeHtml(text: String): String = buildString(text.length) {
        for (ch in text) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    companion object {
        /** Root containment check: the canonical target must equal or live under the canonical root. */
        fun isInsideRoot(rootCanonicalPath: String, targetCanonicalPath: String): Boolean =
            targetCanonicalPath == rootCanonicalPath ||
                targetCanonicalPath.startsWith(rootCanonicalPath + File.separator)

        fun mimeTypeFor(extension: String): String = when (extension.lowercase(Locale.ROOT)) {
            "html", "htm" -> "text/html; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "js", "mjs", "cjs" -> "text/javascript; charset=utf-8"
            "json", "map" -> "application/json; charset=utf-8"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "svg" -> "image/svg+xml"
            "webp" -> "image/webp"
            "avif" -> "image/avif"
            "ico" -> "image/x-icon"
            "bmp" -> "image/bmp"
            "woff2" -> "font/woff2"
            "woff" -> "font/woff"
            "ttf" -> "font/ttf"
            "otf" -> "font/otf"
            "eot" -> "application/vnd.ms-fontobject"
            "glb" -> "model/gltf-binary"
            "gltf" -> "model/gltf+json"
            "wasm" -> "application/wasm"
            "txt" -> "text/plain; charset=utf-8"
            "md" -> "text/markdown; charset=utf-8"
            "xml" -> "application/xml; charset=utf-8"
            "csv" -> "text/csv; charset=utf-8"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            else -> "application/octet-stream"
        }
    }
}
