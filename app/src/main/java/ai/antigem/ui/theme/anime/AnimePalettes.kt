package ai.antigem.ui.theme.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.AnimePaletteId
import ai.antigem.anime.contract.PaletteColors
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

@Immutable
data class AnimePaletteMeta(
    val id: AnimePaletteId,
    val title: String,
    val subtitle: String,
    val colors: PaletteColors
)

object AnimePalettes {

    /** Phước Lành Hoàng Hôn — Mặc định (Re:Zero × KonoSuba) */
    val SunsetBlessing = PaletteColors(
        background = Color(0xFF12101E),
        surface = Color(0xFF1C1830),
        surfaceElevated = Color(0xFF25203E),
        onSurface = Color(0xFFECEAF6),
        onSurfaceMuted = Color(0xFFB5B0CC),
        accent = Color(0xFFE6B86A),
        onAccent = Color(0xFF1A140B),
        secondary = Color(0xFF5CC8FF),
        error = Color(0xFFE05A6D),
        success = Color(0xFF66D19E),
        warning = Color(0xFFF0B45A),
        isLight = false
    )

    /** Sáng Giấy Da — Biến thể sáng của Phước Lành Hoàng Hôn */
    val ParchmentLight = PaletteColors(
        background = Color(0xFFF6EFE2),
        surface = Color(0xFFEFE5D3),
        surfaceElevated = Color(0xFFFAF5EC),
        onSurface = Color(0xFF2B2118),
        onSurfaceMuted = Color(0xFF685948),
        accent = Color(0xFFB87D2B),
        onAccent = Color(0xFFFFFBF4),
        secondary = Color(0xFF2E6F95),
        error = Color(0xFFC0394D),
        success = Color(0xFF2D7D59),
        warning = Color(0xFFB56C1B),
        isLight = true
    )

    /** Ngân Hà Tĩnh Lặng (Frieren) */
    val SilentGalaxy = PaletteColors(
        background = Color(0xFF0F1619),
        surface = Color(0xFF172227),
        surfaceElevated = Color(0xFF202F36),
        onSurface = Color(0xFFEBF4F2),
        onSurfaceMuted = Color(0xFFA7BDBA),
        accent = Color(0xFF72D6B8),
        onAccent = Color(0xFF0B1C17),
        secondary = Color(0xFF94C5E8),
        error = Color(0xFFE06C75),
        success = Color(0xFF72D6B8),
        warning = Color(0xFFE5C07B),
        isLight = false
    )

    /** Phố Đêm Rực Rỡ (Cyberpunk Edgerunners) */
    val NeonNight = PaletteColors(
        background = Color(0xFF0D0E15),
        surface = Color(0xFF171926),
        surfaceElevated = Color(0xFF212438),
        onSurface = Color(0xFFF3F4F8),
        onSurfaceMuted = Color(0xFFAAB0C6),
        accent = Color(0xFFF3E600),
        onAccent = Color(0xFF131308),
        secondary = Color(0xFFFF2A6D),
        error = Color(0xFFFF4D6D),
        success = Color(0xFF4ADE80),
        warning = Color(0xFFFBBF24),
        isLight = false
    )

    /** Mực Chú Thuật (Jujutsu Kaisen) */
    val CursedInk = PaletteColors(
        background = Color(0xFF0B0C14),
        surface = Color(0xFF141624),
        surfaceElevated = Color(0xFF1E2136),
        onSurface = Color(0xFFEAEFF7),
        onSurfaceMuted = Color(0xFFA2ABC2),
        accent = Color(0xFF38BDF8),
        onAccent = Color(0xFF071924),
        secondary = Color(0xFFA855F7),
        error = Color(0xFFF43F5E),
        success = Color(0xFF34D399),
        warning = Color(0xFFF59E0B),
        isLight = false
    )

    /** Thư Tay Hoàng Hôn (Violet Evergarden) */
    val TwilightLetter = PaletteColors(
        background = Color(0xFF141C2B),
        surface = Color(0xFF1E293D),
        surfaceElevated = Color(0xFF283650),
        onSurface = Color(0xFFF0EDE6),
        onSurfaceMuted = Color(0xFFB5BDCF),
        accent = Color(0xFFD4AF6A),
        onAccent = Color(0xFF1C160A),
        secondary = Color(0xFF5FB3A2),
        error = Color(0xFFD96B6B),
        success = Color(0xFF5FB3A2),
        warning = Color(0xFFE2B45B),
        isLight = false
    )

