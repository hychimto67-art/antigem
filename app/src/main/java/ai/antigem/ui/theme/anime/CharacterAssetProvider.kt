package ai.antigem.ui.theme.anime

import ai.antigem.anime.contract.CharacterAssetProvider
import ai.antigem.anime.contract.CharacterAssetSpec
import ai.antigem.anime.contract.FantasyCharacterId
import ai.antigem.data.characters.CharacterAssetRepository
import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File

/**
 * Bộ phân giải ảnh nhân vật thật (PNG/WebP/GIF) 100% cục bộ.
 * Thứ tự tìm kiếm:
 * 1. Ảnh tách nền người dùng tự nạp từ máy (`customUri` trong `filesDir/theme/`).
 * 2. Ảnh nhân vật tải từ URL đã cache trong `filesDir/characters/`.
 * 3. Ảnh nhân vật đọc theo `assets/characters/manifest.json`.
 * 4. Tương thích tên cũ `assets/characters/<key>.(gif|webp|png)` và `filesDir/theme/characters/`.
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

        val cleanCustom = customUri?.trim()?.takeIf { it.isNotEmpty() }
        val ctx = appContext
        if (ctx != null) {
            val source = CharacterAssetRepository.get(ctx).resolveImage(characterId.key, cleanCustom)
            if (source != null) {
                return CharacterAssetSpec(
                    characterId = characterId,
                    uri = source.uri,
                    isGif = customIsGif || source.isGif,
                    displayName = displayName,
                    titleBadge = meta.title
                )
            }
        } else if (cleanCustom != null) {
            // Không có Context (preview/tooling): chỉ kiểm tra đường dẫn tệp cục bộ trực tiếp.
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

        // Fallback cuối khi Context bị thiếu hẳn: vẫn cho ảnh assets theo tên cũ nếu có thể.
        when (ctx) {
            null -> Unit
            else -> {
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
