package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.materialkolor.PaletteStyle
import com.materialkolor.ktx.themeColorOrNull
import com.materialkolor.rememberDynamicColorScheme
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.ui.toReadableBitmap
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.extension.elapsedLabel
import com.maxrave.simpmusic.extension.formatDuration
import com.maxrave.simpmusic.extension.lengthLabel
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.smoothScrimBrush
import com.maxrave.simpmusic.getPlatform
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import com.maxrave.simpmusic.ui.component.LyricText
import com.maxrave.simpmusic.ui.component.ExplicitBadge
import com.maxrave.simpmusic.ui.component.PersistentMarqueeState
import com.maxrave.simpmusic.ui.component.SmoothMarqueeText
import com.maxrave.simpmusic.ui.component.heartBurst
import com.maxrave.simpmusic.ui.component.rememberHeartBurstState
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.component.rememberLyricLayoutDirection
import com.maxrave.simpmusic.ui.icon.AddCircleOutline
import com.maxrave.simpmusic.ui.icon.CheckCircle
import com.maxrave.simpmusic.ui.icon.CommentOutline
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.FavoriteBorder
import com.maxrave.simpmusic.ui.icon.Headphones
import com.maxrave.simpmusic.ui.icon.Info
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.PlaylistAdd
import com.maxrave.simpmusic.ui.icon.QueueMusic
import com.maxrave.simpmusic.ui.icon.Repeat
import com.maxrave.simpmusic.ui.icon.RepeatOne
import com.maxrave.simpmusic.ui.icon.Shuffle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.screen.player.content.applemusic.AudioOutputSheetHost
import com.maxrave.simpmusic.ui.screen.player.content.expressive.ExpressiveTransportRow
import com.maxrave.simpmusic.ui.screen.player.content.expressive.WavySeekBar
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.seed
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.audio_output
import simpmusic.composeapp.generated.resources.comments
import simpmusic.composeapp.generated.resources.crossfading
import simpmusic.composeapp.generated.resources.now_playing_upper
import simpmusic.composeapp.generated.resources.radio_mix_upper

/**
 * The Material 3 Expressive ("Tonal pills") Now Playing style.
 *
 * A full dark tonal scheme is derived from the artwork palette (materialKolor Vibrant) and
 * everything renders through Material color roles — no black gradient, no hardcoded whites
 * on semantic surfaces. Layout skeleton (scroll, artwork pager sync, vertical rhythm,
 * below-the-fold cards, sticky toolbar) mirrors [NowPlayingContentSpotify] one-to-one so
 * both styles behave identically; only the presentation differs.
 *
 * Apple Music's animated artwork plays the Apple Music style's way instead (see
 * [AppleMusicAnimatedArtworkPage]), under controls that never hide.
 *
 * Canvas mode behaves exactly like Classic: when a Spotify canvas exists the page goes flat
 * black, the canvas plays fullscreen as the bottom layer of the current pager page and the
 * artwork card hides while keeping its layout slot. The info block fades with
 * [NowPlayingContentState.controlLayoutAlpha], a tap on the page toggles it via
 * [NowPlayingContentActions.onToggleControls], and while hidden
 * ([NowPlayingContentState.showControlLayout] false) the Classic "unfocused" metadata
 * overlay renders over the info area. The shell owns the auto-hide state machine.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingContentM3Expressive(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    NowPlayingExpressiveTheme(state = state) {
        NowPlayingM3ExpressiveLayout(state = state, actions = actions)
    }
}

/**
 * This style's colour system, shared with the fullscreen lyrics landscape layout, which renders
 * this style's track row and playback controls and must colour them the same way.
 */
