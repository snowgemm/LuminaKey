# Look

Reference: `docs/ref/ui-sheet.png` (approved picture, 8 screens). Exact values: `docs/ref/ui.html`, grep the class you need.

**Idea: đèn vàng.** Lumina means light, so there is exactly one lit thing on screen: the key or button that does the main action. Everything else is quiet slate.

## Tokens
| | bed | key | fn key | ink | ink 2 | accent | on accent |
|---|---|---|---|---|---|---|---|
| Đèn vàng (light, default) | E3E7EA | FFFFFF | CBD2D7 | 17202A | 5A6671 | F6B81A | 1B1603 |
| Đèn vàng (dark, default) | 1A1F24 | 323A42 | 252C32 | EDF1F4 | 9AA6B0 | FFC53D | 1B1603 |
| Men lam | DDE5F1 | FFFFFF | C2CFE4 | 12234A | 4F6188 | 2450B2 | FFFFFF |
| Lá chuối | DEE8DD | FFFFFF | C3D3C1 | 15291A | 516A56 | 2F7A3F | FFFFFF |
| Gạch nung | EDE1DC | FFFFFF | DCC7BF | 33170F | 7B574C | B3422A | FFFFFF |
| Hoa sen | F2E1E8 | FFFFFF | E2C6D2 | 3A1526 | 80586A | B93A6B | FFFFFF |
| Than (pure black) | 000000 | 1D1F22 | 121416 | F2F4F5 | A0A7AD | F2F4F5 | 000000 |

Also: "Theo máy" (Material You colours mapped to the same roles) and "Ảnh riêng" (user photo, dark scrim until key text reaches 4.5:1). App: light bg F4F6F7, surface FFFFFF; dark bg 111518, surface 1C2227; hairline = ink at 10%.

- Accent only as a fill: Enter, the one main button, the selected tab, switches that are on. Never as text on a light background (yellow on white is unreadable), never twice in one view.
- Flat colours. No gradient, blur, glow, sheen, translucent key, coloured shadow or animated background.
- Key: radius 8, shadow 0/1/0 black 18%, no border. Buttons and inputs 12. Chips 10. Switch is a pill.
- Font Be Vietnam Pro: title 28/700, sub-screen title 22/700, row 16/500, body 15/400, secondary 13.5/400. Key letter 21/400, function key 15/500. Line height 1.4 or more, because of stacked diacritics.
- Spacing 4, 8, 12, 16, 20, 24, 32. Screen edge 20. Settings rows are plain rows, at least 64 high, without a card around them.
- Icons: `Icons.Outlined`, one weight, no tile behind them. No emoji as an icon.
- Key press: colour one step darker plus the popup, 40 ms in, 120 ms out. Panels swap with a 120 ms fade at the same height as the letters, so nothing jumps. Off when the system turns animations off.
- Touch targets 48 dp; each row fills the full width with no dead gap between keys (the gap belongs to the nearest key).
- Corner symbols on letter keys: off by default. Number row: on by default in portrait, off in landscape.

## Signature
On "Giao diện" the preview is the real keyboard, docked at the bottom at its real place and size. Touch a theme and the keyboard under your thumbs changes at once.
