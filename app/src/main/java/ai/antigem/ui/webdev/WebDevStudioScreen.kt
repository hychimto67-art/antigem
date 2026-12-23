package ai.antigem.ui.webdev

import ai.antigem.anime.AnimeStrings
import ai.antigem.anime.contract.ViewportPreset
import ai.antigem.anime.contract.WebDevActions
import ai.antigem.anime.contract.WebDevErrorItem
import ai.antigem.anime.contract.WebDevErrorSeverity
import ai.antigem.anime.contract.WebDevTab
import ai.antigem.anime.contract.WebDevUiState
import ai.antigem.theme.AnimePauseBus
import ai.antigem.ui.theme.anime.AnimeBadge
import ai.antigem.ui.theme.anime.AnimeChoiceChip
import ai.antigem.ui.theme.anime.AnimeHairlineDivider
import ai.antigem.ui.theme.anime.AnimePalettes
import ai.antigem.ui.theme.anime.AnimePrimaryButton
import ai.antigem.ui.theme.anime.AnimeSecondaryButton
import ai.antigem.ui.theme.anime.AnimeSurfaceCard
import ai.antigem.ui.theme.anime.LocalAnimeDesignTokens
import ai.antigem.ui.theme.anime.fantasyOrnamentFrame
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * WebDevStudio mang diện mạo "Phòng Nghiên Cứu Ma Pháp" (100% tiếng Việt).
 * Đồng bộ hoàn toàn khung viền ánh vàng kép, mặt kính tối/giấy da và bảng màu của nhân vật đang chọn.
 * Giữ đủ thanh công cụ 1 tay ở vùng ngón cái: viewport 390/768/1280/Toàn màn, xoay, lưới, Zoom,
 * Reload cứng, Eruda, huy hiệu đếm lỗi đỏ và nút Copy báo lỗi cho AI.
 */
@Composable
fun WebDevStudioScreen(
    state: WebDevUiState,
    actions: WebDevActions,
    modifier: Modifier = Modifier,
    webViewPreviewContent: @Composable (Modifier) -> Unit = { DefaultPreviewPlaceholder(it) }
) {
    val tokens = LocalAnimeDesignTokens.current

    // Tự động tạm dừng GIF nền & làm mờ nhân vật nền khi Phòng Nghiên Cứu Ma Pháp đang mở
    DisposableEffect(Unit) {
        AnimePauseBus.webViewActive.value = true
        onDispose { AnimePauseBus.webViewActive.value = false }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
    ) {
        // 1. Thanh trạng thái Phòng Nghiên Cứu Ma Pháp + Chọn .html / thư mục + Đếm lỗi đỏ + Copy báo lỗi cho AI
        WebDevTopBar(state = state, actions = actions)

        if (state.isLoading) {
            LinearProgressIndicator(
                color = tokens.goldTrimColor,
                trackColor = tokens.colors.surface,
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
        } else {
            AnimeHairlineDivider()
        }

        // 2. Thanh chuyển nhanh 3 Tab: Xem trước / Mã nguồn / Nhật ký lỗi
        WebDevTabBar(
            activeTab = state.activeTab,
            errorCount = state.errorCount,
            onSelectTab = actions::onSelectTab
        )
        AnimeHairlineDivider()

        // 3. Nội dung chính theo Tab
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (state.activeTab) {
                WebDevTab.PREVIEW -> WebDevPreviewStage(
                    state = state,
                    webViewPreviewContent = webViewPreviewContent
                )
                WebDevTab.SOURCE -> WebDevSourceTab(
                    state = state,
                    onSelectSource = actions::onSelectSourceFile
                )
                WebDevTab.ERRORS -> WebDevErrorsTab(
                    errors = state.errors,
                    onCopyForAi = { actions.onCopyErrorsForAi(formatErrorsForAi(state)) },
                    onClear = actions::onClearErrors
                )
            }
        }

        // 4. Thanh công cụ 1 tay phía dưới (vùng ngón cái, mọi nút >= 48dp)
        AnimeHairlineDivider()
        WebDevOneHandToolbar(state = state, actions = actions)
    }
}

