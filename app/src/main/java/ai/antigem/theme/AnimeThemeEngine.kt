package ai.antigem.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.max

/** The 2D anime cel-HUD colour tokens (see DESIGN.md): immutable so Compose skips unchanged consumers. */
@Immutable
data class AnimeThemeTokens(
    val accent: Color = Color(0xFFE0574F),
    val accentSoft: Color = Color(0x47E0574F),
    val surfaceGlass: Color = Color(0xCC14161C),
    val codeBg: Color = Color(0xFF101216),
    val codeText: Color = Color(0xFFF2F4F8),
    val stateOk: Color = Color(0xFF35C27A),
    val stateWarn: Color = Color(0xFFE0A43A),
    val stateErr: Color = Color(0xFFE4574E),
    val dark: Boolean = true,
) {
    companion object {
        /** Contrast floor for every code/terminal pair, per DESIGN.md. */
        const val MIN_CONTRAST = 4.5f
    }
}

/** The active anime tokens for new HUD surfaces; defaults until a preset with a picture is applied. */
val LocalAnimeTheme = staticCompositionLocalOf { AnimeThemeTokens() }

/** Local code font chosen in Anime Studio; null = the app's monospace default. */
val LocalAnimeCodeFont = staticCompositionLocalOf<androidx.compose.ui.text.font.FontFamily?> { null }

/** One saved Local Vault preset (JSON file in files/anime_vault/presets/<id>.json). */
data class AnimePreset(
    val id: String,
    val name: String,
    val dark: Boolean,
    val backgroundFile: String?,
    val isGif: Boolean,
    val accentArgb: Long,
    val codeBgArgb: Long,
    val codeTextArgb: Long,
    val blurDp: Float,
    val surfaceOpacity: Float,
    val scrimAlpha: Float,
    val uiFontFile: String?,
    val codeFontFile: String?,
    val fontScale: Float,
) {
    fun toTokens(): AnimeThemeTokens {
        val accent = Color(accentArgb.toInt())
        val bg = Color(codeBgArgb.toInt())
        val text = Color(codeTextArgb.toInt())
        return AnimeThemeTokens(
            accent = accent,
            accentSoft = accent.copy(alpha = 0.28f),
            surfaceGlass = lerp(bg, if (dark) Color.Black else Color.White, 0.25f).copy(alpha = 0.82f),
            codeBg = bg,
            codeText = text,
            stateOk = AnimeThemeEngine.ensureContrast(if (dark) Color(0xFF35C27A) else Color(0xFF0F7A46), bg, AnimeThemeTokens.MIN_CONTRAST),
            stateWarn = AnimeThemeEngine.ensureContrast(if (dark) Color(0xFFE0A43A) else Color(0xFF8A5A00), bg, AnimeThemeTokens.MIN_CONTRAST),
            stateErr = AnimeThemeEngine.ensureContrast(if (dark) Color(0xFFE4574E) else Color(0xFFB3261E), bg, AnimeThemeTokens.MIN_CONTRAST),
            dark = dark,
        )
    }
}

/** Everything the Anime Studio UI and the wallpaper need; one StateFlow, updated off the main thread. */
data class AnimeThemeState(
    val ready: Boolean = false,
    val activePresetId: String? = null,
    val presets: List<AnimePreset> = emptyList(),
    val backgroundFile: String? = null,
    val backgroundIsGif: Boolean = false,
    val gifPath: String? = null,
    val blurDp: Float = 0f,
    val surfaceOpacity: Float = 1f,
    val scrimAlpha: Float = 0f,
    val uiFontPath: String? = null,
    val codeFontPath: String? = null,
    val fontScale: Float = 1f,
    val dark: Boolean = true,
    val tokens: AnimeThemeTokens = AnimeThemeTokens(),
    val busy: Boolean = false,
    val message: String? = null,
    val chibiEnabled: Boolean = true,
    val sfxMuted: Boolean = false,
    val chibiQuick: List<String> = listOf("studio", "webstudio", "hide"),
)

enum class VaultKind { BACKGROUND, UI_FONT, CODE_FONT, SFX_DONE, SFX_ERROR }

