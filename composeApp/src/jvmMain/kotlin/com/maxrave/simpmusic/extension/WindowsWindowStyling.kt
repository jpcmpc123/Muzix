package com.maxrave.simpmusic.extension

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.Window
import java.util.prefs.Preferences

internal const val MIN_WINDOW_WIDTH_DP = 960
internal const val MIN_WINDOW_HEIGHT_DP = 620

internal data class ScreenBounds(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)

internal data class SavedWindowGeometry(
    val widthDp: Int,
    val heightDp: Int,
    val xDp: Int?,
    val yDp: Int?,
    val isMaximized: Boolean,
)

internal fun computeDefaultWindowSizeDp(
    screenWidthDp: Int,
    screenHeightDp: Int,
): Pair<Int, Int> {
    val maxWidth = screenWidthDp.coerceAtLeast(MIN_WINDOW_WIDTH_DP)
    val maxHeight = screenHeightDp.coerceAtLeast(MIN_WINDOW_HEIGHT_DP)
    val width = (screenWidthDp * 0.84f).toInt().coerceIn(
        1040.coerceAtMost(maxWidth),
        1480.coerceAtMost(maxWidth),
    )
    val height = (screenHeightDp * 0.84f).toInt().coerceIn(
        660.coerceAtMost(maxHeight),
        880.coerceAtMost(maxHeight),
    )
    return width to height
}

internal fun normalizeSavedWindowGeometry(
    saved: SavedWindowGeometry?,
    availableScreens: List<ScreenBounds>,
): SavedWindowGeometry {
    val primary = availableScreens.firstOrNull() ?: ScreenBounds(0, 0, 1920, 1080)
    val (defaultW, defaultH) = computeDefaultWindowSizeDp(primary.width, primary.height)
    if (saved == null) {
        return SavedWindowGeometry(
            widthDp = defaultW,
            heightDp = defaultH,
            xDp = null,
            yDp = null,
            isMaximized = false,
        )
    }
    val width = saved.widthDp.coerceAtLeast(MIN_WINDOW_WIDTH_DP)
    val height = saved.heightDp.coerceAtLeast(MIN_WINDOW_HEIGHT_DP)
    val x = saved.xDp
    val y = saved.yDp
    val visibleOnScreen =
        if (x != null && y != null && availableScreens.isNotEmpty()) {
            availableScreens.any { screen ->
                val overlapX = minOf(x + width, screen.x + screen.width) - maxOf(x, screen.x)
                val overlapY = minOf(y + height, screen.y + screen.height) - maxOf(y, screen.y)
                overlapX >= 120 && overlapY >= 80
            }
        } else {
            false
        }
    return SavedWindowGeometry(
        widthDp = width,
        heightDp = height,
        xDp = if (visibleOnScreen) x else null,
        yDp = if (visibleOnScreen) y else null,
        isMaximized = saved.isMaximized,
    )
}

internal fun queryScreenBounds(): List<ScreenBounds> =
    runCatching {
        GraphicsEnvironment
            .getLocalGraphicsEnvironment()
            .screenDevices
            .map { device ->
                val bounds = device.defaultConfiguration.bounds
                val insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(device.defaultConfiguration)
                ScreenBounds(
                    x = bounds.x + insets.left,
                    y = bounds.y + insets.top,
                    width = (bounds.width - insets.left - insets.right).coerceAtLeast(MIN_WINDOW_WIDTH_DP),
                    height = (bounds.height - insets.top - insets.bottom).coerceAtLeast(MIN_WINDOW_HEIGHT_DP),
                )
            }
    }.getOrDefault(emptyList())

internal object WindowsWindowPrefs {
    private const val NODE_PATH = "Muzix/MainWindow"
    private const val KEY_WIDTH = "width_dp"
    private const val KEY_HEIGHT = "height_dp"
    private const val KEY_X = "x_dp"
    private const val KEY_Y = "y_dp"
    private const val KEY_MAXIMIZED = "is_maximized"
    private const val KEY_TRAY_NOTIFIED = "tray_minimized_notice_shown"

    private fun prefs(): Preferences = Preferences.userRoot().node(NODE_PATH)

