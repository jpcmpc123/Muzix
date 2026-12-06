package com.maxrave.simpmusic.utils

import com.maxrave.domain.data.model.browse.album.Track

/**
 * Formats total track duration from [tracks] (or falls back to [fallbackRawLength] from YouTube
 * Music metadata when individual track durations are unavailable).
 *
 * Examples (PT-BR):
 *  - 2520s -> "42 min"
 *  - 4440s -> "1 h 14 min"
 *  - 7200s -> "2 h"
 *  - 35s   -> "< 1 min"
 */
internal fun formatCollectionDurationLabel(
    tracks: List<Track>,
    fallbackRawLength: String?,
    hoursShort: String,
    minutesShort: String,
): String? {
    val totalSeconds = tracks.sumOf { (it.durationSeconds ?: 0).coerceAtLeast(0) }
    if (totalSeconds > 0) {
        return formatTotalSecondsShort(
            totalSeconds = totalSeconds,
            hoursShort = hoursShort,
            minutesShort = minutesShort,
        )
    }
    return fallbackRawLength
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}

internal fun formatTotalSecondsShort(
    totalSeconds: Int,
    hoursShort: String,
    minutesShort: String,
): String? {
    if (totalSeconds <= 0) return null
    val totalMinutes = totalSeconds / 60
    if (totalMinutes <= 0) return "< 1 $minutesShort"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "$hours $hoursShort $minutes $minutesShort"
        hours > 0 -> "$hours $hoursShort"
        else -> "$minutes $minutesShort"
    }
}

internal fun buildCollectionMetadataSubtitle(
    vararg parts: String?,
): String =
    parts
        .asSequence()
        .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
        .joinToString(separator = " • ")
