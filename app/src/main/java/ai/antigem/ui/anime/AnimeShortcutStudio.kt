package ai.antigem.ui.anime

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import ai.antigem.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * "2-second shortcut" studio: pick one local picture, crop it round (or rounded-square), give it a name and pin it to
 * the home screen with [ShortcutManagerCompat.requestPinShortcut]. No Activity alias, no app restart; the shortcut
 * launches [MainActivity] and uses this app's own applicationId / package.
 */
object AnimeShortcutStudio {
    private const val ICON_SIZE = 192

    /** Centre-cropped square icon with a circular or rounded-square mask; never bigger than [ICON_SIZE]. */
    fun buildIcon(source: Bitmap, circle: Boolean): Bitmap {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val sc = Canvas(square)
        sc.drawBitmap(source, -left.toFloat(), -top.toFloat(), null)
        val scaled = Bitmap.createScaledBitmap(square, ICON_SIZE, ICON_SIZE, true)
        if (scaled !== square) square.recycle()
        val out = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val rect = RectF(0f, 0f, ICON_SIZE.toFloat(), ICON_SIZE.toFloat())
        val radius = if (circle) ICON_SIZE / 2f else ICON_SIZE * 0.22f
        canvas.drawRoundRect(rect, radius, radius, paint)
        scaled.recycle()
        return out
    }

    /** Pins the shortcut; false when the launcher doesn't support pinning or Android is below 8.0. */
    fun pin(context: Context, name: String, source: Bitmap, circle: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < 26) return false
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val label = name.trim().take(28).ifBlank { "AntiGem Anime" }
        val iconBitmap = try {
            buildIcon(source, circle)
        } catch (_: Throwable) {
            source
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("anime_shortcut", true)
        }
        val info = ShortcutInfoCompat.Builder(context, "anime_shortcut_" + System.currentTimeMillis())
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(IconCompat.createWithAdaptiveBitmap(iconBitmap))
            .setIntent(intent)
            .build()
        return runCatching { ShortcutManagerCompat.requestPinShortcut(context, info, null) }.getOrDefault(false)
    }

    /** Decodes a picked picture off the main thread, downsampled to icon size so it never holds a full photo. */
    suspend fun loadBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            while (min(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 256) sample *= 2
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        } catch (_: Throwable) {
            null
        }
    }
}
