# NEON BRIEF — Phase 1 (Theme Engine & Local Vault)
Limits: read this file + targeted `git diff` of core Kotlin/Compose only; DO NOT scan repo. Reply < 25 lines: `PASS` or `file:line` fixes, then tag @coder.

## Base
Branch `feat/anime-web-studio`, applicationId `com.anigem` (10 bytes, no debug suffix), no hardcoded `ai.antigem`/`com.termux` in new code.
Host = `MainActivity` root (real app root; `ui/main/MainScreen.kt` is an unused template).

## Phase 1 changes (files)
- `theme/AnimeThemeEngine.kt` (new): Local Vault (`files/anime_vault`), import image/GIF/TTF-OTF/SFX/JSON preset,
  palette extraction from 96px sample on `Dispatchers.IO`, `ensureContrast` WCAG >= 4.5:1, `StateFlow<AnimeThemeState>`,
  `@Immutable AnimeThemeTokens` + `LocalAnimeTheme`/`LocalAnimeCodeFont`, maps palette to `ThemeManager.saveCustom/select`.
  Presets as local JSON; GIF/SFX paths never remote.
- `theme/Theme.kt`: collects engine state in `GeminiTheme`, provides `LocalAnimeTheme`/`LocalAnimeCodeFont`, UI font +
  text scale via `animeScalingTypography` (cached `remember(themeId, uiFontPath, fontScale)`).
- `theme/ChatWallpaper.kt` (extended in place): `gifPath`, `blurRadius` (cached small blurred `WallpaperImage.blurred`),
  `surfaceOpacity`, `scrimAlpha`, `isPaused`, `setAnimeBackground` (static via JPEG store, GIF keeps path + first frame
  fallback), `changeBlur/SurfaceOpacity/Scrim`, `setPaused`; all prefs guarded.
- `theme/AnimeGif.kt` (new): `Movie`-based animated wallpaper layer; tick only via `withFrameNanos` while not paused,
  single decoded `Movie` cache; no Bitmap per frame. `AnimePauseBus.webViewActive`.
- `theme/ThemeExtras.kt`: `animeGifWallpaper` used by `themeWallpaper`/`pageWallpaper`; `displayImage` picks blurred
  cache; scrim after fade; blur/scrim in shared cache key; `chatPartBackground` honors `surfaceOpacity`.
- `ui/settings/AnimeStudioPage.kt` (new): Settings → Anime Studio UI (pick image/GIF/fonts, blur/opacity/scrim/font
  scale sliders, palette apply, preset save/apply/delete/import). Every block wrapped `SearchableSetting(...)`;
  controls `heightIn(min = 48.dp)`; `AsyncImage` preview.
- `ui/settings/SettingsDialog.kt`: `SettingsSection.ANIME_STUDIO`, page dispatch, tagged menu row.
- `ui/settings/SettingsRows.kt`: optional `modifier` on `SettingsRowItem` (applied before clickable).
- `ui/components/CodeBlock.kt`: code font reads `LocalAnimeCodeFont`.
- `AntiGemApplication.kt`: `AnimeThemeEngine.init`; `MainActivity.kt`: auto-pause GIF on IME/browser (`SideEffect`).
- i18n: 33 `animeStudio.*` keys added to `app/src/main/assets/i18n/en.json` (generateStrings-compatible).
- Scroll-to-dismiss IME: `ui/components/ScrollToDismissIme.kt` (new) + wired on Chat `LazyColumn` and Teams
  `TeamChatScreen` `LazyColumn`. `NestedScrollSource.UserInput` only, 10dp threshold, one hide per gesture
  (`GESTURE_GAP_MS=400`), `ime.getBottom > 0`, returns `Offset.Zero`.

## Checks to do
- Bitmap/Movie/WebView leaks, main-thread IO (import/decode/palette), `en.json` keys, `searchableSetting` tags,
  touch targets >= 44dp, 60fps (GIF tick paused on IME/WebView).
- CI: `Build AntiGem Anime Debug APK` on GitHub Actions (no local JDK/Android SDK in this environment).
