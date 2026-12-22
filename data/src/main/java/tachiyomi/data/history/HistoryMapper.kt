package tachiyomi.data.history

import tachiyomi.domain.history.model.History
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.series.model.SeriesCover
import kotlin.time.Instant

object HistoryMapper {
    fun mapHistory(
        id: Long,
        issueId: Long,
        readAt: Instant?,
        readDuration: Long,
    ): History = History(
        id = id,
        issueId = issueId,
        readAt = readAt,
        readDuration = readDuration,
    )

    fun mapHistoryWithRelations(
        historyId: Long,
        seriesId: Long,
        issueId: Long,
        title: String,
        thumbnailUrl: String?,
        sourceId: Long,
        isFavorite: Boolean,
        coverLastModified: Instant?,
        issueNumber: Double,
        readAt: Instant?,
        readDuration: Long,
    ): HistoryWithRelations = HistoryWithRelations(
        id = historyId,
        issueId = issueId,
        seriesId = seriesId,
        title = title,
        issueNumber = issueNumber,
        readAt = readAt,
        readDuration = readDuration,
        coverData = SeriesCover(
            seriesId = seriesId,
            sourceId = sourceId,
            isSeriesFavorite = isFavorite,
            url = thumbnailUrl,
            lastModified = coverLastModified,
        ),
    )
}
