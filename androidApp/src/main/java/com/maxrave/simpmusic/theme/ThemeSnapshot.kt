package com.maxrave.simpmusic.theme

import android.content.Context
import android.content.res.Configuration
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.simpmusic.R
import com.maxrave.simpmusic.ui.theme.isPureBlackTheme
import com.maxrave.simpmusic.ui.theme.resolveIsDarkForThemeMode

/**
 * Synchronous SharedPreferences mirror of the user's theme settings (source of truth stays in DataStore).
 *
 * Read before the first frame in [MainActivity.onCreate] so cold starts do not flash the fallback
 * dark color when Pure Black (#000000) or Light theme is active.
 */
object ThemeSnapshot {
    private const val PREFS_NAME = "cold_start_theme"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_PURE_BLACK = "pure_black"
    const val DATASTORE_PURE_BLACK_KEY = "pure_black_theme"

    data class Snapshot(
        val themeMode: String = DataStoreManager.THEME_MODE_DARK,
        val pureBlack: Boolean = false,
    )

    @Volatile
    private var cached: Snapshot? = null

    fun hasSnapshot(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.contains(KEY_THEME_MODE) && prefs.contains(KEY_PURE_BLACK)
    }

    fun read(context: Context): Snapshot {
        cached?.let { return it }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val snapshot =
            Snapshot(
                themeMode = prefs.getString(KEY_THEME_MODE, DataStoreManager.THEME_MODE_DARK)
                    ?: DataStoreManager.THEME_MODE_DARK,
                pureBlack = prefs.getBoolean(KEY_PURE_BLACK, false),
            )
        cached = snapshot
        return snapshot
    }

    fun write(
        context: Context,
        themeMode: String,
        pureBlack: Boolean,
    ) {
        val next = Snapshot(themeMode = themeMode, pureBlack = pureBlack)
        if (cached == next && hasSnapshot(context)) return
        cached = next
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, themeMode)
            .putBoolean(KEY_PURE_BLACK, pureBlack)
            .apply()
    }

    fun resolveNightModeDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun resolveSplashThemeRes(
        snapshot: Snapshot,
        systemDark: Boolean,
    ): Int {
        val isDark = resolveIsDarkForThemeMode(themeMode = snapshot.themeMode, systemDark = systemDark)
        val isPureBlack = isPureBlackTheme(isDark = isDark, pureBlackEnabled = snapshot.pureBlack)
        return when {
            isPureBlack -> R.style.Theme_SimpMusic_Splash_PureBlack
            isDark -> R.style.Theme_SimpMusic_Splash_Dark
            else -> R.style.Theme_SimpMusic_Splash_Light
        }
    }
}
