package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class NetworkToLocalSeries(
    private val seriesRepository: SeriesRepository,
) {

    suspend operator fun invoke(series: Series): Series {
        return invoke(listOf(series)).single()
    }

    suspend operator fun invoke(series: List<Series>): List<Series> {
        return seriesRepository.insertNetworkSeries(series)
    }
}
