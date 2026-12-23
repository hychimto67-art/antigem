package ai.antigem.ui.theme.anime

import ai.antigem.anime.contract.CharacterAssetProvider
import ai.antigem.anime.contract.CharacterBackdropSide
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Lớp hiển thị Nhân Vật Chính thật (PNG/WebP/GIF) từ [CharacterAssetProvider] ở góc phải/trái dưới
 * với mặt nạ chuyển sắc mượt (gradient alpha mask) để hòa vào nền mà không có viền cứng.
 *
 * - Hỗ trợ slider độ đậm (0%..85%), thu phóng (70%..145%), đổi bên trái/phải.
 * - Tự động mờ dần khi bàn phím mở (`isKeyboardOpen`) hoặc khi mở WebDevStudio (`isWebDevStudioActive`).
 * - TUYỆT ĐỐI KHÔNG vẽ nhân vật bằng code: khi chưa có tệp ảnh thật, lớp này giữ trống sạch sẽ.
 */
@Composable
fun CharacterBackdropLayer(
    modifier: Modifier = Modifier,
    isKeyboardOpen: Boolean = false,
    isWebDevStudioActive: Boolean = false,
    assetProvider: CharacterAssetProvider? = null
) {
    val tokens = LocalAnimeDesignTokens.current
    val backdrop = tokens.config.characterBackdrop
    if (!backdrop.enabled) return

    val context = LocalContext.current
    val ambientProvider = LocalCharacterAssetProviderAmbient.current
    val resolvedProvider = remember(assetProvider, ambientProvider, context) {
        assetProvider ?: if (ambientProvider is LocalCharacterAssetProvider) {
            LocalCharacterAssetProvider(context.applicationContext)
        } else {
            ambientProvider
        }
    }

    val spec = remember(
        tokens.characterId,
        backdrop.customCharacterUri,
        backdrop.customCharacterIsGif,
        backdrop.customCharacterName,
        resolvedProvider
    ) {
        resolvedProvider.resolveCharacterAsset(
            characterId = tokens.characterId,
            customUri = backdrop.customCharacterUri,
            customIsGif = backdrop.customCharacterIsGif,
            customName = backdrop.customCharacterName
        )
    }

    val assetUri = spec.uri ?: return

    val dimmedByWorkspace = isKeyboardOpen || isWebDevStudioActive
    val targetAlpha = when {
        dimmedByWorkspace -> 0.06f
        else -> backdrop.opacity.coerceIn(0f, 0.85f)
    }

    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = if (tokens.reduceMotion) 0 else 220),
        label = "character_backdrop_alpha"
    )

    if (animatedAlpha <= 0.01f) return

    val isRight = backdrop.side == CharacterBackdropSide.RIGHT
    val scale = backdrop.scale.coerceIn(0.70f, 1.45f)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val artWidth = (maxWidth * 0.62f).coerceIn(140.dp, 320.dp)
        val artHeight = (maxHeight * 0.68f).coerceIn(160.dp, 460.dp)

        val request = remember(assetUri, context, dimmedByWorkspace, tokens.reduceMotion) {
            ImageRequest.Builder(context)
                .data(assetUri)
                .crossfade(!tokens.reduceMotion)
                .build()
        }

        Box(
            modifier = Modifier
                .align(if (isRight) Alignment.BottomEnd else Alignment.BottomStart)
                .width(artWidth)
                .height(artHeight)
                .graphicsLayer {
                    alpha = animatedAlpha
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = if (isRight) {
                        TransformOrigin(1f, 1f)
                    } else {
                        TransformOrigin(0f, 1f)
                    }
                    // Offscreen layer để BlendMode.DstIn tạo mặt nạ chuyển sắc mượt vào nền
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    // Mặt nạ chuyển sắc mềm theo chiều dọc (mờ nhẹ mép trên)
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.18f to Color.Black.copy(alpha = 0.85f),
                            0.92f to Color.Black,
                            1.0f to Color.Black.copy(alpha = 0.82f)
                        ),
                        blendMode = BlendMode.DstIn
                    )
                    // Mặt nạ chuyển sắc mềm theo chiều ngang (mờ nhẹ phía trung tâm màn hình để chữ luôn rõ)
                    val horizontalStops = if (isRight) {
                        arrayOf(
                            0.0f to Color.Transparent,
                            0.24f to Color.Black.copy(alpha = 0.78f),
                            1.0f to Color.Black
                        )
                    } else {
                        arrayOf(
                            0.0f to Color.Black,
                            0.76f to Color.Black.copy(alpha = 0.78f),
                            1.0f to Color.Transparent
                        )
                    }
                    drawRect(
                        brush = Brush.horizontalGradient(colorStops = horizontalStops),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            AsyncImage(
                model = request,
                contentDescription = spec.displayName,
                contentScale = ContentScale.Fit,
                alignment = if (isRight) Alignment.BottomEnd else Alignment.BottomStart,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
