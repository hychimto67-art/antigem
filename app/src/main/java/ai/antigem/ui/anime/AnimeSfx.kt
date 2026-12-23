package ai.antigem.ui.anime

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import ai.antigem.theme.AnimeThemeEngine
import ai.antigem.theme.VaultKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

/**
 * Tiny local SFX cues (done / error) through [SoundPool]. Uses the user's imported WAV/OGG from the Local Vault when
 * present; otherwise writes two short local WAV chimes into the vault once (no download, no generated art). Muted via
 * the Anime Studio switch ([AnimeThemeEngine.setSfxMuted]).
 */
object AnimeSfx {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var pool: SoundPool? = null
    @Volatile private var doneId: Int = 0
    @Volatile private var errorId: Int = 0
    @Volatile private var loadedPaths: Pair<String?, String?>? = null

    private fun ensurePool(context: Context) {
        val app = context.applicationContext
        val donePath = AnimeThemeEngine.sfxPath(VaultKind.SFX_DONE) ?: defaultSfx(app, "chime_done.wav", 880.0, 0.22)
        val errorPath = AnimeThemeEngine.sfxPath(VaultKind.SFX_ERROR) ?: defaultSfx(app, "chime_error.wav", 196.0, 0.3)
        val key = donePath to errorPath
        if (pool != null && loadedPaths == key) return
        synchronized(this) {
            if (pool != null && loadedPaths == key) return
            try {
                pool?.release()
                val p = SoundPool.Builder()
                    .setMaxStreams(2)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .build()
                doneId = p.load(donePath, 1)
                errorId = p.load(errorPath, 1)
                pool = p
                loadedPaths = key
            } catch (_: Throwable) {
                pool = null
                loadedPaths = null
            }
        }
    }

    /** Plays a short cue; silent when muted or before the pool finished loading off the main thread. */
    fun play(context: Context, success: Boolean) {
        if (AnimeThemeEngine.state.value.sfxMuted) return
        val p = pool
        if (p == null || loadedPaths == null) {
            // never touch files or build a SoundPool on the main thread: warm up in the background, skip this cue
            preload(context)
            return
        }
        runCatching {
            val id = if (success) doneId else errorId
            if (id != 0) p.play(id, 0.7f, 0.7f, 1, 0, 1f)
        }
    }

    fun release() {
        synchronized(this) {
            runCatching { pool?.release() }
            pool = null
            loadedPaths = null
        }
    }

    /** A short local WAV chime written once into files/anime_vault/sfx; the path is returned. */
    private fun defaultSfx(context: Context, name: String, freq: Double, durationSec: Double): String {
        val dir = File(context.filesDir, "anime_vault").apply { mkdirs() }
        val file = File(dir, name)
        if (file.isFile && file.length() > 44) return file.absolutePath
        runCatching {
            val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
            val pcm = ByteArray(count * 2)
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = minOf(1.0, t / 0.01)
                val decay = (1.0 - t / durationSec).coerceIn(0.0, 1.0)
                val sample = (sin(2 * PI * freq * t) * attack * decay * 0.55 * Short.MAX_VALUE).toInt()
                pcm[i * 2] = (sample and 0xFF).toByte()
                pcm[i * 2 + 1] = ((sample shr 8) and 0xFF).toByte()
            }
            file.outputStream().use { out ->
                out.write("RIFF".toByteArray())
                out.write(intLe(36 + pcm.size))
                out.write("WAVEfmt ".toByteArray())
                out.write(intLe(16))
                out.write(shortLe(1))
                out.write(shortLe(1))
                out.write(intLe(SAMPLE_RATE))
                out.write(intLe(SAMPLE_RATE * 2))
                out.write(shortLe(2))
                out.write(shortLe(16))
                out.write("data".toByteArray())
                out.write(intLe(pcm.size))
                out.write(pcm)
            }
        }
        return file.absolutePath
    }

    private fun intLe(v: Int) = byteArrayOf((v and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte(), ((v shr 16) and 0xFF).toByte(), ((v shr 24) and 0xFF).toByte())
    private fun shortLe(v: Int) = byteArrayOf((v and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte())

    /** Warms up off the main thread so the first cue has no load hitch. */
    fun preload(context: Context) {
        val app = context.applicationContext
        scope.launch { runCatching { ensurePool(app) } }
    }
}
