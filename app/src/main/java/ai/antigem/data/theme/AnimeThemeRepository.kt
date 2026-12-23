package ai.antigem.data.theme

import ai.antigem.anime.contract.AnimeThemeActions
import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.AnimeThemeRepositoryContract
import ai.antigem.anime.contract.PaletteColors
import ai.antigem.anime.contract.SavedThemePreset
import ai.antigem.anime.contract.WallpaperConfig
import ai.antigem.theme.ChatWallpaper
import ai.antigem.ui.theme.anime.AnimeStylePresets
import android.content.Context
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Persistent Full Topping theme store.
 *
 * - Config and presets live in SharedPreferences as validated JSON (same prefs the rest of the app uses).
 * - Wallpapers are copied into `filesDir/theme/` so the user's picture survives restarts without relying on a
 *   temporary `content://` grant; max 24 MB, atomically renamed, every decode/allocation wrapped.
 * - Palette extraction, file IO and JSON validation run on [Dispatchers.IO]; UI state is exposed as [StateFlow].
 * - When a picture is selected, the existing [ChatWallpaper] pipeline is refreshed so the rest of AntiGem follows.
 */
object AnimeThemeRepository : AnimeThemeRepositoryContract, AnimeThemeActions {

    private const val PREFS_NAME = "anime_theme_repository"
    private const val KEY_CONFIG = "config_json"
    private const val KEY_PRESETS = "presets_json"
    private const val THEME_DIR = "theme"
    private const val MAX_WALLPAPER_BYTES = 24L * 1024 * 1024
    private const val MAX_IMPORT_CHARS = 256 * 1024

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var appContext: Context? = null
    @Volatile private var prefs: SharedPreferences? = null
    private val initLock = Any()
    @Volatile private var sideEffectJob: Job? = null
    @Volatile private var wallpaperJob: Job? = null

    private val _config = MutableStateFlow(AnimeThemeConfig())
    override val config: StateFlow<AnimeThemeConfig> = _config.asStateFlow()

    private val _extractedWallpaperPalette = MutableStateFlow<PaletteColors?>(null)
    override val extractedWallpaperPalette: StateFlow<PaletteColors?> = _extractedWallpaperPalette.asStateFlow()

