package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.extension.ProvideSharedShimmer
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.shimmer
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.LocalAppColors
import com.maxrave.simpmusic.ui.theme.typo

@Composable
fun HomeItemShimmer() {
    Column {
        Box(
            Modifier
                .width(150.dp)
                .height(36.dp)
                .padding(vertical = 8.dp)
                .background(
                    color = LocalAppColors.current.shimmerBackground,
                ).clip(RoundedCornerShape(10))
                .shimmer(),
        )
        Row {
            repeat(4) {
                PlaylistShimmer()
            }
        }
    }
}

@Composable
fun PlaylistShimmer() {
    Column(
        Modifier
            .height(270.dp)
            .padding(10.dp),
    ) {
        Box(
            Modifier
                .size(160.dp)
                .clip(
                    RoundedCornerShape(10),
                ).background(
                    color = LocalAppColors.current.shimmerBackground,
                ).shimmer(),
        )
        Spacer(modifier = Modifier.size(10.dp))
        Box(
            Modifier
                .width(130.dp)
                .height(18.dp)
                .clip(
                    RoundedCornerShape(10),
                ).background(
                    color = LocalAppColors.current.shimmerBackground,
                ).shimmer(),
        )
        Spacer(modifier = Modifier.size(10.dp))
        Box(
            Modifier
                .width(130.dp)
                .height(18.dp)
                .clip(
                    RoundedCornerShape(10),
                ).background(
                    color = LocalAppColors.current.shimmerBackground,
                ).shimmer(),
        )
    }
}

@Composable
fun QuickPicksShimmerItem() {
    Row(
        Modifier
            .height(70.dp)
            .padding(10.dp),
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10))
                .background(LocalAppColors.current.shimmerBackground)
                .shimmer(),
        )
        Column(
            Modifier
                .padding(start = 10.dp)
                .wrapContentHeight(align = Alignment.CenterVertically)
                .align(Alignment.CenterVertically),
        ) {
            Box(
                Modifier
                    .width(300.dp)
                    .height(21.dp)
                    .clip(RoundedCornerShape(10))
                    .background(LocalAppColors.current.shimmerBackground)
                    .shimmer(),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                Modifier
                    .width(260.dp)
                    .height(21.dp)
                    .clip(RoundedCornerShape(10))
                    .background(LocalAppColors.current.shimmerBackground)
                    .shimmer(),
            )
        }
    }
}

@Composable
fun QuickPicksShimmer() {
    Column {
        Box(
            Modifier
                .width(150.dp)
                .height(36.dp)
                .padding(vertical = 8.dp)
                .background(
                    color = LocalAppColors.current.shimmerBackground,
                ).clip(RoundedCornerShape(10))
                .shimmer(),
        )
        Column {
            repeat(4) {
                QuickPicksShimmerItem()
            }
        }
    }
}

@Composable
fun HomeShimmer() {
    if (getPlatform() == Platform.Android) {
        AndroidHomeShimmer()
    } else {
        DesktopHomeShimmer()
    }
}

@Composable
private fun DesktopHomeShimmer() {
    ProvideSharedShimmer {
        Column(
            Modifier.padding(horizontal = 15.dp),
        ) {
            QuickPicksShimmer()
            repeat(3) {
                HomeItemShimmer()
            }
        }
    }
}

@Composable
private fun AndroidHomeShimmer() {
    ProvideSharedShimmer {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AndroidHomeLayoutMetrics.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(AndroidHomeLayoutMetrics.SectionSpacing),
        ) {
            AndroidQuickPicksShimmer()
            AndroidHomeItemShimmer(showEyebrow = true, showAction = false)
            AndroidHomeItemShimmer(showEyebrow = false, showAction = true)
            AndroidHomeItemShimmer(showEyebrow = false, showAction = true)
        }
    }
}

@Composable
private fun AndroidSectionHeaderShimmer(
    showEyebrow: Boolean,
    showAction: Boolean,
    eyebrowWidth: Dp = 116.dp,
    titleWidth: Dp = 168.dp,
) {
    val shimmerColor = LocalAppColors.current.shimmerBackground
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val bodySmallStyle = typo().bodySmall
    val headlineStyle = typo().headlineMedium
    val (bodySmallLineHeight, headlineLineHeight) =
        remember(measurer, density, bodySmallStyle, headlineStyle) {
            with(density) {
                measurer.measure("A", bodySmallStyle).size.height.toDp() to
                    measurer.measure("A", headlineStyle).size.height.toDp()
            }
        }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (showEyebrow) {
                Box(
                    modifier = Modifier.height(bodySmallLineHeight),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(eyebrowWidth)
                                .height(10.dp)
                                .clip(ArtworkShape)
                                .background(shimmerColor)
                                .shimmer(),
                    )
                }
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(headlineLineHeight),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(titleWidth)
                            .height(19.dp)
                            .clip(ArtworkShape)
                            .background(shimmerColor)
                            .shimmer(),
                )
            }
        }
        if (showAction) {
            Box(
                modifier =
                    Modifier
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .width(44.dp)
                        .height(12.dp)
                        .clip(ArtworkShape)
                        .background(shimmerColor)
                        .shimmer(),
            )
        }
    }
}

