package com.allanabiud.himon.domain.issue.model

import com.allanabiud.himon.source.model.IssueFormat
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

data class IssueRemoteUpdate(
    val id: Long,
    val name: String,
    val scanlator: String?,
    val issueNumber: Double,
    val printedNumber: String?,
    val format: IssueFormat,
    val releaseDate: ReleaseDate?,
    val pageCount: Int?,
    val rating: Int,
    val coverUrl: String?,
    val dateUpload: Instant?,
    val sourceOrder: Long,
    val memo: JsonObject,
)
