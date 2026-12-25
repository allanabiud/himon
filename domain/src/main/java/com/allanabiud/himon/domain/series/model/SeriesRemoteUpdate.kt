package com.allanabiud.himon.domain.series.model

import com.allanabiud.himon.source.model.ReadingDirection
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

data class SeriesRemoteUpdate(
    val id: Long,
    val title: String?,
    val creators: List<Creator>,
    val characters: List<String>,
    val teams: List<String>,
    val publisher: String?,
    val startYear: Int?,
    val description: String?,
    val genre: List<String>?,
    val status: Long,
    val thumbnailUrl: String?,
    val issueCount: Int?,
    val readingDirection: ReadingDirection?,
    val memo: JsonObject,
    val initialized: Boolean,
    val coverLastModified: Instant?,
)
