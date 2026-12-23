package app.himon.domain.category.interactor

import app.himon.core.common.util.system.logcat
import app.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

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
