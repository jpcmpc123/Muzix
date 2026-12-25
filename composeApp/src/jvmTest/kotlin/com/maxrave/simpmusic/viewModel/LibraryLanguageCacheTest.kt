package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.model.searchResult.songs.Thumbnail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LibraryLanguageCacheTest {
    private val samplePlaylists =
        listOf(
            PlaylistsResult(
                author = "YouTube Music",
                browseId = "VLLM",
                category = "",
                itemCount = "560",
                resultType = "PLAYLIST",
                thumbnails = listOf(Thumbnail(height = 240, url = "https://example.com/lm.png", width = 240)),
                title = "Liked music",
            ),
        )

    @Test
    fun `computeLibraryPlaylistsCacheHash separates languages for same account`() {
        val enHash = computeLibraryPlaylistsCacheHash(cookie = "SAPISID=abc", pageId = "123", authUser = 0, language = "en-US")
        val ptHash = computeLibraryPlaylistsCacheHash(cookie = "SAPISID=abc", pageId = "123", authUser = 0, language = "pt-BR")
        assertNotEquals(enHash, ptHash)
        assertEquals(
            ptHash,
            computeLibraryPlaylistsCacheHash(cookie = "SAPISID=abc", pageId = "123", authUser = 0, language = "pt-BR"),
        )
    }

    @Test
    fun `decodeYouTubePlaylistsCache returns null when language changes`() {
        val enHash = computeLibraryPlaylistsCacheHash(cookie = "SAPISID=abc", pageId = "", authUser = 0, language = "en-US")
        val ptHash = computeLibraryPlaylistsCacheHash(cookie = "SAPISID=abc", pageId = "", authUser = 0, language = "pt-BR")
        val encoded = encodeYouTubePlaylistsCache(enHash, samplePlaylists)

        val sameLang = decodeYouTubePlaylistsCache(encoded, enHash)
        assertNotNull(sameLang)
        assertEquals("Liked music", sameLang.single().title)

        assertNull(decodeYouTubePlaylistsCache(encoded, ptHash))
    }
}
