package com.allanabiud.himon.presentation.history.components

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.allanabiud.himon.domain.history.model.HistoryWithRelations
import kotlin.time.Instant

internal class HistoryWithRelationsProvider : PreviewParameterProvider<HistoryWithRelations> {

    private val simple = HistoryWithRelations(
        id = 1L,
        issueId = 2L,
        seriesId = 3L,
        title = "Test Title",
        issueNumber = 10.2,
        readAt = Instant.fromEpochMilliseconds(1697247357L),
        readDuration = 123L,
        coverData = com.allanabiud.himon.domain.series.model.SeriesCover(
            seriesId = 3L,
            sourceId = 4L,
            isSeriesFavorite = false,
            url = "https://example.com/cover.png",
            lastModified = Instant.fromEpochMilliseconds(5L),
        ),
    )

    private val historyWithoutReadAt = HistoryWithRelations(
        id = 1L,
        issueId = 2L,
        seriesId = 3L,
        title = "Test Title",
        issueNumber = 10.2,
        readAt = null,
        readDuration = 123L,
        coverData = com.allanabiud.himon.domain.series.model.SeriesCover(
            seriesId = 3L,
            sourceId = 4L,
            isSeriesFavorite = false,
            url = "https://example.com/cover.png",
            lastModified = Instant.fromEpochMilliseconds(5L),
        ),
    )

    private val historyWithNegativeIssueNumber = HistoryWithRelations(
        id = 1L,
        issueId = 2L,
        seriesId = 3L,
        title = "Test Title",
        issueNumber = -2.0,
        readAt = Instant.fromEpochMilliseconds(1697247357L),
        readDuration = 123L,
        coverData = com.allanabiud.himon.domain.series.model.SeriesCover(
            seriesId = 3L,
            sourceId = 4L,
            isSeriesFavorite = false,
            url = "https://example.com/cover.png",
            lastModified = Instant.fromEpochMilliseconds(5L),
        ),
    )

    override val values: Sequence<HistoryWithRelations>
        get() = sequenceOf(simple, historyWithoutReadAt, historyWithNegativeIssueNumber)
}
