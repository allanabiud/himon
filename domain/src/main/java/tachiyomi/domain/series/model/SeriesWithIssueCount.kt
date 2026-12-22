package tachiyomi.domain.series.model

data class SeriesWithIssueCount(
    val series: Series,
    val issueCount: Long,
)
