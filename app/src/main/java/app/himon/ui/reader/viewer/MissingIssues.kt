package app.himon.ui.reader.viewer

import app.himon.ui.reader.model.ReaderIssue
import app.himon.domain.issue.service.calculateIssueGap as domainCalculateIssueGap

fun calculateIssueGap(higherReaderIssue: ReaderIssue?, lowerReaderIssue: ReaderIssue?): Int {
    return domainCalculateIssueGap(
        higherReaderIssue?.issue,
        lowerReaderIssue?.issue,
    )
}
