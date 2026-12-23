# NEON BRIEF — Gate 1 (Architecture Review)
Limits: read this file only (or targeted `git diff`); DO NOT scan repo. Reply in < 30 lines.

## Goal
Redesign AntiGem UI as a 2D anime "web-dev studio" on branch `feat/anime-web-studio`:
local-only theme vault (image/GIF/SFX/font), palette extraction with contrast floor,
chibi AI-state mascot, pinned shortcut studio, split/floating WebView dev studio with
offline Eruda error bridge, code-key row, visual diff. 100% local assets, 60fps,
GIF pause on keyboard/WebView, contrast >= 4.5:1, touch >= 44dp.

## Detected Stack & Hooks (Phase 0 verified)
- Kotlin + Jetpack Compose Material3 (`app/build.gradle.kts`); XML resources remain.
- minSdk 24, targetSdk 28, compileSdk 37; Java 17 compat, jvmToolchain 21.
- namespace `ai.antigem` (unchanged); package source `ai.antigem.*` (unchanged).
- applicationId: `com.anigem` for release and debug (10 bytes = com.termux, TermuxRelocation enabled,
  no debug applicationIdSuffix); manifest `${applicationId}` authorities/permissions, no `sharedUserId`; label `AntiGem Anime`.
- CI: `.github/workflows/build-anime-apk.yml` (JDK 21, Go, submodules) -> Debug APK artifact.
- Build hooks: `preBuild` builds Go bridge + netcap (needs Go/submodules); `generateStrings`
  compiles `app/src/main/assets/i18n/en.json` -> `L.*`; `generateSettingsIndex` requires
  `SearchableSetting`/`searchableSetting(SettingsSection.X, L...)` tags on every new Settings row.
- Theme system: `app/src/main/java/ai/antigem/theme/Theme.kt` (`AppTheme`), `ThemeManager.kt`
  (`ThemeManager`, `ThemeColors`), `ChatWallpaper.kt` (local wallpaper + blur/fade/soft cache),
  `AppTheme.kt`, `Color.kt`, `Type.kt`, `AppFontScale.kt`, `ThemeTerminal.kt`.
- Main UI: `MainActivity.kt`, `Navigation.kt`, `ui/main/MainScreen.kt`, `MainScreenViewModel.kt`.
- Browser/WebView: `ui/browser/BrowserScreen.kt` + `BrowserSessionManager.kt`
  (`ensureWebViewAttached`, persistent WebView pool), `ErudaHelper.kt` (offline `assets/eruda/eruda.js`).
- Chat + attachments: `ui/chat/ChatScreen.kt`, `ChatViewModel.kt`; `ui/components/ChatInputBar.kt`,
  `AttachmentSelectorBottomSheet.kt`, `ChatImageSource.kt`, `MessageBubble.kt`.
- Terminal/dev server: `TerminalActivity.kt`; `data/local/LocalServerManager.kt` (start/stop/restart
  status), `LocalTerminalManager.kt`, `LocalTerminalBridge.kt`, `TerminalExtraKeys.kt`;
  `ui/components/LocalTerminalDialog.kt`, `LocalServerOutputDialog.kt`.
- AI state: `domain/model/AgentKind.kt`; `ui/chat/ChatViewModel.kt` (`isStreaming`,
  `isCurrentChatActivelyRunning`); `data/agent/AgentChatBackend.kt`;
  `ui/components/AgentWorkingSpinner.kt`; `ui/agents/AgentStatusUi.kt`.
- Reusable pieces: `ui/ide/UnifiedDiffViewer.kt`; `ui/components/pet/` (sprite/GIF/APNG packer);
  `ui/homescreen/ScriptShortcutActivity.kt` (`ShortcutManagerCompat` pattern).

## Side-by-Side & Core Architecture (proposed)
- Separate installable app, side by side with original; no sharedUserId; own providers.
- `ThemeEngine`/`ThemePreset` layer on top of `ThemeManager` + `ThemeColors`, presets as local JSON
  in app-private vault; `ChatWallpaper` extended to GIF + cached static blur + scrim.
- `WebDevStudio` composable/Activity manages split ratio (35/65, 50/50, 70/30) + floating WebView,
  dev-server controller wrapping `LocalServerManager`/port, Eruda JS bridge, viewport presets,
  screenshot-to-chat, code-key row, diff viewer.
- `ChibiOverlay` driven by AI state mapping (IDLE/THINKING/CODING/SUCCESS/ERROR), local sprites/SFX.
- Settings rows tagged, i18n keys in `en.json`.

## 3 Questions for Neon (reply < 30 lines total)
1. Theme engine: extend `ThemeManager`/`ThemeColors` + `ChatWallpaper` in place, or introduce a new
   `AnimeThemeEngine` wrapper with its own JSON presets? Any Compose theming pitfalls with `Theme.kt`?
2. Split/floating WebView: reuse `BrowserSessionManager` WebView pool (single WebView owner) or create a
   dedicated `StudioWebView`? Where should the split host live (`MainScreen`/Navigation vs new Activity)?
3. Chibi + AI state: should state mapping hook into `ChatViewModel` StateFlows (`isStreaming` +
   `AgentKind`) or a standalone observer, and is `SYSTEM_ALERT_WINDOW` overlay the right host for dragging?
