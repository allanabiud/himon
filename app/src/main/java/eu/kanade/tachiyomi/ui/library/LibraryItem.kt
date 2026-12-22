package eu.kanade.tachiyomi.ui.library

import tachiyomi.domain.library.model.LibrarySeries
import tachiyomi.domain.source.model.Source

data class LibraryItem(
    val librarySeries: LibrarySeries,
    val downloadCount: Int,
    val unreadCount: Long,
    val isLocal: Boolean,
    val sourceName: String,
    val sourceLanguage: String,
    val badges: Badges,
) {
    val id: Long = librarySeries.id

    data class Badges(
        val downloadCount: Int,
        val unreadCount: Long,
        val source: Source?,
        val sourceLanguage: String,
    )
}