    private val _savedPresets = MutableStateFlow<List<SavedThemePreset>>(emptyList())
    override val savedPresets: StateFlow<List<SavedThemePreset>> = _savedPresets.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    /** Safe to call from every entry point; loads saved state once on [Dispatchers.IO]. */
    fun init(context: Context) {
        if (appContext != null) return
        synchronized(initLock) {
            if (appContext != null) return
            val app = context.applicationContext
            appContext = app
            prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        scope.launch { loadFromDisk() }
    }

    private fun themeDir(): File? {
        val ctx = appContext ?: return null
        return File(ctx.filesDir, THEME_DIR).apply { mkdirs() }
    }

    private suspend fun loadFromDisk() {
        val p = prefs ?: return
        val rawConfig = runCatching { p.getString(KEY_CONFIG, null) }.getOrNull()
        val loaded = rawConfig?.let { AnimeThemeJson.decodeOrNull(it) } ?: AnimeThemeConfig()
        val current = sanitizeAgainstStorage(loaded)
        val presets = AnimeThemeJson.decodePresets(runCatching { p.getString(KEY_PRESETS, null) }.getOrNull())
        _config.value = current
        _savedPresets.value = presets
        _ready.value = true
        if (current.wallpaper.uri != null) {
            scope.launch { extractPaletteFor(current.wallpaper.uri) }
        } else if (current.characterBackdrop.customCharacterUri != null) {
            scope.launch { extractPaletteFor(current.characterBackdrop.customCharacterUri) }
        }
        // Only touch the legacy ChatWallpaper state when the Full Topping config actually existed on disk;
        // a first launch must not wipe the user's existing wallpaper/theme choice.
        if (rawConfig != null) {
            if (current.wallpaper.uri != null) applyWallpaperAsync(current)
            scheduleStyleEffects(old = null, new = current)
        }
    }

    private fun sanitizeAgainstStorage(config: AnimeThemeConfig): AnimeThemeConfig {
        val clean = AnimeThemeJson.sanitize(config)
        val dir = themeDir()
        val uri = clean.wallpaper.uri?.let { path ->
            val file = runCatching { File(path).canonicalFile }.getOrNull()
            if (dir != null && file != null && file.isFile && isInsideThemeDir(dir, file)) file.absolutePath else null
        }
        val charUri = clean.characterBackdrop.customCharacterUri?.let { path ->
            val file = runCatching { File(path).canonicalFile }.getOrNull()
            if (dir != null && file != null && file.isFile && isInsideThemeDir(dir, file)) file.absolutePath else null
        }
        return clean.copy(
            wallpaper = clean.wallpaper.copy(
                uri = uri,
                isGif = uri != null && clean.wallpaper.isGif
            ),
            characterBackdrop = clean.characterBackdrop.copy(
                customCharacterUri = charUri,
                customCharacterIsGif = charUri != null && clean.characterBackdrop.customCharacterIsGif
            )
        )
    }

    private fun isInsideThemeDir(dir: File, file: File): Boolean {
        val root = runCatching { dir.canonicalPath }.getOrNull() ?: return false
        val path = runCatching { file.canonicalPath }.getOrNull() ?: return false
        return path == root || path.startsWith(root + File.separator)
    }

    // ------------------------------------------------------------------ config

    /** Called by every UI control; clamps values, validates the wallpaper path, persists and applies side effects. */
    fun updateConfig(newConfig: AnimeThemeConfig) {
        val clean = sanitizeAgainstStorage(newConfig)
        val old = synchronized(this) {
            val current = _config.value
            if (current == clean) return
            _config.value = clean
            current
        }
        persist()
        if (wallpaperChanged(old, clean, force = false)) applyWallpaperAsync(clean)
        scheduleStyleEffects(old, clean)
    }

    override fun onConfigChange(newConfig: AnimeThemeConfig) = updateConfig(newConfig)

    private fun wallpaperChanged(old: AnimeThemeConfig?, new: AnimeThemeConfig, force: Boolean): Boolean =
        force || old == null ||
            old.wallpaper.uri != new.wallpaper.uri ||
            old.wallpaper.isGif != new.wallpaper.isGif

    /** Wallpaper swaps are applied immediately (cancelling any older swap so a stale file can't win). */
    private fun applyWallpaperAsync(config: AnimeThemeConfig) {
        wallpaperJob?.cancel()
        wallpaperJob = scope.launch {
            withContext(Dispatchers.Main.immediate) {
                runCatching {
                    val file = config.wallpaper.uri?.let { File(it) }?.takeIf { it.isFile }
                    if (file != null) {
                        ChatWallpaper.setAnimeBackground(file, config.wallpaper.isGif)
                        ChatWallpaper.changeBlur(config.wallpaper.blurRadiusDp)
                    } else {
                        ChatWallpaper.clearAnimeBackground()
                    }
                }
            }
        }
    }

    /** Slider drags emit many config updates; coalesce the cheap ChatWallpaper updates to keep 60fps. */
    private fun scheduleStyleEffects(old: AnimeThemeConfig?, new: AnimeThemeConfig) {
        sideEffectJob?.cancel()
        sideEffectJob = scope.launch {
            delay(90)
            withContext(Dispatchers.Main.immediate) {
                runCatching {
                    if (old?.reduceMotion != new.reduceMotion || old == null) {
                        ChatWallpaper.setMotionReduced(new.reduceMotion)
                    }
                    if (old?.wallpaper?.blurRadiusDp != new.wallpaper.blurRadiusDp || old == null) {
                        ChatWallpaper.changeBlur(new.wallpaper.blurRadiusDp)
                    }
                    if (old?.wallpaper?.scrimAlpha != new.wallpaper.scrimAlpha || old == null) {
                        ChatWallpaper.changeScrim(new.wallpaper.scrimAlpha)
                    }
                    if (old?.surfaceOpacity != new.surfaceOpacity || old == null) {
                        ChatWallpaper.changeSurfaceOpacity(new.surfaceOpacity)
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ wallpaper

    /** Copies the picked `content://` picture into `filesDir/theme/`, then updates config + extracts its palette. */
    fun pickWallpaper(context: Context, uri: Uri, gif: Boolean) {
        init(context)
        scope.launch {
            _lastError.value = null
            val result = importWallpaperBlocking(context, uri, gif)
            result.onFailure { error ->
                _lastError.value = error.message ?: "Không đọc được ảnh nền"
            }
        }
    }

    override fun onPickStaticWallpaper() = Unit // wired by the Compose host with a SAF launcher
    override fun onPickGifWallpaper() = Unit
    override fun onPickCharacterArt() = Unit

    /** Copies the picked local PNG/WebP/GIF character cutout into `filesDir/theme/` and extracts its palette. */
    fun pickCharacterArt(context: Context, uri: Uri) {
        init(context)
        scope.launch {
            _lastError.value = null
            val result = importCharacterArtBlocking(context, uri)
            result.onFailure { error ->
                _lastError.value = error.message ?: "Không đọc được ảnh nhân vật"
            }
        }
    }

    private suspend fun importCharacterArtBlocking(context: Context, uri: Uri): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val dir = themeDir() ?: return@withContext Result.failure(IllegalStateException("App chưa sẵn sàng"))
                val resolver = context.contentResolver
                val mime = runCatching { resolver.getType(uri) }.getOrNull().orEmpty().lowercase()
                val ext = extensionFor(mime, uri)
                val isGif = mime == "image/gif" || ext == "gif"
                val name = "character_${UUID.randomUUID().toString().take(8)}.$ext"
                val target = File(dir, name)
                val tmp = File(dir, name + ".tmp")
                var total = 0L
                resolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_WALLPAPER_BYTES) {
                                tmp.delete()
                                return@withContext Result.failure(IllegalStateException("Ảnh vượt quá 24 MB"))
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Không mở được tệp ảnh nhân vật"))

                if (total <= 0L) {
                    tmp.delete()
                    return@withContext Result.failure(IllegalStateException("Tệp ảnh rỗng"))
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tmp.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    tmp.delete()
                    return@withContext Result.failure(IllegalStateException("Tệp không phải ảnh hợp lệ"))
                }
                if (!tmp.renameTo(target)) {
                    target.delete()
                    if (!tmp.renameTo(target)) {
                        tmp.delete()
                        return@withContext Result.failure(IllegalStateException("Không lưu được ảnh nhân vật"))
                    }
                }
                val oldPath = _config.value.characterBackdrop.customCharacterUri
                val nextBackdrop = _config.value.characterBackdrop.copy(
                    enabled = true,
                    customCharacterUri = target.absolutePath,
                    customCharacterIsGif = isGif
                )
                val clean = sanitizeAgainstStorage(_config.value.copy(characterBackdrop = nextBackdrop))
                synchronized(this) { _config.value = clean }
                persist()
                if (!oldPath.isNullOrBlank() && oldPath != target.absolutePath) {
                    val oldFile = runCatching { File(oldPath).canonicalFile }.getOrNull()
                    if (oldFile != null && dir.exists() && isInsideThemeDir(dir, oldFile)) {
                        runCatching { oldFile.delete() }
                    }
                }
                scope.launch { extractPaletteFor(target.absolutePath) }
                Result.success(target)
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    fun clearCharacterArt() {
        val old = _config.value
        val oldPath = old.characterBackdrop.customCharacterUri
        val clean = old.copy(
            characterBackdrop = old.characterBackdrop.copy(
                customCharacterUri = null,
                customCharacterIsGif = false
            )
        )
        synchronized(this) {
            if (_config.value == clean) return
            _config.value = clean
        }
        persist()
        val dir = themeDir()
        if (!oldPath.isNullOrBlank() && dir != null) {
            val file = runCatching { File(oldPath).canonicalFile }.getOrNull()
            if (file != null && isInsideThemeDir(dir, file)) {
                scope.launch(Dispatchers.IO) { runCatching { file.delete() } }
            }
        }
    }

    override fun onClearCharacterArt() = clearCharacterArt()

    private suspend fun importWallpaperBlocking(context: Context, uri: Uri, gifRequested: Boolean): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val dir = themeDir() ?: return@withContext Result.failure(IllegalStateException("App chưa sẵn sàng"))
                val resolver = context.contentResolver
                val mime = runCatching { resolver.getType(uri) }.getOrNull().orEmpty().lowercase()
                val ext = extensionFor(mime, uri)
                val isGif = gifRequested || mime == "image/gif" || ext == "gif"
                val name = "wallpaper_${UUID.randomUUID().toString().take(8)}.$ext"
                val target = File(dir, name)
                val tmp = File(dir, name + ".tmp")
                var total = 0L
                resolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_WALLPAPER_BYTES) {
                                tmp.delete()
                                return@withContext Result.failure(IllegalStateException("Ảnh vượt quá 24 MB"))
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Không mở được tệp ảnh"))

                if (total <= 0L) {
                    tmp.delete()
                    return@withContext Result.failure(IllegalStateException("Tệp ảnh rỗng"))
                }
                // Validate the image header before replacing the current wallpaper.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tmp.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    tmp.delete()
                    return@withContext Result.failure(IllegalStateException("Tệp không phải ảnh hợp lệ"))
                }
                if (!tmp.renameTo(target)) {
                    target.delete()
                    if (!tmp.renameTo(target)) {
                        tmp.delete()
                        return@withContext Result.failure(IllegalStateException("Không lưu được ảnh nền"))
                    }
                }
                val oldPath = _config.value.wallpaper.uri

                val newWallpaper = _config.value.wallpaper.copy(
                    uri = target.absolutePath,
                    isGif = isGif
                )
                val clean = sanitizeAgainstStorage(_config.value.copy(wallpaper = newWallpaper))
                val oldConfig = synchronized(this) {
                    val previous = _config.value
                    _config.value = clean
                    previous
                }
                persist()
                // Only delete the old file after the new config has been committed.
                if (!oldPath.isNullOrBlank() && oldPath != target.absolutePath) {
                    val oldFile = runCatching { File(oldPath).canonicalFile }.getOrNull()
                    if (oldFile != null && dir.exists() && isInsideThemeDir(dir, oldFile)) {
                        runCatching { oldFile.delete() }
                    }
                }
                _extractedWallpaperPalette.value = null
                scope.launch { extractPaletteFor(target.absolutePath) }
                applyWallpaperAsync(clean)
                scheduleStyleEffects(old = oldConfig, new = clean)
                Result.success(target)
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    private fun extensionFor(mime: String, uri: Uri): String {
        return when {
            mime.contains("gif") -> "gif"
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("bmp") -> "bmp"
            mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
            else -> {
                val path = runCatching { uri.lastPathSegment }.getOrNull().orEmpty()
                val ext = path.substringAfterLast('.', "").lowercase()
                if (ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")) {
                    if (ext == "jpeg") "jpg" else ext
                } else {
                    "img"
                }
            }
        }
    }

    private suspend fun extractPaletteFor(path: String) {
        val file = runCatching { File(path) }.getOrNull() ?: return
        val palette = ThemePaletteExtractor.extractFromFile(file)
        // Ignore the result if the user replaced/cleared the wallpaper while extraction was running.
        val currentPath = _config.value.wallpaper.uri
        val currentCharPath = _config.value.characterBackdrop.customCharacterUri
        if (currentPath == path || currentCharPath == path) {
            _extractedWallpaperPalette.value = palette
        }
    }

    fun clearWallpaper() {
        val old = _config.value
        val oldPath = old.wallpaper.uri
        val clean = old.copy(
            wallpaper = old.wallpaper.copy(uri = null, isGif = false)
        )
        synchronized(this) {
            if (_config.value == clean) return
            _config.value = clean
        }
        _extractedWallpaperPalette.value = null
        persist()
        val dir = themeDir()
        if (!oldPath.isNullOrBlank() && dir != null) {
            val file = runCatching { File(oldPath).canonicalFile }.getOrNull()
            if (file != null && isInsideThemeDir(dir, file)) {
                scope.launch(Dispatchers.IO) { runCatching { file.delete() } }
            }
        }
        applyWallpaperAsync(clean)
        scheduleStyleEffects(old = old, new = clean)
    }

    override fun onClearWallpaper() = clearWallpaper()

    // ------------------------------------------------------------------ presets

    override fun onSavePreset(name: String, config: AnimeThemeConfig) = savePreset(name, config)

    fun savePreset(name: String, config: AnimeThemeConfig) {
        val cleanName = name.trim().take(64).ifEmpty { "Preset ${_savedPresets.value.size + 1}" }
        val cleanConfig = sanitizeAgainstStorage(config).copy(activePresetName = cleanName)
        val slug = cleanName.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { UUID.randomUUID().toString().take(8) }
        val id = "preset_${slug}_${UUID.randomUUID().toString().take(4)}"
        val preset = SavedThemePreset(id = id, name = cleanName, config = cleanConfig)
        val updatedPresets = (listOf(preset) + _savedPresets.value.filter { it.name != cleanName }).take(50)
        synchronized(this) {
            _savedPresets.value = updatedPresets
            _config.value = cleanConfig
        }
        persist()
        applyWallpaperAsync(cleanConfig)
        scheduleStyleEffects(old = null, new = cleanConfig)
    }

    override fun onApplyPreset(preset: SavedThemePreset) = applyPreset(preset)

    fun applyPreset(preset: SavedThemePreset) {
        val clean = sanitizeAgainstStorage(AnimeThemeJson.sanitize(preset.config).copy(activePresetName = preset.name))
        val old = _config.value
        synchronized(this) { _config.value = clean }
        persist()
        scope.launch { if (clean.wallpaper.uri != null) extractPaletteFor(clean.wallpaper.uri) }
        applyWallpaperAsync(clean)
        scheduleStyleEffects(old = old, new = clean)
    }

    override fun onDeletePreset(presetId: String) = deletePreset(presetId)

    fun deletePreset(presetId: String) {
        val updated = _savedPresets.value.filterNot { it.id == presetId }
        if (updated.size == _savedPresets.value.size) return
        synchronized(this) { _savedPresets.value = updated }
        persist()
    }

    override fun onResetToFantasyDefault() = resetToFantasyDefault()

    fun resetToFantasyDefault() {
        val old = _config.value
        val oldPath = old.wallpaper.uri
        val oldCharPath = old.characterBackdrop.customCharacterUri
        val fresh = AnimeThemeConfig()
        synchronized(this) {
            _config.value = fresh
            _extractedWallpaperPalette.value = null
        }
        persist()
        val dir = themeDir()
        if (dir != null) {
            listOfNotNull(oldPath, oldCharPath).forEach { p ->
                if (p.isNotBlank()) {
                    val file = runCatching { File(p).canonicalFile }.getOrNull()
                    if (file != null && isInsideThemeDir(dir, file)) {
                        scope.launch(Dispatchers.IO) { runCatching { file.delete() } }
                    }
                }
            }
        }
        applyWallpaperAsync(fresh)
        scheduleStyleEffects(old = old, new = fresh)
    }

    // ------------------------------------------------------------------ JSON / CSS export & import

    override fun onExportJson(jsonContent: String) {
        _lastError.value = null
    }

    override fun onImportJsonRequest() {
        _lastError.value = null
    }

    override fun onExportThemeCss(cssContent: String) {
        _lastError.value = null
    }

    fun exportJson(): String = AnimeThemeJson.encode(_config.value)

    fun exportCss(config: AnimeThemeConfig = _config.value): String {
        val tokens = AnimeStylePresets.resolveTokens(config, _extractedWallpaperPalette.value)
        val c = tokens.colors
        val bg = ThemeColorMath.toHex(c.background)
        val surface = ThemeColorMath.toHex(c.surface)
        val text = ThemeColorMath.toHex(c.onSurface)
        val accent = ThemeColorMath.toHex(c.accent)
        val border = ThemeColorMath.toHex(tokens.borderColor)
        val radius = config.cornerRadiusDp.coerceIn(0f, 24f).toInt()
        return buildString {
            appendLine("/* AntiGem Anime — theme.css */")
            appendLine(":root {")
            appendLine("  --bg: $bg;")
            appendLine("  --surface: $surface;")
            appendLine("  --text: $text;")
            appendLine("  --accent: $accent;")
            appendLine("  --border: $border;")
            appendLine("  --radius: ${radius}px;")
            appendLine("}")
        }
    }

    /** Imports validated JSON. Returns true when a config was accepted; never throws on malformed input. */
    fun importJson(raw: String?): Boolean {
        val imported = AnimeThemeJson.decodeImported(raw) ?: run {
            _lastError.value = "JSON không hợp lệ"
            return false
        }
        val current = _config.value
        var next = imported.config
        // JSON exported by the settings UI may omit the wallpaper block: keep the user's current picture.
        if (raw != null && !AnimeThemeJson.hasWallpaperField(raw) && current.wallpaper.uri != null) {
            next = next.copy(
                wallpaper = next.wallpaper.copy(
                    uri = current.wallpaper.uri,
                    isGif = current.wallpaper.isGif
                )
            )
        }
        if (raw != null && !AnimeThemeJson.hasCharacterArtField(raw) && current.characterBackdrop.customCharacterUri != null) {
            next = next.copy(
                characterBackdrop = next.characterBackdrop.copy(
                    customCharacterUri = current.characterBackdrop.customCharacterUri,
                    customCharacterIsGif = current.characterBackdrop.customCharacterIsGif
                )
            )
        }
        next = sanitizeAgainstStorage(next)
        if (imported.presets.isNotEmpty()) {
            val merged = (imported.presets + _savedPresets.value)
                .distinctBy { it.id }
                .take(50)
            synchronized(this) { _savedPresets.value = merged }
        }
        val old = _config.value
        synchronized(this) { _config.value = next }
        _lastError.value = null
        persist()
        scope.launch {
            if (next.wallpaper.uri != null && next.wallpaper.uri != old.wallpaper.uri) {
                extractPaletteFor(next.wallpaper.uri)
            }
        }
        applyWallpaperAsync(next)
        scheduleStyleEffects(old = old, new = next)
        return true
    }

    suspend fun importFromUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(4096)
                var total = 0
                while (true) {
                    val n = reader.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_IMPORT_CHARS) return@use null
                    sb.append(buf, 0, n)
                }
                sb.toString()
            }
        }.getOrNull()
        if (raw == null) {
            _lastError.value = "Tệp JSON quá lớn hoặc không đọc được"
            false
        } else {
            importJson(raw)
        }
    }

    suspend fun writeTextToUri(context: Context, uri: Uri, content: String): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                true
            } ?: false
        } catch (t: Throwable) {
            _lastError.value = t.message ?: "Không ghi được tệp"
            false
        }
    }

    // ------------------------------------------------------------------ persistence

    private fun persist() {
        val p = prefs ?: return
        val configJson = AnimeThemeJson.encode(_config.value)
        val presetsJson = AnimeThemeJson.encodePresets(_savedPresets.value)
        runCatching {
            p.edit()
                .putString(KEY_CONFIG, configJson)
                .putString(KEY_PRESETS, presetsJson)
                .apply()
        }
    }
}
