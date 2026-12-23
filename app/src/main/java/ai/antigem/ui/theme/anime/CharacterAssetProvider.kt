package ai.antigem.ui.theme.anime

import ai.antigem.anime.contract.CharacterAssetProvider
import ai.antigem.anime.contract.CharacterAssetSpec
import ai.antigem.anime.contract.FantasyCharacterId
import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File

/**
 * Bộ phân giải ảnh nhân vật thật (PNG/WebP/GIF) 100% cục bộ.
 * Thứ tự tìm kiếm:
 * 1. Ảnh tách nền người dùng tự nạp từ máy (`customUri` trong `filesDir/theme/`).
 * 2. Ảnh nhân vật cục bộ đặt trong `filesDir/theme/characters/<key>.(gif|webp|png)`.
 * 3. Ảnh nhân vật cục bộ đóng gói trong `assets/characters/<key>.(gif|webp|png)`.
 *
 * Nếu không có tệp ảnh thật, trả về `uri = null` (tuyệt đối không vẽ nhân vật bằng code).
 */
class LocalCharacterAssetProvider(private val appContext: Context? = null) : CharacterAssetProvider {

    private val supportedExtensions = listOf("gif", "webp", "png")

    override fun resolveCharacterAsset(
        characterId: FantasyCharacterId,
        customUri: String?,
        customIsGif: Boolean,
        customName: String?
    ): CharacterAssetSpec {
        val meta = AnimePalettes.metaFor(characterId)
        val displayName = if (characterId == FantasyCharacterId.CUSTOM_CHARACTER && !customName.isNullOrBlank()) {
            customName
        } else {
            meta.name
        }

        // 1. Ưu tiên ảnh nhân vật người dùng vừa nạp từ máy
        val cleanCustom = customUri?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanCustom != null) {
            val file = runCatching { File(cleanCustom) }.getOrNull()
            if (file != null && file.isFile) {
                return CharacterAssetSpec(
                    characterId = characterId,
                    uri = file.absolutePath,
                    isGif = customIsGif || file.extension.equals("gif", ignoreCase = true),
                    displayName = displayName,
                    titleBadge = meta.title
                )
            }
        }

        // 2. Kiểm tra kho cục bộ theo từng nhân vật: filesDir/theme/characters/<key>.<ext>
        val ctx = appContext
        if (ctx != null && characterId != FantasyCharacterId.CUSTOM_CHARACTER) {
            val charDir = File(ctx.filesDir, "theme/characters")
            if (charDir.isDirectory) {
                for (ext in supportedExtensions) {
                    val f = File(charDir, "${characterId.key}.$ext")
                    if (f.isFile && f.length() > 0L) {
                        return CharacterAssetSpec(
                            characterId = characterId,
                            uri = f.absolutePath,
                            isGif = ext == "gif",
                            displayName = displayName,
                            titleBadge = meta.title
                        )
                    }
                }
            }

            // 3. Kiểm tra gói tài nguyên cục bộ trong assets/characters/<key>.<ext>
            val assetList = runCatching { ctx.assets.list("characters")?.toSet() }.getOrNull().orEmpty()
            for (ext in supportedExtensions) {
                val filename = "${characterId.key}.$ext"
                if (filename in assetList) {
                    return CharacterAssetSpec(
                        characterId = characterId,
                        uri = "file:///android_asset/characters/$filename",
                        isGif = ext == "gif",
                        displayName = displayName,
                        titleBadge = meta.title
                    )
                }
            }
        }

        return CharacterAssetSpec(
            characterId = characterId,
            uri = null,
            isGif = false,
            displayName = displayName,
            titleBadge = meta.title
        )
    }
}

val LocalCharacterAssetProviderAmbient = staticCompositionLocalOf<CharacterAssetProvider> {
    LocalCharacterAssetProvider(null)
}
