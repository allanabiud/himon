package com.allanabiud.himon.network

import io.kotest.matchers.shouldBe
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Test

class SessionCookieJarTest {

    private val jar = SessionCookieJar()
    private val server = "https://komga.example/api".toHttpUrl()

    private fun save(setCookie: String) = jar.saveFromResponse(server, listOf(Cookie.parse(server, setCookie)!!))

    private fun sentTo(url: String) = jar.loadForRequest(url.toHttpUrl()).map { "${it.name}=${it.value}" }

    @Test
    fun `cookies are only sent to the server that set them`() {
        save("SESSION=a; Path=/")
        sentTo("https://komga.example/books") shouldBe listOf("SESSION=a")
        sentTo("https://kavita.example/books") shouldBe emptyList()
    }

    @Test
    fun `a new value replaces the old one`() {
        save("SESSION=a; Path=/")
        save("SESSION=b; Path=/")
        sentTo("https://komga.example/") shouldBe listOf("SESSION=b")
    }

    @Test
    fun `an expired cookie is removed`() {
        save("SESSION=a; Path=/")
        save("SESSION=; Path=/; Max-Age=0")
        sentTo("https://komga.example/") shouldBe emptyList()
    }
}
