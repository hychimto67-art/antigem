package ai.antigem.ui.theme.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.AnimeDesignTokens
import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.BorderStyle
import ai.antigem.anime.contract.LayoutDensity
import ai.antigem.anime.contract.PaletteColors
import ai.antigem.anime.contract.ShapeGeometry
import ai.antigem.anime.contract.StyleEngineId
import ai.antigem.anime.contract.SurfaceMaterial
import ai.antigem.anime.contract.TypographyStyle
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Immutable
data class StyleEnginePresetMeta(
    val id: StyleEngineId,
    val title: String,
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

    val all: List<StyleEnginePresetMeta> = listOf(
        StyleEnginePresetMeta(
            id = StyleEngineId.FANTASY_GUILD,
            title = AnimeStrings.STYLE_FANTASY_GUILD,
            description = AnimeStrings.STYLE_FANTASY_GUILD_DESC,
            material = SurfaceMaterial.FANTASY_GUILD,
            shape = ShapeGeometry.STANDARD,
            border = BorderStyle.GILDED_HAIRLINE,
            typography = TypographyStyle.FANTASY_SERIF,
            density = LayoutDensity.BALANCED,
            defaultCornerDp = 12f,
            defaultBorderDp = 1f,
            defaultSurfaceOpacity = 0.90f
        ),
        StyleEnginePresetMeta(
            id = StyleEngineId.SEANIME_GLASS,
            title = AnimeStrings.STYLE_SEANIME_GLASS,
            description = AnimeStrings.STYLE_SEANIME_GLASS_DESC,
            material = SurfaceMaterial.SEANIME_GLASS,
            shape = ShapeGeometry.SOFT,
            border = BorderStyle.TECH_HAIRLINE,
            typography = TypographyStyle.MODERN,
            density = LayoutDensity.SPACIOUS,
            defaultCornerDp = 16f,
            defaultBorderDp = 1f,
            defaultSurfaceOpacity = 0.68f
        ),
        StyleEnginePresetMeta(
            id = StyleEngineId.ZENLESS_STREET,
            title = AnimeStrings.STYLE_ZENLESS_STREET,
            description = AnimeStrings.STYLE_ZENLESS_STREET_DESC,
            material = SurfaceMaterial.ZENLESS_BLOCK,
            shape = ShapeGeometry.SHARP,
            border = BorderStyle.STREET_BOLD,
            typography = TypographyStyle.MODERN,
            density = LayoutDensity.BALANCED,
            defaultCornerDp = 6f,
            defaultBorderDp = 2.5f,
            defaultSurfaceOpacity = 0.96f
        ),
        StyleEnginePresetMeta(
            id = StyleEngineId.PHANTOM_SLASH,
            title = AnimeStrings.STYLE_PHANTOM_SLASH,
            description = AnimeStrings.STYLE_PHANTOM_SLASH_DESC,
            material = SurfaceMaterial.ZENLESS_BLOCK,
            shape = ShapeGeometry.PHANTOM_CUT,
            border = BorderStyle.STREET_BOLD,
            typography = TypographyStyle.MODERN,
            density = LayoutDensity.COMPACT,
            defaultCornerDp = 12f,
            defaultBorderDp = 2f,
            defaultSurfaceOpacity = 0.95f
        ),
        StyleEnginePresetMeta(
            id = StyleEngineId.HERMES_CONSOLE,
            title = AnimeStrings.STYLE_HERMES_CONSOLE,
            description = AnimeStrings.STYLE_HERMES_CONSOLE_DESC,
            material = SurfaceMaterial.DOKI_FLAT,
            shape = ShapeGeometry.SHARP,
            border = BorderStyle.TECH_HAIRLINE,
            typography = TypographyStyle.MONOSPACE,
            density = LayoutDensity.COMPACT,
            defaultCornerDp = 4f,
            defaultBorderDp = 1f,
            defaultSurfaceOpacity = 0.94f
        ),
        StyleEnginePresetMeta(
            id = StyleEngineId.DOKI_STUDIO,
            title = AnimeStrings.STYLE_DOKI_STUDIO,
            description = AnimeStrings.STYLE_DOKI_STUDIO_DESC,
            material = SurfaceMaterial.DOKI_FLAT,
            shape = ShapeGeometry.STANDARD,
            border = BorderStyle.BORDERLESS,
            typography = TypographyStyle.MODERN,
            density = LayoutDensity.SPACIOUS,
            defaultCornerDp = 12f,
            defaultBorderDp = 0f,
            defaultSurfaceOpacity = 0.92f
        )
    )

    fun defaultFantasyConfig(): AnimeThemeConfig = applyStyleEngine(
        base = AnimeThemeConfig(),
        styleId = StyleEngineId.FANTASY_GUILD
    )

    /** Áp dụng một trong 6 Style Engine mà vẫn giữ nguyên Bảng màu và Ảnh nền người dùng chọn. */
    fun applyStyleEngine(base: AnimeThemeConfig, styleId: StyleEngineId): AnimeThemeConfig {
        val preset = all.firstOrNull { it.id == styleId } ?: return base.copy(styleEngineId = StyleEngineId.CUSTOM)
        return base.copy(
            styleEngineId = preset.id,
            surfaceMaterial = preset.material,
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

    /**
     * Khi người dùng chỉnh lẻ bất kỳ trục hoặc thanh trượt nào, tự kiểm tra:
     * nếu không còn trùng 100% với Style Engine nào thì tự chuyển sang `CUSTOM` (Tự thiết kế).
     */
    fun withCustomDetection(updated: AnimeThemeConfig): AnimeThemeConfig {
        val matched = all.firstOrNull { p ->
            p.material == updated.surfaceMaterial &&
                p.shape == updated.shapeGeometry &&
                p.border == updated.borderStyle &&
                p.typography == updated.typographyStyle &&
                p.density == updated.layoutDensity &&
                abs(p.defaultCornerDp - updated.cornerRadiusDp) < 0.25f &&
                abs(p.defaultBorderDp - updated.borderWidthDp) < 0.15f &&
                abs(p.defaultSurfaceOpacity - updated.surfaceOpacity) < 0.02f
        }
        return updated.copy(
            styleEngineId = matched?.id ?: StyleEngineId.CUSTOM,
            activePresetName = null
        )
    }

    /** Phân giải AnimeThemeConfig + bảng màu hút từ ảnh nền (nếu có) thành AnimeDesignTokens @Immutable. */
    fun resolveTokens(
        config: AnimeThemeConfig,
        extractedWallpaperPalette: PaletteColors? = null
    ): AnimeDesignTokens {
        val basePalette = if (config.useDynamicWallpaperPalette && extractedWallpaperPalette != null) {
            extractedWallpaperPalette
        } else {
            AnimePalettes.colorsFor(config.paletteId)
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

        val clampedRadius = config.cornerRadiusDp.coerceIn(0f, 24f)
        val cardShape = buildShape(config.shapeGeometry, clampedRadius)
        val chipShape = buildShape(config.shapeGeometry, (clampedRadius * 0.75f).coerceIn(0f, 20f))
        val buttonShape = buildShape(config.shapeGeometry, (clampedRadius * 0.85f).coerceIn(0f, 22f))

        val effectiveOpacity = when (config.surfaceMaterial) {
            SurfaceMaterial.SEANIME_GLASS -> config.surfaceOpacity.coerceIn(0.35f, 0.88f)
            SurfaceMaterial.FANTASY_GUILD -> config.surfaceOpacity.coerceIn(0.60f, 0.98f)
            SurfaceMaterial.DOKI_FLAT -> config.surfaceOpacity.coerceIn(0.75f, 1.0f)
            SurfaceMaterial.ZENLESS_BLOCK -> config.surfaceOpacity.coerceIn(0.85f, 1.0f)
        }

        val cardSurface = resolvedColors.surface.copy(alpha = effectiveOpacity)
        val elevatedCardSurface = resolvedColors.surfaceElevated.copy(
            alpha = (effectiveOpacity + 0.05f).coerceAtMost(1f)
        )

        val borderWidthDp = when (config.borderStyle) {
            BorderStyle.BORDERLESS -> 0f
            else -> config.borderWidthDp.coerceIn(0f, 3.5f)
        }

        val borderColor = when (config.borderStyle) {
            BorderStyle.GILDED_HAIRLINE -> resolvedColors.accent.copy(alpha = if (resolvedColors.isLight) 0.42f else 0.34f)
            BorderStyle.STREET_BOLD -> resolvedColors.accent.copy(alpha = 0.88f)
            BorderStyle.TECH_HAIRLINE -> resolvedColors.onSurface.copy(alpha = if (resolvedColors.isLight) 0.20f else 0.16f)
            BorderStyle.BORDERLESS -> Color.Transparent
        }

        val hairlineDivider = resolvedColors.onSurface.copy(alpha = if (resolvedColors.isLight) 0.12f else 0.10f)
        val scrimBase = if (resolvedColors.isLight) Color(0xFF1F1912) else Color(0xFF0A0912)
        val scrimColor = scrimBase.copy(alpha = config.wallpaper.scrimAlpha.coerceIn(0f, 0.90f))

        val displayFont = when (config.typographyStyle) {
            TypographyStyle.MODERN -> FontFamily.SansSerif
            TypographyStyle.FANTASY_SERIF -> FontFamily.Serif
            TypographyStyle.MONOSPACE -> FontFamily.Monospace
        }
        val bodyFont = when (config.typographyStyle) {
            TypographyStyle.MODERN -> FontFamily.SansSerif
            TypographyStyle.FANTASY_SERIF -> FontFamily.SansSerif
            TypographyStyle.MONOSPACE -> FontFamily.Monospace
        }

        val (cardPad, sectionGap, itemGap) = when (config.layoutDensity) {
            LayoutDensity.SPACIOUS -> Triple(18.dp, 20.dp, 12.dp)
            LayoutDensity.BALANCED -> Triple(14.dp, 16.dp, 10.dp)
            LayoutDensity.COMPACT -> Triple(10.dp, 12.dp, 8.dp)
        }

        val accentContrast = AnimePalettes.contrastRatio(resolvedColors.accent, resolvedColors.surface)
        val textContrast = AnimePalettes.contrastRatio(resolvedColors.onSurface, resolvedColors.surface)
        val hasContrastIssue = accentContrast < 4.5f || textContrast < 4.5f

        return AnimeDesignTokens(
            config = config,
            colors = resolvedColors,
            cardSurface = cardSurface,
            elevatedCardSurface = elevatedCardSurface,
            borderColor = borderColor,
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
        ShapeGeometry.SHARP -> RoundedCornerShape(radiusDp.coerceAtMost(6f).dp)
        ShapeGeometry.PHANTOM_CUT -> CutCornerShape(
            topStart = radiusDp.dp,
            topEnd = (radiusDp * 0.25f).dp,
            bottomEnd = radiusDp.dp,
            bottomStart = (radiusDp * 0.25f).dp
        )
    }
}
