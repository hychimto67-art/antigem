package ai.antigem.ui.theme.anime

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.BorderStyle
import ai.antigem.anime.contract.FantasyFrameVariant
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Modifier vẽ khung viền kép mảnh ánh vàng cổ điển & họa tiết góc bằng `drawWithCache`
 * để giữ vững 60fps không cấp phát Path/Brush mỗi frame.
 */
fun Modifier.fantasyOrnamentFrame(
    variant: FantasyFrameVariant,
    borderStyle: BorderStyle,
    outerColor: Color,
    innerColor: Color,
    goldTrim: Color,
    cornerRadius: Dp,
    borderWidth: Dp,
    highlighted: Boolean = false
): Modifier = drawWithCache {
    val radiusPx = cornerRadius.toPx()
    val strokePx = (if (highlighted) borderWidth.coerceAtLeast(1.5.dp) else borderWidth).toPx()
    val drawBorder = borderStyle != BorderStyle.BORDERLESS && strokePx > 0f

    val inset = 3.5.dp.toPx()
    val innerRadius = (radiusPx - inset).coerceAtLeast(2.dp.toPx())
    val ornamentLen = 9.dp.toPx()
    val diamondR = 2.2.dp.toPx()
    val effectiveOuter = if (highlighted) goldTrim else outerColor
    val cornerColor = if (highlighted) goldTrim else goldTrim.copy(alpha = 0.62f)

    // Chuẩn bị sẵn Path góc cho Dinh Thự Băng hoặc Hội Quán Axel (chỉ tạo lại khi kích thước đổi)
    val diamondPath = if (drawBorder && (variant == FantasyFrameVariant.AXEL_GUILD || variant == FantasyFrameVariant.ICE_MANSION || borderStyle == BorderStyle.GILDED_DOUBLE || borderStyle == BorderStyle.CRYSTAL_HAIRLINE)) {
        Path().apply {
            val cx = inset + 2.dp.toPx()
            val cy = inset + 2.dp.toPx()
            // Top-left small diamond
            moveTo(cx, cy - diamondR)
            lineTo(cx + diamondR, cy)
            lineTo(cx, cy + diamondR)
            lineTo(cx - diamondR, cy)
            close()

            // Bottom-right small diamond
            val rx = size.width - inset - 2.dp.toPx()
            val by = size.height - inset - 2.dp.toPx()
            moveTo(rx, by - diamondR)
            lineTo(rx + diamondR, by)
            lineTo(rx, by + diamondR)
            lineTo(rx - diamondR, by)
            close()
        }
    } else {
        null
    }

    onDrawWithContent {
        drawContent()
        if (!drawBorder) return@onDrawWithContent

        val halfStroke = strokePx / 2f
        val rectSize = Size(
            (size.width - strokePx).coerceAtLeast(0f),
            (size.height - strokePx).coerceAtLeast(0f)
        )

        // 1. Viền ngoài mảnh sắc nét (1dp chuẩn)
        drawRoundRect(
            color = effectiveOuter,
            topLeft = Offset(halfStroke, halfStroke),
            size = rectSize,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokePx)
        )

        // 2. Lớp viền trong & họa tiết góc đặc trưng theo từng biến thể Fantasy
        val showGuildDouble = borderStyle == BorderStyle.GILDED_DOUBLE ||
            (variant == FantasyFrameVariant.AXEL_GUILD && borderStyle != BorderStyle.GLASS_SUBTLE)
        val showCrystal = borderStyle == BorderStyle.CRYSTAL_HAIRLINE ||
            variant == FantasyFrameVariant.ICE_MANSION

        if (showGuildDouble && size.width > 36.dp.toPx() && size.height > 28.dp.toPx()) {
            // Viền kép trong mảnh 0.75dp (Hội Quán Axel / RPGUI tinh lọc)
            drawRoundRect(
                color = innerColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(innerRadius, innerRadius),
                style = Stroke(width = 0.75.dp.toPx())
            )
            // Góc chữ L ánh vàng ở 4 góc
            val cStroke = 1.15.dp.toPx()
            val pad = inset + 2.dp.toPx()
            // Top-Left
            drawLine(cornerColor, Offset(pad, pad), Offset(pad + ornamentLen, pad), cStroke)
            drawLine(cornerColor, Offset(pad, pad), Offset(pad, pad + ornamentLen), cStroke)
            // Top-Right
            drawLine(cornerColor, Offset(size.width - pad - ornamentLen, pad), Offset(size.width - pad, pad), cStroke)
            drawLine(cornerColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + ornamentLen), cStroke)
            // Bottom-Left
            drawLine(cornerColor, Offset(pad, size.height - pad), Offset(pad + ornamentLen, size.height - pad), cStroke)
            drawLine(cornerColor, Offset(pad, size.height - pad - ornamentLen), Offset(pad, size.height - pad), cStroke)
            // Bottom-Right
            drawLine(cornerColor, Offset(size.width - pad - ornamentLen, size.height - pad), Offset(size.width - pad, size.height - pad), cStroke)
            drawLine(cornerColor, Offset(size.width - pad, size.height - pad - ornamentLen), Offset(size.width - pad, size.height - pad), cStroke)

            if (diamondPath != null) {
                drawPath(diamondPath, color = cornerColor)
            }
        } else if (showCrystal && size.width > 32.dp.toPx() && size.height > 24.dp.toPx()) {
            // Dinh Thự Băng: đường vát pha lê mảnh trên-trái và dưới-phải + kim cương tinh thể
            val cStroke = 1.1.dp.toPx()
            val pad = inset + 1.5.dp.toPx()
            val facet = 8.dp.toPx()
            drawLine(innerColor, Offset(pad + facet, pad), Offset(size.width - pad - facet, pad), 0.75.dp.toPx())
            drawLine(innerColor, Offset(pad + facet, size.height - pad), Offset(size.width - pad - facet, size.height - pad), 0.75.dp.toPx())
            drawLine(cornerColor, Offset(pad, pad + facet), Offset(pad + facet, pad), cStroke)
            drawLine(cornerColor, Offset(size.width - pad - facet, size.height - pad), Offset(size.width - pad, size.height - pad - facet), cStroke)
            if (diamondPath != null) {
                drawPath(diamondPath, color = cornerColor.copy(alpha = 0.78f))
            }
        } else if (borderStyle == BorderStyle.GLASS_SUBTLE || variant == FantasyFrameVariant.SEANIME_GLASS) {
            // Kính Mờ Tôn Tranh (Seanime): ánh sáng viền mép trên tinh tế
            drawLine(
                color = innerColor,
                start = Offset(radiusPx, 1.dp.toPx()),
                end = Offset((size.width - radiusPx).coerceAtLeast(radiusPx), 1.dp.toPx()),
                strokeWidth = 0.85.dp.toPx()
            )
        }
    }
}

