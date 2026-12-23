package ai.antigem.data.webdev

import ai.antigem.anime.contract.ViewportPreset
import ai.antigem.anime.contract.WebDevActions
import ai.antigem.anime.contract.WebDevSourceFile
import ai.antigem.anime.contract.WebDevStateProvider
import ai.antigem.anime.contract.WebDevTab
import ai.antigem.anime.contract.WebDevUiState
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Real WebDevStudio core: static server + error collector + WebView wiring, implementing the designer contracts
 * [WebDevStateProvider] and [WebDevActions]. UI pickers/callbacks can be plugged in by the host composable.
 *
 * All file/server IO happens on [Dispatchers.IO]; [uiState] and [collectedErrors] are StateFlows safe to collect
 * from Compose. Nothing here touches the isolated 1438/1439/8968 ports (server binds port 0 on 127.0.0.1).
 */
class WebDevStudioController(private val context: Context) : WebDevStateProvider, WebDevActions {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val server = LocalStaticServer()
    val errorCollector = WebDevErrorCollector()

    private val _uiState = MutableStateFlow(WebDevUiState())
    override val uiState: StateFlow<WebDevUiState> = _uiState.asStateFlow()

    val collectedErrors = errorCollector.errors
    val serverSession: LocalStaticServer.Session? get() = server.session

    /** Optional hooks for the host composable's SAF pickers and clipboard. */
    var onRequestPickHtml: (() -> Unit)? = null
    var onRequestPickFolder: (() -> Unit)? = null
    var onReportCopied: ((String) -> Unit)? = null

    @Volatile private var activeWebView: WebView? = null

    // ------------------------------------------------------------------ opening targets

    fun openHtmlFile(file: File) {
        openTarget(file, expectDirectory = false)
    }

    fun openProjectFolder(folder: File) {
        openTarget(folder, expectDirectory = true)
    }

