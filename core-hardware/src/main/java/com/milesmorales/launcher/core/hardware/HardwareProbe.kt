package com.milesmorales.launcher.core.hardware

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import com.milesmorales.launcher.core.model.HardwareCapabilities

object VulkanNativeProbe {
    val loaded: Boolean = runCatching {
        System.loadLibrary("vulkan_probe")
        true
    }.getOrDefault(false)

    external fun queryPrimaryGpu(): String
}

class HardwareProbe(private val context: Context) {

    fun collect(): HardwareCapabilities {
        val abis = Build.SUPPORTED_ABIS.toList()
        val isArm64 = abis.contains("arm64-v8a")

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val stat = StatFs(Environment.getDataDirectory().path)
        val availStorageMb = (stat.availableBytes / (1024L * 1024L)).coerceAtLeast(0L)

        val displayMetrics = context.resources.displayMetrics
        val resolution = "${displayMetrics.widthPixels}x${displayMetrics.heightPixels}"

        val thermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            when (powerManager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                else -> "Unknown"
            }
        } else {
            "API 29+ required"
        }

        val rawVulkan = if (VulkanNativeProbe.loaded) {
            runCatching { VulkanNativeProbe.queryPrimaryGpu() }
                .getOrElse { "ERROR|JNI invocation exception: ${it.message}" }
        } else {
            "ERROR|Native vulkan_probe library not loaded"
        }

        val parts = rawVulkan.split("|")
        val ok = parts.firstOrNull() == "OK" && parts.size >= 7

        return HardwareCapabilities(
            androidApiLevel = Build.VERSION.SDK_INT,
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            supportedAbis = abis,
            isArm64Supported = isArm64,
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            availableStorageMb = availStorageMb,
            screenResolution = resolution,
            thermalStatusLabel = thermalLabel,
            gpuVendor = if (ok) parts[1] else "Unknown",
            gpuModel = if (ok) parts[2] else "Unavailable",
            vulkanApiVersion = if (ok) parts[3] else "Unavailable",
            isAdrenoGpu = ok && parts[4] == "1",
            hasTimelineSemaphore = ok && parts[5] == "1",
            hasDescriptorIndexing = ok && parts[6] == "1",
            vulkanProbeError = if (ok) null else parts.getOrNull(1) ?: "Unknown Vulkan error"
        )
    }
}
