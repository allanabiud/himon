package app.himon.domain.source.models

import app.himon.domain.issue.model.Issue
import app.himon.domain.series.model.Series

data class RemoteSeriesUpdate(
    val series: Series,
    val newIssues: List<Issue>,
)
