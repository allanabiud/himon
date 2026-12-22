package tachiyomi.domain.issue.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.issue.model.IssueSummary
import tachiyomi.domain.issue.repository.IssueRepository

@Inject
class GetIssueSummaryBySeriesId(
    private val issueRepository: IssueRepository,
) {

    suspend fun await(seriesId: Long): IssueSummary {
        return issueRepository.getIssueSummaryBySeriesId(seriesId)
    }
}
