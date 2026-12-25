package com.maxrave.simpmusic.download

import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.type.PlaylistType
import com.maxrave.domain.mediaservice.handler.DownloadHandler
import com.maxrave.domain.repository.AlbumRepository
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.LocalResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CollectionDownloadCoordinatorTest {
    @Test
    fun fullPlaylistDownloadPersistsDownloadedStateWithoutScreenObserver() =
        runBlocking {
            val env = TestEnv()
            val pId = "PL_FULL"
            env.playlists[pId] =
                PlaylistEntity(
                    id = pId,
                    title = "Minha Playlist",
                    tracks = listOf("v1", "v2"),
                    downloadState = DownloadState.STATE_NOT_DOWNLOADED,
                )

            val notices = mutableListOf<CollectionDownloadNotice>()
            val collector =
                launch(Dispatchers.Unconfined) {
                    env.coordinator.completionEvents.collect { notices += it }
                }

            val tracks = listOf(track("v1", "Musica 1"), track("v2", "Musica 2"))
            env.coordinator.downloadPlaylist(pId, "Minha Playlist", tracks).join()

            // Tracks persisted before enqueueing
            assertTrue("v1" in env.songs)
            assertTrue("v2" in env.songs)
            assertEquals(DownloadState.STATE_DOWNLOADING, env.playlists[pId]?.downloadState)

            // Simulate Media3 finishing both tracks independently of any screen
            env.handler.setStates(
                "v1" to DownloadHandler.STATE_COMPLETED,
                "v2" to DownloadHandler.STATE_COMPLETED,
            )

            env.awaitCondition {
                env.playlists[pId]?.downloadState == DownloadState.STATE_DOWNLOADED && notices.isNotEmpty()
            }

            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[pId]?.downloadState)
            assertTrue(env.coordinator.activeCollections.value.isEmpty())
            assertEquals(1, notices.size)
            assertEquals(CollectionDownloadNotice(CollectionKey(CollectionKind.PLAYLIST, pId), "Minha Playlist", 2, 0, true), notices.first())

            collector.cancel()
        }

    @Test
    fun partialPlaylistWithPermanentUnplayableTrackCompletesAndReportsNotice() =
        runBlocking {
            val env = TestEnv()
            val pId = "PL_PARTIAL"
            env.playlists[pId] =
                PlaylistEntity(
                    id = pId,
                    title = "Playlist Parcial",
                    tracks = listOf("ok1", "bad1", "ok2"),
                    downloadState = DownloadState.STATE_NOT_DOWNLOADED,
                )

            val notices = mutableListOf<CollectionDownloadNotice>()
            val collector =
                launch(Dispatchers.Unconfined) {
                    env.coordinator.completionEvents.collect { notices += it }
                }

            val tracks = listOf(track("ok1", "Ok 1"), track("bad1", "Indisponivel"), track("ok2", "Ok 2"))
            env.coordinator.downloadPlaylist(pId, "Playlist Parcial", tracks).join()

            env.handler.setStates(
                "ok1" to DownloadHandler.STATE_COMPLETED,
                "ok2" to DownloadHandler.STATE_COMPLETED,
            )
            env.handler.failPermanently("bad1", "UNPLAYABLE")

            env.awaitCondition {
                env.playlists[pId]?.downloadState == DownloadState.STATE_DOWNLOADED && notices.isNotEmpty()
            }

            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[pId]?.downloadState)
            assertEquals(1, notices.size)
            val notice = notices.first()
            assertTrue(notice.succeeded)
            assertEquals(2, notice.downloadedCount)
            assertEquals(1, notice.failedCount)

            collector.cancel()
        }

    @Test
    fun reconcileOnStartupPreservesActivePromotesCompletedAndClearsAbsent() =
        runBlocking {
            val env = TestEnv()
            env.songs["active_track"] = song("active_track", DownloadState.STATE_DOWNLOADING)
            env.songs["done_track"] = song("done_track", DownloadState.STATE_PREPARING)
            env.songs["dead_track"] = song("dead_track", DownloadState.STATE_DOWNLOADING)

            env.playlists["PL_ACTIVE"] =
                PlaylistEntity(
                    id = "PL_ACTIVE",
                    title = "Ativa",
                    tracks = listOf("active_track"),
                    downloadState = DownloadState.STATE_DOWNLOADING,
                )
            env.playlists["PL_DONE"] =
                PlaylistEntity(
                    id = "PL_DONE",
                    title = "Concluida",
                    tracks = listOf("done_track"),
                    downloadState = DownloadState.STATE_DOWNLOADING,
                )
            env.playlists["PL_DEAD"] =
                PlaylistEntity(
                    id = "PL_DEAD",
                    title = "Abandonada",
                    tracks = listOf("dead_track"),
                    downloadState = DownloadState.STATE_DOWNLOADING,
                )

            env.handler.setStates(
                "active_track" to DownloadHandler.STATE_DOWNLOADING,
                "done_track" to DownloadHandler.STATE_COMPLETED,
            )

            env.coordinator.reconcileOnStartup().join()

            assertEquals(DownloadState.STATE_DOWNLOADING, env.songs["active_track"]?.downloadState)
            assertEquals(DownloadState.STATE_DOWNLOADED, env.songs["done_track"]?.downloadState)
            assertEquals(DownloadState.STATE_NOT_DOWNLOADED, env.songs["dead_track"]?.downloadState)

            assertEquals(DownloadState.STATE_DOWNLOADING, env.playlists["PL_ACTIVE"]?.downloadState)
            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists["PL_DONE"]?.downloadState)
            assertEquals(DownloadState.STATE_NOT_DOWNLOADED, env.playlists["PL_DEAD"]?.downloadState)
            assertTrue(CollectionKey(CollectionKind.PLAYLIST, "PL_ACTIVE") in env.coordinator.activeCollections.value)
        }

    @Test
    fun cancelAndRemoveProtectTracksSharedWithOtherCollections() =
        runBlocking {
            val env = TestEnv()
            // Cancel test: shared_active belongs to both PL_1 and PL_2 active collections
            env.playlists["PL_1"] =
                PlaylistEntity(
                    id = "PL_1",
                    title = "P1",
                    tracks = listOf("shared_active", "only_p1"),
                    downloadState = DownloadState.STATE_DOWNLOADING,
                )
            env.playlists["PL_2"] =
                PlaylistEntity(
                    id = "PL_2",
                    title = "P2",
                    tracks = listOf("shared_active"),
                    downloadState = DownloadState.STATE_DOWNLOADING,
                )
            env.coordinator.downloadPlaylist("PL_1", "P1", listOf(track("shared_active", "S"), track("only_p1", "O1"))).join()
            env.coordinator.downloadPlaylist("PL_2", "P2", listOf(track("shared_active", "S"))).join()

            env.coordinator.cancelCollectionDownload(CollectionKey(CollectionKind.PLAYLIST, "PL_1")).join()

            assertEquals(DownloadState.STATE_NOT_DOWNLOADED, env.playlists["PL_1"]?.downloadState)
            assertFalse("shared_active" in env.handler.removedIds)
            assertTrue("only_p1" in env.handler.removedIds)

            // Remove test: shared_dl is also in downloaded album ALB_KEEP; only_local is not
            env.handler.removedIds.clear()
            env.songs["shared_dl"] = song("shared_dl", DownloadState.STATE_DOWNLOADED)
            env.songs["only_local"] = song("only_local", DownloadState.STATE_DOWNLOADED)
            env.albums["ALB_KEEP"] =
                AlbumEntity(
                    browseId = "ALB_KEEP",
                    audioPlaylistId = "",
                    description = "",
                    duration = null,
                    durationSeconds = 0,
                    thumbnails = null,
                    title = "Album Keep",
                    trackCount = 1,
                    tracks = listOf("shared_dl"),
                    type = "Album",
                    year = null,
                    downloadState = DownloadState.STATE_DOWNLOADED,
                )
            env.localPlaylists[7L] =
                LocalPlaylistEntity(
                    id = 7L,
                    title = "Minha Local",
                    tracks = listOf("shared_dl", "only_local"),
                    downloadState = DownloadState.STATE_DOWNLOADED,
                )
            env.handler.setStates(
                "shared_dl" to DownloadHandler.STATE_COMPLETED,
                "only_local" to DownloadHandler.STATE_COMPLETED,
            )

            env.coordinator
                .removeCollectionDownload(
                    CollectionKey(CollectionKind.LOCAL_PLAYLIST, "7"),
                    listOf("shared_dl", "only_local"),
                ).join()

            assertEquals(DownloadState.STATE_NOT_DOWNLOADED, env.localPlaylists[7L]?.downloadState)
            assertFalse("shared_dl" in env.handler.removedIds)
            assertEquals(DownloadState.STATE_DOWNLOADED, env.songs["shared_dl"]?.downloadState)
            assertTrue("only_local" in env.handler.removedIds)
            assertEquals(DownloadState.STATE_NOT_DOWNLOADED, env.songs["only_local"]?.downloadState)
        }

    @Test
    fun unavailableTracksFromParserOrRoomAreSkippedAndCollectionCompletes() =
        runBlocking {
            val env = TestEnv()
            val pId = "PL_UNAVAIL"
            env.playlists[pId] =
                PlaylistEntity(
                    id = pId,
                    title = "Playlist Com Indisponiveis",
                    tracks = listOf("ok1", "unavail_parser", "unavail_db", "ok2"),
                    downloadState = DownloadState.STATE_NOT_DOWNLOADED,
                )
            // Already flagged unavailable in Room
            env.songs["unavail_db"] = song("unavail_db", DownloadState.STATE_NOT_DOWNLOADED).copy(isUnavailable = true)

            val notices = mutableListOf<CollectionDownloadNotice>()
            val collector =
                launch(Dispatchers.Unconfined) {
                    env.coordinator.completionEvents.collect { notices += it }
                }

            val tracks =
                listOf(
                    track("ok1", "Ok 1"),
                    track("unavail_parser", "Parser Unavailable").copy(isUnavailable = true),
                    track("unavail_db", "DB Unavailable"),
                    track("ok2", "Ok 2"),
                )
            env.coordinator.downloadPlaylist(pId, "Playlist Com Indisponiveis", tracks).join()

            // Unavailable tracks must never be passed to downloadHandler
            assertFalse("unavail_parser" in env.handler.enqueuedIds)
            assertFalse("unavail_db" in env.handler.enqueuedIds)
            assertEquals(setOf("ok1", "ok2"), env.handler.enqueuedIds.toSet())

            env.handler.setStates(
                "ok1" to DownloadHandler.STATE_COMPLETED,
                "ok2" to DownloadHandler.STATE_COMPLETED,
            )

            env.awaitCondition {
                env.playlists[pId]?.downloadState == DownloadState.STATE_DOWNLOADED && notices.isNotEmpty()
            }

            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[pId]?.downloadState)
            val notice = notices.single()
            assertTrue(notice.succeeded)
            assertEquals(2, notice.downloadedCount)
            assertEquals(2, notice.failedCount)

            collector.cancel()
        }

    @Test
    fun reconcileOnStartupAndIfIdlePromoteStuckLMWhenOnlyUnavailableTracksMissing() =
        runBlocking {
            val env = TestEnv()
            val lmId = "LM"
            val playableIds = listOf("ok1", "ok2")
            val unavailableIds = listOf("u1", "u2", "u3", "u4", "u5", "u6", "u7", "u8")
            val allIds = playableIds + unavailableIds

            playableIds.forEach { env.songs[it] = song(it, DownloadState.STATE_DOWNLOADED) }
            unavailableIds.forEach { env.songs[it] = song(it, DownloadState.STATE_NOT_DOWNLOADED).copy(isUnavailable = true) }
            env.playlists[lmId] =
                PlaylistEntity(
                    id = lmId,
                    title = "Liked Music",
                    tracks = allIds,
                    downloadState = DownloadState.STATE_DOWNLOADING,
                )

            env.coordinator.reconcileOnStartup().join()
            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[lmId]?.downloadState)

            // Reset to stuck DOWNLOADING and verify reconcileCollectionIfIdle promotes it immediately too
            env.playlists[lmId] = env.playlists[lmId]!!.copy(downloadState = DownloadState.STATE_DOWNLOADING)
            var callbackState: Int? = null
            env.coordinator
                .reconcileCollectionIfIdle(
                    key = CollectionKey(CollectionKind.PLAYLIST, "VLLM"),
                    knownTrackIds = listOf("ok1"), // simulate partial first page
                    currentDownloadState = DownloadState.STATE_DOWNLOADING,
                    onStateResolved = { callbackState = it },
                ).join()
            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[lmId]?.downloadState)
            assertEquals(DownloadState.STATE_DOWNLOADED, callbackState)
        }

    @Test
    fun reconcileCollectionIfIdleUsesFullRoomListForPaginatedPlaylistAndPreservesInvariant() =
        runBlocking {
            val env = TestEnv()
            val lmId = "PL_PAGINATED"
            env.songs["t1"] = song("t1", DownloadState.STATE_DOWNLOADED)
            env.songs["t2"] = song("t2", DownloadState.STATE_NOT_DOWNLOADED)
            env.songs["t3"] = song("t3", DownloadState.STATE_NOT_DOWNLOADED)
            env.songs["unavail"] = song("unavail", DownloadState.STATE_NOT_DOWNLOADED).copy(isUnavailable = true)
            env.playlists[lmId] =
                PlaylistEntity(
                    id = lmId,
                    title = "Paginated",
                    tracks = listOf("t1", "t2", "t3", "unavail"),
                    downloadState = DownloadState.STATE_NOT_DOWNLOADED,
                )

            // Calling with only page 1 (t1 downloaded) must NOT promote the playlist
            env.coordinator
                .reconcileCollectionIfIdle(
                    key = CollectionKey(CollectionKind.PLAYLIST, lmId),
                    knownTrackIds = listOf("t1"),
                    currentDownloadState = DownloadState.STATE_NOT_DOWNLOADED,
                ).join()
            assertEquals(DownloadState.STATE_NOT_DOWNLOADED, env.playlists[lmId]?.downloadState)

            // If stuck in DOWNLOADING with t2/t3 still missing, clear back to NOT_DOWNLOADED
            env.playlists[lmId] = env.playlists[lmId]!!.copy(downloadState = DownloadState.STATE_DOWNLOADING)
            env.coordinator
                .reconcileCollectionIfIdle(
                    key = CollectionKey(CollectionKind.PLAYLIST, lmId),
                    knownTrackIds = listOf("t1"),
                    currentDownloadState = DownloadState.STATE_DOWNLOADING,
                ).join()
            assertEquals(DownloadState.STATE_NOT_DOWNLOADED, env.playlists[lmId]?.downloadState)
        }

    @Test
    fun reconcileDeduplicatesDuplicatedLMTracksAndDownloadCanonicalizesVLLM() =
        runBlocking {
            val env = TestEnv()
            val lmId = "LM"
            val uniqueIds = (1..5).map { "trk$it" }
            uniqueIds.forEach { env.songs[it] = song(it, DownloadState.STATE_DOWNLOADED) }
            env.songs["u1"] = song("u1", DownloadState.STATE_NOT_DOWNLOADED).copy(isUnavailable = true)

            // Simulate doubled LM track list (e.g. 1120 rows instead of ~560)
            env.playlists[lmId] =
                PlaylistEntity(
                    id = lmId,
                    title = "Liked Music",
                    tracks = uniqueIds + "u1" + uniqueIds + "u1",
                    downloadState = DownloadState.STATE_DOWNLOADING,
                )

            env.coordinator
                .reconcileCollectionIfIdle(
                    key = CollectionKey(CollectionKind.PLAYLIST, "VLLM"),
                    knownTrackIds = uniqueIds + uniqueIds,
                    currentDownloadState = DownloadState.STATE_DOWNLOADING,
                ).join()
            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[lmId]?.downloadState)

            // Download with VLLM must update canonical LM entity
            env.playlists[lmId] = env.playlists[lmId]!!.copy(downloadState = DownloadState.STATE_NOT_DOWNLOADED)
            val duplicatedTracks = (uniqueIds + uniqueIds).map { track(it, it) }
            env.coordinator.downloadPlaylist("VLLM", "Liked Music", duplicatedTracks).join()
            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[lmId]?.downloadState)
        }

    @Test
    fun reconcileSettlesDownloadingCollectionWhenRemainingUploadFailedInSessionWithoutMarkingUnavailable() =
        runBlocking {
            val env = TestEnv()
            val lmId = "LM"
            val vllmId = "VLLM"
            val downloadedIds = listOf("d1", "d2", "d3", "d4")
            downloadedIds.forEach { env.songs[it] = song(it, DownloadState.STATE_DOWNLOADED) }
            // Private Upload: NOT unavailable, just failed after retries in this session
            env.songs["CsRO0Yqe7Ic"] = song("CsRO0Yqe7Ic", DownloadState.STATE_NOT_DOWNLOADED)
            env.handler.failPermanently("CsRO0Yqe7Ic", "download failed")

            val allIds = downloadedIds + "CsRO0Yqe7Ic"
            env.playlists[lmId] =
                PlaylistEntity(id = lmId, title = "Liked Music", tracks = allIds, downloadState = DownloadState.STATE_DOWNLOADING)
            env.playlists[vllmId] =
                PlaylistEntity(id = vllmId, title = "Liked Music", tracks = allIds, downloadState = DownloadState.STATE_DOWNLOADING)

            env.coordinator
                .reconcileCollectionIfIdle(
                    key = CollectionKey(CollectionKind.PLAYLIST, lmId),
                    knownTrackIds = allIds,
                    currentDownloadState = DownloadState.STATE_DOWNLOADING,
                ).join()

            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[lmId]?.downloadState)
            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[vllmId]?.downloadState)
            assertEquals(false, env.songs["CsRO0Yqe7Ic"]?.isUnavailable)
        }

    @Test
    fun reconcilePreservesNotDownloadedInvariantWithSingleDownloadedTrackAndSessionFailure() =
        runBlocking {
            val env = TestEnv()
            val plId = "PL_INV"
            env.songs["s1"] = song("s1", DownloadState.STATE_DOWNLOADED)
            env.songs["s2"] = song("s2", DownloadState.STATE_NOT_DOWNLOADED)
            env.songs["s3"] = song("s3", DownloadState.STATE_NOT_DOWNLOADED)
            env.handler.failPermanently("s2", "download failed")

            env.playlists[plId] =
                PlaylistEntity(
                    id = plId,
                    title = "Invariant Playlist",
                    tracks = listOf("s1", "s2", "s3"),
                    downloadState = DownloadState.STATE_NOT_DOWNLOADED,
                )

            env.coordinator
                .reconcileCollectionIfIdle(
                    key = CollectionKey(CollectionKind.PLAYLIST, plId),
                    knownTrackIds = listOf("s1", "s2", "s3"),
                    currentDownloadState = DownloadState.STATE_NOT_DOWNLOADED,
                ).join()

            assertEquals(DownloadState.STATE_NOT_DOWNLOADED, env.playlists[plId]?.downloadState)
        }

    @Test
    fun downloadPlaylistSkipsOversizedTrackWithoutMarkingUnavailableAndSettlesDownloaded() =
        runBlocking {
            val env = TestEnv()
            val lmId = "LM"
            val giantId = "ta2fO9EeoJ0"
            env.songs["d1"] = song("d1", DownloadState.STATE_DOWNLOADED)
            env.songs["d2"] = song("d2", DownloadState.STATE_DOWNLOADED)
            env.songs[giantId] = song(giantId, DownloadState.STATE_NOT_DOWNLOADED).copy(durationSeconds = 42_255, duration = "704:14")
            env.playlists[lmId] =
                PlaylistEntity(
                    id = lmId,
                    title = "Liked Music",
                    tracks = listOf("d1", "d2", giantId),
                    downloadState = DownloadState.STATE_NOT_DOWNLOADED,
                )

            val tracks =
                listOf(
                    track("d1", "Song 1"),
                    track("d2", "Song 2"),
                    track(giantId, "Giant Track").copy(durationSeconds = 42_255, duration = "704:14"),
                )
            env.coordinator.downloadPlaylist(lmId, "Liked Music", tracks).join()

            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[lmId]?.downloadState)
            assertEquals(false, env.songs[giantId]?.isUnavailable)
            assertEquals(emptyList<String>(), env.handler.enqueuedIds)
        }

    @Test
    fun reconcileIgnoresStoppedZombieAndOversizedTrackWhenSettlingLm() =
        runBlocking {
            val env = TestEnv()
            val lmId = "LM"
            val giantId = "ta2fO9EeoJ0"
            env.songs["d1"] = song("d1", DownloadState.STATE_DOWNLOADED)
            env.songs["d2"] = song("d2", DownloadState.STATE_DOWNLOADED)
            env.songs[giantId] = song(giantId, DownloadState.STATE_NOT_DOWNLOADED).copy(durationSeconds = 42_255, duration = "704:14")
            env.handler.setStates(giantId to DownloadHandler.STATE_STOPPED)
            env.playlists[lmId] =
                PlaylistEntity(
                    id = lmId,
                    title = "Liked Music",
                    tracks = listOf("d1", "d2", giantId),
                    downloadState = DownloadState.STATE_DOWNLOADING,
                )

            env.coordinator
                .reconcileCollectionIfIdle(
                    key = CollectionKey(CollectionKind.PLAYLIST, lmId),
                    knownTrackIds = listOf("d1", "d2", giantId),
                    currentDownloadState = DownloadState.STATE_DOWNLOADING,
                ).join()

            assertEquals(DownloadState.STATE_DOWNLOADED, env.playlists[lmId]?.downloadState)
            assertEquals(false, env.songs[giantId]?.isUnavailable)
        }

    @Test
    fun doubleTapIsGuardedWhileDownloadingAndAllowedAfterEntriesDisappear() =
        runBlocking {
            val env = TestEnv()
            val plId = "PL_RETRY"
            val tracks = listOf(track("r1", "Retry 1"), track("r2", "Retry 2"))
            env.playlists[plId] =
                PlaylistEntity(
                    id = plId,
                    title = "Retry Playlist",
                    tracks = listOf("r1", "r2"),
                    downloadState = DownloadState.STATE_NOT_DOWNLOADED,
                )

            env.coordinator.downloadPlaylist(plId, "Retry Playlist", tracks).join()
            env.awaitCondition { env.handler.enqueuedIds.size == 2 }

            // Real active downloads still guard against duplicate click
            env.coordinator.downloadPlaylist(plId, "Retry Playlist", tracks).join()
            assertEquals(2, env.handler.enqueuedIds.size)

            // Once underlying download entries disappear (orphan active state), retry proceeds
            env.handler.clearAllStates()
            env.coordinator.downloadPlaylist(plId, "Retry Playlist", tracks).join()
            env.awaitCondition { env.handler.enqueuedIds.size == 4 }
            assertEquals(4, env.handler.enqueuedIds.size)
        }

    private class TestEnv {
        val songs = linkedMapOf<String, SongEntity>()
        val playlists = linkedMapOf<String, PlaylistEntity>()
        val albums = linkedMapOf<String, AlbumEntity>()
        val localPlaylists = linkedMapOf<Long, LocalPlaylistEntity>()
        val handler = FakeDownloadHandler()

        private val songRepository: SongRepository =
            Proxy.newProxyInstance(
                SongRepository::class.java.classLoader,
                arrayOf(SongRepository::class.java),
            ) { _, method, args ->
                when (method.name) {
                    "insertSongs" -> {
                        @Suppress("UNCHECKED_CAST")
                        val list = args[0] as List<SongEntity>
                        list.forEach { s -> songs.putIfAbsent(s.videoId, s) }
                        Unit
                    }
                    "getSongsByListVideoId" -> {
                        @Suppress("UNCHECKED_CAST")
                        val ids = (args[0] as List<String>).toSet()
                        flowOf(songs.values.filter { it.videoId in ids })
                    }
                    "updateDownloadState" -> {
                        val id = args[0] as String
                        val state = args[1] as Int
                        songs[id]?.let { songs[id] = it.copy(downloadState = state) }
                        Unit
                    }
                    "getDownloadingSongs" ->
                        flowOf(songs.values.filter { it.downloadState == DownloadState.STATE_DOWNLOADING })
                    "getPreparingSongs" ->
                        flowOf(songs.values.filter { it.downloadState == DownloadState.STATE_PREPARING })
                    else -> Unit
                }
            } as SongRepository

        private val playlistRepository: PlaylistRepository =
            Proxy.newProxyInstance(
                PlaylistRepository::class.java.classLoader,
                arrayOf(PlaylistRepository::class.java),
            ) { _, method, args ->
                when (method.name) {
                    "updatePlaylistDownloadState" -> {
                        val id = args[0] as String
                        val state = args[1] as Int
                        playlists[id]?.let { playlists[id] = it.copy(downloadState = state) }
                        Unit
                    }
                    "getAllDownloadingPlaylist" ->
                        flowOf<List<PlaylistType>>(
                            playlists.values.filter { it.downloadState == DownloadState.STATE_DOWNLOADING } +
                                albums.values.filter { it.downloadState == DownloadState.STATE_DOWNLOADING },
                        )
                    "getAllDownloadedPlaylist" ->
                        flowOf<List<PlaylistType>>(
                            playlists.values.filter { it.downloadState == DownloadState.STATE_DOWNLOADED } +
                                albums.values.filter { it.downloadState == DownloadState.STATE_DOWNLOADED },
                        )
                    "getPlaylist" -> flowOf(playlists[args[0] as String])
                    else -> Unit
                }
            } as PlaylistRepository

        private val albumRepository: AlbumRepository =
            Proxy.newProxyInstance(
                AlbumRepository::class.java.classLoader,
                arrayOf(AlbumRepository::class.java),
            ) { _, method, args ->
                when (method.name) {
                    "updateAlbumDownloadState" -> {
                        val id = args[0] as String
                        val state = args[1] as Int
                        albums[id]?.let { albums[id] = it.copy(downloadState = state) }
                        Unit
                    }
                    "getAlbum" -> flowOf(albums[args[0] as String])
                    else -> Unit
                }
            } as AlbumRepository

        private val localPlaylistRepository: LocalPlaylistRepository =
            Proxy.newProxyInstance(
                LocalPlaylistRepository::class.java.classLoader,
                arrayOf(LocalPlaylistRepository::class.java),
            ) { _, method, args ->
                when (method.name) {
                    "updateLocalPlaylistDownloadState" -> {
                        val state = args[0] as Int
                        val id = args[1] as Long
                        localPlaylists[id]?.let { localPlaylists[id] = it.copy(downloadState = state) }
                        Unit
                    }
                    "getAllDownloadingLocalPlaylists" ->
                        flowOf(localPlaylists.values.filter { it.downloadState == DownloadState.STATE_DOWNLOADING })
                    "getLocalPlaylist" ->
                        flowOf(LocalResource.Success(localPlaylists[args[0] as Long]))
                    "getAllLocalPlaylists" ->
                        flowOf(localPlaylists.values.toList())
                    else -> Unit
                }
            } as LocalPlaylistRepository

        val coordinator =
            CollectionDownloadCoordinator(
                downloadHandler = handler,
                songRepository = songRepository,
                playlistRepository = playlistRepository,
                albumRepository = albumRepository,
                localPlaylistRepository = localPlaylistRepository,
                dispatcher = Dispatchers.Default,
                enqueueGraceMs = 0L,
            )

        suspend fun awaitCondition(predicate: () -> Boolean) {
            withTimeout(5_000L) {
                while (!predicate()) {
                    kotlinx.coroutines.delay(25L)
                }
            }
        }
    }

    private class FakeDownloadHandler : DownloadHandler {
        private val _downloads = MutableStateFlow<Map<String, Pair<DownloadHandler.Download?, DownloadHandler.Download?>>>(emptyMap())
        override val downloads: StateFlow<Map<String, Pair<DownloadHandler.Download?, DownloadHandler.Download?>>> = _downloads.asStateFlow()

        private val _downloadTask = MutableStateFlow<Map<String, Int>>(emptyMap())
        override val downloadTask: StateFlow<Map<String, Int>> = _downloadTask.asStateFlow()

        private val _permanentFailures = MutableStateFlow<Map<String, String>>(emptyMap())
        override val permanentFailures: StateFlow<Map<String, String>> = _permanentFailures.asStateFlow()

        val removedIds = mutableListOf<String>()
        val enqueuedIds = mutableListOf<String>()

        override suspend fun downloadTrack(
            videoId: String,
            title: String,
            thumbnail: String,
        ) {
            enqueuedIds += videoId
            setStates(videoId to DownloadHandler.STATE_DOWNLOADING)
        }

        override fun removeDownload(videoId: String) {
            removedIds += videoId
            _downloads.update { it - videoId }
            _downloadTask.update { it - videoId }
        }

        override fun removeAllDownloads() {
            _downloads.value = emptyMap()
            _downloadTask.value = emptyMap()
        }

        override fun clearPermanentFailure(videoId: String) {
            _permanentFailures.update { it - videoId }
        }

        override fun isFullyDownloaded(videoId: String): Boolean =
            _downloads.value[videoId]?.first?.state == DownloadHandler.STATE_COMPLETED

        fun setStates(vararg entries: Pair<String, Int>) {
            _downloads.update { current ->
                val mutable = current.toMutableMap()
                for ((id, st) in entries) {
                    mutable[id] = DownloadHandler.Download(st) to null
                }
                mutable
            }
            _downloadTask.update { current ->
                val mutable = current.toMutableMap()
                for ((id, st) in entries) {
                    mutable[id] = st
                }
                mutable
            }
        }

        fun clearAllStates() {
            _downloads.value = emptyMap()
            _downloadTask.value = emptyMap()
        }

        fun failPermanently(
            videoId: String,
            reason: String,
        ) {
            _downloads.update { it - videoId }
            _permanentFailures.update { it + (videoId to reason) }
        }
    }

    private fun track(
        videoId: String,
        title: String,
    ): Track =
        Track(
            album = null,
            artists = emptyList(),
            duration = "3:00",
            durationSeconds = 180,
            isAvailable = true,
            isExplicit = false,
            likeStatus = null,
            thumbnails = emptyList(),
            title = title,
            videoId = videoId,
            videoType = "SONG",
            category = "Music",
            feedbackTokens = null,
            resultType = "Song",
        )

    private fun song(
        videoId: String,
        downloadState: Int,
    ): SongEntity =
        SongEntity(
            videoId = videoId,
            albumId = null,
            albumName = "",
            artistName = listOf("Artist"),
            duration = "3:00",
            durationSeconds = 180,
            isAvailable = true,
            isExplicit = false,
            likeStatus = "",
            title = videoId,
            videoType = "SONG",
            category = "Music",
            resultType = "Song",
            downloadState = downloadState,
        )
}
