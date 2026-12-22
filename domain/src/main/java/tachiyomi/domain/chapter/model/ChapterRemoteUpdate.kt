package tachiyomi.domain.chapter.model

import app.himon.source.model.IssueFormat
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

data class ChapterRemoteUpdate(
    val id: Long,
    val name: String,
    val scanlator: String?,
    val chapterNumber: Double,
    val printedNumber: String?,
    val format: IssueFormat,
    val releaseDate: ReleaseDate?,
    val pageCount: Int?,
    val coverUrl: String?,
    val dateUpload: Instant?,
    val sourceOrder: Long,
    val memo: JsonObject,
)