@Composable
private fun WebDevTopBar(
    state: WebDevUiState,
    actions: WebDevActions
) {
    val tokens = LocalAnimeDesignTokens.current
    val charMeta = remember(tokens.characterId) { AnimePalettes.metaFor(tokens.characterId) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tokens.goldTrimColor.copy(alpha = if (tokens.colors.isLight) 0.08f else 0.06f),
                        tokens.cardSurface
                    )
                )
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                // Tinh thể trạng thái máy chủ cục bộ
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.isServerRunning) tokens.colors.success else tokens.colors.onSurfaceMuted.copy(alpha = 0.5f)
                        )
                        .border(1.dp, tokens.goldTrimColor.copy(alpha = 0.7f), CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = tokens.goldTrimColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = state.targetName ?: AnimeStrings.WEBDEV_TITLE,
                            color = tokens.colors.onSurface,
                            fontFamily = tokens.displayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (15f * tokens.fontScale).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Text(
                        text = state.activeUrl
                            ?: if (state.isServerRunning) {
                                "${AnimeStrings.WEBDEV_SERVER_RUNNING} · ${charMeta.name}"
                            } else {
                                AnimeStrings.WEBDEV_SUBTITLE_IDLE
                            },
                        color = tokens.colors.onSurfaceMuted,
                        fontFamily = tokens.codeFontFamily,
                        fontSize = (11f * tokens.fontScale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Huy hiệu đếm lỗi đỏ bấm nhanh sang Nhật ký lỗi
            if (state.errorCount > 0) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = { actions.onSelectTab(WebDevTab.ERRORS) },
                    shape = tokens.chipShape,
                    color = tokens.colors.error.copy(alpha = 0.18f),
                    border = BorderStroke(1.25.dp, tokens.colors.error),
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = tokens.colors.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${state.errorCount}",
                            color = tokens.colors.error,
                            fontFamily = tokens.codeFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (13f * tokens.fontScale).sp
                        )
                    }
                }
            }
        }

        // Hàng nút nhanh 1 tay: Chọn .html / Chọn thư mục / Copy báo lỗi cho AI
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimeSecondaryButton(
                text = AnimeStrings.WEBDEV_PICK_HTML,
                icon = Icons.Rounded.Description,
                onClick = actions::onPickHtmlFile
            )
            AnimeSecondaryButton(
                text = AnimeStrings.WEBDEV_PICK_FOLDER,
                icon = Icons.Rounded.FolderOpen,
                onClick = actions::onPickProjectFolder
            )
            AnimePrimaryButton(
                text = AnimeStrings.WEBDEV_COPY_ERRORS_AI,
                icon = Icons.Rounded.ContentCopy,
                enabled = state.errors.isNotEmpty(),
                onClick = { actions.onCopyErrorsForAi(formatErrorsForAi(state)) }
            )
        }
    }
}

