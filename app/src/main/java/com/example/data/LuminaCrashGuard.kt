package com.example.data

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Một bản ghi sự cố đã lưu cục bộ (không chứa nội dung người dùng gõ). */
data class CrashLogEntry(
    val timestampMs: Long,
    val source: String,
    val summary: String,
    val stackTrace: String,
    val fatal: Boolean
)

/** Trạng thái hiện tại của lớp Tự bảo vệ và danh sách lỗi gần nhất. */
data class CrashGuardState(
    val safeModeEnabled: Boolean = false,
    val autoTriggered: Boolean = false,
    val recentCrashCount: Int = 0,
    val entries: List<CrashLogEntry> = emptyList()
)

/**
 * Lớp tự bảo vệ cục bộ cho cả App và Bàn phím:
 * - Bắt ngoại lệ chưa được xử lý, ghi đồng bộ xuống bộ nhớ bảo vệ thiết bị (Direct Boot) trước khi chuyển tiếp.
 * - Tự bật Chế độ tự bảo vệ (Safe Mode) khi bàn phím/giao diện gặp sự cố hoặc văng liên tiếp.
 * - Cho phép xem, sao chép và xóa nhật ký lỗi ngay trong ứng dụng.
 */
object LuminaCrashGuard {
    private const val TAG = "LuminaCrashGuard"
    private const val PREFS_NAME = "luminakey_crash_guard"
    private const val KEY_SAFE_MODE = "safe_mode_enabled"
    private const val KEY_AUTO_TRIGGERED = "safe_mode_auto_triggered"
    private const val KEY_AUTO_SAFE_VERSION = "safe_mode_auto_version_code"
    private const val KEY_CRASH_TIMESTAMPS = "recent_crash_timestamps"
    private const val LOG_FILE_NAME = "luminakey_crash_logs.json"
    private const val MAX_ENTRIES = 15
    private const val MAX_TRACE_CHARS = 6000
    private const val CRASH_WINDOW_MS = 90_000L
    private const val DEDUP_WINDOW_MS = 5_000L

    private val installed = AtomicBoolean(false)
    private val lock = Any()
    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var safeModeCached: Boolean = false
    private var lastHandledSignature: String = ""
    private var lastHandledAtMs: Long = 0L

    private val _state = MutableStateFlow(CrashGuardState())
    val state: StateFlow<CrashGuardState> = _state.asStateFlow()

    private fun storageContext(context: Context): Context {
        val app = context.applicationContext ?: context
        return runCatching { app.createDeviceProtectedStorageContext() }.getOrDefault(app)
    }

