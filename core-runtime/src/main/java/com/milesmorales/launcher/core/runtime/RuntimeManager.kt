package com.milesmorales.launcher.core.runtime

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.milesmorales.launcher.core.model.LauncherConfig
import com.milesmorales.launcher.core.model.RuntimeCandidate
import org.json.JSONObject
import java.io.File

class RuntimeManager(private val context: Context) {

    fun detectInstalledRuntimes(): List<RuntimeCandidate> {
        val defs = listOf(
            Triple("winlator", "Winlator (Wine + Box64 + Turnip/VKD3D)", "com.winlator"),
            Triple("mobox_termux", "Mobox (Termux + Wine + Box64)", "com.termux"),
            Triple("horizon_emu", "Horizon Emu", "com.horizon.emu")
        )
        return defs.map { (id, label, pkg) ->
            val version = queryPackageVersion(pkg)
            RuntimeCandidate(
                id = id,
                displayName = label,
                packageName = pkg,
                installed = version != null,
                versionName = version,
                handoffMode = "Launch runtime home activity + import generated JSON/ENV profile",
                limitationNote = "External runtime forks do not guarantee a public Intent extra API for silently launching arbitrary Windows EXEs."
            )
        }
    }

    private fun queryPackageVersion(packageName: String): String? = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
        }
        info.versionName ?: "installed"
    }.getOrNull()

    fun exportProfileJson(config: LauncherConfig, executablePath: String?): File {
        val env = JSONObject().apply {
            put("MM_TARGET_EXE", executablePath ?: "MilesMorales.exe")
            put("WINEESYNC", if (config.wineEsync) "1" else "0")
            put("WINEFSYNC", if (config.wineFsync) "1" else "0")
            put("VKD3D_FEATURE_LEVEL", "12_0")
            put("VKD3D_SHADER_CACHE_PATH", config.shaderCachePath)
            put("DXVK_FRAME_RATE", config.fpsLimit.toString())
            put("BOX64_DYNAREC", "1")
            put("BOX64_DYNAREC_SAFEFLAGS", if (config.box64Preset == "stability") "2" else "1")
            put("MILES_MAX_HEAP_MB_HINT", config.memoryLimitMb.toString())
        }
        val payload = JSONObject().apply {
            put("schemaVersion", 1)
            put("profile", config.profile.name)
            put("resolution", "${config.scaledWidth}x${config.scaledHeight}")
            put("graphicsBackend", config.graphicsBackend.name)
            put("driverBackend", config.driverBackend.name)
            put("environment", env)
        }

        val outDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "profiles")
        outDir.mkdirs()
        val file = File(outDir, "miles_morales_runtime_profile.json")
        file.writeText(payload.toString(2))
        return file
    }

    /**
     * Honestly opens the external compatibility runtime app via its standard launcher Intent.
     * Returns failure if the package is not installed or exposes no launchable Activity.
     */
    fun openExternalRuntime(packageName: String): Result<Unit> = runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: error("Runtime package '$packageName' is not installed or exposes no launchable Activity.")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
