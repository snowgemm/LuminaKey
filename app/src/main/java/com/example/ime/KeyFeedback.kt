package com.example.ime

import com.example.data.vibrationMsFor
import com.example.data.vibrationFor
import com.example.data.KeyKind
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
import com.example.data.KeySoundProfile
import com.example.data.LuminaCrashGuard
import com.example.engine.HapticThrottleGuard
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * Rung và tiếng phím. Cài đặt của máy chỉ đọc một lần rồi theo dõi thay đổi;
 * rung và phát tiếng chạy ở luồng riêng để không chen vào giữa lúc chạm và lúc chữ hiện ra.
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
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "key-feedback").apply { isDaemon = true } }
    private val throttle = HapticThrottleGuard(minIntervalMs = 18L)
    private var toneGenerator: ToneGenerator? = null
    private var toneVolume: Int = -1
    private val ownSound = OwnKeySound()

    @Volatile private var ringerMode = AudioManager.RINGER_MODE_NORMAL
    @Volatile private var touchVibration = true
    @Volatile private var touchSounds = true
    private var observerRegistered = false
    private var receiverRegistered = false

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
        runCatching {
            worker.execute {
                runCatching { toneGenerator?.release() }
                toneGenerator = null
                toneVolume = -1
                ownSound.release()
            }
        }
        runCatching { worker.shutdown() }
    }

    @Suppress("DEPRECATION")
    private fun refresh() = onWorker {
        ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        touchVibration = systemSwitch(Settings.System.HAPTIC_FEEDBACK_ENABLED)
        touchSounds = systemSwitch(Settings.System.SOUND_EFFECTS_ENABLED)
    }

    private fun systemSwitch(name: String) =
        runCatching { Settings.System.getInt(appContext.contentResolver, name, 1) != 0 }.getOrDefault(true)

    private fun onWorker(action: () -> Unit) {
        runCatching { worker.execute { runCatching(action) } }
    }

    fun vibrate(enabled: Boolean, prefs: GboardFeaturePrefs, isLightTick: Boolean, kind: KeyKind = KeyKind.LETTER) {
        // Máy đã tắt rung khi chạm thì bàn phím cũng không rung.
        if (!touchVibration || !throttle.shouldVibrate(enabled, ringerMode)) return
        val vib = vibrator ?: return
        val strength = prefs.vibrationFor(kind).coerceIn(0.05f, 1.0f)
        val baseDur = prefs.vibrationMsFor(kind).coerceIn(5, 60).toLong()
        onWorker {
            val durationMs = if (isLightTick) 8L else baseDur
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isLightTick) {
                val ok = runCatching {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                }.isSuccess
                if (ok) return@onWorker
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
    }

    fun playSound(prefs: GboardFeaturePrefs) {
        if (!prefs.keypressSoundEnabled || !touchSounds || ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val am = audioManager ?: return
        val volume = prefs.keypressVolume.coerceIn(0.05f, 1.0f)
        val profile = runCatching { KeySoundProfile.valueOf(prefs.keySoundProfile) }.getOrDefault(KeySoundProfile.SYSTEM)
        onWorker {
            when (profile) {
                KeySoundProfile.SYSTEM -> am.playSoundEffect(AudioManager.FX_KEY_CLICK, volume)
                KeySoundProfile.MECHANICAL -> am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, volume)
                KeySoundProfile.WOOD -> am.playSoundEffect(AudioManager.FX_KEYPRESS_SPACEBAR, volume)
                KeySoundProfile.CUSTOM -> if (!ownSound.play(prefs.keys.soundPath, volume)) am.playSoundEffect(AudioManager.FX_KEY_CLICK, volume)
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
    }
}
