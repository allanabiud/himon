package tachiyomi.domain.series.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.repository.SeriesRepository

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
