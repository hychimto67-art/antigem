package ai.antigem.ui.anime

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.i18n.L
import ai.antigem.theme.AnimePauseBus
import ai.antigem.theme.LocalAnimeTheme
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * In-app 2D chibi mascot overlay (no SYSTEM_ALERT_WINDOW): drawn with Compose Canvas from local code, dragged with
 * pointerInput, never blocks chat input, and shifts up when the keyboard opens via `WindowInsets.ime`.
 *
 * Poses follow [ChibiState] from [ChibiStateCoordinator]; SUCCESS/ERROR play a local [AnimeSfx] cue once. Tapping the
 * chibi shows the customizable quick actions (studio, WebDevStudio toggle, hide).
 */
@Composable
fun ChibiOverlay(
    state: ChibiState,
    enabled: Boolean,
    quickActions: List<String>,
    onOpenStudio: () -> Unit,
    onToggleWebStudio: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val context = LocalContext.current
    val density = LocalDensity.current
    val tokens = LocalAnimeTheme.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val webViewActive = AnimePauseBus.webViewActive.value
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state == ChibiState.SUCCESS || state == ChibiState.ERROR) AnimeSfx.play(context, state == ChibiState.SUCCESS)
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val maxW = constraints.maxWidth.toFloat()
        val maxH = (constraints.maxHeight - imeBottomPx).coerceAtLeast(0).toFloat()
        val gap = with(density) { 12.dp.toPx() }
        val sizePx = with(density) { 68.dp.toPx() }
        val quickPx = with(density) { 56.dp.toPx() }
        var pos by remember { mutableStateOf<Offset?>(null) }
        val x = (pos?.x ?: (maxW - sizePx - gap)).coerceIn(0f, (maxW - sizePx).coerceAtLeast(0f))
        val y = (pos?.y ?: (maxH - sizePx - with(density) { 96.dp.toPx() })).coerceIn(0f, (maxH - sizePx).coerceAtLeast(0f))

        if (expanded && quickActions.isNotEmpty()) {
            val qy = (y - quickPx - with(density) { 6.dp.toPx() }).coerceAtLeast(0f)
            val qx = x.coerceIn(0f, (maxW - quickPx * quickActions.size).coerceAtLeast(0f))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceGlass,
                border = androidx.compose.foundation.BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f)),
                modifier = Modifier.offset { IntOffset(qx.roundToInt(), qy.roundToInt()) }
            ) {
                Row {
                    quickActions.forEach { key ->
                        val label = when (key) {
                            "studio" -> L.animeStudio.title
                            "webstudio" -> L.anime.studio
                            else -> L.anime.hide
                        }
                        Text(
                            label,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    expanded = false
                                    when (key) {
                                        "studio" -> onOpenStudio()
                                        "webstudio" -> onToggleWebStudio()
                                        "hide" -> onHide()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .size(68.dp)
                .clip(CircleShape)
                .background(tokens.surfaceGlass)
                .border(1.dp, tokens.accent.copy(alpha = 0.28f), CircleShape)
                .semantics { contentDescription = L.anime.chibiDescription(state.name) }
                .pointerInput(maxW, maxH, sizePx, gap, imeBottomPx) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val nx = (x + drag.x).coerceIn(0f, (maxW - sizePx).coerceAtLeast(0f))
                        val ny = (y + drag.y).coerceIn(0f, (maxH - sizePx).coerceAtLeast(0f))
                        pos = Offset(nx, ny)
                    }
                }
                .clickable { expanded = !expanded }
        ) {
            ChibiFace(state, tokens.accent, tokens.stateOk, tokens.stateWarn, tokens.stateErr, paused = imeBottomPx > 0 || webViewActive)
        }
    }
}

