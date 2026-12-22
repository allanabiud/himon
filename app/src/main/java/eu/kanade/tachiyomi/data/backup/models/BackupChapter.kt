package eu.kanade.tachiyomi.data.backup.models

import app.himon.source.model.IssueFormat
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import mihon.core.common.extensions.JsonObjectEmptyBytes
import mihon.core.common.extensions.toByteArray
import mihon.core.common.extensions.toEpochMillisOrZero
import mihon.core.common.extensions.toInstantOrNull
import mihon.core.common.extensions.toJsonObject
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.chapter.model.ReleaseDate
import kotlin.time.Instant

@Serializable
class BackupChapter(
    // in 1.x some of these values have different names
    // url is called key in 1.x
    @ProtoNumber(1) var url: String,
    @ProtoNumber(2) var name: String,
    @ProtoNumber(3) var scanlator: String? = null,
    @ProtoNumber(4) var read: Boolean = false,
    @ProtoNumber(5) var bookmark: Boolean = false,
    // lastPageRead is called progress in 1.x
    @ProtoNumber(6) var lastPageRead: Long = 0,
    @ProtoNumber(7) var dateFetch: Long = 0,
    @ProtoNumber(8) var dateUpload: Long = 0,
    // chapterNumber is called number is 1.x
    @ProtoNumber(9) var chapterNumber: Float = 0F,
    @ProtoNumber(10) var sourceOrder: Long = 0,
    // @ProtoNumber(11) var lastModifiedAt: Long, artifact of the abandoned sync attempt
    // @ProtoNumber(12) var version: Long, artifact of the abandoned sync attempt
    @ProtoNumber(13) var memo: ByteArray = JsonObjectEmptyBytes,
    // Himon values start here
    @ProtoNumber(500) var printedNumber: String? = null,
    @ProtoNumber(501) var format: String? = null,
    @ProtoNumber(502) var releaseDate: String? = null,
    @ProtoNumber(503) var pageCount: Int? = null,
    @ProtoNumber(504) var coverUrl: String? = null,
) {
    fun toChapterImpl(): Chapter {
        return Chapter.create().copy(
            url = this@BackupChapter.url,
            name = this@BackupChapter.name,
            chapterNumber = this@BackupChapter.chapterNumber.toDouble(),
            scanlator = this@BackupChapter.scanlator,
            read = this@BackupChapter.read,
            bookmark = this@BackupChapter.bookmark,
            // Only untrusted source of this value, and a truncating narrow can land negative
            lastPageRead = this@BackupChapter.lastPageRead.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
            dateFetch = Instant.fromEpochMilliseconds(this@BackupChapter.dateFetch),
            dateUpload = this@BackupChapter.dateUpload.toInstantOrNull(),
            sourceOrder = this@BackupChapter.sourceOrder,
            memo = this@BackupChapter.memo.toJsonObject(),
            printedNumber = this@BackupChapter.printedNumber,
            format = IssueFormat.entries.find { it.name == this@BackupChapter.format } ?: IssueFormat.ISSUE,
            releaseDate = this@BackupChapter.releaseDate?.let(ReleaseDate::parse),
            pageCount = this@BackupChapter.pageCount,
            coverUrl = this@BackupChapter.coverUrl,
        )
    }
}

fun Chapter.toBackupChapter() = BackupChapter(
    url = url,
    name = name,
    chapterNumber = chapterNumber.toFloat(),
    scanlator = scanlator,
    read = read,
    bookmark = bookmark,
    lastPageRead = lastPageRead.toLong(),
    dateFetch = dateFetch.toEpochMilliseconds(),
    dateUpload = dateUpload.toEpochMillisOrZero(),
    sourceOrder = sourceOrder,
    memo = memo.toByteArray(),
    printedNumber = printedNumber,
    format = format.name,
    releaseDate = releaseDate?.toString(),
    pageCount = pageCount,
    coverUrl = coverUrl,
)
