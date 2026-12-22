package tachiyomi.domain.backup.model

import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.series.model.Series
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
