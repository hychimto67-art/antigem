# DESIGN — 2D Anime Cel-HUD

## Visual Direction
- 2D anime cel-shaded HUD feel: crisp 1px accent outline at 28% alpha, corner radius 10–14px.
- Frosted glass surfaces: tint 6–10% of accent/surface over blur + dark/light scrim for readable content.
- Forbidden: default purple/pink AI gradient look, generic centered hero cards, neon glow spam, stock gradients.
- Character art, GIFs and icons come from the user's local vault only.

## Design Tokens
| Token | Purpose |
|---|---|
| `token-accent-primary` | Main cel outline, active states, primary actions |
| `token-accent-soft` | 28% accent for 1px borders / focus rings |
| `token-surface-glass` | Blurred panel surface (tint 6–10% + scrim) |
| `token-code-bg` | Code editor / terminal background (text contrast >= 4.5:1) |
| `token-state-ok` | Success / idle-complete state |
| `token-state-warn` | Warning / pending state |
| `token-state-err` | Error / failed state |

## Layout Rules
- Primary actions and quick toggles sit in the lower thumb zone (bottom 35% of screen).
- Touch targets >= 44dp; minimum 8dp spacing between adjacent targets.
- Split layouts: 35/65, 50/50, 70/30; floating WebView must not cover the active keyboard row or send button.
- Chibi overlay stays in a corner, draggable and dismissible, never blocks chat input.
- Background GIF pauses automatically when keyboard or WebView is focused; 60fps target.
