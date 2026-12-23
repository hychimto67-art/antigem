# NEON BRIEF — Phase 2 + 3 + 4 (shortcut, chibi, WebDevStudio, polish)
Limits: read this file + targeted `git diff` of core Kotlin/Compose only; DO NOT scan repo. Reply < 25 lines: `PASS` or `file:line` fixes, then tag @coder.
Branch `feat/anime-web-studio`; applicationId `com.anigem` (10 bytes, no suffix); no hardcoded `ai.antigem`/`com.termux` in new code.

## Phase 1 (already compiled green locally? CI fixed)
- `theme/AnimeThemeEngine.kt`: Local Vault import (image/GIF/TTF/OTF/WAV), palette from 96px sample on IO, WCAG `ensureContrast`,
  `StateFlow<AnimeThemeState>`, `@Immutable AnimeThemeTokens` + `LocalAnimeTheme` + `LocalAnimeCodeFont`, custom AppTheme mapping,
  JSON presets, chibi/SFX prefs.
- `theme/ChatWallpaper.kt` + `theme/ThemeExtras.kt` + `theme/AnimeGif.kt`: static blur cached tiny bitmap, scrim, surface opacity,
  GIF via single `Movie` (no Bitmap per frame) drawn by `animeGifWallpaper()`, `isPaused` set in MainActivity from IME /
  WebView / `AnimePauseBus`, GIF fade uses `minFade` contrast floor; `chatPartBackground` honors surfaceOpacity.
- `ui/settings/AnimeStudioPage.kt`: cards: background, blur/opacity/scrim, fonts+scale, palette, presets, shortcut, chibi/SFX.
  All blocks wrapped `SearchableSetting(SettingsSection.ANIME_STUDIO, L...)`; `SettingsDialog` section + tagged menu row.
- `ui/components/ScrollToDismissIme.kt`: `rememberDismissImeOnScroll()` on Chat + Teams `LazyColumn`; UserInput only,
  10dp threshold, one hide per gesture (400ms gap), `ime.getBottom > 0`, returns `Offset.Zero`.

## Phase 2 (new files)
- `ui/anime/AnimeShortcutStudio.kt`: `ShortcutManagerCompat.requestPinShortcut` + `IconCompat.createWithAdaptiveBitmap`
  (buildIcon centre-crops to 192px round/rounded, source bitmap decoded downsampled on IO), Intent -> `MainActivity`.
- `ui/anime/ChibiStateCoordinator.kt`: standalone observer combining `activeAgent`, `isStreaming`,
  `isCurrentChatActivelyRunning`, `conversationError` -> IDLE/THINKING/CODING/SUCCESS/ERROR; SUCCESS/ERROR settle to IDLE.
- `ui/anime/ChibiOverlay.kt`: in-app Compose overlay (no SYSTEM_ALERT_WINDOW) in MainActivity root Box; Canvas-drawn chibi,
  `pointerInput` drag, IME-clamped, quick actions (studio/webstudio/hide), SFX on SUCCESS/ERROR; no frames animated while
  IME/WebView active.
- `ui/anime/AnimeSfx.kt`: SoundPool singleton; imported vault WAV/OGG or two generated local WAV chimes; all file/pool init on
  IO (`preload`); `play` never touches disk on main; mute switch in engine state.

## Phase 3 (new files)
- `ui/webstudio/WebDevStudioState.kt`: state object (visible/floating/ratio 0.35-0.5-0.7/url/viewport/errors),
  `StudioJsBridge` (`@JavascriptInterface` -> main handler, localhost-only guard), `StudioJs.HOOKS` (window.onerror,
  unhandledrejection, console.error), `StudioDevServer` (127.0.0.1 static server, next free port, folder serve, path
  traversal guard, no-store, baseline snapshot + LCS unified diff on IO), viewport presets 390/768/1280 + UA.
- `ui/webstudio/WebDevStudioPanel.kt`: hosted in MainActivity root Box; reuses `BrowserSessionManager.instance`
  with a dedicated `BrowserTabSession`; preview is `movableContentOf` moved between docked split and draggable floating
  mini-preview (`StudioWebViewHost` removes old parent in `AndroidView` factory); server bar (Start/Restart/Stop, port,
  folder); screenshot -> `ChatViewModel.addAttachmentFromUri`; error list -> `sendMessage` to AI; Eruda toggle; reusable
  `UnifiedDiffViewer` from baseline diffs; 28 code-symbol keys inserted into active element.
- `MainActivity.kt`: wires ChibiOverlay + WebDevStudioHost + AnimeSfx.preload; auto-pause SideEffect.

## Phase 4
- `impeccable` context loaded, DESIGN.md + craft-floor/android refs applied: 48dp targets (chips/buttons/keys), 8dp spacing,
  1px accent 28% borders, 12–14dp radii, contrast floor 7:1 for code text.
- CI validation via GitHub Actions `Build AntiGem Anime Debug APK` (no local JDK in environment).

## Known limits
- On-device RAM/FPS measurement not possible here (no emulator per AGENTS.md); static audit only.
- `ui/main/MainScreen.kt` is unused template; real host is `MainActivity`.