/**
 * Thẻ bề mặt Fantasy RPG tinh xảo (Hội Quán Axel / Dinh Thự Băng / Kính Mờ Tôn Tranh / Giấy Da Sáng).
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

    val backgroundModifier = when (tokens.config.surfaceMaterial) {
        SurfaceMaterial.AXEL_GUILD_DARK -> Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    tokens.goldTrimColor.copy(alpha = if (tokens.colors.isLight) 0.08f else 0.06f),
                    baseBg,
                    tokens.colors.background.copy(alpha = (tokens.config.surfaceOpacity + 0.04f).coerceAtMost(1f))
                )
            )
        )
        SurfaceMaterial.ICE_MANSION_GLASS -> Modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    tokens.colors.secondary.copy(alpha = if (tokens.colors.isLight) 0.09f else 0.08f),
                    baseBg,
                    tokens.colors.accent.copy(alpha = if (tokens.colors.isLight) 0.05f else 0.05f)
                )
            )
        )
        SurfaceMaterial.SEANIME_FROST -> Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (tokens.colors.isLight) 0.28f else 0.06f),
                    baseBg
                )
            )
        )
        SurfaceMaterial.PARCHMENT_LIGHT -> Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFCF5).copy(alpha = tokens.config.surfaceOpacity.coerceIn(0.75f, 1f)),
                    baseBg
                )
            )
        )
    }

    val surfaceModifier = modifier
        .clip(tokens.cardShape)
        .then(backgroundModifier)
        .fantasyOrnamentFrame(
            variant = tokens.frameVariant,
            borderStyle = tokens.config.borderStyle,
            outerColor = tokens.borderColor,
            innerColor = tokens.innerBorderColor,
            goldTrim = tokens.goldTrimColor,
            cornerRadius = tokens.cornerRadius,
            borderWidth = tokens.borderWidth,
            highlighted = highlighted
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
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Huy hiệu thoi vàng mảnh đặc trưng Fantasy RPG
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .drawWithCache {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val path = Path().apply {
                                moveTo(cx, 0f)
                                lineTo(size.width, cy)
                                lineTo(cx, size.height)
                                lineTo(0f, cy)
                                close()
                            }
                            onDrawBehind {
                                drawPath(path, color = tokens.goldTrimColor)
                            }
                        }
                )
                Spacer(Modifier.width(8.dp))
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
                Spacer(Modifier.height(3.dp))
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

/** Nút chính ánh vàng/nhân vật, tối thiểu 48dp touch target, đọc 100% từ token. */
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
        border = BorderStroke(1.dp, tokens.goldTrimColor.copy(alpha = if (enabled) 0.72f else 0.25f)),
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

/** Nút viền cổ điển tối thiểu 48dp touch target. */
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
        tokens.borderColor.takeIf { it != Color.Transparent }
            ?: tokens.goldTrimColor.copy(alpha = 0.35f)
    }

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = tokens.buttonShape,
        border = BorderStroke(tokens.borderWidth.coerceAtLeast(1.dp), borderCol),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = tokens.elevatedCardSurface.copy(alpha = 0.68f),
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

/** Chip lựa chọn Fantasy với vùng chạm >= 48dp. */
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
        tokens.colors.accent.copy(alpha = if (tokens.colors.isLight) 0.16f else 0.22f)
    } else {
        tokens.elevatedCardSurface.copy(alpha = 0.58f)
    }
    val border = if (selected) {
        BorderStroke(1.25.dp, tokens.goldTrimColor)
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
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor)
                )
                Spacer(Modifier.width(7.dp))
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
            .border(0.75.dp, contentColor.copy(alpha = 0.32f), tokens.chipShape)
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontFamily = tokens.bodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11f * tokens.fontScale).sp,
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
            .drawWithCache {
                val brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        tokens.hairlineDividerColor,
                        tokens.goldTrimColor.copy(alpha = if (tokens.colors.isLight) 0.40f else 0.28f),
                        tokens.hairlineDividerColor,
                        Color.Transparent
                    )
                )
                onDrawBehind {
                    drawLine(
                        brush = brush,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
    )
}
