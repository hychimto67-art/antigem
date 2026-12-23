package ai.antigem.ui.theme.anime

import ai.antigem.anime.contract.AnimeDesignTokens
import ai.antigem.anime.contract.AnimePaletteId
import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.BorderStyle
import ai.antigem.anime.contract.LayoutDensity
import ai.antigem.anime.contract.PaletteColors
import ai.antigem.anime.contract.ShapeGeometry
import ai.antigem.anime.contract.StyleEngineId
import ai.antigem.anime.contract.SurfaceMaterial
import ai.antigem.anime.contract.TypographyStyle
import ai.antigem.anime.contract.WallpaperConfig
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * CompositionLocal chuẩn cho toàn bộ hệ thống giao diện Anime Modular Token.
 * Dùng `compositionLocalOf` để chỉ recompose những nhánh thực sự đọc token khi người dùng kéo slider.
 */
val LocalAnimeDesignTokens = compositionLocalOf<AnimeDesignTokens> {
    AnimeStylePresets.resolveTokens(AnimeStylePresets.defaultFantasyConfig())
}

@Composable
fun AnimeTheme(
    config: AnimeThemeConfig,
    extractedWallpaperPalette: PaletteColors? = null,
    content: @Composable () -> Unit
) {
    val tokens = remember(config, extractedWallpaperPalette) {
        AnimeStylePresets.resolveTokens(config, extractedWallpaperPalette)
    }

    val materialColors = remember(tokens.colors) {
        val c = tokens.colors
        if (c.isLight) {
            lightColorScheme(
                primary = c.accent,
                onPrimary = c.onAccent,
                secondary = c.secondary,
                background = c.background,
                onBackground = c.onSurface,
                surface = c.surface,
                onSurface = c.onSurface,
                surfaceVariant = c.surfaceElevated,
                onSurfaceVariant = c.onSurfaceMuted,
                error = c.error
            )
        } else {
            darkColorScheme(
                primary = c.accent,
                onPrimary = c.onAccent,
                secondary = c.secondary,
                background = c.background,
                onBackground = c.onSurface,
                surface = c.surface,
                onSurface = c.onSurface,
                surfaceVariant = c.surfaceElevated,
                onSurfaceVariant = c.onSurfaceMuted,
                error = c.error
            )
        }
    }

    CompositionLocalProvider(LocalAnimeDesignTokens provides tokens) {
        MaterialTheme(
            colorScheme = materialColors,
            content = content
        )
    }
}

/** Xuất cấu hình giao diện hiện tại sang tệp `theme.css` dùng trực tiếp cho dự án web trong WebDevStudio. */
object AnimeThemeCssExporter {
    fun export(tokens: AnimeDesignTokens): String {
        val c = tokens.colors
        val cfg = tokens.config
        val fontDisplay = when (cfg.typographyStyle) {
            TypographyStyle.MODERN -> "'Inter', system-ui, -apple-system, sans-serif"
            TypographyStyle.FANTASY_SERIF -> "'Cormorant Garamond', 'Noto Serif', Georgia, serif"
            TypographyStyle.MONOSPACE -> "'JetBrains Mono', ui-monospace, monospace"
        }
        val fontBody = when (cfg.typographyStyle) {
            TypographyStyle.MONOSPACE -> "'JetBrains Mono', ui-monospace, monospace"
            else -> "'Inter', system-ui, -apple-system, sans-serif"
        }
        return buildString {
            appendLine("/* AntiGem Anime Studio — theme.css */")
            appendLine("/* Style: ${cfg.styleEngineId.key} | Palette: ${cfg.paletteId.key} */")
            appendLine(":root {")
            appendLine("  --ag-bg: ${AnimePalettes.toHexString(c.background)};")
            appendLine("  --ag-surface: ${AnimePalettes.toHexString(c.surface)};")
            appendLine("  --ag-surface-elevated: ${AnimePalettes.toHexString(c.surfaceElevated)};")
            appendLine("  --ag-text: ${AnimePalettes.toHexString(c.onSurface)};")
            appendLine("  --ag-text-muted: ${AnimePalettes.toHexString(c.onSurfaceMuted)};")
            appendLine("  --ag-accent: ${AnimePalettes.toHexString(c.accent)};")
            appendLine("  --ag-on-accent: ${AnimePalettes.toHexString(c.onAccent)};")
            appendLine("  --ag-secondary: ${AnimePalettes.toHexString(c.secondary)};")
            appendLine("  --ag-error: ${AnimePalettes.toHexString(c.error)};")
            appendLine("  --ag-success: ${AnimePalettes.toHexString(c.success)};")
            appendLine("  --ag-warning: ${AnimePalettes.toHexString(c.warning)};")
            appendLine("  --ag-surface-opacity: ${"%.2f".format(cfg.surfaceOpacity)};")
            appendLine("  --ag-radius: ${cfg.cornerRadiusDp.toInt()}px;")
            appendLine("  --ag-border-width: ${"%.1f".format(cfg.borderWidthDp)}px;")
            appendLine("  --ag-font-display: $fontDisplay;")
            appendLine("  --ag-font-body: $fontBody;")
            appendLine("  --ag-font-mono: 'JetBrains Mono', ui-monospace, monospace;")
            appendLine("  --ag-font-scale: ${"%.2f".format(cfg.fontScale)};")
            appendLine("}")
            appendLine()
            appendLine("body {")
            appendLine("  background-color: var(--ag-bg);")
            appendLine("  color: var(--ag-text);")
            appendLine("  font-family: var(--ag-font-body);")
            appendLine("}")
        }
    }
}

