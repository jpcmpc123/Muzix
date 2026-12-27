package com.maxrave.simpmusic.utils

import java.io.EOFException
import java.net.SocketTimeoutException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class InAppUpdateResumeTest {
    @Test
    fun versionedPartFileNameDiffersAcrossReleasesEvenWithSameApkName() {
        val v126 =
            versionedApkPartFileName(
                safeApkName = "Muzix-full-arm64-v8a-release.apk",
                downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.126/Muzix-full-arm64-v8a-release.apk",
                expectedSha256 = null,
                expectedSizeBytes = 45_070_532L,
            )
        val v127 =
            versionedApkPartFileName(
                safeApkName = "Muzix-full-arm64-v8a-release.apk",
                downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.127/Muzix-full-arm64-v8a-release.apk",
                expectedSha256 = null,
                expectedSizeBytes = 45_070_532L,
            )
        assertTrue(v126.endsWith(".part"))
        assertTrue(v127.endsWith(".part"))
        assertNotEquals(v126, v127)
    }

    @Test
    fun resolveApkDownloadResumePlanHandles206PartialContentWithContentRange() {
        val plan =
            resolveApkDownloadResumePlan(
                httpCode = 206,
                existingBytes = 10_000_000L,
                contentLength = 35_070_532L,
                contentRange = "bytes 10000000-45070531/45070532",
                expectedSizeBytes = 45_070_532L,
            )
        assertEquals(ApkResumePlan.ResumeAppend(startOffsetBytes = 10_000_000L, totalBytes = 45_070_532L), plan)
    }

    @Test
    fun resolveApkDownloadResumePlanRestartsFromZeroOn200Ok() {
        val plan =
            resolveApkDownloadResumePlan(
                httpCode = 200,
                existingBytes = 10_000_000L,
                contentLength = 45_070_532L,
                contentRange = null,
                expectedSizeBytes = 45_070_532L,
            )
        assertEquals(ApkResumePlan.RestartFromZero(totalBytes = 45_070_532L), plan)
    }

    @Test
    fun resolveApkDownloadResumePlanDistinguishesCompleteVsInvalid416() {
        val complete =
            resolveApkDownloadResumePlan(
                httpCode = 416,
                existingBytes = 45_070_532L,
                contentLength = -1L,
                contentRange = "bytes */45070532",
                expectedSizeBytes = 45_070_532L,
            )
        assertEquals(ApkResumePlan.AlreadyComplete(totalBytes = 45_070_532L), complete)

        val invalid =
            resolveApkDownloadResumePlan(
                httpCode = 416,
                existingBytes = 50_000_000L,
                contentLength = -1L,
                contentRange = "bytes */45070532",
                expectedSizeBytes = 45_070_532L,
            )
        assertEquals(ApkResumePlan.ResetAndRetry, invalid)
    }

    @Test
    fun isRetryableApkDownloadErrorMatchesTransientIoOnly() {
        assertTrue(isRetryableApkDownloadError(SocketTimeoutException("timeout")))
        assertTrue(isRetryableApkDownloadError(EOFException("unexpected end of stream")))
        assertFalse(isRetryableApkDownloadError(IllegalArgumentException("Unsupported update URL")))
    }
}
