package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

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
