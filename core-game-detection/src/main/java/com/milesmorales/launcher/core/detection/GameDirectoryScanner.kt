package com.milesmorales.launcher.core.detection

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.milesmorales.launcher.core.model.CompatibilityLevel
import com.milesmorales.launcher.core.model.GameScanResult
import com.milesmorales.launcher.core.model.ScannedGameFile
import com.milesmorales.launcher.core.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GameDirectoryScanner(private val context: Context) {

    companion object {
        const val EXECUTABLE_NAME = "milesmorales.exe"
        val REQUIRED_DIRS = listOf("asset_archive")

        fun evaluateEntries(
            treeUri: String,
            rootName: String,
            directories: List<String>,
            files: List<ScannedGameFile>
        ): GameScanResult {
            val executable = files.firstOrNull { it.name.equals(EXECUTABLE_NAME, ignoreCase = true) }
            val missing = mutableListOf<String>()
            if (executable == null) missing.add("MilesMorales.exe")

            val lowerDirs = directories.map { it.lowercase() }
            for (req in REQUIRED_DIRS) {
                val found = lowerDirs.any { it == req || it.startsWith("$req/") }
                if (!found) missing.add("$req/")
            }

            if (lowerDirs.any { it == "asset_archive" }) {
                val hasToc = files.any { it.relativePath.lowercase().endsWith("asset_archive/toc") }
                if (!hasToc) missing.add("asset_archive/toc")
            }

            val hasInaccessible = files.any { !it.accessible }
            val verificationStatus = when {
                missing.isNotEmpty() -> VerificationStatus.MISSING
                hasInaccessible -> VerificationStatus.INACCESSIBLE
                else -> VerificationStatus.UNVERIFIED
            }

            val compat = when {
                executable == null -> CompatibilityLevel.UNSUPPORTED
                else -> CompatibilityLevel.LIMITED
            }

            val notes = buildList {
                if (executable == null) {
                    add("MilesMorales.exe was not found in the selected SAF folder.")
                } else {
                    add("Windows x64 executable located. Requires an external ARM64 compatibility runtime (Winlator / Wine + Box64 + VKD3D-Proton).")
                }
                if (missing.isNotEmpty()) {
                    add("Missing required items: ${missing.joinToString(", ")}")
                }
            }

            return GameScanResult(
                treeUri = treeUri,
                rootName = rootName,
                executableDetected = executable != null,
                executablePath = executable?.relativePath,
                detectedDirectories = directories.sorted(),
                missingRequiredItems = missing,
                totalSizeBytes = files.sumOf { it.sizeBytes },
                files = files.sortedWith(compareByDescending<ScannedGameFile> { it.required }.thenBy { it.relativePath }),
                verificationStatus = verificationStatus,
                compatibilityLevel = compat,
                notes = notes
            )
        }
    }

    suspend fun scanTree(treeUri: Uri, maxDepth: Int = 4): GameScanResult = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: return@withContext GameScanResult(
                treeUri = treeUri.toString(),
                rootName = "Unreadable URI",
                executableDetected = false,
                executablePath = null,
                detectedDirectories = emptyList(),
                missingRequiredItems = listOf("MilesMorales.exe", "asset_archive/"),
                totalSizeBytes = 0L,
                files = emptyList(),
                verificationStatus = VerificationStatus.INACCESSIBLE,
                compatibilityLevel = CompatibilityLevel.UNSUPPORTED,
                notes = listOf("Storage Access Framework could not open the selected directory URI.")
            )

        val collectedFiles = mutableListOf<ScannedGameFile>()
        val collectedDirs = sortedSetOf<String>()

        fun walk(dir: DocumentFile, prefix: String, depth: Int) {
            if (depth > maxDepth) return
            for (child in dir.listFiles()) {
                val childName = child.name ?: continue
                val relPath = if (prefix.isEmpty()) childName else "$prefix/$childName"
                if (child.isDirectory) {
                    collectedDirs.add(relPath)
                    walk(child, relPath, depth + 1)
                } else if (child.isFile) {
                    val lower = relPath.lowercase()
                    val required = childName.equals(EXECUTABLE_NAME, ignoreCase = true) ||
                        lower == "asset_archive/toc" ||
                        lower.endsWith("/asset_archive/toc")
                    collectedFiles.add(
                        ScannedGameFile(
                            relativePath = relPath,
                            name = childName,
                            sizeBytes = child.length().coerceAtLeast(0L),
                            uriString = child.uri.toString(),
                            required = required,
                            accessible = child.canRead()
                        )
                    )
                }
            }
        }

        walk(root, "", 0)

        return@withContext evaluateEntries(
            treeUri = treeUri.toString(),
            rootName = root.name ?: "Selected Game Folder",
            directories = collectedDirs.toList(),
            files = collectedFiles
        )
    }
}
