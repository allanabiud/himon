package app.himon.util.issue

import app.himon.data.download.DownloadManager
import app.himon.domain.issue.model.Issue
import app.himon.domain.issue.model.applyFilters
import app.himon.domain.series.model.Series
import app.himon.ui.series.IssueList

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
