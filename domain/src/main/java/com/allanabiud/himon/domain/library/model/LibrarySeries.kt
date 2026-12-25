package com.allanabiud.himon.domain.library.model

import com.allanabiud.himon.domain.series.model.Series
import kotlin.time.Instant

data class LibrarySeries(
    val series: Series,
    val categories: List<Long>,
    val totalIssues: Long,
    val readCount: Long,
    val bookmarkCount: Long,
    val latestUpload: Instant?,
    val issueFetchedAt: Instant?,
    val lastRead: Instant?,
) {
    val id: Long = series.id

    val unreadCount
        get() = totalIssues - readCount

    val hasBookmarks
        get() = bookmarkCount > 0

    val hasStarted = readCount > 0
}
