package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
class GetFavorites(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(): List<Series> {
        return seriesRepository.getFavorites()
    }

    fun subscribe(sourceId: Long): Flow<List<Series>> {
        return seriesRepository.getFavoritesBySourceId(sourceId)
    }
}
