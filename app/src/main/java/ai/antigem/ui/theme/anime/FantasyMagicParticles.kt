package ai.antigem.ui.theme.anime

import androidx.compose.ui.unit.dp

import ai.antigem.anime.contract.MagicParticleStyle
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class MagicParticleSeed(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val speed: Float,
    val driftAmp: Float,
    val phase: Float,
    val baseAlpha: Float
)

/**
 * Lớp hạt ma pháp Canvas cực nhẹ (tối đa 16 hạt, không cấp phát bộ nhớ theo từng frame).
 * Hỗ trợ 4 hiệu ứng đặc trưng Re:Zero × KonoSuba:
 * - Tinh thể tuyết (Emilia / Rem)
 * - Tàn lửa Bộc Phá (Megumin)
 * - Bọt nước sáng (Aqua)
 * - Bụi vàng cổ thư (Beatrice / Subaru / Darkness / Kazuma)
 *
 * Tự động dừng hoàn toàn khi `paused = true`, `reduceMotion = true` hoặc `style == NONE`.
 */
@Composable
fun FantasyMagicParticles(
    modifier: Modifier = Modifier,
    style: MagicParticleStyle = LocalAnimeDesignTokens.current.particleStyle,
    paused: Boolean = false,
    particleCount: Int = 14
) {
    val tokens = LocalAnimeDesignTokens.current
    if (style == MagicParticleStyle.NONE || tokens.reduceMotion) return

    val count = particleCount.coerceIn(6, 18)
    val seeds = remember(count) {
        List(count) { i ->
            // Phân bố giả ngẫu nhiên ổn định (Halton-like), không tạo rác bộ nhớ
            val f1 = ((i * 37 + 13) % 100) / 100f
            val f2 = ((i * 61 + 29) % 100) / 100f
            val f3 = ((i * 19 + 7) % 10) / 10f
            MagicParticleSeed(
                xFrac = 0.04f + f1 * 0.92f,
                yFrac = f2,
                radiusDp = 1.6f + f3 * 2.4f,
                speed = 0.028f + f3 * 0.036f,
                driftAmp = 0.015f + (i % 4) * 0.006f,
                phase = i * 1.13f,
                baseAlpha = 0.22f + (i % 5) * 0.08f
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(style, paused, tokens.reduceMotion) {
        if (paused || tokens.reduceMotion) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastNanos = now
            }
        }
    }

    val primaryColor = when (style) {
        MagicParticleStyle.SNOW_CRYSTALS -> tokens.colors.secondary
        MagicParticleStyle.EXPLOSION_EMBERS -> tokens.colors.accent
        MagicParticleStyle.WATER_BUBBLES -> tokens.colors.accent
        MagicParticleStyle.GOLDEN_DUST -> tokens.goldTrimColor
        MagicParticleStyle.NONE -> Color.Transparent
    }
    val secondaryColor = when (style) {
        MagicParticleStyle.SNOW_CRYSTALS -> Color(0xFFF3F8FF)
        MagicParticleStyle.EXPLOSION_EMBERS -> tokens.colors.secondary
        MagicParticleStyle.WATER_BUBBLES -> Color(0xFFD8F6FF)
        MagicParticleStyle.GOLDEN_DUST -> tokens.colors.accent
        MagicParticleStyle.NONE -> Color.Transparent
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val t = elapsedSec

        for (i in seeds.indices) {
            val s = seeds[i]
            val progress = when (style) {
                MagicParticleStyle.SNOW_CRYSTALS -> (s.yFrac + t * s.speed) % 1f
                MagicParticleStyle.EXPLOSION_EMBERS -> {
                    val v = (s.yFrac - t * (s.speed * 1.35f)) % 1f
                    if (v < 0f) v + 1f else v
                }
                MagicParticleStyle.WATER_BUBBLES -> {
                    val v = (s.yFrac - t * (s.speed * 0.9f)) % 1f
                    if (v < 0f) v + 1f else v
                }
                MagicParticleStyle.GOLDEN_DUST -> {
                    val v = (s.yFrac - t * (s.speed * 0.45f)) % 1f
                    if (v < 0f) v + 1f else v
                }
                MagicParticleStyle.NONE -> 0f
            }

            val sway = sin((t * 1.15f + s.phase).toDouble()).toFloat() * s.driftAmp * w
            val x = (s.xFrac * w + sway).coerceIn(0f, w)
            val y = progress * h
            val edgeFade = (sin((progress * PI)).toFloat()).coerceIn(0f, 1f)
            val pulse = 0.72f + 0.28f * sin((t * 1.9f + s.phase * 1.7f).toDouble()).toFloat()
            val alpha = (s.baseAlpha * edgeFade * pulse).coerceIn(0f, 0.75f)
            if (alpha <= 0.01f) continue

            val rPx = s.radiusDp.dp.toPx()
            val col = if (i % 3 == 0) secondaryColor else primaryColor

            when (style) {
                MagicParticleStyle.SNOW_CRYSTALS -> {
                    // Tinh thể tuyết 6 nhánh sắc nét tối giản
                    val arm = rPx * 1.45f
                    val strokeW = 0.85.dp.toPx()
                    val c = col.copy(alpha = alpha)
                    for (k in 0 until 3) {
                        val angle = k * (PI / 3.0) + (t * 0.18f + s.phase)
                        val dx = (cos(angle) * arm).toFloat()
                        val dy = (sin(angle) * arm).toFloat()
                        drawLine(c, Offset(x - dx, y - dy), Offset(x + dx, y + dy), strokeW)
                    }
                    drawCircle(c, radius = rPx * 0.35f, center = Offset(x, y))
                }
                MagicParticleStyle.EXPLOSION_EMBERS -> {
                    // Tàn lửa Bộc Phá: tâm sáng + quầng ấm
                    drawCircle(col.copy(alpha = alpha * 0.35f), radius = rPx * 1.9f, center = Offset(x, y))
                    drawCircle(col.copy(alpha = alpha), radius = rPx * 0.75f, center = Offset(x, y))
                }
                MagicParticleStyle.WATER_BUBBLES -> {
                    // Bọt nước sáng: vòng tròn mảnh + điểm sáng nhỏ
                    val bubbleR = rPx * 1.4f
                    drawCircle(
                        color = col.copy(alpha = alpha * 0.75f),
                        radius = bubbleR,
                        center = Offset(x, y),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                    drawCircle(
                        color = secondaryColor.copy(alpha = alpha * 0.9f),
                        radius = bubbleR * 0.26f,
                        center = Offset(x - bubbleR * 0.32f, y - bubbleR * 0.32f)
                    )
                }
                MagicParticleStyle.GOLDEN_DUST -> {
                    // Bụi vàng cổ thư: hạt phát sáng dịu nhẹ
                    drawCircle(col.copy(alpha = alpha * 0.28f), radius = rPx * 1.75f, center = Offset(x, y))
                    drawCircle(col.copy(alpha = alpha * 0.95f), radius = rPx * 0.62f, center = Offset(x, y))
                }
                MagicParticleStyle.NONE -> Unit
            }
        }
    }
}
