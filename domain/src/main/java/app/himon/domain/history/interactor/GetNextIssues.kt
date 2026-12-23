package app.himon.domain.history.interactor

import app.himon.domain.history.repository.HistoryRepository
import app.himon.domain.issue.interactor.GetIssuesBySeriesId
import app.himon.domain.issue.model.Issue
import app.himon.domain.issue.service.getIssueSort
import app.himon.domain.series.interactor.GetSeries
import dev.zacsweers.metro.Inject
import kotlin.math.max

@Inject
class GetNextIssues(
    private val getIssuesBySeriesId: GetIssuesBySeriesId,
    private val getSeries: GetSeries,
    private val historyRepository: HistoryRepository,
) {

    suspend fun await(onlyUnread: Boolean = true): List<Issue> {
        val history = historyRepository.getLastHistory() ?: return emptyList()
        return await(history.seriesId, history.issueId, onlyUnread)
    }

    suspend fun await(seriesId: Long, onlyUnread: Boolean = true): List<Issue> {
        val series = getSeries.await(seriesId) ?: return emptyList()
        val issues = getIssuesBySeriesId.await(seriesId, applyScanlatorFilter = true)
            .sortedWith(getIssueSort(series, sortDescending = false))

        return if (onlyUnread) {
            issues.filterNot { it.read }
        } else {
            issues
        }
    }

    suspend fun await(
        seriesId: Long,
        fromIssueId: Long,
        onlyUnread: Boolean = true,
    ): List<Issue> {
        val issues = await(seriesId, onlyUnread)
        val currIssueIndex = issues.indexOfFirst { it.id == fromIssueId }
        val nextIssues = issues.subList(max(0, currIssueIndex), issues.size)

        if (onlyUnread) {
            return nextIssues
        }

        // The "next issue" is either:
        // - The current issue if it isn't completely read
        // - The issues after the current issue if the current one is completely read
        val fromIssue = issues.getOrNull(currIssueIndex)
        return if (fromIssue != null && !fromIssue.read) {
            nextIssues
        } else {
            nextIssues.drop(1)
        }
    }
}
