package com.milesmorales.launcher.core.verification

import android.content.Context
import android.net.Uri
import com.milesmorales.launcher.core.model.ScannedGameFile
import com.milesmorales.launcher.core.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class FileIntegrityVerifier(private val context: Context) {

    data class Progress(
        val filePath: String,
        val fileIndex: Int,
        val totalFiles: Int,
        val bytesRead: Long,
        val totalBytes: Long
    )

    suspend fun hashFileSha256(
        uri: Uri,
        onBytes: (Long) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(1024 * 1024) // 1 MB streaming buffer
            var totalRead = 0L

            val stream = context.contentResolver.openInputStream(uri)
                ?: error("ContentResolver returned null stream for $uri")

            stream.use { input ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                    totalRead += read
                    onBytes(totalRead)
                }
            }

            digest.digest().joinToString("") { "%02x".format(it) }
        }
    }

    suspend fun verifyFiles(
        files: List<ScannedGameFile>,
        expectedHashes: Map<String, String> = emptyMap(),
        onProgress: (Progress) -> Unit = {}
    ): List<ScannedGameFile> {
        val output = mutableListOf<ScannedGameFile>()
        files.forEachIndexed { idx, file ->
            currentCoroutineContext().ensureActive()
            if (!file.accessible) {
                output.add(file.copy(status = VerificationStatus.INACCESSIBLE))
                return@forEachIndexed
            }

            val hashResult = hashFileSha256(Uri.parse(file.uriString)) { read ->
                onProgress(Progress(file.relativePath, idx + 1, files.size, read, file.sizeBytes))
            }

            val updated = hashResult.fold(
                onSuccess = { sha ->
                    val expected = expectedHashes[file.relativePath.lowercase()]
                    val status = when {
                        expected != null && !expected.equals(sha, ignoreCase = true) -> VerificationStatus.MISMATCH
                        else -> VerificationStatus.VERIFIED
                    }
                    file.copy(sha256 = sha, status = status)
                },
                onFailure = {
                    file.copy(status = VerificationStatus.INACCESSIBLE)
                }
            )
            output.add(updated)
        }
        return output
    }

    fun evaluateOverallStatus(files: List<ScannedGameFile>, missingItems: List<String>): VerificationStatus {
        if (missingItems.isNotEmpty()) return VerificationStatus.MISSING
        if (files.any { it.status == VerificationStatus.MISMATCH }) return VerificationStatus.MISMATCH
        if (files.any { it.status == VerificationStatus.INACCESSIBLE || !it.accessible }) {
            return VerificationStatus.INACCESSIBLE
        }
        val hashed = files.count { it.sha256 != null }
        return when {
            hashed == 0 -> VerificationStatus.UNVERIFIED
            hashed < files.size -> VerificationStatus.PARTIAL
            else -> VerificationStatus.VERIFIED
        }
    }
}
