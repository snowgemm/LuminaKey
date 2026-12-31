package com.example.ime

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyKind
import com.example.data.KeySoundProfile
import com.example.data.LuminaCrashGuard
import com.example.data.vibrationFor
import com.example.data.vibrationMsFor
import com.example.engine.HapticThrottleGuard
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.LockSupport
import kotlin.math.roundToInt

/**
 * 1-slot conflated latest-wins atomic mailbox for haptic/sound feedback.
 *
 * Unlike an unbounded thread-pool queue, rapid taps during a hardware/device stall overwrite
 * the single pending slot with zero heap allocation so delayed vibrations/clicks NEVER pile up
 * after the user stops typing.
 */
internal class ConflatedFeedbackMailbox(
    threadName: String = "key-feedback",
    private val onVibrate: (isLightTick: Boolean, durationMs: Long, strength: Float) -> Unit,
    private val onSound: (profileOrdinal: Int, volume: Float, customPath: String) -> Unit,
    private val onRefresh: () -> Unit,
    private val onStop: () -> Unit
) {
    private val vibrateSlot = AtomicLong(0L)
    private val soundSlot = AtomicLong(0L)
    private val refreshRequested = AtomicBoolean(false)
    private val stopped = AtomicBoolean(false)

    @Volatile
    private var customSoundPath: String = ""

    private val worker = Thread(::loop, threadName).apply {
        isDaemon = true
        start()
    }

    fun postVibrate(isLightTick: Boolean, durationMs: Long, strength: Float) {
        if (stopped.get()) return
        val durBits = durationMs.coerceIn(5L, 60L)
        val strengthBits = (strength.coerceIn(0.05f, 1.0f) * 255f).roundToInt().coerceIn(1, 255).toLong()
        val lightBit = if (isLightTick) 1L else 0L
        val packed = PRESENT_BIT or (strengthBits shl 9) or (durBits shl 1) or lightBit
        vibrateSlot.set(packed)
        LockSupport.unpark(worker)
    }

    fun postSound(profileOrdinal: Int, volume: Float, customPath: String) {
        if (stopped.get()) return
        if (customPath.isNotEmpty()) {
            customSoundPath = customPath
        }
        val volBits = (volume.coerceIn(0.05f, 1.0f) * 255f).roundToInt().coerceIn(1, 255).toLong()
        val profBits = (profileOrdinal and 0xF).toLong()
        val packed = SOUND_PRESENT_BIT or (volBits shl 4) or profBits
        soundSlot.set(packed)
        LockSupport.unpark(worker)
    }

    fun postRefresh() {
        if (stopped.get()) return
        refreshRequested.set(true)
        LockSupport.unpark(worker)
    }

    fun stop() {
        if (stopped.compareAndSet(false, true)) {
            LockSupport.unpark(worker)
        }
    }

    private fun loop() {
        while (true) {
            val didWork = drainOnce()
            if (stopped.get()) {
                runCatching(onStop)
                return
            }
            if (!didWork) {
                LockSupport.park()
            }
        }
    }

    private fun drainOnce(): Boolean {
        var worked = false
        if (refreshRequested.getAndSet(false)) {
            worked = true
            runCatching(onRefresh)
        }
        val vib = vibrateSlot.getAndSet(0L)
        if (vib != 0L) {
            worked = true
            val isLight = (vib and 1L) != 0L
            val durMs = (vib ushr 1) and 0xFFL
            val strength = ((vib ushr 9) and 0xFFL).toFloat() / 255f
            runCatching { onVibrate(isLight, durMs, strength) }
        }
        val snd = soundSlot.getAndSet(0L)
        if (snd != 0L) {
            worked = true
            val prof = (snd and 0xFL).toInt()
            val volume = ((snd ushr 4) and 0xFFL).toFloat() / 255f
            val path = customSoundPath
            runCatching { onSound(prof, volume, path) }
        }
        return worked
    }

    private companion object {
        const val PRESENT_BIT = 1L shl 17
        const val SOUND_PRESENT_BIT = 1L shl 12
    }
}

/**
 * Rung và tiếng phím. Cài đặt của máy chỉ đọc một lần rồi theo dõi thay đổi;
 * rung và phát tiếng chạy qua hộp thư 1 ô ghi đè (conflated latest-wins) trên luồng riêng
 * để không cấp phát bộ nhớ trên luồng chạm và không bao giờ tồn đọng rung trễ khi máy lag.
 */
