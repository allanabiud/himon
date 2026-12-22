package mihon.domain.source.models

import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.series.model.Series

data class RemoteSeriesUpdate(
    val series: Series,
    val newIssues: List<Issue>,
)
