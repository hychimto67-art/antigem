package ai.antigem.ui.theme.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.BorderStyle
import ai.antigem.anime.contract.SurfaceMaterial
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Thẻ bề mặt chuẩn của Hệ thống Modular Token.
 * Tự biến hóa theo 5 trục: chất liệu (Fantasy/Kính/Phẳng/Khối), hình khối, viền, mật độ.
 */
@Composable
fun AnimeSurfaceCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalAnimeDesignTokens.current
    val baseBg = if (elevated) tokens.elevatedCardSurface else tokens.cardSurface
    val borderStroke = when {
        highlighted -> BorderStroke(
            width = tokens.borderWidth.coerceAtLeast(1.5.dp),
            color = tokens.colors.accent
        )
        tokens.borderWidth > 0.dp -> BorderStroke(tokens.borderWidth, tokens.borderColor)
        else -> null
    }

    val surfaceModifier = modifier
        .clip(tokens.cardShape)
        .then(
            if (tokens.config.surfaceMaterial == SurfaceMaterial.FANTASY_GUILD) {
                Modifier.background(
                    Brush.verticalGradient(
                        colors = listOf(
                            tokens.colors.accent.copy(alpha = if (tokens.colors.isLight) 0.06f else 0.05f),
                            baseBg
                        )
                    )
                )
            } else if (tokens.config.surfaceMaterial == SurfaceMaterial.SEANIME_GLASS) {
                Modifier.background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (tokens.colors.isLight) 0.24f else 0.07f),
                            baseBg
                        )
                    )
                )
            } else {
                Modifier.background(baseBg)
            }
        )
        .then(if (borderStroke != null) Modifier.border(borderStroke, tokens.cardShape) else Modifier)
        .then(
            if (tokens.config.surfaceMaterial == SurfaceMaterial.FANTASY_GUILD && tokens.borderWidth > 0.dp) {
                val ornamentColor = tokens.colors.accent.copy(alpha = if (tokens.colors.isLight) 0.55f else 0.45f)
                Modifier.drawBehind {
                    val len = 10.dp.toPx()
                    val inset = 5.dp.toPx()
                    val stroke = 1.25.dp.toPx()
                    // Góc trên-trái (họa tiết viền mảnh hội quán cổ điển)
                    drawLine(ornamentColor, Offset(inset, inset), Offset(inset + len, inset), stroke)
                    drawLine(ornamentColor, Offset(inset, inset), Offset(inset, inset + len), stroke)
                    // Góc dưới-phải
                    val rx = size.width - inset
                    val by = size.height - inset
                    drawLine(ornamentColor, Offset(rx - len, by), Offset(rx, by), stroke)
                    drawLine(ornamentColor, Offset(rx, by - len), Offset(rx, by), stroke)
                }
            } else {
                Modifier
            }
        )
        .then(
            if (onClick != null) {
                Modifier.clickable(role = Role.Button, onClick = onClick)
            } else {
                Modifier
            }
        )

    Column(
        modifier = surfaceModifier.padding(tokens.cardPadding),
        content = content
    )
}

