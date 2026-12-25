package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class GetSeriesByUrlAndSourceId(
    private val seriesRepository: SeriesRepository,
) {
    suspend fun await(url: String, sourceId: Long): Series? {
        return seriesRepository.getSeriesByUrlAndSourceId(url, sourceId)
    }
}
