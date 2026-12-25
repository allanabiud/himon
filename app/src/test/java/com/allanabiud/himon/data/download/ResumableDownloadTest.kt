package com.allanabiud.himon.data.download

import com.allanabiud.himon.network.HttpException
import com.allanabiud.himon.network.ProgressListener
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds

class ResumableDownloadTest {

    private val server = ServerSocket(0)
    private val ranges = CopyOnWriteArrayList<String?>()
    private val closed = CountDownLatch(1)
    private var content = ByteArray(200_000) { it.toByte() }
    private var etag = "\"1\""

    /** Sends only this much of the content and leaves the connection open. */
    private var stallAfter: Int? = null

    private val target = object : PartialDownload {
        var output = ByteArrayOutputStream()
        override val size get() = output.size().toLong()
        override var etag: String? = null
        override fun open(append: Boolean): OutputStream {
            if (!append) output = ByteArrayOutputStream()
            return output
        }
    }

    @BeforeEach
    fun setup() {
        thread(isDaemon = true) {
            while (!server.isClosed) runCatching { server.accept().use(::answer) }
        }
    }

    @AfterEach
    fun tearDown() {
        closed.countDown()
        server.close()
    }

    @Test
    fun `a paused download stops and continues where it was`() = runBlocking<Unit> {
        stallAfter = 120_000
        val job = launch(Dispatchers.IO) { download() }
        withTimeout(10.seconds) { while (target.size < 50_000) delay(10) }
        withTimeout(5.seconds) { job.cancelAndJoin() }
        val saved = target.size.toInt()
        saved shouldBeInRange 50_000..120_000

        stallAfter = null
        closed.countDown()
        download()

        ranges.toList() shouldBe listOf(null, "bytes=$saved-")
        target.output.toByteArray().contentEquals(content) shouldBe true
    }

    @Test
    fun `a file that changed starts again`() = runBlocking<Unit> {
        target.output.write(ByteArray(1000))
        target.etag = "\"old\""

        download()

        target.output.toByteArray().contentEquals(content) shouldBe true
        target.etag shouldBe etag
    }

    @Test
    fun `a file without a version starts again`() = runBlocking<Unit> {
        target.output.write(ByteArray(1000))

        download()

        ranges.toList() shouldBe listOf(null)
        target.output.toByteArray().contentEquals(content) shouldBe true
    }

    @Test
    fun `a file that can't be continued starts again the next time`() = runBlocking<Unit> {
        target.output.write(content)
        target.etag = etag

        shouldThrow<HttpException> { download() }.code shouldBe 416
        download()

        target.output.toByteArray().contentEquals(content) shouldBe true
    }

    private suspend fun download() = OkHttpClient().download(
        request = Request.Builder().url("http://localhost:${server.localPort}/").build(),
        target = target,
        listener = object : ProgressListener {
            override fun update(bytesRead: Long, contentLength: Long, done: Boolean) = Unit
        },
    )

    /** Answers like YACReader's server. */
    private fun answer(socket: Socket) {
        val headers = socket.getInputStream().bufferedReader().lineSequence().takeWhile { it.isNotEmpty() }.toList()
        fun header(name: String) = headers.find { it.startsWith("$name: ", ignoreCase = true) }?.substringAfter(": ")
        val range = header("Range").also { ranges += it }
        val start =
            range?.takeIf { header("If-Range") == etag }?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0
        val status = when {
            start >= content.size -> "416 Range Not Satisfiable"
            start > 0 -> "206 Partial Content"
            else -> "200 OK"
        }
        val body = if (start < content.size) content.copyOfRange(start, content.size) else ByteArray(0)
        val output = socket.getOutputStream()
        output.write(
            "HTTP/1.1 $status\r\nETag: $etag\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                .toByteArray(),
        )
        val stallAfter = stallAfter
        if (stallAfter == null) {
            output.write(body)
        } else {
            output.write(body, 0, stallAfter)
            output.flush()
            closed.await()
        }
    }
}
