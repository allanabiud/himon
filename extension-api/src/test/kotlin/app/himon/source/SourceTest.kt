package app.himon.source

import app.himon.source.model.Filter
import app.himon.source.model.Listing
import app.himon.source.model.Page
import app.himon.source.model.SeriesPage
import app.himon.source.model.SeriesUpdate
import app.himon.source.model.SourceIssue
import app.himon.source.model.SourceSeries
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Test

class SourceTest {

    private val appClient = OkHttpClient()
    private val source = MinimalSource(mockk { every { client } returns appClient })

    @Test
    fun `a source only has to implement loading`() = runBlocking<Unit> {
        source.client shouldBe appClient
        source.getFilters().shouldBeEmpty()
        source.settings.shouldBeEmpty()
        source.getWebUrl(SourceSeries("1", "Saga")) shouldBe null
        source.imageRequest("http://server/cover.jpg").url.toString() shouldBe "http://server/cover.jpg"
    }

    private class MinimalSource(context: SourceContext) : Source(context) {
        override val id = 1L
        override val name = "Minimal"
        override val listings = listOf(Listing("all", "All"))
        override suspend fun browse(listing: Listing, page: Int) = SeriesPage(emptyList(), hasNextPage = false)
        override suspend fun search(query: String, filters: List<Filter>, page: Int) =
            SeriesPage(emptyList(), hasNextPage = false)
        override suspend fun getSeries(series: SourceSeries, known: List<SourceIssue>) = SeriesUpdate(series, known)
        override suspend fun getPages(issue: SourceIssue) = emptyList<Page>()
    }
}
