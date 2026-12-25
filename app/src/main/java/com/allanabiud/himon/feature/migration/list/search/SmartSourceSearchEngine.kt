package com.allanabiud.himon.feature.migration.list.search

import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.toSeries
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.model.SourceSeries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmartSourceSearchEngine(extraSearchParams: String?) : BaseSmartSearchEngine<SourceSeries>(extraSearchParams) {

    override fun getTitle(result: SourceSeries) = result.title

    suspend fun regularSearch(source: Source, title: String): Series? {
        return regularSearch(makeSearchAction(source), title).let {
            it?.toSeries(source.id)
        }
    }

    suspend fun deepSearch(source: Source, title: String): Series? {
        return deepSearch(makeSearchAction(source), title).let {
            it?.toSeries(source.id)
        }
    }

    // Extensions may block on the network
    private fun makeSearchAction(source: Source): SearchAction<SourceSeries> = { query ->
        withContext(Dispatchers.IO) { source.search(query, source.getFilters(), 1).series }
    }
}
