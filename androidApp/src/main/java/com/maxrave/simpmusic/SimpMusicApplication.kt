package com.maxrave.simpmusic

import android.annotation.SuppressLint
import android.app.Application
import android.database.CursorWindow
import android.os.Build
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager
import cat.ereza.customactivityoncrash.config.CaocConfig
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.preferEndFirstIntrinsicSize
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.allowRgb565
import coil3.request.crossfade
import coil3.request.maxBitmapSize
import coil3.size.Size
import com.maxrave.common.AppIdentity
import com.maxrave.common.NetworkCoordinator
import com.maxrave.data.di.loader.loadAllModules
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.CacheRepository
import com.maxrave.domain.repository.LibrarySyncPhoneRepository
import com.maxrave.domain.repository.OfflineArtworkKey
import com.maxrave.domain.repository.OfflineArtworkStore
import com.maxrave.domain.repository.SongRepository
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.di.viewModelModule
import com.maxrave.simpmusic.service.backup.AutoBackupScheduler
import com.maxrave.simpmusic.service.sync.LibrarySyncScheduler
import com.maxrave.simpmusic.theme.ThemeSnapshot
import com.maxrave.simpmusic.utils.IMAGE_CROSSFADE_FAST_MS
import com.maxrave.simpmusic.utils.NetworkFirstInterceptor
import com.maxrave.simpmusic.utils.THUMB_HEADER_HERO_PX
import com.maxrave.simpmusic.utils.THUMB_HERO_PX
import com.maxrave.simpmusic.utils.sizedArtworkUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import multiplatform.network.cmptoast.AppContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.component.inject
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import org.simpmusic.crashlytics.configCrashlytics
import org.simpmusic.discord.configDiscord
import org.simpmusic.lastfm.configLastfm
import java.io.File
import java.lang.reflect.Field

