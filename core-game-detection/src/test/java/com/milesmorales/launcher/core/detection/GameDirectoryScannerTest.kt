package com.milesmorales.launcher.core.detection

import com.milesmorales.launcher.core.model.CompatibilityLevel
import com.milesmorales.launcher.core.model.ScannedGameFile
import com.milesmorales.launcher.core.model.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameDirectoryScannerTest {

    @Test
    fun detectsExecutableAndAssetArchive() {
        val result = GameDirectoryScanner.evaluateEntries(
            treeUri = "content://test/root",
            rootName = "MilesMoralesPC",
            directories = listOf("asset_archive", "Movies"),
            files = listOf(
                ScannedGameFile("MilesMorales.exe", "MilesMorales.exe", 68_000_000L, "u1", true, true),
                ScannedGameFile("asset_archive/toc", "toc", 18_000_000L, "u2", true, true)
            )
        )
        assertTrue(result.executableDetected)
        assertTrue(result.missingRequiredItems.isEmpty())
        assertEquals(VerificationStatus.UNVERIFIED, result.verificationStatus)
    }

    @Test
    fun flagsMissingExecutableAndAssetArchive() {
        val result = GameDirectoryScanner.evaluateEntries(
            treeUri = "content://test/bad",
            rootName = "Incomplete",
            directories = emptyList(),
            files = listOf(
                ScannedGameFile("readme.txt", "readme.txt", 128L, "u3", false, true)
            )
        )
        assertFalse(result.executableDetected)
        assertEquals(CompatibilityLevel.UNSUPPORTED, result.compatibilityLevel)
        assertEquals(VerificationStatus.MISSING, result.verificationStatus)
        assertTrue(result.missingRequiredItems.contains("MilesMorales.exe"))
        assertTrue(result.missingRequiredItems.contains("asset_archive/"))
    }
}
