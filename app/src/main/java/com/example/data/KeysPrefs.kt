package com.example.data

import androidx.compose.runtime.Immutable

/** Các phím có thể nằm ở hàng cuối. [fixed] là phím luôn phải có để còn gõ được. */
enum class BottomKey(val label: String, val fixed: Boolean = false) {
    SYMBOLS("Phím 123", fixed = true),
    EMOJI("Emoji"),
    GLOBE("Quả cầu đổi ngôn ngữ"),
    COMMA("Dấu phẩy"),
    SPACE("Phím cách", fixed = true),
    PERIOD("Dấu chấm"),
    ENTER("Enter", fixed = true),
    MIC("Giọng nói"),
    CLIPBOARD("Bảng nhớ"),
    LEFT("Con trỏ sang trái"),
    RIGHT("Con trỏ sang phải");

    companion object {
        /** Nhiều hơn mức này thì phím cách quá ngắn để bấm. */
        const val MAX_OPTIONAL = 5

        /** Danh sách đã lưu, bỏ mã lạ và mã trùng, luôn đủ các phím bắt buộc. Rỗng nếu chưa chỉnh. */
        fun parse(raw: String): List<BottomKey> {
            if (raw.isBlank()) return emptyList()
            val known = raw.split(',').mapNotNull { name -> entries.firstOrNull { it.name == name.trim() } }.distinct()
            var optional = 0
            val kept = known.filter { it.fixed || optional++ < MAX_OPTIONAL }
            return kept + entries.filter { it.fixed && it !in kept }
        }
    }
}

enum class SymbolsStart(val label: String) {
    NUMBERS("Số và ký hiệu"), MORE("Ký hiệu khác"), NUMPAD("Bàn số");

    companion object {
        fun fromRaw(raw: String?): SymbolsStart = entries.firstOrNull { it.name == raw } ?: NUMBERS
    }
}

enum class LandscapeNumberRow(val label: String) {
    AUTO("Khi đủ chỗ"), ON("Luôn hiện"), OFF("Ẩn");