@Composable
private fun AndroidQuickPicksShimmer() {
    val isPortrait = getScreenSizeInfo().let { it.wDP < it.hDP }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val itemWidthDp = AndroidHomeLayoutMetrics.quickPicksItemWidth(maxWidth, isPortrait)
        Column(Modifier.fillMaxWidth()) {
            AndroidSectionHeaderShimmer(
                showEyebrow = true,
                showAction = true,
                eyebrowWidth = 128.dp,
                titleWidth = 124.dp,
            )
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(AndroidHomeLayoutMetrics.QuickPicksGridHeight)
                        .horizontalScroll(rememberScrollState(), enabled = false),
            ) {
                repeat(2) {
                    Column {
                        repeat(AndroidHomeLayoutMetrics.QuickPicksRowCount) {
                            AndroidQuickPicksShimmerItem(itemWidthDp = itemWidthDp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidQuickPicksShimmerItem(itemWidthDp: Dp) {
    val shimmerColor = LocalAppColors.current.shimmerBackground
    Row(
        modifier =
            Modifier
                .width(itemWidthDp)
                .height(AndroidHomeLayoutMetrics.QuickPicksRowHeight)
                .padding(
                    start = AndroidHomeLayoutMetrics.QuickPicksHorizontalStartPadding,
                    end = AndroidHomeLayoutMetrics.QuickPicksHorizontalEndPadding,
                    top = AndroidHomeLayoutMetrics.QuickPicksVerticalPadding,
                    bottom = AndroidHomeLayoutMetrics.QuickPicksVerticalPadding,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(AndroidHomeLayoutMetrics.QuickPicksThumbSize)
                    .clip(ArtworkShape)
                    .background(shimmerColor)
                    .shimmer(),
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(start = AndroidHomeLayoutMetrics.QuickPicksTextStartPadding),
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.62f)
                        .height(13.dp)
                        .clip(ArtworkShape)
                        .background(shimmerColor)
                        .shimmer(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.42f)
                        .height(11.dp)
                        .clip(ArtworkShape)
                        .background(shimmerColor)
                        .shimmer(),
            )
        }
    }
}

@Composable
private fun AndroidHomeItemShimmer(
    showEyebrow: Boolean,
    showAction: Boolean,
) {
    Column(Modifier.fillMaxWidth()) {
        AndroidSectionHeaderShimmer(
            showEyebrow = showEyebrow,
            showAction = showAction,
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState(), enabled = false),
        ) {
            repeat(4) {
                AndroidPlaylistShimmer()
            }
        }
    }
}

@Composable
private fun AndroidPlaylistShimmer(thumbSize: Dp = AndroidHomeLayoutMetrics.CardThumbSize) {
    val shimmerColor = LocalAppColors.current.shimmerBackground
    val textFloor = cardTextBlockFloor()
    Column(
        modifier =
            Modifier
                .padding(
                    start = AndroidHomeLayoutMetrics.CardSidePadding,
                    top = AndroidHomeLayoutMetrics.CardTopPadding,
                    end = AndroidHomeLayoutMetrics.CardSidePadding,
                    bottom = AndroidHomeLayoutMetrics.CardBottomPadding,
                ).heightIn(min = thumbSize + textFloor),
    ) {
        Box(
            modifier =
                Modifier
                    .size(thumbSize)
                    .aspectRatio(1f)
                    .clip(ArtworkShape)
                    .background(shimmerColor)
                    .shimmer(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier =
                Modifier
                    .width(136.dp)
                    .height(13.dp)
                    .clip(ArtworkShape)
                    .background(shimmerColor)
                    .shimmer(),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier =
                Modifier
                    .width(104.dp)
                    .height(11.dp)
                    .clip(ArtworkShape)
                    .background(shimmerColor)
                    .shimmer(),
        )
    }
}

@Composable
fun ShimmerSearchItem() {
    Row(
        modifier = Modifier
            .padding(vertical = 8.dp, horizontal = 16.dp)
            .wrapContentHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail shimmer
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(LocalAppColors.current.shimmerBackground)
                .shimmer()
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Text content shimmer
        Column {
            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(LocalAppColors.current.shimmerBackground)
                    .shimmer()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .width(150.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(LocalAppColors.current.shimmerBackground)
                    .shimmer()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .width(80.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(LocalAppColors.current.shimmerBackground)
                    .shimmer()
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ShimmerSearchItemPreview() {
    ShimmerSearchItem()
}
