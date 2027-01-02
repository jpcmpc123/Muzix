package com.maxrave.simpmusic

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.eygraber.uri.toKmpUriOrNull
import com.maxrave.common.FIRST_TIME_MIGRATION
import com.maxrave.common.SELECTED_LANGUAGE
import com.maxrave.common.STATUS_DONE
import com.maxrave.common.SUPPORTED_LANGUAGE
import com.maxrave.common.SUPPORTED_LOCATION
import com.maxrave.domain.data.model.intent.GenericIntent
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.mediaservice.handler.ToastType
import com.maxrave.domain.repository.LibrarySyncPhoneRepository
import com.maxrave.logger.Logger
import com.maxrave.media3.di.setServiceActivitySession
import com.maxrave.simpmusic.di.viewModelModule
import com.maxrave.simpmusic.service.test.notification.NotifyWork
import com.maxrave.simpmusic.theme.ThemeSnapshot
import com.maxrave.simpmusic.utils.ComposeResUtils
import com.maxrave.simpmusic.utils.VersionManager
import com.maxrave.simpmusic.viewModel.SharedViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.dsl.module
import org.simpmusic.crashlytics.pushPlayerError
import java.util.Locale
import java.util.concurrent.TimeUnit

// Process-wide, so a recreated activity (rotation, theme change) does not count as opening the app.
private var lastLibrarySyncAt = 0L
@Volatile
private var viewModelModulesUnloaded = false

