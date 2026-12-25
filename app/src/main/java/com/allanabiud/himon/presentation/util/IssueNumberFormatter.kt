package com.allanabiud.himon.presentation.util

import com.allanabiud.himon.domain.issue.model.Issue
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

private val formatter = DecimalFormat(
    "#.###",
    DecimalFormatSymbols().apply { decimalSeparator = '.' },
)

fun formatIssueNumber(issueNumber: Double): String {
    return formatter.format(issueNumber)
}

/** As printed, or what was made out of the name. */
fun formatIssueNumber(issue: Issue): String =
    issue.printedNumber ?: formatIssueNumber(issue.issueNumber)
