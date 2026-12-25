package com.allanabiud.himon.data.backup.models

import com.allanabiud.himon.core.common.extensions.JsonObjectEmptyBytes
import com.allanabiud.himon.core.common.extensions.toByteArray
import com.allanabiud.himon.core.common.extensions.toEpochMillisOrZero
import com.allanabiud.himon.core.common.extensions.toInstantOrNull
import com.allanabiud.himon.core.common.extensions.toJsonObject
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.ReleaseDate
import com.allanabiud.himon.source.model.IssueFormat
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import kotlin.time.Instant

@Serializable
class BackupIssue(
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
    // issueNumber is called number is 1.x
    @ProtoNumber(9) var issueNumber: Float = 0F,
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
    @ProtoNumber(505) var rating: Int = 0,
) {
    fun toIssueImpl(): Issue {
        return Issue.create().copy(
            url = this@BackupIssue.url,
            name = this@BackupIssue.name,
            issueNumber = this@BackupIssue.issueNumber.toDouble(),
            scanlator = this@BackupIssue.scanlator,
            read = this@BackupIssue.read,
            bookmark = this@BackupIssue.bookmark,
            // Only untrusted source of this value, and a truncating narrow can land negative
            lastPageRead = this@BackupIssue.lastPageRead.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
            dateFetch = Instant.fromEpochMilliseconds(this@BackupIssue.dateFetch),
            dateUpload = this@BackupIssue.dateUpload.toInstantOrNull(),
            sourceOrder = this@BackupIssue.sourceOrder,
            memo = this@BackupIssue.memo.toJsonObject(),
            printedNumber = this@BackupIssue.printedNumber,
            format = IssueFormat.entries.find { it.name == this@BackupIssue.format } ?: IssueFormat.ISSUE,
            releaseDate = this@BackupIssue.releaseDate?.let(ReleaseDate::parse),
            pageCount = this@BackupIssue.pageCount,
            coverUrl = this@BackupIssue.coverUrl,
            rating = this@BackupIssue.rating,
        )
    }
}

fun Issue.toBackupIssue() = BackupIssue(
    url = url,
    name = name,
    issueNumber = issueNumber.toFloat(),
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
    rating = rating,
)