/**
 * Anime 2D Theme Engine + Local Vault.
 *
 * All user assets (character image/GIF, TTF/OTF fonts, SFX) are copied into files/anime_vault/ and never fetched from
 * the network. Palette extraction runs on Bitmap samples on Dispatchers.IO; the resulting tokens keep code/terminal
 * contrast >= 4.5:1 ([ensureContrast]). Presets are plain JSON files. The engine maps its palette into a custom
 * [AppTheme] so [ThemeManager]/[ThemeTerminal]/the old UI follow it, while new HUD composables read [LocalAnimeTheme].
 */
object AnimeThemeEngine {
    private const val PREFS = "anime_theme_engine"
    private const val VAULT_DIR = "anime_vault"
    private const val PRESET_DIR = "presets"
    private const val MAX_IMPORT_BYTES = 32L * 1024 * 1024

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var appContext: Context? = null
    private var prefs: android.content.SharedPreferences? = null

    private val _state = MutableStateFlow(AnimeThemeState())
    val state: StateFlow<AnimeThemeState> = _state.asStateFlow()

    private fun vaultDir(): File? = appContext?.filesDir?.let { File(it, VAULT_DIR) }
    private fun presetDir(): File? = vaultDir()?.let { File(it, PRESET_DIR) }

    /** Reads the saved selection + presets off the main thread; safe to call again. */
    @Synchronized
    fun init(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        val dark = p.getBoolean("dark", true)
        val accent = p.getLong("accent", 0xFFE0574FL)
        val codeBg = p.getLong("code_bg", 0xFF101216L)
        val codeText = p.getLong("code_text", 0xFFF2F4F8L)
        val bgName = p.getString("background", null)?.takeIf { resolveFile(it)?.isFile == true }
        val gif = p.getBoolean("is_gif", false) && bgName != null
        val state = AnimeThemeState(
            ready = false,
            activePresetId = p.getString("active_preset", null),
            backgroundFile = bgName,
            backgroundIsGif = gif,
            gifPath = if (gif) resolveFile(bgName)?.absolutePath else null,
            blurDp = p.getFloat("blur", 0f).coerceIn(0f, 24f),
            surfaceOpacity = p.getFloat("surface_opacity", 1f).coerceIn(0.2f, 1f),
            scrimAlpha = p.getFloat("scrim", 0f).coerceIn(0f, 0.85f),
            uiFontPath = p.getString("ui_font", null)?.let { resolveFile(it)?.absolutePath }?.takeIf { File(it).isFile },
            codeFontPath = p.getString("code_font", null)?.let { resolveFile(it)?.absolutePath }?.takeIf { File(it).isFile },
            fontScale = p.getFloat("font_scale", 1f).coerceIn(0.8f, 1.4f),
            dark = dark,
            tokens = tokensOf(accent, codeBg, codeText, dark),
            chibiEnabled = p.getBoolean("chibi_enabled", true),
            sfxMuted = p.getBoolean("sfx_muted", false),
            chibiQuick = p.getString("chibi_quick", "studio,webstudio,hide").orEmpty()
                .split(',').filter { it.isNotBlank() }.ifEmpty { listOf("studio", "webstudio", "hide") },
        )
        _state.value = state
        scope.launch {
            val presets = loadPresets()
            _state.value = _state.value.copy(ready = true, presets = presets)
        }
    }

    private fun resolveFile(name: String?): File? {
        if (name.isNullOrBlank()) return null
        val dir = vaultDir() ?: return null
        return File(dir, File(name).name)
    }

    private fun tokensOf(accent: Long, codeBg: Long, codeText: Long, dark: Boolean): AnimeThemeTokens {
        val cb = Color(codeBg.toInt())
        val ct = ensureContrast(Color(codeText.toInt()), cb, 7f)
        val ac = Color(accent.toInt())
        return AnimeThemeTokens(
            accent = ac,
            accentSoft = ac.copy(alpha = 0.28f),
            surfaceGlass = lerp(cb, if (dark) Color.Black else Color.White, 0.25f).copy(alpha = 0.82f),
            codeBg = cb,
            codeText = ct,
            stateOk = ensureContrast(if (dark) Color(0xFF35C27A) else Color(0xFF0F7A46), cb, AnimeThemeTokens.MIN_CONTRAST),
            stateWarn = ensureContrast(if (dark) Color(0xFFE0A43A) else Color(0xFF8A5A00), cb, AnimeThemeTokens.MIN_CONTRAST),
            stateErr = ensureContrast(if (dark) Color(0xFFE4574E) else Color(0xFFB3261E), cb, AnimeThemeTokens.MIN_CONTRAST),
            dark = dark,
        )
    }

