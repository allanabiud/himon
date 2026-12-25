package com.allanabiud.himon.yacreader

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

class PageInterceptorTest {

    private val server = MockWebServer()
    private val openComics = ConcurrentHashMap<String, String>()
    private val opens = CopyOnWriteArrayList<String>()

    @Volatile
    private var extractingResponses = 0

    private val client = OkHttpClient.Builder()
        .addInterceptor(PageInterceptor("test", retryDelayMillis = 1, timeoutMillis = 200))
        .build()

    @BeforeEach
    fun setup() {
        // Like the real server: one open comic per session, and 404 for the pages of any other
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val session = request.headers["X-Request-Id"] ?: return MockResponse(code = 424)
                val parts = request.url.pathSegments
                val comic = parts[4]
                return when {
                    parts[5] == "remote" -> {
                        openComics[session] = comic
                        opens += comic
                        MockResponse(body = "opened")
                    }
                    openComics[session] != comic -> MockResponse(code = 404)
                    extractingResponses > 0 -> {
                        extractingResponses--
                        MockResponse(code = 412)
                    }
                    else -> MockResponse(body = "$comic/${parts[6]}")
                }
            }
        }
        server.start()
    }

    @AfterEach
    fun tearDown() = server.close()

    @Test
    fun `opens a comic once for all its pages`() {
        loadPage("1", 0) shouldBe "1/0"
        loadPage("1", 1) shouldBe "1/1"
        opens shouldContainExactly listOf("1")
    }

    @Test
    fun `waits while the server extracts the comic`() {
        extractingResponses = 5
        loadPage("1", 0) shouldBe "1/0"
    }

    @Test
    fun `gives up on a comic that never finishes extracting`() {
        extractingResponses = Int.MAX_VALUE
        shouldThrow<IOException> { loadPage("1", 0) }
    }

    @Test
    fun `reuses the least recently used session`() {
        listOf("1", "2", "3", "1", "4").forEach { loadPage(it, 0) shouldBe "$it/0" }

        openComics.values.toSet() shouldBe setOf("1", "3", "4")
        loadPage("1", 1) shouldBe "1/1"
        opens shouldContainExactly listOf("1", "2", "3", "4")
    }

    @Test
    fun `opens the comic again after the server restarts`() {
        loadPage("1", 0)
        openComics.clear()
        loadPage("1", 1) shouldBe "1/1"
    }

    @Test
    fun `a page past the end fails instead of retrying forever`() {
        loadPage("1", 0)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) =
                MockResponse(code = if (request.url.pathSegments[5] == "remote") 200 else 404)
        }
        shouldThrow<IOException> { loadPage("1", 99) }
    }

    @Test
    fun `a comic that can't be opened fails`() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse(code = 404)
        }
        shouldThrow<IOException> { loadPage("1", 0) }
    }

    private fun loadPage(comic: String, page: Int): String {
        val url = server.url("/v2/library/1/comic/$comic/page/$page/remote")
        return client.newCall(Request.Builder().url(url).build()).execute().use {
            if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
            it.body.string()
        }
    }
}
