package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class ResetViewerFlags(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(): Boolean {
        return seriesRepository.resetViewerFlags()
    }
}
