package app.himon.util.issue

import app.himon.data.download.DownloadManager
import app.himon.domain.issue.model.Issue
import app.himon.domain.issue.model.applyFilters
import app.himon.domain.series.model.Series
import app.himon.ui.series.IssueList

/**
 * Gets the issue with [lastOpenedId] if it wasn't finished, or else the next unread one, with filters and sorting
 * applied
 */
fun List<Issue>.getNextUnread(
    series: Series,
    downloadedOnly: Boolean,
    downloadManager: DownloadManager,
    lastOpenedId: Long?,
): Issue? {
    return applyFilters(series, downloadedOnly, downloadManager)
        .getNextUnread(series, lastOpenedId)
}

/**
 * Gets the issue with [lastOpenedId] if it wasn't finished, or else the next unread one, with filters and sorting
 * applied
 */
fun List<IssueList.Item>.getNextUnread(
    series: Series,
    downloadedOnly: Boolean,
    lastOpenedId: Long?,
): Issue? {
    return applyFilters(series, downloadedOnly)
        .map { it.issue }
        .toList()
        .getNextUnread(series, lastOpenedId)
}

internal fun List<Issue>.getNextUnread(series: Series, lastOpenedId: Long?): Issue? {
    val unread = filterNot { it.read }
    return unread.find { it.id == lastOpenedId }
        ?: if (series.sortDescending()) unread.lastOrNull() else unread.firstOrNull()
}
