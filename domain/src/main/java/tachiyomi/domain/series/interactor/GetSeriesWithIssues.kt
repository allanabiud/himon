package tachiyomi.domain.series.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.issue.repository.IssueRepository
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.repository.SeriesRepository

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
