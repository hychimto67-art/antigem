package ai.antigem.ui.settings.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.AnimeThemeActions
import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.BorderStyle
import ai.antigem.anime.contract.LayoutDensity
import ai.antigem.anime.contract.PaletteColors
import ai.antigem.anime.contract.SavedThemePreset
import ai.antigem.anime.contract.ShapeGeometry
import ai.antigem.anime.contract.StyleEngineId
import ai.antigem.anime.contract.SurfaceMaterial
import ai.antigem.anime.contract.TypographyStyle
import ai.antigem.ui.theme.anime.AnimeBadge
import ai.antigem.ui.theme.anime.AnimeChoiceChip
import ai.antigem.ui.theme.anime.AnimeContrastWarningBanner
import ai.antigem.ui.theme.anime.AnimeHairlineDivider
import ai.antigem.ui.theme.anime.AnimePalettes
import ai.antigem.ui.theme.anime.AnimePrimaryButton
import ai.antigem.ui.theme.anime.AnimeSecondaryButton
import ai.antigem.ui.theme.anime.AnimeSectionHeader
import ai.antigem.ui.theme.anime.AnimeSliderRow
import ai.antigem.ui.theme.anime.AnimeStylePresets
import ai.antigem.ui.theme.anime.AnimeSurfaceCard
import ai.antigem.ui.theme.anime.AnimeTheme
import ai.antigem.ui.theme.anime.AnimeThemeCssExporter
import ai.antigem.ui.theme.anime.AnimeThemeJsonCodec
import ai.antigem.ui.theme.anime.AnimeToggleRow
import ai.antigem.ui.theme.anime.LocalAnimeDesignTokens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Màn Cài đặt Giao diện (100% tiếng Việt, không Chibi).
 * Ghim Live Mini-Preview trên đầu, hỗ trợ 6 Style Engine × 6 Bảng màu Anime (+ Sáng Giấy Da + Hút màu động)
 * và 5 Trục Thiết Kế Mô-đun tự động chuyển sang chế độ Tự thiết kế.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeThemeSettingsScreen(
    config: AnimeThemeConfig,
    extractedWallpaperPalette: PaletteColors?,
    savedPresets: List<SavedThemePreset>,
    actions: AnimeThemeActions,
    modifier: Modifier = Modifier
) {
    var previewExpanded by remember { mutableStateOf(true) }
    var hexInput by remember(config.customAccentHex) { mutableStateOf(config.customAccentHex.orEmpty()) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameDraft by remember { mutableStateOf("") }

    fun updateManual(transform: (AnimeThemeConfig) -> AnimeThemeConfig) {
        actions.onConfigChange(AnimeStylePresets.withCustomDetection(transform(config)))
    }

    AnimeTheme(
        config = config,
        extractedWallpaperPalette = extractedWallpaperPalette
    ) {
        val tokens = LocalAnimeDesignTokens.current

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(tokens.colors.background)
        ) {
            // Khung xem thử trực tiếp ghim cố định trên đầu màn hình
            LiveThemePreviewCard(
                config = config,
                extractedWallpaperPalette = extractedWallpaperPalette,
                expanded = previewExpanded,
                onToggleExpanded = { previewExpanded = !previewExpanded }
            )
            AnimeHairlineDivider()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
            ) {
                // 1. 6 Style Engine
                item(key = "style_engines") {
                    AnimeSurfaceCard {
                        AnimeSectionHeader(
                            title = AnimeStrings.SECTION_STYLE_ENGINE,
                            subtitle = AnimeStrings.SECTION_STYLE_ENGINE_DESC,
                            trailing = if (config.styleEngineId == StyleEngineId.CUSTOM) {
                                {
                                    AnimeBadge(
                                        text = AnimeStrings.MODE_CUSTOM,
                                        containerColor = tokens.colors.accent.copy(alpha = 0.20f),
                                        contentColor = tokens.colors.accent
                                    )
                                }
                            } else {
                                null
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(AnimeStylePresets.all, key = { it.id.key }) { preset ->
                                val isSelected = config.styleEngineId == preset.id
                                AnimeSurfaceCard(
                                    elevated = true,
                                    highlighted = isSelected,
                                    onClick = {
                                        actions.onConfigChange(
                                            AnimeStylePresets.applyStyleEngine(config, preset.id)
                                        )
                                    },
                                    modifier = Modifier
                                        .width(210.dp)
                                        .defaultMinSize(minHeight = 96.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = preset.title,
                                            color = if (isSelected) tokens.colors.accent else tokens.colors.onSurface,
                                            fontFamily = tokens.displayFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = (14f * tokens.fontScale).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (preset.id == StyleEngineId.FANTASY_GUILD) {
                                            Spacer(Modifier.width(6.dp))
                                            AnimeBadge(
                                                text = AnimeStrings.BADGE_DEFAULT,
                                                containerColor = tokens.colors.accent.copy(alpha = 0.16f),
                                                contentColor = tokens.colors.accent
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = preset.description,
                                        color = tokens.colors.onSurfaceMuted,
                                        fontFamily = tokens.bodyFontFamily,
                                        fontSize = (12f * tokens.fontScale).sp,
                                        lineHeight = (16f * tokens.fontScale).sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. 6 Bảng màu Anime + Sáng Giấy Da + Hút màu động
                item(key = "palettes") {
                    AnimeSurfaceCard {
                        AnimeSectionHeader(
                            title = AnimeStrings.SECTION_PALETTE,
                            subtitle = AnimeStrings.SECTION_PALETTE_DESC
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(AnimePalettes.all, key = { it.id.key }) { palette ->
                                val isSelected = !config.useDynamicWallpaperPalette && config.paletteId == palette.id
                                AnimeSurfaceCard(
                                    elevated = true,
                                    highlighted = isSelected,
                                    onClick = {
                                        actions.onConfigChange(
                                            config.copy(
                                                paletteId = palette.id,
                                                useDynamicWallpaperPalette = false,
                                                customAccentHex = null
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .width(196.dp)
                                        .defaultMinSize(minHeight = 96.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ColorSwatchDot(palette.colors.background)
                                        ColorSwatchDot(palette.colors.surface)
                                        ColorSwatchDot(palette.colors.accent)
                                        ColorSwatchDot(palette.colors.secondary)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = palette.title,
                                        color = if (isSelected) tokens.colors.accent else tokens.colors.onSurface,
                                        fontFamily = tokens.displayFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = (13.5f * tokens.fontScale).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = palette.subtitle,
                                        color = tokens.colors.onSurfaceMuted,
                                        fontFamily = tokens.bodyFontFamily,
                                        fontSize = (11.5f * tokens.fontScale).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        AnimeHairlineDivider()
                        Spacer(Modifier.height(6.dp))
                        AnimeToggleRow(
                            title = AnimeStrings.DYNAMIC_PALETTE_TITLE,
                            description = AnimeStrings.DYNAMIC_PALETTE_DESC,
                            checked = config.useDynamicWallpaperPalette,
                            onCheckedChange = { enabled ->
                                actions.onConfigChange(config.copy(useDynamicWallpaperPalette = enabled))
                            }
                        )
                    }
                }

                // 3. 5 Trục Thiết Kế Mô-đun ("Full Topping")
                item(key = "modular_axes") {
                    AnimeSurfaceCard {
                        AnimeSectionHeader(
                            title = AnimeStrings.SECTION_MODULAR_AXES,
                            subtitle = AnimeStrings.SECTION_MODULAR_AXES_DESC
                        )
                        Spacer(Modifier.height(12.dp))

                        AxisLabel(AnimeStrings.AXIS_MATERIAL)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                SurfaceMaterial.FANTASY_GUILD to AnimeStrings.MATERIAL_FANTASY,
                                SurfaceMaterial.SEANIME_GLASS to AnimeStrings.MATERIAL_GLASS,
                                SurfaceMaterial.DOKI_FLAT to AnimeStrings.MATERIAL_FLAT,
                                SurfaceMaterial.ZENLESS_BLOCK to AnimeStrings.MATERIAL_BLOCK
                            ).forEach { (mat, label) ->
                                AnimeChoiceChip(
                                    label = label,
                                    selected = config.surfaceMaterial == mat,
                                    onClick = { updateManual { it.copy(surfaceMaterial = mat) } }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        AxisLabel(AnimeStrings.AXIS_SHAPE)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                ShapeGeometry.STANDARD to AnimeStrings.SHAPE_STANDARD,
                                ShapeGeometry.SOFT to AnimeStrings.SHAPE_SOFT,
                                ShapeGeometry.SHARP to AnimeStrings.SHAPE_SHARP,
                                ShapeGeometry.PHANTOM_CUT to AnimeStrings.SHAPE_PHANTOM_CUT
                            ).forEach { (geo, label) ->
                                AnimeChoiceChip(
                                    label = label,
                                    selected = config.shapeGeometry == geo,
                                    onClick = { updateManual { it.copy(shapeGeometry = geo) } }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        AxisLabel(AnimeStrings.AXIS_BORDER)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                BorderStyle.GILDED_HAIRLINE to AnimeStrings.BORDER_GILDED,
                                BorderStyle.STREET_BOLD to AnimeStrings.BORDER_BOLD,
                                BorderStyle.TECH_HAIRLINE to AnimeStrings.BORDER_TECH,
                                BorderStyle.BORDERLESS to AnimeStrings.BORDER_NONE
                            ).forEach { (border, label) ->
                                AnimeChoiceChip(
                                    label = label,
                                    selected = config.borderStyle == border,
                                    onClick = {
                                        val nextWidth = when (border) {
                                            BorderStyle.BORDERLESS -> 0f
                                            BorderStyle.STREET_BOLD -> 2.5f
                                            else -> 1f
                                        }
                                        updateManual { it.copy(borderStyle = border, borderWidthDp = nextWidth) }
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        AxisLabel(AnimeStrings.AXIS_TYPOGRAPHY)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                TypographyStyle.MODERN to AnimeStrings.FONT_MODERN,
                                TypographyStyle.FANTASY_SERIF to AnimeStrings.FONT_FANTASY_SERIF,
                                TypographyStyle.MONOSPACE to AnimeStrings.FONT_MONOSPACE
                            ).forEach { (typo, label) ->
                                AnimeChoiceChip(
                                    label = label,
                                    selected = config.typographyStyle == typo,
                                    onClick = { updateManual { it.copy(typographyStyle = typo) } }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        AxisLabel(AnimeStrings.AXIS_DENSITY)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                LayoutDensity.SPACIOUS to AnimeStrings.DENSITY_SPACIOUS,
                                LayoutDensity.BALANCED to AnimeStrings.DENSITY_BALANCED,
                                LayoutDensity.COMPACT to AnimeStrings.DENSITY_COMPACT
                            ).forEach { (density, label) ->
                                AnimeChoiceChip(
                                    label = label,
                                    selected = config.layoutDensity == density,
                                    onClick = { updateManual { it.copy(layoutDensity = density) } }
                                )
                            }
                        }
                    }
                }

                // 4. Ảnh/GIF nền & Thanh trượt tinh chỉnh
                item(key = "wallpaper_sliders") {
                    AnimeSurfaceCard {
                        val wallpaperStatus = when {
                            config.wallpaper.uri.isNullOrBlank() -> AnimeStrings.WALLPAPER_NONE
                            config.wallpaper.isGif -> AnimeStrings.WALLPAPER_GIF_ACTIVE
                            else -> AnimeStrings.WALLPAPER_IMAGE_ACTIVE
                        }
                        AnimeSectionHeader(
                            title = AnimeStrings.SECTION_WALLPAPER,
                            subtitle = wallpaperStatus
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimePrimaryButton(
                                text = AnimeStrings.BTN_PICK_IMAGE,
                                icon = Icons.Rounded.Image,
                                onClick = actions::onPickStaticWallpaper
                            )
                            AnimeSecondaryButton(
                                text = AnimeStrings.BTN_PICK_GIF,
                                icon = Icons.Rounded.GifBox,
                                onClick = actions::onPickGifWallpaper
                            )
                            if (!config.wallpaper.uri.isNullOrBlank()) {
                                AnimeSecondaryButton(
                                    text = AnimeStrings.BTN_CLEAR_WALLPAPER,
                                    icon = Icons.Rounded.DeleteOutline,
                                    destructive = true,
                                    onClick = actions::onClearWallpaper
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_SCRIM,
                            valueText = "${(config.wallpaper.scrimAlpha * 100).toInt()}%",
                            value = config.wallpaper.scrimAlpha,
                            valueRange = 0f..0.90f,
                            onValueChange = { v ->
                                actions.onConfigChange(
                                    config.copy(wallpaper = config.wallpaper.copy(scrimAlpha = v))
                                )
                            }
                        )
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_BLUR,
                            valueText = "${config.wallpaper.blurRadiusDp.toInt()}dp",
                            value = config.wallpaper.blurRadiusDp,
                            valueRange = 0f..24f,
                            onValueChange = { v ->
                                actions.onConfigChange(
                                    config.copy(wallpaper = config.wallpaper.copy(blurRadiusDp = v))
                                )
                            }
                        )
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_SURFACE_OPACITY,
                            valueText = "${(config.surfaceOpacity * 100).toInt()}%",
                            value = config.surfaceOpacity,
                            valueRange = 0.35f..1.0f,
                            onValueChange = { v -> updateManual { it.copy(surfaceOpacity = v) } }
                        )
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_CORNER_RADIUS,
                            valueText = "${config.cornerRadiusDp.toInt()}dp",
                            value = config.cornerRadiusDp,
                            valueRange = 0f..24f,
                            onValueChange = { v -> updateManual { it.copy(cornerRadiusDp = v) } }
                        )
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_BORDER_WIDTH,
                            valueText = "%.1fdp".format(config.borderWidthDp),
                            value = config.borderWidthDp,
                            valueRange = 0f..3.5f,
                            onValueChange = { v -> updateManual { it.copy(borderWidthDp = v) } }
                        )
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_FONT_SCALE,
                            valueText = "${(config.fontScale * 100).toInt()}%",
                            value = config.fontScale,
                            valueRange = 0.85f..1.35f,
                            onValueChange = { v ->
                                actions.onConfigChange(config.copy(fontScale = v))
                            }
                        )

                        Spacer(Modifier.height(6.dp))
                        AnimeHairlineDivider()
                        Spacer(Modifier.height(6.dp))
                        AnimeToggleRow(
                            title = AnimeStrings.REDUCE_MOTION_TITLE,
                            description = AnimeStrings.REDUCE_MOTION_DESC,
                            checked = config.reduceMotion,
                            onCheckedChange = { reduced ->
                                actions.onConfigChange(config.copy(reduceMotion = reduced))
                            }
                        )
                    }
                }

                // 5. Màu nhấn tự chọn (HEX) + Kiểm tra độ tương phản WCAG
                item(key = "custom_accent") {
                    AnimeSurfaceCard {
                        val parsed = AnimePalettes.parseHexColorOrNull(hexInput)
                        val isInvalid = hexInput.isNotBlank() && parsed == null
                        AnimeSectionHeader(
                            title = AnimeStrings.SECTION_CUSTOM_ACCENT,
                            subtitle = "${AnimeStrings.CONTRAST_OK_PREFIX}: ${"%.1f:1".format(tokens.accentContrastOnSurface)}"
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(tokens.chipShape)
                                    .background(parsed ?: tokens.colors.accent)
                                    .border(1.dp, tokens.hairlineDividerColor, tokens.chipShape)
                            )
                            OutlinedTextField(
                                value = hexInput,
                                onValueChange = { raw ->
                                    hexInput = raw
                                    val validColor = AnimePalettes.parseHexColorOrNull(raw)
                                    if (raw.isBlank()) {
                                        actions.onConfigChange(config.copy(customAccentHex = null))
                                    } else if (validColor != null) {
                                        actions.onConfigChange(
                                            config.copy(customAccentHex = AnimePalettes.toHexString(validColor))
                                        )
                                    }
                                },
                                singleLine = true,
                                isError = isInvalid,
                                placeholder = {
                                    Text(
                                        text = AnimeStrings.CUSTOM_ACCENT_HINT,
                                        color = tokens.colors.onSurfaceMuted
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = tokens.colors.accent,
                                    unfocusedBorderColor = tokens.hairlineDividerColor,
                                    focusedTextColor = tokens.colors.onSurface,
                                    unfocusedTextColor = tokens.colors.onSurface,
                                    errorBorderColor = tokens.colors.error
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (isInvalid) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = AnimeStrings.CUSTOM_ACCENT_INVALID,
                                color = tokens.colors.error,
                                fontFamily = tokens.bodyFontFamily,
                                fontSize = (12f * tokens.fontScale).sp
                            )
                        }
                        if (!config.customAccentHex.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            AnimeSecondaryButton(
                                text = AnimeStrings.CUSTOM_ACCENT_CLEAR,
                                onClick = {
                                    hexInput = ""
                                    actions.onConfigChange(config.copy(customAccentHex = null))
                                }
                            )
                        }
                        if (tokens.hasLowContrastWarning) {
                            Spacer(Modifier.height(10.dp))
                            AnimeContrastWarningBanner(contrastRatio = tokens.accentContrastOnSurface)
                        }
                    }
                }

                // 6. Preset cá nhân & Xuất nhập JSON / theme.css / Đặt lại
                item(key = "presets_export") {
                    AnimeSurfaceCard {
                        AnimeSectionHeader(title = AnimeStrings.SECTION_PRESETS)
                        Spacer(Modifier.height(12.dp))

                        if (savedPresets.isEmpty()) {
                            Text(
                                text = AnimeStrings.PRESETS_EMPTY,
                                color = tokens.colors.onSurfaceMuted,
                                fontFamily = tokens.bodyFontFamily,
                                fontSize = (12.5f * tokens.fontScale).sp
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                savedPresets.forEach { preset ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(tokens.chipShape)
                                            .background(tokens.elevatedCardSurface.copy(alpha = 0.7f))
                                            .border(1.dp, tokens.hairlineDividerColor, tokens.chipShape)
                                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = preset.name,
                                            color = tokens.colors.onSurface,
                                            fontFamily = tokens.bodyFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = (13.5f * tokens.fontScale).sp,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        TextButton(
                                            onClick = { actions.onApplyPreset(preset) },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Text(
                                                text = AnimeStrings.LIVE_PREVIEW_ACTION_PRIMARY,
                                                color = tokens.colors.accent
                                            )
                                        }
                                        IconButton(
                                            onClick = { actions.onDeletePreset(preset.id) },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = AnimeStrings.BTN_DELETE,
                                                tint = tokens.colors.error
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimePrimaryButton(
                                text = AnimeStrings.BTN_SAVE_PRESET,
                                icon = Icons.Rounded.BookmarkAdd,
                                onClick = {
                                    presetNameDraft = config.activePresetName.orEmpty()
                                    showSaveDialog = true
                                }
                            )
                            AnimeSecondaryButton(
                                text = AnimeStrings.BTN_EXPORT_JSON,
                                icon = Icons.Rounded.Upload,
                                onClick = { actions.onExportJson(AnimeThemeJsonCodec.encode(config)) }
                            )
                            AnimeSecondaryButton(
                                text = AnimeStrings.BTN_IMPORT_JSON,
                                icon = Icons.Rounded.Download,
                                onClick = actions::onImportJsonRequest
                            )
                            AnimeSecondaryButton(
                                text = AnimeStrings.BTN_EXPORT_CSS,
                                icon = Icons.Rounded.Code,
                                onClick = { actions.onExportThemeCss(AnimeThemeCssExporter.export(tokens)) }
                            )
                            AnimeSecondaryButton(
                                text = AnimeStrings.BTN_RESET_FANTASY,
                                icon = Icons.Rounded.RestartAlt,
                                destructive = true,
                                onClick = actions::onResetToFantasyDefault
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }

        if (showSaveDialog) {
            AlertDialog(
                onDismissRequest = { showSaveDialog = false },
                containerColor = tokens.colors.surfaceElevated,
                titleContentColor = tokens.colors.onSurface,
                textContentColor = tokens.colors.onSurface,
                title = {
                    Text(
                        text = AnimeStrings.DIALOG_SAVE_PRESET_TITLE,
                        fontFamily = tokens.displayFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                text = {
                    OutlinedTextField(
                        value = presetNameDraft,
                        onValueChange = { presetNameDraft = it },
                        singleLine = true,
                        placeholder = { Text(AnimeStrings.DIALOG_SAVE_PRESET_HINT) },
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val trimmed = presetNameDraft.trim()
                            if (trimmed.isNotEmpty()) {
                                actions.onSavePreset(trimmed, config.copy(activePresetName = trimmed))
                                showSaveDialog = false
                            }
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text(AnimeStrings.BTN_SAVE, color = tokens.colors.accent)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showSaveDialog = false },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text(AnimeStrings.BTN_CANCEL, color = tokens.colors.onSurfaceMuted)
                    }
                }
            )
        }
    }
}

@Composable
private fun AxisLabel(text: String) {
    val tokens = LocalAnimeDesignTokens.current
    Text(
        text = text,
        color = tokens.colors.onSurfaceMuted,
        fontFamily = tokens.bodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (12.5f * tokens.fontScale).sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun ColorSwatchDot(color: androidx.compose.ui.graphics.Color) {
    val tokens = LocalAnimeDesignTokens.current
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, tokens.hairlineDividerColor, CircleShape)
    )
}
