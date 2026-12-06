package com.maxrave.simpmusic.extension

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WindowsWindowGeometryTest {
    @Test
    fun `computeDefaultWindowSizeDp caps nicely on 1080p and fits smaller 768p laptops`() {
        val (w1080, h1080) = computeDefaultWindowSizeDp(1920, 1040)
        assertEquals(1480, w1080)
        assertEquals(873, h1080)

        val (wLaptop, hLaptop) = computeDefaultWindowSizeDp(1366, 728)
        assertEquals(1147, wLaptop)
        assertEquals(660, hLaptop)
    }

    @Test
    fun `normalizeSavedWindowGeometry resets off-screen saved coordinates when monitor disconnected`() {
        val screens = listOf(ScreenBounds(0, 0, 1920, 1040))
        val savedOffscreen =
            SavedWindowGeometry(
                widthDp = 1280,
                heightDp = 800,
                xDp = 2500,
                yDp = 100,
                isMaximized = false,
            )
        val normalized = normalizeSavedWindowGeometry(savedOffscreen, screens)
        assertEquals(1280, normalized.widthDp)
        assertEquals(800, normalized.heightDp)
        assertNull(normalized.xDp)
        assertNull(normalized.yDp)
        assertFalse(normalized.isMaximized)
    }

    @Test
    fun `normalizeSavedWindowGeometry preserves valid secondary monitor placement and enforces min size`() {
        val screens =
            listOf(
                ScreenBounds(0, 0, 1920, 1040),
                ScreenBounds(1920, 0, 1920, 1040),
            )
        val saved =
            SavedWindowGeometry(
                widthDp = 700,
                heightDp = 400,
                xDp = 2100,
                yDp = 80,
                isMaximized = true,
            )
        val normalized = normalizeSavedWindowGeometry(saved, screens)
        assertEquals(MIN_WINDOW_WIDTH_DP, normalized.widthDp)
        assertEquals(MIN_WINDOW_HEIGHT_DP, normalized.heightDp)
        assertEquals(2100, normalized.xDp)
        assertEquals(80, normalized.yDp)
        assertTrue(normalized.isMaximized)
    }
}
