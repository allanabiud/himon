package com.allanabiud.himon.domain.category.interactor

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.series.repository.SeriesRepository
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
