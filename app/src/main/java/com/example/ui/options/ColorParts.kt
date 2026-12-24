package com.example.ui.options

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.data.LookPrefs
import com.example.data.ThemeMode
import com.example.ui.KeyboardLook
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.toHex

/** Một phần của bàn phím có thể tô màu riêng. */
internal enum class ColorPart(val label: String, val seen: (LuminaTokens) -> Color, private val hex: (LookPrefs) -> String) {
    BED("Nền bàn phím", { it.bed }, { "" }),
    KEY("Nền phím chữ", { it.key.compositeOver(it.bed) }, { it.keyHex }),
    FN("Nền phím chức năng", { it.fnKey.compositeOver(it.bed) }, { it.fnHex }),
    ENTER("Phím Enter", { it.accent }, { it.enterHex }),
    INK("Màu chữ", { it.ink }, { it.inkHex }),
    ON_ENTER("Biểu tượng trên Enter", { it.onAccent }, { it.onEnterHex }),
    HINT("Ký hiệu nhỏ", { it.hint.copy(alpha = 1f) }, { it.hintHex }),
    STRIP("Thanh gợi ý", { if (it.strip.alpha == 0f) it.bed else it.strip }, { it.stripHex }),
    TRAIL("Vệt gõ lướt", { it.trail }, { it.trailHex }),
    BORDER("Viền phím", { it.style.border.copy(alpha = 1f) }, { it.borderHex });

    fun isOwn(look: KeyboardLook): Boolean = if (this == BED) look.choice == ThemeChoice.Custom else hex(look.p.look).isNotBlank()

    fun paint(look: KeyboardLook, from: LuminaTokens, color: Color): KeyboardLook {
        val value = color.copy(alpha = 1f).toHex()
        val own = ThemeMode.fromRaw(look.s.themeMode) == ThemeMode.CUSTOM && look.choice == ThemeChoice.Custom
        return when (this) {
            BED -> look.withBed(from, color)
            // Màu phẳng tự chọn đã có chỗ lưu riêng cho ba màu này, dùng lại để chia sẻ giao diện vẫn đúng màu.
            KEY -> if (own) look.withLegacyColors(key = value).withLook { copy(keyHex = "") } else look.withLook { copy(keyHex = value) }
            ENTER -> if (own) look.withLegacyColors(accent = value).withLook { copy(enterHex = "", onEnterHex = "") } else look.withLook { copy(enterHex = value) }
            INK -> if (own) look.withLegacyColors(ink = value).withLook { copy(inkHex = "") } else look.withLook { copy(inkHex = value) }
            FN -> look.withLook { copy(fnHex = value) }
            ON_ENTER -> look.withLook { copy(onEnterHex = value) }
            HINT -> look.withLook { copy(hintHex = value) }
            STRIP -> look.withLook { copy(stripHex = value) }
            TRAIL -> look.withLook { copy(trailHex = value) }
            BORDER -> look.withLook { copy(borderHex = value) }
        }
    }

    fun clear(look: KeyboardLook): KeyboardLook = when (this) {
        BED, KEY -> look.withLook { copy(keyHex = "") }
        FN -> look.withLook { copy(fnHex = "") }
        ENTER -> look.withLook { copy(enterHex = "") }
        INK -> look.withLook { copy(inkHex = "") }
        ON_ENTER -> look.withLook { copy(onEnterHex = "") }
        HINT -> look.withLook { copy(hintHex = "") }
        STRIP -> look.withLook { copy(stripHex = "") }
        TRAIL -> look.withLook { copy(trailHex = "") }
        BORDER -> look.withLook { copy(borderHex = "") }
    }
}
