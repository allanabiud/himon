package com.allanabiud.himon.domain.source.models

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series

data class RemoteSeriesUpdate(
    val series: Series,
    val newIssues: List<Issue>,
)
