package com.milesmorales.launcher.core.model

enum class VerificationStatus {
    UNVERIFIED,
    PARTIAL,
    VERIFIED,
    MISSING,
    INACCESSIBLE,
    MISMATCH
}

enum class CompatibilityLevel {
    SUPPORTED,
    LIMITED,
    UNSUPPORTED,
    UNKNOWN
}

enum class PerformanceProfile {
    ULTRA_COMPATIBILITY,
    LOW_END,
    BALANCED,
    PERFORMANCE,
    CUSTOM
}

enum class GraphicsBackend {
    VKD3D_PROTON,
    DXVK_D3D11,
    WINED3D_GL
}

enum class DriverBackend {
    TURNIP_ADRENO,
    SYSTEM_VULKAN,
    VIRGL_FALLBACK
}

enum class FramePacingMode {
    FIFO_VSYNC,
    MAILBOX,
    IMMEDIATE_UNLOCKED
}

data class ScannedGameFile(
    val relativePath: String,
    val name: String,
    val sizeBytes: Long,
    val uriString: String,
    val required: Boolean,
    val accessible: Boolean,
    val sha256: String? = null,
    val status: VerificationStatus = if (accessible) VerificationStatus.UNVERIFIED else VerificationStatus.INACCESSIBLE
)

data class GameScanResult(
    val treeUri: String,
    val rootName: String,
    val executableDetected: Boolean,
    val executablePath: String?,
    val detectedDirectories: List<String>,
    val missingRequiredItems: List<String>,
    val totalSizeBytes: Long,
    val files: List<ScannedGameFile>,
    val verificationStatus: VerificationStatus,
    val compatibilityLevel: CompatibilityLevel,
    val notes: List<String>
)

data class HardwareCapabilities(
    val androidApiLevel: Int,
    val androidVersionLabel: String,
    val supportedAbis: List<String>,
    val isArm64Supported: Boolean,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val availableStorageMb: Long,
    val screenResolution: String,
    val thermalStatusLabel: String,
    val gpuVendor: String,
    val gpuModel: String,
    val vulkanApiVersion: String,
    val isAdrenoGpu: Boolean,
    val hasTimelineSemaphore: Boolean,
    val hasDescriptorIndexing: Boolean,
    val vulkanProbeError: String? = null
)

data class RuntimeCandidate(
    val id: String,
    val displayName: String,
    val packageName: String,
    val installed: Boolean,
    val versionName: String?,
    val handoffMode: String,
    val limitationNote: String
)

data class LauncherConfig(
    val profile: PerformanceProfile = PerformanceProfile.BALANCED,
    val resolutionScale: Float = 0.75f,
    val baseWidth: Int = 1280,
    val baseHeight: Int = 720,
    val fpsLimit: Int = 30,
    val graphicsBackend: GraphicsBackend = GraphicsBackend.VKD3D_PROTON,
    val driverBackend: DriverBackend = DriverBackend.TURNIP_ADRENO,
    val memoryLimitMb: Int = 5120,
    val box64Preset: String = "intermediate",
    val wineEsync: Boolean = true,
    val wineFsync: Boolean = true,
    val framePacing: FramePacingMode = FramePacingMode.MAILBOX,
    val shaderCachePath: String = "Android/data/com.milesmorales.launcher/cache/vk_shaders",
    val selectedRuntimeId: String = "winlator"
) {
    val scaledWidth: Int get() = ((baseWidth * resolutionScale).toInt() / 2) * 2
    val scaledHeight: Int get() = ((baseHeight * resolutionScale).toInt() / 2) * 2
}

data class DiagnosticIssue(
    val id: String,
    val title: String,
    val severity: String,
    val active: Boolean,
    val explanation: String,
    val actions: List<String>,
    val moduleOwner: String
)

data class LogRecord(
    val timestampEpochMs: Long,
    val level: String,
    val module: String,
    val message: String
)
