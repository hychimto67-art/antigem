package ai.antigem.ui.webdev

import ai.antigem.anime.contract.ViewportPreset
import ai.antigem.anime.contract.WebDevUiState
import ai.antigem.data.local.StoragePaths
import ai.antigem.data.webdev.WebDevStudioController
import ai.antigem.data.webdev.WebDevWebViews
import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File

/** Trạng thái mở/đóng Phòng Nghiên Cứu Ma Pháp (WebDevStudio) mới, host trong root Box của MainActivity. */
object WebDevStudioState {
    var visible by mutableStateOf(false)

    fun show() {
        visible = true
    }

    fun hide() {
        visible = false
    }

    fun toggle() {
        visible = !visible
    }
}

/**
 * Host WebDevStudio mới: dùng [WebDevStudioController] (server tĩnh loopback + thu lỗi JS/CSS/network)
 * và [WebDevStudioScreen] (giao diện Phòng Nghiên Cứu Ma Pháp), không tạo Activity mới.
 */
@Composable
fun WebDevStudioHost() {
    if (!WebDevStudioState.visible) return
    val context = LocalContext.current
    val controller = remember(context) { WebDevStudioController(context) }
    val state by controller.uiState.collectAsState()

    val htmlPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) controller.openHtmlUri(uri)
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            val path = StoragePaths.treeUriToPath(uri)
            if (path != null) controller.openProjectFolder(File(path))
        }
    }

    DisposableEffect(controller) {
        controller.onRequestPickHtml = { htmlPicker.launch(arrayOf("*/*")) }
        controller.onRequestPickFolder = { folderPicker.launch(null) }
        onDispose {
            controller.onRequestPickHtml = null
            controller.onRequestPickFolder = null
            controller.stop()
        }
    }

    BackHandler { WebDevStudioState.hide() }

    Box(modifier = Modifier.fillMaxSize()) {
        WebDevStudioScreen(
            state = state,
            actions = controller,
            modifier = Modifier.fillMaxSize(),
            webViewPreviewContent = { modifier ->
                StudioPreviewWebView(controller = controller, state = state, modifier = modifier)
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun StudioPreviewWebView(
    controller: WebDevStudioController,
    state: WebDevUiState,
    modifier: Modifier
) {
    val context = LocalContext.current
    val webView = remember(context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
        }
    }

    DisposableEffect(webView, controller) {
        controller.attachWebView(webView)
        onDispose {
            controller.detachWebView(webView)
            runCatching { webView.removeJavascriptInterface(WebDevWebViews.BRIDGE_NAME) }
            runCatching { webView.destroy() }
        }
    }

    LaunchedEffect(state.viewport, state.isLandscape, state.activeUrl) {
        val userAgent = when (state.viewport) {
            ViewportPreset.MOBILE_390 -> MOBILE_USER_AGENT
            ViewportPreset.TABLET_768 -> TABLET_USER_AGENT
            ViewportPreset.DESKTOP_1280 -> DESKTOP_USER_AGENT
            ViewportPreset.FULLSCREEN -> DESKTOP_USER_AGENT
        }
        runCatching { webView.settings.userAgentString = userAgent }
        val requestedWidth = state.viewport.widthDp?.let { if (state.isLandscape) state.viewport.heightDp else it }
        val viewportWidth = requestedWidth?.toString() ?: "device-width"
        val viewportJs = "(function(){var m=document.querySelector('meta[name=viewport]');" +
            "if(!m&&document.head){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}" +
            "if(m)m.setAttribute('content','width=$viewportWidth,initial-scale=1');})();"
        runCatching { webView.evaluateJavascript(viewportJs, null) }
        val url = state.activeUrl
        if (!url.isNullOrBlank() && webView.url != url) {
            runCatching { webView.loadUrl(url) }
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier,
        update = { }
    )
}

private const val MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
private const val TABLET_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