@Composable
internal fun NowPlayingExpressiveTheme(
    state: NowPlayingContentState,
    content: @Composable () -> Unit,
) {
    // === 1. Color system: full dark scheme derived from the artwork ===
    // Seeded the way Material You seeds from a wallpaper: quantize the artwork and score the colours
    // by population and chroma. Not from the shell's palette colour: that is the cover's DARK
    // swatch, chosen for Classic's gradient, and on a light cover it is often a near-grey line whose
    // stray hue the Vibrant style below blows up into a colour the cover does not have (a pink
    // sleeve came out green). The app seed stands in until it resolves, and for a colourless cover.
    val artwork = state.screenData.bitmap
    val artworkSeed by produceState<Color?>(initialValue = null, artwork) {
        value =
            artwork?.let { image ->
                withContext(Dispatchers.Default) {
                    runCatching { image.toReadableBitmap(SEED_SAMPLE_PX, SEED_SAMPLE_PX).themeColorOrNull() }.getOrNull()
                }
            }
    }
    val seedColor = artworkSeed ?: seed
    // Track changes must GLIDE between palettes: the shell's startColor spring is quick, and a
    // whole tonal scheme snapping at once reads as a flash. 800ms matches the palette crossfade
    // feel of the other immersive screens.
    val animatedSeedColor by animateColorAsState(
        targetValue = seedColor,
        animationSpec = tween(durationMillis = 800),
        label = "m3eSeedColor",
    )
    // The scheme is remembered on its seed, so feeding it the raw animated colour rebuilds the
    // whole tonal palette on every frame of the 800ms glide. Quantizing the seed to 1/16 steps
    // rebuilds it only when the colour has moved perceptibly; at rest the exact seed is used, so
    // the settled scheme is the one the un-quantized colour would have produced.
    val schemeSeedColor =
        if (animatedSeedColor == seedColor) {
            seedColor
        } else {
            Color(
                red = (animatedSeedColor.red * 16).roundToInt() / 16f,
                green = (animatedSeedColor.green * 16).roundToInt() / 16f,
                blue = (animatedSeedColor.blue * 16).roundToInt() / 16f,
                alpha = animatedSeedColor.alpha,
            )
        }
    val derivedScheme =
        rememberDynamicColorScheme(
            seedColor = schemeSeedColor,
            isDark = true,
            isAmoled = false,
            style = PaletteStyle.Vibrant,
        )
    MaterialExpressiveTheme(colorScheme = derivedScheme) {
        content()
    }
}

