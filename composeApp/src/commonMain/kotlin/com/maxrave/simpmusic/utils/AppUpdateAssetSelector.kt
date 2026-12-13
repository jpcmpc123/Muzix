package com.maxrave.simpmusic.utils

import com.maxrave.domain.data.model.update.ReleaseAsset
import com.maxrave.domain.data.model.update.UpdateData
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.simpmusic.BuildKonfig
import com.maxrave.simpmusic.Platform
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

private val ALLOWED_UPDATE_HOSTS =
    setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )

/**
 * Resolves whether automatic startup update checks are enabled.
 * Explicit user choices always win; unset defaults to enabled on full builds and opt-in (off) on FOSS builds.
 */
internal fun resolveAutoCheckForUpdates(
    storedValue: String?,
    isFullBuild: Boolean = BuildKonfig.isFullBuild,
): Boolean =
    when (storedValue) {
        DataStoreManager.TRUE -> true
        DataStoreManager.FALSE -> false
        else -> isFullBuild
    }

/**
 * Picks the smallest matching `.apk` release asset for the device's ABI list, filtering by build
 * variant (`-foss-` vs `-full-`) when available and falling back to a universal APK if needed.
 */
internal fun selectBestApkAsset(
    assets: List<ReleaseAsset>,
    supportedAbis: List<String>,
    preferFoss: Boolean = !BuildKonfig.isFullBuild,
): ReleaseAsset? {
    val apkAssets =
        assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) &&
                isAllowedUpdateDownloadUrl(it.downloadUrl)
        }
    if (apkAssets.isEmpty()) return null

    val variantMarker = if (preferFoss) "-foss-" else "-full-"
    val variantAssets = apkAssets.filter { variantMarker in it.name.lowercase() }
    val candidates = variantAssets.ifEmpty { apkAssets }

    for (abi in supportedAbis) {
        val normalizedAbi = abi.trim().lowercase()
        if (normalizedAbi.isEmpty()) continue
        val exactMatch =
            candidates.firstOrNull { asset ->
                val lower = asset.name.lowercase()
                "-$normalizedAbi-" in lower || "-$normalizedAbi." in lower
            }
        if (exactMatch != null) return exactMatch
    }

    return candidates.firstOrNull { "universal" in it.name.lowercase() }
        ?: candidates.singleOrNull()
}

internal fun isDesktopAssetForOs(
    assetName: String,
    desktopOsName: String,
): Boolean {
    val lowerName = assetName.lowercase()
    val lowerOs = desktopOsName.lowercase()
    return when {
        "win" in lowerOs && "mac" !in lowerOs ->
            lowerName.endsWith(".msi") ||
                lowerName.endsWith(".exe") ||
                ("-windows-" in lowerName && lowerName.endsWith(".zip"))

        "mac" in lowerOs || "darwin" in lowerOs ->
            lowerName.endsWith(".dmg") ||
                ("-macos-" in lowerName && lowerName.endsWith(".zip"))

        "linux" in lowerOs ->
            lowerName.endsWith(".appimage") ||
                lowerName.endsWith(".deb") ||
                lowerName.endsWith(".rpm") ||
                ("-linux-" in lowerName && lowerName.endsWith(".tar.gz"))

        else ->
            lowerName.endsWith(".msi") ||
                lowerName.endsWith(".exe") ||
                lowerName.endsWith(".dmg") ||
                lowerName.endsWith(".appimage") ||
                lowerName.endsWith(".deb") ||
                lowerName.endsWith(".rpm") ||
                ("-portable.zip" in lowerName)
    }
}

/**
 * Selects the newest non-draft, non-prerelease GitHub release that actually ships binaries for
 * [platform]. Desktop-only releases (e.g., `desktop-v1.0.84` with `.msi`/`.zip`) are ignored by
 * Android, and Android-only releases (`.apk` only) are ignored by Desktop.
 */
internal fun selectLatestUpdateForPlatform(
    releasesJson: String,
    platform: Platform,
    desktopOsName: String = "",
): UpdateData? {
    val root = runCatching { Json.parseToJsonElement(releasesJson) }.getOrNull() ?: return null
    val releaseObjects: List<JsonObject> =
        when (root) {
            is JsonArray -> root.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
            is JsonObject -> listOf(root)
            else -> emptyList()
        }

    for (obj in releaseObjects) {
        if (obj["draft"]?.jsonPrimitive?.booleanOrNull == true) continue
        if (obj["prerelease"]?.jsonPrimitive?.booleanOrNull == true) continue
        val tagName = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: continue

        val allAssets =
            obj["assets"]
                ?.jsonArray
                ?.mapNotNull { element ->
                    val assetObj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
                    val name = assetObj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val downloadUrl = assetObj["browser_download_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val sizeBytes = assetObj["size"]?.jsonPrimitive?.longOrNull ?: 0L
                    val digestRaw = assetObj["digest"]?.jsonPrimitive?.contentOrNull
                    val sha256 =
                        digestRaw
                            ?.substringAfter("sha256:", missingDelimiterValue = "")
                            ?.takeIf { it.length == 64 }
                    ReleaseAsset(
                        name = name,
                        downloadUrl = downloadUrl,
                        sizeBytes = sizeBytes,
                        sha256 = sha256,
                    )
                }.orEmpty()

        val platformAssets =
            when (platform) {
                Platform.Android -> allAssets.filter { it.name.endsWith(".apk", ignoreCase = true) }
                Platform.Desktop -> allAssets.filter { isDesktopAssetForOs(it.name, desktopOsName) }
                Platform.iOS -> allAssets.filter { it.name.endsWith(".ipa", ignoreCase = true) }
            }
        if (platformAssets.isEmpty()) continue

        return UpdateData(
            tagName = tagName,
            releaseTime = obj["published_at"]?.jsonPrimitive?.contentOrNull,
            body = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            releaseUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull,
            assets = platformAssets,
        )
    }
    return null
}

/**
 * Ensures in-app update downloads only fetch over HTTPS from official GitHub hosts.
 */
internal fun isAllowedUpdateDownloadUrl(url: String): Boolean {
    val trimmed = url.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true)) return false
    val host =
        trimmed
            .substringAfter("://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore(':')
            .lowercase()
    return host in ALLOWED_UPDATE_HOSTS
}

/**
 * Formats byte counts cleanly across all locales without relying on platform `String.format`.
 */
internal fun formatBytesLabel(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val tenthsMb = (bytes * 10L) / (1024L * 1024L)
    val whole = tenthsMb / 10L
    val frac = tenthsMb % 10L
    return "$whole.$frac MB"
}
