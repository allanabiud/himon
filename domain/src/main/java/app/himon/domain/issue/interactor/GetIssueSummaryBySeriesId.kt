package app.himon.domain.issue.interactor

import app.himon.domain.issue.model.IssueSummary
import app.himon.domain.issue.repository.IssueRepository
import dev.zacsweers.metro.Inject

@Inject
class GetIssueSummaryBySeriesId(
    private val issueRepository: IssueRepository,
) {

    suspend fun await(seriesId: Long): IssueSummary {
        return issueRepository.getIssueSummaryBySeriesId(seriesId)
    }
}
