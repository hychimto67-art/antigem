package ai.antigem.anime.contract

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.StateFlow

// --- Hệ thống Nhân Vật Chủ Đạo Anime Fantasy (Re:Zero × KonoSuba) ---

enum class FantasySeries {
    RE_ZERO,
    KONOSUBA,
    CUSTOM
}

enum class FantasyCharacterId(val key: String, val series: FantasySeries) {
    // Re:Zero
    EMILIA("emilia", FantasySeries.RE_ZERO),
    REM("rem", FantasySeries.RE_ZERO),
    BEATRICE("beatrice", FantasySeries.RE_ZERO),
    SUBARU("subaru", FantasySeries.RE_ZERO),

    // KonoSuba
    MEGUMIN("megumin", FantasySeries.KONOSUBA),
    AQUA("aqua", FantasySeries.KONOSUBA),
    DARKNESS("darkness", FantasySeries.KONOSUBA),
    KAZUMA("kazuma", FantasySeries.KONOSUBA),

    // Tự nạp nhân vật tách nền PNG/WebP/GIF cục bộ
    CUSTOM_CHARACTER("custom_character", FantasySeries.CUSTOM);

    companion object {
        fun fromKey(key: String?): FantasyCharacterId = when (key?.lowercase()) {
            "emilia" -> EMILIA
            "rem" -> REM
            "beatrice" -> BEATRICE
            "subaru" -> SUBARU
            "megumin" -> MEGUMIN
            "aqua" -> AQUA
            "darkness", "parchment_light" -> DARKNESS
            "kazuma", "sunset_blessing" -> KAZUMA
            "custom_character", "custom" -> CUSTOM_CHARACTER
            else -> KAZUMA
        }
    }
}

// --- 3 Biến Thể Khung Fantasy RPG ---

enum class FantasyFrameVariant(val key: String) {
    AXEL_GUILD("axel_guild"),
    ICE_MANSION("ice_mansion"),
    SEANIME_GLASS("seanime_glass"),
    CUSTOM("custom");

    companion object {
        fun fromKey(key: String?): FantasyFrameVariant = when (key?.lowercase()) {
            "axel_guild", "fantasy_guild" -> AXEL_GUILD
            "ice_mansion" -> ICE_MANSION
            "seanime_glass" -> SEANIME_GLASS
            "custom" -> CUSTOM
            else -> AXEL_GUILD
        }
    }
}

// --- Hạt Ma Pháp Canvas (60fps cực nhẹ, tự dừng khi mở bàn phím/WebView) ---

enum class MagicParticleStyle(val key: String) {
    NONE("none"),
    SNOW_CRYSTALS("snow_crystals"),
    EXPLOSION_EMBERS("explosion_embers"),
    WATER_BUBBLES("water_bubbles"),
    GOLDEN_DUST("golden_dust");

    companion object {
        fun fromKey(key: String?): MagicParticleStyle? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

// --- Trục Tinh Chỉnh Chất Liệu Fantasy ---

enum class SurfaceMaterial {
    AXEL_GUILD_DARK,
    ICE_MANSION_GLASS,
    SEANIME_FROST,
    PARCHMENT_LIGHT
}

enum class ShapeGeometry {
    STANDARD,
    SOFT,
    CRISP
}

enum class BorderStyle {
    GILDED_DOUBLE,
    CRYSTAL_HAIRLINE,
    GLASS_SUBTLE,
    BORDERLESS
}

enum class TypographyStyle {
    FANTASY_SERIF,
    MODERN_SANS,
    ARCHIVE_MONO
}

enum class LayoutDensity {
    SPACIOUS,
    BALANCED,
    COMPACT
}

enum class CharacterBackdropSide {
    RIGHT,
    LEFT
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
data class CharacterBackdropConfig(
    val enabled: Boolean = true,
    val opacity: Float = 0.52f,
    val scale: Float = 1.0f,
    val side: CharacterBackdropSide = CharacterBackdropSide.RIGHT,
    val customCharacterUri: String? = null,
    val customCharacterIsGif: Boolean = false,
    val customCharacterName: String? = null
)

@Immutable
data class CharacterAssetSpec(
    val characterId: FantasyCharacterId,
    val uri: String? = null,
    val isGif: Boolean = false,
    val displayName: String,
    val titleBadge: String
)

/**
 * Nguồn cung cấp ảnh nhân vật thật (PNG/WebP/GIF) cục bộ từ bộ nhớ máy hoặc assets.
 * Tuyệt đối không vẽ nhân vật bằng code và không tải từ CDN ngoài.
 */
interface CharacterAssetProvider {
    fun resolveCharacterAsset(
        characterId: FantasyCharacterId,
        customUri: String?,
        customIsGif: Boolean,
        customName: String? = null
    ): CharacterAssetSpec
}

@Immutable
data class AnimeThemeConfig(
    val characterId: FantasyCharacterId = FantasyCharacterId.KAZUMA,
    val frameVariant: FantasyFrameVariant = FantasyFrameVariant.AXEL_GUILD,
    val useDynamicWallpaperPalette: Boolean = false,
    val surfaceMaterial: SurfaceMaterial = SurfaceMaterial.AXEL_GUILD_DARK,
    val shapeGeometry: ShapeGeometry = ShapeGeometry.STANDARD,
    val borderStyle: BorderStyle = BorderStyle.GILDED_DOUBLE,
    val typographyStyle: TypographyStyle = TypographyStyle.FANTASY_SERIF,
    val layoutDensity: LayoutDensity = LayoutDensity.BALANCED,
    val particlesEnabled: Boolean = true,
    val particleStyleOverride: MagicParticleStyle? = null,
    val surfaceOpacity: Float = 0.90f,
    val cornerRadiusDp: Float = 12f,
    val borderWidthDp: Float = 1f,
    val fontScale: Float = 1.0f,
    val customAccentHex: String? = null,
    val reduceMotion: Boolean = false,
    val wallpaper: WallpaperConfig = WallpaperConfig(),
    val characterBackdrop: CharacterBackdropConfig = CharacterBackdropConfig(),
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
    val characterId: FantasyCharacterId,
    val frameVariant: FantasyFrameVariant,
    val particleStyle: MagicParticleStyle,
    val colors: PaletteColors,
    val goldTrimColor: Color,
    val cardSurface: Color,
    val elevatedCardSurface: Color,
    val borderColor: Color,
    val innerBorderColor: Color,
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
 * Hợp đồng lưu trữ & trích xuất dữ liệu nền.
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
    fun onPickCharacterArt()
    fun onClearCharacterArt()
    fun onSavePreset(name: String, config: AnimeThemeConfig)
    fun onApplyPreset(preset: SavedThemePreset)
    fun onDeletePreset(presetId: String)
    fun onExportJson(jsonContent: String)
    fun onImportJsonRequest()
    fun onExportThemeCss(cssContent: String)
    fun onResetToFantasyDefault()
}
