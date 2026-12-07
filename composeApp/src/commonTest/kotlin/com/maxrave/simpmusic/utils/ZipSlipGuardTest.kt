package com.maxrave.simpmusic.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ZipSlipGuardTest {
    @Test
    fun sanitizeSafeZipRelativePathAllowsNormalRelativePaths() {
        assertEquals("database.db", sanitizeSafeZipRelativePath("database.db"))
        assertEquals("files/downloads/track.opus", sanitizeSafeZipRelativePath("files/downloads/track.opus"))
        assertEquals("files/downloads/track.opus", sanitizeSafeZipRelativePath("files\\downloads\\track.opus"))
    }

    @Test
    fun sanitizeSafeZipRelativePathRejectsTraversalAndAbsolutePaths() {
        assertNull(sanitizeSafeZipRelativePath("../outside.db"))
        assertNull(sanitizeSafeZipRelativePath("sub/../../outside.db"))
        assertNull(sanitizeSafeZipRelativePath("..\\..\\Windows\\system32\\cmd.exe"))
        assertNull(sanitizeSafeZipRelativePath("./secret.db"))
        assertNull(sanitizeSafeZipRelativePath("/etc/passwd"))
        assertNull(sanitizeSafeZipRelativePath("\\Windows\\win.ini"))
        assertNull(sanitizeSafeZipRelativePath("C:secret.txt"))
        assertNull(sanitizeSafeZipRelativePath("foo\u0000bar.db"))
        assertNull(sanitizeSafeZipRelativePath(""))
        assertNull(sanitizeSafeZipRelativePath("   "))
    }
}
