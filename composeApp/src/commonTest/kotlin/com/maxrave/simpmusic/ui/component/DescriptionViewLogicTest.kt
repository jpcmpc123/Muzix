package com.maxrave.simpmusic.ui.component

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DescriptionViewLogicTest {
    @Test
    fun `shouldShowDescriptionExpandButton hides More when lines equal limitLine`() {
        assertFalse(
            shouldShowDescriptionExpandButton(
                lineCount = 3,
                limitLine = 3,
                fullHeightPx = 60,
                collapsedHeightPx = 60,
            ),
        )
        assertFalse(
            shouldShowDescriptionExpandButton(
                lineCount = 2,
                limitLine = 3,
                fullHeightPx = 40,
                collapsedHeightPx = 40,
            ),
        )
    }

    @Test
    fun `shouldShowDescriptionExpandButton shows More only when overflowing height and lines`() {
        assertTrue(
            shouldShowDescriptionExpandButton(
                lineCount = 4,
                limitLine = 3,
                fullHeightPx = 80,
                collapsedHeightPx = 60,
            ),
        )
        assertFalse(
            shouldShowDescriptionExpandButton(
                lineCount = 4,
                limitLine = 3,
                fullHeightPx = 60,
                collapsedHeightPx = 60,
            ),
        )
    }

    @Test
    fun `isLikedMusicPlaylistId matches LM and VLLM only`() {
        assertTrue(isLikedMusicPlaylistId("LM"))
        assertTrue(isLikedMusicPlaylistId("VLLM"))
        assertFalse(isLikedMusicPlaylistId("VLPL123456"))
        assertFalse(isLikedMusicPlaylistId("RDCLAK5uy_123"))
    }
}
