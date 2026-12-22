package mihon.feature.migration.list.search

import app.himon.source.Source
import app.himon.source.model.SourceSeries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.toManga

class SmartSourceSearchEngine(extraSearchParams: String?) : BaseSmartSearchEngine<SourceSeries>(extraSearchParams) {

    override fun getTitle(result: SourceSeries) = result.title

    suspend fun regularSearch(source: Source, title: String): Manga? {
        return regularSearch(makeSearchAction(source), title).let {
            it?.toManga(source.id)
        }
    }

    suspend fun deepSearch(source: Source, title: String): Manga? {
        return deepSearch(makeSearchAction(source), title).let {
            it?.toManga(source.id)
        }
    }

    // Extensions may block on the network
    private fun makeSearchAction(source: Source): SearchAction<SourceSeries> = { query ->
        withContext(Dispatchers.IO) { source.search(query, source.getFilters(), 1).series }
    }
}
