package app.himon.domain.series.model

import android.annotation.SuppressLint
import androidx.compose.runtime.Immutable
import app.himon.core.common.extensions.EMPTY
import app.himon.core.common.preference.TriState
import app.himon.domain.library.model.LibraryDisplayMode
import app.himon.source.model.CreatorRole
import app.himon.source.model.ReadingDirection
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.io.ObjectStreamException
import kotlin.time.Instant
import java.io.Serializable as JavaSerializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
@Immutable
data class Series(
    val id: Long,
    val source: Long,
    val lastUpdate: Instant?,
    val nextUpdate: Instant?,
    val fetchInterval: Int,
    val favoriteAt: Instant?,
    val viewerFlags: Long,
    val issueFlags: Long,
    val coverLastModified: Instant?,
    val url: String,
    val title: String,
    val creators: List<Creator>,
    val characters: List<String>,
    val teams: List<String>,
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
        get() = issueFlags and ISSUE_SORTING_MASK

    val displayMode: Long
        get() = issueFlags and ISSUE_DISPLAY_MASK

    val issueLayout: Long
        get() = issueFlags and ISSUE_LAYOUT_MASK

    val issueDisplayMode: LibraryDisplayMode
        get() = when (issueLayout) {
            ISSUE_LAYOUT_COMFORTABLE_GRID -> LibraryDisplayMode.ComfortableGrid
            ISSUE_LAYOUT_COMPACT_GRID -> LibraryDisplayMode.CompactGrid
            ISSUE_LAYOUT_COVER_ONLY_GRID -> LibraryDisplayMode.CoverOnlyGrid
            else -> LibraryDisplayMode.List
        }

    val unreadFilterRaw: Long
        get() = issueFlags and ISSUE_UNREAD_MASK

    val downloadedFilterRaw: Long
        get() = issueFlags and ISSUE_DOWNLOADED_MASK

    val bookmarkedFilterRaw: Long
        get() = issueFlags and ISSUE_BOOKMARKED_MASK

    val unreadFilter: TriState
        get() = when (unreadFilterRaw) {
            ISSUE_SHOW_UNREAD -> TriState.ENABLED_IS
            ISSUE_SHOW_READ -> TriState.ENABLED_NOT
            else -> TriState.DISABLED
        }

    val bookmarkedFilter: TriState
        get() = when (bookmarkedFilterRaw) {
            ISSUE_SHOW_BOOKMARKED -> TriState.ENABLED_IS
            ISSUE_SHOW_NOT_BOOKMARKED -> TriState.ENABLED_NOT
            else -> TriState.DISABLED
        }

    fun sortDescending(): Boolean {
        return issueFlags and ISSUE_SORT_DIR_MASK == ISSUE_SORT_DESC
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

        const val ISSUE_SORT_DESC = 0x00000000L
        const val ISSUE_SORT_ASC = 0x00000001L
        const val ISSUE_SORT_DIR_MASK = 0x00000001L

        const val ISSUE_SHOW_UNREAD = 0x00000002L
        const val ISSUE_SHOW_READ = 0x00000004L
        const val ISSUE_UNREAD_MASK = 0x00000006L

        const val ISSUE_SHOW_DOWNLOADED = 0x00000008L
        const val ISSUE_SHOW_NOT_DOWNLOADED = 0x00000010L
        const val ISSUE_DOWNLOADED_MASK = 0x00000018L

        const val ISSUE_SHOW_BOOKMARKED = 0x00000020L
        const val ISSUE_SHOW_NOT_BOOKMARKED = 0x00000040L
        const val ISSUE_BOOKMARKED_MASK = 0x00000060L

        const val ISSUE_SORTING_SOURCE = 0x00000000L
        const val ISSUE_SORTING_NUMBER = 0x00000100L
        const val ISSUE_SORTING_UPLOAD_DATE = 0x00000200L
        const val ISSUE_SORTING_ALPHABET = 0x00000300L
        const val ISSUE_SORTING_MASK = 0x00000300L

        const val ISSUE_DISPLAY_NAME = 0x00000000L
        const val ISSUE_DISPLAY_NUMBER = 0x00100000L
        const val ISSUE_DISPLAY_MASK = 0x00100000L

        const val ISSUE_LAYOUT_LIST = 0x00000000L
        const val ISSUE_LAYOUT_COMFORTABLE_GRID = 0x00200000L
        const val ISSUE_LAYOUT_COMPACT_GRID = 0x00400000L
        const val ISSUE_LAYOUT_COVER_ONLY_GRID = 0x00600000L
        const val ISSUE_LAYOUT_MASK = 0x00600000L

        fun issueLayoutOf(displayMode: LibraryDisplayMode): Long = when (displayMode) {
            LibraryDisplayMode.ComfortableGrid -> ISSUE_LAYOUT_COMFORTABLE_GRID
            LibraryDisplayMode.CompactGrid -> ISSUE_LAYOUT_COMPACT_GRID
            LibraryDisplayMode.CoverOnlyGrid -> ISSUE_LAYOUT_COVER_ONLY_GRID
            LibraryDisplayMode.List -> ISSUE_LAYOUT_LIST
        }

        /**
         * [favoriteAt] of an entry added to the library before the time it was added was recorded.
         */
        val UNKNOWN_FAVORITE_AT = Instant.fromEpochMilliseconds(0)

        fun create() = Series(
            id = -1L,
            url = "",
            title = "",
            source = -1L,
            lastUpdate = null,
            nextUpdate = null,
            fetchInterval = 0,
            favoriteAt = null,
            viewerFlags = 0L,
            issueFlags = 0L,
            coverLastModified = null,
            creators = emptyList(),
            characters = emptyList(),
            teams = emptyList(),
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
        return JavaToKotlinXSerializable(Json.encodeToString<Series>(this))
    }

    class JavaToKotlinXSerializable(private val data: String) : JavaSerializable {

        @Throws(ObjectStreamException::class)
        private fun readResolve(): Any {
            return Json.decodeFromString<Series>(data)
        }
    }
}
