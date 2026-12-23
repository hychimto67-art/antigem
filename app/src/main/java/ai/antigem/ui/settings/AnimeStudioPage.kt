package ai.antigem.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.i18n.L
import ai.antigem.theme.AnimeThemeEngine
import ai.antigem.theme.LocalAnimeTheme
import ai.antigem.theme.VaultKind
import ai.antigem.ui.settings.search.SearchableSetting
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

/**
 * Settings → Anime Studio: the Local Vault (picture/GIF, fonts, presets) and the cel-HUD look controls.
 *
 * Every block is tagged with [SearchableSetting] so `generateSettingsIndex` finds it, every string comes from
 * `en.json`, and all controls keep a >= 44dp touch target.
 */
@Composable
fun AnimeStudioPage(cardBg: Color, cardBorder: BorderStroke) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by AnimeThemeEngine.state.collectAsState()
    val tokens = LocalAnimeTheme.current
    val celShape = RoundedCornerShape(14.dp)
    val celBorder = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f))
    var presetName by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { AnimeThemeEngine.importFromUri(context, uri, VaultKind.BACKGROUND) }
    }
    val uiFontPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { AnimeThemeEngine.importFromUri(context, uri, VaultKind.UI_FONT) }
    }
    val codeFontPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { AnimeThemeEngine.importFromUri(context, uri, VaultKind.CODE_FONT) }
    }
    val presetPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { AnimeThemeEngine.importPreset(context, uri) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Local Vault background (static picture or GIF, imported copies only)
        SearchableSetting(SettingsSection.ANIME_STUDIO, L.animeStudio.background, hint = L.animeStudio.backgroundHint) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(celShape)
                    .background(cardBg)
                    .border(celBorder, celShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    L.animeStudio.background,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val bgPath = AnimeThemeEngine.backgroundPath() ?: state.gifPath
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.surfaceGlass)
                        .border(BorderStroke(1.dp, tokens.accent.copy(alpha = 0.28f)), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (bgPath != null) {
                        AsyncImage(
                            model = File(bgPath),
                            contentDescription = L.animeStudio.background,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            L.animeStudio.noBackground,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(L.animeStudio.pickImageGif, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    if (bgPath != null) {
                        OutlinedButton(
                            onClick = { AnimeThemeEngine.clearBackground() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(L.animeStudio.removeBackground, maxLines = 1) }
                    }
                }
                Text(
                    L.animeStudio.vaultNote,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }

        // 2. Blur, surface opacity and text scrim
        SearchableSetting(SettingsSection.ANIME_STUDIO, L.animeStudio.readability, hint = L.animeStudio.readabilityHint) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(celShape)
                    .background(cardBg)
                    .border(celBorder, celShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    L.animeStudio.readability,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StudioSlider(
                    label = L.animeStudio.blur,
                    valueText = "${state.blurDp.toInt()} dp",
                    value = state.blurDp,
                    range = 0f..24f,
                    onChange = { AnimeThemeEngine.setBlur(it) }
                )
                StudioSlider(
                    label = L.animeStudio.surfaceOpacity,
                    valueText = "${(state.surfaceOpacity * 100).toInt()}%",
                    value = state.surfaceOpacity,
                    range = 0.2f..1f,
                    onChange = { AnimeThemeEngine.setSurfaceOpacity(it) }
                )
                StudioSlider(
                    label = L.animeStudio.scrim,
                    valueText = "${(state.scrimAlpha * 100).toInt()}%",
                    value = state.scrimAlpha,
                    range = 0f..0.85f,
                    onChange = { AnimeThemeEngine.setScrim(it) }
                )
                Text(
                    L.animeStudio.contrastNote,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }

        // 3. Fonts: UI + code, plus text scale
        SearchableSetting(SettingsSection.ANIME_STUDIO, L.animeStudio.fonts, hint = L.animeStudio.fontsHint) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(celShape)
                    .background(cardBg)
                    .border(celBorder, celShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    L.animeStudio.fonts,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { uiFontPicker.launch("font/*") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(
                            (state.uiFontPath?.let { File(it).nameWithoutExtension } ?: L.animeStudio.defaultFont),
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { codeFontPicker.launch("font/*") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(
                            (state.codeFontPath?.let { File(it).nameWithoutExtension } ?: L.animeStudio.defaultCodeFont),
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StudioSlider(
                    label = L.animeStudio.fontScale,
                    valueText = "${(state.fontScale * 100).toInt()}%",
                    value = state.fontScale,
                    range = 0.8f..1.4f,
                    onChange = { AnimeThemeEngine.setFontScale(it) }
                )
                Text(
                    L.animeStudio.fontsPickerHint,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }

        // 4. Palette -> ThemeManager (contrast floor 4.5:1)
        SearchableSetting(SettingsSection.ANIME_STUDIO, L.animeStudio.palette, hint = L.animeStudio.paletteHint) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(celShape)
                    .background(cardBg)
                    .border(celBorder, celShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    L.animeStudio.palette,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                PaletteSwatches(tokens.accent, tokens.codeBg, tokens.codeText, tokens.stateOk, tokens.stateErr)
                Button(
                    onClick = { AnimeThemeEngine.applyToAppTheme() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(L.animeStudio.applyPalette) }
                Text(
                    L.animeStudio.paletteHint,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }

        // 5. Presets (local JSON files)
        SearchableSetting(SettingsSection.ANIME_STUDIO, L.animeStudio.presets, hint = L.animeStudio.presetsHint) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(celShape)
                    .background(cardBg)
                    .border(celBorder, celShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    L.animeStudio.presets,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = presetName,
                        onValueChange = { presetName = it.take(32) },
                        label = { Text(L.animeStudio.presetName) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            AnimeThemeEngine.savePreset(presetName)
                            presetName = ""
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(L.animeStudio.savePreset) }
                }
                if (state.presets.isEmpty()) {
                    Text(
                        L.animeStudio.noPresets,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                } else {
                    state.presets.forEach { preset ->
                        val active = preset.id == state.activePresetId
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) tokens.accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f))
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                preset.name,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { AnimeThemeEngine.applyPreset(preset.id) },
                                enabled = !active,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(if (active) L.animeStudio.active else L.animeStudio.apply) }
                            IconButton(
                                onClick = { AnimeThemeEngine.deletePreset(preset.id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = L.animeStudio.delete,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { presetPicker.launch("*/*") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(L.animeStudio.importPreset) }
            }
        }

        // Status line (import error, SFX path, etc.)
        if (state.busy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.width(18.dp).height(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(L.animeStudio.working, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
        } else if (!state.message.isNullOrBlank()) {
            Text(
                state.message!!,
                fontSize = 12.sp,
                color = tokens.stateErr,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StudioSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                valueText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = LocalAnimeTheme.current.accent
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        )
    }
}

@Composable
private fun PaletteSwatches(accent: Color, codeBg: Color, codeText: Color, ok: Color, err: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(accent, codeBg, codeText, ok, err).forEach { c ->
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c)
                    .border(BorderStroke(1.dp, LocalAnimeTheme.current.accent.copy(alpha = 0.28f)), RoundedCornerShape(10.dp))
            )
        }
    }
}
