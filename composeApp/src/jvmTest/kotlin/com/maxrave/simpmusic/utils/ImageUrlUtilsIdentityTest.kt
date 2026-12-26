package com.maxrave.simpmusic.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ImageUrlUtilsIdentityTest {
    @Test
    fun `artworkIdentityKey ignores Google image size suffix changes`() {
        val summaryUrl = "https://lh3.googleusercontent.com/abc123XYZ=w544-h544-l90-rj"
        val browseUrl = "https://lh3.googleusercontent.com/abc123XYZ=w1200-h1200-l90-rj"
        val shortUrl = "https://lh3.googleusercontent.com/abc123XYZ=s240"

        assertEquals(artworkIdentityKey(summaryUrl), artworkIdentityKey(browseUrl))
        assertEquals(artworkIdentityKey(summaryUrl), artworkIdentityKey(shortUrl))
        assertNotEquals(
            artworkIdentityKey(summaryUrl),
            artworkIdentityKey("https://lh3.googleusercontent.com/differentId=w544-h544-l90-rj"),
        )
    }

    @Test
    fun `sizedArtworkUrl normalizes summary and browse URLs to the same hero request URL`() {
        val summaryUrl = "https://lh3.googleusercontent.com/abc123XYZ=w544-h544-l90-rj"
        val browseUrl = "https://lh3.googleusercontent.com/abc123XYZ=w1200-h1200-l90-rj"

        assertEquals(
            summaryUrl.sizedArtworkUrl(THUMB_HEADER_HERO_PX),
            browseUrl.sizedArtworkUrl(THUMB_HEADER_HERO_PX),
        )
    }

    @Test
    fun `effectiveArtworkCrossfadeMs disables crossfade when same identity is in RAM`() {
        assertEquals(0, effectiveArtworkCrossfadeMs(IMAGE_CROSSFADE_HERO_MS, hasSameIdentityInRam = true))
        assertEquals(IMAGE_CROSSFADE_HERO_MS, effectiveArtworkCrossfadeMs(IMAGE_CROSSFADE_HERO_MS, hasSameIdentityInRam = false))
    }
}