    /** Copies a picked `content://...html` into cache and serves it from the local loopback server. */
    fun openHtmlUri(uri: Uri) {
        scope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val copied = runCatching {
                val resolver = appContext.contentResolver
                val name = (uri.lastPathSegment ?: "index.html").substringAfterLast('/').substringAfterLast(':')
                    .ifBlank { "index.html" }
                val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
                    .let { if (it.endsWith(".html", ignoreCase = true) || it.endsWith(".htm", ignoreCase = true)) it else "$it.html" }
                val dir = File(appContext.cacheDir, "webdev_single").apply { mkdirs() }
                val target = File(dir, "${UUID.randomUUID().toString().take(6)}_$safeName")
                resolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { out ->
                        val buffer = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_SINGLE_HTML_BYTES) {
                                target.delete()
                                return@runCatching null
                            }
                            out.write(buffer, 0, read)
                        }
                    }
                } ?: return@runCatching null
                target
            }.getOrNull()
            if (copied == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            openTarget(copied, expectDirectory = false, displayName = copied.name.substringAfter('_'))
        }
    }

    private fun openTarget(target: File, expectDirectory: Boolean, displayName: String? = null) {
        if (expectDirectory && !target.isDirectory) return
        if (!expectDirectory && !target.isFile) return
        scope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val session = withContext(Dispatchers.IO) { server.start(target) }
            if (session == null) {
                _uiState.update { it.copy(isLoading = false, isServerRunning = false) }
                return@launch
            }
            val sources = withContext(Dispatchers.IO) { loadSourceFiles(target) }
            errorCollector.clear()
            val newUrl = session.baseUrl
            _uiState.update {
                it.copy(
                    targetName = displayName ?: target.name,
                    targetIsDirectory = target.isDirectory,
                    activeUrl = newUrl,
                    isServerRunning = true,
                    activeTab = WebDevTab.PREVIEW,
                    errors = emptyList(),
                    sourceFiles = sources,
                    selectedSourcePath = sources.firstOrNull()?.relativePath,
                    isLoading = false
                )
            }
            val webView = activeWebView
            if (webView != null) {
                runCatching { webView.stopLoading() }
                runCatching { webView.clearCache(true) }
                runCatching { webView.loadUrl(newUrl) }
            }
        }
    }

    private fun loadSourceFiles(target: File): List<WebDevSourceFile> {
        if (target.isFile) {
            val text = readTextBounded(target) ?: return emptyList()
            return listOf(
                WebDevSourceFile(
                    relativePath = target.name,
                    content = text,
                    language = languageFor(target.extension)
                )
            )
        }
        val out = ArrayList<WebDevSourceFile>()
        val root = runCatching { target.canonicalFile }.getOrNull() ?: return emptyList()
        val files = runCatching {
            root.walkTopDown()
                .onEnter { it.name != "node_modules" && it.name != ".git" && !it.name.startsWith(".") }
                .filter { it.isFile && it.length() in 1..MAX_SOURCE_FILE_BYTES && isSourceExtension(it.extension) }
                .take(MAX_SOURCE_FILES)
                .toList()
        }.getOrDefault(emptyList())
        for (file in files.sortedBy { it.relativeTo(root).path.lowercase(Locale.ROOT) }) {
            val text = readTextBounded(file) ?: continue
            val relative = runCatching { file.relativeTo(root).path.replace(File.separatorChar, '/') }.getOrDefault(file.name)
            out += WebDevSourceFile(
                relativePath = relative,
                content = text,
                language = languageFor(file.extension)
            )
        }
        return out
    }

    private fun readTextBounded(file: File): String? {
        if (!file.isFile || file.length() > MAX_SOURCE_FILE_BYTES) return null
        return runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }

    private fun isSourceExtension(ext: String): Boolean =
        ext.lowercase(Locale.ROOT) in SOURCE_EXTENSIONS

    private fun languageFor(ext: String): String = when (ext.lowercase(Locale.ROOT)) {
        "html", "htm" -> "html"
        "css", "scss" -> "css"
        "js", "mjs", "cjs" -> "javascript"
        "ts", "tsx" -> "typescript"
        "jsx" -> "jsx"
        "json", "map" -> "json"
        "svg" -> "xml"
        "xml" -> "xml"
        "md" -> "markdown"
        "kt" -> "kotlin"
        "java" -> "java"
        "py" -> "python"
        else -> "text"
    }

    // ------------------------------------------------------------------ WebView bridge

    /**
     * Registers the JS bridge, enables DOM storage/JS and injects the collector + optional Eruda after each load.
     * Call from the host's AndroidView factory; call [detachWebView] when the view is disposed.
     */
    fun attachWebView(webView: WebView) {
        activeWebView = webView
        runCatching {
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE
            webView.settings.useWideViewPort = true
            webView.settings.loadWithOverviewMode = true
        }
        val bridge = WebDevJsBridge { kind, message, source, line, column, stack, count ->
            errorCollector.record(
                message = message,
                source = source,
                line = line,
                column = column,
                stack = stack,
                kind = kind,
                repeatCount = count
            )
            _uiState.update { state -> state.copy(errors = errorCollector.toUiErrors()) }
        }
        runCatching { webView.addJavascriptInterface(bridge, WebDevWebViews.BRIDGE_NAME) }
        runCatching {
            webView.webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    _uiState.update { it.copy(isLoading = true) }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val wv = view ?: return
                    _uiState.update { it.copy(isLoading = false) }
                    WebDevWebViews.injectAfterPageLoad(wv, appContext, _uiState.value.isErudaEnabled)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    val url = request?.url?.toString()?.takeIf { it.startsWith("http://127.0.0.1") || it.startsWith("http://localhost") }
                    if (url != null) {
                        errorCollector.record(
                            message = "Mạng: ${error?.description?.toString() ?: "Không tải được trang"}",
                            source = url,
                            kind = "network"
                        )
                        _uiState.update { state -> state.copy(errors = errorCollector.toUiErrors()) }
                    }
                }
            }
        }
        val current = _uiState.value
        if (current.isServerRunning && !current.activeUrl.isNullOrBlank()) {
            runCatching {
                webView.stopLoading()
                webView.loadUrl(current.activeUrl)
            }
        }
    }

    fun detachWebView(webView: WebView) {
        if (activeWebView === webView) {
            activeWebView = null
        }
        runCatching { webView.stopLoading() }
    }

    fun stop() {
        server.stop()
        _uiState.update { it.copy(isServerRunning = false) }
    }

    // ------------------------------------------------------------------ WebDevActions

    override fun onPickHtmlFile() {
        onRequestPickHtml?.invoke()
    }

    override fun onPickProjectFolder() {
        onRequestPickFolder?.invoke()
    }

    override fun onSelectTab(tab: WebDevTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    override fun onSelectViewport(viewport: ViewportPreset) {
        _uiState.update { it.copy(viewport = viewport) }
    }

    override fun onToggleOrientation() {
        _uiState.update { it.copy(isLandscape = !it.isLandscape) }
    }

    override fun onToggleAlignmentGrid() {
        _uiState.update { it.copy(showAlignmentGrid = !it.showAlignmentGrid) }
    }

    override fun onZoomChange(zoomPercent: Int) {
        _uiState.update { it.copy(zoomPercent = zoomPercent.coerceIn(50, 200)) }
    }

    override fun onHardReload() {
        val webView = activeWebView ?: return
        WebDevWebViews.hardReload(webView, _uiState.value.activeUrl)
    }

    override fun onToggleEruda() {
        val enabled = !_uiState.value.isErudaEnabled
        _uiState.update { it.copy(isErudaEnabled = enabled) }
        val webView = activeWebView
        if (webView != null) {
            WebDevWebViews.setErudaEnabled(webView, appContext, enabled)
        }
    }

    override fun onCopyErrorsForAi(formattedReport: String) {
        val text = formattedReport.ifBlank { formatErrorReport() }
        val clipboard = runCatching {
            appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        }.getOrNull()
        if (clipboard != null) {
            runCatching { clipboard.setPrimaryClip(ClipData.newPlainText("WebDevStudio errors", text)) }
        }
        onReportCopied?.invoke(text)
    }

    override fun onClearErrors() {
        errorCollector.clear()
        _uiState.update { it.copy(errors = emptyList()) }
    }

    override fun onSelectSourceFile(relativePath: String) {
        _uiState.update { it.copy(selectedSourcePath = relativePath) }
    }

    /** Markdown report with current page, viewport size and deduplicated errors (xN). */
    fun formatErrorReport(): String {
        val state = _uiState.value
        var width = state.viewport.widthDp
        var height = state.viewport.heightDp
        if (state.isLandscape && width != null && height != null) {
            val swap = width
            width = height
            height = swap
        }
        return errorCollector.formatMarkdown(
            pageUrl = state.activeUrl ?: runCatching { activeWebView?.url }.getOrNull(),
            viewportWidth = width,
            viewportHeight = height,
            targetName = state.targetName
        )
    }

    companion object {
        private const val MAX_SINGLE_HTML_BYTES = 8L * 1024 * 1024
        private const val MAX_SOURCE_FILE_BYTES = 512L * 1024
        private const val MAX_SOURCE_FILES = 200

        private val SOURCE_EXTENSIONS = setOf(
            "html", "htm", "css", "scss", "js", "mjs", "cjs", "jsx", "ts", "tsx",
            "json", "map", "svg", "xml", "md", "txt", "kt", "java", "py", "yml", "yaml"
        )
    }
}
