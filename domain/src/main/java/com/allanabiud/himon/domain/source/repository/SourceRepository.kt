package com.allanabiud.himon.domain.source.repository

import androidx.paging.PagingSource
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.domain.source.model.SourceWithCount
import com.allanabiud.himon.source.model.Filter
import com.allanabiud.himon.source.model.Listing
import kotlinx.coroutines.flow.Flow

typealias SourcePagingSource = PagingSource<Long, Series>

interface SourceRepository {

    fun getSources(): Flow<List<Source>>

    fun getOnlineSources(): Flow<List<Source>>

    fun getSourcesWithFavoriteCount(): Flow<List<Pair<Source, Long>>>

    fun getSourcesWithNonLibrarySeries(): Flow<List<SourceWithCount>>

    fun search(sourceId: Long, query: String, filters: List<Filter>, within: Listing?): SourcePagingSource

    fun browse(sourceId: Long, listing: Listing): SourcePagingSource
}
