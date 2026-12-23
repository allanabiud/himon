package app.himon.domain.series.interactor

import app.himon.domain.series.model.Series
import app.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class GetSeriesByUrlAndSourceId(
    private val seriesRepository: SeriesRepository,
) {
    suspend fun await(url: String, sourceId: Long): Series? {
        return seriesRepository.getSeriesByUrlAndSourceId(url, sourceId)
    }
}
