package ai.antigem.data.theme

import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.BorderStyle
import ai.antigem.anime.contract.CharacterBackdropConfig
import ai.antigem.anime.contract.CharacterBackdropSide
import ai.antigem.anime.contract.FantasyCharacterId
import ai.antigem.anime.contract.FantasyFrameVariant
import ai.antigem.anime.contract.LayoutDensity
import ai.antigem.anime.contract.MagicParticleStyle
import ai.antigem.anime.contract.SavedThemePreset
import ai.antigem.anime.contract.ShapeGeometry
import ai.antigem.anime.contract.SurfaceMaterial
import ai.antigem.anime.contract.TypographyStyle
import ai.antigem.anime.contract.WallpaperConfig
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Validated JSON codec for [AnimeThemeConfig] and saved presets (Anime Fantasy schema v3,
 * backward-compatible with legacy v2 keys).
 */
object AnimeThemeJson {

    const val SCHEMA_VERSION = 3
    private const val MAX_JSON_CHARS = 256 * 1024
    private const val MAX_NAME_CHARS = 64
    private const val MAX_PRESETS = 50

    fun sanitize(config: AnimeThemeConfig): AnimeThemeConfig {
        val wallpaper = config.wallpaper
        val uri = wallpaper.uri?.trim()?.takeIf { it.isNotEmpty() }?.take(512)
        val isGif = uri != null && wallpaper.isGif

        val backdrop = config.characterBackdrop
        val charUri = backdrop.customCharacterUri?.trim()?.takeIf { it.isNotEmpty() }?.take(512)
        val charIsGif = charUri != null && backdrop.customCharacterIsGif

        return config.copy(
            surfaceOpacity = config.surfaceOpacity.takeIf { it.isFinite() }?.coerceIn(0.42f, 1f) ?: 0.90f,
            cornerRadiusDp = config.cornerRadiusDp.takeIf { it.isFinite() }?.coerceIn(4f, 24f) ?: 12f,
            borderWidthDp = config.borderWidthDp.takeIf { it.isFinite() }?.coerceIn(0f, 2.5f) ?: 1f,
            fontScale = config.fontScale.takeIf { it.isFinite() }?.coerceIn(0.85f, 1.35f) ?: 1f,
            customAccentHex = ThemeColorMath.normaliseHex(config.customAccentHex),
            activePresetName = config.activePresetName?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_NAME_CHARS),
            wallpaper = WallpaperConfig(
                uri = uri,
                isGif = isGif,
                scrimAlpha = wallpaper.scrimAlpha.takeIf { it.isFinite() }?.coerceIn(0f, 0.90f) ?: 0.45f,
                blurRadiusDp = wallpaper.blurRadiusDp.takeIf { it.isFinite() }?.coerceIn(0f, 24f) ?: 6f
            ),
            characterBackdrop = CharacterBackdropConfig(
                enabled = backdrop.enabled,
                opacity = backdrop.opacity.takeIf { it.isFinite() }?.coerceIn(0f, 0.85f) ?: 0.52f,
                scale = backdrop.scale.takeIf { it.isFinite() }?.coerceIn(0.70f, 1.45f) ?: 1.0f,
                side = backdrop.side,
                customCharacterUri = charUri,
                customCharacterIsGif = charIsGif,
                customCharacterName = backdrop.customCharacterName?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_NAME_CHARS)
            )
        )
    }

    fun encode(config: AnimeThemeConfig): String {
        val c = sanitize(config)
        val obj = JSONObject()
        obj.put("schemaVersion", SCHEMA_VERSION)
        c.activePresetName?.let { obj.put("presetName", it) }
        obj.put("characterId", c.characterId.key)
        obj.put("frameVariant", c.frameVariant.key)
        obj.put("useDynamicWallpaperPalette", c.useDynamicWallpaperPalette)
        obj.put("surfaceMaterial", c.surfaceMaterial.name)
        obj.put("shapeGeometry", c.shapeGeometry.name)
        obj.put("borderStyle", c.borderStyle.name)
        obj.put("typographyStyle", c.typographyStyle.name)
        obj.put("layoutDensity", c.layoutDensity.name)
        obj.put("particlesEnabled", c.particlesEnabled)
        c.particleStyleOverride?.let { obj.put("particleStyleOverride", it.key) }
        obj.put("surfaceOpacity", c.surfaceOpacity.toDouble())
        obj.put("cornerRadiusDp", c.cornerRadiusDp.toDouble())
        obj.put("borderWidthDp", c.borderWidthDp.toDouble())
        obj.put("fontScale", c.fontScale.toDouble())
        c.customAccentHex?.let { obj.put("customAccentHex", it) }
        obj.put("reduceMotion", c.reduceMotion)
        obj.put("scrimAlpha", c.wallpaper.scrimAlpha.toDouble())
        obj.put("blurRadiusDp", c.wallpaper.blurRadiusDp.toDouble())
        obj.put(
            "wallpaper",
            JSONObject().apply {
                c.wallpaper.uri?.let { put("uri", it) }
                put("isGif", c.wallpaper.isGif)
            }
        )
        obj.put(
            "characterBackdrop",
            JSONObject().apply {
                put("enabled", c.characterBackdrop.enabled)
                put("opacity", c.characterBackdrop.opacity.toDouble())
                put("scale", c.characterBackdrop.scale.toDouble())
                put("side", c.characterBackdrop.side.name)
                c.characterBackdrop.customCharacterUri?.let { put("customCharacterUri", it) }
                put("customCharacterIsGif", c.characterBackdrop.customCharacterIsGif)
                c.characterBackdrop.customCharacterName?.let { put("customCharacterName", it) }
            }
        )
        return obj.toString(2)
    }

    /** True when the raw JSON carries an explicit wallpaper object (used to avoid wiping a picture on preset import). */
    fun hasWallpaperField(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        root.has("wallpaper") && !root.isNull("wallpaper")
    }.getOrDefault(false)

    fun hasCharacterArtField(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        val bd = root.optJSONObject("characterBackdrop")
        bd != null && bd.has("customCharacterUri") && !bd.isNull("customCharacterUri")
    }.getOrDefault(false)

    fun decodeOrNull(raw: String?): AnimeThemeConfig? {
        if (raw.isNullOrBlank() || raw.length > MAX_JSON_CHARS) return null
        return try {
            val root = JSONObject(raw)
            val base = AnimeThemeConfig()
            val wallpaperObj = root.optJSONObject("wallpaper")
            val uri = stringOrNull(wallpaperObj, "uri") ?: stringOrNull(root, "wallpaperUri")
            val isGif = boolOrNull(wallpaperObj, "isGif") ?: boolOrNull(root, "isGif") ?: false

            val backdropObj = root.optJSONObject("characterBackdrop")
            val backdrop = CharacterBackdropConfig(
                enabled = boolOrNull(backdropObj, "enabled")
                    ?: boolOrNull(root, "characterBackdropEnabled")
                    ?: base.characterBackdrop.enabled,
                opacity = floatOrNull(backdropObj, "opacity")
                    ?: floatOrNull(root, "characterBackdropOpacity")
                    ?: base.characterBackdrop.opacity,
                scale = floatOrNull(backdropObj, "scale")
                    ?: floatOrNull(root, "characterBackdropScale")
                    ?: base.characterBackdrop.scale,
                side = enumOrNull<CharacterBackdropSide>(
                    stringOrNull(backdropObj, "side") ?: stringOrNull(root, "characterBackdropSide")
                ) ?: base.characterBackdrop.side,
                customCharacterUri = stringOrNull(backdropObj, "customCharacterUri"),
                customCharacterIsGif = boolOrNull(backdropObj, "customCharacterIsGif") ?: false,
                customCharacterName = stringOrNull(backdropObj, "customCharacterName")
            )

            val decoded = AnimeThemeConfig(
                characterId = FantasyCharacterId.fromKey(
                    stringOrNull(root, "characterId") ?: stringOrNull(root, "paletteId")
                ),
                frameVariant = FantasyFrameVariant.fromKey(
                    stringOrNull(root, "frameVariant") ?: stringOrNull(root, "styleEngineId")
                ),
                useDynamicWallpaperPalette = boolOrNull(root, "useDynamicWallpaperPalette") ?: base.useDynamicWallpaperPalette,
                surfaceMaterial = enumOrNull<SurfaceMaterial>(stringOrNull(root, "surfaceMaterial")) ?: base.surfaceMaterial,
                shapeGeometry = enumOrNull<ShapeGeometry>(stringOrNull(root, "shapeGeometry")) ?: base.shapeGeometry,
                borderStyle = enumOrNull<BorderStyle>(stringOrNull(root, "borderStyle")) ?: base.borderStyle,
                typographyStyle = enumOrNull<TypographyStyle>(stringOrNull(root, "typographyStyle")) ?: base.typographyStyle,
                layoutDensity = enumOrNull<LayoutDensity>(stringOrNull(root, "layoutDensity")) ?: base.layoutDensity,
                particlesEnabled = boolOrNull(root, "particlesEnabled") ?: base.particlesEnabled,
                particleStyleOverride = MagicParticleStyle.fromKey(stringOrNull(root, "particleStyleOverride")),
                surfaceOpacity = floatOrNull(root, "surfaceOpacity") ?: base.surfaceOpacity,
                cornerRadiusDp = floatOrNull(root, "cornerRadiusDp") ?: base.cornerRadiusDp,
                borderWidthDp = floatOrNull(root, "borderWidthDp") ?: base.borderWidthDp,
                fontScale = floatOrNull(root, "fontScale") ?: base.fontScale,
                customAccentHex = ThemeColorMath.normaliseHex(stringOrNull(root, "customAccentHex")),
                reduceMotion = boolOrNull(root, "reduceMotion") ?: base.reduceMotion,
                wallpaper = WallpaperConfig(
                    uri = uri,
                    isGif = isGif,
                    scrimAlpha = floatOrNull(wallpaperObj, "scrimAlpha")
                        ?: floatOrNull(root, "scrimAlpha")
                        ?: base.wallpaper.scrimAlpha,
                    blurRadiusDp = floatOrNull(wallpaperObj, "blurRadiusDp")
                        ?: floatOrNull(root, "blurRadiusDp")
                        ?: base.wallpaper.blurRadiusDp
                ),
                characterBackdrop = backdrop,
                activePresetName = stringOrNull(root, "presetName") ?: stringOrNull(root, "activePresetName")
            )
            sanitize(decoded)
        } catch (_: Throwable) {
            null
        }
    }

    fun encodePresets(presets: List<SavedThemePreset>): String {
        val array = JSONArray()
        presets.take(MAX_PRESETS).forEach { preset ->
            val item = JSONObject()
            item.put("id", preset.id)
            item.put("name", preset.name)
            item.put("config", JSONObject(encode(preset.config)))
            array.put(item)
        }
        return array.toString()
    }

    fun decodePresets(raw: String?): List<SavedThemePreset> {
        if (raw.isNullOrBlank() || raw.length > MAX_JSON_CHARS) return emptyList()
        return try {
            val array = JSONArray(raw)
            val out = ArrayList<SavedThemePreset>()
            val seen = HashSet<String>()
            for (i in 0 until array.length()) {
                if (out.size >= MAX_PRESETS) break
                val item = array.optJSONObject(i) ?: continue
                val name = stringOrNull(item, "name")?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_NAME_CHARS) ?: continue
                val configJson = item.optJSONObject("config") ?: continue
                val config = decodeOrNull(configJson.toString()) ?: continue
                val rawId = stringOrNull(item, "id")?.trim()?.takeIf { it.isNotEmpty() }
                    ?: ("preset_" + UUID.randomUUID().toString().take(8))
                val id = rawId.replace(Regex("[^A-Za-z0-9_-]"), "_").take(48).ifBlank { "preset_" + UUID.randomUUID().toString().take(8) }
                if (!seen.add(id)) continue
                out += SavedThemePreset(id = id, name = name, config = sanitize(config).copy(activePresetName = name))
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** Parses an imported document that may be a single config or an object with `config` + `presets`. */
    fun decodeImported(raw: String?): ImportedTheme? {
        if (raw.isNullOrBlank() || raw.length > MAX_JSON_CHARS) return null
        return try {
            val root = JSONObject(raw)
            val configObj = root.optJSONObject("config") ?: root
            val config = decodeOrNull(configObj.toString()) ?: return null
            val presets = root.optJSONArray("presets")?.let { array ->
                decodePresets(array.toString())
            }.orEmpty()
            ImportedTheme(config = config, presets = presets)
        } catch (_: Throwable) {
            null
        }
    }

    data class ImportedTheme(val config: AnimeThemeConfig, val presets: List<SavedThemePreset>)

    private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? =
        if (name.isNullOrBlank()) null else runCatching { enumValueOf<T>(name) }.getOrNull()

    private fun stringOrNull(obj: JSONObject?, key: String): String? {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return null
        return obj.opt(key) as? String
    }

    private fun boolOrNull(obj: JSONObject?, key: String): Boolean? {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return null
        return obj.opt(key) as? Boolean
    }

    private fun floatOrNull(obj: JSONObject?, key: String): Float? {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return null
        val number = obj.opt(key) as? Number ?: return null
        val value = number.toFloat()
        return if (value.isFinite()) value else null
    }
}
