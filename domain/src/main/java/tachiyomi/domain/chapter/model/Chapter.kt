package tachiyomi.domain.chapter.model

import app.himon.source.model.IssueFormat
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import kotlin.time.Instant

data class Chapter(
    val id: Long,
    val mangaId: Long,
    val read: Boolean,
    val bookmark: Boolean,
    val lastPageRead: Int,
    val dateFetch: Instant,
    val sourceOrder: Long,
    val url: String,
    val name: String,
    val dateUpload: Instant?,
    val chapterNumber: Double,
    val printedNumber: String?,
    val format: IssueFormat,
    val releaseDate: ReleaseDate?,
    val pageCount: Int?,
    val coverUrl: String?,
    val scanlator: String?,
    val memo: JsonObject,
) {
    /** What duplicates of an issue share, like two translations of it. Annuals have their own numbers. */
    val duplicateKey: Pair<IssueFormat, Double>
        get() = format to chapterNumber

    val isRecognizedNumber: Boolean
        get() = chapterNumber >= 0f

    fun copyFrom(other: Chapter): Chapter {
        return copy(
            name = other.name,
            url = other.url,
            dateUpload = other.dateUpload,
            chapterNumber = other.chapterNumber,
            printedNumber = other.printedNumber,
            format = other.format,
            releaseDate = other.releaseDate,
            pageCount = other.pageCount,
            coverUrl = other.coverUrl,
            scanlator = other.scanlator?.ifBlank { null },
        )
    }

    companion object {
        fun create() = Chapter(
            id = -1,
            mangaId = -1,
            read = false,
            bookmark = false,
            lastPageRead = 0,
            dateFetch = Instant.fromEpochMilliseconds(0),
            sourceOrder = 0,
            url = "",
            name = "",
            dateUpload = null,
            chapterNumber = -1.0,
            printedNumber = null,
            format = IssueFormat.ISSUE,
            releaseDate = null,
            pageCount = null,
            coverUrl = null,
            scanlator = null,
            memo = JsonObject.EMPTY,
        )
    }
}
