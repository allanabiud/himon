package tachiyomi.domain.manga.model

import android.annotation.SuppressLint
import androidx.compose.runtime.Immutable
import app.himon.source.model.CreatorRole
import app.himon.source.model.ReadingDirection
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import mihon.core.common.extensions.EMPTY
import tachiyomi.core.common.preference.TriState
import java.io.ObjectStreamException
import kotlin.time.Instant
import java.io.Serializable as JavaSerializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
@Immutable
data class Manga(
    val id: Long,
    val source: Long,
    val lastUpdate: Instant?,
    val nextUpdate: Instant?,
    val fetchInterval: Int,
    val favoriteAt: Instant?,
    val viewerFlags: Long,
    val chapterFlags: Long,
    val coverLastModified: Instant?,
    val url: String,
    val title: String,
    val creators: List<Creator>,
    val publisher: String?,
    val startYear: Int?,
    val description: String?,
    val genre: List<String>?,
    val status: Long,
    val thumbnailUrl: String?,
    val issueCount: Int?,
    val readingDirection: ReadingDirection?,
    val initialized: Boolean,
    val notes: String,
    val memo: JsonObject,
) : JavaSerializable {

    val favorite: Boolean
        get() = favoriteAt != null

    /** The writers' names. */
    val author: String?
        get() = creators.names(CreatorRole.WRITER).joinToString().ifEmpty { null }

    /** The names of everyone who worked on the art. */
    val artist: String?
        get() = creators.filter { it.role in ART_ROLES }.map { it.name }.distinct().joinToString().ifEmpty { null }

    val sorting: Long
        get() = chapterFlags and CHAPTER_SORTING_MASK

    val displayMode: Long
        get() = chapterFlags and CHAPTER_DISPLAY_MASK

    val issueLayout: Long
        get() = chapterFlags and ISSUE_LAYOUT_MASK

    val unreadFilterRaw: Long
        get() = chapterFlags and CHAPTER_UNREAD_MASK

    val downloadedFilterRaw: Long
        get() = chapterFlags and CHAPTER_DOWNLOADED_MASK

    val bookmarkedFilterRaw: Long
        get() = chapterFlags and CHAPTER_BOOKMARKED_MASK

    val unreadFilter: TriState
        get() = when (unreadFilterRaw) {
            CHAPTER_SHOW_UNREAD -> TriState.ENABLED_IS
            CHAPTER_SHOW_READ -> TriState.ENABLED_NOT
            else -> TriState.DISABLED
        }

    val bookmarkedFilter: TriState
        get() = when (bookmarkedFilterRaw) {
            CHAPTER_SHOW_BOOKMARKED -> TriState.ENABLED_IS
            CHAPTER_SHOW_NOT_BOOKMARKED -> TriState.ENABLED_NOT
            else -> TriState.DISABLED
        }

    fun sortDescending(): Boolean {
        return chapterFlags and CHAPTER_SORT_DIR_MASK == CHAPTER_SORT_DESC
    }

    companion object {
        private val ART_ROLES = setOf(
            CreatorRole.PENCILLER,
            CreatorRole.INKER,
            CreatorRole.COLORIST,
            CreatorRole.LETTERER,
            CreatorRole.COVER_ARTIST,
        )

        // Generic filter that does not filter anything
        const val SHOW_ALL = 0x00000000L

        const val CHAPTER_SORT_DESC = 0x00000000L
        const val CHAPTER_SORT_ASC = 0x00000001L
        const val CHAPTER_SORT_DIR_MASK = 0x00000001L

        const val CHAPTER_SHOW_UNREAD = 0x00000002L
        const val CHAPTER_SHOW_READ = 0x00000004L
        const val CHAPTER_UNREAD_MASK = 0x00000006L

        const val CHAPTER_SHOW_DOWNLOADED = 0x00000008L
        const val CHAPTER_SHOW_NOT_DOWNLOADED = 0x00000010L
        const val CHAPTER_DOWNLOADED_MASK = 0x00000018L

        const val CHAPTER_SHOW_BOOKMARKED = 0x00000020L
        const val CHAPTER_SHOW_NOT_BOOKMARKED = 0x00000040L
        const val CHAPTER_BOOKMARKED_MASK = 0x00000060L

        const val CHAPTER_SORTING_SOURCE = 0x00000000L
        const val CHAPTER_SORTING_NUMBER = 0x00000100L
        const val CHAPTER_SORTING_UPLOAD_DATE = 0x00000200L
        const val CHAPTER_SORTING_ALPHABET = 0x00000300L
        const val CHAPTER_SORTING_MASK = 0x00000300L

        const val CHAPTER_DISPLAY_NAME = 0x00000000L
        const val CHAPTER_DISPLAY_NUMBER = 0x00100000L
        const val CHAPTER_DISPLAY_MASK = 0x00100000L

        const val ISSUE_LAYOUT_LIST = 0x00000000L
        const val ISSUE_LAYOUT_GRID = 0x00200000L
        const val ISSUE_LAYOUT_MASK = 0x00200000L

        /**
         * [favoriteAt] of an entry added to the library before the time it was added was recorded.
         */
        val UNKNOWN_FAVORITE_AT = Instant.fromEpochMilliseconds(0)

        fun create() = Manga(
            id = -1L,
            url = "",
            title = "",
            source = -1L,
            lastUpdate = null,
            nextUpdate = null,
            fetchInterval = 0,
            favoriteAt = null,
            viewerFlags = 0L,
            chapterFlags = 0L,
            coverLastModified = null,
            creators = emptyList(),
            publisher = null,
            startYear = null,
            description = null,
            genre = null,
            status = 0L,
            thumbnailUrl = null,
            issueCount = null,
            readingDirection = null,
            initialized = false,
            notes = "",
            memo = JsonObject.EMPTY,
        )
    }

    @Throws(ObjectStreamException::class)
    private fun writeReplace(): Any {
        return JavaToKotlinXSerializable(Json.encodeToString<Manga>(this))
    }

    class JavaToKotlinXSerializable(private val data: String) : JavaSerializable {

        @Throws(ObjectStreamException::class)
        private fun readResolve(): Any {
            return Json.decodeFromString<Manga>(data)
        }
    }
}
