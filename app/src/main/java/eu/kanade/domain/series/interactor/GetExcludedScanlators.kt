package eu.kanade.domain.series.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.series.repository.SeriesRepository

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
