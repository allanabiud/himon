package app.himon.domain.download.interactor

import app.himon.data.download.DownloadManager
import app.himon.domain.issue.model.Issue
import app.himon.domain.series.model.Series
import app.himon.domain.source.service.SourceManager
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
