package com.allanabiud.himon.network

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * Keeps cookies until the app is closed, so that a server's session is used again instead of logging in every time.
 */
internal class SessionCookieJar : CookieJar {

    private var cookies = emptyList<Cookie>()

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val kept = this.cookies.filterNot { old ->
            cookies.any { it.name == old.name && it.domain == old.domain && it.path == old.path }
        }
        this.cookies = kept + cookies
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        cookies = cookies.filter { it.expiresAt > now }
        return cookies.filter { it.matches(url) }
    }
}
