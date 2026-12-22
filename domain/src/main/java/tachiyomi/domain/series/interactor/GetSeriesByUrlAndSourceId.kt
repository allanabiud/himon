package tachiyomi.domain.series.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.repository.SeriesRepository

@Inject
class GetSeriesByUrlAndSourceId(
    private val seriesRepository: SeriesRepository,
) {
    suspend fun await(url: String, sourceId: Long): Series? {
        return seriesRepository.getSeriesByUrlAndSourceId(url, sourceId)
    }
}
