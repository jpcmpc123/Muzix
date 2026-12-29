package com.maxrave.simpmusic.expect.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import com.maxrave.domain.data.model.metadata.Lyrics
import com.maxrave.domain.data.model.streams.TimeLine
import com.maxrave.media3.ui.MediaPlayerView
import com.maxrave.media3.ui.MediaPlayerViewWithSubtitle
import com.maxrave.simpmusic.extension.findActivity
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.ui.theme.typo

@Composable
actual fun MediaPlayerView(
    url: String,
    modifier: Modifier,
    cropToBounds: Boolean,
    onFirstFrame: () -> Unit,
    useSharedHost: Boolean,
    showBlackShutter: Boolean,
    onDefinitiveUrlFailure: (String) -> Unit,
) {
    MediaPlayerView(
        modifier = modifier,
        context = LocalContext.current,
        density = LocalDensity.current,
        url = url,
        screenSize = getScreenSizeInfo(),
        cropToBounds = cropToBounds,
        onFirstFrame = onFirstFrame,
        useSharedHost = useSharedHost,
        showBlackShutter = showBlackShutter,
        onDefinitiveUrlFailure = onDefinitiveUrlFailure,
    )
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
actual fun AnimatedArtworkHostWarmupEffect(
    isOpen: Boolean,
    url: String?,
) {
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(isOpen, url) {
        if (isOpen && !url.isNullOrBlank()) {
            val koin = org.koin.mp.KoinPlatform.getKoin()
            val cache =
                koin.getOrNull<androidx.media3.datasource.cache.SimpleCache>(
                    org.koin.core.qualifier.named(com.maxrave.common.Config.CANVAS_CACHE),
                )
            val preloader = koin.getOrNull<com.maxrave.domain.repository.AnimatedArtworkPreloader>()
            if (cache != null) {
                com.maxrave.media3.ui.AnimatedArtworkPlayerHost.warmup(
                    context = context,
                    canvasCache = cache,
                    preloader = preloader,
                    url = url,
                )
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
actual fun suspendAnimatedArtworkHost() {
    com.maxrave.media3.ui.AnimatedArtworkPlayerHost.suspendToIdle()
}

// Fully qualified: the media3-ui helper shares this function's name and signature.
@Composable
actual fun rememberVideoAspectRatio(playerName: String): Float? = com.maxrave.media3.ui.rememberVideoAspectRatio(playerName)

@Composable
actual fun MediaPlayerViewWithSubtitle(
    modifier: Modifier,
    playerName: String,
    shouldPip: Boolean,
    shouldShowSubtitle: Boolean,
    shouldScaleDownSubtitle: Boolean,
    isInPipMode: Boolean,
    timelineState: TimeLine,
    lyricsData: Lyrics?,
    translatedLyricsData: Lyrics?,
    mainTextStyle: TextStyle,
    translatedTextStyle: TextStyle,
) {
    MediaPlayerViewWithSubtitle(
        playerName = playerName,
        modifier = modifier,
        shouldShowSubtitle = shouldShowSubtitle,
        shouldPip = shouldPip,
        shouldScaleDownSubtitle = shouldScaleDownSubtitle,
        timelineState = timelineState,
        lyricsData = lyricsData,
        translatedLyricsData = translatedLyricsData,
        context = LocalContext.current,
        activity = LocalActivity.current as? ComponentActivity ?: LocalContext.current.findActivity(),
        isInPipMode = isInPipMode,
        mainTextStyle = typo().bodyLarge,
        translatedTextStyle = typo().bodyMedium,
    )
}