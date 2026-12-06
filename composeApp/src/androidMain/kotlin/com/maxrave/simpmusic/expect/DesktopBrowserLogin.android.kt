package com.maxrave.simpmusic.expect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.maxrave.domain.repository.BrowserLoginTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private object NoOpDesktopBrowserAuthController : DesktopBrowserAuthController {
    override val state: StateFlow<DesktopBrowserLoginState> = MutableStateFlow(DesktopBrowserLoginState())

    override fun start(
        target: BrowserLoginTarget,
        onCaptured: suspend (cookieHeader: String, netscapeCookie: String?) -> Boolean,
    ) = Unit

    override fun cancel() = Unit

    override fun reset() = Unit
}

@Composable
internal actual fun rememberDesktopBrowserAuthController(): DesktopBrowserAuthController =
    remember { NoOpDesktopBrowserAuthController }
