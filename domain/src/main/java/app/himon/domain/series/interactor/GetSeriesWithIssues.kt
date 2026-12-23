package app.himon.domain.series.interactor

import app.himon.domain.issue.model.Issue
import app.himon.domain.issue.repository.IssueRepository
import app.himon.domain.series.model.Series
import app.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

@Inject
class GetSeriesWithIssues(
    private val seriesRepository: SeriesRepository,
    private val issueRepository: IssueRepository,
) {

    suspend fun subscribe(id: Long, applyScanlatorFilter: Boolean = false): Flow<Pair<Series, List<Issue>>> {
        return combine(
            seriesRepository.getSeriesByIdAsFlow(id),
            issueRepository.getIssueBySeriesIdAsFlow(id, applyScanlatorFilter),
        ) { series, issues ->
            Pair(series, issues)
        }
    }

    suspend fun awaitSeries(id: Long): Series {
        return seriesRepository.getSeriesById(id)
    }
}
