package com.allanabiud.himon.domain.issue.service

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.source.model.IssueFormat
import kotlin.math.floor

/** Annuals, collections and the like are numbered on their own, so they say nothing about missing issues. */
fun List<Issue>.missingIssuesCount(): Int =
    filter { it.format == IssueFormat.ISSUE }.map { it.issueNumber }.countMissing()

private fun List<Double>.countMissing(): Int {
    if (this.isEmpty()) {
        return 0
    }

    val issues = this
        // Ignore unknown issue numbers
        .filterNot { it == -1.0 }
        // Convert to integers, as we cannot check if 16.5 is missing
        .map(Double::toInt)
        // Only keep unique issues so that -1 or 16 are not counted multiple times
        .distinct()
        .sorted()

    if (issues.isEmpty()) {
        return 0
    }

    var missingIssuesCount = 0
    var previousIssue = 0 // The actual issue number, not the array index

    // We go from 0 to lastIssue - Make sure to use the current index instead of the value
    for (i in issues.indices) {
        val currentIssue = issues[i]
        if (currentIssue > previousIssue + 1) {
            // Add the amount of missing issues
            missingIssuesCount += currentIssue - previousIssue - 1
        }
        previousIssue = currentIssue
    }

    return missingIssuesCount
}

fun calculateIssueGap(higherIssue: Issue?, lowerIssue: Issue?): Int {
    if (higherIssue == null || lowerIssue == null) return 0
    if (!higherIssue.isRecognizedNumber || !lowerIssue.isRecognizedNumber) return 0
    if (higherIssue.format != IssueFormat.ISSUE || lowerIssue.format != IssueFormat.ISSUE) return 0
    return calculateIssueGap(higherIssue.issueNumber, lowerIssue.issueNumber)
}

fun calculateIssueGap(higherIssueNumber: Double, lowerIssueNumber: Double): Int {
    if (higherIssueNumber < 0.0 || lowerIssueNumber < 0.0) return 0
    return floor(higherIssueNumber).toInt() - floor(lowerIssueNumber).toInt() - 1
}
