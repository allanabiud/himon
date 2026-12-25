package com.allanabiud.himon.ui.reader.viewer

import com.allanabiud.himon.ui.reader.model.IssueTransition
import com.allanabiud.himon.ui.reader.model.ReaderIssue
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.ui.reader.model.ViewerIssues

/**
 * The items of a viewer for [issues], top to bottom: the previous issue's pages, its transition, [currentPages],
 * then the next transition and issue's pages, so moving between issues is seamless. A transition is left out
 * when its issue is loaded and adjacent, unless [forceTransition].
 */
fun viewerItems(
    issues: ViewerIssues,
    forceTransition: Boolean,
    currentPages: List<ReaderPage>? = issues.currIssue.pages,
): MutableList<Any> {
    val items = mutableListOf<Any>()

    // Forces issue transition if there is missing issues
    val prevHasMissingIssues = calculateIssueGap(issues.currIssue, issues.prevIssue) > 0
    val nextHasMissingIssues = calculateIssueGap(issues.nextIssue, issues.currIssue) > 0

    // Add previous issue pages and transition
    issues.prevIssue?.pages?.let(items::addAll)

    // Skip transition page if the issue is loaded & current page is not a transition page
    if (prevHasMissingIssues || forceTransition || issues.prevIssue?.state !is ReaderIssue.State.Loaded) {
        items.add(IssueTransition.Prev(issues.currIssue, issues.prevIssue))
    }

    // Add current issue.
    currentPages?.let(items::addAll)

    // Add next issue transition and pages.
    if (nextHasMissingIssues || forceTransition || issues.nextIssue?.state !is ReaderIssue.State.Loaded) {
        items.add(IssueTransition.Next(issues.currIssue, issues.nextIssue))
    }

    issues.nextIssue?.pages?.let(items::addAll)

    return items
}
