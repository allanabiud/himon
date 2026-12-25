package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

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
