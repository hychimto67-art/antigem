package ai.antigem.anime.contract

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.StateFlow

// --- 5 Trục Thiết Kế Mô-đun ---

enum class SurfaceMaterial {
    FANTASY_GUILD,
    SEANIME_GLASS,
    DOKI_FLAT,
    ZENLESS_BLOCK
}

enum class ShapeGeometry {
    STANDARD,
    SOFT,
    SHARP,
    PHANTOM_CUT
}

enum class BorderStyle {
    GILDED_HAIRLINE,
    STREET_BOLD,
    TECH_HAIRLINE,
    BORDERLESS
}

enum class TypographyStyle {
    MODERN,
    FANTASY_SERIF,
    MONOSPACE
}

enum class LayoutDensity {
    SPACIOUS,
    BALANCED,
    COMPACT
}

// --- 6 Style Engine + Tự thiết kế ---

enum class StyleEngineId(val key: String) {
    FANTASY_GUILD("fantasy_guild"),
    SEANIME_GLASS("seanime_glass"),
    ZENLESS_STREET("zenless_street"),
    PHANTOM_SLASH("phantom_slash"),
    HERMES_CONSOLE("hermes_console"),
    DOKI_STUDIO("doki_studio"),
    CUSTOM("custom");

    companion object {
        fun fromKey(key: String): StyleEngineId =
            entries.firstOrNull { it.key == key } ?: FANTASY_GUILD
    }
}

// --- 6 Bảng màu Anime + Sáng Giấy Da ---

enum class AnimePaletteId(val key: String) {
    SUNSET_BLESSING("sunset_blessing"),
    PARCHMENT_LIGHT("parchment_light"),
    SILENT_GALAXY("silent_galaxy"),
    NEON_NIGHT("neon_night"),
    CURSED_INK("cursed_ink"),
    TWILIGHT_LETTER("twilight_letter"),
    PHANTOM_KNIGHT("phantom_knight");

    companion object {
        fun fromKey(key: String): AnimePaletteId =
            entries.firstOrNull { it.key == key } ?: SUNSET_BLESSING
    }
}

@Immutable
data class PaletteColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val secondary: Color,
    val error: Color,
    val success: Color,
    val warning: Color,
    val isLight: Boolean
)

@Immutable
data class WallpaperConfig(
    val uri: String? = null,
    val isGif: Boolean = false,
    val scrimAlpha: Float = 0.45f,
    val blurRadiusDp: Float = 6f
)

@Immutable
data class AnimeThemeConfig(
    val styleEngineId: StyleEngineId = StyleEngineId.FANTASY_GUILD,
    val paletteId: AnimePaletteId = AnimePaletteId.SUNSET_BLESSING,
    val useDynamicWallpaperPalette: Boolean = false,
    val surfaceMaterial: SurfaceMaterial = SurfaceMaterial.FANTASY_GUILD,
    val shapeGeometry: ShapeGeometry = ShapeGeometry.STANDARD,
    val borderStyle: BorderStyle = BorderStyle.GILDED_HAIRLINE,
    val typographyStyle: TypographyStyle = TypographyStyle.FANTASY_SERIF,
    val layoutDensity: LayoutDensity = LayoutDensity.BALANCED,
    val surfaceOpacity: Float = 0.90f,
    val cornerRadiusDp: Float = 12f,
    val borderWidthDp: Float = 1f,
    val fontScale: Float = 1.0f,
    val customAccentHex: String? = null,
    val reduceMotion: Boolean = false,
    val wallpaper: WallpaperConfig = WallpaperConfig(),
    val activePresetName: String? = null
)

@Immutable
data class SavedThemePreset(
    val id: String,
    val name: String,
    val config: AnimeThemeConfig
)

/**
 * Token đã phân giải, đánh dấu @Immutable và cấp qua CompositionLocal
 * để mọi component Compose render mượt 60fps không recompose thừa.
 */
@Immutable
data class AnimeDesignTokens(
    val config: AnimeThemeConfig,
    val colors: PaletteColors,
    val cardSurface: Color,
    val elevatedCardSurface: Color,
    val borderColor: Color,
    val hairlineDividerColor: Color,
    val scrimColor: Color,
    val cardShape: Shape,
    val chipShape: Shape,
    val buttonShape: Shape,
    val cornerRadius: Dp,
    val borderWidth: Dp,
    val displayFontFamily: FontFamily,
    val bodyFontFamily: FontFamily,
    val codeFontFamily: FontFamily,
    val fontScale: Float,
    val cardPadding: Dp,
    val sectionSpacing: Dp,
    val itemSpacing: Dp,
    val accentContrastOnSurface: Float,
    val hasLowContrastWarning: Boolean,
    val reduceMotion: Boolean
)

/**
 * Hợp đồng lưu trữ & trích xuất dữ liệu nền do @coder cài đặt.
 */
interface AnimeThemeRepositoryContract {
    val config: StateFlow<AnimeThemeConfig>
    val extractedWallpaperPalette: StateFlow<PaletteColors?>
    val savedPresets: StateFlow<List<SavedThemePreset>>
}

/**
 * Hợp đồng hành động UI cho màn Cài đặt Giao diện.
 */
interface AnimeThemeActions {
    fun onConfigChange(newConfig: AnimeThemeConfig)
    fun onPickStaticWallpaper()
    fun onPickGifWallpaper()
    fun onClearWallpaper()
    fun onSavePreset(name: String, config: AnimeThemeConfig)
    fun onApplyPreset(preset: SavedThemePreset)
    fun onDeletePreset(presetId: String)
    fun onExportJson(jsonContent: String)
    fun onImportJsonRequest()
    fun onExportThemeCss(cssContent: String)
    fun onResetToFantasyDefault()
}
