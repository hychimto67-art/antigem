package ai.antigem.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.UiModeManager
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun isAppInDarkTheme(): Boolean = LocalIsDarkTheme.current

@Composable
fun isSystemInDarkThemeRobust(): Boolean {
    val context = LocalContext.current
    val composeIsDark = isSystemInDarkTheme()

    var secureNightMode by remember {
        mutableIntStateOf(
            try {
                Settings.Secure.getInt(context.contentResolver, "ui_night_mode", -1)
            } catch (e: Exception) {
                -1
            }
        )
    }

    DisposableEffect(context) {
        val uri = Settings.Secure.getUriFor("ui_night_mode")
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                try {
                    secureNightMode = Settings.Secure.getInt(context.contentResolver, "ui_night_mode", -1)
                } catch (e: Exception) {
                    // Ignore
                }
            }
        }
        try {
            context.contentResolver.registerContentObserver(uri, false, observer)
        } catch (e: Exception) {
            // Ignore
        }
        onDispose {
            try {
                context.contentResolver.unregisterContentObserver(observer)
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    val uiModeManager = remember(context) {
        context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    }
    val isMgrDark = uiModeManager?.nightMode == UiModeManager.MODE_NIGHT_YES

    return when {
        secureNightMode == 2 -> true
        secureNightMode == 1 -> false
        isMgrDark -> true
        else -> composeIsDark
    }
}

@Composable
fun GeminiTheme(
    darkTheme: Boolean = isSystemInDarkThemeRobust(),
    content: @Composable () -> Unit
) {
    // the light or dark theme the user picked (Settings → Themes, or theme_mcp); see ThemeManager
    ThemeManager.setEffectiveDark(darkTheme)
    val colorScheme = ThemeManager.schemeOf(ThemeManager.themeFor(darkTheme))
    // the terminal emulator takes its colors from the theme too
    val themeColors = ThemeManager.colors
    SideEffect { ThemeTerminal.apply(themeColors) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val activity = view.context as? Activity
        if (activity != null && activity !is ai.antigem.ui.bubble.FloatingChatActivity) {
            SideEffect {
                val window = activity.window
                // Transparent, not the theme colour: the app paints its own background behind the status bar
                // (edge-to-edge), so the drawer and its scrim can extend over it. On targetSdk 28 an opaque colour
                // is drawn on top of the app and hid the top of the drawer.
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = colorScheme.background.toArgb()
                // what shows behind the app during transitions: the theme, not the white splash layer
                window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(colorScheme.background.toArgb()))
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    // the app language (Settings → Language, or language_mcp): a new value redraws every screen once in the new
    // language, keeping its state; the layout direction always follows the app language (never the phone's system RTL)
    val languageVersion = ai.antigem.i18n.LanguageManager.version
    val rtl = ai.antigem.i18n.LanguageManager.isRtl
    if (!view.isInEditMode) {
        SideEffect { ai.antigem.i18n.syncViewLayoutDirection(view, rtl) }
    }
    // Compose's own copies (selected text, text fields) skip text too big for the clipboard instead of crashing
    val context = androidx.compose.ui.platform.LocalContext.current
    val platformClipboard = androidx.compose.ui.platform.LocalClipboard.current
    val safeClipboard = androidx.compose.runtime.remember(context, platformClipboard) {
        if (platformClipboard is ai.antigem.data.clipboard.SafeComposeClipboard) platformClipboard
        else ai.antigem.data.clipboard.SafeComposeClipboard(context, platformClipboard)
    }
    val layoutDirection = ai.antigem.i18n.appLayoutDirection(rtl)
    // the theme's font, for the few themes that have one (TEST, see ThemeExtras)
    val themeId = ThemeManager.themeFor(darkTheme).id
    // Anime Studio: local UI/code fonts, text scale and the 2D cel-HUD tokens (StateFlow from Dispatchers.IO)
    val animeState by AnimeThemeEngine.state.collectAsState()
    // TTF/OTF loading reads a file: always off the main thread (null until ready = the normal font shows meanwhile)
    val animeUiFont by androidx.compose.runtime.produceState<androidx.compose.ui.text.font.FontFamily?>(
        initialValue = null, key1 = animeState.uiFontPath
    ) { value = loadAnimeFontFamily(animeState.uiFontPath) }
    val animeCodeFont by androidx.compose.runtime.produceState<androidx.compose.ui.text.font.FontFamily?>(
        initialValue = null, key1 = animeState.codeFontPath
    ) { value = loadAnimeFontFamily(animeState.codeFontPath) }
    val animeTypography = androidx.compose.runtime.remember(themeId, animeUiFont, animeState.fontScale) {
        val base = ThemeExtras.typographyFor(themeId)
        animeUiFont?.let { f ->
            animeScalingTypography(base, f, animeState.fontScale)
        } ?: if (animeState.fontScale != 1f) animeScalingTypography(base, null, animeState.fontScale) else base
    }
    val typography = animeTypography
    CompositionLocalProvider(
        LocalAnimeTheme provides animeState.tokens,
        LocalAnimeCodeFont provides animeCodeFont,
        LocalIsDarkTheme provides darkTheme,
        ai.antigem.i18n.LocalLanguageVersion provides languageVersion,
        androidx.compose.ui.platform.LocalClipboard provides safeClipboard,
        androidx.compose.ui.platform.LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}


/** Loads a local TTF/OTF file from the Anime Studio vault on Dispatchers.IO; null when missing or unreadable. */
suspend fun loadAnimeFontFamily(path: String?): androidx.compose.ui.text.font.FontFamily? {
    if (path.isNullOrBlank()) return null
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val file = java.io.File(path)
            if (!file.isFile) return@withContext null
            androidx.compose.ui.text.font.FontFamily(android.graphics.Typeface.createFromFile(file))
        }.getOrNull()
    }
}

/** Material [Typography] in the anime UI font (when any) with every text style scaled by [scale]. */
fun animeScalingTypography(
    base: androidx.compose.material3.Typography,
    family: androidx.compose.ui.text.font.FontFamily?,
    scale: Float,
): androidx.compose.material3.Typography {
    fun androidx.compose.ui.text.TextStyle.fix(): androidx.compose.ui.text.TextStyle {
        var t = if (family != null) copy(fontFamily = family) else this
        if (scale != 1f) {
            if (t.fontSize != androidx.compose.ui.unit.TextUnit.Unspecified) t = t.copy(fontSize = (t.fontSize.value * scale).sp)
            if (t.lineHeight != androidx.compose.ui.unit.TextUnit.Unspecified) t = t.copy(lineHeight = (t.lineHeight.value * scale).sp)
        }
        return t
    }
    return base.copy(
        displayLarge = base.displayLarge.fix(), displayMedium = base.displayMedium.fix(), displaySmall = base.displaySmall.fix(),
        headlineLarge = base.headlineLarge.fix(), headlineMedium = base.headlineMedium.fix(), headlineSmall = base.headlineSmall.fix(),
        titleLarge = base.titleLarge.fix(), titleMedium = base.titleMedium.fix(), titleSmall = base.titleSmall.fix(),
        bodyLarge = base.bodyLarge.fix(), bodyMedium = base.bodyMedium.fix(), bodySmall = base.bodySmall.fix(),
        labelLarge = base.labelLarge.fix(), labelMedium = base.labelMedium.fix(), labelSmall = base.labelSmall.fix(),
    )
}
