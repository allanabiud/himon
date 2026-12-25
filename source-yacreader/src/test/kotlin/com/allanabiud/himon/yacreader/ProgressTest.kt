package com.allanabiud.himon.yacreader

import com.allanabiud.himon.source.model.IssueProgress
import com.allanabiud.himon.source.model.ReadingState
import com.allanabiud.himon.source.model.SourceIssue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Instant

class ProgressTest {

    private val server = MockWebServer()
    private val changes = CopyOnWriteArrayList<String>()
    private var comic = """"current_page":1,"read":false"""

    private val progress by lazy { Progress(YacReaderApi({ OkHttpClient() }, server.url("").toString().trimEnd('/'))) }

    @BeforeEach
    fun setup() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.method == "GET") {
                    return MockResponse(body = """[{"type":"folder","id":"9"},{"type":"comic","id":"3",$comic}]""")
                }
                changes += "${request.method} ${request.url.encodedPath} ${request.body?.utf8()}"
                return MockResponse(body = "OK")
            }
        }
        server.start()
    }

    @AfterEach
    fun tearDown() = server.close()

    @Test
    fun `pages are counted from 0`() = runTest {
        comic = """"current_page":13,"read":false,"last_time_opened":100"""

        progress.get(FOLDER, listOf(SourceIssue(COMIC, ""), SourceIssue("/library/1/comic/4", ""))).single().run {
            state shouldBe ReadingState.OnPage(12)
            readAt shouldBe Instant.fromEpochSeconds(100)
        }
    }

    @Test
    fun `an unopened comic has no progress`() = runTest {
        progress.get(FOLDER, listOf(SourceIssue(COMIC, ""))).single().run {
            state shouldBe ReadingState.Unread
            readAt shouldBe null
        }
    }

    @Test
    fun `sends the page`() = runTest {
        send(ReadingState.OnPage(12))
        changes shouldContainExactly listOf("POST /v2$COMIC/update currentPage:13")
    }

    @Test
    fun `sends a finished comic`() = runTest {
        send(ReadingState.Finished)
        changes shouldContainExactly listOf("""PATCH /v3$COMIC {"read":true}""")
    }

    @Test
    fun `marks as unread`() = runTest {
        comic = """"current_page":20,"read":true,"last_time_opened":100"""
        send(ReadingState.Unread)
        changes shouldContainExactly listOf("""PATCH /v3$COMIC {"read":false}""")
    }

    @Test
    fun `marks a started comic as unread`() = runTest {
        comic = """"current_page":13,"read":false,"last_time_opened":100"""
        send(ReadingState.Unread)
        comic = """"current_page":1,"read":false,"last_time_opened":100"""
        send(ReadingState.Unread)
        changes shouldContainExactly List(2) { """PATCH /v3$COMIC {"read":false}""" }
    }

    @Test
    fun `leaves an unopened comic alone`() = runTest {
        send(ReadingState.Unread)
        changes.shouldBeEmpty()
    }

    @Test
    fun `a finished comic can be read again`() = runTest {
        comic = """"current_page":20,"read":true,"last_time_opened":100"""
        send(ReadingState.OnPage(2))
        changes shouldContainExactly
            listOf("""PATCH /v3$COMIC {"read":false}""", "POST /v2$COMIC/update currentPage:3")
    }

    private suspend fun send(state: ReadingState) =
        progress.set(FOLDER, listOf(IssueProgress(SourceIssue(COMIC, ""), state, readAt = null)))

    private companion object {
        const val FOLDER = "/library/1/folder/2"
        const val COMIC = "/library/1/comic/3"
    }
}
