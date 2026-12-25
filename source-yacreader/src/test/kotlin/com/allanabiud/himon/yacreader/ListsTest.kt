package com.allanabiud.himon.yacreader

import com.allanabiud.himon.source.model.IssueFormat
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.source.model.ReadingState
import com.allanabiud.himon.source.model.SourceSeries
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ListsTest {

    private val server = MockWebServer()
    private val source by lazy { yacReader(server.url("").toString().trimEnd('/')) }

    private val batman = comic(id = 3, folder = 10, series = "Batman", number = 7, opened = 100)
    private val robin = comic(id = 4, folder = 11, series = "Robin", number = 2, opened = 200)
    private val saga = comic(id = 5, folder = 12, series = "Saga", number = 1, opened = 0)

    private val responses = mutableMapOf(
        "/v2/libraries" to """[{"id":1,"name":"Comics"}]""",
        "/v3/library/1/folder/1/info" to "[$batman,$robin,$saga]",
        "/v3/library/1/reading" to "[$batman,$robin]",
        "/v3/library/1/favs" to "[$saga]",
        "/v3/library/1/reading_lists" to """[{"type":"reading_list_folder","id":"8","folder_name":"DC"}]""",
        "/v3/library/1/reading_list_folder/8/content" to
            """[{"type":"reading_list","id":"2","reading_list_name":"Crossover"}]""",
        "/v3/library/1/smart_lists" to """[{"type":"smart_list","id":"6","smart_list_name":"Empty"}]""",
        "/v3/library/1/tags" to """[{"type":"label","id":"7","label_name":"Best"}]""",
        "/v3/library/1/reading_list/2/content" to
            """[$robin,{"type":"placeholder","placeholder_id":"1"},$batman,$robin]""",
        "/v3/library/1/smart_list/6/content" to "[]",
        "/v3/library/1/tag/7/content" to "[$saga]",
        "/v2/library/1/comic/3/fullinfo" to
            """{"num_pages":20,"publisher":"DC","synopsis":"B","volume":"2011","format":"TPB"}""",
        "/v2/library/1/comic/4/fullinfo" to """{"num_pages":20,"publisher":"DC","synopsis":"R","count":"9"}""",
    )

    @BeforeEach
    fun setup() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                responses[request.url.encodedPath]?.let { MockResponse(body = it) } ?: MockResponse(code = 404)
        }
        server.start()
    }

    @AfterEach
    fun tearDown() = server.close()

    @Test
    fun `continue reading starts with the last opened series`() = runTest {
        browse("reading").map { it.title } shouldBe listOf("Robin", "Batman")
    }

    @Test
    fun `continue reading leaves out comics that are still on the first page`() = runTest {
        val opened = comic(id = 5, folder = 12, series = "Saga", number = 1, opened = 300, page = 1)
        responses["/v3/library/1/reading"] = "[$opened,$robin]"
        browse("reading").map { it.title } shouldBe listOf("Robin")
        source.getHome().reading!!.items.map { it.series.title } shouldBe listOf("Robin")
    }

    @Test
    fun `favorites are the comics themselves`() = runTest {
        browse("favorites").map { Triple(it.key, it.title, it.cover) } shouldBe listOf(
            Triple("/library/1/comic/5", "Saga #1", "/v3/library/1/cover/hash5.jpg"),
        )
        responses["/v3/library/1/favs"] = "[]"
        browse("favorites").shouldBeEmpty()
    }

    @Test
    fun `a favorite only has its own issue`() = runTest {
        responses["/v2/library/1/comic/5/fullinfo"] =
            saga.dropLast(1) + ""","num_pages":20,"synopsis":"S","count":"9","current_page":4}"""
        val favorite = browse("favorites").single()

        val update = source.getSeries(favorite, emptyList())

        update.issues.map { it.key to it.name } shouldBe listOf("/library/1/comic/5" to "Saga #1")
        update.series.description shouldBe "S"
        update.series.issueCount shouldBe null
        source.getProgress(favorite, update.issues).map { it.state } shouldBe listOf(ReadingState.OnPage(3))
    }

    @Test
    fun `lists include those in folders but not the empty ones`() = runTest {
        browse("lists").map { Triple(it.key, it.title, it.cover) } shouldBe listOf(
            Triple("/library/1/reading_list/2", "Crossover", "/v3/library/1/cover/hash4.jpg"),
            Triple("/library/1/tag/7", "Best", "/v3/library/1/cover/hash5.jpg"),
        )
    }

    @Test
    fun `a reading list keeps its order`() = runTest {
        val (series, issues) = source.getSeries(SourceSeries("/library/1/reading_list/2", "Crossover"), emptyList())
            .let { it.series to it.issues }

        issues.map { Triple(it.key, it.name, it.sortNumber) } shouldBe listOf(
            Triple("/library/1/comic/4", "Robin #2", 1.0),
            Triple("/library/1/comic/3", "Batman #7", 2.0),
        )
        issues.map { it.number to it.format }.distinct() shouldBe listOf(null to IssueFormat.ISSUE)
        series.publisher shouldBe "DC"
        listOf(series.description, series.startYear, series.issueCount) shouldBe listOf(null, null, null)
    }

    @Test
    fun `the home page has an issue for each series and leaves nothing out`() = runTest {
        val home = source.getHome()

        home.reading!!.items.map { it.series.title to it.issue?.name } shouldBe
            listOf("Robin" to "#2", "Batman" to "#7")
        home.recentlyAdded!!.items.map { it.series.title } shouldBe listOf("Batman", "Robin", "Saga")
        home.libraries.map { Triple(it.listing.key, it.count, it.hasFolders) } shouldBe
            listOf(Triple("/library/1", 3, false))
        listOf(home.everything.count, home.favorites!!.count, home.lists!!.count) shouldBe listOf(3, 1, 2)
        source.browse(home.libraries.single().listing, 1).series.map { it.title } shouldBe
            listOf("Batman", "Robin", "Saga")
    }

    @Test
    fun `a search in a library or folder stays there`() = runTest {
        val other = comic(id = 6, folder = 20, series = "Batman Beyond", number = 1, opened = 0)
        responses["/v2/libraries"] = """[{"id":1,"name":"Comics"},{"id":2,"name":"More"}]"""
        responses["/v3/library/1/folder/1/info"] =
            "[$batman,$robin,$saga]".replace("/Batman/", "/DC/Batman/").replace("/Robin/", "/DC/Robin/")
        responses["/v3/library/2/folder/1/info"] = "[$other]"
        responses["/v3/library/1/search"] = "[]"
        responses["/v3/library/2/search"] = "[]"

        search("Bat", within = null) shouldBe listOf("Batman", "Batman Beyond")
        search("Bat", within = "favorites") shouldBe listOf("Batman", "Batman Beyond")
        search("Bat", within = "/library/2") shouldBe listOf("Batman Beyond")
        search("a", within = "/library/1") shouldBe listOf("Batman", "Saga")
        search("a", within = "/library/1/DC") shouldBe listOf("Batman")
    }

    private suspend fun search(query: String, within: String?) =
        source.search(query, emptyList(), 1, within?.let { Listing(it, "") }).series.map { it.title }

    private suspend fun browse(key: String) = source.browse(source.listings.first { it.key == key }, 1).series

    private fun comic(id: Int, folder: Int, series: String, number: Int, opened: Long, page: Int = 5) =
        """{"type":"comic","id":"$id","parent_id":"$folder","path":"/$series/$number.cbz","hash":"hash$id",""" +
            """"series":"$series","universal_number":"$number","last_time_opened":$opened,"current_page":$page}"""
}
