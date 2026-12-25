package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesWithIssueCount
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class GetDuplicateLibrarySeries(
    private val seriesRepository: SeriesRepository,
) {

    suspend operator fun invoke(series: Series): List<SeriesWithIssueCount> {
        return seriesRepository.getDuplicateLibrarySeries(series.id, series.title.lowercase())
    }
}
