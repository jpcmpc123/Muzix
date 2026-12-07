package com.maxrave.simpmusic.utils

/**
 * Validates and normalizes [relativePath] from a ZIP entry, rejecting Zip Slip path-traversal
 * patterns (empty entries, leading slashes, Windows drive prefixes, null bytes, or `..` segments).
 * Returns a normalized `/`-separated relative path or `null` when unsafe.
 */
internal fun sanitizeSafeZipRelativePath(relativePath: String): String? {
    val normalized = relativePath.replace('\\', '/')
    if (normalized.isBlank() ||
        normalized.contains('\u0000') ||
        normalized.startsWith("/") ||
        (normalized.length >= 2 && normalized[1] == ':')
    ) {
        return null
    }
    val segments = normalized.split('/')
    if (segments.any { it == ".." || it == "." || it.isEmpty() }) {
        return null
    }
    return segments.joinToString("/")
}
