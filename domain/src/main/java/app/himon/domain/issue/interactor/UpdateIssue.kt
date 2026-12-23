package app.himon.domain.issue.interactor

import app.himon.core.common.util.system.logcat
import app.himon.domain.issue.model.IssueUpdate
import app.himon.domain.issue.repository.IssueRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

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
