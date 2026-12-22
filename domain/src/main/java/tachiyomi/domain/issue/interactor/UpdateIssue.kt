package tachiyomi.domain.issue.interactor

import dev.zacsweers.metro.Inject
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.issue.model.IssueUpdate
import tachiyomi.domain.issue.repository.IssueRepository

@Inject
class UpdateIssue(
    private val issueRepository: IssueRepository,
) {

    suspend fun await(issueUpdate: IssueUpdate) {
        try {
            issueRepository.update(issueUpdate)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
        }
    }

    suspend fun awaitAll(issueUpdates: List<IssueUpdate>) {
        try {
            issueRepository.updateAll(issueUpdates)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
        }
    }
}
