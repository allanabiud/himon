package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.domain.issue.model.IssueSummary
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import dev.zacsweers.metro.Inject

@Inject
class GetIssueSummaryBySeriesId(
    private val issueRepository: IssueRepository,
) {

    suspend fun await(seriesId: Long): IssueSummary {
        return issueRepository.getIssueSummaryBySeriesId(seriesId)
    }
}
