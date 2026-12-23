package ai.antigem.ui.webstudio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ai.antigem.i18n.L
import ai.antigem.theme.AnimePauseBus
import ai.antigem.theme.LocalAnimeTheme
import ai.antigem.theme.isAppInDarkTheme
import ai.antigem.ui.browser.BrowserSessionManager
import ai.antigem.ui.browser.BrowserTabSession
import ai.antigem.ui.browser.ErudaHelper
import ai.antigem.ui.chat.ChatViewModelHolder
import ai.antigem.ui.ide.UnifiedDiffViewer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.roundToInt

private val CODE_SYMBOLS = listOf("<", ">", "/", "{", "}", "(", ")", "[", "]", ";", ":", "=", "\"", "'", "`", "_", "-", "+", "*", "&", "|", "$", "@", "#", "!", "?", ".", ",", "%")

/**
 * The Mobile Web Dev Studio overlay, hosted in MainActivity's root Box (no new Activity, chat state stays alive).
 *
 * - Preview reuses the app's [BrowserSessionManager] WebView pool with a dedicated studio tab and offline Eruda.
 * - The preview content is a [movableContentOf] slot: switching docked <-> floating moves the same WebView instead of
 *   creating a second one (the old parent is detached in the AndroidView factory).
 * - Docked mode splits the screen at 35/65, 50/50 or 70/30 between preview and the console/error panel; floating mode
 *   is a draggable mini-preview that never takes a new Activity.
 */
