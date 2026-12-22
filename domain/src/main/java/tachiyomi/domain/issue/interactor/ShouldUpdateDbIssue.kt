package tachiyomi.domain.issue.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.issue.model.Issue

@Inject
class ShouldUpdateDbIssue {

    fun await(dbIssue: Issue, sourceIssue: Issue): Boolean {
        return dbIssue.scanlator != sourceIssue.scanlator ||
            dbIssue.name != sourceIssue.name ||
            dbIssue.dateUpload != sourceIssue.dateUpload ||
            dbIssue.issueNumber != sourceIssue.issueNumber ||
            dbIssue.printedNumber != sourceIssue.printedNumber ||
            dbIssue.format != sourceIssue.format ||
            dbIssue.releaseDate != sourceIssue.releaseDate ||
            dbIssue.pageCount != sourceIssue.pageCount ||
            dbIssue.coverUrl != sourceIssue.coverUrl ||
            dbIssue.sourceOrder != sourceIssue.sourceOrder ||
            dbIssue.memo != sourceIssue.memo
    }
}
