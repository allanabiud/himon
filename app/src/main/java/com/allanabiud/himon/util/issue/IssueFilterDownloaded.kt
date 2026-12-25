package com.allanabiud.himon.util.issue

import com.allanabiud.himon.data.download.DownloadCache
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.local.isLocal

/**
 * Returns a copy of the list with not downloaded issues removed.
 */
fun List<Issue>.filterDownloaded(series: Series, downloadCache: DownloadCache): List<Issue> {
    if (series.isLocal()) return this

    return filter { downloadCache.isIssueDownloaded(it.name, it.scanlator, it.url, series.title, series.source) }
}
