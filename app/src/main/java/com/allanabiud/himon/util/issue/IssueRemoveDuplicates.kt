package com.allanabiud.himon.util.issue

import com.allanabiud.himon.domain.issue.model.Issue

/**
 * Returns a copy of the list with duplicate issues removed
 */
fun List<Issue>.removeDuplicates(currentIssue: Issue): List<Issue> {
    return groupBy { it.duplicateKey }
        .map { (_, issues) ->
            issues.find { it.id == currentIssue.id }
                ?: issues.find { it.scanlator == currentIssue.scanlator }
                ?: issues.first()
        }
}
