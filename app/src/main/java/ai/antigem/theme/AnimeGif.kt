package ai.antigem.theme

import android.graphics.Movie
import android.os.SystemClock
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/** Shared flag: a WebView (browser or WebDevStudio) is on screen, so animated backgrounds pause. */
object AnimePauseBus {
    val webViewActive = mutableStateOf(false)
}

/** One decoded GIF at a time: a new path drops the old Movie (its encoded bytes) so memory never piles up. */
private object GifMovies {
    @Volatile private var path: String? = null
    @Volatile private var movie: Movie? = null

    @Suppress("DEPRECATION")
    suspend fun load(newPath: String): Movie? {
        movie?.takeIf { path == newPath }?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            runCatching { Movie.decodeFile(newPath) }.getOrNull()
        }
        if (loaded != null) {
            path = newPath
            movie = loaded
        }
        return loaded
    }
}

/**
 * The Local Vault GIF background, drawn with [Movie] (works from API 24, no extra dependency, no Bitmap copies per
 * frame). The frame is chosen from elapsed time; while [ChatWallpaper.isPaused] (keyboard/WebView active) no frame
 * loop runs and the last frame stays. Drawn under the theme's fade + scrim like any other picture.
 */
@Suppress("DEPRECATION")
@Composable
fun Modifier.animeGifWallpaper(): Modifier {
    val path = ChatWallpaper.gifPath ?: return this
    val paused = ChatWallpaper.isPaused || ChatWallpaper.motionReduced
    val movie by produceState<Movie?>(initialValue = null, key1 = path) {
        value = GifMovies.load(path)
    }
    val elapsedMs = remember(movie) { mutableLongStateOf(0L) }
    LaunchedEffect(movie, paused) {
        if (movie == null || paused) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedMs.longValue += ((now - last) / 1_000_000L).coerceAtLeast(0L)
            last = now
        }
    }
    val base = MaterialTheme.colorScheme.background
    val text = MaterialTheme.colorScheme.onBackground
    // same readability floor as static wallpapers: the theme's background over the GIF never goes below minFade
    val fade = maxOf(ChatWallpaper.fade, ChatWallpaper.minFade(base, text))
    val scrim = ChatWallpaper.scrimAlpha
    return this.then(Modifier.drawBehind {
        drawRect(base)
        val m = movie ?: return@drawBehind
        val duration = m.duration().coerceAtLeast(1)
        val time = (elapsedMs.longValue % duration).toInt()
        m.setTime(time)
        val mw = m.width().coerceAtLeast(1).toFloat()
        val mh = m.height().coerceAtLeast(1).toFloat()
        val scale = max(size.width / mw, size.height / mh)
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.translate((size.width - mw * scale) / 2f, (size.height - mh * scale) / 2f)
            native.scale(scale, scale)
            m.draw(native, 0f, 0f)
            native.restore()
        }
        if (fade > 0f) drawRect(base.copy(alpha = fade))
        if (scrim > 0f) drawRect(Color.Black.copy(alpha = scrim))
    })
}
