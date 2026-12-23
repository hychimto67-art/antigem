# PLAN — AntiGem Anime Web Studio (Branch: feat/anime-web-studio)

## Phase 0 — Repo Audit & Gate 1
- [x] Scan repo for UI framework and exact file paths (main UI, Browser/WebView, chat + image attachments, terminal/dev server, AI state).
- [x] Fill `NEON_BRIEF.md` with real paths (must stay under 70 lines).
- [x] Configure side-by-side APK (`applicationId` suffix `.anime`, app name `AntiGem Anime`, no `sharedUserId`, dynamic authorities/permissions).
- [x] Add `.github/workflows/build-anime-apk.yml` (debug build + artifact `AntiGem-Anime-Studio`).
- [x] Commit setup locally on `feat/anime-web-studio` (no push).
- [ ] STOP at Gate 1: Neon reviews `NEON_BRIEF.md` and answers the 3 architecture questions (< 30 lines).

## Phase 1 — Anime 2D Theme Engine & Local Vault
- [ ] Local vault: pick image/GIF/SFX/font from device; store in app-private vault (imported copies, no remote assets).
- [ ] Background image/GIF + Blur slider (cached static blurred bitmap), surface opacity + text scrim for readability.
- [ ] Auto color palette extraction from character image (Palette / Material Color Utilities) with contrast floor guard for code/terminal text.
- [ ] Separate font pickers: UI font + code font + font size scale.
- [ ] Save / load / switch theme presets as local JSON files.

## Phase 2 — 2-Second Icon/Name Studio, Chibi & Personalization
- [ ] Home-screen shortcut in 2 seconds via `ShortcutManagerCompat.requestPinShortcut` with free image + crop + free label.
- [ ] 2D Chibi at screen corner: drag & drop, quick toggle, local sprite swap by AI state (`IDLE/THINKING/CODING/SUCCESS/ERROR`).
- [ ] `SoundPool` cues for completion and error.
- [ ] Customizable toolbar and quick toggle buttons.

## Phase 3 — Mobile Web Dev Studio
- [ ] Split screen layouts (35/65, 50/50, 70/30) + floating WebView window.
- [ ] One-tap dev server bar (Start/Restart/Stop/change port).
- [ ] Bundled offline `eruda.min.js` + JS bridge collecting runtime/console errors with one-tap "Send Error to AI".
- [ ] Viewport presets Mobile/Tablet/Desktop + capture WebView screenshot directly into chat composer.
- [ ] Code-symbol extra key row on keyboard + Visual Diff Viewer.

## Phase 4 — Audit & Polish
- [ ] Measure RAM/FPS while GIF background + dev server + WebView run together.
- [ ] Run `impeccable` pass: spacing, contrast (>= 4.5:1), touch targets >= 44dp.
- [ ] Gate 2 final audit with Neon (targeted `git diff` only).
