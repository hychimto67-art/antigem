package ai.antigem.ui.theme.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.AnimeDesignTokens
import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.BorderStyle
import ai.antigem.anime.contract.FantasyCharacterId
import ai.antigem.anime.contract.FantasyFrameVariant
import ai.antigem.anime.contract.LayoutDensity
import ai.antigem.anime.contract.MagicParticleStyle
import ai.antigem.anime.contract.PaletteColors
import ai.antigem.anime.contract.ShapeGeometry
import ai.antigem.anime.contract.SurfaceMaterial
import ai.antigem.anime.contract.TypographyStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Immutable
data class FantasyFramePresetMeta(
    val id: FantasyFrameVariant,
    val title: String,
    val seriesTag: String,
    val description: String,
    val material: SurfaceMaterial,
    val shape: ShapeGeometry,
    val border: BorderStyle,
    val typography: TypographyStyle,
    val density: LayoutDensity,
    val defaultCornerDp: Float,
    val defaultBorderDp: Float,
    val defaultSurfaceOpacity: Float
)

object AnimeStylePresets {

    /** 3 Biến Thể Khung Fantasy thuần khiết (Re:Zero × KonoSuba × Seanime Glass). */
    val frameVariants: List<FantasyFramePresetMeta> = listOf(
        FantasyFramePresetMeta(
            id = FantasyFrameVariant.AXEL_GUILD,
            title = AnimeStrings.FRAME_AXEL_GUILD,
            seriesTag = AnimeStrings.FRAME_AXEL_GUILD_TAG,
            description = AnimeStrings.FRAME_AXEL_GUILD_DESC,
            material = SurfaceMaterial.AXEL_GUILD_DARK,
            shape = ShapeGeometry.STANDARD,
            border = BorderStyle.GILDED_DOUBLE,
            typography = TypographyStyle.FANTASY_SERIF,
            density = LayoutDensity.BALANCED,
            defaultCornerDp = 12f,
            defaultBorderDp = 1f,
            defaultSurfaceOpacity = 0.90f
        ),
        FantasyFramePresetMeta(
            id = FantasyFrameVariant.ICE_MANSION,
            title = AnimeStrings.FRAME_ICE_MANSION,
            seriesTag = AnimeStrings.FRAME_ICE_MANSION_TAG,
            description = AnimeStrings.FRAME_ICE_MANSION_DESC,
            material = SurfaceMaterial.ICE_MANSION_GLASS,
            shape = ShapeGeometry.CRISP,
            border = BorderStyle.CRYSTAL_HAIRLINE,
            typography = TypographyStyle.FANTASY_SERIF,
            density = LayoutDensity.BALANCED,
            defaultCornerDp = 10f,
            defaultBorderDp = 1f,
            defaultSurfaceOpacity = 0.84f
        ),
        FantasyFramePresetMeta(
            id = FantasyFrameVariant.SEANIME_GLASS,
            title = AnimeStrings.FRAME_SEANIME_GLASS,
            seriesTag = AnimeStrings.FRAME_SEANIME_GLASS_TAG,
            description = AnimeStrings.FRAME_SEANIME_GLASS_DESC,
            material = SurfaceMaterial.SEANIME_FROST,
            shape = ShapeGeometry.SOFT,
            border = BorderStyle.GLASS_SUBTLE,
            typography = TypographyStyle.MODERN_SANS,
            density = LayoutDensity.SPACIOUS,
            defaultCornerDp = 16f,
            defaultBorderDp = 1f,
            defaultSurfaceOpacity = 0.68f
        )
    )

    fun defaultFantasyConfig(): AnimeThemeConfig = applyFrameVariant(
        base = AnimeThemeConfig(characterId = FantasyCharacterId.KAZUMA),
        variant = FantasyFrameVariant.AXEL_GUILD
    )

    /** Chọn 1 trong 3 biến thể khung Fantasy mà vẫn giữ nguyên nhân vật và ảnh nền người dùng chọn. */
    fun applyFrameVariant(base: AnimeThemeConfig, variant: FantasyFrameVariant): AnimeThemeConfig {
        val preset = frameVariants.firstOrNull { it.id == variant }
            ?: return base.copy(frameVariant = FantasyFrameVariant.CUSTOM)
        val effectiveMaterial = if (base.characterId == FantasyCharacterId.DARKNESS && variant == FantasyFrameVariant.AXEL_GUILD) {
            SurfaceMaterial.PARCHMENT_LIGHT
        } else {
            preset.material
        }
        return base.copy(
            frameVariant = preset.id,
            surfaceMaterial = effectiveMaterial,
            shapeGeometry = preset.shape,
            borderStyle = preset.border,
            typographyStyle = preset.typography,
            layoutDensity = preset.density,
            cornerRadiusDp = preset.defaultCornerDp,
            borderWidthDp = preset.defaultBorderDp,
            surfaceOpacity = preset.defaultSurfaceOpacity,
            activePresetName = null
        )
    }

