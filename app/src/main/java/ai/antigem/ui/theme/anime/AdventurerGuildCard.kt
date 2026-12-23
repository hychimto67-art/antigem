package ai.antigem.ui.theme.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.CharacterAssetProvider
import ai.antigem.anime.contract.FantasyFrameVariant
import ai.antigem.data.theme.AnimeThemeRepository
import ai.antigem.theme.AnimePauseBus
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Thẻ Hội Mạo Hiểm Giả (Adventurer's Guild Card) lồng khung chân dung nhân vật thật (PNG/WebP/GIF).
 * Dùng tại:
 * 1. Khung Xem Thử Trực Tiếp (Live Preview) đầu màn Cài đặt Giao diện.
 * 2. Màn hình Chat trống (Chào mừng trở lại Hội Quán).
 *
 * TUYỆT ĐỐI KHÔNG vẽ nhân vật bằng code: khi chưa có ảnh nhân vật cục bộ, khung chân dung hiển thị
 * ô huy hiệu hội quán tối giản mời người dùng chọn ảnh thật từ máy.
 */
@Composable
fun AdventurerGuildCard(
    modifier: Modifier = Modifier,
    subtitleOverride: String? = null,
    onPickCharacterArt: (() -> Unit)? = null,
    assetProvider: CharacterAssetProvider? = null,
    compact: Boolean = false
) {
    val tokens = LocalAnimeDesignTokens.current
    val context = LocalContext.current
    val meta = remember(tokens.characterId) { AnimePalettes.metaFor(tokens.characterId) }
    val backdrop = tokens.config.characterBackdrop

    val provider = remember(assetProvider, context) {
        assetProvider ?: LocalCharacterAssetProvider(context.applicationContext)
    }
    val assetSpec = remember(
        tokens.characterId,
        backdrop.customCharacterUri,
        backdrop.customCharacterIsGif,
        backdrop.customCharacterName,
        provider
    ) {
        provider.resolveCharacterAsset(
            characterId = tokens.characterId,
            customUri = backdrop.customCharacterUri,
            customIsGif = backdrop.customCharacterIsGif,
            customName = backdrop.customCharacterName
        )
    }

    val frameTitle = when (tokens.frameVariant) {
        FantasyFrameVariant.AXEL_GUILD -> AnimeStrings.FRAME_AXEL_GUILD
        FantasyFrameVariant.ICE_MANSION -> AnimeStrings.FRAME_ICE_MANSION
        FantasyFrameVariant.SEANIME_GLASS -> AnimeStrings.FRAME_SEANIME_GLASS
        FantasyFrameVariant.CUSTOM -> tokens.config.activePresetName ?: AnimeStrings.MODE_CUSTOM
    }

    val portraitWidth = if (compact) 68.dp else 78.dp
    val portraitHeight = if (compact) 86.dp else 98.dp

    AnimeSurfaceCard(
        elevated = false,
        modifier = modifier.fillMaxWidth()
    ) {
        // Dòng tiêu đề huy hiệu Hội Quán
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = tokens.goldTrimColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = AnimeStrings.GUILD_CARD_HEADER,
                    color = tokens.goldTrimColor,
                    fontFamily = tokens.displayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (10.5f * tokens.fontScale).sp,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimeBadge(
                text = meta.seriesLabel,
                containerColor = tokens.colors.accent.copy(alpha = if (tokens.colors.isLight) 0.14f else 0.18f),
                contentColor = tokens.colors.accent
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Khung chân dung nhân vật ánh vàng (chỉ hiển thị ảnh thật PNG/WebP/GIF từ thiết bị)
            Box(
                modifier = Modifier
                    .width(portraitWidth)
                    .height(portraitHeight)
                    .clip(tokens.chipShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                tokens.colors.surfaceElevated,
                                tokens.colors.background
                            )
                        )
                    )
                    .fantasyOrnamentFrame(
                        variant = tokens.frameVariant,
                        borderStyle = tokens.config.borderStyle,
                        outerColor = tokens.goldTrimColor.copy(alpha = 0.72f),
                        innerColor = tokens.innerBorderColor,
                        goldTrim = tokens.goldTrimColor,
                        cornerRadius = (tokens.cornerRadius * 0.78f).coerceAtLeast(4.dp),
                        borderWidth = 1.dp,
                        highlighted = false
                    )
                    .then(
                        if (onPickCharacterArt != null) {
                            Modifier.clickable(role = Role.Button, onClick = onPickCharacterArt)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!assetSpec.uri.isNullOrBlank()) {
                    AsyncImage(
                        model = assetSpec.uri,
                        contentDescription = assetSpec.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = tokens.goldTrimColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = AnimeStrings.GUILD_PORTRAIT_EMPTY,
                            color = tokens.colors.onSurfaceMuted,
                            fontFamily = tokens.bodyFontFamily,
                            fontSize = (9.5f * tokens.fontScale).sp,
                            lineHeight = (12f * tokens.fontScale).sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            // Thông tin nhân vật & bảng màu đang áp dụng
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${assetSpec.displayName} · ${assetSpec.titleBadge}",
                    color = tokens.colors.onSurface,
                    fontFamily = tokens.displayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = ((if (compact) 15f else 16.5f) * tokens.fontScale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = subtitleOverride ?: meta.guildRank,
                    color = tokens.colors.onSurfaceMuted,
                    fontFamily = tokens.bodyFontFamily,
                    fontSize = (12f * tokens.fontScale).sp,
                    lineHeight = (16f * tokens.fontScale).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimeBadge(
                        text = frameTitle,
                        containerColor = tokens.elevatedCardSurface,
                        contentColor = tokens.goldTrimColor
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        GuildSwatchDot(tokens.colors.background, tokens.hairlineDividerColor)
                        GuildSwatchDot(tokens.colors.surfaceElevated, tokens.hairlineDividerColor)
                        GuildSwatchDot(tokens.colors.accent, tokens.hairlineDividerColor)
                        GuildSwatchDot(tokens.colors.secondary, tokens.hairlineDividerColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuildSwatchDot(color: Color, borderColor: Color) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
            .border(0.75.dp, borderColor, CircleShape)
    )
}

/**
 * Lớp nền nhân vật + hạt ma pháp tách biệt khỏi cây recompose của màn Chat.
 * Tự động mờ đi và tạm dừng hiệu ứng khi bàn phím mở hoặc khi mở WebDevStudio.
 */
@Composable
fun FantasyChatBackdropOverlay(modifier: Modifier = Modifier) {
    val config by AnimeThemeRepository.config.collectAsState()
    val extracted by AnimeThemeRepository.extractedWallpaperPalette.collectAsState()
    val density = LocalDensity.current
    val imeOpen = WindowInsets.ime.getBottom(density) > 0
    val webViewActive = AnimePauseBus.webViewActive.value

    AnimeTheme(config = config, extractedWallpaperPalette = extracted) {
        Box(modifier = modifier.fillMaxSize()) {
            CharacterBackdropLayer(
                isKeyboardOpen = imeOpen,
                isWebDevStudioActive = webViewActive,
                modifier = Modifier.fillMaxSize()
            )
            FantasyMagicParticles(
                paused = imeOpen || webViewActive,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Thẻ Hội Mạo Hiểm Giả dành cho màn hình Chat trống, tự đọc cấu hình Anime Fantasy hiện tại.
 */
@Composable
fun FantasyEmptyChatGuildGreeting(
    modifier: Modifier = Modifier,
    onOpenThemeSettings: (() -> Unit)? = null
) {
    val config by AnimeThemeRepository.config.collectAsState()
    val extracted by AnimeThemeRepository.extractedWallpaperPalette.collectAsState()

    AnimeTheme(config = config, extractedWallpaperPalette = extracted) {
        AdventurerGuildCard(
            modifier = modifier,
            subtitleOverride = AnimeStrings.GUILD_CHAT_WELCOME_SUB,
            onPickCharacterArt = onOpenThemeSettings,
            compact = false
        )
    }
}
