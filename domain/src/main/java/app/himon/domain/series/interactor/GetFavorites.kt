package app.himon.domain.series.interactor

import app.himon.domain.series.model.Series
import app.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
class GetFavorites(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(): List<Series> {
        return seriesRepository.getFavorites()
    }

    fun subscribe(sourceId: Long): Flow<List<Series>> {
        return seriesRepository.getFavoritesBySourceId(sourceId)
    }
}
