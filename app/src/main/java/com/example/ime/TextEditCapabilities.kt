package com.example.ime

import androidx.compose.runtime.Immutable

/**
 * Trạng thái khả dụng thực tế của từng nút trong bảng Con trỏ (TextEditingPanel).
 * Nút nào dùng được mới hiện sáng và nhận chạm; nút không khả dụng sẽ mờ và vô hiệu để tránh lỗi.
 */
@Immutable
data class TextEditCapabilities(
    val hasText: Boolean = false,
    val hasSelection: Boolean = false,
    val isAllSelected: Boolean = false,
    val canMoveLeft: Boolean = false,
    val canMoveRight: Boolean = false,
    val canMoveUp: Boolean = false,
    val canMoveDown: Boolean = false,
    val canHome: Boolean = false,
    val canEnd: Boolean = false,
    val canCycleCase: Boolean = false,
    val canWrap: Boolean = false,
    val canBackspace: Boolean = false,
    val canPaste: Boolean = false,
    val canToggleSelect: Boolean = false
) {
    val canSelectAll: Boolean get() = hasText && !isAllSelected
    val canClearSelection: Boolean get() = hasSelection
    val showLeftNavigationControls: Boolean get() = hasText
    val canCopy: Boolean get() = hasSelection
    val canCut: Boolean get() = hasSelection

    companion object {
        /** Ngưỡng độ dài dòng có thể tự xuống dòng hiển thị trên màn hình điện thoại. */
        private const val SOFT_WRAP_HINT_CHARS = 24

        /**
         * Tính toán trạng thái khả dụng cho từng nút Con trỏ từ ngữ cảnh xung quanh con trỏ,
         * vùng bôi đen thật, bảng nhớ và Chế độ thi an toàn.
         */
        fun compute(
            beforeCursor: String,
            afterCursor: String,
            selectedText: String,
            hasEditorSelection: Boolean,
            manualSelectMode: Boolean,
            hasClipboardText: Boolean,
            examSafeMode: Boolean = false,
            isIndeterminateRawEditor: Boolean = false
        ): TextEditCapabilities {
            val effectiveHasSelection = hasEditorSelection || selectedText.isNotEmpty()
            val hasBefore = beforeCursor.isNotEmpty()
            val hasAfter = afterCursor.isNotEmpty()
            val pasteAllowed = hasClipboardText && !examSafeMode

            // Một số trình soạn thảo thô (TYPE_NULL như terminal/SSH) không trả về văn bản xung quanh.
            // Khi đó vẫn giữ phím điều hướng/xóa hoạt động để không khóa cứng người dùng.
            if (isIndeterminateRawEditor && !hasBefore && !hasAfter && !effectiveHasSelection) {
                return TextEditCapabilities(
                    hasText = true,
                    hasSelection = false,
                    isAllSelected = false,
                    canMoveLeft = true,
                    canMoveRight = true,
                    canMoveUp = true,
                    canMoveDown = true,
                    canHome = true,
                    canEnd = true,
                    canCycleCase = false,
                    canWrap = false,
                    canBackspace = true,
                    canPaste = pasteAllowed,
                    canToggleSelect = true
                )
            }

            val hasText = hasBefore || hasAfter || effectiveHasSelection
            val isAllSelected = effectiveHasSelection && !hasBefore && !hasAfter

            val lineBefore = beforeCursor.substringAfterLast('\n')
            val lineAfter = afterCursor.substringBefore('\n')
            val wordBefore = beforeCursor.takeLastWhile { !it.isWhitespace() }

            val canMoveLeft = hasBefore || effectiveHasSelection
            val canMoveRight = hasAfter || effectiveHasSelection
            val canMoveUp = beforeCursor.contains('\n') || lineBefore.length >= SOFT_WRAP_HINT_CHARS
            val canMoveDown = afterCursor.contains('\n') || lineAfter.length >= SOFT_WRAP_HINT_CHARS
            val canHome = lineBefore.isNotEmpty() || (effectiveHasSelection && !isAllSelected)
            val canEnd = lineAfter.isNotEmpty() || (effectiveHasSelection && !isAllSelected)
            val canCycleCase = effectiveHasSelection || wordBefore.any { it.isLetter() }
            val canWrap = effectiveHasSelection
            val canBackspace = effectiveHasSelection || hasBefore
            val canToggleSelect = hasText || manualSelectMode

            return TextEditCapabilities(
                hasText = hasText,
                hasSelection = effectiveHasSelection,
                isAllSelected = isAllSelected,
                canMoveLeft = canMoveLeft,
                canMoveRight = canMoveRight,
                canMoveUp = canMoveUp,
                canMoveDown = canMoveDown,
                canHome = canHome,
                canEnd = canEnd,
                canCycleCase = canCycleCase,
                canWrap = canWrap,
                canBackspace = canBackspace,
                canPaste = pasteAllowed,
                canToggleSelect = canToggleSelect
            )
        }
    }
}
