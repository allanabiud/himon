package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.domain.issue.model.Issue
import dev.zacsweers.metro.Inject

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
            (sourceIssue.pageCount != null && dbIssue.pageCount != sourceIssue.pageCount) ||
            dbIssue.rating != sourceIssue.rating ||
            dbIssue.coverUrl != sourceIssue.coverUrl ||
            dbIssue.sourceOrder != sourceIssue.sourceOrder ||
            dbIssue.memo != sourceIssue.memo
    }
}