internal class KeyFeedback(context: Context) {
    private val appContext: Context = context.applicationContext ?: context
    private val audioManager = runCatching {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()
    private val throttle = HapticThrottleGuard(minIntervalMs = 18L)
    private var toneGenerator: ToneGenerator? = null
    private var toneVolume: Int = -1
    private val ownSound = OwnKeySound()

    @Volatile private var ringerMode = AudioManager.RINGER_MODE_NORMAL
    @Volatile private var touchVibration = true
    @Volatile private var touchSounds = true
    private var observerRegistered = false
    private var receiverRegistered = false

    private val mailbox = ConflatedFeedbackMailbox(
        threadName = "key-feedback",
        onVibrate = ::performVibrate,
        onSound = ::performSound,
        onRefresh = ::performRefresh,
        onStop = ::performRelease
    )

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) = refresh()
        override fun onChange(selfChange: Boolean) = refresh()
    }
    private val ringerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = refresh()
    }

    @Suppress("DEPRECATION")
    fun start() {
        runCatching {
            for (name in listOf(Settings.System.HAPTIC_FEEDBACK_ENABLED, Settings.System.SOUND_EFFECTS_ENABLED)) {
                appContext.contentResolver.registerContentObserver(Settings.System.getUriFor(name), false, settingsObserver)
            }
            observerRegistered = true
        }.onFailure {
            LuminaCrashGuard.recordHandled(appContext, "KeyFeedback.observer", it)
        }
        val filter = IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION)
        receiverRegistered = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(ringerReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                appContext.registerReceiver(ringerReceiver, filter)
            }
            true
        }.onFailure {
            LuminaCrashGuard.recordHandled(appContext, "KeyFeedback.receiver", it)
        }.getOrDefault(false)
        refresh()
    }

    fun stop() {
        if (observerRegistered) {
            runCatching { appContext.contentResolver.unregisterContentObserver(settingsObserver) }
            observerRegistered = false
        }
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(ringerReceiver) }
            receiverRegistered = false
        }
        mailbox.stop()
    }

    private fun refresh() = mailbox.postRefresh()

    @Suppress("DEPRECATION")
    private fun performRefresh() {
        ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        touchVibration = systemSwitch(Settings.System.HAPTIC_FEEDBACK_ENABLED)
        touchSounds = systemSwitch(Settings.System.SOUND_EFFECTS_ENABLED)
    }

    private fun performRelease() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
        toneVolume = -1
        ownSound.release()
    }

    private fun systemSwitch(name: String) =
        runCatching { Settings.System.getInt(appContext.contentResolver, name, 1) != 0 }.getOrDefault(true)

    fun vibrate(enabled: Boolean, prefs: GboardFeaturePrefs, isLightTick: Boolean, kind: KeyKind = KeyKind.LETTER) {
        // Máy đã tắt rung khi chạm thì bàn phím cũng không rung.
        if (!touchVibration || !throttle.shouldVibrate(enabled, ringerMode)) return
        if (vibrator == null) return
        val strength = prefs.vibrationFor(kind).coerceIn(0.05f, 1.0f)
        val baseDur = prefs.vibrationMsFor(kind).coerceIn(5, 60).toLong()
        mailbox.postVibrate(isLightTick, baseDur, strength)
    }

    private fun performVibrate(isLightTick: Boolean, baseDur: Long, strength: Float) {
        val vib = vibrator ?: return
        val durationMs = if (isLightTick) 8L else baseDur
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isLightTick) {
            val ok = runCatching {
                vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            }.isSuccess
            if (ok) return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val amplitude = if (vib.hasAmplitudeControl()) {
                (strength * if (isLightTick) 130f else 235f).roundToInt().coerceIn(1, 255)
            } else {
                VibrationEffect.DEFAULT_AMPLITUDE
            }
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(durationMs)
        }
    }

    fun playSound(prefs: GboardFeaturePrefs) {
        if (!prefs.keypressSoundEnabled || !touchSounds || ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (audioManager == null) return
        val volume = prefs.keypressVolume.coerceIn(0.05f, 1.0f)
        val profile = resolveProfile(prefs.keySoundProfile)
        mailbox.postSound(profile.ordinal, volume, if (profile == KeySoundProfile.CUSTOM) prefs.keys.soundPath else "")
    }

    private fun performSound(profileOrdinal: Int, volume: Float, customPath: String) {
        val am = audioManager ?: return
        val profile = KeySoundProfile.entries.getOrElse(profileOrdinal) { KeySoundProfile.SYSTEM }
        when (profile) {
            KeySoundProfile.SYSTEM -> am.playSoundEffect(AudioManager.FX_KEY_CLICK, volume)
            KeySoundProfile.MECHANICAL -> am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, volume)
            KeySoundProfile.WOOD -> am.playSoundEffect(AudioManager.FX_KEYPRESS_SPACEBAR, volume)
            KeySoundProfile.CUSTOM -> if (!ownSound.play(customPath, volume)) am.playSoundEffect(AudioManager.FX_KEY_CLICK, volume)
            KeySoundProfile.BUBBLE -> {
                val targetVol = (volume * 45f).roundToInt().coerceIn(5, 50)
                val existingTone = toneGenerator
                val tone = if (existingTone != null && toneVolume == targetVol) {
                    existingTone
                } else {
                    runCatching { existingTone?.release() }
                    ToneGenerator(AudioManager.STREAM_SYSTEM, targetVol).also {
                        toneGenerator = it
                        toneVolume = targetVol
                    }
                }
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 18)
            }
        }
    }

    private fun resolveProfile(raw: String): KeySoundProfile = when (raw) {
        "SYSTEM" -> KeySoundProfile.SYSTEM
        "MECHANICAL" -> KeySoundProfile.MECHANICAL
        "WOOD" -> KeySoundProfile.WOOD
        "BUBBLE" -> KeySoundProfile.BUBBLE
        "CUSTOM" -> KeySoundProfile.CUSTOM
        else -> KeySoundProfile.SYSTEM
    }
}
