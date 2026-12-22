package eu.kanade.domain.issue.model

import eu.kanade.domain.series.model.downloadedFilter
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.ui.series.IssueList
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.issue.service.getIssueSort
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.model.applyFilter
import tachiyomi.source.local.isLocal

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
