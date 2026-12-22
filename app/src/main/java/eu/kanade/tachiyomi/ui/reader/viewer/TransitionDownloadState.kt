package eu.kanade.tachiyomi.ui.reader.viewer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.himon.source.Source
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.ui.reader.model.IssueTransition
import tachiyomi.domain.series.model.Series
import tachiyomi.source.local.isLocal

class TransitionDownloadState(
    val currIssueDownloaded: Boolean,
    goingToIssueDownloaded: Boolean,
    private val isGoingToIssueOnDisk: (suspend () -> Boolean)?,
) {
    var goingToIssueDownloaded by mutableStateOf(goingToIssueDownloaded)
        private set

    suspend fun checkDisk() {
        isGoingToIssueOnDisk?.let { goingToIssueDownloaded = it() }
    }
}

fun DownloadManager.transitionDownloadState(
    transition: IssueTransition,
    series: Series?,
    source: Source?,
): TransitionDownloadState? {
    if (series == null || source == null) return null
    val goingToIssue = transition.to?.issue.takeUnless { series.isLocal() }
    return TransitionDownloadState(
        currIssueDownloaded = transition.from.pageLoader?.isLocal == true,
        goingToIssueDownloaded = series.isLocal() ||
            goingToIssue?.let {
                isIssueDownloaded(
                    issueName = it.name,
                    issueScanlator = it.scanlator,
                    issueUrl = it.url,
                    seriesTitle = series.title,
                    sourceId = series.source,
                )
            } ?: false,
        isGoingToIssueOnDisk = goingToIssue?.let {
            {
                isIssueDownloadedOnDisk(
                    issueName = it.name,
                    issueScanlator = it.scanlator,
                    issueUrl = it.url,
                    seriesTitle = series.title,
                    source = source,
                )
            }
        },
    )
}