    // ------------------------------------------------------------------ contrast helpers

    fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return if (la > lb) la / lb else lb / la
    }

    /** [fg] adjusted toward black or white until it reaches [min] contrast on [bg]. */
    fun ensureContrast(fg: Color, bg: Color, min: Float = AnimeThemeTokens.MIN_CONTRAST): Color {
        if (contrast(fg, bg) >= min) return fg
        val target = if (bg.luminance() > 0.5f) Color.Black else Color.White
        var lo = 0f
        var hi = 1f
        repeat(12) {
            val mid = (lo + hi) / 2f
            if (contrast(lerp(fg, target, mid), bg) >= min) hi = mid else lo = mid
        }
        return lerp(fg, target, hi)
    }

    // ------------------------------------------------------------------ palette from a bitmap

    private class Palette(val accent: Long, val codeBg: Long, val codeText: Long)

    /** Samples a small bitmap (never the full image) and derives a calm code surface + accent with contrast floor. */
    private fun paletteFrom(bitmap: Bitmap, dark: Boolean): Palette {
        val w = bitmap.width
        val h = bitmap.height
        val step = max(1, max(w, h) / 40)
        val buckets = HashMap<Int, LongArray>()
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = bitmap.getPixel(x, y)
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val key = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
                val acc = buckets.getOrPut(key) { LongArray(4) }
                acc[0]++
                acc[1] += r.toLong()
                acc[2] += g.toLong()
                acc[3] += b.toLong()
                x += step
            }
            y += step
        }
        var best = buckets.values.maxByOrNull { it[0] } ?: longArrayOf(1, 224, 87, 79)
        // prefer a saturated bucket when one is common enough (anime characters have a clear accent colour)
        val saturated = buckets.values.filter { a ->
            val n = a[0].coerceAtLeast(1)
            val r = a[1].toFloat() / n
            val g = a[2].toFloat() / n
            val b = a[3].toFloat() / n
            maxOf(r, g, b) - minOf(r, g, b) > 55f && a[0] * 6 >= (buckets.values.maxOfOrNull { it[0] } ?: 1)
        }.maxByOrNull { it[0] }
        if (saturated != null) best = saturated
        val n = best[0].coerceAtLeast(1)
        val dominant = Color((best[1] / n).toInt(), (best[2] / n).toInt(), (best[3] / n).toInt())
        val board = if (dark) Color(0xFF0E1015) else Color(0xFFF7F4EE)
        val accent = ensureContrast(dominant, board, AnimeThemeTokens.MIN_CONTRAST)
        val codeBg = lerp(dominant, board, 0.82f)
        val codeText = ensureContrast(if (dark) Color(0xFFF3F5FA) else Color(0xFF15171C), codeBg, 7f)
        return Palette(argb(accent), argb(codeBg), argb(codeText))
    }

    private fun argb(c: Color): Long = c.toArgb().toLong() and 0xFFFFFFFFL

    private fun decodeSample(file: File): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 96 || bounds.outHeight / (sample * 2) >= 96) sample *= 2
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (_: Throwable) {
            null
        }
    }

    // ------------------------------------------------------------------ vault import

    /** Copies [uri] into the Local Vault off the main thread, then updates state. Null = ok, else an error message. */
    suspend fun importFromUri(context: Context, uri: Uri, kind: VaultKind): String? {
        update { it.copy(busy = true, message = null) }
        val result = withContext(Dispatchers.IO) {
            try {
                val dir = vaultDir() ?: return@withContext "the app is not ready yet"
                dir.mkdirs()
                val cr = context.contentResolver
                val mime = runCatching { cr.getType(uri) }.getOrNull().orEmpty()
                val ext = extensionFor(mime, uri, kind)
                val name = when (kind) {
                    VaultKind.BACKGROUND -> "bg_${UUID.randomUUID().toString().take(8)}.$ext"
                    VaultKind.UI_FONT -> "ui_${UUID.randomUUID().toString().take(8)}.$ext"
                    VaultKind.CODE_FONT -> "code_${UUID.randomUUID().toString().take(8)}.$ext"
                    VaultKind.SFX_DONE -> "done_${UUID.randomUUID().toString().take(8)}.$ext"
                    VaultKind.SFX_ERROR -> "error_${UUID.randomUUID().toString().take(8)}.$ext"
                }
                val target = File(dir, name)
                cr.openInputStream(uri)?.use { input ->
                    target.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read < 0) break
                            total += read
                            if (total > MAX_IMPORT_BYTES) {
                                target.delete()
                                return@withContext "the file is too big (over 32 MB)"
                            }
                            out.write(buf, 0, read)
                        }
                    }
                } ?: return@withContext "the file could not be opened"
                if (target.length() <= 0L) {
                    target.delete()
                    return@withContext "the file is empty"
                }
                val gif = kind == VaultKind.BACKGROUND && (mime == "image/gif" || ext == "gif")
                when (kind) {
                    VaultKind.BACKGROUND -> {
                        val palette = decodeSample(target)?.let { paletteFrom(it, _state.value.dark) }
                        val old = _state.value
                        val accent = palette?.accent ?: argb(old.tokens.accent)
                        val codeBg = palette?.codeBg ?: argb(old.tokens.codeBg)
                        val codeText = palette?.codeText ?: argb(old.tokens.codeText)
                        update {
                            it.copy(
                                backgroundFile = name,
                                backgroundIsGif = gif,
                                gifPath = if (gif) target.absolutePath else null,
                                tokens = tokensOf(accent, codeBg, codeText, it.dark),
                                activePresetId = null,
                            )
                        }
                        withContext(Dispatchers.Main) {
                            runCatching { ChatWallpaper.setAnimeBackground(target, gif) }
                        }
                    }
                    VaultKind.UI_FONT -> update { it.copy(uiFontPath = target.absolutePath) }
                    VaultKind.CODE_FONT -> update { it.copy(codeFontPath = target.absolutePath) }
                    VaultKind.SFX_DONE, VaultKind.SFX_ERROR -> {
                        rememberSfx(kind, target.absolutePath)
                        update { it.copy(message = target.absolutePath) }
                    }
                }
                persist()
                null
            } catch (e: Throwable) {
                "could not import: ${e.message ?: e.javaClass.simpleName}"
            }
        }
        update { it.copy(busy = false, message = result ?: it.message) }
        return result
    }

    private fun extensionFor(mime: String, uri: Uri, kind: VaultKind): String {
        val fromMime = when {
            mime.contains("gif") -> "gif"
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
            mime.contains("ttf") -> "ttf"
            mime.contains("otf") -> "otf"
            mime.contains("wav") -> "wav"
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("ogg") -> "ogg"
            else -> null
        }
        if (fromMime != null) return fromMime
        val path = runCatching { uri.lastPathSegment }.getOrNull().orEmpty()
        val ext = path.substringAfterLast('.', "").lowercase()
        if (ext in setOf("jpg", "jpeg", "png", "webp", "gif", "ttf", "otf", "wav", "mp3", "ogg")) return if (ext == "jpeg") "jpg" else ext
        return when (kind) {
            VaultKind.BACKGROUND -> "img"
            VaultKind.UI_FONT, VaultKind.CODE_FONT -> "ttf"
            VaultKind.SFX_DONE, VaultKind.SFX_ERROR -> "wav"
        }
    }

    /** Imports a preset JSON file from [uri] into the vault's presets folder; null = ok, else error. */
    suspend fun importPreset(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return@withContext "the file could not be opened"
            val o = JSONObject(text)
            val preset = presetFromJson(o) ?: return@withContext "not an Anime Studio preset"
            val dir = presetDir() ?: return@withContext "the app is not ready yet"
            dir.mkdirs()
            File(dir, preset.id.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".json").writeText(presetToJson(preset).toString(2))
            refreshPresets()
            null
        } catch (e: Throwable) {
            "could not import preset: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    // ------------------------------------------------------------------ settings / presets

    fun setDark(dark: Boolean) {
        val old = _state.value
        if (old.dark == dark) return
        update { it.copy(dark = dark, tokens = tokensOf(argb(it.tokens.accent), argb(it.tokens.codeBg), argb(it.tokens.codeText), dark)) }
        persist()
    }

    fun setBlur(dp: Float) {
        val v = dp.coerceIn(0f, 24f)
        update { it.copy(blurDp = v) }
        persist()
        scope.launch {
            withContext(Dispatchers.Main) { runCatching { ChatWallpaper.changeBlur(v) } }
        }
    }

    fun setSurfaceOpacity(f: Float) {
        val v = f.coerceIn(0.2f, 1f)
        update { it.copy(surfaceOpacity = v) }
        persist()
        scope.launch { withContext(Dispatchers.Main) { runCatching { ChatWallpaper.changeSurfaceOpacity(v) } } }
    }

    fun setScrim(f: Float) {
        val v = f.coerceIn(0f, 0.85f)
        update { it.copy(scrimAlpha = v) }
        persist()
        scope.launch { withContext(Dispatchers.Main) { runCatching { ChatWallpaper.changeScrim(v) } } }
    }

    fun setChibiEnabled(on: Boolean) {
        update { it.copy(chibiEnabled = on) }
        persist()
    }

    fun setSfxMuted(muted: Boolean) {
        update { it.copy(sfxMuted = muted) }
        persist()
    }

    fun setChibiQuick(keys: List<String>) {
        val clean = keys.filter { it in setOf("studio", "webstudio", "hide") }.distinct()
        update { it.copy(chibiQuick = clean) }
        persist()
    }

    fun setFontScale(f: Float) {
        val v = f.coerceIn(0.8f, 1.4f)
        update { it.copy(fontScale = v) }
        persist()
    }

    fun clearBackground() {
        update { it.copy(backgroundFile = null, backgroundIsGif = false, gifPath = null) }
        persist()
        scope.launch { withContext(Dispatchers.Main) { runCatching { ChatWallpaper.clearAnimeBackground() } } }
    }

    /** Saves the current selection as a named preset (JSON) and makes it active. */
    fun savePreset(name: String) {
        val clean = name.trim().take(32).ifBlank { "Anime preset" }
        val s = _state.value
        val preset = AnimePreset(
            id = "preset_" + clean.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24).ifBlank { UUID.randomUUID().toString().take(6) },
            name = clean,
            dark = s.dark,
            backgroundFile = s.backgroundFile,
            isGif = s.backgroundIsGif,
            accentArgb = argb(s.tokens.accent),
            codeBgArgb = argb(s.tokens.codeBg),
            codeTextArgb = argb(s.tokens.codeText),
            blurDp = s.blurDp,
            surfaceOpacity = s.surfaceOpacity,
            scrimAlpha = s.scrimAlpha,
            uiFontFile = s.uiFontPath?.let { File(it).name },
            codeFontFile = s.codeFontPath?.let { File(it).name },
            fontScale = s.fontScale,
        )
        scope.launch(Dispatchers.IO) {
            try {
                val dir = presetDir() ?: return@launch
                dir.mkdirs()
                File(dir, preset.id + ".json").writeText(presetToJson(preset).toString(2))
                val list = loadPresets()
                update { it.copy(activePresetId = preset.id, presets = list) }
                persist()
            } catch (_: Throwable) {
            }
        }
    }

    fun applyPreset(id: String) {
        val preset = _state.value.presets.firstOrNull { it.id == id } ?: return
        val bgFile = resolveFile(preset.backgroundFile)?.takeIf { it.isFile }
        val bgName = bgFile?.name
        val gif = preset.isGif && bgFile != null
        val uiFont = resolveFile(preset.uiFontFile)?.absolutePath?.takeIf { File(it).isFile }
        val codeFont = resolveFile(preset.codeFontFile)?.absolutePath?.takeIf { File(it).isFile }
        update {
            it.copy(
                activePresetId = preset.id,
                dark = preset.dark,
                backgroundFile = bgName,
                backgroundIsGif = gif,
                gifPath = if (gif) bgFile?.absolutePath else null,
                blurDp = preset.blurDp,
                surfaceOpacity = preset.surfaceOpacity,
                scrimAlpha = preset.scrimAlpha,
                uiFontPath = uiFont,
                codeFontPath = codeFont,
                fontScale = preset.fontScale,
                tokens = preset.toTokens(),
            )
        }
        persist()
        scope.launch {
            withContext(Dispatchers.Main) {
                runCatching {
                    if (bgFile != null) ChatWallpaper.setAnimeBackground(bgFile, gif) else ChatWallpaper.clearAnimeBackground()
                    ChatWallpaper.changeBlur(preset.blurDp)
                    ChatWallpaper.changeSurfaceOpacity(preset.surfaceOpacity)
                    ChatWallpaper.changeScrim(preset.scrimAlpha)
                }
            }
        }
    }

    fun deletePreset(id: String) {
        scope.launch(Dispatchers.IO) {
            runCatching { File(presetDir(), id.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".json").delete() }
            val list = loadPresets()
            update { it.copy(presets = list, activePresetId = it.activePresetId?.takeIf { p -> p != id }) }
            persist()
        }
    }

    private fun refreshPresets() {
        update { it.copy(presets = loadPresets()) }
    }

    /** Maps the active palette into a custom [AppTheme], saves it and selects it (ThemeManager stays the source of colours). */
    fun applyToAppTheme() {
        val s = _state.value
        val dark = s.dark
        val accent = s.tokens.accent
        val bg = s.tokens.codeBg
        val fg = s.tokens.codeText
        val onAccent = ensureContrast(if (dark) Color.Black else Color.White, accent, AnimeThemeTokens.MIN_CONTRAST)
        val container = lerp(bg, accent, 0.28f)
        val map = LinkedHashMap<String, Long>()
        map["primary"] = argb(accent)
        map["on_primary"] = argb(onAccent)
        map["primary_container"] = argb(container)
        map["on_primary_container"] = argb(ensureContrast(fg, container))
        map["secondary"] = argb(lerp(accent, bg, 0.35f))
        map["on_secondary"] = argb(ensureContrast(fg, lerp(accent, bg, 0.35f)))
        map["secondary_container"] = argb(lerp(bg, accent, 0.18f))
        map["on_secondary_container"] = argb(ensureContrast(fg, lerp(bg, accent, 0.18f)))
        map["background"] = argb(bg)
        map["on_background"] = argb(fg)
        map["surface"] = argb(bg)
        map["on_surface"] = argb(fg)
        map["surface_variant"] = argb(lerp(bg, if (dark) Color.White else Color.Black, 0.08f))
        map["on_surface_variant"] = argb(ensureContrast(lerp(fg, bg, 0.28f), lerp(bg, if (dark) Color.White else Color.Black, 0.08f)))
        map["code_bg"] = argb(bg)
        map["code_text"] = argb(fg)
        map["terminal_bg"] = argb(bg)
        map["terminal_fg"] = argb(fg)
        map["success"] = argb(s.tokens.stateOk)
        map["warning"] = argb(s.tokens.stateWarn)
        map["danger"] = argb(s.tokens.stateErr)
        map["error"] = argb(s.tokens.stateErr)
        map["card"] = argb(lerp(bg, if (dark) Color.White else Color.Black, 0.07f))
        val id = "anime_studio_" + (s.activePresetId ?: "live").replace(Regex("[^a-zA-Z0-9_]"), "_")
        val theme = ThemeManager.saveCustom(
            AppTheme(
                id = id,
                name = "Anime Studio",
                dark = dark,
                about = "Palette from the Anime Studio Local Vault (contrast floor 4.5:1)",
                base = BuiltInThemes.default(dark).id,
                colors = map,
            )
        )
        ThemeManager.select(theme)
    }

    // ------------------------------------------------------------------ JSON + persistence

    private fun presetToJson(p: AnimePreset): JSONObject = JSONObject().apply {
        put("id", p.id); put("name", p.name); put("dark", p.dark)
        put("background", p.backgroundFile ?: JSONObject.NULL)
        put("gif", p.isGif)
        put("accent", hex(p.accentArgb)); put("code_bg", hex(p.codeBgArgb)); put("code_text", hex(p.codeTextArgb))
        put("blur", p.blurDp.toDouble()); put("surface_opacity", p.surfaceOpacity.toDouble()); put("scrim", p.scrimAlpha.toDouble())
        put("ui_font", p.uiFontFile ?: JSONObject.NULL); put("code_font", p.codeFontFile ?: JSONObject.NULL)
        put("font_scale", p.fontScale.toDouble())
    }

    private fun presetFromJson(o: JSONObject): AnimePreset? {
        val name = o.optString("name").trim().ifBlank { return null }
        val id = o.optString("id").trim().ifBlank { "preset_" + UUID.randomUUID().toString().take(8) }
        return AnimePreset(
            id = id.replace(Regex("[^a-zA-Z0-9_-]"), "_"),
            name = name.take(40),
            dark = o.optBoolean("dark", true),
            backgroundFile = o.optString("background").takeIf { it.isNotBlank() && it != "null" }?.let { File(it).name },
            isGif = o.optBoolean("gif", false),
            accentArgb = parseHex(o.optString("accent")) ?: 0xFFE0574FL,
            codeBgArgb = parseHex(o.optString("code_bg")) ?: 0xFF101216L,
            codeTextArgb = parseHex(o.optString("code_text")) ?: 0xFFF2F4F8L,
            blurDp = o.optDouble("blur", 0.0).toFloat().coerceIn(0f, 24f),
            surfaceOpacity = o.optDouble("surface_opacity", 1.0).toFloat().coerceIn(0.2f, 1f),
            scrimAlpha = o.optDouble("scrim", 0.0).toFloat().coerceIn(0f, 0.85f),
            uiFontFile = o.optString("ui_font").takeIf { it.isNotBlank() && it != "null" }?.let { File(it).name },
            codeFontFile = o.optString("code_font").takeIf { it.isNotBlank() && it != "null" }?.let { File(it).name },
            fontScale = o.optDouble("font_scale", 1.0).toFloat().coerceIn(0.8f, 1.4f),
        )
    }

    private fun hex(v: Long): String = String.format("#%06X", v and 0xFFFFFFL)

    private fun parseHex(s: String?): Long? {
        val t = s?.trim()?.removePrefix("#") ?: return null
        if (t.length != 6) return null
        return runCatching { 0xFF000000L or t.toLong(16) }.getOrNull()
    }

    private fun loadPresets(): List<AnimePreset> {
        val dir = presetDir() ?: return emptyList()
        return runCatching {
            dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.mapNotNull { f -> runCatching { presetFromJson(JSONObject(f.readText())) }.getOrNull() }
                ?.sortedBy { it.name.lowercase() }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    private fun persist() {
        val p = prefs ?: return
        val s = _state.value
        p.edit()
            .putString("active_preset", s.activePresetId)
            .putBoolean("dark", s.dark)
            .putLong("accent", argb(s.tokens.accent))
            .putLong("code_bg", argb(s.tokens.codeBg))
            .putLong("code_text", argb(s.tokens.codeText))
            .putString("background", s.backgroundFile)
            .putBoolean("is_gif", s.backgroundIsGif)
            .putFloat("blur", s.blurDp)
            .putFloat("surface_opacity", s.surfaceOpacity)
            .putFloat("scrim", s.scrimAlpha)
            .putString("ui_font", s.uiFontPath?.let { File(it).name })
            .putString("code_font", s.codeFontPath?.let { File(it).name })
            .putFloat("font_scale", s.fontScale)
            .putBoolean("chibi_enabled", s.chibiEnabled)
            .putBoolean("sfx_muted", s.sfxMuted)
            .putString("chibi_quick", s.chibiQuick.joinToString(","))
            .apply()
    }

    /** Updates state from any thread without losing concurrent changes. */
    @Synchronized
    private fun update(transform: (AnimeThemeState) -> AnimeThemeState) {
        _state.value = transform(_state.value)
    }

    /** Keeps only the newest SFX path for a kind in the state message (Phase 2 SoundPool reads it back). */
    fun rememberSfx(kind: VaultKind, path: String) {
        val p = prefs ?: return
        p.edit().putString(if (kind == VaultKind.SFX_DONE) "sfx_done" else "sfx_error", path).apply()
    }

    fun sfxPath(kind: VaultKind): String? =
        prefs?.getString(if (kind == VaultKind.SFX_DONE) "sfx_done" else "sfx_error", null)?.takeIf { File(it).isFile }

    // Convenience for the engine state saved preset id check
    fun presetById(id: String?): AnimePreset? = id?.let { pid -> _state.value.presets.firstOrNull { it.id == pid } }

    /** Absolute path of the current vault background, or null when none is set / the file vanished. */
    fun backgroundPath(): String? = resolveFile(_state.value.backgroundFile)?.takeIf { it.isFile }?.absolutePath
}
