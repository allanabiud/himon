package com.allanabiud.himon.source

import com.allanabiud.himon.source.model.Filter
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.source.model.Page
import com.allanabiud.himon.source.model.SeriesPage
import com.allanabiud.himon.source.model.SeriesUpdate
import com.allanabiud.himon.source.model.Shelf
import com.allanabiud.himon.source.model.SourceHome
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Test

class SourceTest {

    private val source = MinimalSource()

    @Test
    fun `a source only has to implement loading`() = runBlocking<Unit> {
        source.getFilters().shouldBeEmpty()
        source.getWebUrl(SourceSeries("1", "Saga")) shouldBe null
        source.imageRequest("http://server/cover.jpg").url.toString() shouldBe "http://server/cover.jpg"
    }

    private class MinimalSource : Source() {
        override val id = 1L
        override val name = "Minimal"
        override val client = OkHttpClient()
        override val listings = listOf(Listing("all", "All"))
        override suspend fun getHome() = SourceHome(everything = Shelf(listings.first(), count = 0))
        override suspend fun browse(listing: Listing, page: Int) = SeriesPage(emptyList(), hasNextPage = false)
        override suspend fun search(query: String, filters: List<Filter>, page: Int, within: Listing?) =
            SeriesPage(emptyList(), hasNextPage = false)
        override suspend fun getSeries(series: SourceSeries, known: List<SourceIssue>) = SeriesUpdate(series, known)
        override suspend fun getPages(issue: SourceIssue) = emptyList<Page>()
    }
}
