package com.allanabiud.himon.domain.updates.model

import com.allanabiud.himon.domain.series.model.SeriesCover
import kotlin.time.Instant

data class UpdatesWithRelations(
    val seriesId: Long,
    val seriesTitle: String,
    val issueId: Long,
    val issueName: String,
    val scanlator: String?,
    val issueUrl: String,
    val read: Boolean,
    val bookmark: Boolean,
    val lastPageRead: Int,
    val sourceId: Long,
    val dateFetch: Instant,
    val coverData: SeriesCover,
)
