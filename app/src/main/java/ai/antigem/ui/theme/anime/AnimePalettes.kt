package ai.antigem.ui.theme.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.FantasyCharacterId
import ai.antigem.anime.contract.FantasySeries
import ai.antigem.anime.contract.MagicParticleStyle
import ai.antigem.anime.contract.PaletteColors
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

@Immutable
data class FantasyCharacterMeta(
    val id: FantasyCharacterId,
    val name: String,
    val title: String,
    val guildRank: String,
    val seriesLabel: String,
    val goldTrim: Color,
    val defaultParticle: MagicParticleStyle,
    val colors: PaletteColors
)

object AnimePalettes {

    /** Kazuma — Hội Quán Axel (Mặc định, KonoSuba, Tối ấm áp) */
    val KazumaAxel = PaletteColors(
        background = Color(0xFF121518),
        surface = Color(0xFF1B2024),
        surfaceElevated = Color(0xFF252C31),
        onSurface = Color(0xFFF3EFE6),
        onSurfaceMuted = Color(0xFFB5B0A4),
        accent = Color(0xFFE5B96B),
        onAccent = Color(0xFF1B150A),
        secondary = Color(0xFF6AD4A0),
        error = Color(0xFFE56B78),
        success = Color(0xFF6AD4A0),
        warning = Color(0xFFF0B962),
        isLight = false
    )

    /** Emilia — Băng Tinh Linh (Re:Zero, Tối thạch anh tím-bạc) */
    val EmiliaFrost = PaletteColors(
        background = Color(0xFF181326),
        surface = Color(0xFF231C36),
        surfaceElevated = Color(0xFF2F2647),
        onSurface = Color(0xFFF2EDF9),
        onSurfaceMuted = Color(0xFFBEB3D4),
        accent = Color(0xFFCE9FF5),
        onAccent = Color(0xFF1C1226),
        secondary = Color(0xFF7EE0FA),
        error = Color(0xFFEC7288),
        success = Color(0xFF76D9B2),
        warning = Color(0xFFF2C274),
        isLight = false
    )

    /** Rem — Thanh Lam (Re:Zero, Tối xanh đêm Roswaal) */
    val RemCerulean = PaletteColors(
        background = Color(0xFF121723),
        surface = Color(0xFF1B2233),
        surfaceElevated = Color(0xFF242E44),
        onSurface = Color(0xFFEEF4FC),
        onSurfaceMuted = Color(0xFFA9BAD6),
        accent = Color(0xFF74B9FF),
        onAccent = Color(0xFF0B1929),
        secondary = Color(0xFFF296B8),
        error = Color(0xFFEC7382),
        success = Color(0xFF6CD6AC),
        warning = Color(0xFFF0BF6A),
        isLight = false
    )

    /** Beatrice — Thư Viện Cấm (Re:Zero, Nhung mận tối & vàng cổ thư) */
    val BeatriceArchive = PaletteColors(
        background = Color(0xFF1A1219),
        surface = Color(0xFF261B25),
        surfaceElevated = Color(0xFF332432),
        onSurface = Color(0xFFF8EFF2),
        onSurfaceMuted = Color(0xFFC9B2BE),
        accent = Color(0xFFF2C478),
        onAccent = Color(0xFF211608),
        secondary = Color(0xFFF49BC0),
        error = Color(0xFFEE7485),
        success = Color(0xFF7AD6A8),
        warning = Color(0xFFF4C46D),
        isLight = false
    )

    /** Subaru — Ánh Trăng (Re:Zero, Đêm trăng chàm & hổ phách ấm) */
    val SubaruMoonlight = PaletteColors(
        background = Color(0xFF10121B),
        surface = Color(0xFF191C2B),
        surfaceElevated = Color(0xFF23273C),
        onSurface = Color(0xFFEEF1FA),
        onSurfaceMuted = Color(0xFFA9B1C9),
        accent = Color(0xFFF2A552),
        onAccent = Color(0xFF1F1205),
        secondary = Color(0xFF9BA6FA),
        error = Color(0xFFEC6E7E),
        success = Color(0xFF6FD4A4),
        warning = Color(0xFFF5B85B),
        isLight = false
    )

