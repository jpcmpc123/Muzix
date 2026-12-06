package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.maxrave.domain.data.model.podcast.PodcastBrowse
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_FAST_MS
import com.maxrave.simpmusic.utils.THUMB_SMALL_PX
import com.maxrave.simpmusic.utils.rememberOptimizedImageRequest
import org.jetbrains.compose.resources.painterResource
import simpmusic.composeapp.generated.resources.Res

@Composable
fun PodcastEpisodeFullWidthItem(
    modifier: Modifier = Modifier,
    episode: PodcastBrowse.EpisodeItem,
    onClick: (String) -> Unit,
    onMoreClickListener: (() -> Unit)? = null,
) {
    val hasTrailingAction = onMoreClickListener != null
    Box(
        modifier =
            modifier
                .clickable { onClick(episode.videoId) }
                .animateContentSize(),
    ) {
        Row(
            Modifier
                .padding(
                    start = 16.dp,
                    end = if (hasTrailingAction) 4.dp else 16.dp,
                    top = 8.dp,
                    bottom = 8.dp,
                ).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(50.dp)) {
                val thumbRequest =
                    rememberOptimizedImageRequest(
                        rawUrl = episode.thumbnail.lastOrNull()?.url,
                        targetPx = THUMB_SMALL_PX,
                        crossfadeMs = IMAGE_CROSSFADE_FAST_MS,
                    )
                AsyncImage(
                    model = thumbRequest,
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = if (hasTrailingAction) 2.dp else 0.dp)
                    .align(Alignment.CenterVertically),
            ) {
                Text(
                    text = episode.title,
                    style = typo().labelMedium.copy(lineHeight = 20.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.CenterVertically),
                )

                Text(
                    text = "${episode.createdDay ?: ""}${if (!episode.durationString.isNullOrEmpty()) " • ${episode.durationString}" else ""}",
                    style = typo().bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                            .wrapContentHeight(align = Alignment.CenterVertically),
                )

                val description = episode.description
                if (description != null) {
                    Text(
                        text = description,
                        style = typo().bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(align = Alignment.CenterVertically),
                    )
                }
            }

            if (onMoreClickListener != null) {
                RippleIconButton(imageVector = SimpIcons.MoreVert, fillMaxSize = false) {
                    onMoreClickListener.invoke()
                }
            }
        }
    }
}