package eu.kanade.tachiyomi.ui.reader.viewer

import eu.kanade.tachiyomi.ui.reader.model.ReaderIssue
import tachiyomi.domain.issue.service.calculateIssueGap as domainCalculateIssueGap

fun calculateIssueGap(higherReaderIssue: ReaderIssue?, lowerReaderIssue: ReaderIssue?): Int {
    return domainCalculateIssueGap(
        higherReaderIssue?.issue,
        lowerReaderIssue?.issue,
    )
}
