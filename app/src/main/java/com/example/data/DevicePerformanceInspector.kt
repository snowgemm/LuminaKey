package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * Hardware capability detector for Low-End Android Device Optimization.
 * Evaluates total RAM, ActivityManager.isLowRamDevice, CPU cores, and Android API level
 * so 2GB–4GB RAM / budget-chipset phones automatically run in smooth 60 FPS LITE mode.
 */
object DevicePerformanceInspector {

    @Volatile
    private var cachedAutoTier: PerformanceTier? = null

    fun classifyHardware(
        totalRamMb: Long,
        cpuCores: Int,
        isLowRamFlag: Boolean,
        sdkInt: Int
    ): PerformanceTier {
        if (isLowRamFlag || totalRamMb in 1L..4150L || cpuCores <= 4 || sdkInt < Build.VERSION_CODES.R) {
            return PerformanceTier.LITE
        }
        if (totalRamMb <= 6200L || sdkInt < Build.VERSION_CODES.S) {
            return PerformanceTier.BALANCED
        }
        return PerformanceTier.ULTRA
    }

    fun detectHardwareTier(context: Context): PerformanceTier {
        cachedAutoTier?.let { return it }
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val totalRamMb = if (am != null) {
            runCatching {
                am.getMemoryInfo(memInfo)
                memInfo.totalMem / (1024L * 1024L)
            }.getOrDefault(0L)
        } else {
            0L
        }
        val isLowRam = am?.isLowRamDevice == true
        val cores = Runtime.getRuntime().availableProcessors()
        val tier = classifyHardware(
            totalRamMb = totalRamMb,
            cpuCores = cores,
            isLowRamFlag = isLowRam,
            sdkInt = Build.VERSION.SDK_INT
        )
        cachedAutoTier = tier
        return tier
    }

    fun resolveEffectiveTier(
        context: Context,
        requestedTier: PerformanceTier,
        legacyLiteFlag: Boolean
    ): PerformanceTier {
        if (legacyLiteFlag && requestedTier == PerformanceTier.AUTO) {
            return PerformanceTier.LITE
        }
        return when (requestedTier) {
            PerformanceTier.AUTO -> detectHardwareTier(context)
            else -> requestedTier
        }
    }
}
