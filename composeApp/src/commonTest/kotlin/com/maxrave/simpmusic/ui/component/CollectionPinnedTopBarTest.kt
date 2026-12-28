package com.maxrave.simpmusic.ui.component

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CollectionPinnedTopBarTest {
    @Test
    fun staysTransparentAtTopAndMidArtworkScroll() {
        val threshold = 640
        assertFalse(
            isCollectionTopBarCollapsed(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                collapseThresholdPx = threshold,
            ),
        )
        assertFalse(
            isCollectionTopBarCollapsed(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 480,
                collapseThresholdPx = threshold,
            ),
        )
        assertFalse(
            isCollectionTopBarCollapsed(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 639,
                collapseThresholdPx = threshold,
            ),
        )
    }

    @Test
    fun collapsesToSolidBlackWithTitleOnceHeaderScrollsPastThreshold() {
        val threshold = 640
        assertTrue(
            isCollectionTopBarCollapsed(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 640,
                collapseThresholdPx = threshold,
            ),
        )
        assertTrue(
            isCollectionTopBarCollapsed(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 900,
                collapseThresholdPx = threshold,
            ),
        )
        assertTrue(
            isCollectionTopBarCollapsed(
                firstVisibleItemIndex = 1,
                firstVisibleItemScrollOffset = 0,
                collapseThresholdPx = threshold,
            ),
        )
    }
}