@Composable
fun WebDevStudioHost() {
    if (!WebDevStudioState.visible) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalAnimeTheme.current
    val density = LocalDensity.current
    val isDark = isAppInDarkTheme()
    val server by StudioDevServer.status.collectAsState()
    val ratio = WebDevStudioState.ratio
    val floating = WebDevStudioState.floating
    val url = WebDevStudioState.url
    val viewport = WebDevStudioState.viewport
    val errors = WebDevStudioState.errors.toList()
    var rootText by remember { mutableStateOf(WebDevStudioState.serverRoot.ifBlank { context.filesDir.absolutePath }) }
    var portText by remember { mutableStateOf("8080") }
    var message by remember { mutableStateOf<String?>(null) }
    var diffs by remember { mutableStateOf<List<StudioFileDiff>?>(null) }
    var selectedDiff by remember { mutableStateOf<StudioFileDiff?>(null) }

    // Background GIFs pause while the studio WebView is on screen.
    DisposableEffect(Unit) {
        AnimePauseBus.webViewActive.value = true
        onDispose { AnimePauseBus.webViewActive.value = false }
    }

    val tab = remember { BrowserTabSession(id = "anime_studio_tab", initialUrl = url, initialTitle = "WebDevStudio") }
    val webView = remember {
        runCatching { BrowserSessionManager.instance.ensureWebViewAttached(context, tab, isDark) }.getOrNull()
    }
    DisposableEffect(webView) {
        if (webView != null) runCatching { webView.addJavascriptInterface(StudioJsBridge(webView), "AnimeStudioBridge") }
        onDispose { }
    }
    var loadedUrl by remember { mutableStateOf<String?>(null) }
    var loadedViewport by remember { mutableStateOf<StudioViewport?>(null) }
    LaunchedEffect(webView, url, viewport) {
        val wv = webView ?: return@LaunchedEffect
        if (loadedUrl == url && loadedViewport == viewport) return@LaunchedEffect
        val firstLoad = loadedUrl == null
        loadedUrl = url
        loadedViewport = viewport
        runCatching {
            wv.settings.userAgentString = viewport.userAgent
            wv.settings.useWideViewPort = true
            wv.settings.loadWithOverviewMode = true
            if (firstLoad) wv.loadUrl(url) else wv.reload()
        }
    }
    // Inject the error hook + viewport meta after each load; idempotent in the page.
    LaunchedEffect(webView, url, viewport, tab.isLoading) {
        val wv = webView ?: return@LaunchedEffect
        if (tab.isLoading) return@LaunchedEffect
        delay(350)
        runCatching {
            wv.evaluateJavascript(StudioJs.HOOKS, null)
            wv.evaluateJavascript(
                "(function(){var m=document.querySelector('meta[name=viewport]');if(!m){m=document.createElement('meta');m.name='viewport';document.head&&document.head.appendChild(m);}if(m)m.setAttribute('content','width=${viewport.cssWidth}');})();",
                null
            )
        }
    }

    fun startServer() {
        scope.launch {
            val finalPort = withContext(Dispatchers.IO) {
                val p = portText.toIntOrNull() ?: 8080
                StudioDevServer.start(rootText, p)
            }
            if (finalPort > 0) {
                WebDevStudioState.serverRoot = rootText
                WebDevStudioState.url = "http://localhost:$finalPort"
                portText = finalPort.toString()
                message = L.webstudio.serverRunning(finalPort)
            } else {
                message = L.webstudio.failed(StudioDevServer.status.value.error ?: "?")
            }
        }
    }

    fun captureToChat() {
        val wv = webView
        if (wv == null) {
            message = L.webstudio.shotFailed
            return
        }
        scope.launch {
            val file = withContext(Dispatchers.Main) {
                try {
                    if (wv.width <= 0 || wv.height <= 0) return@withContext null
                    val bmp = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    wv.draw(canvas)
                    val f = java.io.File(context.cacheDir, "webstudio_${System.currentTimeMillis()}.jpg")
                    withContext(Dispatchers.IO) { f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) } }
                    bmp.recycle()
                    f
                } catch (_: Throwable) {
                    null
                }
            }
            if (file != null) {
                ChatViewModelHolder.peek()?.addAttachmentFromUri(Uri.fromFile(file), context)
                message = L.webstudio.shotAttached
            } else {
                message = L.webstudio.shotFailed
            }
        }
    }

    fun sendErrorToAi(err: StudioJsError) {
        val report = L.webstudio.errorReport(err.message, err.source, err.line.toString(), err.stack.ifBlank { "-" })
        val sent = ChatViewModelHolder.peek()?.sendMessage(report)
        if (sent == true) {
            WebDevStudioState.clearErrors()
            WebDevStudioState.hide()
        } else {
            message = L.webstudio.sentToAi
        }
    }

    fun insertSymbol(symbol: String) {
        val wv = webView ?: return
        val quoted = JSONObject.quote(symbol)
        val js = "(function(){var ch=$quoted;var el=document.activeElement;if(!el)return;" +
            "if('value' in el){var s=(el.selectionStart==null?el.value.length:el.selectionStart);var e=(el.selectionEnd==null?s:el.selectionEnd);" +
            "el.value=el.value.slice(0,s)+ch+el.value.slice(e);el.selectionStart=el.selectionEnd=s+ch.length;" +
            "el.dispatchEvent(new Event('input',{bubbles:true}));}else if(el.isContentEditable){document.execCommand('insertText',false,ch);}})();"
        runCatching { wv.evaluateJavascript(js, null) }
    }

    val preview = remember(webView) {
        movableContentOf { modifier: Modifier -> StudioWebViewHost(webView, modifier) }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f))) {
        if (selectedDiff != null && diffs != null) {
            UnifiedDiffViewer(
                filePath = selectedDiff!!.path,
                rawDiff = selectedDiff!!.diff,
                isStaged = false,
                onOpenCurrentFile = { },
                onOpenHistoricalFile = { },
                onClose = { selectedDiff = null },
                modifier = Modifier.fillMaxSize()
            )
        } else if (diffs != null) {
            DiffListPanel(
                diffs = diffs!!,
                onSelect = { selectedDiff = it },
                onClose = { diffs = null; selectedDiff = null },
            )
        } else if (floating) {
            FloatingPreview(
                serverRunning = server.running,
                serverPort = server.port,
                errorCount = errors.size,
                preview = preview,
                onDock = { WebDevStudioState.floating = false },
                onClose = { WebDevStudioState.hide() },
                onStart = { startServer() },
                onStop = { StudioDevServer.stop() },
                onShot = { captureToChat() },
                onSendLatest = { errors.firstOrNull()?.let { sendErrorToAi(it) } },
            )
        } else {
            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        L.webstudio.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { WebDevStudioState.floating = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(L.webstudio.float)
                    }
                    IconButton(onClick = { WebDevStudioState.hide() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = L.webstudio.close, tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                // Toolbar chips (scrollable so nothing gets squeezed below 44dp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(Triple("35/65", 0.35f, L.webstudio.split), Triple("50/50", 0.5f, L.webstudio.split), Triple("70/30", 0.7f, L.webstudio.split)).forEach { (label, r, _) ->
                        Chip(label, selected = ratio == r) { WebDevStudioState.ratio = r }
                    }
                    StudioViewport.entries.forEach { v ->
                        Chip(v.label, selected = viewport == v) { WebDevStudioState.viewport = v }
                    }
                    Chip(L.webstudio.eruda, selected = false) { ErudaHelper.toggle(webView) }
                    Chip(L.webstudio.screenshot, selected = false) { captureToChat() }
                    Chip(L.webstudio.diff, selected = false) {
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { StudioDevServer.diffsSinceStart() }
                            diffs = result
                            selectedDiff = null
                        }
                    }
                }
                // Preview (top of the split)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(ratio.coerceIn(0.2f, 0.8f))
                        .padding(8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f)), RoundedCornerShape(12.dp))
                ) {
                    preview(Modifier.fillMaxSize())
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                // Console / controls (bottom of the split)
                Column(
                    modifier = Modifier.fillMaxWidth().weight((1f - ratio).coerceIn(0.2f, 0.8f)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // dev server bar
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (server.running) L.webstudio.serverRunning(server.port) else L.webstudio.serverOffline,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (server.running) tokens.stateOk else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        SmallField(portText, L.webstudio.port, Modifier.width(76.dp)) { portText = it.filter { c -> c.isDigit() }.take(5) }
                        StudioButton(L.webstudio.start, primary = true) { startServer() }
                        StudioButton(L.webstudio.restart) { startServer() }
                        StudioButton(L.webstudio.stop) {
                            StudioDevServer.stop()
                            message = L.webstudio.serverOffline
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(L.webstudio.root, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        SmallField(rootText, L.webstudio.rootHint, Modifier.weight(1f)) { rootText = it }
                    }
                    // errors
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            L.webstudio.errors + " (${errors.size})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (errors.isEmpty()) tokens.stateOk else tokens.stateErr,
                            modifier = Modifier.weight(1f)
                        )
                        if (errors.isNotEmpty()) {
                            TextButton(onClick = { WebDevStudioState.clearErrors() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(L.webstudio.clear)
                            }
                        }
                    }
                    if (errors.isEmpty()) {
                        Text(
                            L.webstudio.noErrors,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        )
                    } else {
                        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                            items(errors, key = { it.id }) { err ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(err.message, fontSize = 12.sp, color = tokens.stateErr, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            (if (err.source.isNotBlank()) err.source.substringAfterLast('/') else "") + ":" + err.line,
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                            maxLines = 1
                                        )
                                    }
                                    TextButton(onClick = { sendErrorToAi(err) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(L.webstudio.sendToAi)
                                    }
                                }
                            }
                        }
                    }
                    // extra code-symbol key row above the keyboard
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(CODE_SYMBOLS) { sym ->
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 44.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tokens.surfaceGlass)
                                    .border(BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f)), RoundedCornerShape(10.dp))
                                    .clickable { insertSymbol(sym) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(sym, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                if (message != null) {
                    Text(
                        message!!,
                        fontSize = 12.sp,
                        color = tokens.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioWebViewHost(webView: WebView?, modifier: Modifier) {
    if (webView == null) {
        Box(modifier.background(Color.Black))
        return
    }
    AndroidView(
        factory = {
            // detach from the previous slot before the new parent attaches it (single WebView owner)
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView
        },
        modifier = modifier,
        onRelease = { }
    )
}

@Composable
private fun FloatingPreview(
    serverRunning: Boolean,
    serverPort: Int,
    errorCount: Int,
    preview: @Composable (Modifier) -> Unit,
    onDock: () -> Unit,
    onClose: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onShot: () -> Unit,
    onSendLatest: () -> Unit,
) {
    val tokens = LocalAnimeTheme.current
    var offset by remember { mutableStateOf(Offset(24f, 120f)) }
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
                .padding(4.dp)
                .width(300.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.surfaceGlass)
                .border(BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f)), RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        offset = Offset((offset.x + drag.x).coerceAtLeast(0f), (offset.y + drag.y).coerceAtLeast(0f))
                    }
                }
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    L.webstudio.title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDock, modifier = Modifier.heightIn(min = 48.dp)) { Text(L.webstudio.dock) }
                IconButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = L.webstudio.close, tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f)), RoundedCornerShape(8.dp))
            ) {
                preview(Modifier.fillMaxSize())
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (serverRunning) ":$serverPort" else L.webstudio.serverOffline,
                    fontSize = 11.sp,
                    color = if (serverRunning) tokens.stateOk else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                )
                if (errorCount > 0) {
                    TextButton(onClick = onSendLatest, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("! $errorCount", color = tokens.stateErr, fontSize = 12.sp)
                    }
                }
                TextButton(onClick = onShot, modifier = Modifier.heightIn(min = 48.dp)) { Text(L.webstudio.screenshot, fontSize = 11.sp) }
                TextButton(onClick = if (serverRunning) onStop else onStart, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (serverRunning) L.webstudio.stop else L.webstudio.start, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun DiffListPanel(
    diffs: List<StudioFileDiff>,
    onSelect: (StudioFileDiff) -> Unit,
    onClose: () -> Unit,
) {
    val tokens = LocalAnimeTheme.current
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                L.webstudio.diffTitle,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) { Text(L.webstudio.close) }
        }
        if (diffs.isEmpty()) {
            Text(
                L.webstudio.noDiff,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(diffs, key = { it.path }) { d ->
                    val added = d.diff.lines().count { it.startsWith("+") && !it.startsWith("+++") }
                    val removed = d.diff.lines().count { it.startsWith("-") && !it.startsWith("---") }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surfaceGlass)
                            .border(BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f)), RoundedCornerShape(12.dp))
                            .clickable { onSelect(d) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            d.path,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text("+$added", color = tokens.stateOk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.width(6.dp))
                        Text("-$removed", color = tokens.stateErr, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = LocalAnimeTheme.current
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .widthIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) tokens.accent.copy(alpha = 0.22f) else tokens.surfaceGlass)
            .border(BorderStroke(1.dp, tokens.accent.copy(alpha = if (selected) 0.8f else 0.28f)), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun StudioButton(label: String, primary: Boolean = false, onClick: () -> Unit) {
    if (primary) {
        Button(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
            Text(label, fontSize = 12.sp)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
            Text(label, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SmallField(value: String, hint: String, modifier: Modifier, onChange: (String) -> Unit) {
    val tokens = LocalAnimeTheme.current
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surfaceGlass)
            .border(BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f)), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(hint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
