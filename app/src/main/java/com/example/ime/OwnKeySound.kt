package com.example.ime

import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File

/** Phát tệp tiếng ngắn của người dùng. Mọi hàm chạy trên luồng riêng của [KeyFeedback]. */
internal class OwnKeySound {
    private var pool: SoundPool? = null
    private var path = ""
    private var sound = 0

    @Volatile private var ready = false

    /** false khi chưa có tệp, tệp đã mất hoặc chưa nạp xong: nơi gọi phát tiếng thường thay vào. */
    fun play(wanted: String, volume: Float): Boolean {
        if (wanted.isBlank()) return false
        if (wanted != path) load(wanted)
        return ready && (pool?.play(sound, volume, volume, 1, 0, 1f) ?: 0) != 0
    }

    private fun load(wanted: String) {
        release()
        path = wanted
        if (!File(wanted).exists()) return
        pool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
            .also { p ->
                p.setOnLoadCompleteListener { _, _, status -> ready = status == 0 }
                sound = p.load(wanted, 1)
            }
    }

    fun release() {
        ready = false
        pool?.release()
        pool = null
        path = ""
    }
}
