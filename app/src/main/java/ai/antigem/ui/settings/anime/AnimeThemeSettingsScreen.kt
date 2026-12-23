package ai.antigem.ui.settings.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.AnimeThemeActions
import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.BorderStyle
import ai.antigem.anime.contract.CharacterBackdropSide
import ai.antigem.anime.contract.FantasyCharacterId
import ai.antigem.anime.contract.FantasyFrameVariant
import ai.antigem.anime.contract.LayoutDensity
import ai.antigem.anime.contract.MagicParticleStyle
import ai.antigem.anime.contract.PaletteColors
import ai.antigem.anime.contract.SavedThemePreset
import ai.antigem.anime.contract.ShapeGeometry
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
import ai.antigem.ui.theme.anime.FantasyCharacterMeta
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
import androidx.compose.material.icons.rounded.PersonAddAlt1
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Màn Cài đặt Giao diện Anime Fantasy (Re:Zero × KonoSuba), 100% tiếng Việt, 100% tài nguyên cục bộ.
 * - Ghim Live Preview (Thẻ Hội Mạo Hiểm Giả + Nhân vật nền + Hạt ma pháp) trên đầu.
 * - 8 Gói Nhân Vật Chủ Đạo (Emilia, Rem, Beatrice, Subaru, Megumin, Aqua, Darkness, Kazuma) + Nhân Vật Tự Chọn.
 * - 3 Biến Thể Khung Fantasy (Hội Quán Axel, Dinh Thự Băng, Kính Mờ Tôn Tranh).
 * - Tùy chỉnh Nhân Vật Chính Nền (`CharacterBackdropLayer`) và Lớp Hạt Ma Pháp (`FantasyMagicParticles`).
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
                onToggleExpanded = { previewExpanded = !previewExpanded },
                onPickCharacterArt = actions::onPickCharacterArt
            )
            AnimeHairlineDivider()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing)
            ) {
                // 1. 8 Gói Nhân Vật Chủ Đạo (Re:Zero × KonoSuba) + Nhân Vật Tự Chọn
                item(key = "fantasy_characters") {
                    AnimeSurfaceCard {
                        AnimeSectionHeader(
                            title = AnimeStrings.SECTION_CHARACTERS,
                            subtitle = AnimeStrings.SECTION_CHARACTERS_DESC
                        )
                        Spacer(Modifier.height(12.dp))

                        SeriesSubLabel(AnimeStrings.SERIES_KONOSUBA)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(AnimePalettes.konosubaCharacters, key = { it.id.key }) { charMeta ->
                                CharacterPackCard(
                                    meta = charMeta,
                                    selected = config.characterId == charMeta.id,
                                    onClick = {
                                        actions.onConfigChange(AnimeStylePresets.applyCharacter(config, charMeta.id))
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        SeriesSubLabel(AnimeStrings.SERIES_RE_ZERO)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(AnimePalettes.reZeroCharacters, key = { it.id.key }) { charMeta ->
                                CharacterPackCard(
                                    meta = charMeta,
                                    selected = config.characterId == charMeta.id,
                                    onClick = {
                                        actions.onConfigChange(AnimeStylePresets.applyCharacter(config, charMeta.id))
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        val customMeta = remember { AnimePalettes.metaFor(FantasyCharacterId.CUSTOM_CHARACTER) }
                        val isCustomChar = config.characterId == FantasyCharacterId.CUSTOM_CHARACTER
                        AnimeSurfaceCard(
                            elevated = true,
                            highlighted = isCustomChar,
                            onClick = {
                                actions.onConfigChange(
                                    AnimeStylePresets.applyCharacter(config, FantasyCharacterId.CUSTOM_CHARACTER)
                                )
                                if (config.characterBackdrop.customCharacterUri.isNullOrBlank()) {
                                    actions.onPickCharacterArt()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${customMeta.name} · ${customMeta.title}",
                                        color = if (isCustomChar) tokens.colors.accent else tokens.colors.onSurface,
                                        fontFamily = tokens.displayFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = (14f * tokens.fontScale).sp
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = customMeta.guildRank,
                                        color = tokens.colors.onSurfaceMuted,
                                        fontFamily = tokens.bodyFontFamily,
                                        fontSize = (12f * tokens.fontScale).sp
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                AnimeBadge(
                                    text = AnimeStrings.SERIES_CUSTOM,
                                    containerColor = tokens.colors.accent.copy(alpha = 0.18f),
                                    contentColor = tokens.colors.accent
                                )
                            }
                        }
                    }
                }

                // 2. 3 Biến Thể Khung Fantasy (Hội Quán Axel / Dinh Thự Băng / Kính Mờ Tôn Tranh)
                item(key = "fantasy_frames") {
                    AnimeSurfaceCard {
                        AnimeSectionHeader(
                            title = AnimeStrings.SECTION_FRAME_VARIANT,
                            subtitle = AnimeStrings.SECTION_FRAME_VARIANT_DESC,
                            trailing = if (config.frameVariant == FantasyFrameVariant.CUSTOM) {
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
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(AnimeStylePresets.frameVariants, key = { it.id.key }) { preset ->
                                val isSelected = config.frameVariant == preset.id
                                AnimeSurfaceCard(
                                    elevated = true,
                                    highlighted = isSelected,
                                    onClick = {
                                        actions.onConfigChange(
                                            AnimeStylePresets.applyFrameVariant(config, preset.id)
                                        )
                                    },
                                    modifier = Modifier
                                        .width(226.dp)
                                        .defaultMinSize(minHeight = 104.dp)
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
                                            fontSize = (14.5f * tokens.fontScale).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        AnimeBadge(
                                            text = preset.seriesTag,
                                            containerColor = tokens.goldTrimColor.copy(alpha = 0.16f),
                                            contentColor = tokens.goldTrimColor
                                        )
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

                // 3. Nhân Vật Chính Nền (CharacterBackdropLayer)
                item(key = "character_backdrop") {
                    val backdrop = config.characterBackdrop
                    val hasArt = !backdrop.customCharacterUri.isNullOrBlank()
                    AnimeSurfaceCard {
                        AnimeSectionHeader(
                            title = AnimeStrings.SECTION_CHARACTER_BACKDROP,
                            subtitle = if (hasArt) AnimeStrings.CHARACTER_ART_ACTIVE else AnimeStrings.CHARACTER_ART_EMPTY
                        )
                        Spacer(Modifier.height(8.dp))
                        AnimeToggleRow(
                            title = AnimeStrings.BACKDROP_TOGGLE_TITLE,
                            description = AnimeStrings.BACKDROP_TOGGLE_DESC,
                            checked = backdrop.enabled,
                            onCheckedChange = { enabled ->
                                actions.onConfigChange(
                                    config.copy(characterBackdrop = backdrop.copy(enabled = enabled))
                                )
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimePrimaryButton(
                                text = AnimeStrings.BTN_PICK_CHARACTER_ART,
                                icon = Icons.Rounded.PersonAddAlt1,
                                onClick = actions::onPickCharacterArt
                            )
                            if (hasArt) {
                                AnimeSecondaryButton(
                                    text = AnimeStrings.BTN_CLEAR_CHARACTER_ART,
                                    icon = Icons.Rounded.DeleteOutline,
                                    destructive = true,
                                    onClick = actions::onClearCharacterArt
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_CHARACTER_OPACITY,
                            valueText = "${(backdrop.opacity * 100).toInt()}%",
                            value = backdrop.opacity,
                            valueRange = 0f..0.85f,
                            onValueChange = { v ->
                                actions.onConfigChange(
                                    config.copy(characterBackdrop = backdrop.copy(opacity = v))
                                )
                            }
                        )
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_CHARACTER_SCALE,
                            valueText = "${(backdrop.scale * 100).toInt()}%",
                            value = backdrop.scale,
                            valueRange = 0.70f..1.45f,
                            onValueChange = { v ->
                                actions.onConfigChange(
                                    config.copy(characterBackdrop = backdrop.copy(scale = v))
                                )
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        AxisLabel(AnimeStrings.CHARACTER_SIDE_LABEL)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimeChoiceChip(
                                label = AnimeStrings.CHARACTER_SIDE_RIGHT,
                                selected = backdrop.side == CharacterBackdropSide.RIGHT,
                                onClick = {
                                    actions.onConfigChange(
                                        config.copy(characterBackdrop = backdrop.copy(side = CharacterBackdropSide.RIGHT))
                                    )
                                }
                            )
                            AnimeChoiceChip(
                                label = AnimeStrings.CHARACTER_SIDE_LEFT,
                                selected = backdrop.side == CharacterBackdropSide.LEFT,
                                onClick = {
                                    actions.onConfigChange(
                                        config.copy(characterBackdrop = backdrop.copy(side = CharacterBackdropSide.LEFT))
                                    )
                                }
                            )
                        }
                    }
                }

                // 4. Lớp Hạt Ma Pháp Canvas (60fps cực nhẹ)
                item(key = "magic_particles") {
                    AnimeSurfaceCard {
                        AnimeSectionHeader(
                            title = AnimeStrings.SECTION_PARTICLES,
                            subtitle = AnimeStrings.SECTION_PARTICLES_DESC
                        )
                        Spacer(Modifier.height(8.dp))
                        AnimeToggleRow(
                            title = AnimeStrings.PARTICLES_TOGGLE_TITLE,
                            description = AnimeStrings.PARTICLES_TOGGLE_DESC,
                            checked = config.particlesEnabled,
                            onCheckedChange = { enabled ->
                                actions.onConfigChange(config.copy(particlesEnabled = enabled))
                            }
                        )
                        if (config.particlesEnabled) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    null to AnimeStrings.PARTICLE_AUTO,
                                    MagicParticleStyle.SNOW_CRYSTALS to AnimeStrings.PARTICLE_SNOW,
                                    MagicParticleStyle.EXPLOSION_EMBERS to AnimeStrings.PARTICLE_EMBERS,
                                    MagicParticleStyle.WATER_BUBBLES to AnimeStrings.PARTICLE_BUBBLES,
                                    MagicParticleStyle.GOLDEN_DUST to AnimeStrings.PARTICLE_GOLD_DUST,
                                    MagicParticleStyle.NONE to AnimeStrings.PARTICLE_NONE
                                ).forEach { (styleOpt, label) ->
                                    AnimeChoiceChip(
                                        label = label,
                                        selected = config.particleStyleOverride == styleOpt,
                                        onClick = {
                                            actions.onConfigChange(config.copy(particleStyleOverride = styleOpt))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Tinh Chỉnh Chất Liệu & Bố Cục Fantasy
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
                                SurfaceMaterial.AXEL_GUILD_DARK to AnimeStrings.MATERIAL_AXEL,
                                SurfaceMaterial.ICE_MANSION_GLASS to AnimeStrings.MATERIAL_ICE,
                                SurfaceMaterial.SEANIME_FROST to AnimeStrings.MATERIAL_GLASS,
                                SurfaceMaterial.PARCHMENT_LIGHT to AnimeStrings.MATERIAL_PARCHMENT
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
                                ShapeGeometry.CRISP to AnimeStrings.SHAPE_CRISP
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
                                BorderStyle.GILDED_DOUBLE to AnimeStrings.BORDER_GILDED,
                                BorderStyle.CRYSTAL_HAIRLINE to AnimeStrings.BORDER_CRYSTAL,
                                BorderStyle.GLASS_SUBTLE to AnimeStrings.BORDER_GLASS,
                                BorderStyle.BORDERLESS to AnimeStrings.BORDER_NONE
                            ).forEach { (border, label) ->
                                AnimeChoiceChip(
                                    label = label,
                                    selected = config.borderStyle == border,
                                    onClick = {
                                        val nextW = if (border == BorderStyle.BORDERLESS) 0f else 1f
                                        updateManual { it.copy(borderStyle = border, borderWidthDp = nextW) }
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
                                TypographyStyle.FANTASY_SERIF to AnimeStrings.FONT_FANTASY_SERIF,
                                TypographyStyle.MODERN_SANS to AnimeStrings.FONT_MODERN,
                                TypographyStyle.ARCHIVE_MONO to AnimeStrings.FONT_MONOSPACE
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

                // 6. Ảnh Nền Bối Cảnh, Hút Màu & Thanh Trượt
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

                        Spacer(Modifier.height(10.dp))
                        AnimeToggleRow(
                            title = AnimeStrings.DYNAMIC_PALETTE_TITLE,
                            description = AnimeStrings.DYNAMIC_PALETTE_DESC,
                            checked = config.useDynamicWallpaperPalette,
                            onCheckedChange = { enabled ->
                                actions.onConfigChange(config.copy(useDynamicWallpaperPalette = enabled))
                            }
                        )

                        Spacer(Modifier.height(8.dp))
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
                            valueRange = 0.42f..1.0f,
                            onValueChange = { v -> updateManual { it.copy(surfaceOpacity = v) } }
                        )
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_CORNER_RADIUS,
                            valueText = "${config.cornerRadiusDp.toInt()}dp",
                            value = config.cornerRadiusDp,
                            valueRange = 4f..24f,
                            onValueChange = { v -> updateManual { it.copy(cornerRadiusDp = v) } }
                        )
                        AnimeSliderRow(
                            label = AnimeStrings.SLIDER_BORDER_WIDTH,
                            valueText = "%.1fdp".format(config.borderWidthDp),
                            value = config.borderWidthDp,
                            valueRange = 0f..2.5f,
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

                // 7. Màu nhấn tự chọn (HEX) + Kiểm tra độ tương phản WCAG 4.5:1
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

                // 8. Sổ lưu Preset cá nhân & Xuất nhập JSON / theme.css / Đặt lại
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
private fun CharacterPackCard(
    meta: FantasyCharacterMeta,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalAnimeDesignTokens.current
    AnimeSurfaceCard(
        elevated = true,
        highlighted = selected,
        onClick = onClick,
        modifier = Modifier
            .width(194.dp)
            .defaultMinSize(minHeight = 104.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ColorSwatchDot(meta.colors.background)
                ColorSwatchDot(meta.colors.surfaceElevated)
                ColorSwatchDot(meta.colors.accent)
                ColorSwatchDot(meta.colors.secondary)
            }
            when (meta.id) {
                FantasyCharacterId.KAZUMA -> AnimeBadge(
                    text = AnimeStrings.BADGE_DEFAULT,
                    containerColor = meta.goldTrim.copy(alpha = 0.20f),
                    contentColor = meta.goldTrim
                )
                FantasyCharacterId.DARKNESS -> AnimeBadge(
                    text = AnimeStrings.BADGE_LIGHT,
                    containerColor = meta.colors.accent.copy(alpha = 0.16f),
                    contentColor = meta.colors.accent
                )
                else -> Unit
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = meta.name,
            color = if (selected) tokens.colors.accent else tokens.colors.onSurface,
            fontFamily = tokens.displayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (14.5f * tokens.fontScale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = meta.title,
            color = tokens.colors.onSurfaceMuted,
            fontFamily = tokens.bodyFontFamily,
            fontSize = (12f * tokens.fontScale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SeriesSubLabel(text: String) {
    val tokens = LocalAnimeDesignTokens.current
    Text(
        text = text.uppercase(),
        color = tokens.goldTrimColor,
        fontFamily = tokens.displayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (11.5f * tokens.fontScale).sp,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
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
private fun ColorSwatchDot(color: Color) {
    val tokens = LocalAnimeDesignTokens.current
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(color)
            .border(0.75.dp, tokens.hairlineDividerColor, CircleShape)
    )
}