@Suppress("DEPRECATION")
class MainActivity : AppCompatActivity() {
    private val activityKoinModule =
        module {
            single<AppCompatActivity> { this@MainActivity }
        }
    val viewModel: SharedViewModel by inject()
    val mediaPlayerHandler by inject<MediaPlayerHandler>()
    val dataStoreManager: DataStoreManager by inject()
    private val librarySync: LibrarySyncPhoneRepository by inject()
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private var mBound = false
    private var shouldUnbind = false
    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
//                mediaPlayerHandler.setActivitySession(this@MainActivity, MainActivity::class.java, service)
                setServiceActivitySession(this@MainActivity, MainActivity::class.java, service)
                Logger.w("MainActivity", "onServiceConnected: ")
                mBound = true
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                Logger.w("MainActivity", "onServiceDisconnected: ")
                mBound = false
            }
        }

    override fun onStart() {
        super.onStart()
        com.maxrave.simpmusic.viewModel.AppForegroundState.setForeground(true)
        viewModel.onAppForegroundChanged(true)
        startMusicService()
        // Every return to the screen asks; the pass itself runs at most once a day.
        viewModel.runSmartDownloadsIfDue()
        syncLibraryIfDue()
    }

    // ponytail: a fixed 5-minute gap between app-open rounds, since a computer that is off costs a
    // LAN sweep each time; WorkManager covers the rest every 15 minutes, and "Sync now" ignores it.
    private fun syncLibraryIfDue() {
        val now = SystemClock.elapsedRealtime()
        if (lastLibrarySyncAt != 0L && now - lastLibrarySyncAt < 5 * 60_000L) return
        lastLibrarySyncAt = now
        lifecycleScope.launch { librarySync.syncNow() }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            com.maxrave.simpmusic.viewModel.AppForegroundState.setForeground(false)
            viewModel.onAppForegroundChanged(false)
        }
        // Keep the service bound while the Activity is stopped; unbinding happens in onDestroy().
        // With bind-only startup, unbinding in onStop() would tear down SimpleMediaService if the
        // user taps Play on an uncached track and minimizes immediately before MediaNotificationManager
        // promotes the service to foreground.
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Logger.d("MainActivity", "onNewIntent: $intent")
        viewModel.setIntent(
            GenericIntent(
                action = intent.action,
                data = (intent.data ?: intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri())?.toKmpUriOrNull(),
                type = intent.type,
            ),
        )
    }

    @ExperimentalFoundationApi
    override fun onCreate(savedInstanceState: Bundle?) {
        val initialThemeSnapshot = ThemeSnapshot.read(this)
        val initialSystemDark = ThemeSnapshot.resolveNightModeDark(this)
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(
                com.maxrave.simpmusic.ui.theme.resolveWindowBackgroundArgb(
                    themeMode = initialThemeSnapshot.themeMode,
                    pureBlack = initialThemeSnapshot.pureBlack,
                    systemDark = initialSystemDark,
                ),
            ),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                splashScreen.setSplashScreenTheme(
                    ThemeSnapshot.resolveSplashThemeRes(initialThemeSnapshot, initialSystemDark),
                )
            }
        }
        loadKoinModules(activityKoinModule)
        // Reload view models only if a previous finishing Activity unloaded them while the process survived.
        if (savedInstanceState == null && viewModelModulesUnloaded) {
            unloadKoinModules(viewModelModule)
            loadKoinModules(viewModelModule)
            viewModelModulesUnloaded = false
        }
        VersionManager.initialize()
        viewModel.checkForUpdateIfEnabled()
        if (viewModel.recreateActivity.value || viewModel.isServiceRunning) {
            viewModel.activityRecreateDone()
        } else {
            startMusicService()
        }
        Logger.d("MainActivity", "onCreate: ")
        val data = (intent?.data ?: intent?.getStringExtra(Intent.EXTRA_TEXT)?.toUri())?.toKmpUriOrNull()
        if (data != null) {
            viewModel.setIntent(
                GenericIntent(
                    action = intent.action,
                    data = data,
                    type = intent.type,
                ),
            )
        }

        lifecycleScope.launch {
            // Check if the migration has already been done or not
            if (dataStoreManager.getString(FIRST_TIME_MIGRATION).first() != STATUS_DONE) {
                val defaultLocale = Locale.getDefault()
                Logger.d("Locale Key", "onCreate: ${defaultLocale.toLanguageTag()}")
                val resolvedLanguage = SUPPORTED_LANGUAGE.resolveCode(defaultLocale.toLanguageTag()) ?: "en-US"
                dataStoreManager.putString(SELECTED_LANGUAGE, resolvedLanguage)
                if (SUPPORTED_LOCATION.items.contains(defaultLocale.country)) {
                    dataStoreManager.putString("location", defaultLocale.country)
                } else {
                    dataStoreManager.putString("location", "US")
                }
                // Fetch the selected language from wherever it was stored. In this case its SharedPref
                dataStoreManager.getString(SELECTED_LANGUAGE).first()?.let {
                    Logger.d("Locale Key", "getString: $it")
                    // Set this locale using the AndroidX library that will handle the storage itself
                    val localeList = LocaleListCompat.forLanguageTags(it)
                    AppCompatDelegate.setApplicationLocales(localeList)
                    // Set the migration flag to ensure that this is executed only once
                    dataStoreManager.putString(FIRST_TIME_MIGRATION, STATUS_DONE)
                }
            }
            val appLocaleTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            val normalizedAppLocale =
                SUPPORTED_LANGUAGE.resolveCode(appLocaleTags) ?: appLocaleTags
            if (normalizedAppLocale.isNotEmpty() &&
                normalizedAppLocale != dataStoreManager.getString(SELECTED_LANGUAGE).first()
            ) {
                Logger.d(
                    "Locale Key",
                    "onCreate: $appLocaleTags -> $normalizedAppLocale",
                )
                dataStoreManager.putString(SELECTED_LANGUAGE, normalizedAppLocale)
            }
        }

        val initialBarStyle =
            if (com.maxrave.simpmusic.ui.theme.resolveIsDarkForThemeMode(
                    initialThemeSnapshot.themeMode,
                    initialSystemDark,
                )
            ) {
                SystemBarStyle.dark(scrim = Color.Transparent.toArgb())
            } else {
                SystemBarStyle.light(
                    scrim = Color.Transparent.toArgb(),
                    darkScrim = Color.Transparent.toArgb(),
                )
            }
        enableEdgeToEdge(
            navigationBarStyle = initialBarStyle,
            statusBarStyle = initialBarStyle,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            lifecycleScope.launch {
                kotlinx.coroutines.flow
                    .combine(
                        viewModel.getThemeMode(),
                        viewModel.getPureBlackTheme(),
                    ) { mode, pureBlack ->
                        ThemeSnapshot.Snapshot(themeMode = mode, pureBlack = pureBlack)
                    }.collect { snap ->
                        runCatching {
                            splashScreen.setSplashScreenTheme(
                                ThemeSnapshot.resolveSplashThemeRes(
                                    snap,
                                    ThemeSnapshot.resolveNightModeDark(this@MainActivity),
                                ),
                            )
                        }
                    }
            }
        }
        viewModel.checkIsRestoring()
        val request =
            PeriodicWorkRequestBuilder<NotifyWork>(
                12L,
                TimeUnit.HOURS,
            ).addTag("Worker Test")
                .setConstraints(
                    Constraints
                        .Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                ).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "Artist Worker",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
        WorkManager.getInstance(this).cancelUniqueWork("Blog RSS Worker")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            lifecycleScope.launch {
                val doNotAsk = dataStoreManager.getString("notification_permission_do_not_ask").first()
                if (doNotAsk != "true") {
                    val wasAsked = dataStoreManager.getString("notification_permission_asked").first()
                    if (wasAsked != "true") {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        dataStoreManager.putString("notification_permission_asked", "true")
                    } else {
                        // Already asked before: show custom dialog with "Don't show again"
                        viewModel.showNotificationPermissionDialog()
                    }
                }
            }
        }
        viewModel.getLocation()

        // TEST BUILD ONLY (branch test/all-fixes-release-apk, never upstream): the official-build
        // signature check is skipped so this release test APK, signed with a throwaway key, can run.
        // if (!BuildConfig.DEBUG) viewModel.checkOfficialBuild(packageName, signingCertSha256())
        setContent {
            App(
                viewModel = viewModel,
                initialThemeMode = initialThemeSnapshot.themeMode,
                initialPureBlack = initialThemeSnapshot.pureBlack,
            )
        }
    }

    override fun onDestroy() {
        val shouldStopMusicService = viewModel.shouldStopMusicService()
        Logger.w("MainActivity", "onDestroy: Should stop service $shouldStopMusicService")

        mediaPlayerHandler.pushPlayerError = {}
        mediaPlayerHandler.showToast = {}
        if (shouldUnbind) {
            runCatching { unbindService(serviceConnection) }
            shouldUnbind = false
            mBound = false
        }

        if (shouldStopMusicService && isFinishing) {
            viewModel.isServiceRunning = false
        }
        unloadKoinModules(activityKoinModule)
        if (isFinishing) {
            unloadKoinModules(viewModelModule)
            viewModelModulesUnloaded = true
        }
        super.onDestroy()
        Logger.d("MainActivity", "onDestroy: ")
    }

    override fun onRestart() {
        super.onRestart()
        viewModel.activityRecreate()
    }

    private fun startMusicService() {
        mediaPlayerHandler.pushPlayerError = { it ->
            pushPlayerError(it)
        }
        mediaPlayerHandler.showToast = { type ->
            lifecycleScope.launch {
                val message =
                    when (type) {
                        is ToastType.ExplicitContent -> {
                            ComposeResUtils.getResString(ComposeResUtils.StringType.EXPLICIT_CONTENT_BLOCKED)
                        }

                        is ToastType.PlayerError -> {
                            ComposeResUtils.getResString(ComposeResUtils.StringType.TIME_OUT_ERROR, type.error)
                        }

                        is ToastType.SponsorBlockSkip -> {
                            ComposeResUtils.getResString(ComposeResUtils.StringType.SPONSOR_BLOCK_SKIP, type.category)
                        }

                        is ToastType.VideoFallback -> {
                            ComposeResUtils.getResString(
                                if (type.offline) {
                                    ComposeResUtils.StringType.VIDEO_OFFLINE_FALLBACK
                                } else {
                                    ComposeResUtils.StringType.VIDEO_UNAVAILABLE_FALLBACK
                                },
                            )
                        }
                    }
                viewModel.makeToast(message)
            }
        }
        if (!shouldUnbind) {
            com.maxrave.media3.di
                .startService(this@MainActivity, serviceConnection)
            shouldUnbind = true
            Logger.d("Service", "Service started")
        }
        viewModel.isServiceRunning = true
    }

    private fun checkForUpdate() {
        if (viewModel.shouldCheckForUpdate()) {
            viewModel.checkForUpdate()
        }
    }

    private fun putString(
        key: String,
        value: String,
    ) {
        viewModel.putString(key, value)
    }

    private fun getString(key: String): String? = viewModel.getString(key)

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.activityRecreate()
    }
}