    /** Cài đặt bộ ghi nhận sự cố (gọi ở Application, MainActivity và LuminaInputMethodService). */
    fun install(context: Context) {
        val app = context.applicationContext ?: context
        appContext = app
        refresh(app)
        if (!installed.compareAndSet(false, true)) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                recordFatal(app, "Thread:${thread.name}", throwable)
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            }
        }
    }

    fun isSafeModeActive(context: Context? = null): Boolean {
        val ctx = context ?: appContext
        if (ctx != null && appContext == null) {
            appContext = ctx.applicationContext ?: ctx
            refresh(ctx)
        }
        return safeModeCached
    }

    fun refresh(context: Context) {
        val ctx = storageContext(context)
        val snapshot = synchronized(lock) {
            val prefs = runCatching { ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }.getOrNull()
            var safe = prefs?.getBoolean(KEY_SAFE_MODE, false) ?: false
            var auto = prefs?.getBoolean(KEY_AUTO_TRIGGERED, false) ?: false
            val autoVersion = prefs?.getInt(KEY_AUTO_SAFE_VERSION, -1) ?: -1
            if (safe && auto && autoVersion != BuildConfig.VERSION_CODE) {
                safe = false
                auto = false
                prefs?.edit()
                    ?.putBoolean(KEY_SAFE_MODE, false)
                    ?.putBoolean(KEY_AUTO_TRIGGERED, false)
                    ?.remove(KEY_AUTO_SAFE_VERSION)
                    ?.putString(KEY_CRASH_TIMESTAMPS, "")
                    ?.apply()
            }
            val recent = readRecentTimestamps(prefs?.getString(KEY_CRASH_TIMESTAMPS, "").orEmpty(), System.currentTimeMillis())
            val entries = readEntriesFromDisk(ctx)
            safeModeCached = safe
            CrashGuardState(
                safeModeEnabled = safe,
                autoTriggered = auto,
                recentCrashCount = recent.size,
                entries = entries
            )
        }
        _state.value = snapshot
    }

    /** Ghi nhận lỗi nghiêm trọng sắp làm văng tiến trình (đồng bộ để chắc chắn ghi kịp trước khi tiến trình đóng). */
    fun recordFatal(context: Context, source: String, throwable: Throwable, nowMs: Long = System.currentTimeMillis()) {
        val ctx = storageContext(context)
        val trace = throwable.stackTraceToString().take(MAX_TRACE_CHARS)
        val summary = buildSummary(throwable)
        val shouldForceSafe = isKeyboardOrAppearanceFailure(source, trace)
        val snapshot = synchronized(lock) {
            val prefs = runCatching { ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }.getOrNull()
            val prevTimestamps = readRecentTimestamps(prefs?.getString(KEY_CRASH_TIMESTAMPS, "").orEmpty(), nowMs)
            val updatedTimestamps = (prevTimestamps + nowMs).takeLast(10)
            val enableSafe = shouldForceSafe || updatedTimestamps.size >= 2 || (prefs?.getBoolean(KEY_SAFE_MODE, false) == true)
            val autoTriggered = enableSafe && (shouldForceSafe || updatedTimestamps.size >= 2 || (prefs?.getBoolean(KEY_AUTO_TRIGGERED, false) == true))

            prefs?.edit()
                ?.putBoolean(KEY_SAFE_MODE, enableSafe)
                ?.putBoolean(KEY_AUTO_TRIGGERED, autoTriggered)
                ?.apply { if (autoTriggered) putInt(KEY_AUTO_SAFE_VERSION, BuildConfig.VERSION_CODE) }
                ?.putString(KEY_CRASH_TIMESTAMPS, updatedTimestamps.joinToString(","))
                ?.commit()

            val entry = CrashLogEntry(
                timestampMs = nowMs,
                source = source,
                summary = summary,
                stackTrace = trace,
                fatal = true
            )
            val entries = (listOf(entry) + readEntriesFromDisk(ctx)).take(MAX_ENTRIES)
            writeEntriesToDisk(ctx, entries)
            safeModeCached = enableSafe
            CrashGuardState(
                safeModeEnabled = enableSafe,
                autoTriggered = autoTriggered,
                recentCrashCount = updatedTimestamps.size,
                entries = entries
            )
        }
        _state.value = snapshot
        Log.e(TAG, "Fatal [$source]: $summary", throwable)
    }

    /** Ghi nhận lỗi đã được chặn an toàn (không làm văng app/bàn phím). */
    fun recordHandled(
        context: Context?,
        source: String,
        throwable: Throwable,
        autoEnableSafeMode: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (throwable is CancellationException && throwable !is TimeoutCancellationException) {
            return
        }
        val summary = buildSummary(throwable)
        val signature = "$source|$summary"
        Log.w(TAG, "Handled [$source]: $summary", throwable)
        val targetContext = context ?: appContext ?: return
        val ctx = storageContext(targetContext)
        val trace = throwable.stackTraceToString().take(MAX_TRACE_CHARS)
        val snapshot = synchronized(lock) {
            if (signature == lastHandledSignature && (nowMs - lastHandledAtMs) in 0L..DEDUP_WINDOW_MS) {
                return
            }
            lastHandledSignature = signature
            lastHandledAtMs = nowMs

            val prefs = runCatching { ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }.getOrNull()
            val prevSafe = prefs?.getBoolean(KEY_SAFE_MODE, false) ?: safeModeCached
            val nextSafe = prevSafe || autoEnableSafeMode
            val nextAuto = (prefs?.getBoolean(KEY_AUTO_TRIGGERED, false) ?: false) || autoEnableSafeMode
            if (autoEnableSafeMode) {
                prefs?.edit()
                    ?.putBoolean(KEY_SAFE_MODE, true)
                    ?.putBoolean(KEY_AUTO_TRIGGERED, true)
                    ?.putInt(KEY_AUTO_SAFE_VERSION, BuildConfig.VERSION_CODE)
                    ?.apply()
            }
            val entry = CrashLogEntry(
                timestampMs = nowMs,
                source = source,
                summary = summary,
                stackTrace = trace,
                fatal = false
            )
            val entries = (listOf(entry) + readEntriesFromDisk(ctx)).take(MAX_ENTRIES)
            writeEntriesToDisk(ctx, entries)
            safeModeCached = nextSafe
            CrashGuardState(
                safeModeEnabled = nextSafe,
                autoTriggered = nextAuto,
                recentCrashCount = readRecentTimestamps(prefs?.getString(KEY_CRASH_TIMESTAMPS, "").orEmpty(), nowMs).size,
                entries = entries
            )
        }
        _state.value = snapshot
    }

    /** Bật hoặc tắt thủ công Chế độ tự bảo vệ. Tắt đi sẽ đặt lại bộ đếm sự cố liên tiếp. */
    fun setSafeMode(context: Context, enabled: Boolean) {
        val ctx = storageContext(context)
        val snapshot = synchronized(lock) {
            val prefs = runCatching { ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }.getOrNull()
            prefs?.edit()
                ?.putBoolean(KEY_SAFE_MODE, enabled)
                ?.putBoolean(KEY_AUTO_TRIGGERED, false)
                ?.remove(KEY_AUTO_SAFE_VERSION)
                ?.apply { if (!enabled) putString(KEY_CRASH_TIMESTAMPS, "") }
                ?.apply()
            safeModeCached = enabled
            CrashGuardState(
                safeModeEnabled = enabled,
                autoTriggered = false,
                recentCrashCount = if (enabled) _state.value.recentCrashCount else 0,
                entries = readEntriesFromDisk(ctx)
            )
        }
        _state.value = snapshot
    }

    /** Xóa toàn bộ nhật ký lỗi đã lưu trên máy. */
    fun clearLogs(context: Context) {
        val ctx = storageContext(context)
        val snapshot = synchronized(lock) {
            runCatching { File(ctx.filesDir, LOG_FILE_NAME).delete() }
            lastHandledSignature = ""
            lastHandledAtMs = 0L
            _state.value.copy(entries = emptyList())
        }
        _state.value = snapshot
    }

    /** Tạo bản báo cáo lỗi gọn gàng để người dùng sao chép 1 chạm khi cần hỗ trợ. */
    fun formatReport(context: Context): String {
        refresh(context)
        val st = _state.value
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("=== LuminaKey Diagnostic Report ===")
            appendLine("App: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("SafeMode: ${st.safeModeEnabled} (auto=${st.autoTriggered})")
            appendLine("Entries: ${st.entries.size}")
            if (st.entries.isEmpty()) {
                appendLine("Chưa ghi nhận lỗi nào.")
            } else {
                st.entries.forEachIndexed { idx, entry ->
                    appendLine()
                    appendLine("--- #${idx + 1} [${if (entry.fatal) "CRASH" else "HANDLED"}] ${fmt.format(Date(entry.timestampMs))} (${entry.source}) ---")
                    appendLine(entry.summary)
                    appendLine(entry.stackTrace)
                }
            }
        }.trim()
    }

    private fun buildSummary(throwable: Throwable): String {
        val type = throwable::class.java.simpleName.ifBlank { "Throwable" }
        val msg = throwable.message?.trim().orEmpty().take(240)
        return if (msg.isNotEmpty()) "$type: $msg" else type
    }

    private fun isKeyboardOrAppearanceFailure(source: String, trace: String): Boolean {
        val markers = listOf(
            "LuminaInputMethodService",
            "LuminaKeyTheme",
            "LuminaKeyboard",
            "AppearanceTab",
            "AppearancePager",
            "KeyboardPreview",
            "KeySurface",
            "KeyboardBed",
            "BedPhoto",
            "PhotoShade",
            "KeyFeedback"
        )
        return markers.any { marker -> source.contains(marker) || trace.contains(marker) }
    }

    private fun readRecentTimestamps(raw: String, nowMs: Long): List<Long> {
        if (raw.isBlank()) return emptyList()
        return raw.split(',')
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { ts -> nowMs - ts in 0L..CRASH_WINDOW_MS }
    }

    private fun readEntriesFromDisk(storageCtx: Context): List<CrashLogEntry> {
        val file = File(storageCtx.filesDir, LOG_FILE_NAME)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val entry = CrashLogEntry(
                        timestampMs = obj.optLong("ts", 0L),
                        source = obj.optString("source", "App"),
                        summary = obj.optString("summary", ""),
                        stackTrace = obj.optString("trace", ""),
                        fatal = obj.optBoolean("fatal", true)
                    )
                    val isNoiseCancellation = !entry.fatal &&
                        !entry.summary.contains("TimeoutCancellationException") &&
                        (entry.summary.contains("LeftCompositionCancellationException") ||
                            entry.summary.startsWith("CancellationException") ||
                            entry.summary.startsWith("JobCancellationException"))
                    if (!isNoiseCancellation) {
                        add(entry)
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeEntriesToDisk(storageCtx: Context, entries: List<CrashLogEntry>) {
        runCatching {
            val arr = JSONArray()
            entries.take(MAX_ENTRIES).forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("ts", entry.timestampMs)
                        put("source", entry.source)
                        put("summary", entry.summary)
                        put("trace", entry.stackTrace)
                        put("fatal", entry.fatal)
                    }
                )
            }
            val file = File(storageCtx.filesDir, LOG_FILE_NAME)
            file.parentFile?.mkdirs()
            file.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    internal fun resetForTests(context: Context? = null) {
        synchronized(lock) {
            safeModeCached = false
            lastHandledSignature = ""
            lastHandledAtMs = 0L
            if (context != null) {
                val ctx = storageContext(context)
                runCatching {
                    ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
                    File(ctx.filesDir, LOG_FILE_NAME).delete()
                }
            }
        }
        _state.value = CrashGuardState()
    }
}
