package tachiyomi.domain.category.interactor

import dev.zacsweers.metro.Inject
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.series.repository.SeriesRepository

@Inject
class SetSeriesCategories(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(seriesId: Long, categoryIds: List<Long>) {
        try {
            seriesRepository.setSeriesCategories(seriesId, categoryIds)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
        }
    }
}
