package ai.antigem.ui.settings.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.FantasyFrameVariant
import ai.antigem.anime.contract.PaletteColors
import ai.antigem.ui.theme.anime.AdventurerGuildCard
import ai.antigem.ui.theme.anime.AnimeBadge
import ai.antigem.ui.theme.anime.AnimeTheme
import ai.antigem.ui.theme.anime.CharacterBackdropLayer
import ai.antigem.ui.theme.anime.FantasyMagicParticles
import ai.antigem.ui.theme.anime.LocalAnimeDesignTokens
import ai.antigem.ui.theme.anime.fantasyOrnamentFrame
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Khung xem thử trực tiếp (Live Mini-Preview) ghim cố định trên đầu màn Cài đặt Giao diện.
 * Lồng trực tiếp [AdventurerGuildCard], [CharacterBackdropLayer] và [FantasyMagicParticles]
 * để mọi thay đổi nhân vật, khung viền hay slider phản hồi tức thì ở 60fps.
 */
@Composable
fun LiveThemePreviewCard(
    config: AnimeThemeConfig,
    extractedWallpaperPalette: PaletteColors?,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onPickCharacterArt: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    AnimeTheme(
        config = config,
        extractedWallpaperPalette = extractedWallpaperPalette
    ) {
        val tokens = LocalAnimeDesignTokens.current
        val frameLabel = when (config.frameVariant) {
            FantasyFrameVariant.AXEL_GUILD -> AnimeStrings.FRAME_AXEL_GUILD
            FantasyFrameVariant.ICE_MANSION -> AnimeStrings.FRAME_ICE_MANSION
            FantasyFrameVariant.SEANIME_GLASS -> AnimeStrings.FRAME_SEANIME_GLASS
            FantasyFrameVariant.CUSTOM -> config.activePresetName ?: AnimeStrings.MODE_CUSTOM
        }

        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(tokens.colors.background)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = tokens.goldTrimColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = AnimeStrings.LIVE_PREVIEW_TITLE,
                        color = tokens.colors.onSurface,
                        fontFamily = tokens.displayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (14.5f * tokens.fontScale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    AnimeBadge(
                        text = frameLabel,
                        containerColor = tokens.colors.accent.copy(alpha = 0.18f),
                        contentColor = tokens.colors.accent
                    )
                }

                IconButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) AnimeStrings.LIVE_PREVIEW_COLLAPSE else AnimeStrings.LIVE_PREVIEW_EXPAND,
                        tint = tokens.colors.onSurfaceMuted
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                        .clip(tokens.cardShape)
                        .fantasyOrnamentFrame(
                            variant = tokens.frameVariant,
                            borderStyle = tokens.config.borderStyle,
                            outerColor = tokens.borderColor.takeIf { it.alpha > 0f }
                                ?: tokens.hairlineDividerColor,
                            innerColor = tokens.innerBorderColor,
                            goldTrim = tokens.goldTrimColor,
                            cornerRadius = tokens.cornerRadius,
                            borderWidth = tokens.borderWidth.coerceAtLeast(1.dp)
                        )
                ) {
                    // 1. Lớp nền bối cảnh cục bộ hoặc dải sắc của nhân vật
                    val blurModifier = if (!tokens.reduceMotion &&
                        config.wallpaper.blurRadiusDp > 0.5f &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    ) {
                        Modifier.blur(config.wallpaper.blurRadiusDp.dp)
                    } else {
                        Modifier
                    }

                    if (!config.wallpaper.uri.isNullOrBlank()) {
                        AsyncImage(
                            model = config.wallpaper.uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(blurModifier)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            tokens.colors.background,
                                            tokens.colors.surfaceElevated,
                                            tokens.colors.accent.copy(alpha = if (tokens.colors.isLight) 0.16f else 0.22f)
                                        )
                                    )
                                )
                                .then(blurModifier)
                        )
                    }

                    // 2. Lớp phủ dịu nền (scrim)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.scrimColor.copy(alpha = (tokens.scrimColor.alpha * 0.72f).coerceIn(0f, 0.7f)))
                    )

                    // 3. Lớp nhân vật thật PNG/WebP/GIF ở góc dưới
                    CharacterBackdropLayer(modifier = Modifier.fillMaxSize())

                    // 4. Lớp hạt ma pháp Canvas nhẹ 60fps
                    FantasyMagicParticles(
                        modifier = Modifier.fillMaxSize(),
                        particleCount = 10
                    )

                    // 5. Thẻ Hội Mạo Hiểm Giả + dòng mã xem nhanh độ tương phản
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        AdventurerGuildCard(
                            onPickCharacterArt = onPickCharacterArt,
                            compact = true
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(tokens.chipShape)
                                .background(tokens.colors.background.copy(alpha = if (tokens.colors.isLight) 0.88f else 0.78f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = AnimeStrings.LIVE_PREVIEW_SAMPLE_CODE,
                                color = tokens.colors.secondary,
                                fontFamily = tokens.codeFontFamily,
                                fontSize = (11f * tokens.fontScale).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${"%.1f:1".format(tokens.accentContrastOnSurface)}",
                                color = tokens.goldTrimColor,
                                fontFamily = tokens.codeFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (10.5f * tokens.fontScale).sp
                            )
                        }
                    }
                }
            }
        }
    }
}
