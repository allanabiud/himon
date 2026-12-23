package app.himon.domain.issue.interactor

import app.himon.domain.issue.model.Issue
import app.himon.domain.issue.model.IssueUpdate
import app.himon.domain.issue.repository.IssueRepository
import app.himon.domain.source.model.toSourceIssue
import app.himon.source.IssueRating
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Inject
class RateIssue(
    private val issueRepository: IssueRepository,
) {

    /**
     * The rating belongs to the source, so nothing changes if it can't be saved there.
     *
     * @param rating from 1 to 5, or 0 to remove it.
     */
    suspend fun await(source: IssueRating, issue: Issue, rating: Int) {
        // On IO as extensions may block on the network
        withContext(Dispatchers.IO) { source.setRating(issue.toSourceIssue(), rating.takeIf { it > 0 }) }
        issueRepository.update(IssueUpdate(issue.id) { this.rating = rating })
    }
}
