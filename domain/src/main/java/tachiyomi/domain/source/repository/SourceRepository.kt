package tachiyomi.domain.source.repository

import androidx.paging.PagingSource
import app.himon.source.model.Filter
import app.himon.source.model.Listing
import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.source.model.Source
import tachiyomi.domain.source.model.SourceWithCount

typealias SourcePagingSource = PagingSource<Long, Manga>

interface SourceRepository {

    fun getSources(): Flow<List<Source>>

    fun getOnlineSources(): Flow<List<Source>>

    fun getSourcesWithFavoriteCount(): Flow<List<Pair<Source, Long>>>

    fun getSourcesWithNonLibraryManga(): Flow<List<SourceWithCount>>

    fun search(sourceId: Long, query: String, filters: List<Filter>): SourcePagingSource

    fun browse(sourceId: Long, listing: Listing): SourcePagingSource
}
