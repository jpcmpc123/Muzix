package com.maxrave.simpmusic.ui.component

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class AndroidHomeShimmerMetricsTest {
    @Test
    fun androidQuickPicksDimensionsMatchLoadedGrid() {
        assertEquals(56.dp, AndroidHomeLayoutMetrics.QuickPicksRowHeight)
        assertEquals(
            AndroidHomeLayoutMetrics.QuickPicksThumbSize + AndroidHomeLayoutMetrics.QuickPicksVerticalPadding * 2,
            AndroidHomeLayoutMetrics.QuickPicksRowHeight,
        )
        assertEquals(224.dp, AndroidHomeLayoutMetrics.QuickPicksGridHeight)
        assertEquals(
            AndroidHomeLayoutMetrics.QuickPicksRowHeight * AndroidHomeLayoutMetrics.QuickPicksRowCount,
            AndroidHomeLayoutMetrics.QuickPicksGridHeight,
        )
    }

    @Test
    fun androidCardAndSectionSpacingMatchLoadedHome() {
        assertEquals(8.dp, AndroidHomeLayoutMetrics.CardSidePadding)
        assertEquals(160.dp, AndroidHomeLayoutMetrics.CardThumbSize)
        assertEquals(8.dp, AndroidHomeLayoutMetrics.SectionSpacing)
        assertEquals(15.dp, AndroidHomeLayoutMetrics.ScreenHorizontalPadding)
    }

    @Test
    fun quickPicksColumnAndItemWidthsMatchPortraitAndLandscapeRules() {
        assertEquals(360.dp, AndroidHomeLayoutMetrics.quickPicksColumnWidth(360.dp, isPortrait = true))
        assertEquals(336.dp, AndroidHomeLayoutMetrics.quickPicksItemWidth(360.dp, isPortrait = true))

        assertEquals(380.dp, AndroidHomeLayoutMetrics.quickPicksColumnWidth(380.dp, isPortrait = false))
        assertEquals(356.dp, AndroidHomeLayoutMetrics.quickPicksItemWidth(380.dp, isPortrait = false))

        assertEquals(430.dp, AndroidHomeLayoutMetrics.quickPicksColumnWidth(800.dp, isPortrait = false))
        assertEquals(406.dp, AndroidHomeLayoutMetrics.quickPicksItemWidth(800.dp, isPortrait = false))

        assertEquals(0.dp, AndroidHomeLayoutMetrics.quickPicksItemWidth(10.dp, isPortrait = true))
    }

    @Test
    fun headerClearanceMatchesDeterministicHeaderAndStatusBarHeight() {
        assertEquals(56.dp, AndroidHomeLayoutMetrics.HeaderRowHeight)
        assertEquals(8.dp, AndroidHomeLayoutMetrics.HeaderContentGap)
        assertEquals(64.dp, AndroidHomeLayoutMetrics.headerContentClearanceHeight(statusBarTop = 0.dp))
        assertEquals(96.5.dp, AndroidHomeLayoutMetrics.headerContentClearanceHeight(statusBarTop = 32.5.dp))
        assertEquals(88.5.dp, AndroidHomeLayoutMetrics.headerContentClearanceHeight(statusBarTop = 32.5.dp, extra = 0.dp))
    }
}
