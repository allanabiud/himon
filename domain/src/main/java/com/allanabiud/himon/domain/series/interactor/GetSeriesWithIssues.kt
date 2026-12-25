package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.repository.SeriesRepository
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
