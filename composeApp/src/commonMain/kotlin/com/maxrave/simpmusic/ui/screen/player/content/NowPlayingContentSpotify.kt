@file:OptIn(ExperimentalMaterial3Api::class)

package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.Animatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.kmpalette.rememberPaletteState
import com.maxrave.common.Config.MAIN_PLAYER
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.ui.MediaPlayerView
import com.maxrave.simpmusic.expect.ui.MediaPlayerViewWithSubtitle
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.extension.elapsedLabel
import com.maxrave.simpmusic.extension.formatDuration
import com.maxrave.simpmusic.extension.lengthLabel
import com.maxrave.simpmusic.extension.mouseDragScroll
import com.maxrave.simpmusic.extension.getColorFromPalette
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import com.maxrave.simpmusic.extension.toReadableLyricsBackdrop
import com.maxrave.simpmusic.extension.toReadableLyricsCardColor
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.parseTimestampToMilliseconds
import com.maxrave.simpmusic.extension.smoothScrimBrush
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.component.LyricText
import com.maxrave.simpmusic.ui.component.AIBadge
import com.maxrave.simpmusic.ui.component.DescriptionView
import com.maxrave.simpmusic.ui.component.ExplicitBadge
import com.maxrave.simpmusic.ui.component.HeartCheckBox
import com.maxrave.simpmusic.ui.component.LyricsTranslationSourceText
import com.maxrave.simpmusic.ui.component.LyricsView
import com.maxrave.simpmusic.ui.component.PersistentMarqueeState
import com.maxrave.simpmusic.ui.component.PlayPauseButton
import com.maxrave.simpmusic.ui.component.PlayerControlLayout
import com.maxrave.simpmusic.ui.component.SmoothMarqueeText
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.component.rememberLyricLayoutDirection
import com.maxrave.simpmusic.ui.icon.AddCircleOutline
import com.maxrave.simpmusic.ui.icon.Check
import com.maxrave.simpmusic.ui.icon.CheckCircle
import com.maxrave.simpmusic.ui.icon.CommentOutline
import com.maxrave.simpmusic.ui.icon.Forward5
import com.maxrave.simpmusic.ui.icon.Fullscreen
import com.maxrave.simpmusic.ui.icon.Headphones
import com.maxrave.simpmusic.ui.icon.Info
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.MusicNote
import com.maxrave.simpmusic.ui.icon.PlayCircle
import com.maxrave.simpmusic.ui.icon.PlaylistAdd
import com.maxrave.simpmusic.ui.icon.QueueMusic
import com.maxrave.simpmusic.ui.icon.Replay5
import com.maxrave.simpmusic.ui.icon.Settings
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.Subtitles
import com.maxrave.simpmusic.ui.icon.SubtitlesOff
import com.maxrave.simpmusic.ui.screen.player.content.applemusic.AudioOutputSheetHost
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.blackMoreOverlay
import com.maxrave.simpmusic.ui.theme.overlay
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.LyricsProvider
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.artists
import simpmusic.composeapp.generated.resources.audio_output
import simpmusic.composeapp.generated.resources.comments
import simpmusic.composeapp.generated.resources.crossfading
import simpmusic.composeapp.generated.resources.description
import simpmusic.composeapp.generated.resources.like_and_dislike
import simpmusic.composeapp.generated.resources.line_synced
import simpmusic.composeapp.generated.resources.loading_lyrics
import simpmusic.composeapp.generated.resources.lyrics_preview
import simpmusic.composeapp.generated.resources.lyrics_provider_betterlyrics
import simpmusic.composeapp.generated.resources.lyrics_provider_lrc
import simpmusic.composeapp.generated.resources.lyrics_provider_simpmusic
import simpmusic.composeapp.generated.resources.lyrics_provider_youtube
import simpmusic.composeapp.generated.resources.now_playing_upper
import simpmusic.composeapp.generated.resources.offline_mode
import simpmusic.composeapp.generated.resources.playing_on_device
import simpmusic.composeapp.generated.resources.published_at
import simpmusic.composeapp.generated.resources.radio_mix_upper
import simpmusic.composeapp.generated.resources.switch_to_audio
import simpmusic.composeapp.generated.resources.switch_to_video
import simpmusic.composeapp.generated.resources.video_quality
import simpmusic.composeapp.generated.resources.reload_lyrics
import simpmusic.composeapp.generated.resources.rich_synced
import simpmusic.composeapp.generated.resources.show_lyrics
import simpmusic.composeapp.generated.resources.spotify_lyrics_provider
import simpmusic.composeapp.generated.resources.unsynced
import simpmusic.composeapp.generated.resources.view_count

// stripRichSyncTimestamps() lives in NowPlayingContentState.kt (same package) so both
// content styles share one copy.