    /** Hiệp Sĩ Bóng Đêm (Persona 5) */
    val PhantomKnight = PaletteColors(
        background = Color(0xFF0A0A0D),
        surface = Color(0xFF16161C),
        surfaceElevated = Color(0xFF22222B),
        onSurface = Color(0xFFF8FAFC),
        onSurfaceMuted = Color(0xFFB4B8C4),
        accent = Color(0xFFE60012),
        onAccent = Color(0xFFF8FAFC),
        secondary = Color(0xFFCBD5E1),
        error = Color(0xFFFF3B47),
        success = Color(0xFF4ADE80),
        warning = Color(0xFFFBBF24),
        isLight = false
    )

    val all: List<AnimePaletteMeta> = listOf(
        AnimePaletteMeta(
            id = AnimePaletteId.SUNSET_BLESSING,
            title = AnimeStrings.PALETTE_SUNSET_BLESSING,
            subtitle = AnimeStrings.PALETTE_SUNSET_BLESSING_SUB,
            colors = SunsetBlessing
        ),
        AnimePaletteMeta(
            id = AnimePaletteId.PARCHMENT_LIGHT,
            title = AnimeStrings.PALETTE_PARCHMENT_LIGHT,
            subtitle = AnimeStrings.PALETTE_PARCHMENT_LIGHT_SUB,
            colors = ParchmentLight
        ),
        AnimePaletteMeta(
            id = AnimePaletteId.SILENT_GALAXY,
            title = AnimeStrings.PALETTE_SILENT_GALAXY,
            subtitle = AnimeStrings.PALETTE_SILENT_GALAXY_SUB,
            colors = SilentGalaxy
        ),
        AnimePaletteMeta(
            id = AnimePaletteId.NEON_NIGHT,
            title = AnimeStrings.PALETTE_NEON_NIGHT,
            subtitle = AnimeStrings.PALETTE_NEON_NIGHT_SUB,
            colors = NeonNight
        ),
        AnimePaletteMeta(
            id = AnimePaletteId.CURSED_INK,
            title = AnimeStrings.PALETTE_CURSED_INK,
            subtitle = AnimeStrings.PALETTE_CURSED_INK_SUB,
            colors = CursedInk
        ),
        AnimePaletteMeta(
            id = AnimePaletteId.TWILIGHT_LETTER,
            title = AnimeStrings.PALETTE_TWILIGHT_LETTER,
            subtitle = AnimeStrings.PALETTE_TWILIGHT_LETTER_SUB,
            colors = TwilightLetter
        ),
        AnimePaletteMeta(
            id = AnimePaletteId.PHANTOM_KNIGHT,
            title = AnimeStrings.PALETTE_PHANTOM_KNIGHT,
            subtitle = AnimeStrings.PALETTE_PHANTOM_KNIGHT_SUB,
            colors = PhantomKnight
        )
    )

    fun colorsFor(id: AnimePaletteId): PaletteColors = when (id) {
        AnimePaletteId.SUNSET_BLESSING -> SunsetBlessing
        AnimePaletteId.PARCHMENT_LIGHT -> ParchmentLight
        AnimePaletteId.SILENT_GALAXY -> SilentGalaxy
        AnimePaletteId.NEON_NIGHT -> NeonNight
        AnimePaletteId.CURSED_INK -> CursedInk
        AnimePaletteId.TWILIGHT_LETTER -> TwilightLetter
        AnimePaletteId.PHANTOM_KNIGHT -> PhantomKnight
    }

    /** Tính tỷ lệ tương phản WCAG 2.1 (1.0 -> 21.0). */
    fun contrastRatio(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return ((lighter + 0.05f) / (darker + 0.05f))
    }

    /** Chọn màu chữ sáng/tối tối ưu nhất trên nền màu nhấn. */
    fun bestOnColor(background: Color): Color {
        val darkInk = Color(0xFF14121B)
        val lightInk = Color(0xFFF8F7FC)
        return if (contrastRatio(darkInk, background) >= contrastRatio(lightInk, background)) {
            darkInk
        } else {
            lightInk
        }
    }

    /** Parse mã HEX dạng #RRGGBB hoặc RRGGBB. Trả về null nếu sai định dạng. */
    fun parseHexColorOrNull(raw: String?): Color? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().removePrefix("#")
        if (cleaned.length != 6 || !cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            return null
        }
        val rgb = cleaned.toLongOrNull(16) ?: return null
        return Color(0xFF000000L or rgb)
    }

    fun toHexString(color: Color): String {
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return "#%02X%02X%02X".format(r, g, b)
    }
}
