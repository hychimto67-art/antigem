package ai.antigem.anime.contract

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.StateFlow

enum class WebDevTab {
    PREVIEW,
    SOURCE,
    ERRORS
}

enum class ViewportPreset(val widthDp: Int?, val heightDp: Int?) {
    MOBILE_390(390, 844),
    TABLET_768(768, 1024),
    DESKTOP_1280(1280, 800),
    FULLSCREEN(null, null)
}

enum class WebDevErrorSeverity {
    JS,
    CSS,
    NETWORK
}

@Immutable
data class WebDevErrorItem(
    val id: String,
    val severity: WebDevErrorSeverity,
    val message: String,
    val source: String = "",
    val line: Int? = null,
    val timestampLabel: String = ""
)

@Immutable
data class WebDevSourceFile(
    val relativePath: String,
    val content: String,
    val language: String = "html"
)

@Immutable
data class WebDevUiState(
    val targetName: String? = null,
    val targetIsDirectory: Boolean = false,
    val activeUrl: String? = null,
    val isServerRunning: Boolean = false,
    val activeTab: WebDevTab = WebDevTab.PREVIEW,
    val viewport: ViewportPreset = ViewportPreset.MOBILE_390,
    val isLandscape: Boolean = false,
    val showAlignmentGrid: Boolean = false,
    val zoomPercent: Int = 100,
    val isErudaEnabled: Boolean = false,
    val isLoading: Boolean = false,
    val errors: List<WebDevErrorItem> = emptyList(),
    val sourceFiles: List<WebDevSourceFile> = emptyList(),
    val selectedSourcePath: String? = null
) {
    val errorCount: Int get() = errors.size
}

/**
 * Hợp đồng cung cấp trạng thái WebDevStudio (HTTP server / WebView bridge do @coder quản lý).
 */
interface WebDevStateProvider {
    val uiState: StateFlow<WebDevUiState>
}

/**
 * Hợp đồng hành động UI cho WebDevStudio.
 */
interface WebDevActions {
    fun onPickHtmlFile()
    fun onPickProjectFolder()
    fun onSelectTab(tab: WebDevTab)
    fun onSelectViewport(viewport: ViewportPreset)
    fun onToggleOrientation()
    fun onToggleAlignmentGrid()
    fun onZoomChange(zoomPercent: Int)
    fun onHardReload()
    fun onToggleEruda()
    fun onCopyErrorsForAi(formattedReport: String)
    fun onClearErrors()
    fun onSelectSourceFile(relativePath: String)
}
