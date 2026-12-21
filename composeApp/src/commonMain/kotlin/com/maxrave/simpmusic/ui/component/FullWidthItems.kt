package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_FAST_MS
import com.maxrave.simpmusic.utils.THUMB_SMALL_PX
import com.maxrave.simpmusic.utils.findExistingArtworkBitmap
import com.maxrave.simpmusic.utils.rememberOptimizedImageRequest
import com.maxrave.simpmusic.utils.rememberRamFirstTransform
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.ArtistEntity
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.PodcastsEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.searchResult.albums.AlbumsResult
import com.maxrave.domain.data.model.searchResult.artists.ArtistsResult
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.type.ArtistType
import com.maxrave.domain.data.type.PlaylistType
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.connectArtists
import com.maxrave.domain.utils.isLive
import com.maxrave.domain.utils.toListName
import com.maxrave.simpmusic.ui.icon.Add
import com.maxrave.simpmusic.ui.icon.Check
import com.maxrave.simpmusic.ui.icon.DownloadForOffline
import com.maxrave.simpmusic.ui.icon.DragHandle
import com.maxrave.simpmusic.ui.icon.ErrorOutline
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.PushPin
import com.maxrave.simpmusic.ui.icon.QueueMusic
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.SkipNext
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.LocalForceDarkText
import com.maxrave.simpmusic.ui.theme.seed
import com.maxrave.simpmusic.ui.theme.typo
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import multiplatform.network.cmptoast.ToastGravity
import multiplatform.network.cmptoast.showToast
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.add_to_queue
import simpmusic.composeapp.generated.resources.album
import simpmusic.composeapp.generated.resources.artists
import simpmusic.composeapp.generated.resources.play_next
import simpmusic.composeapp.generated.resources.playlist
import simpmusic.composeapp.generated.resources.podcasts
import simpmusic.composeapp.generated.resources.radio
import simpmusic.composeapp.generated.resources.song_unavailable
import simpmusic.composeapp.generated.resources.you
import kotlin.math.roundToInt