@Composable
private fun ChibiFace(
    state: ChibiState,
    accent: Color,
    ok: Color,
    warn: Color,
    err: Color,
    paused: Boolean,
) {
    val face = Color(0xFFF6D9C4)
    val ink = Color(0xFF1B1D24)
    Box(Modifier.fillMaxSize()) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        // hair back
        drawCircle(Color(0xFF2C3142), radius = w * 0.40f, center = Offset(cx, cy * 0.92f))
        // face
        drawCircle(face, radius = w * 0.31f, center = Offset(cx, cy * 1.02f))
        // fringe
        drawArc(Color(0xFF39405C), startAngle = 200f, sweepAngle = 140f, useCenter = true,
            topLeft = Offset(cx - w * 0.32f, cy * 0.60f), size = Size(w * 0.64f, h * 0.5f))
        // accent hair pin (cel outline)
        drawArc(accent, startAngle = 300f, sweepAngle = 80f, useCenter = false,
            topLeft = Offset(cx - w * 0.28f, cy * 0.68f), size = Size(w * 0.56f, h * 0.5f),
            style = Stroke(width = w * 0.035f, cap = StrokeCap.Round))
        // eyes by state
        val eyeY = cy * 1.06f
        val eyeDx = w * 0.12f
        val eyeR = w * 0.032f
        when (state) {
            ChibiState.IDLE -> {
                drawCircle(ink, eyeR, Offset(cx - eyeDx, eyeY))
                drawCircle(ink, eyeR, Offset(cx + eyeDx, eyeY))
            }
            ChibiState.THINKING -> {
                drawLine(ink, Offset(cx - eyeDx - eyeR, eyeY), Offset(cx - eyeDx + eyeR, eyeY), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
                drawLine(ink, Offset(cx + eyeDx - eyeR, eyeY), Offset(cx + eyeDx + eyeR, eyeY), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
            }
            ChibiState.CODING -> {
                drawCircle(ink, eyeR * 1.2f, Offset(cx - eyeDx, eyeY))
                drawCircle(accent, eyeR * 0.5f, Offset(cx - eyeDx - eyeR * 0.3f, eyeY - eyeR * 0.3f))
                drawCircle(ink, eyeR * 1.2f, Offset(cx + eyeDx, eyeY))
                drawCircle(accent, eyeR * 0.5f, Offset(cx + eyeDx - eyeR * 0.3f, eyeY - eyeR * 0.3f))
            }
            ChibiState.SUCCESS -> {
                drawArc(ok, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(cx - eyeDx - eyeR * 1.4f, eyeY - eyeR), size = Size(eyeR * 2.8f, eyeR * 2.2f),
                    style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))
                drawArc(ok, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(cx + eyeDx - eyeR * 1.4f, eyeY - eyeR), size = Size(eyeR * 2.8f, eyeR * 2.2f),
                    style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))
            }
            ChibiState.ERROR -> {
                drawLine(err, Offset(cx - eyeDx - eyeR, eyeY - eyeR), Offset(cx - eyeDx + eyeR, eyeY + eyeR), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
                drawLine(err, Offset(cx - eyeDx + eyeR, eyeY - eyeR), Offset(cx - eyeDx - eyeR, eyeY + eyeR), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
                drawLine(err, Offset(cx + eyeDx - eyeR, eyeY - eyeR), Offset(cx + eyeDx + eyeR, eyeY + eyeR), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
                drawLine(err, Offset(cx + eyeDx + eyeR, eyeY - eyeR), Offset(cx + eyeDx - eyeR, eyeY + eyeR), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
            }
        }
        // mouth
        drawArc(ink, startAngle = 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(cx - w * 0.07f, cy * 1.16f), size = Size(w * 0.14f, h * 0.08f),
            style = Stroke(width = w * 0.018f, cap = StrokeCap.Round))
        // state badge orbit (static when animated backgrounds are paused)
        val badge = when (state) {
            ChibiState.IDLE -> accent
            ChibiState.THINKING -> warn
            ChibiState.CODING -> accent
            ChibiState.SUCCESS -> ok
            ChibiState.ERROR -> err
        }
        val orbit = w * 0.035f
        val angle = if (paused) 0.0 else (System.currentTimeMillis() % 2000L) / 2000.0 * 2.0 * Math.PI
        drawCircle(badge, radius = orbit, center = Offset(cx + (w * 0.32f * cos(angle)).toFloat(), cy + (h * 0.32f * sin(angle)).toFloat()))
    }
    Text(
        text = when (state) {
            ChibiState.IDLE -> ""
            ChibiState.THINKING -> "\u2026"
            ChibiState.CODING -> "</>"
            ChibiState.SUCCESS -> "OK"
            ChibiState.ERROR -> "!"
        },
        color = Color.White,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
    )
    }
}
