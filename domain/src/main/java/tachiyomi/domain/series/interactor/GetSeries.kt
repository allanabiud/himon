package tachiyomi.domain.series.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.repository.SeriesRepository

@Inject
class GetSeries(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(id: Long): Series? {
        return try {
            seriesRepository.getSeriesById(id)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            null
        }
    }

    fun subscribe(id: Long): Flow<Series> {
        return seriesRepository.getSeriesByIdAsFlow(id)
    }

    fun subscribe(url: String, sourceId: Long): Flow<Series?> {
        return seriesRepository.getSeriesByUrlAndSourceIdAsFlow(url, sourceId)
    }
}