    /** Chuyển nhân vật chủ đạo, tự đồng bộ chất liệu giấy da cho Darkness và tắt override hạt nếu cần. */
    fun applyCharacter(base: AnimeThemeConfig, characterId: FantasyCharacterId): AnimeThemeConfig {
        val useDynamic = characterId == FantasyCharacterId.CUSTOM_CHARACTER
        val nextMaterial = when {
            characterId == FantasyCharacterId.DARKNESS -> SurfaceMaterial.PARCHMENT_LIGHT
            base.surfaceMaterial == SurfaceMaterial.PARCHMENT_LIGHT -> when (base.frameVariant) {
                FantasyFrameVariant.ICE_MANSION -> SurfaceMaterial.ICE_MANSION_GLASS
                FantasyFrameVariant.SEANIME_GLASS -> SurfaceMaterial.SEANIME_FROST
                else -> SurfaceMaterial.AXEL_GUILD_DARK
            }
            else -> base.surfaceMaterial
        }
        return base.copy(
            characterId = characterId,
            useDynamicWallpaperPalette = useDynamic,
            surfaceMaterial = nextMaterial,
            customAccentHex = null,
            activePresetName = null
        )
    }

    /** Kiểm tra nếu người dùng chỉnh lẻ các trục/slider thì tự chuyển sang chế độ `CUSTOM`. */
    fun withCustomDetection(updated: AnimeThemeConfig): AnimeThemeConfig {
        val matched = frameVariants.firstOrNull { p ->
            val matMatches = p.material == updated.surfaceMaterial ||
                (updated.characterId == FantasyCharacterId.DARKNESS && updated.surfaceMaterial == SurfaceMaterial.PARCHMENT_LIGHT && p.id == FantasyFrameVariant.AXEL_GUILD)
            matMatches &&
                p.shape == updated.shapeGeometry &&
                p.border == updated.borderStyle &&
                p.typography == updated.typographyStyle &&
                p.density == updated.layoutDensity &&
                abs(p.defaultCornerDp - updated.cornerRadiusDp) < 0.25f &&
                abs(p.defaultBorderDp - updated.borderWidthDp) < 0.15f &&
                abs(p.defaultSurfaceOpacity - updated.surfaceOpacity) < 0.02f
        }
        return updated.copy(
            frameVariant = matched?.id ?: FantasyFrameVariant.CUSTOM,
            activePresetName = null
        )
    }

