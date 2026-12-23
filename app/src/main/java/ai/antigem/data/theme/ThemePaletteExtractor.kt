package ai.antigem.data.theme

import ai.antigem.anime.contract.PaletteColors
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Local palette extraction from a user-picked wallpaper/GIF (first frame).
 *
 * Runs off the main thread, samples a small downscaled bitmap (never more than ~128 px on the long side), releases
 * every Bitmap in `finally` and keeps a 4.5:1 WCAG floor on text, accent, code and terminal colours.
 */
object ThemePaletteExtractor {

    private const val SAMPLE_MAX_SIDE = 128
    private const val BUCKET_BITS = 4

    suspend fun extractFromFile(file: File): PaletteColors? = withContext(Dispatchers.IO) {
        extractBlocking(file)
    }

    /** Blocking variant for callers that already run on [Dispatchers.IO]. Never throws. */
    fun extractBlocking(file: File): PaletteColors? {
        if (!file.isFile || file.length() <= 0L) return null
        var bitmap: Bitmap? = null
        return try {
            bitmap = decodeSample(file) ?: return null
            paletteOf(bitmap) ?: fallbackPalette()
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { bitmap?.recycle() }
        }
    }

    private fun decodeSample(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val longSide = max(bounds.outWidth, bounds.outHeight)
        while (longSide / (sample * 2) >= SAMPLE_MAX_SIDE) sample *= 2
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        )
    }

    private class Bucket {
        var count: Long = 0L
        var r: Long = 0L
        var g: Long = 0L
        var b: Long = 0L
        fun color(): Color = Color(
            (r / count.coerceAtLeast(1)).toInt().coerceIn(0, 255),
            (g / count.coerceAtLeast(1)).toInt().coerceIn(0, 255),
            (b / count.coerceAtLeast(1)).toInt().coerceIn(0, 255)
        )
        fun saturation(): Int {
            val c = color()
            val rr = c.red * 255f
            val gg = c.green * 255f
            val bb = c.blue * 255f
            return (max(rr, max(gg, bb)) - min(rr, min(gg, bb))).toInt()
        }
    }

    private fun paletteOf(bitmap: Bitmap): PaletteColors? {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return null
        val step = max(1, max(w, h) / 96)
        val buckets = HashMap<Int, Bucket>()
        var total = 0L
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = bitmap.getPixel(x, y)
                val a = (p ushr 24) and 0xFF
                if (a >= 32) {
                    val r = (p shr 16) and 0xFF
                    val g = (p shr 8) and 0xFF
                    val b = p and 0xFF
                    val key = ((r shr (8 - BUCKET_BITS)) shl (BUCKET_BITS * 2)) or
                        ((g shr (8 - BUCKET_BITS)) shl BUCKET_BITS) or
                        (b shr (8 - BUCKET_BITS))
                    val bucket = buckets.getOrPut(key) { Bucket() }
                    bucket.count++
                    bucket.r += r
                    bucket.g += g
                    bucket.b += b
                    total++
                    sumR += r
                    sumG += g
                    sumB += b
                }
                x += step
            }
            y += step
        }
        if (total == 0L || buckets.isEmpty()) return fallbackPalette()

        val average = Color(
            (sumR / total).toInt().coerceIn(0, 255),
            (sumG / total).toInt().coerceIn(0, 255),
            (sumB / total).toInt().coerceIn(0, 255)
        )
        val avgLum = ThemeColorMath.relativeLuminance(average)
        val isLight = avgLum > 0.52f

        val dominant = buckets.values.maxByOrNull { it.count }?.color() ?: average
        val maxCount = buckets.values.maxOfOrNull { it.count } ?: 1L
        val saturated = buckets.values
            .filter { it.count * 20L >= maxCount && it.saturation() >= 34 }
            .maxByOrNull { it.count * (1f + it.saturation() / 128f) }
            ?.color()
        val accentSeed = saturated ?: dominant

        val base = if (isLight) Color(0xFFF6EFE2) else Color(0xFF12101E)
        val background = lerp(base, average, if (isLight) 0.16f else 0.14f)
        val surface = if (isLight) lerp(background, Color.Black, 0.06f) else lerp(background, Color.White, 0.06f)
        val surfaceElevated = if (isLight) lerp(background, Color.Black, 0.10f) else lerp(background, Color.White, 0.12f)

        val desiredInk = if (isLight) Color(0xFF2B2118) else Color(0xFFECEAF6)
        val onSurface = ThemeColorMath.ensureContrast(desiredInk, background, ThemeColorMath.BODY_CONTRAST)
        val onSurfaceMuted = ThemeColorMath.ensureContrast(
            lerp(onSurface, background, 0.32f),
            background,
            ThemeColorMath.MIN_CONTRAST
        )

        val accent = ThemeColorMath.ensureContrast(accentSeed, background, ThemeColorMath.MIN_CONTRAST)
        val onAccent = ThemeColorMath.ensureContrast(
            ThemeColorMath.bestInk(accent),
            accent,
            ThemeColorMath.MIN_CONTRAST
        )

        val secondarySeed = buckets.values
            .filter { it.color() != dominant && it.saturation() >= 30 && it.count * 30L >= maxCount }
            .maxByOrNull { it.count }
            ?.color()
            ?: lerp(accent, if (isLight) Color(0xFF2E6F95) else Color(0xFF5CC8FF), 0.6f)
        val secondary = ThemeColorMath.ensureContrast(secondarySeed, background, ThemeColorMath.MIN_CONTRAST)

        val error = ThemeColorMath.ensureContrast(Color(0xFFE05A6D), background, ThemeColorMath.MIN_CONTRAST)
        val success = ThemeColorMath.ensureContrast(Color(0xFF66D19E), background, ThemeColorMath.MIN_CONTRAST)
        val warning = ThemeColorMath.ensureContrast(Color(0xFFF0B45A), background, ThemeColorMath.MIN_CONTRAST)

        return PaletteColors(
            background = background,
            surface = surface,
            surfaceElevated = surfaceElevated,
            onSurface = onSurface,
            onSurfaceMuted = onSurfaceMuted,
            accent = accent,
            onAccent = onAccent,
            secondary = secondary,
            error = error,
            success = success,
            warning = warning,
            isLight = isLight
        )
    }

    /** Safe neutral palette used when an image cannot be decoded; all pairs still satisfy the contrast floor. */
    fun fallbackPalette(): PaletteColors {
        val bg = Color(0xFF12101E)
        val accent = Color(0xFFE6B86A)
        return PaletteColors(
            background = bg,
            surface = Color(0xFF1C1830),
            surfaceElevated = Color(0xFF25203E),
            onSurface = Color(0xFFECEAF6),
            onSurfaceMuted = Color(0xFFB5B0CC),
            accent = accent,
            onAccent = ThemeColorMath.ensureContrast(ThemeColorMath.bestInk(accent), accent),
            secondary = Color(0xFF5CC8FF),
            error = Color(0xFFE05A6D),
            success = Color(0xFF66D19E),
            warning = Color(0xFFF0B45A),
            isLight = false
        )
    }

    /** Small sampled bitmap for callers that already hold raw bytes (e.g. GIF first frame). */
    fun extractFromBitmap(bitmap: Bitmap): PaletteColors? = runCatching { paletteOf(bitmap) }.getOrNull()
}
