package app.himon.domain.series.interactor

import app.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class ResetViewerFlags(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(): Boolean {
        return seriesRepository.resetViewerFlags()
    }
}
