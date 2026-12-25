package com.allanabiud.himon.domain.issue.interactor

import android.content.Context
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.issue.repository.IssueRepository
import com.allanabiud.himon.domain.issue.service.ReadingProgressWorker
import com.allanabiud.himon.domain.issue.store.PendingProgressStore
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import com.allanabiud.himon.domain.source.model.toSourceIssue
import com.allanabiud.himon.domain.source.model.toSourceSeries
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.source.ProgressSync
import com.allanabiud.himon.source.model.IssueProgress
import com.allanabiud.himon.source.model.ReadingState
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import logcat.LogPriority
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Keeps the reading progress in sync with the sources that support it.
 */
@Inject
class SyncReadingProgress(
    private val context: Context,
    private val sourceManager: SourceManager,
    private val seriesRepository: SeriesRepository,
    private val issueRepository: IssueRepository,
    private val pendingProgressStore: PendingProgressStore,
) {

    /**
     * Queues the progress of issues the user just changed, to be sent in the background.
     */
    suspend fun queue(issues: List<Issue>) {
        val issueIds = issues.groupBy { it.seriesId }
            .filterKeys { sourceManager.get(seriesRepository.getSeriesById(it).source) is ProgressSync }
            .flatMap { (_, issues) -> issues.map { it.id } }
        if (issueIds.isEmpty()) return

        pendingProgressStore.add(issueIds, Clock.System.now())
        ReadingProgressWorker.start(context)
    }

    /**
     * Sends the queued progress, of one series or of all of them.
     *
     * @return whether everything that could be sent was.
     */
    suspend fun push(seriesId: Long? = null): Boolean {
        val pending = pendingProgressStore.getAll()
        val issues = pending.keys.mapNotNull { issueRepository.getIssueById(it) }
        pendingProgressStore.remove(pending - issues.mapTo(HashSet()) { it.id })

        var sentAll = true
        issues.groupBy { it.seriesId }
            .filterKeys { seriesId == null || it == seriesId }
            .forEach { (id, issues) ->
                val series = seriesRepository.getSeriesById(id)
                // Stays queued in case the extension comes back
                val source = sourceManager.get(series.source) ?: return@forEach
                if (source !is ProgressSync) return@forEach
                try {
                    send(source, series, issues.associateWith { pending.getValue(it.id) })
                    pendingProgressStore.remove(issues.associate { it.id to pending.getValue(it.id) })
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logcat(LogPriority.ERROR, e) { "Failed to send reading progress to ${source.name}" }
                    sentAll = false
                }
            }
        return sentAll
    }

    /**
     * Updates the series' issues with the progress its source has. Progress that couldn't be sent yet is kept.
     */
    suspend fun pull(series: Series) = withContext(Dispatchers.IO) {
        // On IO as extensions may block on the network
        try {
            val source = sourceManager.get(series.source) as? ProgressSync ?: return@withContext
            push(series.id)

            val issues = issueRepository.getIssueBySeriesId(series.id)
            if (issues.isEmpty()) return@withContext

            val progress = source.getProgress(series.toSourceSeries(), issues.map { it.toSourceIssue() })
                .associateBy { it.issue.key }
            // Read after the request, as the user may have kept reading during it
            val pending = pendingProgressStore.getAll()
            val updates = issues
                .filter { it.id !in pending }
                .mapNotNull { issue -> progress[issue.url]?.let { getUpdate(issue, it) } }
            if (updates.isNotEmpty()) issueRepository.updateAll(updates)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to get reading progress for ${series.title}" }
        }
    }

    /**
     * Sends the progress of [issues], made at the time each is mapped to, unless the source has newer progress from
     * another device.
     */
    private suspend fun send(source: ProgressSync, series: Series, issues: Map<Issue, Instant>) {
        val sourceSeries = series.toSourceSeries()
        val sourceIssues = issues.keys.associateWith { it.toSourceIssue() }
        val remote = source.getProgress(sourceSeries, sourceIssues.values.toList()).associateBy { it.issue.key }
        val toSend = issues.filter { (issue, changedAt) ->
            val remoteReadAt = remote[issue.url]?.readAt
            remoteReadAt == null || remoteReadAt <= changedAt + CLOCK_TOLERANCE
        }
        if (toSend.isEmpty()) return

        source.setProgress(
            sourceSeries,
            toSend.map { (issue, changedAt) ->
                val state = when {
                    issue.read -> ReadingState.Finished
                    issue.lastPageRead > 0 -> ReadingState.OnPage(issue.lastPageRead)
                    else -> ReadingState.Unread
                }
                IssueProgress(sourceIssues.getValue(issue), state, changedAt)
            },
        )
    }

    /**
     * The source can't tell an issue that was never synced from one marked as unread, so it never removes progress.
     */
    private fun getUpdate(issue: Issue, progress: IssueProgress): IssueUpdate? {
        val state = progress.state
        val newRead = issue.read || state is ReadingState.Finished
        val newPage = (state as? ReadingState.OnPage)?.index?.takeIf { it > 0 } ?: issue.lastPageRead
        if (newRead == issue.read && newPage == issue.lastPageRead) return null

        return IssueUpdate(issue.id) {
            read = newRead
            lastPageRead = newPage
        }
    }

    private companion object {
        /** How far the clocks of this device and the source's may be apart. */
        val CLOCK_TOLERANCE = 5.minutes
    }
}
