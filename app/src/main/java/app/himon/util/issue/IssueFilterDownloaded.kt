package app.himon.util.issue

import app.himon.data.download.DownloadCache
import app.himon.domain.issue.model.Issue
import app.himon.domain.series.model.Series
import app.himon.local.isLocal

/**
 * Returns a copy of the list with not downloaded issues removed.
 */
fun List<Issue>.filterDownloaded(series: Series, downloadCache: DownloadCache): List<Issue> {
    if (series.isLocal()) return this

    return filter { downloadCache.isIssueDownloaded(it.name, it.scanlator, it.url, series.title, series.source) }
}
