package com.allanabiud.himon.domain.backup.model

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series
import kotlin.time.Instant

data class RestoredSeries(
    val series: Series,
    val issues: List<Issue>,
    val categoryIds: List<Long>,
    val history: List<RestoredHistory>,
    val excludedScanlators: List<String>,
)

data class RestoredHistory(
    val issueUrl: String,
    val readAt: Instant?,
    val readDuration: Long,
)
