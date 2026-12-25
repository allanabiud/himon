package com.allanabiud.himon.yacreader

import com.allanabiud.himon.source.model.SourceIssue
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList

class ServerActionsTest {

    private val server = MockWebServer()
    private val requests = CopyOnWriteArrayList<String>()
    private val statuses = ArrayDeque<Boolean>()
    private var fileName = "Batman.cbz"
    private var updateResponse = MockResponse(code = 202, body = """{"status":"started","running":true}""")
    private val source by lazy { yacReader(server.url("").toString().trimEnd('/')) }

    @BeforeEach
    fun setup() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.url.encodedPath
                requests += "${request.method} $path ${request.body?.utf8().orEmpty()}".trim()
                return when {
                    path == "/v2/libraries/update" -> updateResponse
                    path.endsWith("/status") -> MockResponse(body = """{"running":${statuses.removeFirst()}}""")
                    path.endsWith("/fullinfo") -> MockResponse(body = """{"num_pages":9,"file_name":"$fileName"}""")
                    else -> MockResponse(body = "{}")
                }
            }
        }
        server.start()
    }

    @AfterEach
    fun tearDown() = server.close()

    @Test
    fun `ratings are sent and removed`() = runTest {
        source.setRating(COMIC, 4)
        source.setRating(COMIC, null)

        requests shouldContainExactly listOf(
            """PATCH /v3/library/1/comic/3 {"rating":4}""",
            """PATCH /v3/library/1/comic/3 {"rating":0}""",
        )
    }

    @Test
    fun `a scan ends when the server is done`() = runTest {
        statuses += listOf(true, false)
        source.scanLibrary()
        statuses.isEmpty() shouldBe true
    }

    @Test
    fun `a scan that was already running is waited for`() = runTest {
        updateResponse = MockResponse(code = 409, body = """{"status":"already_running","running":true}""")
        statuses += listOf(false)
        source.scanLibrary()
        statuses.isEmpty() shouldBe true
    }

    @Test
    fun `a scan that isn't allowed fails`() = runTest {
        updateResponse = MockResponse(code = 409, body = """{"status":"update_not_allowed","running":false}""")
        shouldThrow<IOException> { source.scanLibrary() }
    }

    @Test
    fun `only zip files are downloaded whole`() = runTest {
        source.getFileRequest(COMIC)?.url?.encodedPath shouldBe "/v3/library/1/comic/3/file"
        fileName = "Batman.cbr"
        source.getFileRequest(COMIC) shouldBe null
    }

    private companion object {
        val COMIC = SourceIssue("/library/1/comic/3", "")
    }
}