    /** Megumin — Hồng Ma Bộc Phá (KonoSuba, Than hồng trầm & tàn lửa vàng đỏ) */
    val MeguminCrimson = PaletteColors(
        background = Color(0xFF1D1316),
        surface = Color(0xFF2A1C21),
        surfaceElevated = Color(0xFF38252C),
        onSurface = Color(0xFFF8EDE9),
        onSurfaceMuted = Color(0xFFCAAFA8),
        accent = Color(0xFFFF8266),
        onAccent = Color(0xFF240B06),
        secondary = Color(0xFFF4C462),
        error = Color(0xFFFF7582),
        success = Color(0xFF78D6A4),
        warning = Color(0xFFF5C15C),
        isLight = false
    )

    /** Aqua — Thần Điện Nước (KonoSuba, Thánh đường ngọc bích & ánh nước) */
    val AquaSanctuary = PaletteColors(
        background = Color(0xFF101926),
        surface = Color(0xFF182538),
        surfaceElevated = Color(0xFF21324B),
        onSurface = Color(0xFFECF6FF),
        onSurfaceMuted = Color(0xFFA3BED9),
        accent = Color(0xFF64D6FF),
        onAccent = Color(0xFF071D26),
        secondary = Color(0xFFF2D388),
        error = Color(0xFFED7485),
        success = Color(0xFF6FDAB4),
        warning = Color(0xFFF2C56B),
        isLight = false
    )

    /** Darkness — Giấy Da Hoàng Kim (KonoSuba, Bản Sáng giấy da hoàng kim) */
    val DarknessParchment = PaletteColors(
        background = Color(0xFFF8F2E4),
        surface = Color(0xFFEFE6D2),
        surfaceElevated = Color(0xFFFBF7EE),
        onSurface = Color(0xFF292014),
        onSurfaceMuted = Color(0xFF66553E),
        accent = Color(0xFF8F5B08),
        onAccent = Color(0xFFFFFBF2),
        secondary = Color(0xFF265980),
        error = Color(0xFFB33242),
        success = Color(0xFF246F4E),
        warning = Color(0xFF9C590C),
        isLight = true
    )

