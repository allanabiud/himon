package com.allanabiud.himon.data.backup.models

import com.allanabiud.himon.core.common.extensions.JsonObjectEmptyBytes
import com.allanabiud.himon.core.common.extensions.toInstantOrNull
import com.allanabiud.himon.core.common.extensions.toJsonObject
import com.allanabiud.himon.domain.series.model.Creator
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.source.model.CreatorRole
import com.allanabiud.himon.source.model.ReadingDirection
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import kotlin.time.Instant

@Suppress("DEPRECATION")
@Serializable
class BackupSeries(
    // in 1.x some of these values have different names
    @ProtoNumber(1) var source: Long,
    // url is called key in 1.x
    @ProtoNumber(2) var url: String,
    @ProtoNumber(3) var title: String = "",
    @ProtoNumber(4) var artist: String? = null,
    @ProtoNumber(5) var author: String? = null,
    @ProtoNumber(6) var description: String? = null,
    @ProtoNumber(7) var genre: List<String> = emptyList(),
    @ProtoNumber(8) var status: Int = 0,
    // thumbnailUrl is called cover in 1.x
    @ProtoNumber(9) var thumbnailUrl: String? = null,
    // @ProtoNumber(10) val customCover: String = "", 1.x value, not used in 0.x
    // @ProtoNumber(11) val lastUpdate: Long = 0, 1.x value, not used in 0.x
    // @ProtoNumber(12) val lastInit: Long = 0, 1.x value, not used in 0.x
    @ProtoNumber(13) var dateAdded: Long = 0,
    @ProtoNumber(14) var viewer: Int = 0, // Replaced by viewer_flags
    // @ProtoNumber(15) val flags: Int = 0, 1.x value, not used in 0.x
    @ProtoNumber(16) var issues: List<BackupIssue> = emptyList(),
    @ProtoNumber(17) var categories: List<Long> = emptyList(),
    // @ProtoNumber(18) var tracking, removed with trackers but still present in older and Mihon backups
    // Bump by 100 for values that are not saved/implemented in 1.x but are used in 0.x
    @ProtoNumber(100) var favorite: Boolean = true,
    @ProtoNumber(101) var issueFlags: Int = 0,
    // @ProtoNumber(102) var brokenHistory, legacy history model with non-compliant proto number
    @ProtoNumber(103) var viewer_flags: Int? = null,
    @ProtoNumber(104) var history: List<BackupHistory> = emptyList(),
    // @ProtoNumber(105) var updateStrategy, for Mihon's sources
    // @ProtoNumber(106) var lastModifiedAt: Long, artifact of the abandoned sync attempt
    @ProtoNumber(107) var favoriteModifiedAt: Long? = null,
    // Mihon values start here
    @ProtoNumber(108) var excludedScanlators: List<String> = emptyList(),
    // @ProtoNumber(109) var version: Long, artifact of the abandoned sync attempt
    @ProtoNumber(110) var notes: String = "",
    @ProtoNumber(111) var initialized: Boolean = false,
    @ProtoNumber(112) var memo: ByteArray = JsonObjectEmptyBytes,
    // @ProtoNumber(113) var nextUpdate: Long, when a new issue was expected
    // Himon values start here
    @ProtoNumber(500) var creators: List<BackupCreator> = emptyList(),
    @ProtoNumber(501) var publisher: String? = null,
    @ProtoNumber(502) var startYear: Int? = null,
    @ProtoNumber(503) var issueCount: Int? = null,
    @ProtoNumber(504) var readingDirection: String? = null,
    @ProtoNumber(505) var characters: List<String> = emptyList(),
    @ProtoNumber(506) var teams: List<String> = emptyList(),
) {
    fun getSeriesImpl(): Series {
        return Series.create().copy(
            url = this@BackupSeries.url,
            title = this@BackupSeries.title,
            creators = this@BackupSeries.creators.mapNotNull { it.toCreator() }.ifEmpty {
                Creator.parse(this@BackupSeries.author, CreatorRole.WRITER) +
                    Creator.parse(this@BackupSeries.artist, CreatorRole.PENCILLER)
            },
            characters = this@BackupSeries.characters,
            teams = this@BackupSeries.teams,
            publisher = this@BackupSeries.publisher,
            startYear = this@BackupSeries.startYear,
            issueCount = this@BackupSeries.issueCount,
            readingDirection = ReadingDirection.entries.find { it.name == this@BackupSeries.readingDirection },
            description = this@BackupSeries.description,
            genre = this@BackupSeries.genre,
            status = this@BackupSeries.status.toLong(),
            thumbnailUrl = this@BackupSeries.thumbnailUrl,
            source = this@BackupSeries.source,
            // For libraries older than dateAdded, the favorite timestamp is the only record of when
            // an entry was added. It was written by a trigger in seconds, unlike dateAdded.
            favoriteAt = if (this@BackupSeries.favorite) {
                this@BackupSeries.dateAdded.toInstantOrNull()
                    ?: this@BackupSeries.favoriteModifiedAt?.let { Instant.fromEpochSeconds(it) }
                    ?: Series.UNKNOWN_FAVORITE_AT
            } else {
                null
            },
            viewerFlags = (this@BackupSeries.viewer_flags ?: this@BackupSeries.viewer).toLong(),
            issueFlags = this@BackupSeries.issueFlags.toLong(),
            notes = this@BackupSeries.notes,
            initialized = this@BackupSeries.initialized,
            memo = this@BackupSeries.memo.toJsonObject(),
        )
    }
}

@Serializable
class BackupCreator(
    @ProtoNumber(1) var name: String,
    @ProtoNumber(2) var role: String,
) {
    fun toCreator(): Creator? = CreatorRole.entries.find { it.name == role }?.let { Creator(name, it) }
}
