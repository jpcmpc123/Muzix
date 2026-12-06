package com.maxrave.simpmusic.expect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.maxrave.common.Config
import com.maxrave.domain.repository.BrowserLoginTarget
import com.maxrave.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.File
import java.net.ServerSocket
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "DesktopBrowserAuth"

private val cdpJson = Json { ignoreUnknownKeys = true }

private val YOUTUBE_AUTH_COOKIE_NAMES =
    setOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID", "SID", "__Secure-3PSID")

private val SPOTIFY_STATUS_OR_HOME_URL =
    Regex("""^https://(?:accounts\.spotify\.com/(?:[^/]+/)?status|open\.spotify\.com)(?:[/?#].*)?$""")

internal data class ChromiumBrowserBinary(
    val displayName: String,
    val executablePath: String,
)

internal data class CdpCookieRecord(
    val name: String,
    val value: String,
    val domain: String,
    val path: String,
    val expiresSeconds: Long,
    val httpOnly: Boolean,
    val secure: Boolean,
)

internal data class BuiltDesktopCookies(
    val cookieHeader: String,
    val netscapeCookie: String,
)

internal fun findChromiumBrowser(
    osName: String = System.getProperty("os.name").orEmpty(),
    env: Map<String, String> = System.getenv(),
    fileExists: (String) -> Boolean = { path -> File(path).isFile },
): ChromiumBrowserBinary? {
    val lowerOs = osName.lowercase()
    val candidates =
        when {
            "win" in lowerOs && "mac" !in lowerOs -> {
                val roots =
                    listOfNotNull(
                        env["PROGRAMFILES"],
                        env["PROGRAMFILES(X86)"],
                        env["LOCALAPPDATA"],
                        "C:\\Program Files",
                        "C:\\Program Files (x86)",
                    ).distinct()
                buildList {
                    roots.forEach { root ->
                        add(ChromiumBrowserBinary("Microsoft Edge", "$root\\Microsoft\\Edge\\Application\\msedge.exe"))
                    }
                    roots.forEach { root ->
                        add(ChromiumBrowserBinary("Google Chrome", "$root\\Google\\Chrome\\Application\\chrome.exe"))
                    }
                    roots.forEach { root ->
                        add(ChromiumBrowserBinary("Brave", "$root\\BraveSoftware\\Brave-Browser\\Application\\brave.exe"))
                    }
                    roots.forEach { root ->
                        add(ChromiumBrowserBinary("Vivaldi", "$root\\Vivaldi\\Application\\vivaldi.exe"))
                    }
                }
            }

            "mac" in lowerOs || "darwin" in lowerOs -> {
                listOf(
                    ChromiumBrowserBinary("Google Chrome", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"),
                    ChromiumBrowserBinary("Microsoft Edge", "/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge"),
                    ChromiumBrowserBinary("Brave", "/Applications/Brave Browser.app/Contents/MacOS/Brave Browser"),
                )
            }

            else -> {
                listOf(
                    ChromiumBrowserBinary("Google Chrome", "/usr/bin/google-chrome"),
                    ChromiumBrowserBinary("Google Chrome", "/usr/bin/google-chrome-stable"),
                    ChromiumBrowserBinary("Microsoft Edge", "/usr/bin/microsoft-edge"),
                    ChromiumBrowserBinary("Chromium", "/usr/bin/chromium"),
                    ChromiumBrowserBinary("Chromium", "/usr/bin/chromium-browser"),
                    ChromiumBrowserBinary("Brave", "/usr/bin/brave-browser"),
                )
            }
        }
    return candidates.firstOrNull { fileExists(it.executablePath) }
}

internal fun parseCdpCookiesResult(resultObject: JsonObject): List<CdpCookieRecord> {
    val cookiesArray = resultObject["cookies"] as? JsonArray ?: return emptyList()
    return cookiesArray.mapNotNull { elem ->
        val obj = elem.jsonObject
        val name = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
        val value = obj["value"]?.jsonPrimitive?.content ?: return@mapNotNull null
        val domain = obj["domain"]?.jsonPrimitive?.content ?: return@mapNotNull null
        val path = obj["path"]?.jsonPrimitive?.content ?: "/"
        val expires = obj["expires"]?.jsonPrimitive?.doubleOrNull?.toLong() ?: -1L
        val httpOnly = obj["httpOnly"]?.jsonPrimitive?.booleanOrNull ?: false
        val secure = obj["secure"]?.jsonPrimitive?.booleanOrNull ?: false
        CdpCookieRecord(
            name = name,
            value = value,
            domain = domain,
            path = path,
            expiresSeconds = if (expires <= 0L) 0L else expires,
            httpOnly = httpOnly,
            secure = secure,
        )
    }
}

private fun CdpCookieRecord.isTargetHost(target: BrowserLoginTarget): Boolean {
    val cleanDomain = domain.removePrefix(".").lowercase()
    val targetDomain = if (target == BrowserLoginTarget.YOUTUBE) "youtube.com" else "spotify.com"
    return cleanDomain == targetDomain || cleanDomain.endsWith(".$targetDomain")
}

private fun CdpCookieRecord.matchesRequestHost(target: BrowserLoginTarget): Boolean {
    val cleanDomain = domain.removePrefix(".").lowercase()
    val requestHost = if (target == BrowserLoginTarget.YOUTUBE) "music.youtube.com" else "open.spotify.com"
    return if (domain.startsWith(".")) {
        requestHost == cleanDomain || requestHost.endsWith(".$cleanDomain")
    } else {
        requestHost == cleanDomain
    }
}

internal fun buildBrowserCookiesFromCdp(
    target: BrowserLoginTarget,
    cookies: List<CdpCookieRecord>,
    nowSeconds: Long = System.currentTimeMillis() / 1_000L,
): BuiltDesktopCookies? {
    val valid =
        cookies.filter { record ->
            record.isTargetHost(target) &&
                (target != BrowserLoginTarget.SPOTIFY || record.name == "sp_dc") &&
                (record.expiresSeconds == 0L || record.expiresSeconds > nowSeconds) &&
                record.name.isNotBlank() &&
                !record.name.any { it <= ' ' || it in "=;," } &&
                !record.value.any { it < ' ' || it == '\u007f' || it == ';' } &&
                record.path.startsWith("/")
        }
    val headerRecords =
        valid
            .filter { it.matchesRequestHost(target) && it.path == "/" }
            .sortedWith(
                compareByDescending<CdpCookieRecord> { it.domain.removePrefix(".").length }
                    .thenBy { it.domain.startsWith(".") },
            ).distinctBy { it.name }

    val hasAuthCookie =
        if (target == BrowserLoginTarget.SPOTIFY) {
            headerRecords.any { it.name == "sp_dc" && it.value.isNotEmpty() }
        } else {
            headerRecords.any { it.name in YOUTUBE_AUTH_COOKIE_NAMES && it.value.isNotEmpty() }
        }
    if (!hasAuthCookie) return null

    val header = headerRecords.joinToString("; ") { "${it.name}=${it.value}" }
    val netscape =
        buildString {
            append("# Netscape HTTP Cookie File\n")
            valid.forEach {
                if (it.httpOnly) append("#HttpOnly_")
                append(it.domain).append('\t')
                append(if (it.domain.startsWith('.')) "TRUE" else "FALSE").append('\t')
                append(it.path).append('\t')
                append(if (it.secure) "TRUE" else "FALSE").append('\t')
                append(it.expiresSeconds.coerceAtLeast(0L)).append('\t')
                append(it.name).append('\t').append(it.value).append('\n')
            }
        }
    return BuiltDesktopCookies(cookieHeader = header, netscapeCookie = netscape)
}

internal fun isCdpSignInCompleted(
    target: BrowserLoginTarget,
    pageUrls: List<String>,
    cookies: List<CdpCookieRecord>,
    nowSeconds: Long = System.currentTimeMillis() / 1_000L,
): Boolean {
    val urlMatched =
        when (target) {
            BrowserLoginTarget.YOUTUBE ->
                pageUrls.any { it.startsWith("https://music.youtube.com") }

            BrowserLoginTarget.SPOTIFY ->
                pageUrls.any { SPOTIFY_STATUS_OR_HOME_URL.matches(it) }
        }
    if (!urlMatched) return false
    return buildBrowserCookiesFromCdp(target, cookies, nowSeconds) != null
}

private class CdpSession(
    private val client: OkHttpClient,
    wsUrl: String,
) {
    private val nextId = AtomicInteger(1)
    private val pending = ConcurrentHashMap<Int, CompletableFuture<JsonObject>>()
    private val webSocket: WebSocket

    init {
        val openFuture = CompletableFuture<Unit>()
        webSocket =
            client.newWebSocket(
                Request.Builder().url(wsUrl).build(),
                object : WebSocketListener() {
                    override fun onOpen(
                        webSocket: WebSocket,
                        response: Response,
                    ) {
                        openFuture.complete(Unit)
                    }

                    override fun onMessage(
                        webSocket: WebSocket,
                        text: String,
                    ) {
                        runCatching {
                            val obj = cdpJson.parseToJsonElement(text).jsonObject
                            val id = obj["id"]?.jsonPrimitive?.content?.toIntOrNull()
                            if (id != null) {
                                pending.remove(id)?.complete(obj)
                            }
                        }
                    }

                    override fun onFailure(
                        webSocket: WebSocket,
                        t: Throwable,
                        response: Response?,
                    ) {
                        openFuture.completeExceptionally(t)
                        pending.values.forEach { it.completeExceptionally(t) }
                        pending.clear()
                    }

                    override fun onClosed(
                        webSocket: WebSocket,
                        code: Int,
                        reason: String,
                    ) {
                        pending.values.forEach { it.cancel(true) }
                        pending.clear()
                    }
                },
            )
        openFuture.get(5, TimeUnit.SECONDS)
    }

    suspend fun call(method: String): JsonObject? {
        val id = nextId.getAndIncrement()
        val future = CompletableFuture<JsonObject>()
        pending[id] = future
        val sent = webSocket.send("""{"id":$id,"method":"$method"}""")
        if (!sent) {
            pending.remove(id)
            return null
        }
        return withTimeoutOrNull(4_000L) {
            while (!future.isDone) {
                delay(25L)
            }
            runCatching { future.get() }.getOrNull()
        }
    }

    fun close() {
        runCatching { webSocket.close(1000, "done") }
    }
}

private class JvmDesktopBrowserAuthController(
    private val scope: CoroutineScope,
) : DesktopBrowserAuthController {
    private val initialBrowser = findChromiumBrowser()
    private val _state =
        MutableStateFlow(
            DesktopBrowserLoginState(
                status = DesktopLoginStatus.IDLE,
                detectedBrowserName = initialBrowser?.displayName,
            ),
        )
    override val state: StateFlow<DesktopBrowserLoginState> = _state.asStateFlow()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient
            .Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build()
    }

    private var activeJob: Job? = null
    private var activeProcess: Process? = null
    private var activeProfileDir: Path? = null

    override fun start(
        target: BrowserLoginTarget,
        onCaptured: suspend (cookieHeader: String, netscapeCookie: String?) -> Boolean,
    ) {
        val browser = findChromiumBrowser()
        if (browser == null) {
            _state.value =
                DesktopBrowserLoginState(
                    status = DesktopLoginStatus.FAILED,
                    detectedBrowserName = null,
                    failureReason = DesktopLoginFailureReason.NO_BROWSER_FOUND,
                )
            return
        }

        cleanupActiveSession()
        _state.value =
            DesktopBrowserLoginState(
                status = DesktopLoginStatus.LAUNCHING,
                detectedBrowserName = browser.displayName,
                failureReason = null,
            )

        activeJob =
            scope.launch(Dispatchers.IO) {
                var process: Process? = null
                var profileDir: Path? = null
                var cdpSession: CdpSession? = null
                try {
                    val requestedPort = ServerSocket(0).use { it.localPort }
                    profileDir = Files.createTempDirectory("muzix-login-")
                    activeProfileDir = profileDir

                    val loginUrl =
                        if (target == BrowserLoginTarget.YOUTUBE) {
                            Config.LOG_IN_URL
                        } else {
                            Config.SPOTIFY_LOG_IN_URL
                        }

                    val command =
                        listOf(
                            browser.executablePath,
                            "--app=$loginUrl",
                            "--remote-debugging-port=$requestedPort",
                            "--user-data-dir=${profileDir.toAbsolutePath()}",
                            "--no-first-run",
                            "--no-default-browser-check",
                            "--disable-extensions",
                            "--window-size=540,760",
                        )

                    process = ProcessBuilder(command).redirectErrorStream(true).start()
                    activeProcess = process

                    val endpoint = waitForCdpEndpoint(process, profileDir, requestedPort)
                    if (endpoint == null) {
                        val wasUserClosed = !process.isAlive
                        _state.value =
                            DesktopBrowserLoginState(
                                status = if (wasUserClosed) DesktopLoginStatus.CANCELLED else DesktopLoginStatus.FAILED,
                                detectedBrowserName = browser.displayName,
                                failureReason = if (wasUserClosed) null else DesktopLoginFailureReason.CONNECTION_FAILED,
                            )
                        return@launch
                    }

                    cdpSession = CdpSession(httpClient, endpoint.browserWsUrl)
                    cdpSession.call("Network.enable")

                    _state.value =
                        DesktopBrowserLoginState(
                            status = DesktopLoginStatus.WAITING_FOR_SIGN_IN,
                            detectedBrowserName = browser.displayName,
                            failureReason = null,
                        )

                    while (isActive && process.isAlive) {
                        val urls = fetchOpenPageUrls(endpoint.port)
                        val cookiesResponse = cdpSession.call("Network.getAllCookies")
                        val resultObj = cookiesResponse?.get("result") as? JsonObject
                        val cdpCookies = resultObj?.let(::parseCdpCookiesResult).orEmpty()

                        if (isCdpSignInCompleted(target, urls, cdpCookies)) {
                            val built = buildBrowserCookiesFromCdp(target, cdpCookies)
                            if (built != null) {
                                _state.value =
                                    DesktopBrowserLoginState(
                                        status = DesktopLoginStatus.IMPORTING,
                                        detectedBrowserName = browser.displayName,
                                        failureReason = null,
                                    )
                                runCatching { cdpSession.call("Browser.close") }
                                delay(250L)
                                runCatching { if (process.isAlive) process.destroyForcibly() }

                                val accepted = onCaptured(built.cookieHeader, built.netscapeCookie)
                                _state.value =
                                    if (accepted) {
                                        DesktopBrowserLoginState(
                                            status = DesktopLoginStatus.COMPLETED,
                                            detectedBrowserName = browser.displayName,
                                        )
                                    } else {
                                        DesktopBrowserLoginState(
                                            status = DesktopLoginStatus.FAILED,
                                            detectedBrowserName = browser.displayName,
                                            failureReason = DesktopLoginFailureReason.REJECTED,
                                        )
                                    }
                                return@launch
                            }
                        }
                        delay(650L)
                    }

                    // Window closed manually before login finished.
                    _state.value =
                        DesktopBrowserLoginState(
                            status = DesktopLoginStatus.CANCELLED,
                            detectedBrowserName = browser.displayName,
                        )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.w(TAG, "Desktop browser login error: ${e::class.simpleName}")
                    _state.value =
                        DesktopBrowserLoginState(
                            status = DesktopLoginStatus.FAILED,
                            detectedBrowserName = browser.displayName,
                            failureReason = DesktopLoginFailureReason.CONNECTION_FAILED,
                        )
                } finally {
                    cdpSession?.close()
                    runCatching { if (process?.isAlive == true) process.destroyForcibly() }
                    profileDir?.toFile()?.let { dir -> runCatching { dir.deleteRecursively() } }
                    activeProcess = null
                    activeProfileDir = null
                }
            }
    }

    override fun cancel() {
        cleanupActiveSession()
        _state.value =
            _state.value.copy(
                status = DesktopLoginStatus.CANCELLED,
                failureReason = null,
            )
    }

    override fun reset() {
        cleanupActiveSession()
        _state.value =
            DesktopBrowserLoginState(
                status = DesktopLoginStatus.IDLE,
                detectedBrowserName = findChromiumBrowser()?.displayName,
            )
    }

    private fun cleanupActiveSession() {
        activeJob?.cancel()
        activeJob = null
        runCatching { activeProcess?.takeIf { it.isAlive }?.destroyForcibly() }
        activeProcess = null
        activeProfileDir?.toFile()?.let { dir -> runCatching { dir.deleteRecursively() } }
        activeProfileDir = null
    }

    private data class CdpEndpoint(
        val port: Int,
        val browserWsUrl: String,
    )

    private suspend fun waitForCdpEndpoint(
        process: Process,
        profileDir: Path,
        requestedPort: Int,
    ): CdpEndpoint? {
        repeat(48) {
            if (!process.isAlive) return null
            val activePortFile = profileDir.resolve("DevToolsActivePort").toFile()
            val portToTry =
                if (activePortFile.isFile) {
                    runCatching { activePortFile.readLines().firstOrNull()?.trim()?.toIntOrNull() }
                        .getOrNull() ?: requestedPort
                } else {
                    requestedPort
                }
            val versionReq = Request.Builder().url("http://127.0.0.1:$portToTry/json/version").build()
            val wsUrl =
                runCatching {
                    httpClient.newCall(versionReq).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val body = resp.body?.string() ?: return@use null
                        cdpJson.parseToJsonElement(body).jsonObject["webSocketDebuggerUrl"]?.jsonPrimitive?.content
                    }
                }.getOrNull()
            if (!wsUrl.isNullOrBlank()) {
                return CdpEndpoint(port = portToTry, browserWsUrl = wsUrl)
            }
            delay(250L)
        }
        return null
    }

    private fun fetchOpenPageUrls(port: Int): List<String> =
        runCatching {
            val req = Request.Builder().url("http://127.0.0.1:$port/json/list").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string() ?: return emptyList()
                cdpJson.parseToJsonElement(body).jsonArray.mapNotNull { item ->
                    item.jsonObject["url"]?.jsonPrimitive?.content
                }
            }
        }.getOrDefault(emptyList())
}

@Composable
internal actual fun rememberDesktopBrowserAuthController(): DesktopBrowserAuthController {
    val scope = rememberCoroutineScope()
    val controller = remember(scope) { JvmDesktopBrowserAuthController(scope) }
    DisposableEffect(controller) {
        onDispose { controller.cancel() }
    }
    return controller
}
