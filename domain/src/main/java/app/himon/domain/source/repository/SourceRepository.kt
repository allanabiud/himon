package app.himon.domain.source.repository

import androidx.paging.PagingSource
import app.himon.domain.series.model.Series
import app.himon.domain.source.model.Source
import app.himon.domain.source.model.SourceWithCount
import app.himon.source.model.Filter
import app.himon.source.model.Listing
import kotlinx.coroutines.flow.Flow

typealias SourcePagingSource = PagingSource<Long, Series>

interface SourceRepository {

    fun getSources(): Flow<List<Source>>

    fun getOnlineSources(): Flow<List<Source>>

    fun getSourcesWithFavoriteCount(): Flow<List<Pair<Source, Long>>>

    fun getSourcesWithNonLibrarySeries(): Flow<List<SourceWithCount>>

    fun search(sourceId: Long, query: String, filters: List<Filter>): SourcePagingSource

    fun browse(sourceId: Long, listing: Listing): SourcePagingSource
}
