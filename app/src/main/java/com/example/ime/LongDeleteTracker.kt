package com.example.ime

/**
 * Theo dõi chuỗi thao tác xóa liên tiếp để chỉ hiện nút Hoàn tác / Làm lại nhanh trên thanh trên
 * khi người dùng vừa xóa một đoạn dài (>= 10 ký tự hoặc >= 2 từ), tránh làm rối thanh công cụ
 * mỗi khi bấm xóa lẻ 1 vài ký tự.
 */
class LongDeleteTracker(
    private val minCharsThreshold: Int = DEFAULT_MIN_CHARS,
    private val minWordsThreshold: Int = DEFAULT_MIN_WORDS
) {
    private var deletedCharsStreak: Int = 0
    private var deletedWordsStreak: Int = 0
    private var unlockedByLongDelete: Boolean = false

    val isUnlocked: Boolean
        get() = unlockedByLongDelete

    /** Ghi nhận một lần xóa (xóa bôi đen, cắt, vuốt xóa nhiều từ, hoặc giữ phím xóa). */
    fun recordDelete(deletedChars: Int, deletedWords: Int = 0): Boolean {
        if (deletedChars <= 0 && deletedWords <= 0) return unlockedByLongDelete
        deletedCharsStreak += deletedChars.coerceAtLeast(0)
        deletedWordsStreak += deletedWords.coerceAtLeast(0)
        if (deletedCharsStreak >= minCharsThreshold || deletedWordsStreak >= minWordsThreshold) {
            unlockedByLongDelete = true
        }
        return unlockedByLongDelete
    }

    /** Ghi nhận chuỗi vừa bị xóa và tự đếm số ký tự / số từ. */
    fun recordDeletedText(deletedText: String): Boolean {
        if (deletedText.isEmpty()) return unlockedByLongDelete
        val words = countWords(deletedText)
        return recordDelete(deletedChars = deletedText.length, deletedWords = words)
    }

    /** Giữ nút Làm lại hiện ngay sau khi người dùng bấm Hoàn tác. */
    fun onUndoInvoked() {
        if (unlockedByLongDelete) {
            deletedCharsStreak = 0
            deletedWordsStreak = 0
        }
    }

    /** Giữ thanh Hoàn tác / Làm lại sẵn sàng ngay sau khi bấm Làm lại. */
    fun onRedoInvoked() {
        if (unlockedByLongDelete) {
            deletedCharsStreak = 0
            deletedWordsStreak = 0
        }
    }

    /** Ẩn ngay khi người dùng bắt đầu gõ ký tự mới, bấm phím cách, dán hoặc đổi ô nhập liệu. */
    fun reset() {
        deletedCharsStreak = 0
        deletedWordsStreak = 0
        unlockedByLongDelete = false
    }

    fun shouldShowQuickUndoRedo(
        canUndo: Boolean,
        canRedo: Boolean,
        hasDeletedWordUndo: Boolean = false
    ): Boolean = unlockedByLongDelete && (canUndo || canRedo || hasDeletedWordUndo)

    companion object {
        const val DEFAULT_MIN_CHARS: Int = 10
        const val DEFAULT_MIN_WORDS: Int = 2

        internal fun countWords(text: String): Int {
            var count = 0
            var inWord = false
            for (i in 0 until text.length) {
                val isSpace = text[i].isWhitespace()
                if (!isSpace && !inWord) {
                    count++
                    inWord = true
                } else if (isSpace) {
                    inWord = false
                }
            }
            return count
        }
    }
}
