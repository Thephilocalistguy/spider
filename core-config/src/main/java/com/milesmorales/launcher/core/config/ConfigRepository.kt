package com.milesmorales.launcher.core.config

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.milesmorales.launcher.core.model.DriverBackend
import com.milesmorales.launcher.core.model.FramePacingMode
import com.milesmorales.launcher.core.model.GraphicsBackend
import com.milesmorales.launcher.core.model.LauncherConfig
import com.milesmorales.launcher.core.model.PerformanceProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore by preferencesDataStore(name = "miles_launcher_prefs")

class ConfigRepository(private val context: Context) {

    private object Keys {
        val GAME_TREE_URI = stringPreferencesKey("game_tree_uri")
        val PROFILE = stringPreferencesKey("profile")
        val SCALE = floatPreferencesKey("resolution_scale")
        val FPS_LIMIT = intPreferencesKey("fps_limit")
        val GFX_BACKEND = stringPreferencesKey("graphics_backend")
        val DRIVER_BACKEND = stringPreferencesKey("driver_backend")
        val MEMORY_LIMIT_MB = intPreferencesKey("memory_limit_mb")
        val BOX64_PRESET = stringPreferencesKey("box64_preset")
        val ESYNC = booleanPreferencesKey("wine_esync")
        val FSYNC = booleanPreferencesKey("wine_fsync")
        val FRAME_PACING = stringPreferencesKey("frame_pacing")
        val SHADER_CACHE = stringPreferencesKey("shader_cache_path")
        val RUNTIME_ID = stringPreferencesKey("runtime_id")
    }

    val savedGameTreeUri: Flow<String?> = context.launcherDataStore.data.map { it[Keys.GAME_TREE_URI] }

    val config: Flow<LauncherConfig> = context.launcherDataStore.data.map { prefs ->
        LauncherConfig(
            profile = prefs[Keys.PROFILE]?.let { runCatching { PerformanceProfile.valueOf(it) }.getOrNull() }
                ?: PerformanceProfile.BALANCED,
            resolutionScale = prefs[Keys.SCALE] ?: 0.75f,
            fpsLimit = prefs[Keys.FPS_LIMIT] ?: 30,
            graphicsBackend = prefs[Keys.GFX_BACKEND]?.let { runCatching { GraphicsBackend.valueOf(it) }.getOrNull() }
                ?: GraphicsBackend.VKD3D_PROTON,
            driverBackend = prefs[Keys.DRIVER_BACKEND]?.let { runCatching { DriverBackend.valueOf(it) }.getOrNull() }
                ?: DriverBackend.TURNIP_ADRENO,
            memoryLimitMb = prefs[Keys.MEMORY_LIMIT_MB] ?: 5120,
            box64Preset = prefs[Keys.BOX64_PRESET] ?: "intermediate",
            wineEsync = prefs[Keys.ESYNC] ?: true,
            wineFsync = prefs[Keys.FSYNC] ?: true,
            framePacing = prefs[Keys.FRAME_PACING]?.let { runCatching { FramePacingMode.valueOf(it) }.getOrNull() }
                ?: FramePacingMode.MAILBOX,
            shaderCachePath = prefs[Keys.SHADER_CACHE]
                ?: "Android/data/com.milesmorales.launcher/cache/vk_shaders",
            selectedRuntimeId = prefs[Keys.RUNTIME_ID] ?: "winlator"
        )
    }

    suspend fun saveGameTreeUri(uri: String) {
        context.launcherDataStore.edit { it[Keys.GAME_TREE_URI] = uri }
    }

    suspend fun saveConfig(config: LauncherConfig) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.PROFILE] = config.profile.name
            prefs[Keys.SCALE] = config.resolutionScale
            prefs[Keys.FPS_LIMIT] = config.fpsLimit
            prefs[Keys.GFX_BACKEND] = config.graphicsBackend.name
            prefs[Keys.DRIVER_BACKEND] = config.driverBackend.name
            prefs[Keys.MEMORY_LIMIT_MB] = config.memoryLimitMb
            prefs[Keys.BOX64_PRESET] = config.box64Preset
            prefs[Keys.ESYNC] = config.wineEsync
            prefs[Keys.FSYNC] = config.wineFsync
            prefs[Keys.FRAME_PACING] = config.framePacing.name
            prefs[Keys.SHADER_CACHE] = config.shaderCachePath
            prefs[Keys.RUNTIME_ID] = config.selectedRuntimeId
        }
    }
}
