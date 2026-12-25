package com.allanabiud.himon.domain.history.model

import com.allanabiud.himon.domain.series.model.SeriesCover
import kotlin.time.Instant

data class HistoryWithRelations(
    val id: Long,
    val issueId: Long,
    val seriesId: Long,
    val title: String,
    val issueNumber: Double,
    val readAt: Instant?,
    val readDuration: Long,
    val coverData: SeriesCover,
)
