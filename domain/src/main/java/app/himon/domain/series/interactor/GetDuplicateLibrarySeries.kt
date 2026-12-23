package app.himon.domain.series.interactor

import app.himon.domain.series.model.Series
import app.himon.domain.series.model.SeriesWithIssueCount
import app.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class GetDuplicateLibrarySeries(
    private val seriesRepository: SeriesRepository,
) {

    suspend operator fun invoke(series: Series): List<SeriesWithIssueCount> {
        return seriesRepository.getDuplicateLibrarySeries(series.id, series.title.lowercase())
    }
}