    companion object {
        fun fromRaw(raw: String?): LandscapeNumberRow = entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

enum class DayNightMode(val label: String) {
    OFF("Tắt"), SYSTEM("Theo sáng tối của máy"), HOURS("Theo giờ");

    companion object {
        fun fromRaw(raw: String?): DayNightMode = entries.firstOrNull { it.name == raw } ?: OFF
    }
}

/** Cách phím hoạt động, thêm từ bản 2.1. Mặc định giữ đúng cách bàn phím vẫn chạy trước đó. */
@Immutable
data class KeysPrefs(
    /** Rỗng: theo hai công tắc cũ "ẩn phẩy và chấm" và "phím quả cầu". */
    val bottomRow: String = "",
    val symbolsStart: String = SymbolsStart.NUMBERS.name,
    val landscapeNumberRow: String = LandscapeNumberRow.AUTO.name,
    /** [LookPrefs.AUTO] là bằng chiều cao lúc cầm dọc. */
    val landscapeHeight: Float = LookPrefs.AUTO,
    val palmMarginDp: Int = 0,
    val deleteSpeed: Float = 1f,
    val wordDeleteStartMs: Int = 1150,
    val programmerRowAlways: Boolean = false,
    val suggestionCount: Int = 3,
    val stripHeightDp: Int = 54,
    val clipboardMaxItems: Int = 60,
    val toolOrder: String = "",
    val hiddenTools: String = "",
    val soundPath: String = "",
    val soundName: String = "",
    /** [LookPrefs.AUTO] và [SAME] là rung như phím chữ. */
    val spaceVibration: Float = LookPrefs.AUTO,
    val spaceVibrationMs: Int = SAME,
    val deleteVibration: Float = LookPrefs.AUTO,
    val deleteVibrationMs: Int = SAME,
    val dayNightMode: String = DayNightMode.OFF.name,
    val dayLookId: String = "",
    val nightLookId: String = "",
    val nightStartMinute: Int = 19 * 60,
    val nightEndMinute: Int = 6 * 60
) {
    companion object {
        const val SAME = -1
        internal const val SOUND_PATH_KEY = "keys_sound_path"
        internal const val CLIPBOARD_MAX_KEY = "keys_clipboard_max"

        internal val SPECS: List<PrefSpec<KeysPrefs>> = listOf(
            textPref("keys_bottom_row", { it.bottomRow }, { copy(bottomRow = it) }),
            textPref("keys_symbols_start", { it.symbolsStart }, { copy(symbolsStart = it) }),
            textPref("keys_landscape_number_row", { it.landscapeNumberRow }, { copy(landscapeNumberRow = it) }),
            floatPref("keys_landscape_height", 0.7f..1f, { it.landscapeHeight }, { copy(landscapeHeight = it) }, LookPrefs.AUTO),
            intPref("keys_palm_margin_dp", 0..24, { it.palmMarginDp }, { copy(palmMarginDp = it) }),
            floatPref("keys_delete_speed", 0.5f..2.5f, { it.deleteSpeed }, { copy(deleteSpeed = it) }),
            intPref("keys_word_delete_start_ms", 500..4000, { it.wordDeleteStartMs }, { copy(wordDeleteStartMs = it) }),
            flagPref("keys_programmer_row_always", { it.programmerRowAlways }, { copy(programmerRowAlways = it) }),
            intPref("keys_suggestion_count", 3..5, { it.suggestionCount }, { copy(suggestionCount = it) }),
            intPref("keys_strip_height_dp", 44..66, { it.stripHeightDp }, { copy(stripHeightDp = it) }),
            intPref(CLIPBOARD_MAX_KEY, 10..200, { it.clipboardMaxItems }, { copy(clipboardMaxItems = it) }),
            textPref("keys_tool_order", { it.toolOrder }, { copy(toolOrder = it) }),
            textPref("keys_hidden_tools", { it.hiddenTools }, { copy(hiddenTools = it) }),
            textPref(SOUND_PATH_KEY, { it.soundPath }, { copy(soundPath = it) }),
            textPref("keys_sound_name", { it.soundName }, { copy(soundName = it) }),
            floatPref("keys_space_vibration", 0.1f..1f, { it.spaceVibration }, { copy(spaceVibration = it) }, LookPrefs.AUTO),
            intPref("keys_space_vibration_ms", 5..60, { it.spaceVibrationMs }, { copy(spaceVibrationMs = it) }, SAME),
            floatPref("keys_delete_vibration", 0.1f..1f, { it.deleteVibration }, { copy(deleteVibration = it) }, LookPrefs.AUTO),
            intPref("keys_delete_vibration_ms", 5..60, { it.deleteVibrationMs }, { copy(deleteVibrationMs = it) }, SAME),
            textPref("keys_day_night_mode", { it.dayNightMode }, { copy(dayNightMode = it) }),
            textPref("keys_day_look_id", { it.dayLookId }, { copy(dayLookId = it) }),
            textPref("keys_night_look_id", { it.nightLookId }, { copy(nightLookId = it) }),
            intPref("keys_night_start_minute", 0..1439, { it.nightStartMinute }, { copy(nightStartMinute = it) }),
            intPref("keys_night_end_minute", 0..1439, { it.nightEndMinute }, { copy(nightEndMinute = it) })
        )
    }
}

/** Danh sách mã cách nhau bởi dấu phẩy thành công cụ, bỏ mã lạ. */
internal fun parseTools(raw: String): List<GboardToolId> =
    raw.split(',').mapNotNull { name -> GboardToolId.entries.firstOrNull { it.name == name.trim() } }.distinct()

/** Thứ tự công cụ: theo người dùng, công cụ mới của app nằm cuối. */
fun GboardFeaturePrefs.orderedTools(): List<GboardToolId> = (parseTools(keys.toolOrder) + DEFAULT_TOOL_ORDER).distinct()

/** Cài đặt luôn hiện để còn đường quay lại chỉnh. */
fun GboardFeaturePrefs.isToolHidden(tool: GboardToolId): Boolean = tool != GboardToolId.SETTINGS && tool in parseTools(keys.hiddenTools)

private val DEFAULT_TOOL_ORDER: List<GboardToolId> = listOf(
    GboardToolId.CLIPBOARD, GboardToolId.TRANSLATE, GboardToolId.AI_ASSIST, GboardToolId.OCR_SCAN,
    GboardToolId.HANDWRITING, GboardToolId.TEXT_EDIT, GboardToolId.ONE_HANDED, GboardToolId.SETTINGS
).let { first -> first + GboardToolId.entries.filter { it !in first } }

/** Các phím hàng cuối đang dùng, kể cả khi người dùng chưa từng sắp xếp. */
fun GboardFeaturePrefs.bottomKeys(): List<BottomKey> = BottomKey.parse(keys.bottomRow).ifEmpty {
    buildList {
        add(BottomKey.SYMBOLS)
        if (hideCommaPeriod) {
            // Khi ẩn dấu phẩy và dấu chấm, giữ phím Emoji rời để luôn mở nhanh bảng Biểu cảm.
            add(BottomKey.EMOJI)
        } else {
            // Gộp Emoji vào thao tác nhấn giữ phím dấu phẩy để tránh bấm nhầm và mở rộng phím cách.
            add(BottomKey.COMMA)
        }
        if (showGlobeKey) add(BottomKey.GLOBE)
        add(BottomKey.SPACE)
        if (!hideCommaPeriod) add(BottomKey.PERIOD)
        add(BottomKey.ENTER)
    }
}

/** Phím nào vừa chạm, để rung khác nhau. */
enum class KeyKind { LETTER, SPACE, DELETE }

fun GboardFeaturePrefs.vibrationFor(kind: KeyKind): Float {
    val own = when (kind) { KeyKind.LETTER -> LookPrefs.AUTO; KeyKind.SPACE -> keys.spaceVibration; KeyKind.DELETE -> keys.deleteVibration }
    return if (own >= 0f) own else vibrationStrength
}

fun GboardFeaturePrefs.vibrationMsFor(kind: KeyKind): Int {
    val own = when (kind) { KeyKind.LETTER -> KeysPrefs.SAME; KeyKind.SPACE -> keys.spaceVibrationMs; KeyKind.DELETE -> keys.deleteVibrationMs }
    return if (own >= 0) own else vibrationDurationMs
}
