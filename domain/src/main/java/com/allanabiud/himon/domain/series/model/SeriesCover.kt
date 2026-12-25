package com.allanabiud.himon.domain.series.model

import kotlin.time.Instant

/**
 * Contains the required data for SeriesCoverFetcher
 */
data class SeriesCover(
    val seriesId: Long,
    val sourceId: Long,
    val isSeriesFavorite: Boolean,
    val url: String?,
    val lastModified: Instant?,
)

fun Series.asSeriesCover(): SeriesCover {
    return SeriesCover(
        seriesId = id,
        sourceId = source,
        isSeriesFavorite = favorite,
        url = thumbnailUrl,
        lastModified = coverLastModified,
    )
}
