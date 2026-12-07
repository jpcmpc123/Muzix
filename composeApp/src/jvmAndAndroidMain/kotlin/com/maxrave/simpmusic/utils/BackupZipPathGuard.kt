package com.maxrave.simpmusic.utils

import java.io.File

/**
 * Resolves [relativePath] under [baseDir] while rejecting Zip Slip path-traversal entries
 * (such as `../`, leading slashes, drive prefixes, or normalized targets escaping [baseDir]).
 */
internal fun resolveSafeZipTarget(
    baseDir: File,
    relativePath: String,
): File? {
    val normalized = relativePath.replace('\\', '/')
    if (normalized.isBlank() ||
        normalized.startsWith("/") ||
        normalized.split('/').any { it == ".." } ||
        (normalized.length >= 2 && normalized[1] == ':')
    ) {
        return null
    }
    val baseCanonical = baseDir.canonicalFile
    val targetCanonical = File(baseCanonical, normalized).canonicalFile
    val basePrefix =
        baseCanonical.path.let { path ->
            if (path.endsWith(File.separator)) path else path + File.separator
        }
    return if (targetCanonical.path.startsWith(basePrefix)) targetCanonical else null
}
