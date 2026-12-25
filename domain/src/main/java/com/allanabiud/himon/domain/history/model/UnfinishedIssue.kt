package com.allanabiud.himon.domain.history.model

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series

data class UnfinishedIssue(
    val series: Series,
    val issue: Issue,
)
