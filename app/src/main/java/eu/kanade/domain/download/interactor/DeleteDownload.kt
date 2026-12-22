package eu.kanade.domain.download.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.download.DownloadManager
import tachiyomi.domain.issue.model.Issue
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.source.service.SourceManager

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
