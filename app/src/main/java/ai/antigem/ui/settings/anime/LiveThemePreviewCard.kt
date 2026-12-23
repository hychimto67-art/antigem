package ai.antigem.ui.settings.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.AnimeThemeConfig
import ai.antigem.anime.contract.PaletteColors
import ai.antigem.anime.contract.StyleEngineId
import ai.antigem.ui.theme.anime.AnimeBadge
import ai.antigem.ui.theme.anime.AnimeStylePresets
import ai.antigem.ui.theme.anime.AnimeSurfaceCard
import ai.antigem.ui.theme.anime.AnimeTheme
import ai.antigem.ui.theme.anime.LocalAnimeDesignTokens
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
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
 * Bao bọc bằng AnimeTheme riêng biệt để mọi thay đổi slider phản hồi tức thì ở 60fps.
 */
@Composable
fun LiveThemePreviewCard(
    config: AnimeThemeConfig,
    extractedWallpaperPalette: PaletteColors?,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimeTheme(
        config = config,
        extractedWallpaperPalette = extractedWallpaperPalette
    ) {
        val tokens = LocalAnimeDesignTokens.current
        val styleLabel = if (config.styleEngineId == StyleEngineId.CUSTOM) {
            config.activePresetName ?: AnimeStrings.MODE_CUSTOM
        } else {
            AnimeStylePresets.all.firstOrNull { it.id == config.styleEngineId }?.title
                ?: AnimeStrings.STYLE_FANTASY_GUILD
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
                        tint = tokens.colors.accent,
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
                        text = styleLabel,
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
                        .height(172.dp)
                        .clip(tokens.cardShape)
                        .border(
                            width = tokens.borderWidth.coerceAtLeast(1.dp),
                            color = tokens.borderColor.takeIf { it.alpha > 0f }
                                ?: tokens.hairlineDividerColor,
                            shape = tokens.cardShape
                        )
                ) {
                    // Lớp nền: ảnh cục bộ hoặc sắc chuyển nghệ thuật theo bảng màu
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
                                            tokens.colors.accent.copy(alpha = 0.22f)
                                        )
                                    )
                                )
                                .then(blurModifier)
                        )
                    }

                    // Lớp phủ tối (scrim) giúp chữ luôn dễ đọc
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(tokens.scrimColor)
                    )

                    // Nội dung thu nhỏ mô phỏng thẻ chat + đoạn mã + nút hành động
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimeSurfaceCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(tokens.colors.accent)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = AnimeStrings.LIVE_PREVIEW_ASSISTANT,
                                        color = tokens.colors.accent,
                                        fontFamily = tokens.displayFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = (12.5f * tokens.fontScale).sp
                                    )
                                }
                                Text(
                                    text = "${config.cornerRadiusDp.toInt()}dp",
                                    color = tokens.colors.onSurfaceMuted,
                                    fontFamily = tokens.codeFontFamily,
                                    fontSize = 10.5.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = AnimeStrings.LIVE_PREVIEW_SAMPLE_MSG,
                                color = tokens.colors.onSurface,
                                fontFamily = tokens.bodyFontFamily,
                                fontSize = (12f * tokens.fontScale).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(tokens.chipShape)
                                    .background(tokens.colors.background.copy(alpha = 0.72f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = AnimeStrings.LIVE_PREVIEW_SAMPLE_CODE,
                                    color = tokens.colors.secondary,
                                    fontFamily = tokens.codeFontFamily,
                                    fontSize = (11f * tokens.fontScale).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(tokens.buttonShape)
                                    .background(tokens.elevatedCardSurface)
                                    .border(1.dp, tokens.hairlineDividerColor, tokens.buttonShape)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = AnimeStrings.LIVE_PREVIEW_ACTION_SECONDARY,
                                    color = tokens.colors.onSurface,
                                    fontFamily = tokens.bodyFontFamily,
                                    fontSize = (11.5f * tokens.fontScale).sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(tokens.buttonShape)
                                    .background(tokens.colors.accent)
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = AnimeStrings.LIVE_PREVIEW_ACTION_PRIMARY,
                                    color = tokens.colors.onAccent,
                                    fontFamily = tokens.bodyFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = (11.5f * tokens.fontScale).sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
