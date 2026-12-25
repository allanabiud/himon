package com.allanabiud.himon.domain.download.interactor

import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.service.SourceManager
import dev.zacsweers.metro.Inject

@Inject
class DeleteDownload(
    private val sourceManager: SourceManager,
    private val downloadManager: DownloadManager,
) {

    suspend fun awaitAll(series: Series, vararg issues: Issue) {
        sourceManager.get(series.source)?.let { source ->
            downloadManager.deleteIssues(issues.toList(), series, source)
        }
    }
}
