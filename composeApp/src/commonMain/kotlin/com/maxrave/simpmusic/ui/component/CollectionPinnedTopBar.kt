package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.extension.artworkTopScrimBrush
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo

internal const val COLLECTION_TOP_BAR_FADE_MS = 180

internal fun isCollectionTopBarCollapsed(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    collapseThresholdPx: Int,
): Boolean =
    firstVisibleItemIndex > 0 ||
        (collapseThresholdPx > 0 && firstVisibleItemScrollOffset >= collapseThresholdPx)

/**
 * Shared top bar for Album, Playlist, and LocalPlaylist screens (YouTube Music style):
 * - Always pinned at the top of the screen so Back, Search, and More never scroll away or shift position.
 * - At the top of the page, renders a darker pinned top gradient over the artwork so the status bar
 *   and icons stay crisp even while scrolling through bright covers.
 * - Once scrolled past the header title ([isCollapsed]), transitions smoothly to solid [Color.Black]
 *   with a subtle bottom hairline and fades in [title] right beside the back-arrow slot.
 *
 * The back arrow itself is rendered by [CollectionPinnedBackButton] at the exact same coordinates
 * above [CollectionRevealCurtain] so it stays steady during the 200 ms black reveal curtain and
 * never moves a pixel across loading, top-of-page, or scrolled states.
 */
@Composable
internal fun CollectionPinnedTopBar(
    title: String,
    isPortrait: Boolean,
    isCollapsed: Boolean,
    showTopScrim: Boolean = isPortrait,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val collapsedProgress by animateFloatAsState(
        targetValue = if (isCollapsed) 1f else 0f,
        animationSpec = tween(durationMillis = COLLECTION_TOP_BAR_FADE_MS, easing = LinearOutSlowInEasing),
        label = "collectionTopBarCollapsed",
    )

    val horizontalPadding = if (isPortrait) 12.dp else 24.dp
    val topPadding = if (isPortrait) 4.dp else 12.dp
    val bottomPadding = if (isPortrait) 4.dp else 8.dp

    Box(modifier = modifier.fillMaxWidth()) {
        if (showTopScrim) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .drawWithCache {
                            val topScrimBrush = artworkTopScrimBrush()
                            onDrawBehind {
                                val scrimAlpha = 1f - collapsedProgress
                                if (scrimAlpha > 0.001f) {
                                    drawRect(brush = topScrimBrush, alpha = scrimAlpha)
                                }
                            }
                        },
            ) {
                Spacer(
                    modifier =
                        Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .height(116.dp),
                )
            }
        }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .drawBehind {
                        if (collapsedProgress > 0.001f) {
                            drawRect(Color.Black.copy(alpha = collapsedProgress))
                            val dividerHeight = 1.dp.toPx()
                            drawRect(
                                color = Color.White.copy(alpha = 0.08f * collapsedProgress),
                                topLeft = Offset(0f, size.height - dividerHeight),
                                size = Size(size.width, dividerHeight),
                            )
                        }
                    },
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            top = topPadding,
                            bottom = bottomPadding,
                        ).height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Reserves the exact 48dp slot owned by CollectionPinnedBackButton above the reveal curtain.
                Spacer(modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = typo().titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .weight(1f)
                            .graphicsLayer { alpha = collapsedProgress },
                )
                Row(
                    modifier = Modifier.height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
    }
}

/**
 * Unified back arrow positioned at the exact same coordinates as [CollectionPinnedTopBar]'s
 * reserved leading slot, rendered above [CollectionRevealCurtain] so it stays rock-steady from
 * the initial pure-black reveal through scrolling.
 */
@Composable
internal fun CollectionPinnedBackButton(
    isPortrait: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val startPadding = if (isPortrait) 12.dp else 24.dp
    val topPadding = if (isPortrait) 4.dp else 12.dp
    IconButton(
        onClick = onClick,
        modifier =
            modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = startPadding, top = topPadding)
                .size(48.dp),
    ) {
        Icon(
            imageVector = SimpIcons.ArrowBackIosNew,
            contentDescription = "Back",
            tint = Color.White,
        )
    }
}
