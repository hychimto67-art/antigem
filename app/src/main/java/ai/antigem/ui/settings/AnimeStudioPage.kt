package ai.antigem.ui.settings

import ai.antigem.data.theme.AnimeThemeSettingsHost
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Settings → Anime Studio: compatibility entry point that now hosts the redesigned Full Topping theme screen
 * ([AnimeThemeSettingsHost] / `AnimeThemeSettingsScreen`). The old Local Vault page is gone; the new
 * repository persists the full config, presets and wallpapers in data/theme.
 */
@Composable
fun AnimeStudioPage(
    cardBg: Color,
    cardBorder: BorderStroke,
    onOpenWebStudio: () -> Unit = {}
) {
    AnimeThemeSettingsHost(modifier = Modifier.fillMaxSize())
}
