# AntiGem Anime — Agent Rules (90/10)

## Rule 90/10
- **DeepSeek 1214 Flash (Primary Builder, 90%)**: scans repo, plans, codes, debugs, runs Browser MCP checks, polishes UI.
- **Antigravity Neon (Sniper Architect & Reviewer, 10%)**: read-only. Must NOT scan the whole repo. Reads ONLY
  `NEON_BRIEF.md` or the targeted `git diff` at:
  1. Gate 1 — architecture approval.
  2. Stuck bug — after DeepSeek fails 3 fix rounds.
  3. Gate 2 — final audit.
- Before calling Neon, DeepSeek compresses context into `NEON_BRIEF.md` (hard limit: 70 lines).
- Neon answers in under 30 lines. DeepSeek owns all edits.

## UI Standards (non-negotiable)
- 100% local assets (user-picked images/GIF/SFX/fonts); no generative AI assets or remote CDNs.
- 60fps target; background GIF/animations auto-pause while keyboard or WebView is active.
- Code/terminal text contrast >= 4.5:1.
- No generic AI-looking UI (no default purple/pink gradients, no template card grids); follow `DESIGN.md`.
- Touch targets >= 44dp; primary controls in the lower thumb zone.

## Workflow & Repo Hooks
- Plan lives in `PLAN.md`; design tokens in `DESIGN.md`; team config in `.antigem-team.md`.
- Every new Settings row must be tagged with `searchableSetting`/`SearchableSetting` (see `ui/settings/search/`).
- User-visible strings live in `app/src/main/assets/i18n/en.json` (compiled into `L.*`); never hardcode UI text.
- No emulator unless the user explicitly asks. Do not change `namespace` or source package names.
