package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.CarouselItemDrawInfo
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.home.Content
import com.maxrave.domain.data.model.home.HomeItem
import com.maxrave.domain.utils.connectArtists
import com.maxrave.domain.utils.toListName
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toTrack
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.ui.HorizontalScrollBar
import com.maxrave.simpmusic.extension.mouseDragScroll
import com.maxrave.simpmusic.extension.smoothScrimBrush
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.theme.LocalForcedDarkColorScheme
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_HERO_MS
import com.maxrave.simpmusic.utils.THUMB_HEADER_HERO_PX
import com.maxrave.simpmusic.utils.enqueueArtworkPrefetch
import com.maxrave.simpmusic.utils.rememberOptimizedImageRequest
import com.maxrave.simpmusic.utils.rememberRamFirstTransform
import com.maxrave.simpmusic.viewModel.HomeViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.radio

// The large card's target width. Fixed rather than a share of the row, so a wider row fits more
// large cards instead of the same two stretched wider.
private val HERO_TARGET_WIDTH = 360.dp
private val DISCOVER_CARD_SHAPE = RoundedCornerShape(28.dp)

@Immutable
private data class DiscoverCardUi(
    val content: Content,
    val videoId: String,
    val title: String,
    val subtitle: String,
    val thumbUrl: String?,
    val isLive: Boolean,
)

