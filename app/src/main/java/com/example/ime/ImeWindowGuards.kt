package com.example.ime

import com.example.viewmodel.KeyboardPanelMode

/**
 * Các quy tắc bảo vệ vòng đời IME thuần Kotlin (có thể kiểm thử đơn vị độc lập):
 * - Thu hồi vùng chặn vuốt / cửa sổ nổi khi ẩn bàn phím để không chặn xoay và video toàn màn hình.
 * - Chặn nuốt nút Back khi bàn phím đã ẩn.
 * - Chống rò rỉ chip Tự động điền (Inline Autofill) giữa các ô nhập.
 * - Chặn tọa độ chọn âm từ WebView/game và đóng bảng tạm (Camera/Công cụ/Dịch...) khi ẩn phím.
 * - Khóa chiều cao ổn định 0dp nhảy giữa QWERTY và mọi bảng toàn phần.
 */
object ImeWindowGuards {

    fun shouldConsumeBackKey(
        isInputViewShown: Boolean,
        isWindowVisible: Boolean,
        panelMode: KeyboardPanelMode
    ): Boolean = isInputViewShown && isWindowVisible && panelMode != KeyboardPanelMode.NONE

    fun shouldClearGestureExclusion(
        isWindowVisible: Boolean,
        isPreviewBed: Boolean
    ): Boolean = !isWindowVisible || isPreviewBed

    fun shouldApplyInlineAutofill(
        requestGeneration: Long,
        currentGeneration: Long
    ): Boolean = requestGeneration == currentGeneration

    fun isSelectionValid(selStart: Int, selEnd: Int): Boolean =
        selStart >= 0 && selEnd >= 0

    fun shouldResetPanelOnFinishInputView(panelMode: KeyboardPanelMode): Boolean =
        panelMode != KeyboardPanelMode.NONE

    fun shouldHandleClipboardCallback(
        isInputViewShown: Boolean,
        isWindowVisible: Boolean,
        clipboardHistoryEnabled: Boolean,
        isPrivacyActive: Boolean
    ): Boolean = isInputViewShown && isWindowVisible && clipboardHistoryEnabled && !isPrivacyActive

    fun computeStableFullPanelHeightDp(
        keepStrip: Boolean,
        stripHeightDp: Float,
        measuredGridHeightDp: Float
    ): Float = if (keepStrip) measuredGridHeightDp else stripHeightDp + measuredGridHeightDp
}