    /** Phân giải AnimeThemeConfig + bảng màu trích từ ảnh cục bộ thành AnimeDesignTokens @Immutable. */
    fun resolveTokens(
        config: AnimeThemeConfig,
        extractedWallpaperPalette: PaletteColors? = null
    ): AnimeDesignTokens {
        val charMeta = AnimePalettes.metaFor(config.characterId)
        val wantsExtracted = (config.useDynamicWallpaperPalette || config.characterId == FantasyCharacterId.CUSTOM_CHARACTER) &&
            extractedWallpaperPalette != null
        val basePalette = if (wantsExtracted) {
            extractedWallpaperPalette!!
        } else {
            charMeta.colors
        }

        val customAccent = AnimePalettes.parseHexColorOrNull(config.customAccentHex)
        val resolvedColors = if (customAccent != null) {
            basePalette.copy(
                accent = customAccent,
                onAccent = AnimePalettes.bestOnColor(customAccent)
            )
        } else {
            basePalette
        }

        val goldTrim = if (customAccent != null) {
            customAccent
        } else if (wantsExtracted) {
            resolvedColors.accent
        } else {
            charMeta.goldTrim
        }

        val clampedRadius = config.cornerRadiusDp.coerceIn(4f, 24f)
        val cardShape = buildShape(config.shapeGeometry, clampedRadius)
        val chipShape = buildShape(config.shapeGeometry, (clampedRadius * 0.78f).coerceIn(4f, 20f))
        val buttonShape = buildShape(config.shapeGeometry, (clampedRadius * 0.85f).coerceIn(4f, 22f))

        val effectiveOpacity = when (config.surfaceMaterial) {
            SurfaceMaterial.SEANIME_FROST -> config.surfaceOpacity.coerceIn(0.42f, 0.88f)
            SurfaceMaterial.ICE_MANSION_GLASS -> config.surfaceOpacity.coerceIn(0.62f, 0.94f)
            SurfaceMaterial.AXEL_GUILD_DARK -> config.surfaceOpacity.coerceIn(0.70f, 0.98f)
            SurfaceMaterial.PARCHMENT_LIGHT -> config.surfaceOpacity.coerceIn(0.78f, 1.0f)
        }

        val cardSurface = resolvedColors.surface.copy(alpha = effectiveOpacity)
        val elevatedCardSurface = resolvedColors.surfaceElevated.copy(
            alpha = (effectiveOpacity + 0.05f).coerceAtMost(1f)
        )

        val borderWidthDp = when (config.borderStyle) {
            BorderStyle.BORDERLESS -> 0f
            else -> config.borderWidthDp.coerceIn(0.5f, 2.5f)
        }

        val borderColor = when (config.borderStyle) {
            BorderStyle.GILDED_DOUBLE -> goldTrim.copy(alpha = if (resolvedColors.isLight) 0.56f else 0.44f)
            BorderStyle.CRYSTAL_HAIRLINE -> resolvedColors.accent.copy(alpha = if (resolvedColors.isLight) 0.48f else 0.38f)
            BorderStyle.GLASS_SUBTLE -> resolvedColors.onSurface.copy(alpha = if (resolvedColors.isLight) 0.18f else 0.14f)
            BorderStyle.BORDERLESS -> Color.Transparent
        }

        val innerBorderColor = when (config.borderStyle) {
            BorderStyle.GILDED_DOUBLE -> goldTrim.copy(alpha = if (resolvedColors.isLight) 0.28f else 0.20f)
            BorderStyle.CRYSTAL_HAIRLINE -> resolvedColors.secondary.copy(alpha = if (resolvedColors.isLight) 0.24f else 0.18f)
            BorderStyle.GLASS_SUBTLE -> Color.White.copy(alpha = if (resolvedColors.isLight) 0.28f else 0.07f)
            BorderStyle.BORDERLESS -> Color.Transparent
        }

        val hairlineDivider = goldTrim.copy(alpha = if (resolvedColors.isLight) 0.24f else 0.16f)
        val scrimBase = if (resolvedColors.isLight) Color(0xFF281F12) else Color(0xFF0A0B12)
        val scrimColor = scrimBase.copy(alpha = config.wallpaper.scrimAlpha.coerceIn(0f, 0.90f))

        val displayFont = when (config.typographyStyle) {
            TypographyStyle.FANTASY_SERIF -> FontFamily.Serif
            TypographyStyle.MODERN_SANS -> FontFamily.SansSerif
            TypographyStyle.ARCHIVE_MONO -> FontFamily.Monospace
        }
        val bodyFont = when (config.typographyStyle) {
            TypographyStyle.FANTASY_SERIF -> FontFamily.SansSerif
            TypographyStyle.MODERN_SANS -> FontFamily.SansSerif
            TypographyStyle.ARCHIVE_MONO -> FontFamily.Monospace
        }

        val (cardPad, sectionGap, itemGap) = when (config.layoutDensity) {
            LayoutDensity.SPACIOUS -> Triple(18.dp, 20.dp, 12.dp)
            LayoutDensity.BALANCED -> Triple(14.dp, 16.dp, 10.dp)
            LayoutDensity.COMPACT -> Triple(10.dp, 12.dp, 8.dp)
        }

        val effectiveParticle = when {
            config.reduceMotion || !config.particlesEnabled -> MagicParticleStyle.NONE
            config.particleStyleOverride != null -> config.particleStyleOverride
            else -> charMeta.defaultParticle
        }

        val accentContrast = AnimePalettes.contrastRatio(resolvedColors.accent, resolvedColors.surface)
        val textContrast = AnimePalettes.contrastRatio(resolvedColors.onSurface, resolvedColors.surface)
        val hasContrastIssue = accentContrast < 4.5f || textContrast < 4.5f

        return AnimeDesignTokens(
            config = config,
            characterId = config.characterId,
            frameVariant = config.frameVariant,
            particleStyle = effectiveParticle,
            colors = resolvedColors,
            goldTrimColor = goldTrim,
            cardSurface = cardSurface,
            elevatedCardSurface = elevatedCardSurface,
            borderColor = borderColor,
            innerBorderColor = innerBorderColor,
            hairlineDividerColor = hairlineDivider,
            scrimColor = scrimColor,
            cardShape = cardShape,
            chipShape = chipShape,
            buttonShape = buttonShape,
            cornerRadius = clampedRadius.dp,
            borderWidth = borderWidthDp.dp,
            displayFontFamily = displayFont,
            bodyFontFamily = bodyFont,
            codeFontFamily = FontFamily.Monospace,
            fontScale = config.fontScale.coerceIn(0.85f, 1.35f),
            cardPadding = cardPad,
            sectionSpacing = sectionGap,
            itemSpacing = itemGap,
            accentContrastOnSurface = accentContrast,
            hasLowContrastWarning = hasContrastIssue,
            reduceMotion = config.reduceMotion
        )
    }

    private fun buildShape(geometry: ShapeGeometry, radiusDp: Float): Shape = when (geometry) {
        ShapeGeometry.STANDARD -> RoundedCornerShape(radiusDp.dp)
        ShapeGeometry.SOFT -> RoundedCornerShape((radiusDp + 4f).coerceAtMost(24f).dp)
        ShapeGeometry.CRISP -> RoundedCornerShape(radiusDp.coerceAtMost(8f).dp)
    }
}