/**
 * "Your daily discover" as ArchiveTune's hero carousel: large cards in the middle, narrow
 * neighbours, and the song's name on the art over a scrim. The carousel fits as many large cards
 * of about [HERO_TARGET_WIDTH] as the row holds (Material's hero keylines pick the count closest to
 * the target), so a phone shows one and a desktop window more as it widens.
 * Tapping a neighbour brings it to the middle; tapping the middle card starts the song's radio, a
 * long press opens the song menu, and on a pointer device the card's play button shows on hover.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeDiscoverSection(
    data: HomeItem,
    navController: NavController,
    homeViewModel: HomeViewModel,
) {
    val cards =
        remember(data.contents) {
            val playable =
                data.contents
                    .asSequence()
                    .filterNotNull()
                    .filter { !it.videoId.isNullOrBlank() }
                    .distinctBy { it.videoId }
                    .toList()
            val squareOnly = playable.filter { it.homeCardAspectRatio() == 1f }
            val chosen = squareOnly.ifEmpty { playable }
            chosen.map { song ->
                DiscoverCardUi(
                    content = song,
                    videoId = song.videoId.orEmpty(),
                    title = song.title,
                    subtitle =
                        listOfNotNull(
                            song.artists
                                ?.toListName()
                                ?.connectArtists()
                                ?.takeIf { it.isNotBlank() },
                            song.album?.name?.takeIf { it.isNotBlank() },
                        ).joinToString(" • "),
                    thumbUrl = song.thumbnails.lastOrNull()?.url,
                    isLive = song.isLive,
                )
            }
        }
    if (cards.isEmpty()) return

    var sheetTrack by remember { mutableStateOf<Track?>(null) }
    sheetTrack?.let { track ->
        NowPlayingBottomSheet(
            onDismiss = { sheetTrack = null },
            song = track.toSongEntity(),
            navController = navController,
        )
    }

    val state = rememberCarouselState { cards.size }
    // The carousel's own default, named so a mouse drag released on Desktop advances the same one card.
    val flingBehavior = CarouselDefaults.singleAdvanceFlingBehavior(state = state)
    val scope = rememberCoroutineScope()
    val isDesktop = getPlatform() == Platform.Desktop
    val radioLabel = stringResource(Res.string.radio)
    val platformContext = LocalPlatformContext.current
    val holderPainter = rememberHolderPainter()
    val imageTransform = rememberRamFirstTransform(fallbackPlaceholder = holderPainter, error = holderPainter)

    val scrimColor = MaterialTheme.colorScheme.scrim
    val discoverScrimBrush =
        remember(scrimColor) {
            smoothScrimBrush(
                from = scrimColor.copy(alpha = 0f),
                to = scrimColor.copy(alpha = 0.78f),
                startFraction = 0.45f,
            )
        }

    // The scrim is dark in either theme, so resolve force-dark colors and typography once per
    // section instead of instantiating MaterialExpressiveTheme per card.
    val darkScheme = LocalForcedDarkColorScheme.current ?: MaterialTheme.colorScheme
    val darkTypo = typo(colorScheme = darkScheme, forceDark = true)
    val titleStyle = darkTypo.headlineMedium
    val subtitleStyle = darkTypo.bodyMedium
    val titleColor = darkScheme.onSurface
    val subtitleColor = darkScheme.onSurfaceVariant

    LaunchedEffect(cards, state, platformContext) {
        snapshotFlow { state.currentItem }
            .distinctUntilChanged()
            .collect { current ->
                val start = (current - 1).coerceAtLeast(0)
                val end = (current + 2).coerceAtMost(cards.lastIndex)
                for (i in start..end) {
                    enqueueArtworkPrefetch(
                        platformContext = platformContext,
                        rawUrl = cards[i].thumbUrl,
                        targetPx = THUMB_HEADER_HERO_PX,
                    )
                }
            }
    }

    Column {
        HomeSectionHeader(data = data, navController = navController, onPlayAll = { homeViewModel.playAll(data) })
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // A phone narrower than two targets still gets one large card with neighbours beside it.
            val heroWidth = (maxWidth * 0.74f).coerceAtMost(HERO_TARGET_WIDTH)
            val carouselModifier =
                Modifier
                    .fillMaxWidth()
                    // Match the top gap from regular cards' 10dp padding, plus bottom breathing
                    // room on Android where there is no desktop HorizontalScrollBar underneath.
                    .padding(top = 10.dp, bottom = if (isDesktop) 0.dp else 12.dp)
                    .height(320.dp)
                    .let { if (isDesktop) it.mouseDragScroll(state, flingBehavior) else it }
            HorizontalCenteredHeroCarousel(
                state = state,
                maxItemWidth = heroWidth,
                itemSpacing = 8.dp,
                flingBehavior = flingBehavior,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = carouselModifier,
            ) { index ->
                val card = cards.getOrNull(index) ?: return@HorizontalCenteredHeroCarousel
                val info = carouselItemDrawInfo
                // A neighbour is only brought to the middle; the middle card is the one that plays.
                val play: () -> Unit = {
                    if (info.isHero()) {
                        card.content.playRadio(homeViewModel, radioLabel)
                    } else {
                        scope.launch { state.animateScrollToItem(index) }
                    }
                }
                val (hoverModifier, hovered) =
                    if (isDesktop) {
                        rememberCardHover(enabled = true)
                    } else {
                        Modifier to false
                    }
                val imageRequest =
                    rememberOptimizedImageRequest(
                        rawUrl = card.thumbUrl,
                        targetPx = THUMB_HEADER_HERO_PX,
                        crossfadeMs = IMAGE_CROSSFADE_HERO_MS,
                    )
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(hoverModifier)
                        .maskClip(DISCOVER_CARD_SHAPE)
                        .combinedClickable(
                            onClick = play,
                            onLongClick = { sheetTrack = card.content.toTrack() },
                        ),
                ) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        transform = imageTransform,
                        contentScale = ContentScale.Crop,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .let { if (isDesktop) it.hoverZoom(hovered) else it },
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(discoverScrimBrush),
                    )
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 20.dp, end = 64.dp, bottom = 20.dp),
                    ) {
                        Text(
                            text = card.title,
                            // The size of Home's section titles (HomeSectionHeader).
                            style = titleStyle,
                            color = titleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (card.isLive) {
                                LiveBadge(modifier = Modifier.padding(end = 6.dp))
                            }
                            Text(
                                text = card.subtitle,
                                style = subtitleStyle,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (isDesktop) {
                        HoverPlayButton(visible = hovered && info.isHero(), onClick = play)
                    }
                }
            }
        }
        if (isDesktop) {
            HorizontalScrollBar(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        // The cards end flush with the carousel, so the gap other shelves get from their
                        // cards' own bottom padding is added here.
                        .padding(start = 16.dp, top = 10.dp, end = 16.dp),
                scrollState = state,
                itemCount = cards.size,
            )
        }
    }
}

// 0 while the item sits in a narrow neighbour slot, 1 once it is the full-size middle card.
@OptIn(ExperimentalMaterial3Api::class)
private fun CarouselItemDrawInfo.heroFraction(): Float =
    if (maxSize <= minSize) 1f else ((size - minSize) / (maxSize - minSize)).coerceIn(0f, 1f)

@OptIn(ExperimentalMaterial3Api::class)
private fun CarouselItemDrawInfo.isHero(): Boolean = heroFraction() > 0.9f
