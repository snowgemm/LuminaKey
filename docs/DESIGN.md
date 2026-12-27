# Look

Reference: `docs/ref/ui-sheet.png`. Top row: home, Giao diện, keyboard dark, keyboard light, tools. Below: the keyboard on all ten photos. Values: `docs/ref/ui.html`, grep the class. The owner rejected the flat grey version as boring and drawn/pattern backgrounds as ugly: photos carry the beauty, the interface stays precise on top of them.

## Themes
Photos `res/drawable-nodpi/nen_*.webp`, 1080x1440. Never draw, tint-shift or generate a background in code. Colour names are one plain word. In the app the order is Đen, Lục, Hồng, Xanh, Vàng, so the default card has neighbours on both sides.

| Colour | Photos (first is default) | Keys | Accent / on accent |
|---|---|---|---|
| Lục (app default) | a_luc | dark | FFC27A / 2A1A06 |
| Vàng | a_vang, e_vang | dark | F6B81A / 1B1603 |
| | d_vang | light | F6B81A / 1B1603 |
| Xanh | d_xanh, a_xanh | dark | A9CBFF / 0A1B33 |
| Hồng | b_hong | light | B93A6B / FFFFFF |
| Đen | c_den, b_den, d_den | dark | F2F4F5 / 101215 |
| Đỏ | none yet: leave the colour out until `nen_f_do.webp` exists | dark | E69F78 / 1F0E0C |

Themes are rows of data: adding a photo is one file plus one line. "Theo máy" and "Ảnh riêng" stay.

**Dark keys**: ink FFFFFF; key white 17% with a 1 px inner top line of white 14%; function key black 26%; round buttons white 16%. Photo scrim black, 16% at the top to 24% at the bottom; 34 to 40% for a_vang, e_vang, a_xanh.
**Light keys**: ink 2A1710; key white 66%; function key white 38%; round buttons white 55%; photo veil white 10%.
Crop: photo fills the width, vertical position 34%, so its subject sits behind the suggestions.
**User looks** (`KeyStyle`, `LookTokens.kt`): shape, fill, border, shadow, press effect and colours per part sit on top of a theme; an unset value means "as the theme". Letters, function keys, number row, strip and panels each have their own ink, so any key colour works on any background. "Tự giữ chữ dễ đọc" corrects the ink first, then makes a see-through key more solid.

**Readable text comes first.** Suggestions and the number row have no key behind them: sample the photo under each, using the 95th percentile and not the single brightest pixel (a thin moon must not blacken the picture), and raise only a soft vertical scrim behind those two rows until 4.5:1.

## Keyboard
Top corners 26. Keys radius 12, height 47, gaps 5.5 and 7, letters 21/500. Number row without key shapes, 17/500. Enter is a full pill, wider than a letter key. Suggestions between two 38 dp round buttons, separated by hairlines (when empty, the center shows pinned tools instead of filler suggestions). In landscape, the photo bed spans full width edge-to-edge while keys dodge the camera cutout and navigation bar per side. Pressed key: white +18% (light keys: ink 12%), fast visible peak with 140 ms release. No live blur: it costs frames on cheap phones and the photos are calm enough.

## App
The app wears the chosen theme: its photo is the header, its accent is the accent.
| | bg | tile | raised | ink | ink 2 |
|---|---|---|---|---|---|
| dark | 0C1312 | 19211F | 26302D | EEF3F0 | 9FB0AA |
| light | F3F5F4 | FFFFFF | E4E9E7 | 14201D | 55655F |

- **Bàn phím**: photo header 258 high fading into bg, title 34/700 on it, "Chạm để gõ thử" pill. Then controls you use right there: Telex/VNI switch, tall height slider, four tiles (Rung, Hàng số, Âm phím, Gõ lướt) that fill with accent when on. Then rows for the deeper groups. First-run steps replace the tiles until the keyboard is on.
- **Giao diện**: a horizontal pager of tall cards, one photo each, rendered with a GPU-cached `KeyboardSketch` for smooth 60/120fps swiping (the interactive live keyboard lives in "Chỉnh phím và chữ" and "Của bạn"); neighbours peek at both sides (dimmed 30% in the dark app, only smaller in the light one). The main button there takes the accent of the card being viewed. Under it the colour name, lazy round photo thumbnails, a button for "Ảnh riêng", then "Dùng giao diện này". "Của bạn" and "Cộng đồng" open from the top right button, along with "Chỉnh phím và chữ".
- **Chỉnh phím và chữ**: short bar (back, undo, redo, a menu with "Lưu thành giao diện mới" and "Đặt lại thẻ", "Dùng"), five tabs as one segmented control, content, then the real keyboard; sideways the keyboard moves to the right half. Choices that change a shape are chips with a drawing of that shape. A long tab splits in two with a second segmented control instead of growing. Changed rows carry an 8 dp accent dot.
- **Bottom bar**: floating pill, 60 high, the current tab shows icon and name, the others only the icon (with content descriptions). Lists keep 100 dp of free space at the end.
- **Settings pages**: large title, rows grouped in tiles of radius 24 without dividers between tiles; switches use accent.
- **Tools panel**: last copied item on top, then round-square buttons 58 with radius 22 and a label. Other panels use the same photo, tiles and buttons.
- Radii: 24 tile, 28 field, pill for buttons and switches. Font Be Vietnam Pro, line height 1.4. Edge 16 to 20. Icons `Icons.Outlined`.
- Motion: unified via `LuminaMotion` and `LocalReduceMotion` (snaps cleanly in Lite mode or when system animations are off). Top-level tabs use Fade-Through; sub-screens and editor tabs use directional Shared Axis X; IME panels, strip, overlays, and split gap animate cleanly; controls use no-overshoot calm springs and synchronized color transitions; the pager scales neighbours to 0.86; changing theme cross-fades the photo in 240 ms.
- Text on a photo always meets 4.5:1. Touch targets 48.