// The artwork is scored at this size: the seed depends on which colours cover the sleeve and how
// strongly, which a full-resolution read would only make slower to find.
private const val SEED_SAMPLE_PX = 112

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NowPlayingM3ExpressiveLayout(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val screenInfo = getScreenSizeInfo()
    val localDensity = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme

    val isRepeatOne = state.controllerState.repeatState is RepeatState.One
    var showOutputSheet by rememberSaveable { mutableStateOf(false) }

    // Canvas mode fades the info block in and out. The shell's shared 500ms linear alpha exposes
    // a long half-blended phase in which container-backed buttons pick up the bright canvas
    // behind them and read lighter than the header's (which never fades, like Classic) — the
    // "top bar buttons are darker" report. Fading IN fast makes that frame effectively
    // invisible; fading OUT keeps Classic's relaxed 500ms feel. Steady states are untouched.
    val m3eControlsAlpha by animateFloatAsState(
        targetValue = if (state.showControlLayout) 1f else 0f,
        animationSpec =
            tween(
                durationMillis = if (state.showControlLayout) 180 else 500,
                easing = LinearEasing,
            ),
        label = "m3eControlsAlpha",
    )

    // === 2. Vertical rhythm — identical mechanism to NowPlayingContentSpotify ===
    // The pre-fold section fills exactly one screen: measured header/artwork/info heights,
    // and the artwork sits between two equal gaps of `middleLayoutPaddingDp`.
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
        // Unlike Classic, the M3E artwork frame CHANGES height (square ↔ the video's shape while
        // a video plays), so the fold math must re-run when the measured middle height moves too —
        // without this key the gap keeps the previous track's numbers and the layout drifts.
        middleLayoutHeightDp,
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

    // Video overlay controls (fullscreen / ±5s / subtitles) auto-hide after 3s.
    var showHideFullscreenOverlay by rememberSaveable {
        mutableStateOf(false)
    }
    LaunchedEffect(key1 = showHideFullscreenOverlay) {
        if (showHideFullscreenOverlay) {
            delay(3000)
            showHideFullscreenOverlay = false
        }
    }

    Box {
        Column(
            Modifier
                .verticalScroll(
                    state.mainScrollState,
                    enabled = state.isExpanded && (state.showControlLayout || state.screenData.fullscreenCanvas() == null),
                )
                // Tonal design: the page is a plain surface — the artwork card carries the
                // color. While a canvas is active (showHideMiddleLayout is false exactly
                // then) the page goes flat black instead, exactly like Classic.
                .background(if (state.showHideMiddleLayout) colorScheme.surface else Color.Black),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // === 4. Artwork pager — same state/sync as Classic, card presentation ===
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
                        ExpressiveArtworkCardPage(
                            state = state,
                            actions = actions,
                            page = page,
                            topAppBarHeightDp = topAppBarHeightDp,
                            middleLayoutPaddingDp = middleLayoutPaddingDp,
                            showHideFullscreenOverlay = showHideFullscreenOverlay,
                            onToggleFullscreenOverlay = {
                                showHideFullscreenOverlay = !showHideFullscreenOverlay
                            },
                        )
                    }
                }

                // === 3. Header row ===
                Row(
                    verticalAlignment = Alignment.CenterVertically,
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
                            ).padding(top = 8.dp, start = 20.dp, end = 20.dp),
                ) {
                    IconButton(
                        onClick = { actions.onDismiss() },
                        shape = CircleShape,
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = colorScheme.surfaceContainerHigh,
                                contentColor = colorScheme.onSurface,
                            ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = state.dismissIcon,
                            contentDescription = "",
                        )
                    }
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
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
                    IconButton(
                        onClick = { actions.onShowMoreSheet() },
                        shape = RoundedCornerShape(14.dp),
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = colorScheme.surfaceContainerHigh,
                                contentColor = colorScheme.onSurface,
                            ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = SimpIcons.MoreVert,
                            contentDescription = "",
                        )
                    }
                }

                Column {
                    Spacer(
                        modifier =
                            Modifier.height(
                                topAppBarHeightDp.dp,
                            ),
                    )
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

                        // The artwork card is rendered by the pager above; reserve the same
                        // vertical space so the info layout keeps its Y position. Spacer has
                        // no pointer input so pager swipes fall through. Its ratio MUST match
                        // the card's slot (the video's shape capped at square while a video
                        // plays, else square) or the fold math drifts from what the pager
                        // actually draws — hence the one shared expressiveCardSlotRatio().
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
                                    }.aspectRatio(state.expressiveCardSlotRatio()),
                        )

                        // === 5. Inline current-lyric line, centered in the lower gap ===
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
                            val currentLyricLineText =
                                if (!hasSyncedLyrics ||
                                    state.screenData.fullscreenCanvas() != null ||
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

                        // === 6. Info block ===
                        Box {
                            Column(
                                Modifier
                                    .alpha(m3eControlsAlpha)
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
                                ExpressiveTrackInfoRow(
                                    state = state,
                                    actions = actions,
                                    marqueeActive = state.isMarqueeActive && state.showControlLayout && !state.shouldShowToolbar,
                                )
                                if (getPlatform() == Platform.Android) {
                                    ExpressivePlaybackControls(
                                        state = state,
                                        actions = actions,
                                        sliderModifier = Modifier,
                                    )
                                } else {
                                    Spacer(Modifier.height(16.dp))
                                }
                                Spacer(Modifier.height(12.dp))
                                ExpressiveConnectedGroup(
                                    state = state,
                                    actions = actions,
                                    onOpenOutput = { showOutputSheet = true },
                                )
                            }
                        }
                    }
                    // === 7. Below the fold ===
                    Box(
                        modifier =
                            Modifier.alpha(
                                if (state.screenData.fullscreenCanvas() != null) state.controlLayoutAlpha else 1f,
                            ),
                    ) {
                        ExpressiveBelowTheFold(state = state, actions = actions)
                    }
                }
            }
        }
        // Spotify-style minimized Canvas overlay anchored above system navigation bars.
        AnimatedVisibility(
            visible = !state.showControlLayout && state.screenData.fullscreenCanvas() != null,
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
                    ExpressiveTrackInfoRow(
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
        // === 8. Collapsed sticky toolbar ===
        ExpressiveCollapsedToolbar(state = state, actions = actions)
    }

    if (showOutputSheet) {
        AudioOutputSheetHost(
            castState = state.castState,
            onDismiss = { showOutputSheet = false },
        )
    }
}

