package tachiyomi.domain.issue.interactor

import dev.zacsweers.metro.Inject
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.issue.repository.IssueRepository

@Inject
class GetIssuesBySeriesId(
    private val issueRepository: IssueRepository,
) {

    suspend fun await(seriesId: Long, applyScanlatorFilter: Boolean = false): List<Issue> {
        return try {
            issueRepository.getIssueBySeriesId(seriesId, applyScanlatorFilter)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            emptyList()
        }
    }
}
