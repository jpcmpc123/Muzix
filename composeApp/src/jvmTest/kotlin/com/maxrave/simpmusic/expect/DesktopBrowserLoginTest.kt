package com.maxrave.simpmusic.expect

import com.maxrave.domain.repository.BrowserLoginTarget
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopBrowserLoginTest {
    @Test
    fun `findChromiumBrowser prefers Windows Edge inbox path when present`() {
        val edgePath = "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe"
        val found =
            findChromiumBrowser(
                osName = "Windows 10",
                env =
                    mapOf(
                        "PROGRAMFILES" to "C:\\Program Files",
                        "PROGRAMFILES(X86)" to "C:\\Program Files (x86)",
                        "LOCALAPPDATA" to "C:\\Users\\test\\AppData\\Local",
                    ),
                fileExists = { it == edgePath },
            )
        assertNotNull(found)
        assertEquals("Microsoft Edge", found.displayName)
        assertEquals(edgePath, found.executablePath)
    }

    @Test
    fun `findChromiumBrowser returns null when no browser installed`() {
        val found =
            findChromiumBrowser(
                osName = "Windows 11",
                env = emptyMap(),
                fileExists = { false },
            )
        assertNull(found)
    }

    @Test
    fun `buildBrowserCookiesFromCdp builds YouTube header and Netscape jar filtering expired and foreign domains`() {
        val now = 1_700_000_000L
        val payload =
            Json.parseToJsonElement(
                """
                {
                  "cookies": [
                    {
                      "name": "SAPISID",
                      "value": "sapi-123",
                      "domain": ".youtube.com",
                      "path": "/",
                      "expires": ${now + 3600},
                      "httpOnly": false,
                      "secure": true
                    },
                    {
                      "name": "__Secure-3PAPISID",
                      "value": "papisid-456",
                      "domain": ".youtube.com",
                      "path": "/",
                      "expires": ${now + 3600},
                      "httpOnly": false,
                      "secure": true
                    },
                    {
                      "name": "SID",
                      "value": "expired-val",
                      "domain": ".youtube.com",
                      "path": "/",
                      "expires": ${now - 60},
                      "httpOnly": false,
                      "secure": true
                    },
                    {
                      "name": "OTHER",
                      "value": "foreign",
                      "domain": ".google.com",
                      "path": "/",
                      "expires": ${now + 3600},
                      "httpOnly": false,
                      "secure": true
                    }
                  ]
                }
                """.trimIndent(),
            ).jsonObject

        val records = parseCdpCookiesResult(payload)
        assertEquals(4, records.size)

        val built = buildBrowserCookiesFromCdp(BrowserLoginTarget.YOUTUBE, records, nowSeconds = now)
        assertNotNull(built)
        assertTrue("SAPISID=sapi-123" in built.cookieHeader)
        assertTrue("__Secure-3PAPISID=papisid-456" in built.cookieHeader)
        assertFalse("expired-val" in built.cookieHeader)
        assertFalse("foreign" in built.cookieHeader)
        assertTrue(built.netscapeCookie.startsWith("# Netscape HTTP Cookie File"))
        assertTrue("\tSAPISID\tsapi-123" in built.netscapeCookie)
    }

    @Test
    fun `isCdpSignInCompleted detects YouTube Music and Spotify status completion only with required cookies`() {
        val now = 1_700_000_000L
        val ytCookies =
            listOf(
                CdpCookieRecord("SAPISID", "abc", ".youtube.com", "/", now + 3600, false, true),
            )
        assertFalse(
            isCdpSignInCompleted(
                BrowserLoginTarget.YOUTUBE,
                listOf("https://accounts.google.com/v3/signin"),
                ytCookies,
                nowSeconds = now,
            ),
        )
        assertTrue(
            isCdpSignInCompleted(
                BrowserLoginTarget.YOUTUBE,
                listOf("https://music.youtube.com/"),
                ytCookies,
                nowSeconds = now,
            ),
        )

        val spotifyCookies =
            listOf(
                CdpCookieRecord("sp_dc", "spdc-token", ".spotify.com", "/", now + 3600, true, true),
            )
        assertFalse(
            isCdpSignInCompleted(
                BrowserLoginTarget.SPOTIFY,
                listOf("https://accounts.spotify.com/en/login"),
                spotifyCookies,
                nowSeconds = now,
            ),
        )
        assertTrue(
            isCdpSignInCompleted(
                BrowserLoginTarget.SPOTIFY,
                listOf("https://accounts.spotify.com/pt-BR/status?flow_ctx=123"),
                spotifyCookies,
                nowSeconds = now,
            ),
        )
    }
}