/**
 * Title + artist + the two 48dp tonal circles (YouTube liked, favourite heart).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExpressiveTrackInfoRow(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    showCanvasThumbnail: Boolean = true,
    marqueeActive: Boolean = state.isMarqueeActive,
    titleMarqueeState: PersistentMarqueeState = state.marqueeStates.title,
    artistMarqueeState: PersistentMarqueeState = state.marqueeStates.artist,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // While a canvas hides the big artwork, a small thumbnail joins the row — Classic
        // verbatim (its shared NowPlayingTrackInfoRow does exactly this). Switched off by the
        // fullscreen lyrics landscape layout, which shows the full artwork right above the row.
        AnimatedVisibility(showCanvasThumbnail && state.screenData.fullscreenCanvas() != null) {
            val miniThumbRequest =
                com.maxrave.simpmusic.utils.rememberOptimizedImageRequest(
                    rawUrl = state.screenData.thumbnailURL,
                    targetPx = com.maxrave.simpmusic.utils.THUMB_SMALL_PX,
                    crossfadeMs = com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_FAST_MS,
                )
            val squareHolderPainter = rememberHolderPainter(square = true)
            AsyncImage(
                model = miniThumbRequest,
                transform =
                    com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                        fallbackPlaceholder = squareHolderPainter,
                        error = squareHolderPainter,
                    ),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier =
                    Modifier
                        .heightIn(0.dp, 55.dp)
                        .width(55.dp)
                        .padding(end = 10.dp)
                        .clip(
                            ArtworkShape,
                        ).align(Alignment.CenterVertically),
            )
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
            Spacer(modifier = Modifier.size(12.dp))
            IconButton(
                onClick = { actions.onShowAddToPlaylist() },
                shape = CircleShape,
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurface,
                    ),
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = SimpIcons.AddCircleOutline,
                    contentDescription = "",
                )
            }
        }
        Spacer(modifier = Modifier.size(8.dp))
        val likeBurst = rememberHeartBurstState()
        FilledIconToggleButton(
            checked = state.controllerState.isLiked,
            onCheckedChange = {
                // Fire on the TAP that likes, never on the state — see HeartBurstState's doc.
                if (!state.controllerState.isLiked) likeBurst.fire()
                actions.onUIEvent(UIEvent.ToggleLike)
            },
            shape = CircleShape,
            colors =
                IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = colorScheme.surfaceContainerHigh,
                    contentColor = colorScheme.onSurfaceVariant,
                    checkedContainerColor = colorScheme.primaryContainer,
                    checkedContentColor = colorScheme.onPrimaryContainer,
                ),
            // The burst draws outside the 48dp bounds; the button's own shape clip is internal
            // (on its Surface), so sparks fired from this outer modifier are not trimmed.
            modifier = Modifier.size(48.dp).heartBurst(likeBurst),
        ) {
            Crossfade(targetState = state.controllerState.isLiked) { liked ->
                Icon(
                    imageVector = if (liked) SimpIcons.Favorite else SimpIcons.FavoriteBorder,
                    contentDescription = "",
                )
            }
        }
    }
}

/**
 * Wavy seek bar + time row + transport — the playback half of the info block, shared with the
 * fullscreen lyrics landscape layout. Must be composed inside [NowPlayingExpressiveTheme]. Emits
 * straight into the caller's Column: isElementVisible (passed in through [sliderModifier]) compares
 * the seek bar against its PARENT layout, so a wrapper here would change what it compares against.
 */
@Composable
internal fun ColumnScope.ExpressivePlaybackControls(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    sliderModifier: Modifier = Modifier,
    showShuffleAndRepeat: Boolean = false,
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
    val colorScheme = MaterialTheme.colorScheme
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
                        .height(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color.White),
                )
            }
        } else {
            WavySeekBar(
                progressFraction = sliderPosition / 100f,
                isPlaying = state.controllerState.isPlaying,
                // Classic swaps the slider color to the rainbow while
                // crossfading (state.sliderTrackColor); tonal primary
                // otherwise.
                activeColor =
                    if (liveTimeline.isCrossfading) {
                        state.sliderTrackColor
                    } else {
                        colorScheme.primary
                    },
                trackColor = colorScheme.secondaryContainer,
                thumbColor = colorScheme.primary,
                onSliderChange = { newValue ->
                    sliding = true
                    sliderPosition = newValue
                    actions.onSliderChange(newValue)
                },
                onSliderChangeFinished = {
                    sliding = false
                    actions.onSliderChangeFinished()
                },
            )
        }
    }
    // Time row — same math and negative guard as Classic
    // (formatDuration renders any negative as NA:NA).
    Row(
        Modifier
            .fillMaxWidth()
            // Drawn 8dp closer to the wave without shrinking the
            // seekbar's 40dp touch target or moving the layout slot:
            // the same 8dp visually opens the gap to the transport
            // row below (owner: times sat too far from the slider,
            // too close to the controls).
            .offset(y = (-8).dp)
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
            val sweepTransition = rememberInfiniteTransition(label = "m3eCrossfadeSweep")
            val crossfadeSweep by sweepTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(3200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "m3eSweepHead",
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
                .height(8.dp),
    )
    ExpressiveTransportRow(
        controllerState = state.controllerState,
        loading = state.timelineState.loading,
        onUIEvent = actions.onUIEvent,
        modifier = Modifier.padding(horizontal = 20.dp),
        showShuffleAndRepeat = showShuffleAndRepeat,
    )
}