    fun loadGeometry(): SavedWindowGeometry {
        val saved =
            runCatching {
                val p = prefs()
                val w = p.getInt(KEY_WIDTH, -1)
                val h = p.getInt(KEY_HEIGHT, -1)
                if (w < MIN_WINDOW_WIDTH_DP || h < MIN_WINDOW_HEIGHT_DP) {
                    null
                } else {
                    val x = p.getInt(KEY_X, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }
                    val y = p.getInt(KEY_Y, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }
                    SavedWindowGeometry(
                        widthDp = w,
                        heightDp = h,
                        xDp = x,
                        yDp = y,
                        isMaximized = p.getBoolean(KEY_MAXIMIZED, false),
                    )
                }
            }.getOrNull()
        return normalizeSavedWindowGeometry(saved, queryScreenBounds())
    }

    fun saveGeometry(geometry: SavedWindowGeometry) {
        runCatching {
            val p = prefs()
            p.putInt(KEY_WIDTH, geometry.widthDp.coerceAtLeast(MIN_WINDOW_WIDTH_DP))
            p.putInt(KEY_HEIGHT, geometry.heightDp.coerceAtLeast(MIN_WINDOW_HEIGHT_DP))
            if (geometry.xDp != null && geometry.yDp != null) {
                p.putInt(KEY_X, geometry.xDp)
                p.putInt(KEY_Y, geometry.yDp)
            }
            p.putBoolean(KEY_MAXIMIZED, geometry.isMaximized)
        }
    }

    fun shouldShowTrayNoticeAndMark(): Boolean =
        runCatching {
            val p = prefs()
            val alreadyShown = p.getBoolean(KEY_TRAY_NOTIFIED, false)
            if (!alreadyShown) {
                p.putBoolean(KEY_TRAY_NOTIFIED, true)
                true
            } else {
                false
            }
        }.getOrDefault(false)
}

internal fun isWindowsOs(): Boolean = System.getProperty("os.name", "").contains("Windows", ignoreCase = true)

private interface Dwmapi : StdCallLibrary {
    fun DwmSetWindowAttribute(
        hwnd: Pointer,
        dwAttribute: Int,
        pvAttribute: IntByReference,
        cbAttribute: Int,
    ): Int

    companion object {
        const val DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1 = 19
        const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
        const val DWMWA_CAPTION_COLOR = 35

        val instance: Dwmapi? by lazy {
            runCatching { Native.load("dwmapi", Dwmapi::class.java) }.getOrNull()
        }
    }
}

internal fun applyWindowsWindowTheme(
    window: Window,
    isDark: Boolean,
    isPureBlack: Boolean,
) {
    if (!isWindowsOs() || !window.isDisplayable) return
    runCatching {
        val dwmapi = Dwmapi.instance ?: return
        val hwnd = Native.getWindowPointer(window)
        val darkFlag = IntByReference(if (isDark) 1 else 0)
        val hr =
            dwmapi.DwmSetWindowAttribute(
                hwnd,
                Dwmapi.DWMWA_USE_IMMERSIVE_DARK_MODE,
                darkFlag,
                4,
            )
        if (hr != 0) {
            dwmapi.DwmSetWindowAttribute(
                hwnd,
                Dwmapi.DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1,
                darkFlag,
                4,
            )
        }
        // Win32 COLORREF uses 0x00BBGGRR byte order. Only supported on Windows 11 Build 22000+.
        val colorRef =
            when {
                !isDark -> 0x00FFFFFF
                isPureBlack -> 0x00000000
                else -> 0x00110F0F
            }
        dwmapi.DwmSetWindowAttribute(
            hwnd,
            Dwmapi.DWMWA_CAPTION_COLOR,
            IntByReference(colorRef),
            4,
        )
    }
}

internal fun bringWindowsFrameToFront(window: Window) {
    runCatching {
        if (window is Frame) {
            window.extendedState = window.extendedState and Frame.ICONIFIED.inv()
        }
        window.isVisible = true
        window.toFront()
        window.requestFocus()
        if (isWindowsOs() && !window.isAlwaysOnTop) {
            window.isAlwaysOnTop = true
            window.isAlwaysOnTop = false
        }
    }
}
