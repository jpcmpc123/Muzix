package com.maxrave.simpmusic.expect

import androidx.compose.runtime.Composable
import com.maxrave.domain.repository.BrowserLoginTarget
import kotlinx.coroutines.flow.StateFlow

internal enum class DesktopLoginStatus {
    IDLE,
    LAUNCHING,
    WAITING_FOR_SIGN_IN,
    IMPORTING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

internal enum class DesktopLoginFailureReason {
    NO_BROWSER_FOUND,
    CONNECTION_FAILED,
    REJECTED,
}

internal data class DesktopBrowserLoginState(
    val status: DesktopLoginStatus = DesktopLoginStatus.IDLE,
    val detectedBrowserName: String? = null,
    val failureReason: DesktopLoginFailureReason? = null,
)

internal interface DesktopBrowserAuthController {
    val state: StateFlow<DesktopBrowserLoginState>

    fun start(
        target: BrowserLoginTarget,
        onCaptured: suspend (cookieHeader: String, netscapeCookie: String?) -> Boolean,
    )

    fun cancel()

    fun reset()
}

@Composable
internal expect fun rememberDesktopBrowserAuthController(): DesktopBrowserAuthController
