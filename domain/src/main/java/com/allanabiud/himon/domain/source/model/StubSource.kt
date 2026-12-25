package com.allanabiud.himon.domain.source.model

import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.model.Filter
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.source.model.Page
import com.allanabiud.himon.source.model.SeriesPage
import com.allanabiud.himon.source.model.SeriesUpdate
import com.allanabiud.himon.source.model.SourceHome
import com.allanabiud.himon.source.model.SourceIssue
import com.allanabiud.himon.source.model.SourceSeries
import okhttp3.OkHttpClient

/**
 * Stands for a source that isn't in Himon, such as a server that was removed.
 */
data class StubSource(
    override val id: Long,
    override val language: String,
    override val name: String,
) : Source() {

    override val client: OkHttpClient
        get() = throw SourceNotFoundException()

    override val listings: List<Listing> = emptyList()

    override suspend fun getHome(): SourceHome = throw SourceNotFoundException()

    override suspend fun browse(listing: Listing, page: Int): SeriesPage = throw SourceNotFoundException()

    override suspend fun search(query: String, filters: List<Filter>, page: Int, within: Listing?): SeriesPage =
        throw SourceNotFoundException()

    override suspend fun getSeries(series: SourceSeries, known: List<SourceIssue>): SeriesUpdate =
        throw SourceNotFoundException()

    override suspend fun getPages(issue: SourceIssue): List<Page> = throw SourceNotFoundException()

    companion object {
        fun from(source: Source): StubSource {
            return StubSource(id = source.id, language = source.language, name = source.name)
        }
    }
}

class SourceNotFoundException : Exception()