/**
 * Connected button group: seven 48dp-tall slots with 3dp gaps and rounded end caps —
 * Info | Output | Shuffle | Repeat | Add-to-playlist | Queue | Comments.
 */
@Composable
private fun ExpressiveConnectedGroup(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    onOpenOutput: () -> Unit,
) = LeftToRight {
    val colorScheme = MaterialTheme.colorScheme
    val startCap = RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 24.dp)
    val endCap = RoundedCornerShape(topStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp)
    val middle = RoundedCornerShape(6.dp)
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(48.dp),
    ) {
        ExpressiveConnectedSlot(
            shape = startCap,
            onClick = { actions.onShowInfo() },
        ) {
            Icon(
                imageVector = SimpIcons.Info,
                contentDescription = "",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        // Output — the phone's own outputs and the Cast receivers in one sheet, the same one the
        // Apple Music style opens. Every build has outputs to pick, so the slot is never hidden.
        // An active Cast session tints primary, like Classic's cyan.
        ExpressiveConnectedSlot(
            shape = middle,
            onClick = onOpenOutput,
        ) {
            Icon(
                imageVector = SimpIcons.Headphones,
                contentDescription = stringResource(Res.string.audio_output),
                tint = if (state.castState.isRemote) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        ExpressiveConnectedSlot(
            shape = middle,
            active = state.controllerState.isShuffle,
            onClick = { actions.onUIEvent(UIEvent.Shuffle) },
        ) {
            Crossfade(targetState = state.controllerState.isShuffle, label = "expressiveShuffle") { isShuffle ->
                Icon(
                    imageVector = SimpIcons.Shuffle,
                    contentDescription = "",
                    tint = if (isShuffle) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        ExpressiveConnectedSlot(
            shape = middle,
            active = state.controllerState.repeatState !is RepeatState.None,
            onClick = { actions.onUIEvent(UIEvent.Repeat) },
        ) {
            Crossfade(targetState = state.controllerState.repeatState, label = "expressiveRepeat") { rs ->
                when (rs) {
                    is RepeatState.None -> {
                        Icon(
                            imageVector = SimpIcons.Repeat,
                            contentDescription = "",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    RepeatState.All -> {
                        Icon(
                            imageVector = SimpIcons.Repeat,
                            contentDescription = "",
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    RepeatState.One -> {
                        Icon(
                            imageVector = SimpIcons.RepeatOne,
                            contentDescription = "",
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
        ExpressiveConnectedSlot(
            shape = middle,
            onClick = { actions.onShowAddToPlaylist() },
        ) {
            Icon(
                imageVector = SimpIcons.PlaylistAdd,
                contentDescription = "Add to Playlist",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        ExpressiveConnectedSlot(
            shape = middle,
            onClick = { actions.onShowQueue() },
        ) {
            Icon(
                imageVector = SimpIcons.QueueMusic,
                contentDescription = "",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        ExpressiveConnectedSlot(
            shape = endCap,
            onClick = { actions.onShowComments() },
        ) {
            Icon(
                imageVector = SimpIcons.CommentOutline,
                contentDescription = stringResource(Res.string.comments),
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun RowScope.ExpressiveConnectedSlot(
    shape: Shape,
    onClick: (() -> Unit)?,
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val container = if (active) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = container,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    } else {
        Surface(
            shape = shape,
            color = container,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}
