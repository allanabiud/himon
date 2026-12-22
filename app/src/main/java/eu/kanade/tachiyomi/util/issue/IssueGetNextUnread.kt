package eu.kanade.tachiyomi.util.issue

import eu.kanade.domain.issue.model.applyFilters
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.ui.series.IssueList
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.series.model.Series

/**
 * Gets next unread issue with filters and sorting applied
 */
fun List<Issue>.getNextUnread(
    series: Series,
    downloadedOnly: Boolean,
    downloadManager: DownloadManager,
): Issue? {
    return applyFilters(series, downloadedOnly, downloadManager).let { issues ->
        if (series.sortDescending()) {
            issues.findLast { !it.read }
        } else {
            issues.find { !it.read }
        }
    }
}

/**
 * Gets next unread issue with filters and sorting applied
 */
fun List<IssueList.Item>.getNextUnread(series: Series, downloadedOnly: Boolean): Issue? {
    return applyFilters(series, downloadedOnly).let { issues ->
        if (series.sortDescending()) {
            issues.findLast { !it.issue.read }
        } else {
            issues.find { !it.issue.read }
        }
    }?.issue
}
