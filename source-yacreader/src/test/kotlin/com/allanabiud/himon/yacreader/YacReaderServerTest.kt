package com.allanabiud.himon.yacreader

import com.allanabiud.himon.source.model.CreatorRole
import com.allanabiud.himon.source.model.IssueProgress
import com.allanabiud.himon.source.model.ReadingState
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import kotlin.time.Clock

/**
 * Runs against a real server with `./gradlew :source-yacreader:testDebugUnitTest -Pyacreader.url=http://host:port`.
 *
 * It changes the progress of a comic that was never opened, and marks it as unread when it's done.
 */
@EnabledIfEnvironmentVariable(named = "YACREADER_URL", matches = ".+")
class YacReaderServerTest {

    private val url = System.getenv("YACREADER_URL").orEmpty()
    private val source = yacReader(url)

    @Test
    fun `browses, loads pages and syncs progress`() = runBlocking<Unit> {
        source.checkConnection()
        val all = source.browse(source.listings.first(), 1).series
        all.shouldNotBeEmpty()

        val (series, issue) = all.firstNotNullOf { listed ->
            val update = source.getSeries(listed, emptyList())
            val progress = source.getProgress(update.series, update.issues)
            progress.find { it.state == ReadingState.Unread && it.readAt == null && it.issue.pageCount in 10..300 }
                ?.let { update.series to it.issue }
        }
        println("${all.size} series, using ${series.title} ${issue.name} (${issue.pageCount} pages)")

        val pages = source.getPages(issue)
        pages.size shouldBe issue.pageCount
        imageFormat(series.cover!!) shouldBe "JPEG"
        imageFormat(issue.cover!!) shouldBe "JPEG"
        listOf(pages.first(), pages.last()).forEach { println("Page: ${imageFormat(it.imageUrl)}") }

        suspend fun state() = source.getProgress(series, listOf(issue)).single().state
        suspend fun send(state: ReadingState) =
            source.setProgress(series, listOf(IssueProgress(issue, state, Clock.System.now())))
        try {
            send(ReadingState.OnPage(4))
            state() shouldBe ReadingState.OnPage(4)
            send(ReadingState.Unread)
            state() shouldBe ReadingState.Unread
            send(ReadingState.Finished)
            state() shouldBe ReadingState.Finished
            send(ReadingState.OnPage(2))
            state() shouldBe ReadingState.OnPage(2)
        } finally {
            send(ReadingState.Unread)
        }
        state() shouldBe ReadingState.Unread
    }

    @Test
    fun `finds series by their creators`() = runBlocking<Unit> {
        val (series, writer) = source.browse(
            source.listings.first {
                it.key == "recent"
            },
            1,
        ).series.firstNotNullOf { listed ->
            val series = source.getSeries(listed, emptyList()).series
            series.creators.find { it.role == CreatorRole.WRITER }?.let { series to it.name }
        }
        println("${series.title}: ${series.publisher} ${series.startYear}, ${series.creators.size} creators")

        val found = source.search(writer, source.getFilters(), 1).series
        println("${found.size} series by a writer")
        found.map { it.key } shouldContain series.key
        source.search("\"(", emptyList(), 1).series.shouldBeEmpty()
    }

    @Test
    fun `browses every listing`() = runBlocking<Unit> {
        source.listings.forEach { listing ->
            val series = source.browse(listing, 1).series
            println("${listing.name}: ${series.size} series, ${series.take(3).map { it.title }}")
        }
    }

    @Test
    fun `favorites open on their own`() = runBlocking<Unit> {
        source.browse(source.listings.first { it.key == "favorites" }, 1).series.forEach { favorite ->
            val update = source.getSeries(favorite, emptyList())
            update.issues.map { it.key } shouldBe listOf(favorite.key)
            val progress = source.getProgress(update.series, update.issues).single()
            println("${favorite.title}: ${update.series.creators.size} creators, ${progress.state}")
        }
    }

    @Test
    fun `downloads files in parts`() = runBlocking<Unit> {
        val request = source.browse(source.listings.first(), 1).series.firstNotNullOf { listed ->
            source.getSeries(listed, emptyList()).issues.firstNotNullOfOrNull { source.getFileRequest(it) }
        }
        val part = request.newBuilder().header("Range", "bytes=0-3").build()
        source.client.newCall(part).execute().use {
            it.code shouldBe 206
            it.header("ETag").isNullOrEmpty() shouldBe false
            it.body.string() shouldBe "PK\u0003\u0004"
        }
    }

    private suspend fun imageFormat(path: String): String {
        val bytes = source.client.newCall(source.imageRequest(path)).execute().use {
            check(it.isSuccessful) { "HTTP ${it.code} for $path" }
            it.body.bytes()
        }
        return when {
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "JPEG"
            bytes.decodeToString(1, 4) == "PNG" -> "PNG"
            bytes.decodeToString(8, 12) == "WEBP" -> "WebP"
            else -> error("Not an image: $path")
        }
    }
}
