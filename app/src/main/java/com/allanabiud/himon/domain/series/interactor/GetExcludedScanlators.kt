package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
class GetExcludedScanlators(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(seriesId: Long): Set<String> {
        return seriesRepository.getExcludedScanlators(seriesId)
    }

    fun subscribe(seriesId: Long): Flow<Set<String>> {
        return seriesRepository.getExcludedScanlatorsAsFlow(seriesId)
    }
}