class SimpMusicApplication :
    Application(),
    KoinComponent,
    SingletonImageLoader.Factory {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val dataStoreManager: DataStoreManager by inject()
    private lateinit var autoBackupScheduler: AutoBackupScheduler
    private val imageHttpClient: OkHttpClient by lazy {
        val dispatcher =
            Dispatcher().apply {
                maxRequests = 64
                maxRequestsPerHost = 16
            }
        OkHttpClient
            .Builder()
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        // First, so the rest of startup reaches the App log too (Settings → Developer option).
        Logger.enableFileLogging(File(filesDir, "logs").path)
        configCrashlytics(this, BuildKonfig.sentryDsn)
        configLastfm(BuildKonfig.lastfmApiKey, BuildKonfig.lastfmSecret)
        // Before Koin: DiscordRepository is created at start and reads which login this build uses.
        configDiscord(BuildKonfig.discordClientId)
        startKoin {
            androidLogger(level = if (BuildConfig.DEBUG) Level.DEBUG else Level.ERROR)
            androidContext(this@SimpMusicApplication)
            loadAllModules(
                AppIdentity(
                    applicationId = BuildConfig.APPLICATION_ID,
                    versionName = BuildConfig.VERSION_NAME,
                    platform = "Android ${Build.VERSION.RELEASE}",
                    isDevBuild = BuildConfig.DEBUG,
                ),
            )
            loadKoinModules(viewModelModule)
        }
        // provide custom configuration
        val workConfig =
            Configuration
                .Builder()
                .setMinimumLoggingLevel(Log.INFO)
                .build()

        // initialize WorkManager
        WorkManager.initialize(this, workConfig)

        // Initialize and start AutoBackupScheduler
        autoBackupScheduler = AutoBackupScheduler(this, dataStoreManager)
        applicationScope.launch {
            autoBackupScheduler.observeAndSchedule()
        }

        val librarySyncScheduler = LibrarySyncScheduler(this, get<LibrarySyncPhoneRepository>())
        applicationScope.launch {
            librarySyncScheduler.observeAndSchedule()
        }

        if (!ThemeSnapshot.hasSnapshot(this)) {
            runCatching {
                runBlocking(Dispatchers.IO) {
                    val mode = dataStoreManager.themeMode.first()
                    val pureBlack =
                        dataStoreManager.getString(ThemeSnapshot.DATASTORE_PURE_BLACK_KEY).first() ==
                            DataStoreManager.TRUE
                    ThemeSnapshot.write(this@SimpMusicApplication, mode, pureBlack)
                }
            }
        }
        applicationScope.launch {
            combine(
                dataStoreManager.themeMode,
                dataStoreManager
                    .getString(ThemeSnapshot.DATASTORE_PURE_BLACK_KEY)
                    .map { it == DataStoreManager.TRUE },
            ) { mode, pureBlack -> mode to pureBlack }
                .distinctUntilChanged()
                .collect { (mode, pureBlack) ->
                    ThemeSnapshot.write(this@SimpMusicApplication, mode, pureBlack)
                }
        }

        CaocConfig.Builder
            .create()
            .backgroundMode(CaocConfig.BACKGROUND_MODE_SILENT) // default: CaocConfig.BACKGROUND_MODE_SHOW_CUSTOM
            .enabled(true) // default: true
            .showErrorDetails(true) // default: true
            .showRestartButton(true) // default: true
            .errorDrawable(R.mipmap.ic_launcher_round)
            .logErrorOnRestart(false) // default: true
            .trackActivities(true) // default: false
            .minTimeBetweenCrashesMs(2000) // default: 3000 //default: bug image
            .restartActivity(MainActivity::class.java) // default: null (your app's launch activity)
            .apply()

        try {
            @SuppressLint("DiscouragedPrivateApi")
            val field: Field = CursorWindow::class.java.getDeclaredField("sCursorWindowSize")
            field.isAccessible = true
            val expectSize = 20 * 1024 * 1024
            field.set(null, expectSize)
        } catch (e: Exception) {
            // Hidden API blocked on this Android version; keep the default cursor window size.
        }

        AppContext.apply {
            set(applicationContext)
        }

        scheduleOfflineArtworkBackfill()
    }

    private fun scheduleOfflineArtworkBackfill() {
        applicationScope.launch(Dispatchers.IO) {
            delay(OFFLINE_ARTWORK_BACKFILL_DELAY_MS)
            if (!NetworkCoordinator.isOnline) return@launch
            runCatching {
                val store = get<OfflineArtworkStore>()
                val songRepository = get<SongRepository>()
                val cacheRepository = get<CacheRepository>()
                val diskCache = SingletonImageLoader.get(this@SimpMusicApplication).diskCache

                val candidates = LinkedHashSet<String>()
                songRepository
                    .getDownloadedSongs()
                    .firstOrNull()
                    .orEmpty()
                    .forEach { song ->
                        song.thumbnails?.takeIf { it.isNotBlank() }?.let(candidates::add)
                    }
                val cachedIds = cacheRepository.getFullyCachedSongIds()
                if (cachedIds.isNotEmpty()) {
                    songRepository
                        .getSongsByListVideoId(cachedIds)
                        .firstOrNull()
                        .orEmpty()
                        .forEach { song ->
                            song.thumbnails?.takeIf { it.isNotBlank() }?.let(candidates::add)
                        }
                }

                val seenKeys = HashSet<String>(candidates.size)
                var promotedFromDisk = 0
                var fetchedFromNetwork = 0
                for (rawUrl in candidates) {
                    if (!NetworkCoordinator.isOnline) break
                    val storageKey = OfflineArtworkKey.storageFileKey(rawUrl) ?: continue
                    if (!seenKeys.add(storageKey)) continue
                    if (store.findFilePath(rawUrl) != null) continue

                    // Prefer existing high-res bytes already on disk to avoid extra network traffic.
                    var promoted = false
                    if (diskCache != null) {
                        for (px in listOf(THUMB_HERO_PX, THUMB_HEADER_HERO_PX, 544)) {
                            val key = rawUrl.sizedArtworkUrl(px) ?: continue
                            val bytes =
                                runCatching {
                                    diskCache.openSnapshot(key)?.use { snapshot ->
                                        diskCache.fileSystem.read(snapshot.data) { readByteArray() }
                                    }
                                }.getOrNull()
                            if (bytes != null && store.tryPromoteBytes(rawUrl, bytes)) {
                                promoted = true
                                promotedFromDisk++
                                break
                            }
                        }
                    }
                    if (!promoted) {
                        if (store.ensureCached(rawUrl)) {
                            fetchedFromNetwork++
                        }
                    }
                }
                if (promotedFromDisk > 0 || fetchedFromNetwork > 0) {
                    Logger.i(
                        "OfflineArtwork",
                        "Backfill complete: promoted=$promotedFromDisk, downloaded=$fetchedFromNetwork",
                    )
                }
            }.onFailure { error ->
                Logger.d("OfflineArtwork", "Backfill skipped: ${error::class.simpleName}: ${error.message}")
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            runCatching { SingletonImageLoader.get(this).memoryCache?.clear() }
            if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE) {
                runCatching { imageHttpClient.connectionPool.evictAll() }
            }
        }
    }

    override fun onTerminate() {
        super.onTerminate()

        Logger.w("Terminate", "Checking")
    }

    @OptIn(ExperimentalCoilApi::class)
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        lateinit var imageLoader: ImageLoader
        imageLoader =
            ImageLoader
                .Builder(context)
                .components {
                    add(
                        NetworkFirstInterceptor(
                            revalidateScope = applicationScope,
                            isOnline = { NetworkCoordinator.isOnline },
                            offlineArtworkPath = { url ->
                                runCatching { get<OfflineArtworkStore>().findFilePath(url)?.toPath() }.getOrNull()
                            },
                        ) { imageLoader },
                    )
                    add(
                        OkHttpNetworkFetcherFactory(
                            callFactory = {
                                imageHttpClient
                            },
                        ),
                    )
                }.memoryCache {
                    MemoryCache
                        .Builder()
                        .maxSizePercent(context, 0.15)
                        .build()
                }.diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .diskCache(
                    DiskCache
                        .Builder()
                        .directory(FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "image_cache")
                        .maxSizeBytes(200L * 1024 * 1024)
                        .build(),
                ).allowRgb565(true)
                .maxBitmapSize(Size(1280, 1280))
                .crossfade(IMAGE_CROSSFADE_FAST_MS)
                // CrossfadePainter otherwise sizes itself as max(placeholder, image) once and keeps it,
                // so a square holder over a wide banner leaves the banner zoomed after the fade.
                .preferEndFirstIntrinsicSize(true)
                .build()
        return imageLoader
    }

    private companion object {
        const val OFFLINE_ARTWORK_BACKFILL_DELAY_MS = 15_000L
    }
}