package com.allanabiud.himon.domain.issue.interactor

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.download.interactor.DeleteDownload
import com.allanabiud.himon.domain.download.service.DownloadPreferences
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

@Inject
class SetReadStatus(
    private val downloadPreferences: DownloadPreferences,
    private val deleteDownload: DeleteDownload,
    private val seriesRepository: SeriesRepository,
    private val issueRepository: IssueRepository,
    private val syncReadingProgress: SyncReadingProgress,
) {

    private val mapper = { issue: Issue, read: Boolean ->
        IssueUpdate(issue.id) {
            this.read = read
            if (!read) lastPageRead = 0
        }
    }

    suspend fun await(read: Boolean, vararg issues: Issue): Result {
        val issuesToUpdate = issues.filter {
            when (read) {
                true -> !it.read
                false -> it.read || it.lastPageRead > 0
            }
        }
        if (issuesToUpdate.isEmpty()) {
            return Result.NoIssues
        }

        try {
            issueRepository.updateAll(
                issuesToUpdate.map { mapper(it, read) },
            )
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            return Result.InternalError(e)
        }
        syncReadingProgress.queue(issuesToUpdate)

        if (read && downloadPreferences.removeAfterMarkedAsRead.get()) {
            issuesToUpdate
                // Issues here still carry their pre-update read state; downstream
                // deletion filtering (excluded categories) relies on the new state.
                .map { it.copy(read = true) }
                .groupBy { it.seriesId }
                .forEach { (seriesId, issues) ->
                    deleteDownload.awaitAll(
                        series = seriesRepository.getSeriesById(seriesId),
                        issues = issues.toTypedArray(),
                    )
                }
        }

        return Result.Success
    }

    suspend fun await(seriesId: Long, read: Boolean): Result =
        await(
            read = read,
            issues = issueRepository
                .getIssueBySeriesId(seriesId)
                .toTypedArray(),
        )

    suspend fun await(series: Series, read: Boolean) =
        await(series.id, read)

    sealed interface Result {
        data object Success : Result
        data object NoIssues : Result
        data class InternalError(val error: Throwable) : Result
    }
}