/**
 * This is the song item in the playlist or other places.
 *
 * Multi-selection is opt-in per screen: pass [onLongClick] to let a long press start it, then
 * drive [selectionMode] and [isSelected] from the screen's
 * [com.maxrave.simpmusic.ui.component.selection.SongSelectionState].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongFullWidthItems(
    track: Track? = null,
    index: Int? = null,
    songEntity: SongEntity? = null,
    localSongOverride: SongEntity? = null,
    hasLocalSongOverride: Boolean = false,
    isPlaying: Boolean,
    shouldShowDragHandle: Boolean = false,
    onMoreClickListener: ((videoId: String) -> Unit)? = null,
    onClickListener: ((videoId: String) -> Unit)? = null,
    onAddToQueue: ((videoId: String) -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: ((videoId: String) -> Unit)? = null,
    onSelectToggle: ((videoId: String) -> Unit)? = null,
    modifier: Modifier,
    rightView: @Composable (() -> Unit)? = null,
    forceDark: Boolean = LocalForceDarkText.current,
    isPlaybackActive: Boolean = LocalIsPlaybackActive.current,
) {
    val contentColor = if (forceDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (forceDark) Color(0xC4FFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant
    val maxOffset = 360f
    val coroutineScope = rememberCoroutineScope()
    // Screens that render many rows pass the stored row in (one batch query per screen);
    // only a row without a provider falls back to its own per-row query.
    val lookupVideoId = songEntity?.videoId ?: track?.videoId ?: ""
    val queriedSong by
        if (hasLocalSongOverride) {
            remember { mutableStateOf<SongEntity?>(null) }
        } else {
            val songRepository: SongRepository = koinInject<SongRepository>()
            remember(lookupVideoId) {
                songRepository.getSongAsFlow(lookupVideoId)
            }.collectAsStateWithLifecycle(initialValue = null)
        }
    val storedSong = if (hasLocalSongOverride) localSongOverride else queriedSong
    val downloadState = storedSong?.downloadState ?: DownloadState.STATE_NOT_DOWNLOADED
    // The list's own model says what its source said; the stored row adds what playback learned
    // since, which is the only way a queue row is marked — the queue response shows no LIVE chip.
    val isLive = track?.isLive == true || songEntity?.isLive == true || storedSong?.isLive == true
    val isUnavailable =
        track?.isUnavailable == true ||
            songEntity?.isUnavailable == true ||
            storedSong?.isUnavailable == true
    val unavailableToastText = stringResource(Res.string.song_unavailable)
    val canSwipeToQueue = !isPlaying && !isUnavailable && onAddToQueue != null && !selectionMode
    val offsetX = remember { Animatable(initialValue = 0f) }

    Box(
        modifier =
        modifier,
    ) {
        if (offsetX.value > 0f) {
            Box(Modifier.matchParentSize()) {
                if (offsetX.value >= maxOffset / 2) {
                    // Where Add to queue is blocked the swipe plays the song next instead
                    // (SharedViewModel.addListToQueue), so the icon shows what will happen.
                    val playsNext = rememberAddToQueueBlock() != null
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(start = 15.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Icon(
                            tint = contentColor,
                            imageVector = if (playsNext) SimpIcons.SkipNext else SimpIcons.QueueMusic,
                            contentDescription =
                                stringResource(if (playsNext) Res.string.play_next else Res.string.add_to_queue),
                        )
                    }
                }
            }
        }
        val itemVideoId = track?.videoId ?: songEntity?.videoId ?: ""
        Box(
            modifier =
                modifier
                    .then(
                        if (canSwipeToQueue) {
                            Modifier.offset { IntOffset(offsetX.value.roundToInt(), 0) }
                        } else {
                            Modifier
                        },
                    )
                    .background(
                        if (isSelected) seed.copy(alpha = 0.18f) else Color.Transparent,
                    ).combinedClickable(
                        onClick = {
                            if (selectionMode) {
                                onSelectToggle?.invoke(itemVideoId)
                            } else if (isUnavailable) {
                                showToast(unavailableToastText, ToastGravity.Bottom)
                            } else {
                                onClickListener?.invoke(itemVideoId)
                            }
                        },
                        onLongClick =
                            if (onLongClick != null) {
                                { onLongClick(itemVideoId) }
                            } else {
                                null
                            },
                    )
                    .then(
                        if (canSwipeToQueue) {
                            Modifier.pointerInput(selectionMode, isPlaying, isUnavailable, onAddToQueue != null) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { change, dragAmount ->
                                        if (offsetX.value + dragAmount > 0) {
                                            change.consume()
                                            coroutineScope.launch {
                                                offsetX.snapTo(
                                                    (offsetX.value + dragAmount).coerceAtMost(maxOffset),
                                                )
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (offsetX.value == maxOffset) {
                                            onAddToQueue?.invoke(
                                                track?.videoId ?: songEntity?.videoId ?: "",
                                            )
                                        }
                                        coroutineScope.launch {
                                            offsetX.animateTo(0f)
                                        }
                                    },
                                )
                            }
                        } else {
                            Modifier
                        },
                    ),
        ) {
            val hasTrailingControl = (onMoreClickListener != null && !selectionMode) || rightView != null || shouldShowDragHandle
            Row(
                Modifier
                    .padding(
                        start = 16.dp,
                        end = if (hasTrailingControl) 4.dp else 16.dp,
                        top = 6.dp,
                        bottom = 6.dp,
                    ).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectionMode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier =
                                Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) seed else Color.Transparent)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isSelected) seed else contentColor.copy(alpha = 0.6f),
                                        shape = CircleShape,
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = SimpIcons.Check,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                }
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isPlaying) {
                        AudioPlayingIndicator(
                            isAnimating = isPlaybackActive,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (index == null) {
                        val rawThumb = track?.thumbnails?.lastOrNull()?.url ?: songEntity?.thumbnails
                        val imageRequest =
                            rememberOptimizedImageRequest(
                                rawUrl = rawThumb,
                                targetPx = THUMB_SMALL_PX,
                                crossfadeMs = IMAGE_CROSSFADE_FAST_MS,
                            )
                        val holderPainter = rememberHolderPainter()
                        AsyncImage(
                            model = imageRequest,
                            transform =
                                com.maxrave.simpmusic.utils.rememberRamFirstTransform(
                                    fallbackPlaceholder = holderPainter,
                                    error = holderPainter,
                                ),
                            contentDescription = null,
                            contentScale = ContentScale.FillWidth,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .clip(ArtworkShape),
                        )
                        if (isUnavailable) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .clip(ArtworkShape)
                                        .background(Color.Black.copy(alpha = 0.62f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = SimpIcons.ErrorOutline,
                                    contentDescription = unavailableToastText,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    } else if (isUnavailable) {
                        Icon(
                            imageVector = SimpIcons.ErrorOutline,
                            contentDescription = unavailableToastText,
                            tint = contentColor.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp).align(Alignment.Center),
                        )
                    } else {
                        Text(
                            text = (index + 1).toString(),
                            color = contentColor,
                            style = typo().titleMedium,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
                val isDownloaded = (songEntity != null || track != null) && downloadState == DownloadState.STATE_DOWNLOADED
                val isExplicit = songEntity?.isExplicit ?: (track?.isExplicit ?: false)
                val artistText =
                    remember(track?.artists, songEntity?.artistName) {
                        (
                            track?.artists?.toListName()?.connectArtists()
                                ?: songEntity?.artistName?.connectArtists()
                        ) ?: ""
                    }
                val titleColor = if (isUnavailable) contentColor.copy(alpha = 0.42f) else contentColor
                val artistColor = if (isUnavailable) subtitleColor.copy(alpha = 0.38f) else subtitleColor
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 14.dp, end = if (hasTrailingControl) 2.dp else 0.dp)
                        .align(Alignment.CenterVertically),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Text(
                        text = track?.title ?: songEntity?.title ?: "",
                        style = typo().titleSmall.copy(lineHeight = 18.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = titleColor,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(align = Alignment.CenterVertically),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isDownloaded) {
                            Icon(
                                imageVector = SimpIcons.DownloadForOffline,
                                tint = titleColor,
                                contentDescription = "",
                                modifier = Modifier.size(16.dp).padding(2.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        if (isExplicit) {
                            ExplicitBadge(
                                modifier = Modifier.size(20.dp).padding(1.dp).alpha(if (isUnavailable) 0.42f else 1f),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        // Ahead of the artist, as on Home's cards.
                        if (isLive) LiveBadge(modifier = Modifier.padding(end = 6.dp))
                        Text(
                            text = artistText,
                            style = typo().bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = artistColor,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(align = Alignment.CenterVertically),
                        )
                    }
                }
                if (rightView != null) {
                    Box(modifier = Modifier.alpha(if (isUnavailable) 0.42f else 1f)) {
                        rightView()
                    }
                }
                // Hidden while selecting: the per-item menu moves up to the selection app bar,
                // so one tap cannot mean both "act on this song" and "pick this song".
                if (onMoreClickListener != null && !selectionMode) {
                    RippleIconButton(imageVector = SimpIcons.MoreVert, fillMaxSize = false, tint = contentColor) {
                        if (itemVideoId.isNotBlank()) onMoreClickListener.invoke(itemVideoId)
                    }
                }
                if (shouldShowDragHandle) {
                    Icon(
                        SimpIcons.DragHandle,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SuggestItems(
    track: Track,
    isPlaying: Boolean,
    onClickListener: (() -> Unit)? = null,
    onAddClickListener: (() -> Unit)? = null,
    forceDark: Boolean = LocalForceDarkText.current,
    isPlaybackActive: Boolean = LocalIsPlaybackActive.current,
) {
    val contentColor = if (forceDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (forceDark) Color(0xC4FFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant
    val artistText =
        remember(track.artists) {
            track.artists?.toListName()?.connectArtists() ?: ""
        }
    Box(
        modifier =
            Modifier
                .clickable {
                    onClickListener?.invoke()
                },
    ) {
        Row(
            Modifier
                .padding(vertical = 6.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(40.dp)) {
                if (isPlaying) {
                    AudioPlayingIndicator(
                        isAnimating = isPlaybackActive,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val imageRequest =
                        rememberOptimizedImageRequest(
                            rawUrl = track.thumbnails?.lastOrNull()?.url,
                            targetPx = THUMB_SMALL_PX,
                            crossfadeMs = IMAGE_CROSSFADE_FAST_MS,
                        )
                    AsyncImage(
                        model = imageRequest,
                        placeholder = rememberHolderPainter(),
                        error = rememberHolderPainter(),
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        modifier =
                            Modifier
                                .wrapContentHeight()
                                .fillMaxWidth()
                                .clip(ArtworkShape),
                    )
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 2.dp)
                    .align(Alignment.CenterVertically),
            ) {
                Text(
                    text = track.title,
                    style = typo().titleSmall.copy(lineHeight = 18.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = contentColor,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.CenterVertically),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (track.isLive) LiveBadge(modifier = Modifier.padding(end = 6.dp))
                    Text(
                        text = artistText,
                        style = typo().bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = subtitleColor,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(align = Alignment.CenterVertically),
                    )
                }
            }
            RippleIconButton(
                imageVector = SimpIcons.Add,
                fillMaxSize = false,
                tint = contentColor,
                onClick =
                    onAddClickListener ?: {
                    },
            )
        }
    }
}

@Composable
fun PlaylistFullWidthItems(
    data: PlaylistType,
    onClickListener: (() -> Unit)? = null,
    rightView: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    forceDark: Boolean = LocalForceDarkText.current,
    thumbSize: Dp = 48.dp,
    compactStartPadding: Boolean = false,
) {
    val contentColor = if (forceDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (forceDark) Color(0xC4FFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier =
            modifier
                .clickable {
                    onClickListener?.invoke()
                },
    ) {
        var title = ""
        var thumb = ""
        var firstSubtitle = ""
        var secondSubtitle = ""
        var thirdRowSubtitle: String? = null

        var shouldPin = false

        firstSubtitle =
            when (data.playlistType()) {
                PlaylistType.Type.YOUTUBE_PLAYLIST -> stringResource(Res.string.playlist)
                PlaylistType.Type.RADIO -> stringResource(Res.string.radio)
                PlaylistType.Type.LOCAL -> stringResource(Res.string.playlist)
                PlaylistType.Type.ALBUM -> stringResource(Res.string.album)
                PlaylistType.Type.PODCAST -> stringResource(Res.string.podcasts)
            }
        when (data) {
            is AlbumEntity -> {
                title = data.title
                thumb = data.thumbnails ?: ""
                secondSubtitle = data.artistName?.connectArtists() ?: ""
                thirdRowSubtitle = data.year
            }

            is PlaylistEntity -> {
                title = data.title
                thumb = data.thumbnails
                secondSubtitle = data.author ?: ""
                if (data.description == "PIN") { // LIKED MUSIC
                    shouldPin = true
                }
            }

            is LocalPlaylistEntity -> {
                title = data.title
                thumb = data.thumbnail ?: ""
                secondSubtitle = stringResource(Res.string.you)
            }

            is PlaylistsResult -> {
                title = data.title
                thumb = data.thumbnails.lastOrNull()?.url ?: ""
                secondSubtitle =
                    listOf(data.author, data.itemCount)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
            }

            is AlbumsResult -> {
                title = data.title
                thumb = data.thumbnails.lastOrNull()?.url ?: ""
                secondSubtitle = data.artists.toListName().connectArtists()
                thirdRowSubtitle = data.year
            }

            is PodcastsEntity -> {
                title = data.title
                thumb = data.thumbnail ?: ""
                secondSubtitle = data.authorName
                thirdRowSubtitle = data.description
            }
        }
        val platformContext = LocalPlatformContext.current
        val hasRamBitmap =
            remember(thumb) {
                thumb.isNotBlank() && findExistingArtworkBitmap(platformContext, thumb) != null
            }
        val imageRequest =
            rememberOptimizedImageRequest(
                rawUrl = thumb,
                targetPx = THUMB_SMALL_PX,
                crossfadeMs = if (hasRamBitmap) 0 else IMAGE_CROSSFADE_FAST_MS,
            )
        val holderPainter = rememberHolderPainter()
        Row(
            Modifier
                .padding(
                    start = 16.dp,
                    end = if (rightView != null) 4.dp else 16.dp,
                    top = if (compactStartPadding) 8.dp else 10.dp,
                    bottom = if (compactStartPadding) 8.dp else 10.dp,
                ).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(thumbSize)) {
                AsyncImage(
                    model = imageRequest,
                    transform =
                        rememberRamFirstTransform(
                            fallbackPlaceholder = holderPainter,
                            error = holderPainter,
                        ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .clip(ArtworkShape),
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = if (rightView != null) 2.dp else 0.dp)
                    .align(Alignment.CenterVertically),
            ) {
                Text(
                    text = title,
                    style = typo().titleSmall.copy(lineHeight = 18.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = contentColor,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.CenterVertically),
                )
                Spacer(modifier = Modifier.height(2.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (shouldPin) {
                        Image(
                            imageVector = SimpIcons.PushPin,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(if (forceDark) Color.Cyan else MaterialTheme.colorScheme.primary),
                            modifier =
                                Modifier
                                    .rotate(30f)
                                    .size(16.dp),
                        )
                    }
                    Text(
                        text = "$firstSubtitle${if (secondSubtitle.isNotEmpty()) " • $secondSubtitle" else ""}",
                        style = typo().bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = subtitleColor,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(align = Alignment.CenterVertically),
                    )
                }

                if (thirdRowSubtitle != null) {
                    Text(
                        text = thirdRowSubtitle,
                        style = typo().bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = subtitleColor,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(align = Alignment.CenterVertically),
                    )
                }
            }
            if (rightView != null) {
                rightView()
            }
        }
    }
}

@Composable
fun ArtistFullWidthItems(
    data: ArtistType,
    onClickListener: (() -> Unit)? = null,
    rightView: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    forceDark: Boolean = LocalForceDarkText.current,
) {
    val contentColor = if (forceDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (forceDark) Color(0xC4FFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant
    val (name: String, thumbnails: String?) =
        when (data) {
            is ArtistEntity -> Pair(data.name, data.thumbnails)
            is ArtistsResult -> Pair(data.artist, data.thumbnails.lastOrNull()?.url)
            else -> Pair("", null)
        }
    val imageRequest =
        rememberOptimizedImageRequest(
            rawUrl = thumbnails,
            targetPx = THUMB_SMALL_PX,
            crossfadeMs = IMAGE_CROSSFADE_FAST_MS,
        )
    Box(
        modifier
            .clickable {
                onClickListener?.invoke()
            },
    ) {
        Row(
            Modifier
                .padding(
                    start = 16.dp,
                    end = if (rightView != null) 4.dp else 16.dp,
                    top = 10.dp,
                    bottom = 10.dp,
                ).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(48.dp)) {
                AsyncImage(
                    model = imageRequest,
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    contentDescription = null,
                    contentScale = ContentScale.FillHeight,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = if (rightView != null) 2.dp else 0.dp)
                    .align(Alignment.CenterVertically),
            ) {
                Text(
                    text = name,
                    style = typo().titleSmall.copy(lineHeight = 18.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = contentColor,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.CenterVertically),
                )
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stringResource(Res.string.artists),
                    style = typo().bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = subtitleColor,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.CenterVertically),
                )
            }
            if (rightView != null) {
                rightView()
            }
        }
    }
}