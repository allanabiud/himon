package tachiyomi.domain.issue.interactor

import dev.zacsweers.metro.Inject
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.issue.repository.IssueRepository

@Inject
class GetBookmarkedIssuesBySeriesId(
    private val issueRepository: IssueRepository,
) {

    suspend fun await(seriesId: Long): List<Issue> {
        return try {
            issueRepository.getBookmarkedIssuesBySeriesId(seriesId)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            emptyList()
        }
    }
}
