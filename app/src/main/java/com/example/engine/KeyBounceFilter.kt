package com.example.engine

/** Bỏ lần chạm nảy tự thích ứng theo nhịp gõ (32–44 ms): gõ 2 ngón nhanh mượt mà, gõ đúp aa/ee/dd/oo luôn qua. */
class KeyBounceFilter {
    private var lastKey: Any? = null
    private var lastDownMs = 0L
    private var emaIntervalMs = 130f

    fun accept(key: Any, downMs: Long): Boolean {
        val delta = downMs - lastDownMs
        if (lastDownMs > 0L && delta in 45L..450L) {
            emaIntervalMs = emaIntervalMs * 0.82f + delta * 0.18f
        }
        val dynamicWindowMs = when {
            emaIntervalMs < 95f -> MIN_WINDOW_MS
            emaIntervalMs > 180f -> MAX_WINDOW_MS
            else -> DEFAULT_WINDOW_MS
        }
        val bounced = key == lastKey && delta in 0L until dynamicWindowMs
        lastKey = key
        lastDownMs = downMs
        return !bounced
    }

    fun reset() {
        lastKey = null
        lastDownMs = 0L
        emaIntervalMs = 130f
    }

    private companion object {
        const val MIN_WINDOW_MS = 32L
        const val DEFAULT_WINDOW_MS = 40L
        const val MAX_WINDOW_MS = 44L
    }
}
