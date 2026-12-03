package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.model.streams.TimeLine
import com.maxrave.domain.mediaservice.handler.SimpleMediaState

internal fun reduceTimelineForMediaState(
    current: TimeLine,
    mediaState: SimpleMediaState,
    wantsToPlay: Boolean,
    playerDurationMs: Long,
    readyProgressMs: Long,
    bufferedPositionMs: Long,
): TimeLine =
    when (mediaState) {
        is SimpleMediaState.Buffering -> {
            current.copy(loading = wantsToPlay)
        }

        SimpleMediaState.Initial -> {
            current.copy(loading = wantsToPlay)
        }

        SimpleMediaState.Ended -> {
            // Park at the end of the track rather than at -1. The only formatter
            // for these fields renders any negative as "NA:NA", and nothing here
            // is guaranteed to follow: at the end of the queue the player simply
            // stays ended, so a -1 written here stays on screen. Worse, the
            // Progress branch below ignores negative values and the Loading
            // branch restores `total` without touching `current`, which is how
            // the player ends up showing a correct duration next to "NA:NA".
            current.copy(
                current = current.total.coerceAtLeast(0L),
                bufferedPercent = 0,
                loading = false,
            )
        }

        is SimpleMediaState.Loading -> {
            current.copy(
                bufferedPercent = mediaState.bufferedPercentage,
                total = mediaState.duration.takeIf { it > 0L } ?: current.total,
                loading = wantsToPlay,
            )
        }

        is SimpleMediaState.Ready -> {
            // A Ready carrying neither a duration nor any progress
            // is a track that never loaded a single byte: the
            // player adapter reports READY for a dead load too
            // (its READY and PAUSED states both surface as
            // STATE_READY, with duration still TIME_UNSET).
            // Only keep loading=true when playback is actually wanted
            // (`wantsToPlay`); a paused player must stay paused rather
            // than trapping the UI in an endless spinner.
            val actuallyReady =
                !wantsToPlay ||
                    readyProgressMs > 0L ||
                    (mediaState.duration > 0L && bufferedPositionMs > readyProgressMs)
            current.copy(
                current = readyProgressMs,
                loading = !actuallyReady,
                total = mediaState.duration.takeIf { d -> d > 0L } ?: current.total,
            )
        }

        is SimpleMediaState.Progress -> {
            val currentTotal = current.total
            val hasLength = currentTotal > 0L || current.isLive
            val newTotal = playerDurationMs.takeIf { d -> d > 0L } ?: currentTotal
            current.copy(
                total = newTotal,
                current = mediaState.progress,
                loading =
                    when {
                        !wantsToPlay -> false
                        mediaState.progress > 0L || current.isLive -> !hasLength
                        else -> current.loading
                    },
            )
        }
    }
