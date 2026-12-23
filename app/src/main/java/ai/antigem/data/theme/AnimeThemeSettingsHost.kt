package ai.antigem.data.theme

import ai.antigem.anime.contract.AnimeThemeActions
import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.SavedThemePreset
import ai.antigem.ui.settings.anime.AnimeThemeSettingsScreen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

/**
 * Bridges the designer's [AnimeThemeSettingsScreen] to [AnimeThemeRepository] and the platform file pickers:
 * SAF image/GIF import (copied into app-private storage), JSON import/export and `theme.css` export.
 */
@Composable
fun AnimeThemeSettingsHost(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { AnimeThemeRepository.init(context) }

    val config by AnimeThemeRepository.config.collectAsState()
    val extracted by AnimeThemeRepository.extractedWallpaperPalette.collectAsState()
    val presets by AnimeThemeRepository.savedPresets.collectAsState()

    var pendingJson by remember { mutableStateOf<String?>(null) }
    var pendingCss by remember { mutableStateOf<String?>(null) }

    val staticPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) AnimeThemeRepository.pickWallpaper(context, uri, gif = false)
    }
    val gifPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) AnimeThemeRepository.pickWallpaper(context, uri, gif = true)
    }
    val characterArtPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) AnimeThemeRepository.pickCharacterArt(context, uri)
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { AnimeThemeRepository.importFromUri(context, uri) }
    }
    val exportJsonPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val content = pendingJson
        pendingJson = null
        if (uri != null && content != null) {
            scope.launch { AnimeThemeRepository.writeTextToUri(context, uri, content) }
        }
    }
    val exportCssPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/css")) { uri ->
        val content = pendingCss
        pendingCss = null
        if (uri != null && content != null) {
            scope.launch { AnimeThemeRepository.writeTextToUri(context, uri, content) }
        }
    }

    val actions = remember(
        context,
        staticPicker,
        gifPicker,
        characterArtPicker,
        importPicker,
        exportJsonPicker,
        exportCssPicker
    ) {
        object : AnimeThemeActions {
            override fun onConfigChange(newConfig: AnimeThemeConfig) {
                AnimeThemeRepository.updateConfig(newConfig)
            }

            override fun onPickStaticWallpaper() {
                staticPicker.launch("image/*")
            }

            override fun onPickGifWallpaper() {
                gifPicker.launch("image/gif")
            }

            override fun onClearWallpaper() {
                AnimeThemeRepository.clearWallpaper()
            }

            override fun onPickCharacterArt() {
                characterArtPicker.launch("image/*")
            }

            override fun onClearCharacterArt() {
                AnimeThemeRepository.clearCharacterArt()
            }

            override fun onSavePreset(name: String, config: AnimeThemeConfig) {
                AnimeThemeRepository.savePreset(name, config)
            }

            override fun onApplyPreset(preset: SavedThemePreset) {
                AnimeThemeRepository.applyPreset(preset)
            }

            override fun onDeletePreset(presetId: String) {
                AnimeThemeRepository.deletePreset(presetId)
            }

            override fun onExportJson(jsonContent: String) {
                pendingJson = jsonContent.ifBlank { AnimeThemeRepository.exportJson() }
                exportJsonPicker.launch("anime-theme.json")
            }

            override fun onImportJsonRequest() {
                importPicker.launch("*/*")
            }

            override fun onExportThemeCss(cssContent: String) {
                // Always include the portable CSS variables required by DESIGN.md (--bg/--surface/--text/--accent/--border/--radius)
                // and keep the designer's richer token block below it when present.
                val base = AnimeThemeRepository.exportCss()
                pendingCss = if (cssContent.isBlank() || cssContent.contains("--bg:")) {
                    cssContent.ifBlank { base }
                } else {
                    base + "\n/* Designer tokens */\n" + cssContent
                }
                exportCssPicker.launch("theme.css")
            }

            override fun onResetToFantasyDefault() {
                AnimeThemeRepository.resetToFantasyDefault()
            }
        }
    }

    AnimeThemeSettingsScreen(
        config = config,
        extractedWallpaperPalette = extracted,
        savedPresets = presets,
        actions = actions,
        modifier = modifier
    )
}
