package com.maxrave.simpmusic.utils

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ZipSlipGuardTest {
    @Test
    fun resolveSafeZipTargetAllowsNormalRelativePaths() {
        val baseDir = createTempDirectory("zip-slip-test").toFile()
        try {
            val direct = resolveSafeZipTarget(baseDir, "database.db")
            assertNotNull(direct)
            assertEquals(File(baseDir.canonicalFile, "database.db"), direct)

            val nested = resolveSafeZipTarget(baseDir, "files/downloads/track.opus")
            assertNotNull(nested)
            assertEquals(File(baseDir.canonicalFile, "files/downloads/track.opus"), nested)
        } finally {
            baseDir.deleteRecursively()
        }
    }

    @Test
    fun resolveSafeZipTargetRejectsTraversalAndAbsolutePaths() {
        val baseDir = createTempDirectory("zip-slip-test").toFile()
        try {
            assertNull(resolveSafeZipTarget(baseDir, "../outside.db"))
            assertNull(resolveSafeZipTarget(baseDir, "sub/../../outside.db"))
            assertNull(resolveSafeZipTarget(baseDir, "..\\..\\Windows\\system32\\cmd.exe"))
            assertNull(resolveSafeZipTarget(baseDir, "/etc/passwd"))
            assertNull(resolveSafeZipTarget(baseDir, "\\Windows\\win.ini"))
            assertNull(resolveSafeZipTarget(baseDir, "C:secret.txt"))
            assertNull(resolveSafeZipTarget(baseDir, ""))
            assertNull(resolveSafeZipTarget(baseDir, "   "))
        } finally {
            baseDir.deleteRecursively()
        }
    }
}
