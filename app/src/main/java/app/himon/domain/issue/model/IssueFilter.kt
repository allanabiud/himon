package app.himon.domain.issue.model

import app.himon.data.download.DownloadManager
import app.himon.domain.issue.model.Issue
import app.himon.domain.issue.service.getIssueSort
import app.himon.domain.series.model.Series
import app.himon.domain.series.model.applyFilter
import app.himon.domain.series.model.downloadedFilter
import app.himon.local.isLocal
import app.himon.ui.series.IssueList

/**
 * Applies the view filters to the list of issues obtained from the database.
 * @return an observable of the list of issues filtered and sorted.
 */
fun List<Issue>.applyFilters(
    series: Series,
    downloadedOnly: Boolean,
    downloadManager: DownloadManager,
): List<Issue> {
    val isLocalSeries = series.isLocal()
    val unreadFilter = series.unreadFilter
    val downloadedFilter = series.downloadedFilter(downloadedOnly)
    val bookmarkedFilter = series.bookmarkedFilter

    return filter { issue -> applyFilter(unreadFilter) { !issue.read } }
        .filter { issue -> applyFilter(bookmarkedFilter) { issue.bookmark } }
        .filter { issue ->
            applyFilter(downloadedFilter) {
                val downloaded = downloadManager.isIssueDownloaded(
                    issue.name,
                    issue.scanlator,
                    issue.url,
                    series.title,
                    series.source,
                )
                downloaded || isLocalSeries
            }
        }
        .sortedWith(getIssueSort(series))
}

/**
 * Applies the view filters to the list of issues obtained from the database.
 * @return an observable of the list of issues filtered and sorted.
 */
fun List<IssueList.Item>.applyFilters(series: Series, downloadedOnly: Boolean): Sequence<IssueList.Item> {
    val isLocalSeries = series.isLocal()
    val unreadFilter = series.unreadFilter
    val downloadedFilter = series.downloadedFilter(downloadedOnly)
    val bookmarkedFilter = series.bookmarkedFilter
    return asSequence()
        .filter { (issue) -> applyFilter(unreadFilter) { !issue.read } }
        .filter { (issue) -> applyFilter(bookmarkedFilter) { issue.bookmark } }
        .filter { applyFilter(downloadedFilter) { it.isDownloaded || isLocalSeries } }
        .sortedWith { (issue1), (issue2) -> getIssueSort(series).invoke(issue1, issue2) }
}