@Composable
fun AnimeSectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAnimeDesignTokens.current
    val showGuildOrnament = tokens.config.borderStyle == BorderStyle.GILDED_HAIRLINE ||
        tokens.config.surfaceMaterial == SurfaceMaterial.FANTASY_GUILD

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showGuildOrnament) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(tokens.colors.accent)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    color = tokens.colors.onSurface,
                    fontFamily = tokens.displayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (16f * tokens.fontScale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = tokens.colors.onSurfaceMuted,
                    fontFamily = tokens.bodyFontFamily,
                    fontSize = (12.5f * tokens.fontScale).sp,
                    lineHeight = (17f * tokens.fontScale).sp
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** Nút chính tối thiểu 48dp touch target, đọc 100% từ token. */
@Composable
fun AnimePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val tokens = LocalAnimeDesignTokens.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = tokens.buttonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = tokens.colors.accent,
            contentColor = tokens.colors.onAccent,
            disabledContainerColor = tokens.colors.accent.copy(alpha = 0.35f),
            disabledContentColor = tokens.colors.onAccent.copy(alpha = 0.55f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontFamily = tokens.bodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13.5f * tokens.fontScale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Nút viền / phụ tối thiểu 48dp touch target. */
@Composable
fun AnimeSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    enabled: Boolean = true
) {
    val tokens = LocalAnimeDesignTokens.current
    val fg = if (destructive) tokens.colors.error else tokens.colors.onSurface
    val borderCol = if (destructive) {
        tokens.colors.error.copy(alpha = 0.55f)
    } else {
        tokens.borderColor.takeIf { it != Color.Transparent } ?: tokens.colors.onSurface.copy(alpha = 0.24f)
    }

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = tokens.buttonShape,
        border = BorderStroke(tokens.borderWidth.coerceAtLeast(1.dp), borderCol),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = tokens.elevatedCardSurface.copy(alpha = 0.65f),
            contentColor = fg
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontFamily = tokens.bodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (13f * tokens.fontScale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Chip lựa chọn với vùng chạm >= 48dp. */
@Composable
fun AnimeChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null
) {
    val tokens = LocalAnimeDesignTokens.current
    val bg = if (selected) {
        tokens.colors.accent.copy(alpha = if (tokens.colors.isLight) 0.18f else 0.22f)
    } else {
        tokens.elevatedCardSurface.copy(alpha = 0.55f)
    }
    val border = if (selected) {
        BorderStroke(tokens.borderWidth.coerceAtLeast(1.25.dp), tokens.colors.accent)
    } else {
        BorderStroke(1.dp, tokens.hairlineDividerColor)
    }
    val fg = if (selected) tokens.colors.accent else tokens.colors.onSurface

    Surface(
        onClick = onClick,
        shape = tokens.chipShape,
        color = bg,
        border = border,
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label,
                color = fg,
                fontFamily = tokens.bodyFontFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = (13f * tokens.fontScale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AnimeBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAnimeDesignTokens.current
    Box(
        modifier = modifier
            .clip(tokens.chipShape)
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontFamily = tokens.bodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11.5f * tokens.fontScale).sp,
            maxLines = 1
        )
    }
}

@Composable
fun AnimeSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0
) {
    val tokens = LocalAnimeDesignTokens.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = tokens.colors.onSurface,
                fontFamily = tokens.bodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = (13.5f * tokens.fontScale).sp
            )
            Text(
                text = valueText,
                color = tokens.colors.accent,
                fontFamily = tokens.codeFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = (12.5f * tokens.fontScale).sp
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = tokens.colors.accent,
                activeTrackColor = tokens.colors.accent,
                inactiveTrackColor = tokens.colors.onSurface.copy(alpha = 0.16f)
            )
        )
    }
}

@Composable
fun AnimeToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAnimeDesignTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(tokens.chipShape)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = tokens.colors.onSurface,
                fontFamily = tokens.bodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = (14f * tokens.fontScale).sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                color = tokens.colors.onSurfaceMuted,
                fontFamily = tokens.bodyFontFamily,
                fontSize = (12f * tokens.fontScale).sp,
                lineHeight = (16f * tokens.fontScale).sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.colors.onAccent,
                checkedTrackColor = tokens.colors.accent,
                uncheckedThumbColor = tokens.colors.onSurfaceMuted,
                uncheckedTrackColor = tokens.colors.onSurface.copy(alpha = 0.14f)
            )
        )
    }
}

@Composable
fun AnimeContrastWarningBanner(
    contrastRatio: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAnimeDesignTokens.current
    val ratioLabel = "%.1f:1".format(contrastRatio)
    val warnColor = tokens.colors.warning
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(tokens.chipShape)
            .background(warnColor.copy(alpha = 0.14f))
            .border(1.dp, warnColor.copy(alpha = 0.55f), tokens.chipShape)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = warnColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "${AnimeStrings.CONTRAST_WARN_TITLE} ($ratioLabel)",
                color = warnColor,
                fontFamily = tokens.bodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = (13f * tokens.fontScale).sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = AnimeStrings.CONTRAST_WARN_BODY,
                color = tokens.colors.onSurface,
                fontFamily = tokens.bodyFontFamily,
                fontSize = (12f * tokens.fontScale).sp,
                lineHeight = (16.5f * tokens.fontScale).sp
            )
        }
    }
}

@Composable
fun AnimeHairlineDivider(modifier: Modifier = Modifier) {
    val tokens = LocalAnimeDesignTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .drawBehind {
                drawLine(
                    color = tokens.hairlineDividerColor,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
    )
}