/**
 * The original Spotify-inspired Now Playing UI, moved verbatim out of
 * [com.maxrave.simpmusic.ui.screen.player.NowPlayingScreenContent]. Reads only
 * [NowPlayingContentState] and calls back only through [NowPlayingContentActions].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingContentSpotify(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val screenInfo = getScreenSizeInfo()

    // Live timeline for the deferred artwork progress read further down: that
    // lambda runs at draw time, so this collection never recomposes the content
    // on a progress tick.
    val liveTimelineState = state.timelineFlow.collectAsStateWithLifecycle()

    val localDensity = LocalDensity.current
    val uriHandler = LocalUriHandler.current

    val isRepeatOne = state.controllerState.repeatState is RepeatState.One

    var showOutputSheet by rememberSaveable { mutableStateOf(false) }

    // Height
    var topAppBarHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var middleLayoutHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var infoLayoutHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var middleLayoutPaddingDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    val minimumPaddingDp by rememberSaveable {
        mutableIntStateOf(
            30,
        )
    }
    LaunchedEffect(
        topAppBarHeightDp,
        screenInfo,
        infoLayoutHeightDp,
        minimumPaddingDp,
    ) {
        if (topAppBarHeightDp > 0 && middleLayoutHeightDp > 0 && infoLayoutHeightDp > 0 && screenInfo.hDP > 0) {
            val result = (screenInfo.hDP - topAppBarHeightDp - middleLayoutHeightDp - infoLayoutHeightDp - minimumPaddingDp) / 2
            middleLayoutPaddingDp =
                if (result > minimumPaddingDp) {
                    result
                } else {
                    minimumPaddingDp
                }
        }
    }

    val toolbarThresholdPx =
        with(localDensity) {
            val dpTotal = topAppBarHeightDp + middleLayoutPaddingDp * 2 + middleLayoutHeightDp + (infoLayoutHeightDp / 2)
            if (dpTotal > 0) dpTotal.dp.toPx() else Float.MAX_VALUE
        }
    LaunchedEffect(state.isExpanded, toolbarThresholdPx) {
        snapshotFlow {
            state.isExpanded && state.mainScrollState.value > toolbarThresholdPx
        }.distinctUntilChanged().collect { showToolbar ->
            actions.onToolbarVisibilityChange(showToolbar)
        }
    }
    val isBelowFoldActive by remember(state.mainScrollState, state.isExpanded) {
        derivedStateOf { state.isExpanded && state.mainScrollState.value > 0 }
    }

    // Fullscreen overlay
    var showHideFullscreenOverlay by rememberSaveable {
        mutableStateOf(false)
    }
    var showVideoQualitySheet by remember {
        mutableStateOf(false)
    }
    val hasActiveFullscreenCanvas = !state.isVideoModeActive && state.screenData.fullscreenCanvas() != null

    LaunchedEffect(key1 = showHideFullscreenOverlay) {
        if (showHideFullscreenOverlay) {
            delay(3000)
            showHideFullscreenOverlay = false
        }
    }

    val spotifyBackdropColor =
        if (com.maxrave.simpmusic.ui.theme.LocalPureBlack.current) {
            Color.Black
        } else {
            PlayerBackdropColor
        }
    Box {
        Column(
            Modifier
                .verticalScroll(
                    state.mainScrollState,
                    enabled = state.isExpanded && (state.showControlLayout || !hasActiveFullscreenCanvas),
                )
                // Horizontal swipe is handled by the unified ArtworkPager below.
                // Spacers in this Column have no pointer input and don't block hits, so
                // drags fall through to the Pager.
                .then(
                    if (state.showHideMiddleLayout) {
                        Modifier
                            // The backdrop fills the whole scrollable content, then the gradient
                            // is drawn over just the first screen height. Using background() for
                            // the gradient instead would stretch it across the entire content,
                            // which is what made it run on forever while scrolling.
                            .background(spotifyBackdropColor)
                            .drawWithCache {
                                val gradientHeight = screenInfo.hPX.toFloat()
                                val area = Size(size.width, gradientHeight)
                                val paletteBrush =
                                    Brush.linearGradient(
                                        colors =
                                            listOf(
                                                state.startColor.value,
                                                state.endColor.value,
                                            ),
                                        start = state.gradientOffset.start,
                                        end = state.gradientOffset.end,
                                    )
                                val scrimBrush =
                                    smoothScrimBrush(
                                        from = spotifyBackdropColor.copy(alpha = 0f),
                                        to = spotifyBackdropColor,
                                        startY = 0f,
                                        // Reaches full opacity at 95% and is held there by Clamp,
                                        // same as the old `0.95f to PlayerBackdropColor` stop.
                                        endY = gradientHeight * 0.95f,
                                    )
                                onDrawBehind {
                                    // Palette gradient, keeping its diagonal angle.
                                    drawRect(
                                        brush = paletteBrush,
                                        size = area,
                                    )
                                    // Vertical fade to the backdrop colour, fully opaque from 90%
                                    // down, so the bottom edge meets the area underneath seamlessly
                                    // across the whole width. Adding the same colour as a stop to
                                    // the diagonal gradient above could not do that — it would only
                                    // arrive in one corner and leave a visible diagonal seam.
                                    drawRect(
                                        brush = scrimBrush,
                                        size = area,
                                    )
                                }
                            }
                    } else {
                        Modifier.background(Color.Black)
                    },
                ),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // === Unified ArtworkPager (Spotify-style swipe) ===
                // ONE HorizontalPager wraps both the fullscreen canvas backdrop AND the
                // centered square thumbnail. Both layers slide together as a single page
                // so when the user swipes during canvas mode, they see the next track's
                // thumbnail enter and the canvas exit in lockstep.
                val visualCacheRevision by
                    com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache.revision
                        .collectAsStateWithLifecycle()
                LeftToRight {
                    HorizontalPager(
                        state = state.artworkPagerState,
                        modifier =
                            Modifier
                                .height(screenInfo.hDP.dp)
                                .fillMaxWidth(),
                        beyondViewportPageCount = 1,
                        userScrollEnabled = !isRepeatOne && state.artworkQueue.isNotEmpty(),
                        key = { idx ->
                            val vid = state.artworkQueue.getOrNull(idx)?.videoId.orEmpty()
                            "artwork_${vid}_$idx"
                        },
                    ) { page ->
                        val pageTrack = state.artworkQueue.getOrNull(page)
                        val isCurrentArtworkPage = page == state.currentOrderIndex
                        // A canvas that fills the page; Apple Music's animated artwork is drawn separately (Layer 3).
                        val pageHasCanvas = isCurrentArtworkPage && !state.isVideoModeActive && state.screenData.fullscreenCanvas() != null
                        val pageAnimatedArtwork = state.screenData.canvasData?.takeIf { isCurrentArtworkPage && !state.isVideoModeActive && it.isAnimatedArtwork() }
                        val pageCachedAnimatedStill =
                            if (pageAnimatedArtwork == null && !pageHasCanvas && pageTrack != null) {
                                remember(pageTrack.videoId, visualCacheRevision) {
                                    com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache
                                        .getVisualForTrack(pageTrack.videoId)
                                }
                            } else {
                                null
                            }
                        val pageCachedSpotifyStill =
                            if (pageHasCanvas) {
                                remember(state.screenData.canvasData?.url, visualCacheRevision) {
                                    com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache
                                        .getSpotifyCanvasStill(state.screenData.canvasData?.url)
                                }
                            } else if (pageAnimatedArtwork == null && pageTrack != null) {
                                remember(pageTrack.videoId, visualCacheRevision) {
                                    com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache
                                        .getSpotifyCanvasStillForTrack(pageTrack.videoId)
                                }
                            } else {
                                null
                            }
                        val pageHasNeighborSpotifyCanvas =
                            !pageHasCanvas &&
                                pageAnimatedArtwork == null &&
                                pageTrack != null &&
                                (
                                    pageCachedSpotifyStill != null ||
                                        remember(pageTrack.videoId, visualCacheRevision) {
                                            com.maxrave.simpmusic.ui.screen.player.content.applemusic.AnimatedArtworkVisualCache
                                                .hasFullscreenCanvasForTrack(pageTrack.videoId)
                                        }
                                )

                        // Per-page palette state for the gradient backdrop.
                        // The bitmap is fed in by Layer 2's adjacent-thumbnail AsyncImage
                        // (onSuccess), so we use the SAME bitmap that's painted on screen —
                        // matches the outer Column's palette extraction characteristics.
                        val pagePaletteState = rememberPaletteState()
                        val pageStartColor =
                            remember(pageTrack?.videoId) {
                                Animatable(Color.Black)
                            }
                        LaunchedEffect(pagePaletteState, pageTrack?.videoId) {
                            snapshotFlow { pagePaletteState.palette }
                                .distinctUntilChanged()
                                .collectLatest { palette ->
                                    pageStartColor.animateTo(
                                        palette.getColorFromPalette().toReadableLyricsBackdrop(maxLuminance = 0.16f),
                                    )
                                }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    // Prevent the canvas video (9:16 aspect, can be wider than the
                                    // page) and any other content from bleeding into adjacent pages.
                                    .clipToBounds()
                                    // Tap toggles controls only when the canvas is covering this page;
                                    // otherwise no-op (matches the legacy behaviour where the touch
                                    // overlay only appeared in canvas mode).
                                    .clickable(
                                        enabled = pageHasCanvas,
                                        onClick = {
                                            if (state.mainScrollState.value == 0) {
                                                actions.onToggleControls()
                                            }
                                        },
                                        indication = null,
                                        interactionSource =
                                            remember {
                                                MutableInteractionSource()
                                            },
                                    ),
                        ) {
                            // ── Layer 0: per-page backdrop (adjacent pages only) ──
                            // Palette gradient (startColor → endColor) so the adjacent page never
                            // falls back to a flat dark void during a swipe.
                            // The CURRENT page deliberately skips this layer so the existing
                            // gradient / canvas on the Column stays visible.
                            if (!isCurrentArtworkPage &&
                                !pageHasNeighborSpotifyCanvas &&
                                pageTrack != null &&
                                (page != state.artworkPagerState.currentPage || state.artworkPagerState.isScrollInProgress)
                            ) {
                                // Palette is fed by Layer 2's adjacent-thumbnail AsyncImage
                                // (see below) so the gradient color stays consistent with
                                // the bitmap actually painted for that page.
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    colors =
                                                        listOf(
                                                            pageStartColor.value,
                                                            Color.Black,
                                                        ),
                                                    start = state.gradientOffset.start,
                                                    end = state.gradientOffset.end,
                                                ),
                                            ),
                                )
                            }

                            // ── Layer 1: fullscreen canvas backdrop (current track or cached neighbor Spotify Canvas) ──
                            if (pageHasCanvas) {
                                val canvasUrl = state.screenData.canvasData?.url
                                val initiallyReady =
                                    remember(canvasUrl) {
                                        com.maxrave.simpmusic.expect.ui.isAnimatedArtworkReady(canvasUrl)
                                    }
                                val revealDurationMs =
                                    com.maxrave.domain.data.player.AnimatedArtworkPreloaderPolicy
                                        .revealFadeDurationMs(initiallyReady)
                                var canvasFirstFrame by remember(canvasUrl) { mutableStateOf(false) }
                                val canvasRevealAlpha by androidx.compose.animation.core.animateFloatAsState(
                                    targetValue = if (canvasFirstFrame) 1f else 0f,
                                    animationSpec = tween(durationMillis = revealDurationMs),
                                    label = "spotifyCanvasReveal",
                                )
                                // Frame-0 static poster behind the TextureView so switching or
                                // returning from background never flashes black or the square cover.
                                pageCachedSpotifyStill?.let { still ->
                                    androidx.compose.foundation.Image(
                                        bitmap = still,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                when (state.screenData.canvasData?.isVideo) {
                                    true -> {
                                        canvasUrl?.let { url ->
                                            MediaPlayerView(
                                                url = url,
                                                cropToBounds = true,
                                                useSharedHost = true,
                                                showBlackShutter = false,
                                                onFirstFrame = { canvasFirstFrame = true },
                                                onDefinitiveUrlFailure = actions.onCanvasUrlDefinitiveFailure,
                                                onSurfaceReset = { canvasFirstFrame = false },
                                                modifier =
                                                    Modifier
                                                        .fillMaxSize()
                                                        .alpha(canvasRevealAlpha),
                                            )
                                        }
                                    }
                                    false -> {
                                        val canvasRequest =
                                            com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                                                rawUrl = canvasUrl,
                                                targetPx = com.maxrave.simpmusic.utils.THUMB_HERO_PX,
                                                crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_HERO_MS,
                                                preserveAspectRatio = true,
                                            )
                                        AsyncImage(
                                            model = canvasRequest,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    null -> Unit
                                }
                                // Bottom gradient overlay — different intensity per state:
                                // - Focus: original full-height heavy gradient (controls readability)
                                // - Unfocus: subtle top & bottom readability scrim while keeping canvas clear
                                Crossfade(
                                    targetState = state.showControlLayout,
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .align(Alignment.BottomCenter),
                                ) { focused ->
                                    if (focused) {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        smoothScrimBrush(
                                                            from = overlay,
                                                            to = Color.Black,
                                                            startFraction = 0.2f,
                                                        ),
                                                    ),
                                        )
                                    } else {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        smoothScrimBrush(
                                                            from = Color.Black.copy(alpha = 0.36f),
                                                            to = Color.Black.copy(alpha = 0f),
                                                            startFraction = 0f,
                                                            endFraction = 0.22f,
                                                        ),
                                                    ),
                                        )
                                    }
                                }
                            } else if (pageHasNeighborSpotifyCanvas) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .background(Color.Black),
                                ) {
                                    pageCachedSpotifyStill?.let { still ->
                                        androidx.compose.foundation.Image(
                                            bitmap = still,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .background(
                                                    smoothScrimBrush(
                                                        from = overlay,
                                                        to = Color.Black,
                                                        startFraction = 0.2f,
                                                    ),
                                                ),
                                    )
                                }
                            }

                            // ── Layer 2: centered square thumbnail ──
                            // Positioned at the same Y as the original middle layout
                            // (TopAppBar height + middleLayoutPaddingDp from the top of the page).
                            // alpha=0 when the canvas is covering this page; otherwise visible so
                            // adjacent pages always show the upcoming/previous track artwork.
                            Column(modifier = Modifier.fillMaxSize()) {
                                Spacer(modifier = Modifier.height(topAppBarHeightDp.dp))
                                Spacer(
                                    modifier =
                                        Modifier
                                            .animateContentSize()
                                            .height(middleLayoutPaddingDp.dp)
                                            .fillMaxWidth(),
                                )
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp)
                                            .alpha(if (pageHasCanvas || pageHasNeighborSpotifyCanvas) 0f else 1f)
                                            .aspectRatio(1f),
                                ) {
                                    if (isCurrentArtworkPage) {
                                        // Live artwork (drives palette extraction via setBitmap).
                                        // The artwork URL that is actually loading. `maxresdefault.jpg` —
                                        // the fallback artworkUri many video tracks carry — only EXISTS
                                        // for videos with an HD thumbnail; everything else 404s,
                                        // onSuccess never fires, the palette never generates, and the
                                        // gradient sits on its fallback for a grey song. On error we
                                        // retry once with `hqdefault.jpg`, which YouTube guarantees for
                                        // every video. Song artwork (googleusercontent) never matches
                                        // the replace, so this is a no-op for it.
                                        var artworkUrl by remember(state.screenData.thumbnailURL) {
                                            mutableStateOf(state.screenData.thumbnailURL)
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier =
                                                Modifier
                                                    .align(Alignment.Center)
                                                    .background(Color.Transparent)
                                                    .shadow(
                                                        elevation = 3.dp,
                                                        shape = ArtworkShape,
                                                        spotColor =
                                                            state.spotShadowColor.copy(
                                                                alpha = 0.6f,
                                                            ),
                                                        ambientColor = Color.Transparent,
                                                    ),
                                        ) {
                                            val artworkRequest =
                                                com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                                                    rawUrl = artworkUrl,
                                                    targetPx = com.maxrave.simpmusic.utils.THUMB_HERO_PX,
                                                    crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_HERO_MS,
                                                    preserveAspectRatio = state.screenData.isVideo,
                                                )
                                            val artworkHolder = rememberHolderPainter()
                                            AsyncImage(
                                                model = artworkRequest,
                                                contentDescription = "",
                                                onState = { imgState ->
                                                    when (imgState) {
                                                        is coil3.compose.AsyncImagePainter.State.Success -> {
                                                            val expectedUrl = state.screenData.thumbnailURL
                                                            if (artworkUrl == expectedUrl ||
                                                                artworkUrl == expectedUrl?.replace("maxresdefault", "hqdefault")
                                                            ) {
                                                                actions.onArtworkBitmap(
                                                                    imgState.result.image.toImageBitmap(),
                                                                    state.videoId,
                                                                    expectedUrl,
                                                                )
                                                            }
                                                        }
                                                        is coil3.compose.AsyncImagePainter.State.Error -> {
                                                            val fallback = artworkUrl?.replace("maxresdefault", "hqdefault")
                                                            if (fallback != null && fallback != artworkUrl) artworkUrl = fallback
                                                        }
                                                        else -> Unit
                                                    }
                                                },
                                                contentScale = ContentScale.Crop,
                                                transform =
                                                    com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                                                        fallbackPlaceholder = artworkHolder,
                                                        error = artworkHolder,
                                                    ),
                                                modifier =
                                                    Modifier
                                                        .align(Alignment.Center)
                                                        .padding(3.dp)
                                                        .then(
                                                            // Hidden while the video plays, but its box is what
                                                            // the shadow above is cast from — so it takes the
                                                            // video frame's shape, or a 16:9 shadow rings a
                                                            // tall video.
                                                            if (state.isVideoModeActive) {
                                                                Modifier.aspectRatio(state.videoAspectRatio)
                                                            } else {
                                                                Modifier
                                                                    .fillMaxWidth()
                                                                    .aspectRatio(if (!state.screenData.isVideo) 1f else 16f / 9)
                                                            },
                                                        ).background(Color.Transparent)
                                                        .clip(
                                                            ArtworkShape,
                                                        ).alpha(
                                                            if (!state.isVideoModeActive) 1f else 0f,
                                                        ),
                                            )
                                        }

                                        // Inline on-demand video player (direct video or official music video counterpart).
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = state.isVideoModeActive,
                                            modifier = Modifier.align(Alignment.Center),
                                        ) {
                                            var internalShowSubtitle by rememberSaveable {
                                                mutableStateOf(true)
                                            }
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(state.videoAspectRatio)
                                                        .clip(ArtworkShape)
                                                        .background(Color.Black),
                                            ) {
                                                Box(Modifier.fillMaxSize()) {
                                                    MediaPlayerViewWithSubtitle(
                                                        playerName = MAIN_PLAYER,
                                                        modifier = Modifier.align(Alignment.Center),
                                                        shouldShowSubtitle = internalShowSubtitle && !state.suppressSyncedLyricsForCounterpart,
                                                        shouldPip = false,
                                                        shouldScaleDownSubtitle = true,
                                                        timelineState = state.timelineState,
                                                        lyricsData = if (state.suppressSyncedLyricsForCounterpart) null else state.screenData.lyricsData?.lyrics,
                                                        translatedLyricsData = if (state.suppressSyncedLyricsForCounterpart) null else state.screenData.lyricsData?.translatedLyrics?.first,
                                                        isInPipMode = state.isInPipMode,
                                                        mainTextStyle = typo().bodyLarge,
                                                        translatedTextStyle = typo().bodyMedium,
                                                    )
                                                }
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxSize()
                                                            .clickable(
                                                                onClick = { showHideFullscreenOverlay = !showHideFullscreenOverlay },
                                                                indication = null,
                                                                interactionSource =
                                                                    remember {
                                                                        MutableInteractionSource()
                                                                    },
                                                            ),
                                                ) {
                                                    Crossfade(targetState = showHideFullscreenOverlay) {
                                                        if (it) {
                                                            Box(
                                                                modifier =
                                                                    Modifier
                                                                        .fillMaxSize()
                                                                        .background(
                                                                            smoothScrimBrush(
                                                                                from = blackMoreOverlay,
                                                                                to = overlay.copy(alpha = 0f),
                                                                                startFraction = 0.03f,
                                                                                endFraction = 0.8f,
                                                                            ),
                                                                        ),
                                                            ) {
                                                                Row(
                                                                    Modifier
                                                                        .align(Alignment.Center)
                                                                        .fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                                                ) {
                                                                    FilledTonalIconButton(
                                                                        colors =
                                                                            IconButtonDefaults.iconButtonColors().copy(
                                                                                containerColor = Color.Transparent,
                                                                            ),
                                                                        modifier =
                                                                            Modifier
                                                                                .size(48.dp)
                                                                                .aspectRatio(1f)
                                                                                .clip(CircleShape),
                                                                        onClick = {
                                                                            actions.onUIEvent(UIEvent.Backward)
                                                                        },
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = SimpIcons.Replay5,
                                                                            tint = Color.White,
                                                                            contentDescription = "",
                                                                            modifier =
                                                                                Modifier
                                                                                    .size(36.dp)
                                                                                    .alpha(0.8f),
                                                                        )
                                                                    }
                                                                    FilledTonalIconButton(
                                                                        colors =
                                                                            IconButtonDefaults.iconButtonColors().copy(
                                                                                containerColor = Color.Transparent,
                                                                            ),
                                                                        modifier =
                                                                            Modifier
                                                                                .size(48.dp)
                                                                                .aspectRatio(1f)
                                                                                .clip(CircleShape),
                                                                        onClick = {
                                                                            actions.onUIEvent(UIEvent.Forward)
                                                                        },
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = SimpIcons.Forward5,
                                                                            tint = Color.White,
                                                                            contentDescription = "",
                                                                            modifier =
                                                                                Modifier
                                                                                    .size(36.dp)
                                                                                    .alpha(0.8f),
                                                                        )
                                                                    }
                                                                }
                                                                if (state.screenData.lyricsData != null && !state.suppressSyncedLyricsForCounterpart) {
                                                                    IconButton(
                                                                        onClick = {
                                                                            internalShowSubtitle = !internalShowSubtitle
                                                                        },
                                                                        Modifier.align(Alignment.BottomStart),
                                                                    ) {
                                                                        Icon(
                                                                            imageVector =
                                                                                if (internalShowSubtitle) {
                                                                                    SimpIcons.SubtitlesOff
                                                                                } else {
                                                                                    SimpIcons.Subtitles
                                                                                },
                                                                            contentDescription = "",
                                                                            tint = Color.White,
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { showVideoQualitySheet = true },
                                                    modifier =
                                                        Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(8.dp)
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.42f)),
                                                ) {
                                                    Icon(
                                                        imageVector = SimpIcons.Settings,
                                                        contentDescription = stringResource(Res.string.video_quality),
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { actions.onEnterFullscreenVideo() },
                                                    modifier =
                                                        Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .padding(8.dp)
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.42f)),
                                                ) {
                                                    Icon(
                                                        imageVector = SimpIcons.Fullscreen,
                                                        contentDescription = "",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    } else if (pageTrack != null) {
                                        // Adjacent page — static thumbnail from Track.thumbnails.
                                        val staticThumb =
                                            pageTrack.thumbnails
                                                ?.maxByOrNull { it.width * it.height }
                                                ?.url
                                        val palettePageScope = rememberCoroutineScope()
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier =
                                                Modifier
                                                    .align(Alignment.Center)
                                                    .background(Color.Transparent)
                                                    .shadow(
                                                        elevation = 3.dp,
                                                        shape = ArtworkShape,
                                                        spotColor = Color.Black.copy(alpha = 0.4f),
                                                        ambientColor = Color.Transparent,
                                                    ),
                                        ) {
                                            val adjacentRequest =
                                                com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                                                    rawUrl = staticThumb,
                                                    targetPx = com.maxrave.simpmusic.utils.THUMB_HERO_PX,
                                                    crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_HERO_MS,
                                                )
                                            val adjacentHolder = rememberHolderPainter()
                                            AsyncImage(
                                                model = adjacentRequest,
                                                contentDescription = pageTrack.title,
                                                contentScale = ContentScale.Crop,
                                                transform =
                                                    com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                                                        fallbackPlaceholder = adjacentHolder,
                                                        error = adjacentHolder,
                                                    ),
                                                // Feed the per-page palette using the SAME bitmap
                                                // we just rendered so the Layer 0 gradient backdrop
                                                // matches what the user sees on screen.
                                                onState = { imgState ->
                                                    if (imgState is coil3.compose.AsyncImagePainter.State.Success) {
                                                        palettePageScope.launch {
                                                            pagePaletteState.generate(
                                                                imgState.result.image.toImageBitmap(),
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier =
                                                    Modifier
                                                        .align(Alignment.Center)
                                                        .padding(3.dp)
                                                        .fillMaxWidth()
                                                        .aspectRatio(1f)
                                                        .clip(ArtworkShape),
                                            )
                                        }
                                    }
                                }
                            }

                            // ── Layer 3: Apple Music's animated artwork (current track or cached neighbor still) ──
                            // Not a canvas: it plays the Apple Music style's way, edge to edge at the
                            // top of the page and dissolving into a mesh of its own colours, under
                            // controls that never hide. Covers Layers 0–2 once its still is up.
                            if (pageAnimatedArtwork != null) {
                                AppleMusicAnimatedArtworkPage(
                                    canvas = pageAnimatedArtwork,
                                    cover = state.screenData.bitmap,
                                    topChrome = topAppBarHeightDp.dp,
                                    pageColor = spotifyBackdropColor,
                                    onDefinitiveUrlFailure = actions.onCanvasUrlDefinitiveFailure,
                                )
                            } else if (pageCachedAnimatedStill != null) {
                                AppleMusicAnimatedArtworkStillPreview(
                                    visual = pageCachedAnimatedStill,
                                    topChrome = topAppBarHeightDp.dp,
                                    pageColor = spotifyBackdropColor,
                                )
                            }
                        }
                    }
                }

                CenterAlignedTopAppBar(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .onGloballyPositioned {
                                topAppBarHeightDp =
                                    with(localDensity) {
                                        it.size.height
                                            .toDp()
                                            .value
                                            .toInt()
                                    }
                            }.padding(
                                top = with(localDensity) { WindowInsets.statusBars.getTop(localDensity).toDp() },
                            ),
                    colors =
                        TopAppBarDefaults.topAppBarColors().copy(
                            containerColor = Color.Transparent,
                        ),
                    // Position-aware insets shrink per frame while the sheet is dragged (pinned
                    // bar + layout jitter) — status-bar space is static padding on the modifier.
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text =
                                    stringResource(
                                        if (state.screenData.isRadioQueue) Res.string.radio_mix_upper else Res.string.now_playing_upper,
                                    ),
                                style = typo().bodyMedium,
                                color = Color.White,
                            )
                            Text(
                                text = state.screenData.playlistName,
                                style = typo().labelMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .wrapContentHeight(align = Alignment.CenterVertically),
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            actions.onDismiss()
                        }) {
                            Icon(
                                imageVector = state.dismissIcon,
                                contentDescription = "",
                                tint = Color.White,
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            actions.onShowMoreSheet()
                        }) {
                            Icon(
                                imageVector = SimpIcons.MoreVert,
                                contentDescription = "",
                                tint = Color.White,
                            )
                        }
                    },
                )
                Column {
                    Spacer(
                        modifier =
                            Modifier.height(
                                topAppBarHeightDp.dp,
                            ),
                    )
                    Box {
                        Column(
                            Modifier
                                .fillMaxWidth(),
                        ) {
                            Spacer(
                                modifier =
                                    Modifier
                                        .animateContentSize()
                                        .height(
                                            middleLayoutPaddingDp.dp,
                                        ).fillMaxWidth(),
                            )

                            // Artwork is rendered by the unified ArtworkPager above (which lives in the
                            // outer Box). Reserve the same vertical space here so the Info Layout below
                            // stays at its original Y position. Spacer has no pointer input so it does
                            // not block the pager swipe gesture beneath it.
                            Spacer(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .onGloballyPositioned { coords ->
                                            middleLayoutHeightDp =
                                                with(localDensity) {
                                                    coords.size.height
                                                        .toDp()
                                                        .value
                                                        .toInt()
                                                }
                                        }.aspectRatio(1f),
                            )

                            // Spotify-style current lyric line — vertically centered in the gap
                            // between the artwork and the info layout below. This Box replaces the
                            // plain gap Spacer at the same middleLayoutPaddingDp height, so the
                            // info layout position never moves; the line just lives inside the gap.
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier =
                                    Modifier
                                        .animateContentSize()
                                        .height(
                                            middleLayoutPaddingDp.dp,
                                        ).fillMaxWidth(),
                            ) {
                                val inlineLyrics = state.screenData.lyricsData?.lyrics
                                val hasSyncedLyrics =
                                    inlineLyrics != null &&
                                        inlineLyrics.syncType != null &&
                                        inlineLyrics.syncType != "UNSYNCED" &&
                                        inlineLyrics.lines != null
                                // Canvas and video modes have their own subtitle overlay — never show both.
                                val currentLyricLineText =
                                    if (!hasSyncedLyrics ||
                                        hasActiveFullscreenCanvas ||
                                        state.isVideoModeActive ||
                                        state.currentLyricLineIndex < 0
                                    ) {
                                        ""
                                    } else {
                                        inlineLyrics
                                            ?.lines
                                            ?.getOrNull(state.currentLyricLineIndex)
                                            ?.words
                                            ?.stripRichSyncTimestamps()
                                            .orEmpty()
                                    }
                                if (currentLyricLineText.isNotEmpty()) {
                                    val lyricDirection = rememberLyricLayoutDirection(currentLyricLineText)
                                    val inlineLyricStyle =
                                        typo().labelSmall.copy(
                                            color = Color.White,
                                            shadow =
                                                Shadow(
                                                    color = Color.Black.copy(alpha = 0.55f),
                                                    offset = Offset(0f, 1f),
                                                    blurRadius = 4f,
                                                ),
                                        )
                                    CompositionLocalProvider(LocalLayoutDirection provides lyricDirection) {
                                        SmoothMarqueeText(
                                            text = currentLyricLineText,
                                            style = inlineLyricStyle,
                                            color = Color.White,
                                            trackKey = "${state.videoId.orEmpty()}:${state.currentLyricLineIndex}:$currentLyricLineText",
                                            isActive = state.isMarqueeActive,
                                            textAlign = if (lyricDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) TextAlign.Right else TextAlign.Left,
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp),
                                        )
                                    }
                                }
                            }

                            // Info Layout
                            Box {
                                Column(
                                    Modifier
                                        .alpha(state.controlLayoutAlpha)
                                        .onGloballyPositioned {
                                            infoLayoutHeightDp =
                                                with(localDensity) {
                                                    it.size.height
                                                        .toDp()
                                                        .value
                                                        .toInt()
                                                }
                                        },
                                ) {
                                    AnimatedVisibility(visible = state.canSwitchToVideo || state.isVideoModeActive) {
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            androidx.compose.material3.Surface(
                                                onClick = { actions.onToggleVideoMode() },
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.30f),
                                                border =
                                                    androidx.compose.foundation.BorderStroke(
                                                        width = 0.75.dp,
                                                        color = Color.White.copy(alpha = 0.22f),
                                                    ),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector =
                                                            if (state.isVideoModeActive) {
                                                                SimpIcons.MusicNote
                                                            } else {
                                                                SimpIcons.PlayCircle
                                                            },
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text =
                                                            stringResource(
                                                                if (state.isVideoModeActive) {
                                                                    Res.string.switch_to_audio
                                                                } else {
                                                                    Res.string.switch_to_video
                                                                },
                                                            ),
                                                        style = typo().labelMedium,
                                                        color = Color.White,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    NowPlayingTrackInfoRow(
                                        state = state,
                                        actions = actions,
                                        marqueeActive = state.isMarqueeActive && state.showControlLayout && !state.shouldShowToolbar,
                                    )
                                    if (getPlatform() == Platform.Android) {
                                        SpotifyPlaybackControls(
                                            state = state,
                                            actions = actions,
                                            sliderModifier = Modifier,
                                        )
                                    } else {
                                        Spacer(Modifier.height(16.dp))
                                    }
                                    // List Bottom Buttons - MODIFIED TO ADD PLAYLIST BUTTON
                                    LeftToRight {
                                        Row(
                                            modifier =
                                                Modifier
                                                    .height(32.dp)
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            // Info + Cast Buttons (Left)
                                            // weight(fill = false) keeps a long device name from shoving the
                                            // playlist/queue buttons off the end of this SpaceBetween row.
                                            Row(
                                                modifier = Modifier.weight(1f, fill = false),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                IconButton(
                                                    modifier =
                                                        Modifier
                                                            .size(24.dp)
                                                            .aspectRatio(1f)
                                                            .clip(CircleShape),
                                                    onClick = {
                                                        actions.onShowInfo()
                                                    },
                                                ) {
                                                    Icon(imageVector = SimpIcons.Info, tint = Color.White, contentDescription = "")
                                                }
                                                // Where the sound goes: the phone's own outputs and the Cast
                                                // receivers in one sheet, the same one the Apple Music style opens.
                                                // Cyan rather than colorScheme.primary: this screen is force-dark whatever
                                                // the app theme is, so a light-theme primary would sink into the black
                                                // backdrop. Mirrors the `if (forceDark) Color.Cyan` rule in FullWidthItems.
                                                IconButton(
                                                    modifier =
                                                        Modifier
                                                            .size(24.dp)
                                                            .aspectRatio(1f)
                                                            .clip(CircleShape),
                                                    onClick = { showOutputSheet = true },
                                                ) {
                                                    Icon(
                                                        imageVector = SimpIcons.Headphones,
                                                        tint = if (state.castState.isRemote) Color.Cyan else Color.White,
                                                        contentDescription = stringResource(Res.string.audio_output),
                                                    )
                                                }
                                                // The receiver's name sits beside the output button it belongs to. Weighted so a long
                                                // name ellipsizes in what is left instead of pushing Comments out of the row.
                                                AnimatedVisibility(
                                                    visible = state.castState.isRemote,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                ) {
                                                    Text(
                                                        text =
                                                            stringResource(
                                                                Res.string.playing_on_device,
                                                                state.castState.deviceName ?: "Cast",
                                                            ),
                                                        style = typo().bodySmall,
                                                        color = Color.Cyan,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                // Comments: YouTube Music's comment sheet for this track. The bubble
                                                // fills its 20×20 live area, so its corners reach 13.3dp from the
                                                // centre, past the 24dp circle the buttons beside it clip to: this
                                                // one clips to 28dp in the same 24dp slot.
                                                Box(modifier = Modifier.size(24.dp)) {
                                                    IconButton(
                                                        modifier =
                                                            Modifier
                                                                .requiredSize(28.dp)
                                                                .clip(CircleShape),
                                                        onClick = {
                                                            actions.onShowComments()
                                                        },
                                                    ) {
                                                        Icon(
                                                            imageVector = SimpIcons.CommentOutline,
                                                            tint = Color.White,
                                                            contentDescription = stringResource(Res.string.comments),
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                // NEW: Add to Playlist Button (Center-Right)
                                                IconButton(
                                                    modifier =
                                                        Modifier
                                                            .size(24.dp)
                                                            .aspectRatio(1f)
                                                            .clip(CircleShape),
                                                    onClick = {
                                                        actions.onShowAddToPlaylist()
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = SimpIcons.PlaylistAdd,
                                                        tint = Color.White,
                                                        contentDescription = "Add to Playlist",
                                                    )
                                                }

                                                // Queue Button (Right)
                                                IconButton(
                                                    modifier =
                                                        Modifier
                                                            .size(24.dp)
                                                            .aspectRatio(1f)
                                                            .clip(CircleShape),
                                                    onClick = {
                                                        actions.onShowQueue()
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = SimpIcons.QueueMusic,
                                                        tint = Color.White,
                                                        contentDescription = "",
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // The original Touch Area overlay was removed: tap-to-toggle is now
                        // wired directly onto each ArtworkPager page (canvas + middle), so
                        // drag gestures reach HorizontalPager without competing with a
                        // sibling clickable.
                    }
                    Column(
                        Modifier
                            .padding(horizontal = 20.dp)
                            .alpha(if (state.screenData.fullscreenCanvas() != null) state.controlLayoutAlpha else 1f),
                    ) {
                        // Lyrics Layout (only shown once lyrics are available)
                        val lyricsCardColor = state.startColor.value.toReadableLyricsCardColor(maxLuminance = 0.15f)
                        AnimatedVisibility(
                            visible = state.screenData.lyricsData != null,
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(150)),
                            modifier = Modifier.padding(top = 10.dp),
                        ) {
                            state.screenData.lyricsData?.let { lyricsData ->
                                ElevatedCard(
                                    shape = RoundedCornerShape(20.dp),
                                    colors =
                                        CardDefaults.elevatedCardColors().copy(
                                            containerColor = lyricsCardColor,
                                        ),
                                ) {
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 16.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.lyrics_preview),
                                                style = typo().titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                            )
                                            if (lyricsData.translatedLyrics?.second == LyricsProvider.AI) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                AIBadge()
                                            }
                                            Spacer(modifier = Modifier.weight(1f))
                                            com.maxrave.simpmusic.ui.component.CompactLyricsTranslateButton(
                                                translationStateFlow = state.lyricsTranslationStateFlow,
                                                cardColor = lyricsCardColor,
                                                onClick = actions.onToggleLyricsTranslation,
                                                onLongClick = actions.onRetranslateLyrics,
                                                spotifyCircleStyle = true,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(256.dp)
                                                    .clipToBounds(),
                                        ) {
                                            LyricsView(
                                                lyricsData = lyricsData,
                                                timeLine = state.timelineFlow,
                                                isPlaying = state.controllerState.isPlaying,
                                                onLineClick = {},
                                                backgroundColor = lyricsCardColor,
                                                translationStateFlow = state.lyricsTranslationStateFlow,
                                                userScrollEnabled = false,
                                                lineClickEnabled = false,
                                                isActiveOnScreen = isBelowFoldActive,
                                            )
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(28.dp)
                                                        .align(Alignment.TopCenter)
                                                        .background(
                                                            Brush.verticalGradient(
                                                                colors =
                                                                    listOf(
                                                                        lyricsCardColor,
                                                                        lyricsCardColor.copy(alpha = 0f),
                                                                    ),
                                                            ),
                                                        ),
                                            )
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(40.dp)
                                                        .align(Alignment.BottomCenter)
                                                        .background(
                                                            Brush.verticalGradient(
                                                                colors =
                                                                    listOf(
                                                                        lyricsCardColor.copy(alpha = 0f),
                                                                        lyricsCardColor,
                                                                    ),
                                                            ),
                                                        ),
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Surface(
                                            onClick = { actions.onShowFullscreenLyrics() },
                                            shape = CircleShape,
                                            color = Color.White,
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.show_lyrics),
                                                style =
                                                    typo().titleSmall.copy(
                                                        fontSize = 12.5.sp,
                                                        lineHeight = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                color = Color.Black,
                                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AnimatedVisibility(
                            visible = state.screenData.songInfoData != null,
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(150)),
                        ) {
                            ElevatedCard(
                                onClick = {
                                    actions.onNavigateToArtist()
                                },
                                shape = RoundedCornerShape(20.dp),
                                colors =
                                    CardDefaults.elevatedCardColors().copy(
                                        containerColor =
                                            if (com.maxrave.simpmusic.ui.theme.LocalPureBlack.current) {
                                                Color(0xFF141414)
                                            } else {
                                                Color(0xFF212121)
                                            },
                                    ),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Artwork occupies the top of the card; only the section
                                    // label sits on top of it. Name and subscriber count moved
                                    // below onto the solid card surface so they stay readable
                                    // regardless of how bright the artist photo is.
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .height(250.dp),
                                    ) {
                                        val thumb = state.screenData.songInfoData?.authorThumbnail
                                        val authorCardRequest =
                                            com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                                                rawUrl = thumb,
                                                targetPx = com.maxrave.simpmusic.utils.THUMB_HERO_PX,
                                                crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_HERO_MS,
                                                preserveAspectRatio = true,
                                            )
                                        val artistHolder = rememberHolderPainter()
                                        AsyncImage(
                                            model = authorCardRequest,
                                            transform =
                                                com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                                                    fallbackPlaceholder = artistHolder,
                                                    error = artistHolder,
                                                ),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            // No explicit clip: the ElevatedCard already clips to
                                            // its 20.dp shape, so only the card's top corners round
                                            // and the image meets the panel below flush.
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        // Scrim behind the label: artist photos are often bright
                                        // at the top, which swallowed the white text.
                                        Box(
                                            modifier =
                                                Modifier
                                                    .matchParentSize()
                                                    .background(
                                                        smoothScrimBrush(
                                                            from = Color.Black.copy(alpha = 0.6f),
                                                            to = Color.Black.copy(alpha = 0f),
                                                            endFraction = 0.4f,
                                                        ),
                                                    ),
                                        )
                                        Text(
                                            text = stringResource(Res.string.artists),
                                            style = typo().labelMedium,
                                            color = Color.White,
                                            modifier =
                                                Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(15.dp),
                                        )
                                    }
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 15.dp, vertical = 12.dp),
                                    ) {
                                        Text(
                                            text = state.screenData.songInfoData?.author ?: "",
                                            style = typo().titleMedium,
                                            color = Color.White,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = state.screenData.songInfoData?.subscribers ?: "",
                                            style = typo().bodySmall,
                                            color = Color.White.copy(alpha = 0.7f),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AnimatedVisibility(
                            visible = state.screenData.songInfoData != null,
                            enter = fadeIn(tween(200)),
                            exit = fadeOut(tween(150)),
                        ) {
                            ElevatedCard(
                                onClick = {},
                                shape = RoundedCornerShape(20.dp),
                                colors =
                                    CardDefaults.elevatedCardColors().copy(
                                        containerColor = state.startColor.value,
                                    ),
                            ) {
                                Column(
                                    Modifier
                                        .padding(15.dp)
                                        .fillMaxWidth(),
                                ) {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = stringResource(Res.string.published_at, state.screenData.songInfoData?.uploadDate ?: ""),
                                        style = typo().labelSmall,
                                        color = Color.White,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text =
                                            stringResource(
                                                Res.string.view_count,
                                                "%,d".format(state.screenData.songInfoData?.viewCount ?: 0),
                                            ),
                                        style = typo().labelMedium,
                                        color = Color.White,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text =
                                            stringResource(
                                                Res.string.like_and_dislike,
                                                state.screenData.songInfoData?.like ?: 0,
                                                state.screenData.songInfoData?.dislike ?: 0,
                                            ),
                                        style = typo().bodyMedium,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = stringResource(Res.string.description),
                                        style = typo().labelSmall,
                                        color = Color.White,
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    DescriptionView(
                                        text = state.screenData.songInfoData?.description ?: "",
                                        onTimeClicked = { raw ->
                                            val timestamp = parseTimestampToMilliseconds(raw)
                                            if (timestamp != 0.0 && timestamp < state.timelineState.total) {
                                                actions.onUIEvent(
                                                    UIEvent.UpdateProgress(
                                                        ((timestamp * 100) / state.timelineState.total).toFloat(),
                                                    ),
                                                )
                                            }
                                        },
                                        onURLClicked = { url ->
                                            uriHandler.openUri(
                                                url,
                                            )
                                        },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Spacer(
                            modifier =
                                Modifier.height(
                                    with(localDensity) { WindowInsets.systemBars.getBottom(localDensity).toDp() },
                                ),
                        )
                    }
                }
            }
        }
        // Spotify-style minimized Canvas overlay: anchored to the real bottom of the screen above
        // the system navigation bar so the artist line and thin progress bar are never clipped
        // behind the 3-button nav bar and below-the-fold cards never bleed through.
        AnimatedVisibility(
            visible = !state.showControlLayout && hasActiveFullscreenCanvas,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
        ) {
            val navBarBottomDp = with(localDensity) { WindowInsets.systemBars.getBottom(localDensity).toDp() }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.45f to Color.Black.copy(alpha = 0.50f),
                                0.78f to Color.Black.copy(alpha = 0.80f),
                                1f to Color.Black.copy(alpha = 0.92f),
                            ),
                        ).clickable(
                            onClick = {
                                if (state.mainScrollState.value == 0) {
                                    actions.onToggleControls()
                                }
                            },
                            indication = null,
                            interactionSource =
                                remember {
                                    MutableInteractionSource()
                                },
                        ),
                contentAlignment = Alignment.BottomStart,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                top = 24.dp,
                                bottom = navBarBottomDp + 48.dp,
                            ),
                ) {
                    val lyricsPayload = state.screenData.lyricsData
                    val isSynced =
                        lyricsPayload?.lyrics?.syncType == "LINE_SYNCED" ||
                            lyricsPayload?.lyrics?.syncType == "RICH_SYNCED"
                    val currentLineText =
                        if (isSynced && state.currentLyricLineIndex > -1) {
                            lyricsPayload
                                ?.lyrics
                                ?.lines
                                ?.getOrNull(state.currentLyricLineIndex)
                                ?.words
                                ?.stripRichSyncTimestamps()
                                ?.trim()
                                ?.takeIf { it.isNotEmpty() }
                        } else {
                            null
                        }
                    val currentTranslatedText =
                        if (currentLineText != null) {
                            com.maxrave.simpmusic.ui.component.LyricsUiPrep
                                .resolveTranslatedLineAt(
                                    originalLines = lyricsPayload?.lyrics?.lines,
                                    translatedLines = lyricsPayload?.translatedLyrics?.first?.lines,
                                    lineIndex = state.currentLyricLineIndex,
                                    isSynced = true,
                                )?.trim()
                                ?.takeIf { it.isNotEmpty() }
                        } else {
                            null
                        }
                    var renderedLyric by remember(state.videoId) { mutableStateOf<Pair<String, String?>?>(null) }
                    if (currentLineText != null) {
                        renderedLyric = currentLineText to currentTranslatedText
                    }
                    // Fixed-height slot anchored to BottomStart so the track row and progress bar
                    // below never shift vertically when lyrics appear, change, or disappear.
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .padding(bottom = 18.dp),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = currentLineText != null,
                            enter = fadeIn(animationSpec = tween(durationMillis = 180)),
                            exit = fadeOut(animationSpec = tween(durationMillis = 180)),
                        ) {
                            val displayPair = renderedLyric
                            if (displayPair != null) {
                                val (lineText, translatedLineText) = displayPair
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    LyricText(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp)
                                                .basicMarquee(
                                                    iterations = Int.MAX_VALUE,
                                                    animationMode = MarqueeAnimationMode.Immediately,
                                                ),
                                        text = lineText,
                                        style =
                                            typo().titleMedium.copy(
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                shadow =
                                                    Shadow(
                                                        color = Color.Black.copy(alpha = 0.65f),
                                                        offset = Offset(0f, 1f),
                                                        blurRadius = 6f,
                                                    ),
                                            ),
                                        color = Color.White,
                                        maxLines = 1,
                                    )
                                    if (!translatedLineText.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        LyricText(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp)
                                                    .basicMarquee(
                                                        iterations = Int.MAX_VALUE,
                                                        animationMode = MarqueeAnimationMode.Immediately,
                                                    ),
                                            text = translatedLineText,
                                            alignmentText = lineText,
                                            style =
                                                typo().bodyMedium.copy(
                                                    shadow =
                                                        Shadow(
                                                            color = Color.Black.copy(alpha = 0.65f),
                                                            offset = Offset(0f, 1f),
                                                            blurRadius = 6f,
                                                        ),
                                                ),
                                            color = Color.Yellow,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    NowPlayingTrackInfoRow(
                        state = state,
                        actions = actions,
                        marqueeActive = state.isMarqueeActive && !state.showControlLayout,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    SpotifyCanvasMinimizedProgressBar(
                        state = state,
                        actions = actions,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = state.shouldShowToolbar && state.isExpanded,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically(),
        ) {
            ElevatedCard(
                elevation = CardDefaults.elevatedCardElevation(10.dp),
                shape = RectangleShape,
                colors =
                    CardDefaults.elevatedCardColors(
                        containerColor =
                            state.startColor.value
                                .copy(
                                    red = (state.startColor.value.red - 0.05f).coerceIn(0f, 1f),
                                    green = (state.startColor.value.green - 0.05f).coerceIn(0f, 1f),
                                    blue = (state.startColor.value.blue - 0.05f).coerceIn(0f, 1f),
                                ),
                    ),
                modifier =
                    Modifier
                        .clipToBounds()
                        .wrapContentHeight()
                        .fillMaxWidth(),
            ) {
                Box(
                    modifier =
                        Modifier.padding(
                            top = with(localDensity) { WindowInsets.statusBars.getTop(localDensity).toDp() },
                        ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .padding(
                                    vertical = 8.dp,
                                    horizontal = 15.dp,
                                ).fillMaxWidth(),
                    ) {
                        Spacer(modifier = Modifier.size(8.dp))
                        Box(modifier = Modifier.weight(1F)) {
                            Column(
                                Modifier
                                    .wrapContentHeight(),
                            ) {
                                SmoothMarqueeText(
                                    text = state.screenData.nowPlayingTitle,
                                    style = typo().bodyMedium,
                                    color = Color.White,
                                    state = state.marqueeStates.toolbarTitle,
                                    trackKey = "${state.videoId.orEmpty()}:${state.screenData.nowPlayingTitle}",
                                    isActive = state.isMarqueeActive && state.shouldShowToolbar,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .wrapContentHeight(
                                                align = Alignment.CenterVertically,
                                            ),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AnimatedVisibility(visible = state.screenData.isExplicit) {
                                        ExplicitBadge(
                                            modifier =
                                                Modifier
                                                    .size(20.dp)
                                                    .padding(end = 4.dp),
                                        )
                                    }
                                    SmoothMarqueeText(
                                        text = state.screenData.artistName,
                                        style = typo().bodySmall,
                                        state = state.marqueeStates.toolbarArtist,
                                        trackKey = "${state.videoId.orEmpty()}:${state.screenData.artistName}",
                                        isActive = state.isMarqueeActive && state.shouldShowToolbar,
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .wrapContentHeight(
                                                    align = Alignment.CenterVertically,
                                                ),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(15.dp))
                        HeartCheckBox(checked = state.controllerState.isLiked, size = 30) {
                            actions.onUIEvent(UIEvent.ToggleLike)
                        }
                        Spacer(modifier = Modifier.width(15.dp))
                        Crossfade(targetState = state.timelineState.loading, label = "") {
                            if (it) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.LightGray,
                                        strokeWidth = 3.dp,
                                    )
                                }
                            } else {
                                PlayPauseButton(isPlaying = state.controllerState.isPlaying, modifier = Modifier.size(48.dp)) {
                                    actions.onUIEvent(UIEvent.PlayPause)
                                }
                            }
                        }
                    }
                    Box(
                        modifier =
                            Modifier
                                .wrapContentSize(Alignment.Center)
                                .align(Alignment.BottomCenter),
                    ) {
                        LinearProgressIndicator(
                            progress = {
                                val timeline = liveTimelineState.value
                                if (timeline.total > 0) timeline.current.toFloat() / timeline.total else 0f
                            },
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(4.dp),
                                    ),
                            color = Color.White,
                            trackColor = Color.Gray.copy(alpha = 0.4f),
                            strokeCap = StrokeCap.Round,
                            drawStopIndicator = {},
                        )
                    }
                }
            }
        }
    }

    if (showOutputSheet) {
        AudioOutputSheetHost(
            castState = state.castState,
            onDismiss = { showOutputSheet = false },
        )
    }

    if (showVideoQualitySheet) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showVideoQualitySheet = false },
            containerColor = Color(0xFF1A1A1E),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.video_quality),
                    style = typo().titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                com.maxrave.common.VIDEO_QUALITY.items.forEach { item ->
                    val label = item.toString()
                    val selected = state.videoQuality == label
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .clickable {
                                    actions.onSelectVideoQuality(label)
                                    showVideoQualitySheet = false
                                }.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = label,
                            style = typo().bodyLarge,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        if (selected) {
                            Icon(
                                imageVector = SimpIcons.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

// The focused info layout (controls visible) and the canvas-unfocused overlay rendered this
// exact metadata row twice — thumbnail-when-canvas, title, explicit badge + artists,
// YouTube like button, favourite heart. Extracted once; both call sites pass the same holders.
// The fullscreen lyrics landscape layout reuses it too, with the thumbnail off: that layout
// already shows the artwork at full size right above the row.
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NowPlayingTrackInfoRow(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    showCanvasThumbnail: Boolean = true,
    marqueeActive: Boolean = state.isMarqueeActive,
    titleMarqueeState: PersistentMarqueeState = state.marqueeStates.title,
    artistMarqueeState: PersistentMarqueeState = state.marqueeStates.artist,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(showCanvasThumbnail && (state.screenData.fullscreenCanvas() != null || state.isVideoModeActive)) {
            val miniThumbRequest =
                com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                    rawUrl = state.screenData.thumbnailURL,
                    targetPx = com.maxrave.simpmusic.utils.THUMB_SMALL_PX,
                    crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_FAST_MS,
                )
            val miniHolder = rememberHolderPainter(square = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = miniThumbRequest,
                    transform =
                        com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                            fallbackPlaceholder = miniHolder,
                            error = miniHolder,
                        ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(ArtworkShape),
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
        }

        Column(Modifier.weight(1f)) {
            SmoothMarqueeText(
                text = state.screenData.nowPlayingTitle,
                style = typo().titleMedium,
                color = Color.White,
                state = titleMarqueeState,
                trackKey = "${state.videoId.orEmpty()}:${state.screenData.nowPlayingTitle}",
                isActive = marqueeActive,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.CenterVertically),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(visible = state.screenData.isExplicit) {
                    ExplicitBadge(
                        modifier =
                            Modifier
                                .size(20.dp)
                                .padding(end = 4.dp),
                    )
                }
                SmoothMarqueeText(
                    text = state.screenData.artistName,
                    style = typo().bodyMedium,
                    color = state.secondaryTextColor(),
                    state = artistMarqueeState,
                    trackKey = "${state.videoId.orEmpty()}:${state.screenData.artistName}",
                    isActive = marqueeActive,
                    modifier =
                        Modifier
                            .weight(1f)
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .clickable {
                                actions.onNavigateToArtist()
                            },
                )
            }
        }
        if (state.isUserLoggedIn && !state.isLocalDeviceTrack) {
            Spacer(modifier = Modifier.size(16.dp))
            IconButton(
                modifier =
                    Modifier
                        .size(24.dp)
                        .aspectRatio(1f)
                        .clip(
                            CircleShape,
                        ),
                onClick = {
                    actions.onShowAddToPlaylist()
                },
            ) {
                Icon(
                    imageVector = SimpIcons.AddCircleOutline,
                    tint = Color.White,
                    contentDescription = "",
                )
            }
        }
        Spacer(modifier = Modifier.size(12.dp))
        HeartCheckBox(checked = state.controllerState.isLiked, size = 32) {
            actions.onUIEvent(UIEvent.ToggleLike)
        }
    }
}

// Seek bar, time row and transport — the playback half of the info layout, shared with the
// fullscreen lyrics landscape layout. Emits straight into the caller's Column rather than wrapping
// itself in one: isElementVisible (passed in through [sliderModifier]) compares the slider against
// its PARENT layout, so a wrapper here would silently change what it compares against.
@Composable
internal fun ColumnScope.SpotifyPlaybackControls(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    sliderModifier: Modifier = Modifier,
) = LeftToRight {
    // Live progress leaf: this controls block follows timelineFlow itself and
    // keeps its own slider position, so the content above stays frozen across
    // progress ticks and only this block recomposes (at the published rate).
    val liveTimeline by state.timelineFlow.collectAsStateWithLifecycle()
    var sliding by remember { mutableStateOf(false) }
    var sliderPosition by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(liveTimeline, sliding) {
        if (!sliding && liveTimeline.total > 0L) {
            sliderPosition = liveTimeline.current.toFloat() * 100 / liveTimeline.total.toFloat()
        }
    }
    // Real Slider
    Box(
        Modifier
            .padding(
                top = 15.dp,
            ).padding(horizontal = 20.dp)
            .then(sliderModifier),
    ) {
        if (liveTimeline.isLive) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .padding(horizontal = 3.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color.White),
                )
            }
        } else {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Crossfade(liveTimeline.loading) {
                    if (it) {
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                            LinearProgressIndicator(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .padding(
                                            horizontal = 3.dp,
                                        ).clip(
                                            RoundedCornerShape(8.dp),
                                        ),
                                color = Color.Gray,
                                trackColor = Color.DarkGray,
                                strokeCap = StrokeCap.Round,
                            )
                        }
                    } else {
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                            LinearProgressIndicator(
                                progress = { liveTimeline.bufferedPercent.toFloat() / 100 },
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .padding(
                                            horizontal = 3.dp,
                                        ).clip(
                                            RoundedCornerShape(8.dp),
                                        ),
                                color = Color.Gray,
                                trackColor =
                                    Color.Gray.copy(
                                        alpha = 0.6f,
                                    ),
                                strokeCap = StrokeCap.Round,
                                drawStopIndicator = {},
                            )
                        }
                    }
                }
            }
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                Slider(
                    // material3 1.5.0-alpha25 keeps a
                    // binary-compatibility overload of Slider that
                    // accepts valueRange and then forwards without
                    // it, so the slider silently runs on the
                    // default 0f..1f and anything larger is clamped
                    // to a full track. Hand it a fraction instead;
                    // sliderValue stays on the 0..100 scale that
                    // UIEvent.UpdateProgress and the time labels
                    // are built around.
                    value = sliderPosition / 100f,
                    onValueChangeFinished = {
                        sliding = false
                        actions.onSliderChangeFinished()
                    },
                    onValueChange = {
                        sliding = true
                        sliderPosition = it * 100f
                        actions.onSliderChange(it * 100f)
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 3.dp)
                            .align(
                                Alignment.TopCenter,
                            ),
                    track = { sliderState ->
                        SliderDefaults.Track(
                            modifier =
                                Modifier
                                    .height(5.dp),
                            enabled = true,
                            sliderState = sliderState,
                            colors =
                                SliderDefaults.colors().copy(
                                    thumbColor = state.sliderTrackColor,
                                    activeTrackColor = state.sliderTrackColor,
                                    inactiveTrackColor = Color.Transparent,
                                ),
                            thumbTrackGapSize = 0.dp,
                            drawTick = { _, _ -> },
                            drawStopIndicator = null,
                        )
                    },
                    thumb = {
                        SliderDefaults.Thumb(
                            modifier =
                                Modifier
                                    .height(18.dp)
                                    .width(8.dp)
                                    .padding(
                                        vertical = 4.dp,
                                    ),
                            thumbSize = DpSize(8.dp, 8.dp),
                            interactionSource =
                                remember {
                                    MutableInteractionSource()
                                },
                            colors =
                                SliderDefaults.colors().copy(
                                    thumbColor = state.sliderTrackColor,
                                    activeTrackColor = state.sliderTrackColor,
                                    inactiveTrackColor = Color.Transparent,
                                ),
                            enabled = true,
                        )
                    },
                )
            }
        }
    }
    // Time Layout
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = liveTimeline.elapsedLabel(sliderPosition / 100f),
            style = typo().bodyMedium,
            color = state.secondaryTextColor(),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Left,
        )
        AnimatedVisibility(
            enter = fadeIn(),
            exit = fadeOut(),
            visible = liveTimeline.isCrossfading,
        ) {
            val sweepTransition = rememberInfiniteTransition(label = "nowPlayingCrossfadeSweep")
            val crossfadeSweep by sweepTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(3200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "nowPlayingSweepHead",
            )
            // Same effect as the desktop MiniPlayer label: a
            // highlight sweeping through the glyphs via a text
            // brush — no overlay, no clipping.
            val shimmerSpan = 140f
            val shimmerHead = crossfadeSweep * (shimmerSpan * 3f) - shimmerSpan
            val labelColor = typo().bodyMedium.color
            Text(
                text = stringResource(Res.string.crossfading),
                style =
                    typo().bodyMedium.copy(
                        brush =
                            Brush.horizontalGradient(
                                0f to labelColor.copy(alpha = 0.45f),
                                // The sweep head is PURE white, not the resting label colour — the label
                                // colour is an adaptive grey, and a grey gleam reads as no gleam at all.
                                0.5f to Color.White,
                                1f to labelColor.copy(alpha = 0.45f),
                                startX = shimmerHead,
                                endX = shimmerHead + shimmerSpan,
                                tileMode = TileMode.Clamp,
                            ),
                    ),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = liveTimeline.lengthLabel(),
            style = typo().bodyMedium,
            color = state.secondaryTextColor(),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Right,
        )
    }

    Spacer(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(5.dp),
    )
    // Control Button Layout
    PlayerControlLayout(
        state.controllerState,
    ) {
        actions.onUIEvent(it)
    }
}

/**
 * Thin, Spotify-style progress bar shown beneath the track info row when fullscreen Canvas
 * controls are minimized. Collects [NowPlayingContentState.timelineFlow] locally so ticks never
 * recompose the parent Now Playing layout.
 */
