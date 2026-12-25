package com.allanabiud.himon.ui.reader.viewer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.ui.reader.model.IssueTransition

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
