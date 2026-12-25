package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class SetExcludedScanlators(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(seriesId: Long, excludedScanlators: Set<String>) {
        seriesRepository.setExcludedScanlators(seriesId, excludedScanlators)
    }
}
