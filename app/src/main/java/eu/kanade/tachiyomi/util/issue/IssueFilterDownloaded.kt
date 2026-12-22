package eu.kanade.tachiyomi.util.issue

import eu.kanade.tachiyomi.data.download.DownloadCache
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.series.model.Series
import tachiyomi.source.local.isLocal

/**
 * Returns a copy of the list with not downloaded issues removed.
 */
fun List<Issue>.filterDownloaded(series: Series, downloadCache: DownloadCache): List<Issue> {
    if (series.isLocal()) return this

    return filter { downloadCache.isIssueDownloaded(it.name, it.scanlator, it.url, series.title, series.source) }
}
