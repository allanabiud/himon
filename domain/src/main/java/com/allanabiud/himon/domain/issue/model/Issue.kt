package com.allanabiud.himon.domain.issue.model

import com.allanabiud.himon.core.common.extensions.EMPTY
import com.allanabiud.himon.source.model.IssueFormat
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

data class Issue(
    val id: Long,
    val seriesId: Long,
    val read: Boolean,
    val bookmark: Boolean,
    val lastPageRead: Int,
    val dateFetch: Instant,
    val sourceOrder: Long,
    val url: String,
    val name: String,
    val dateUpload: Instant?,
    val issueNumber: Double,
    val printedNumber: String?,
    val format: IssueFormat,
    val releaseDate: ReleaseDate?,
    val pageCount: Int?,
    /** From 1 to 5, or 0 without one. */
    val rating: Int,
    val coverUrl: String?,
    val scanlator: String?,
    val memo: JsonObject,
) {
    /** What duplicates of an issue share, like two translations of it. Annuals have their own numbers. */
    val duplicateKey: Pair<IssueFormat, Double>
        get() = format to issueNumber

    val isRecognizedNumber: Boolean
        get() = issueNumber >= 0f

    fun copyFrom(other: Issue): Issue {
        return copy(
            name = other.name,
            url = other.url,
            dateUpload = other.dateUpload,
            issueNumber = other.issueNumber,
            printedNumber = other.printedNumber,
            format = other.format,
            releaseDate = other.releaseDate,
            pageCount = other.pageCount,
            rating = other.rating,
            coverUrl = other.coverUrl,
            scanlator = other.scanlator?.ifBlank { null },
        )
    }

    companion object {
        fun create() = Issue(
            id = -1,
            seriesId = -1,
            read = false,
            bookmark = false,
            lastPageRead = 0,
            dateFetch = Instant.fromEpochMilliseconds(0),
            sourceOrder = 0,
            url = "",
            name = "",
            dateUpload = null,
            issueNumber = -1.0,
            printedNumber = null,
            format = IssueFormat.ISSUE,
            releaseDate = null,
            pageCount = null,
            rating = 0,
            coverUrl = null,
            scanlator = null,
            memo = JsonObject.EMPTY,
        )
    }
}
