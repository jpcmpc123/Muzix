package com.maxrave.simpmusic.utils

internal sealed interface ApkResumePlan {
    data class ResumeAppend(
        val startOffsetBytes: Long,
        val totalBytes: Long,
    ) : ApkResumePlan

    data class RestartFromZero(
        val totalBytes: Long,
    ) : ApkResumePlan

    data class AlreadyComplete(
        val totalBytes: Long,
    ) : ApkResumePlan

    data object ResetAndRetry : ApkResumePlan
}

/**
 * Computes a stable, version-scoped `.part` filename so partial downloads from an older release
 * (which share the same generic APK filename such as `Muzix-full-arm64-v8a-release.apk`) never
 * collide with or corrupt a newer release's download.
 */
internal fun versionedApkPartFileName(
    safeApkName: String,
    downloadUrl: String,
    expectedSha256: String?,
    expectedSizeBytes: Long,
): String {
    val fingerprintSource =
        if (!expectedSha256.isNullOrBlank()) {
            expectedSha256.lowercase()
        } else {
            "$downloadUrl|$expectedSizeBytes"
        }
    val hash =
        fingerprintSource
            .fold(0x811c9dc5u) { acc, ch -> (acc xor ch.code.toUInt()) * 0x01000193u }
            .toString(16)
            .padStart(8, '0')
    return "$safeApkName.$hash.part"
}

/**
 * Parses total byte size from an HTTP `Content-Range` header (e.g. `bytes 1024-4095/45070532`
 * or an unsatisfied range carrying `/45070532`). Returns null if absent or unknown.
 */
internal fun parseContentRangeTotalBytes(contentRange: String?): Long? {
    if (contentRange.isNullOrBlank()) return null
    val totalPart = contentRange.substringAfter('/', missingDelimiterValue = "").trim()
    if (totalPart.isEmpty() || totalPart == "*") return null
    return totalPart.toLongOrNull()?.takeIf { it > 0L }
}

/**
 * Resolves how an HTTP response should be written onto an existing `.part` file.
 */
internal fun resolveApkDownloadResumePlan(
    httpCode: Int,
    existingBytes: Long,
    contentLength: Long,
    contentRange: String?,
    expectedSizeBytes: Long,
): ApkResumePlan {
    val rangeTotal = parseContentRangeTotalBytes(contentRange)
    val effectiveExpected = rangeTotal ?: expectedSizeBytes.takeIf { it > 0L } ?: 0L
    return when (httpCode) {
        206 -> {
            if (existingBytes <= 0L) {
                val total = rangeTotal ?: contentLength.takeIf { it > 0L } ?: effectiveExpected
                ApkResumePlan.RestartFromZero(totalBytes = total)
            } else {
                val total =
                    rangeTotal
                        ?: contentLength.takeIf { it > 0L }?.let { existingBytes + it }
                        ?: effectiveExpected
                ApkResumePlan.ResumeAppend(
                    startOffsetBytes = existingBytes,
                    totalBytes = total,
                )
            }
        }

        200 -> {
            val total = contentLength.takeIf { it > 0L } ?: effectiveExpected
            ApkResumePlan.RestartFromZero(totalBytes = total)
        }

        416 -> {
            if (existingBytes > 0L && effectiveExpected > 0L && existingBytes == effectiveExpected) {
                ApkResumePlan.AlreadyComplete(totalBytes = effectiveExpected)
            } else {
                ApkResumePlan.ResetAndRetry
            }
        }

        else -> ApkResumePlan.ResetAndRetry
    }
}

/**
 * Returns true when an APK download failure is a transient transport/socket error worth retrying
 * with HTTP `Range` resumption rather than failing immediately.
 */
internal fun isRetryableApkDownloadError(error: Throwable?): Boolean {
    var current = error
    var depth = 0
    while (current != null && depth < 8) {
        val name = current::class.simpleName.orEmpty()
        if (name == "SocketTimeoutException" ||
            name == "ConnectException" ||
            name == "SocketException" ||
            name == "EOFException" ||
            name == "InterruptedIOException" ||
            name == "SSLException" ||
            name == "UnknownHostException" ||
            name == "StreamResetException"
        ) {
            return true
        }
        val msg = current.message.orEmpty()
        if (msg.contains("timeout", ignoreCase = true) ||
            msg.contains("timed out", ignoreCase = true) ||
            msg.contains("connection reset", ignoreCase = true) ||
            msg.contains("unexpected end of stream", ignoreCase = true) ||
            msg.contains("software caused connection abort", ignoreCase = true)
        ) {
            return true
        }
        current = current.cause
        depth++
    }
    return false
}
