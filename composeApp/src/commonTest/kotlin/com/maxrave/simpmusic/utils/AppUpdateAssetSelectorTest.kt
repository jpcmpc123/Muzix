package com.maxrave.simpmusic.utils

import com.maxrave.domain.data.model.update.ReleaseAsset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppUpdateAssetSelectorTest {
    private val sampleAssets =
        listOf(
            ReleaseAsset(
                name = "Muzix-full-armeabi-v7a-release.apk",
                downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.32/Muzix-full-armeabi-v7a-release.apk",
                sizeBytes = 42_211_491L,
                sha256 = "2463fff468efb1452f6d2377a9f3370bb5a66b284f2a0abe7116858dbc7e3494",
            ),
            ReleaseAsset(
                name = "Muzix-full-arm64-v8a-release.apk",
                downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.32/Muzix-full-arm64-v8a-release.apk",
                sizeBytes = 44_370_000L,
                sha256 = "03d8b35bdcd69162f4b7d9b7c62d7cd6d8247b65b5c35416cc8d0230364f5c9f",
            ),
            ReleaseAsset(
                name = "Muzix-full-x86_64-release.apk",
                downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.32/Muzix-full-x86_64-release.apk",
                sizeBytes = 50_231_322L,
            ),
            ReleaseAsset(
                name = "Muzix-full-universal-release.apk",
                downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.32/Muzix-full-universal-release.apk",
                sizeBytes = 105_550_691L,
            ),
        )

    @Test
    fun `selectBestApkAsset chooses device primary ABI first`() {
        val picked = selectBestApkAsset(sampleAssets, listOf("arm64-v8a", "armeabi-v7a"))
        assertNotNull(picked)
        assertEquals("Muzix-full-arm64-v8a-release.apk", picked.name)
    }

    @Test
    fun `selectBestApkAsset picks secondary ABI when primary has no exact APK`() {
        val picked = selectBestApkAsset(sampleAssets, listOf("riscv64", "armeabi-v7a"))
        assertNotNull(picked)
        assertEquals("Muzix-full-armeabi-v7a-release.apk", picked.name)
    }

    @Test
    fun `selectBestApkAsset falls back to universal APK when no ABI matches`() {
        val picked = selectBestApkAsset(sampleAssets, listOf("mips64"))
        assertNotNull(picked)
        assertEquals("Muzix-full-universal-release.apk", picked.name)
    }

    @Test
    fun `selectBestApkAsset rejects non-GitHub or non-HTTPS download URLs`() {
        val untrusted =
            listOf(
                ReleaseAsset(
                    name = "Muzix-full-arm64-v8a-release.apk",
                    downloadUrl = "http://github.com/jpcmpc123/Muzix/releases/download/v1.0.32/app.apk",
                ),
                ReleaseAsset(
                    name = "Muzix-full-universal-release.apk",
                    downloadUrl = "https://evil.example.com/app.apk",
                ),
            )
        assertNull(selectBestApkAsset(untrusted, listOf("arm64-v8a")))
        assertTrue(isAllowedUpdateDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
        assertTrue(isAllowedUpdateDownloadUrl("https://release-assets.githubusercontent.com/456"))
        assertFalse(isAllowedUpdateDownloadUrl("https://github.com.evil.test/app.apk"))
    }

    @Test
    fun `formatBytesLabel renders megabytes with one decimal place`() {
        assertEquals("42.3 MB", formatBytesLabel(44_370_000L))
        assertEquals("0 MB", formatBytesLabel(0L))
    }

    @Test
    fun `selectLatestUpdateForPlatform separates desktop-only and android releases`() {
        val releasesJson =
            """
            [
              {
                "tag_name": "desktop-v1.0.85",
                "draft": true,
                "prerelease": false,
                "published_at": "2026-12-06T22:00:00Z",
                "html_url": "https://github.com/jpcmpc123/Muzix/releases/tag/desktop-v1.0.85",
                "body": "Draft",
                "assets": [
                  {
                    "name": "Muzix-1.0.85-windows-x64.msi",
                    "browser_download_url": "https://github.com/jpcmpc123/Muzix/releases/download/desktop-v1.0.85/Muzix-1.0.85-windows-x64.msi",
                    "size": 230000000
                  }
                ]
              },
              {
                "tag_name": "desktop-v1.0.84",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-12-06T21:00:00Z",
                "html_url": "https://github.com/jpcmpc123/Muzix/releases/tag/desktop-v1.0.84",
                "body": "Windows only release",
                "assets": [
                  {
                    "name": "Muzix-1.0.84-windows-x64.msi",
                    "browser_download_url": "https://github.com/jpcmpc123/Muzix/releases/download/desktop-v1.0.84/Muzix-1.0.84-windows-x64.msi",
                    "size": 232860290
                  }
                ]
              },
              {
                "tag_name": "v1.0.82",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-12-06T18:00:00Z",
                "html_url": "https://github.com/jpcmpc123/Muzix/releases/tag/v1.0.82",
                "body": "Android release",
                "assets": [
                  {
                    "name": "Muzix-full-arm64-v8a-release.apk",
                    "browser_download_url": "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.82/Muzix-full-arm64-v8a-release.apk",
                    "size": 44873923
                  }
                ]
              }
            ]
            """.trimIndent()

        val androidUpdate = selectLatestUpdateForPlatform(releasesJson, com.maxrave.simpmusic.Platform.Android)
        assertNotNull(androidUpdate)
        assertEquals("v1.0.82", androidUpdate.tagName)
        assertEquals(1, androidUpdate.assets.size)
        assertTrue(androidUpdate.assets.first().name.endsWith(".apk"))

        val windowsUpdate =
            selectLatestUpdateForPlatform(
                releasesJson,
                com.maxrave.simpmusic.Platform.Desktop,
                desktopOsName = "Windows 10",
            )
        assertNotNull(windowsUpdate)
        assertEquals("desktop-v1.0.84", windowsUpdate.tagName)
        assertTrue(windowsUpdate.assets.first().name.endsWith(".msi"))

        val macUpdate =
            selectLatestUpdateForPlatform(
                releasesJson,
                com.maxrave.simpmusic.Platform.Desktop,
                desktopOsName = "Mac OS X",
            )
        assertNull(macUpdate)
    }

    @Test
    fun `isNewerRelease handles desktop-v and windows-v tag prefixes`() {
        assertTrue(isNewerRelease(current = "1.0.83", tag = "desktop-v1.0.84"))
        assertTrue(isNewerRelease(current = "1.0.83", tag = "windows-v1.0.84"))
        assertFalse(isNewerRelease(current = "1.0.84", tag = "desktop-v1.0.84"))
        assertFalse(isNewerRelease(current = "1.0.84", tag = "windows-v1.0.83"))
    }

    @Test
    fun `selectBestApkAsset separates full and foss assets when both exist in the same release`() {
        val mixedAssets =
            listOf(
                // Alphabetically, -foss- appears before -full- in GitHub release assets
                ReleaseAsset(
                    name = "Muzix-foss-arm64-v8a-release.apk",
                    downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.98/Muzix-foss-arm64-v8a-release.apk",
                ),
                ReleaseAsset(
                    name = "Muzix-foss-universal-release.apk",
                    downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.98/Muzix-foss-universal-release.apk",
                ),
                ReleaseAsset(
                    name = "Muzix-full-arm64-v8a-release.apk",
                    downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.98/Muzix-full-arm64-v8a-release.apk",
                ),
                ReleaseAsset(
                    name = "Muzix-full-universal-release.apk",
                    downloadUrl = "https://github.com/jpcmpc123/Muzix/releases/download/v1.0.98/Muzix-full-universal-release.apk",
                ),
            )

        val pickedForFull = selectBestApkAsset(mixedAssets, listOf("arm64-v8a"), preferFoss = false)
        assertNotNull(pickedForFull)
        assertEquals("Muzix-full-arm64-v8a-release.apk", pickedForFull.name)

        val pickedForFoss = selectBestApkAsset(mixedAssets, listOf("arm64-v8a"), preferFoss = true)
        assertNotNull(pickedForFoss)
        assertEquals("Muzix-foss-arm64-v8a-release.apk", pickedForFoss.name)

        val pickedFullFallback = selectBestApkAsset(mixedAssets, listOf("riscv64"), preferFoss = false)
        assertNotNull(pickedFullFallback)
        assertEquals("Muzix-full-universal-release.apk", pickedFullFallback.name)

        val pickedFossFallback = selectBestApkAsset(mixedAssets, listOf("riscv64"), preferFoss = true)
        assertNotNull(pickedFossFallback)
        assertEquals("Muzix-foss-universal-release.apk", pickedFossFallback.name)
    }

    @Test
    fun `resolveAutoCheckForUpdates defaults to on for full and opt-in off for foss while honoring explicit preference`() {
        assertTrue(resolveAutoCheckForUpdates(storedValue = null, isFullBuild = true))
        assertFalse(resolveAutoCheckForUpdates(storedValue = null, isFullBuild = false))

        assertTrue(resolveAutoCheckForUpdates(storedValue = "TRUE", isFullBuild = false))
        assertFalse(resolveAutoCheckForUpdates(storedValue = "FALSE", isFullBuild = true))
    }
}
