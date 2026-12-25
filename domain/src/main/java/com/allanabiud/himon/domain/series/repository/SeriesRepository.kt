package com.allanabiud.himon.domain.series.repository

import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesRemoteUpdate
import com.allanabiud.himon.domain.series.model.SeriesUpdate
import com.allanabiud.himon.domain.series.model.SeriesWithIssueCount
import kotlinx.coroutines.flow.Flow

interface SeriesRepository {

    suspend fun getSeriesById(id: Long): Series

    fun getSeriesByIdAsFlow(id: Long): Flow<Series>

    suspend fun getSeriesByUrlAndSourceId(url: String, sourceId: Long): Series?

    fun getSeriesByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Series?>

    suspend fun getFavorites(): List<Series>

    suspend fun getReadSeriesNotInLibrary(): List<Series>

    suspend fun getLibrarySeries(): List<LibrarySeries>

    fun getLibrarySeriesAsFlow(): Flow<List<LibrarySeries>>

    fun getFavoritesBySourceId(sourceId: Long): Flow<List<Series>>

    suspend fun getDuplicateLibrarySeries(id: Long, title: String): List<SeriesWithIssueCount>

    suspend fun resetViewerFlags(): Boolean

    suspend fun deleteNonLibrarySeries(sourceIds: List<Long>, keepReadSeries: Boolean)

    suspend fun setSeriesCategories(seriesId: Long, categoryIds: List<Long>)

    suspend fun getExcludedScanlators(seriesId: Long): Set<String>

    suspend fun getExcludedScanlatorsBySeriesIds(seriesIds: List<Long>): Map<Long, List<String>>

    fun getExcludedScanlatorsAsFlow(seriesId: Long): Flow<Set<String>>

    suspend fun setExcludedScanlators(seriesId: Long, excludedScanlators: Set<String>)

    suspend fun update(update: SeriesUpdate): Boolean

    suspend fun updateRemote(update: SeriesRemoteUpdate): Boolean

    suspend fun updateAll(seriesUpdates: List<SeriesUpdate>): Boolean

    suspend fun insertNetworkSeries(series: List<Series>): List<Series>
}