@Composable
private fun WebDevTabBar(
    activeTab: WebDevTab,
    errorCount: Int,
    onSelectTab: (WebDevTab) -> Unit
) {
    val tokens = LocalAnimeDesignTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.colors.background)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val tabs = listOf(
            WebDevTab.PREVIEW to AnimeStrings.WEBDEV_TAB_PREVIEW,
            WebDevTab.SOURCE to AnimeStrings.WEBDEV_TAB_SOURCE,
            WebDevTab.ERRORS to if (errorCount > 0) "${AnimeStrings.WEBDEV_TAB_ERRORS} ($errorCount)" else AnimeStrings.WEBDEV_TAB_ERRORS
        )
        tabs.forEach { (tab, label) ->
            AnimeChoiceChip(
                label = label,
                selected = activeTab == tab,
                leadingDotColor = if (tab == WebDevTab.ERRORS && errorCount > 0) tokens.colors.error else null,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WebDevPreviewStage(
    state: WebDevUiState,
    webViewPreviewContent: @Composable (Modifier) -> Unit
) {
    val tokens = LocalAnimeDesignTokens.current
    val zoomScale = (state.zoomPercent.coerceIn(50, 200) / 100f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.colors.background)
            .padding(if (state.viewport == ViewportPreset.FULLSCREEN) 0.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val frameModifier = if (state.viewport == ViewportPreset.FULLSCREEN) {
            Modifier.fillMaxSize()
        } else {
            val rawW = state.viewport.widthDp ?: 390
            val rawH = state.viewport.heightDp ?: 844
            val targetW = if (state.isLandscape) rawH else rawW
            val targetH = if (state.isLandscape) rawW else rawH
            val ratio = targetW.toFloat() / targetH.toFloat()

            val availW = maxWidth
            val availH = maxHeight
            val fittedW = if (availW / availH > ratio) availH * ratio else availW
            val fittedH = fittedW / ratio

            Modifier
                .width(fittedW)
                .height(fittedH)
                .clip(tokens.cardShape)
                .fantasyOrnamentFrame(
                    variant = tokens.frameVariant,
                    borderStyle = tokens.config.borderStyle,
                    outerColor = tokens.goldTrimColor.copy(alpha = 0.65f),
                    innerColor = tokens.innerBorderColor,
                    goldTrim = tokens.goldTrimColor,
                    cornerRadius = tokens.cornerRadius,
                    borderWidth = tokens.borderWidth.coerceAtLeast(1.dp)
                )
        }

        Box(
            modifier = frameModifier.graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
            }
        ) {
            webViewPreviewContent(Modifier.fillMaxSize())

            if (state.showAlignmentGrid) {
                AlignmentGridOverlay(
                    lineColor = tokens.goldTrimColor.copy(alpha = 0.22f),
                    majorLineColor = tokens.goldTrimColor.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun AlignmentGridOverlay(
    lineColor: Color,
    majorLineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stepPx = 16.dp.toPx()
        var x = 0f
        var col = 0
        while (x <= size.width) {
            drawLine(
                color = if (col % 4 == 0) majorLineColor else lineColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = if (col % 4 == 0) 1.5f else 1f
            )
            x += stepPx
            col++
        }
        var y = 0f
        var row = 0
        while (y <= size.height) {
            drawLine(
                color = if (row % 4 == 0) majorLineColor else lineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = if (row % 4 == 0) 1.5f else 1f
            )
            y += stepPx
            row++
        }
    }
}

@Composable
private fun WebDevSourceTab(
    state: WebDevUiState,
    onSelectSource: (String) -> Unit
) {
    val tokens = LocalAnimeDesignTokens.current
    if (state.sourceFiles.isEmpty()) {
        EmptyStateCard(
            title = AnimeStrings.WEBDEV_NO_SOURCE_TITLE,
            description = AnimeStrings.WEBDEV_NO_SOURCE_DESC
        )
        return
    }

    val activeFile = state.sourceFiles.firstOrNull { it.relativePath == state.selectedSourcePath }
        ?: state.sourceFiles.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.sourceFiles, key = { it.relativePath }) { file ->
                AnimeChoiceChip(
                    label = file.relativePath,
                    selected = file.relativePath == activeFile.relativePath,
                    onClick = { onSelectSource(file.relativePath) }
                )
            }
        }

        AnimeSurfaceCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val lines = activeFile.content.lines()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
            ) {
                lines.forEachIndexed { idx, line ->
                    Row {
                        Text(
                            text = "%4d  ".format(idx + 1),
                            color = tokens.goldTrimColor.copy(alpha = 0.70f),
                            fontFamily = tokens.codeFontFamily,
                            fontSize = (12f * tokens.fontScale).sp
                        )
                        Text(
                            text = line,
                            color = tokens.colors.onSurface,
                            fontFamily = tokens.codeFontFamily,
                            fontSize = (12f * tokens.fontScale).sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WebDevErrorsTab(
    errors: List<WebDevErrorItem>,
    onCopyForAi: () -> Unit,
    onClear: () -> Unit
) {
    val tokens = LocalAnimeDesignTokens.current
    if (errors.isEmpty()) {
        EmptyStateCard(
            title = AnimeStrings.WEBDEV_NO_ERRORS_TITLE,
            description = AnimeStrings.WEBDEV_NO_ERRORS_DESC
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimePrimaryButton(
                text = AnimeStrings.WEBDEV_COPY_ERRORS_AI,
                icon = Icons.Rounded.ContentCopy,
                onClick = onCopyForAi,
                modifier = Modifier.weight(1f)
            )
            AnimeSecondaryButton(
                text = AnimeStrings.WEBDEV_CLEAR_ERRORS,
                icon = Icons.Rounded.DeleteSweep,
                destructive = true,
                onClick = onClear
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(errors, key = { it.id }) { err ->
                val tagLabel = when (err.severity) {
                    WebDevErrorSeverity.JS -> AnimeStrings.WEBDEV_ERR_JS
                    WebDevErrorSeverity.CSS -> AnimeStrings.WEBDEV_ERR_CSS
                    WebDevErrorSeverity.NETWORK -> AnimeStrings.WEBDEV_ERR_NETWORK
                }
                val tagColor = when (err.severity) {
                    WebDevErrorSeverity.JS -> tokens.colors.error
                    WebDevErrorSeverity.CSS -> tokens.colors.warning
                    WebDevErrorSeverity.NETWORK -> tokens.colors.secondary
                }

                AnimeSurfaceCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimeBadge(
                            text = tagLabel,
                            containerColor = tagColor.copy(alpha = 0.18f),
                            contentColor = tagColor
                        )
                        if (err.timestampLabel.isNotBlank()) {
                            Text(
                                text = err.timestampLabel,
                                color = tokens.colors.onSurfaceMuted,
                                fontFamily = tokens.codeFontFamily,
                                fontSize = (11f * tokens.fontScale).sp
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = err.message,
                        color = tokens.colors.onSurface,
                        fontFamily = tokens.codeFontFamily,
                        fontSize = (12.5f * tokens.fontScale).sp
                    )
                    if (err.source.isNotBlank() || err.line != null) {
                        Spacer(Modifier.height(4.dp))
                        val loc = buildString {
                            if (err.source.isNotBlank()) append(err.source)
                            if (err.line != null) {
                                if (isNotEmpty()) append(" · ")
                                append("${AnimeStrings.WEBDEV_LINE_PREFIX} ${err.line}")
                            }
                        }
                        Text(
                            text = loc,
                            color = tokens.colors.onSurfaceMuted,
                            fontFamily = tokens.bodyFontFamily,
                            fontSize = (11.5f * tokens.fontScale).sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WebDevOneHandToolbar(
    state: WebDevUiState,
    actions: WebDevActions
) {
    val tokens = LocalAnimeDesignTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tokens.cardSurface,
                        tokens.colors.background
                    )
                )
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Hàng 1: Chọn khung xem Viewport (390 / 768 / 1280 / Toàn màn)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                ViewportPreset.MOBILE_390 to AnimeStrings.WEBDEV_VP_MOBILE,
                ViewportPreset.TABLET_768 to AnimeStrings.WEBDEV_VP_TABLET,
                ViewportPreset.DESKTOP_1280 to AnimeStrings.WEBDEV_VP_DESKTOP,
                ViewportPreset.FULLSCREEN to AnimeStrings.WEBDEV_VP_FULL
            ).forEach { (vp, label) ->
                AnimeChoiceChip(
                    label = label,
                    selected = state.viewport == vp,
                    onClick = { actions.onSelectViewport(vp) }
                )
            }
        }

        // Hàng 2: Xoay ngang/dọc · Lưới căn lề · Zoom · Reload cứng · Eruda DevTools
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimeChoiceChip(
                label = if (state.isLandscape) AnimeStrings.WEBDEV_ROTATE_LANDSCAPE else AnimeStrings.WEBDEV_ROTATE_PORTRAIT,
                selected = state.isLandscape,
                onClick = actions::onToggleOrientation
            )

            AnimeChoiceChip(
                label = AnimeStrings.WEBDEV_GRID_LABEL,
                selected = state.showAlignmentGrid,
                onClick = actions::onToggleAlignmentGrid
            )

            // Cụm Zoom (- / % / +) với nút 48dp viền vàng mảnh
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(tokens.chipShape)
                    .background(tokens.elevatedCardSurface.copy(alpha = 0.72f))
                    .border(1.dp, tokens.hairlineDividerColor, tokens.chipShape)
            ) {
                IconButton(
                    onClick = { actions.onZoomChange((state.zoomPercent - 10).coerceAtLeast(50)) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = AnimeStrings.WEBDEV_ZOOM_OUT,
                        tint = tokens.colors.onSurface
                    )
                }
                Text(
                    text = "${state.zoomPercent}%",
                    color = tokens.goldTrimColor,
                    fontFamily = tokens.codeFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (12.5f * tokens.fontScale).sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = { actions.onZoomChange((state.zoomPercent + 10).coerceAtMost(200)) },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = AnimeStrings.WEBDEV_ZOOM_IN,
                        tint = tokens.colors.onSurface
                    )
                }
            }

            AnimeSecondaryButton(
                text = AnimeStrings.WEBDEV_HARD_RELOAD,
                icon = Icons.Rounded.Refresh,
                onClick = actions::onHardReload
            )

            AnimeChoiceChip(
                label = AnimeStrings.WEBDEV_ERUDA,
                selected = state.isErudaEnabled,
                leadingDotColor = if (state.isErudaEnabled) tokens.colors.success else null,
                onClick = actions::onToggleEruda
            )
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, description: String) {
    val tokens = LocalAnimeDesignTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimeSurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                color = tokens.colors.onSurface,
                fontFamily = tokens.displayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = (15.5f * tokens.fontScale).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                color = tokens.colors.onSurfaceMuted,
                fontFamily = tokens.bodyFontFamily,
                fontSize = (13f * tokens.fontScale).sp
            )
        }
    }
}

@Composable
private fun DefaultPreviewPlaceholder(modifier: Modifier = Modifier) {
    val tokens = LocalAnimeDesignTokens.current
    Box(
        modifier = modifier
            .background(tokens.colors.surface)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.ScreenRotation,
                contentDescription = null,
                tint = tokens.goldTrimColor,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = AnimeStrings.WEBDEV_PREVIEW_PLACEHOLDER,
                color = tokens.colors.onSurfaceMuted,
                fontFamily = tokens.bodyFontFamily,
                fontSize = (13f * tokens.fontScale).sp
            )
        }
    }
}

/** Định dạng gọn gàng toàn bộ nhật ký lỗi để người dùng dán 1 chạm vào khung chat AI. */
fun formatErrorsForAi(state: WebDevUiState): String = buildString {
    appendLine("### Báo cáo lỗi từ Phòng Nghiên Cứu Ma Pháp (WebDevStudio)")
    if (!state.targetName.isNullOrBlank()) appendLine("- Dự án: ${state.targetName}")
    if (!state.activeUrl.isNullOrBlank()) appendLine("- Địa chỉ: ${state.activeUrl}")
    appendLine("- Tổng số lỗi: ${state.errors.size}")
    appendLine()
    state.errors.forEachIndexed { index, item ->
        val loc = if (item.source.isNotBlank()) {
            " (${item.source}${item.line?.let { ":$it" }.orEmpty()})"
        } else {
            ""
        }
        appendLine("${index + 1}. [${item.severity.name}]$loc: ${item.message}")
    }
}
