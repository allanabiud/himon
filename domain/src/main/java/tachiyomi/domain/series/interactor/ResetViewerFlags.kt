package tachiyomi.domain.series.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.series.repository.SeriesRepository

@Inject
class ResetViewerFlags(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(): Boolean {
        return seriesRepository.resetViewerFlags()
    }
}
