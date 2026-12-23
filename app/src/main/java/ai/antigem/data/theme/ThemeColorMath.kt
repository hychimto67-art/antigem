package ai.antigem.data.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.max
import kotlin.math.min

/**
 * WCAG 2.1 colour helpers with a pure-Kotlin relative-luminance calculation fallback.
 *
 * No external colour library is used: the app already carries Compose, and pulling in MaterialKolor/haze risks a
 * Kotlin/Compose version clash in this repo. Compose's [luminance] is the sRGB relative luminance formula; we still
 * expose our own conversion so the same maths can be tested or reused from CSS generation.
 */
object ThemeColorMath {

    const val MIN_CONTRAST = 4.5f
    const val BODY_CONTRAST = 7f

    /** Linearised sRGB channel (0..1) per WCAG 2.1. */
    fun linearise(channel: Float): Float {
        val c = channel.coerceIn(0f, 1f)
        return if (c <= 0.04045f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    }

    /** WCAG 2.1 relative luminance for an opaque sRGB colour. Alpha is ignored (surfaces are composited by the caller). */
    fun relativeLuminance(color: Color): Float =
        0.2126f * linearise(color.red) + 0.7152f * linearise(color.green) + 0.0722f * linearise(color.blue)

    fun contrastRatio(a: Color, b: Color): Float {
        val la = relativeLuminance(a) + 0.05f
        val lb = relativeLuminance(b) + 0.05f
        return if (la > lb) la / lb else lb / la
    }

    /** The ink (pure black or white) with the higher contrast against [background]. */
    fun bestInk(background: Color): Color =
        if (contrastRatio(Color.White, background) >= contrastRatio(Color.Black, background)) Color.White else Color.Black

    /**
     * Returns [foreground] if it already reaches [minRatio] on [background], otherwise the closest colour to
     * [foreground] (blended toward black or white) that does. One of black/white always reaches 4.5:1 on any colour.
     */
    fun ensureContrast(foreground: Color, background: Color, minRatio: Float = MIN_CONTRAST): Color {
        if (contrastRatio(foreground, background) >= minRatio) return foreground
        var best: Color? = null
        var bestT = Float.MAX_VALUE
        for (target in listOf(Color.Black, Color.White)) {
            if (contrastRatio(target, background) < minRatio) continue
            var lo = 0f
            var hi = 1f
            repeat(18) {
                val mid = (lo + hi) / 2f
                if (contrastRatio(lerp(foreground, target, mid), background) >= minRatio) hi = mid else lo = mid
            }
            if (hi < bestT) {
                bestT = hi
                best = lerp(foreground, target, hi)
            }
        }
        if (best != null) return best
        // Extremely defensive fallback (never expected for the 4.5:1 floor on an opaque colour).
        return if (contrastRatio(Color.White, background) >= contrastRatio(Color.Black, background)) Color.White else Color.Black
    }

    /** Parses `#RRGGBB`, `RRGGBB`, `#AARRGGBB` or `AARRGGBB`. Returns null for anything else. */
    fun parseHexOrNull(raw: String?): Color? {
        if (raw == null) return null
        val cleaned = raw.trim().removePrefix("#")
        if (cleaned.length != 6 && cleaned.length != 8) return null
        if (!cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        val value = cleaned.toLongOrNull(16) ?: return null
        return if (cleaned.length == 6) {
            Color(0xFF000000L or value)
        } else {
            Color(value)
        }
    }

    fun toHex(color: Color): String {
        val r = (color.red.coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (color.green.coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (color.blue.coerceIn(0f, 1f) * 255f + 0.5f).toInt().coerceIn(0, 255)
        return "#%02X%02X%02X".format(r, g, b)
    }

    /** Normalised `#RRGGBB` for a user-entered hex, or null when invalid. */
    fun normaliseHex(raw: String?): String? = parseHexOrNull(raw)?.let { toHex(it) }

    fun alphaComposite(foreground: Color, alpha: Float, background: Color): Color {
        val a = alpha.coerceIn(0f, 1f)
        return Color(
            red = foreground.red * a + background.red * (1f - a),
            green = foreground.green * a + background.green * (1f - a),
            blue = foreground.blue * a + background.blue * (1f - a),
            alpha = 1f
        )
    }

    fun maxContrast(a: Color, b: Color): Float = max(contrastRatio(a, b), 1f)

    fun minLuminance(a: Color, b: Color): Float = min(relativeLuminance(a), relativeLuminance(b))
}
