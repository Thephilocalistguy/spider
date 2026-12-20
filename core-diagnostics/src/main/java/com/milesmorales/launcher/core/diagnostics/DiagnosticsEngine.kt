package com.milesmorales.launcher.core.diagnostics

import com.milesmorales.launcher.core.model.DiagnosticIssue
import com.milesmorales.launcher.core.model.DriverBackend
import com.milesmorales.launcher.core.model.GameScanResult
import com.milesmorales.launcher.core.model.GraphicsBackend
import com.milesmorales.launcher.core.model.HardwareCapabilities
import com.milesmorales.launcher.core.model.LauncherConfig
import com.milesmorales.launcher.core.model.LogRecord
import com.milesmorales.launcher.core.model.RuntimeCandidate
import java.util.ArrayDeque

class DiagnosticsEngine(private val maxLogs: Int = 200) {
    private val logs = ArrayDeque<LogRecord>(maxLogs)

    @Synchronized
    fun log(level: String, module: String, message: String) {
        if (logs.size >= maxLogs) logs.removeFirst()
        logs.addLast(LogRecord(System.currentTimeMillis(), level, module, message))
    }

    @Synchronized
    fun recentLogs(): List<LogRecord> = logs.toList().asReversed()

    fun evaluate(
        game: GameScanResult?,
        hardware: HardwareCapabilities,
        config: LauncherConfig,
        runtimes: List<RuntimeCandidate>
    ): List<DiagnosticIssue> = listOf(
        DiagnosticIssue(
            id = "missing_executable",
            title = "Missing game executable",
            severity = "critical",
            active = game != null && !game.executableDetected,
            explanation = "MilesMorales.exe was not detected inside the selected directory.",
            actions = listOf("Re-select the root folder containing MilesMorales.exe."),
            moduleOwner = ":core-game-detection"
        ),
        DiagnosticIssue(
            id = "missing_files",
            title = "Missing game files",
            severity = "critical",
            active = game != null && game.missingRequiredItems.isNotEmpty(),
            explanation = "Required game archive folders (asset_archive/) or toc index are missing.",
            actions = listOf("Re-copy missing archives from your legally owned PC installation."),
            moduleOwner = ":core-verification"
        ),
        DiagnosticIssue(
            id = "unsupported_cpu",
            title = "Unsupported CPU architecture",
            severity = "critical",
            active = !hardware.isArm64Supported,
            explanation = "Box64 requires a 64-bit ARM64 (arm64-v8a) processor.",
            actions = listOf("Run this launcher on an ARM64 Android device."),
            moduleOwner = ":core-hardware"
        ),
        DiagnosticIssue(
            id = "vulkan_init_failure",
            title = "Vulkan initialization failure",
            severity = "warning",
            active = hardware.vulkanProbeError != null,
            explanation = hardware.vulkanProbeError ?: "Native Vulkan ICD responded.",
            actions = listOf("Switch driver backend to System Vulkan fallback."),
            moduleOwner = ":core-hardware"
        ),
        DiagnosticIssue(
            id = "driver_incompatibility",
            title = "Graphics driver incompatibility",
            severity = "warning",
            active = config.driverBackend == DriverBackend.TURNIP_ADRENO && !hardware.isAdrenoGpu,
            explanation = "Turnip Mesa only supports Qualcomm Adreno GPUs.",
            actions = listOf("Switch Driver Backend to System Vulkan Driver."),
            moduleOwner = ":core-runtime"
        ),
        DiagnosticIssue(
            id = "insufficient_memory",
            title = "Insufficient memory",
            severity = "warning",
            active = hardware.totalRamMb < 6144L,
            explanation = "Devices under 6 GB RAM frequently trigger Low Memory Killer under DX12 translation.",
            actions = listOf("Use Ultra Compatibility profile and close background apps."),
            moduleOwner = ":core-hardware"
        ),
        DiagnosticIssue(
            id = "runtime_unavailable",
            title = "Compatibility runtime unavailable",
            severity = "warning",
            active = runtimes.none { it.installed },
            explanation = "No supported Windows-on-Android runtime (Winlator / Mobox / Horizon) is installed.",
            actions = listOf("Install a compatible ARM64 runtime before attempting to launch."),
            moduleOwner = ":core-runtime"
        ),
        DiagnosticIssue(
            id = "dx_translation_failure",
            title = "DirectX translation failure risk",
            severity = "critical",
            active = config.graphicsBackend != GraphicsBackend.VKD3D_PROTON,
            explanation = "Miles Morales requires DirectX 12 translation via VKD3D-Proton.",
            actions = listOf("Select VKD3D-Proton in Graphics Settings."),
            moduleOwner = ":core-config"
        ),
        DiagnosticIssue(
            id = "game_crash",
            title = "Game crash recovery guidance",
            severity = "info",
            active = false,
            explanation = "Shader cache corruption or aggressive Box64 flags can cause early crashes.",
            actions = listOf("Switch Box64 preset to stability and clear the shader cache folder."),
            moduleOwner = ":core-diagnostics"
        ),
        DiagnosticIssue(
            id = "insufficient_storage",
            title = "Insufficient storage",
            severity = "warning",
            active = hardware.availableStorageMb < 46_080L,
            explanation = "Less than 45 GB available on internal storage.",
            actions = listOf("Free internal UFS storage for game archives and Vulkan shader caches."),
            moduleOwner = ":core-hardware"
        )
    )
}