@Composable
internal fun SpotifyCanvasMinimizedProgressBar(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    modifier: Modifier = Modifier,
) = LeftToRight {
    val liveTimeline by state.timelineFlow.collectAsStateWithLifecycle()
    var sliding by remember { mutableStateOf(false) }
    var sliderPosition by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(liveTimeline, sliding) {
        if (!sliding && liveTimeline.total > 0L) {
            sliderPosition = (liveTimeline.current.toFloat() * 100f / liveTimeline.total.toFloat()).coerceIn(0f, 100f)
        }
    }
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (liveTimeline.isLive) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Color.White),
            )
        } else {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                val fraction = (sliderPosition / 100f).coerceIn(0f, 1f)
                Slider(
                    value = fraction,
                    onValueChangeFinished = {
                        sliding = false
                        actions.onSliderChangeFinished()
                    },
                    onValueChange = {
                        sliding = true
                        sliderPosition = it * 100f
                        actions.onSliderChange(it * 100f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    track = { sliderState ->
                        val activeFraction =
                            (
                                (sliderState.value - sliderState.valueRange.start) /
                                    (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(0.0001f)
                            ).coerceIn(0f, 1f)
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.28f)),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth(activeFraction)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(state.sliderTrackColor),
                            )
                        }
                    },
                    thumb = {
                        Box(
                            modifier =
                                Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(state.sliderTrackColor),
                        )
                    },
                )
            }
        }
    }
}