/** Mã hóa & giải mã JSON gọn nhẹ cho tính năng Xuất JSON / Nhập JSON preset. */
object AnimeThemeJsonCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun encode(config: AnimeThemeConfig, presetName: String? = config.activePresetName): String {
        val obj = buildJsonObject {
            put("schemaVersion", JsonPrimitive(2))
            if (!presetName.isNullOrBlank()) put("presetName", JsonPrimitive(presetName))
            put("styleEngineId", JsonPrimitive(config.styleEngineId.key))
            put("paletteId", JsonPrimitive(config.paletteId.key))
            put("useDynamicWallpaperPalette", JsonPrimitive(config.useDynamicWallpaperPalette))
            put("surfaceMaterial", JsonPrimitive(config.surfaceMaterial.name))
            put("shapeGeometry", JsonPrimitive(config.shapeGeometry.name))
            put("borderStyle", JsonPrimitive(config.borderStyle.name))
            put("typographyStyle", JsonPrimitive(config.typographyStyle.name))
            put("layoutDensity", JsonPrimitive(config.layoutDensity.name))
            put("surfaceOpacity", JsonPrimitive(config.surfaceOpacity))
            put("cornerRadiusDp", JsonPrimitive(config.cornerRadiusDp))
            put("borderWidthDp", JsonPrimitive(config.borderWidthDp))
            put("fontScale", JsonPrimitive(config.fontScale))
            if (!config.customAccentHex.isNullOrBlank()) {
                put("customAccentHex", JsonPrimitive(config.customAccentHex))
            }
            put("reduceMotion", JsonPrimitive(config.reduceMotion))
            put("scrimAlpha", JsonPrimitive(config.wallpaper.scrimAlpha))
            put("blurRadiusDp", JsonPrimitive(config.wallpaper.blurRadiusDp))
        }
        return json.encodeToString(JsonObject.serializer(), obj)
    }

    fun decodeOrNull(rawJson: String): AnimeThemeConfig? = runCatching {
        val obj = json.parseToJsonElement(rawJson).jsonObject
        fun str(key: String): String? = obj[key]?.jsonPrimitive?.contentOrNull
        fun flt(key: String, default: Float): Float = obj[key]?.jsonPrimitive?.floatOrNull ?: default
        fun bool(key: String, default: Boolean): Boolean = obj[key]?.jsonPrimitive?.booleanOrNull ?: default

        val base = AnimeStylePresets.defaultFantasyConfig()
        val parsed = base.copy(
            styleEngineId = str("styleEngineId")?.let { StyleEngineId.fromKey(it) } ?: base.styleEngineId,
            paletteId = str("paletteId")?.let { AnimePaletteId.fromKey(it) } ?: base.paletteId,
            useDynamicWallpaperPalette = bool("useDynamicWallpaperPalette", false),
            surfaceMaterial = str("surfaceMaterial")?.let { runCatching { SurfaceMaterial.valueOf(it) }.getOrNull() }
                ?: base.surfaceMaterial,
            shapeGeometry = str("shapeGeometry")?.let { runCatching { ShapeGeometry.valueOf(it) }.getOrNull() }
                ?: base.shapeGeometry,
            borderStyle = str("borderStyle")?.let { runCatching { BorderStyle.valueOf(it) }.getOrNull() }
                ?: base.borderStyle,
            typographyStyle = str("typographyStyle")?.let { runCatching { TypographyStyle.valueOf(it) }.getOrNull() }
                ?: base.typographyStyle,
            layoutDensity = str("layoutDensity")?.let { runCatching { LayoutDensity.valueOf(it) }.getOrNull() }
                ?: base.layoutDensity,
            surfaceOpacity = flt("surfaceOpacity", base.surfaceOpacity).coerceIn(0.35f, 1f),
            cornerRadiusDp = flt("cornerRadiusDp", base.cornerRadiusDp).coerceIn(0f, 24f),
            borderWidthDp = flt("borderWidthDp", base.borderWidthDp).coerceIn(0f, 3.5f),
            fontScale = flt("fontScale", base.fontScale).coerceIn(0.85f, 1.35f),
            customAccentHex = str("customAccentHex"),
            reduceMotion = bool("reduceMotion", false),
            wallpaper = WallpaperConfig(
                scrimAlpha = flt("scrimAlpha", base.wallpaper.scrimAlpha).coerceIn(0f, 0.9f),
                blurRadiusDp = flt("blurRadiusDp", base.wallpaper.blurRadiusDp).coerceIn(0f, 24f)
            ),
            activePresetName = str("presetName")
        )
        AnimeStylePresets.withCustomDetection(parsed).copy(activePresetName = parsed.activePresetName)
    }.getOrNull()
}
