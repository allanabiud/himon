package com.allanabiud.himon.ui.reader.viewer

import com.allanabiud.himon.ui.reader.model.ReaderIssue
import com.allanabiud.himon.domain.issue.service.calculateIssueGap as domainCalculateIssueGap

fun calculateIssueGap(higherReaderIssue: ReaderIssue?, lowerReaderIssue: ReaderIssue?): Int {
    return domainCalculateIssueGap(
        higherReaderIssue?.issue,
        lowerReaderIssue?.issue,
    )
}
