package com.allanabiud.himon.ui.library

import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.source.model.Source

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
