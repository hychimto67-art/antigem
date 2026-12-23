# PLAN — AntiGem Anime Web Studio (Branch: feat/anime-web-studio)

## Phase 0 — Repo Audit & Gate 1
- [x] Scan repo for UI framework and exact file paths (main UI, Browser/WebView, chat + image attachments, terminal/dev server, AI state).
- [x] Fill `NEON_BRIEF.md` with real paths (must stay under 70 lines).
- [x] Configure side-by-side APK (`applicationId = com.anigem`, 10 bytes, no debug suffix, app name `AntiGem Anime`, no `sharedUserId`, dynamic authorities/permissions).
- [x] Add `.github/workflows/build-anime-apk.yml` (debug build + artifact `AntiGem-Anime-Studio`).
- [x] Commit setup locally on `feat/anime-web-studio` (no push).
- [x] Gate 1: Neon reviewed `NEON_BRIEF.md` and approved the architecture.

### Gate 1 decisions (locked with reviewer)
- **applicationId**: `com.anigem` for debug + release (10 bytes = `com.termux`, no suffix). Every new
  FileProvider authority, custom permission, internal intent action and `ShortcutManagerCompat` usage
  MUST use `${applicationId}` / `BuildConfig.APPLICATION_ID` (never hardcode `ai.antigem` or `com.termux`).
- **Theme**: add `AnimeThemeEngine` wrapper (local vault JSON presets, palette extraction with contrast
  floor >= 4.5:1) and map down into `ThemeManager`/`ThemeColors` so `ThemeTerminal`/old UI stays intact.
  Extend `ChatWallpaper` in place for GIF + cached static blurred bitmap + scrim + `isPaused` (pause when
  keyboard/WebView is active). Mark tokens `@Immutable`, expose via `LocalAnimeTheme` in `AppTheme`;
  load JSON/images/GIF off main thread (`Dispatchers.IO`) through `StateFlow`.
- **Split WebView**: reuse `BrowserSessionManager` (`ensureWebViewAttached` + offline `ErudaHelper`) with a
  dedicated studio session key instead of a new `StudioWebView`. Host inside `MainScreen` (no new Activity).
  Use `movableContentOf`; detach old parent before reattaching the WebView.
- **Chibi**: standalone `ChibiStateCoordinator` (StateFlows from `ChatViewModel` `isStreaming` /
  `isCurrentChatActivelyRunning`, `AgentKind`, `AgentChatBackend` success/error -> `IDLE/THINKING/CODING/
  SUCCESS/ERROR`). No `SYSTEM_ALERT_WINDOW`; in-app Compose overlay in outermost `Box` of `MainScreen`,
  drag via `pointerInput`, avoid keyboard via `WindowInsets.ime`, pause GIF on typing/WebView.
- **Phase 1 scope**: `AnimeThemeEngine` + local vault JSON + contrast floor + `LocalAnimeTheme` in
  `Theme.kt` + extended `ChatWallpaper` (GIF/blur cache/scrim/auto-pause) + Settings Anime Studio UI
  (pick image/GIF/font/SFX, import preset). Every new string in `app/src/main/assets/i18n/en.json`,
  every Settings row wrapped in `searchableSetting(SettingsSection.X, L...)`, touch targets >= 44dp.
  Green Debug APK before Phase 2.

## Phase 1 — Anime 2D Theme Engine & Local Vault
- [x] Local vault: pick image/GIF/SFX/font from device; store in app-private vault (imported copies, no remote assets).
- [x] Background image/GIF + Blur slider (cached static blurred bitmap), surface opacity + text scrim for readability.
- [x] Auto color palette extraction from character image (Bitmap sampling + WCAG contrast guard >= 4.5:1 for code/terminal text) mapped into `ThemeManager` custom theme.
- [x] Separate font pickers: UI font + code font + font size scale (`LocalAnimeCodeFont` in CodeBlock).
- [x] Save / load / switch/import/delete theme presets as local JSON files.
- [x] `@Immutable` tokens + `LocalAnimeTheme` provided in `GeminiTheme`; all vault/palette/decode IO on `Dispatchers.IO`, state via `StateFlow`.
- [x] `ChatWallpaper` extended in place: GIF (Movie animated layer), cached blurred copy, scrim, surface opacity, `isPaused` auto-paused by IME / WebView.

## Cross-phase UX (requested 2026-12-23)
- [x] Scroll-to-dismiss IME on Chat and Team Chat lists: `rememberDismissImeOnScroll()` uses `nestedScroll` + `NestedScrollSource.UserInput` only, 10dp threshold, once per gesture, checks `WindowInsets.ime.getBottom() > 0`, calls keyboard hide + clearFocus, returns Offset.Zero (never consumes).

## Phase 2 — 2-Second Icon/Name Studio, Chibi & Personalization
- [x] Home-screen shortcut in 2 seconds via `ShortcutManagerCompat.requestPinShortcut` with free image + crop (round / rounded square) + free label (`ui/anime/AnimeShortcutStudio.kt`, card in Anime Studio settings).
- [x] 2D Chibi at screen corner: drag & drop, quick toggle, local Compose-drawn poses by AI state (`IDLE/THINKING/CODING/SUCCESS/ERROR`) via standalone `ChibiStateCoordinator`; in-app overlay in `MainActivity` root Box (no `SYSTEM_ALERT_WINDOW`), `WindowInsets.ime` avoidance, pauses animation on IME/WebView.
- [x] `SoundPool` cues for completion and error (`ui/anime/AnimeSfx.kt`, local imported WAV/OGG or generated local chime, mute switch).
- [x] Customizable quick toggle buttons (chibi quick actions configurable in Anime Studio: Studio / WebDevStudio / Hide).

## Phase 3 — Mobile Web Dev Studio
- [x] Split screen layouts (35/65, 50/50, 70/30) + draggable floating mini-preview; same WebView moved via `movableContentOf` (old parent detached before attach), hosted in `MainActivity` root Box (no new Activity).
- [x] One-tap dev server bar (Start/Restart/Stop, auto next free 127.0.0.1 port, editable port + folder) — `StudioDevServer` local static server.
- [x] Bundled offline `eruda.js` toggle + JS bridge collecting `window.onerror` / `unhandledrejection` / `console.error` with one-tap "Send Error to AI".
- [x] Viewport presets Mobile 390px / Tablet 768px / Desktop 1280px + UA; capture WebView screenshot attached straight into chat composer.
- [x] Code-symbol extra key row above the keyboard + Visual Diff Viewer (baseline snapshot at server start, `UnifiedDiffViewer`).

## Phase 4 — Audit & Polish
- [x] Static RAM/FPS audit: single `Movie` cache for GIF (no per-frame Bitmap), cached small blurred `ImageBitmap` only while blur > 0, one shared `BrowserSessionManager` WebView for the studio, error list ring-buffer capped at 40, GIF frame loop stopped on IME/WebView, no new main-thread IO (vault copy/palette/decode/server/baseline on `Dispatchers.IO`/`Default`).
- [ ] On-device RAM/FPS measurement with GIF + dev server + WebView together (needs a real device; AGENTS.md forbids starting an emulator unless asked).
- [x] `impeccable` + `DESIGN.md` polish pass: cel 1px accent outline at 28% alpha, 12–14dp radii, frosted `surfaceGlass`, contrast >= 4.5:1 on code/terminal (7:1 target), 48dp touch targets, 8dp spacing between adjacent targets, no purple/pink stock gradients.
- [ ] Gate 2 final audit with Neon (targeted `git diff` only).
