package tachiyomi.domain.issue.interactor

import dev.zacsweers.metro.Inject
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.issue.repository.IssueRepository

@Inject
class GetIssue(
    private val issueRepository: IssueRepository,
) {

    suspend fun await(id: Long): Issue? {
        return try {
            issueRepository.getIssueById(id)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            null
        }
    }

    suspend fun await(url: String, seriesId: Long): Issue? {
        return try {
            issueRepository.getIssueByUrlAndSeriesId(url, seriesId)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            null
        }
    }
}
