package eu.kanade.domain.series.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.series.repository.SeriesRepository

@Inject
class SetExcludedScanlators(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(seriesId: Long, excludedScanlators: Set<String>) {
        seriesRepository.setExcludedScanlators(seriesId, excludedScanlators)
    }
}
