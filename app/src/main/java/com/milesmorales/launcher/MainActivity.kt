package com.milesmorales.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.milesmorales.launcher.core.config.ConfigRepository
import com.milesmorales.launcher.core.detection.GameDirectoryScanner
import com.milesmorales.launcher.core.diagnostics.DiagnosticsEngine
import com.milesmorales.launcher.core.hardware.HardwareProbe
import com.milesmorales.launcher.core.model.GameScanResult
import com.milesmorales.launcher.core.model.LauncherConfig
import com.milesmorales.launcher.core.runtime.RuntimeManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scanner = GameDirectoryScanner(this)
        val probe = HardwareProbe(this)
        val runtimeManager = RuntimeManager(this)
        val configRepo = ConfigRepository(this)
        val diagnostics = DiagnosticsEngine()

        setContent {
            val scope = rememberCoroutineScope()
            val savedConfig by configRepo.config.collectAsState(initial = LauncherConfig())
            var scanResult by remember { mutableStateOf<GameScanResult?>(null) }
            val hardware = remember { probe.collect() }
            val runtimes = remember { runtimeManager.detectInstalledRuntimes() }
            var statusNote by remember { mutableStateOf("Select your legally owned Windows game folder via SAF.") }

            val folderPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree()
            ) { uri ->
                if (uri != null) {
                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
                    scope.launch {
                        configRepo.saveGameTreeUri(uri.toString())
                        scanResult = scanner.scanTree(uri)
                        diagnostics.log("INFO", "SAF", "Scanned folder: ${scanResult?.rootName}")
                        statusNote = scanResult?.notes?.firstOrNull() ?: "Scan complete."
                    }
                }
            }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF09090B),
                    surface = Color(0xFF111114),
                    primary = Color(0xFFE11D48),
                    onPrimary = Color.White,
                    onBackground = Color(0xFFF4F4F5),
                    onSurface = Color(0xFFF4F4F5)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize().background(Color(0xFF09090B))) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Miles Morales Android Launcher", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "CPU: ${hardware.supportedAbis.joinToString()} · RAM: ${hardware.totalRamMb} MB · Vulkan: ${hardware.vulkanApiVersion}",
                            color = Color(0xFFA1A1AA)
                        )
                        Text(statusNote, color = Color(0xFFE4E4E7))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = { folderPicker.launch(null) }) {
                                Text("Select Game Folder")
                            }
                            OutlinedButton(onClick = {
                                val file = runtimeManager.exportProfileJson(savedConfig, scanResult?.executablePath)
                                statusNote = "Exported runtime profile to ${file.absolutePath}"
                                runtimes.firstOrNull { it.installed }?.let { rt ->
                                    runtimeManager.openExternalRuntime(rt.packageName).onFailure { err ->
                                        statusNote = err.message ?: "Unable to open external runtime."
                                    }
                                }
                            }) {
                                Text("Export Profile & Open Runtime")
                            }
                        }
                    }
                }
            }
        }
    }
}
