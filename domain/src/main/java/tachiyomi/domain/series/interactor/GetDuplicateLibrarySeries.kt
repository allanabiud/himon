package tachiyomi.domain.series.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.model.SeriesWithIssueCount
import tachiyomi.domain.series.repository.SeriesRepository

@Inject
class GetDuplicateLibrarySeries(
    private val seriesRepository: SeriesRepository,
) {

    suspend operator fun invoke(series: Series): List<SeriesWithIssueCount> {
        return seriesRepository.getDuplicateLibrarySeries(series.id, series.title.lowercase())
    }
}
