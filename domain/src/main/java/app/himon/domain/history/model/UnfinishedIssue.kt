package app.himon.domain.history.model

import app.himon.domain.issue.model.Issue
import app.himon.domain.series.model.Series

data class UnfinishedIssue(
    val series: Series,
    val issue: Issue,
)
