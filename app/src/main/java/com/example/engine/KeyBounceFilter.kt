package com.example.engine

/** Bỏ lần chạm nảy: cùng một phím xuống lại trong vòng 40 ms. Bấm đôi thật (từ 60 ms) vẫn qua để gõ aa, ee, dd, oo. */
class KeyBounceFilter {
    private var lastKey: Any? = null
    private var lastDownMs = 0L

    fun accept(key: Any, downMs: Long): Boolean {
        val bounced = key == lastKey && downMs - lastDownMs in 0L until WINDOW_MS
        lastKey = key
        lastDownMs = downMs
        return !bounced
    }

    fun reset() {
        lastKey = null
        lastDownMs = 0L
    }

    private companion object {
        const val WINDOW_MS = 40L
    }
}