    val allCharacters: List<FantasyCharacterMeta> = listOf(
        FantasyCharacterMeta(
            id = FantasyCharacterId.KAZUMA,
            name = AnimeStrings.CHAR_KAZUMA_NAME,
            title = AnimeStrings.CHAR_KAZUMA_TITLE,
            guildRank = AnimeStrings.CHAR_KAZUMA_RANK,
            seriesLabel = AnimeStrings.SERIES_KONOSUBA,
            goldTrim = Color(0xFFD9A959),
            defaultParticle = MagicParticleStyle.GOLDEN_DUST,
            colors = KazumaAxel
        ),
        FantasyCharacterMeta(
            id = FantasyCharacterId.EMILIA,
            name = AnimeStrings.CHAR_EMILIA_NAME,
            title = AnimeStrings.CHAR_EMILIA_TITLE,
            guildRank = AnimeStrings.CHAR_EMILIA_RANK,
            seriesLabel = AnimeStrings.SERIES_RE_ZERO,
            goldTrim = Color(0xFFD7C2F0),
            defaultParticle = MagicParticleStyle.SNOW_CRYSTALS,
            colors = EmiliaFrost
        ),
        FantasyCharacterMeta(
            id = FantasyCharacterId.REM,
            name = AnimeStrings.CHAR_REM_NAME,
            title = AnimeStrings.CHAR_REM_TITLE,
            guildRank = AnimeStrings.CHAR_REM_RANK,
            seriesLabel = AnimeStrings.SERIES_RE_ZERO,
            goldTrim = Color(0xFFC5D8F2),
            defaultParticle = MagicParticleStyle.SNOW_CRYSTALS,
            colors = RemCerulean
        ),
        FantasyCharacterMeta(
            id = FantasyCharacterId.BEATRICE,
            name = AnimeStrings.CHAR_BEATRICE_NAME,
            title = AnimeStrings.CHAR_BEATRICE_TITLE,
            guildRank = AnimeStrings.CHAR_BEATRICE_RANK,
            seriesLabel = AnimeStrings.SERIES_RE_ZERO,
            goldTrim = Color(0xFFE8B86B),
            defaultParticle = MagicParticleStyle.GOLDEN_DUST,
            colors = BeatriceArchive
        ),
        FantasyCharacterMeta(
            id = FantasyCharacterId.SUBARU,
            name = AnimeStrings.CHAR_SUBARU_NAME,
            title = AnimeStrings.CHAR_SUBARU_TITLE,
            guildRank = AnimeStrings.CHAR_SUBARU_RANK,
            seriesLabel = AnimeStrings.SERIES_RE_ZERO,
            goldTrim = Color(0xFFD9A45B),
            defaultParticle = MagicParticleStyle.GOLDEN_DUST,
            colors = SubaruMoonlight
        ),
        FantasyCharacterMeta(
            id = FantasyCharacterId.MEGUMIN,
            name = AnimeStrings.CHAR_MEGUMIN_NAME,
            title = AnimeStrings.CHAR_MEGUMIN_TITLE,
            guildRank = AnimeStrings.CHAR_MEGUMIN_RANK,
            seriesLabel = AnimeStrings.SERIES_KONOSUBA,
            goldTrim = Color(0xFFE5B45B),
            defaultParticle = MagicParticleStyle.EXPLOSION_EMBERS,
            colors = MeguminCrimson
        ),
        FantasyCharacterMeta(
            id = FantasyCharacterId.AQUA,
            name = AnimeStrings.CHAR_AQUA_NAME,
            title = AnimeStrings.CHAR_AQUA_TITLE,
            guildRank = AnimeStrings.CHAR_AQUA_RANK,
            seriesLabel = AnimeStrings.SERIES_KONOSUBA,
            goldTrim = Color(0xFF9BD8F2),
            defaultParticle = MagicParticleStyle.WATER_BUBBLES,
            colors = AquaSanctuary
        ),
        FantasyCharacterMeta(
            id = FantasyCharacterId.DARKNESS,
            name = AnimeStrings.CHAR_DARKNESS_NAME,
            title = AnimeStrings.CHAR_DARKNESS_TITLE,
            guildRank = AnimeStrings.CHAR_DARKNESS_RANK,
            seriesLabel = AnimeStrings.SERIES_KONOSUBA,
            goldTrim = Color(0xFFB58328),
            defaultParticle = MagicParticleStyle.GOLDEN_DUST,
            colors = DarknessParchment
        ),
        FantasyCharacterMeta(
            id = FantasyCharacterId.CUSTOM_CHARACTER,
            name = AnimeStrings.CHAR_CUSTOM_NAME,
            title = AnimeStrings.CHAR_CUSTOM_TITLE,
            guildRank = AnimeStrings.CHAR_CUSTOM_RANK,
            seriesLabel = AnimeStrings.SERIES_CUSTOM,
            goldTrim = Color(0xFFD9A959),
            defaultParticle = MagicParticleStyle.GOLDEN_DUST,
            colors = KazumaAxel
        )
    )

    val reZeroCharacters: List<FantasyCharacterMeta> =
        allCharacters.filter { it.id.series == FantasySeries.RE_ZERO }

    val konosubaCharacters: List<FantasyCharacterMeta> =
        allCharacters.filter { it.id.series == FantasySeries.KONOSUBA }

    fun metaFor(id: FantasyCharacterId): FantasyCharacterMeta =
        allCharacters.firstOrNull { it.id == id } ?: allCharacters.first()

    fun colorsFor(id: FantasyCharacterId): PaletteColors = metaFor(id).colors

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
        val darkInk = Color(0xFF17130C)
        val lightInk = Color(0xFFFFFBF4)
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
