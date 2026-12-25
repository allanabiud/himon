package com.allanabiud.himon.data.download

import android.content.Context
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.storage.extension
import com.allanabiud.himon.core.common.util.system.ImageUtil
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.download.model.Download
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.data.source.isOnline
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.download.service.DownloadPreferences
import com.allanabiud.himon.domain.issue.interactor.GetIssue
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.interactor.GetSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.source.Source
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import logcat.LogPriority

/**
 * This class is used to manage issue downloads in the application. It must be instantiated once
 * and retrieved through dependency injection. You can use this class to queue new issues or query
 * downloaded issues.
 */
@Inject
@SingleIn(AppScope::class)
class DownloadManager(
    private val context: Context,
    private val provider: DownloadProvider,
    private val cache: DownloadCache,
    private val getCategories: GetCategories,
    private val getSeries: GetSeries,
    private val getIssue: GetIssue,
    private val sourceManager: SourceManager,
    private val downloadPreferences: DownloadPreferences,
    private val downloader: Downloader,
    private val pendingDeleter: DownloadPendingDeleter,
) {

    val queueState
        get() = downloader.queueState

    val isDownloaderRunning
        get() = DownloadWorker.isRunningFlow(context)

    /**
     * Starts the download worker, which runs the downloader.
     */
    fun startDownloads() {
        if (downloader.isRunning) return

        DownloadWorker.start(context)
    }

    /**
     * Tells the downloader to pause downloads.
     */
    suspend fun pauseDownloads() {
        downloader.pause()
    }

    /**
     * Empties the download queue.
     */
    suspend fun clearQueue() {
        downloader.clearQueue()
        downloader.stop()
    }

    /**
     * Returns the download from queue if the issue is queued for download
     * else it will return null which means that the issue is not queued for download
     *
     * @param issueId the issue to check.
     */
    fun getQueuedDownloadOrNull(issueId: Long): Download? {
        return queueState.value.find { it.issue.id == issueId }
    }

    /**
     * Returns the queued downloads by issue id, for looking up many issues at once.
     */
    fun getQueuedDownloadsByIssueId(): Map<Long, Download> {
        return queueState.value.associateBy { it.issue.id }
    }

    suspend fun startDownloadNow(issueId: Long) {
        // If not in queue try to start a new download
        val toAdd = getQueuedDownloadOrNull(issueId) ?: downloadFromIssueId(issueId) ?: return
        downloader.updateQueue { queue ->
            val (existing, others) = queue.partition { it.issue.id == issueId }
            listOf(existing.firstOrNull() ?: toAdd) + others
        }
        startDownloads()
    }

    private suspend fun downloadFromIssueId(issueId: Long): Download? {
        val issue = getIssue.await(issueId) ?: return null
        val series = getSeries.await(issue.seriesId) ?: return null
        val source = sourceManager.get(series.source) ?.takeIf { it.isOnline() } ?: return null

        return Download(source, series, issue)
    }

    /**
     * Reorders the download queue.
     *
     * @param downloads the queue in its new order. Downloads that left the queue since are dropped, and ones
     * that joined it are kept at the end.
     */
    suspend fun reorderQueue(downloads: List<Download>) {
        downloader.updateQueue { queue ->
            val queueById = queue.associateBy { it.issue.id }
            val orderedIds = downloads.mapTo(HashSet()) { it.issue.id }
            downloads.mapNotNull { queueById[it.issue.id] } + queue.filter { it.issue.id !in orderedIds }
        }
    }

    /**
     * Tells the downloader to enqueue the given list of issues.
     *
     * @param series the series of the issues.
     * @param issues the list of issues to enqueue.
     * @param autoStart whether to start the downloader after enqueing the issues.
     */
    suspend fun downloadIssues(series: Series, issues: List<Issue>, autoStart: Boolean = true) {
        if (downloader.queueIssues(series, issues, autoStart)) {
            startDownloads()
        }
    }

    /**
     * Tells the downloader to enqueue the given list of downloads at the start of the queue.
     *
     * @param downloads the list of downloads to enqueue.
     */
    suspend fun addDownloadsToStartOfQueue(downloads: List<Download>) {
        if (downloads.isEmpty()) return
        downloader.updateQueue { queue ->
            val issueIds = downloads.mapTo(HashSet()) { it.issue.id }
            downloads + queue.filter { it.issue.id !in issueIds }
        }
        startDownloads()
    }

    /**
     * Builds the page list of a downloaded issue.
     *
     * @param source the source of the issue.
     * @param series the series of the issue.
     * @param issue the downloaded issue.
     * @return the list of pages from the issue.
     */
    suspend fun buildPageList(source: Source, series: Series, issue: Issue): List<Page> {
        val issueDir = provider.findIssueDir(issue.name, issue.scanlator, issue.url, series.title, source)
        val files = withContext(Dispatchers.IO) {
            issueDir?.listFiles().orEmpty()
                .filter { it.isFile && ImageUtil.isImage(it.name) { it.openInputStream() } }
        }

        if (files.isEmpty()) {
            throw Exception(context.stringResource(MR.strings.page_list_empty_error))
        }

        return files.sortedBy { it.name }
            .mapIndexed { i, file ->
                Page(i, uri = file.uri).apply { status = Page.State.Ready }
            }
    }

    /**
     * Returns the ids of the downloaded issues among the given issues of the series.
     *
     * @param issues the issues to query, all of [series].
     * @param series the series of the issues.
     */
    fun getDownloadedIssueIds(issues: List<Issue>, series: Series): Set<Long> {
        return cache.getDownloadedIssueIds(issues, series.title, series.source)
    }

    /**
     * Returns those that are neither downloaded nor queued.
     *
     * @param issues the issues to query, all of [series].
     */
    fun filterMissing(series: Series, issues: List<Issue>): List<Issue> {
        val queued = getQueuedDownloadsByIssueId()
        val downloaded = getDownloadedIssueIds(issues, series)
        return issues.filterNot { it.id in queued || it.id in downloaded }
    }

    /**
     * Returns true if the issue is downloaded.
     *
     * @param issueName the name of the issue to query.
     * @param issueScanlator scanlator of the issue to query
     * @param seriesTitle the title of the series to query.
     * @param sourceId the id of the source of the issue.
     */
    fun isIssueDownloaded(
        issueName: String,
        issueScanlator: String?,
        issueUrl: String,
        seriesTitle: String,
        sourceId: Long,
    ): Boolean {
        return cache.isIssueDownloaded(issueName, issueScanlator, issueUrl, seriesTitle, sourceId)
    }

    /**
     * Returns true if the issue is present on disk, bypassing the directory cache.
     *
     * @param issueName the name of the issue to query.
     * @param issueScanlator scanlator of the issue to query
     * @param seriesTitle the title of the series to query.
     * @param source the source of the issue.
     */
    suspend fun isIssueDownloadedOnDisk(
        issueName: String,
        issueScanlator: String?,
        issueUrl: String,
        seriesTitle: String,
        source: Source,
    ): Boolean {
        return provider.findIssueDir(issueName, issueScanlator, issueUrl, seriesTitle, source) != null
    }

    /**
     * Returns the amount of downloaded issues.
     */
    fun getDownloadCount(): Int {
        return cache.getTotalDownloadCount()
    }

    /**
     * Returns the amount of downloaded issues for a series.
     *
     * @param series the series to check.
     */
    fun getDownloadCount(series: Series): Int {
        return cache.getDownloadCount(series)
    }

    /**
     * Returns the amount of downloaded issues for each of the given series, keyed by series id.
     *
     * @param series the series to check.
     */
    fun getDownloadCounts(series: List<Series>): Map<Long, Int> {
        return cache.getDownloadCounts(series)
    }

    suspend fun cancelQueuedDownloads(downloads: List<Download>) {
        downloader.dequeue(downloads.map { it.issue })
    }

    /**
     * Deletes the directories of a list of downloaded issues.
     *
     * @param issues the list of issues to delete.
     * @param series the series of the issues.
     * @param source the source of the issues.
     */
    suspend fun deleteIssues(issues: List<Issue>, series: Series, source: Source) {
        withContext(Dispatchers.IO) {
            val filteredIssues = getIssuesToDelete(issues, series)
            if (filteredIssues.isEmpty()) {
                return@withContext
            }

            downloader.dequeue(filteredIssues)

            val (seriesDir, issueDirs) = provider.findIssueDirs(filteredIssues, series, source)
            issueDirs.forEach { it.delete() }
            cache.removeIssues(filteredIssues, series)

            // Delete series directory if empty
            if (seriesDir?.listFiles()?.isEmpty() == true) {
                deleteSeries(series, source, removeQueued = false)
            }
        }
    }

    /**
     * Deletes the directory of a downloaded series.
     *
     * @param series the series to delete.
     * @param source the source of the series.
     * @param removeQueued whether to also remove queued downloads.
     */
    suspend fun deleteSeries(series: Series, source: Source, removeQueued: Boolean = true) {
        withContext(Dispatchers.IO) {
            if (removeQueued) {
                downloader.removeFromQueue(series)
            }
            provider.findSeriesDir(series.title, source)?.delete()
            cache.removeSeries(series)

            // Delete source directory if empty
            val sourceDir = provider.findSourceDir(source)
            if (sourceDir?.listFiles()?.isEmpty() == true) {
                sourceDir.delete()
                cache.removeSource(source)
            }
        }
    }

    /**
     * Adds a list of issues to be deleted later.
     *
     * @param issues the list of issues to delete.
     * @param series the series of the issues.
     */
    suspend fun enqueueIssuesToDelete(issues: List<Issue>, series: Series) {
        pendingDeleter.addIssues(getIssuesToDelete(issues, series), series)
    }

    /**
     * Triggers the execution of the deletion of pending issues.
     */
    suspend fun deletePendingIssues() {
        val pendingIssues = pendingDeleter.getPendingIssues()
        for ((series, issues) in pendingIssues) {
            val source = sourceManager.get(series.source) ?: continue
            deleteIssues(issues, series, source)
        }
    }

    /**
     * Renames source download folder
     *
     * @param oldSource the old source.
     * @param newSource the new source.
     */
    suspend fun renameSource(oldSource: Source, newSource: Source) = withContext(Dispatchers.IO) {
        val oldFolder = provider.findSourceDir(oldSource) ?: return@withContext
        val newName = provider.getSourceDirName(newSource)

        if (oldFolder.name == newName) return@withContext

        val capitalizationChanged = oldFolder.name.equals(newName, ignoreCase = true)
        if (capitalizationChanged) {
            val tempName = newName + Downloader.TMP_DIR_SUFFIX
            if (!oldFolder.renameTo(tempName)) {
                logcat(LogPriority.ERROR) { "Failed to rename source download folder: ${oldFolder.name}" }
                return@withContext
            }
        }

        if (!oldFolder.renameTo(newName)) {
            logcat(LogPriority.ERROR) { "Failed to rename source download folder: ${oldFolder.name}" }
        }
    }

    /**
     * Renames series download folder
     *
     * @param series the series
     * @param newTitle the new series title.
     */
    suspend fun renameSeries(series: Series, newTitle: String) = withContext(Dispatchers.IO) {
        val source = sourceManager.getOrStub(series.source)
        val oldFolder = provider.findSeriesDir(series.title, source) ?: return@withContext
        val newName = provider.getSeriesDirName(newTitle)

        if (oldFolder.name == newName) return@withContext

        // just to be safe, don't allow downloads for this series while renaming it
        downloader.removeFromQueue(series)

        val capitalizationChanged = oldFolder.name.equals(newName, ignoreCase = true)
        if (capitalizationChanged) {
            val tempName = newName + Downloader.TMP_DIR_SUFFIX
            if (!oldFolder.renameTo(tempName)) {
                logcat(LogPriority.ERROR) { "Failed to rename series download folder: ${oldFolder.name}" }
                return@withContext
            }
        }

        if (oldFolder.renameTo(newName)) {
            cache.renameSeries(series, oldFolder, newTitle)
        } else {
            logcat(LogPriority.ERROR) { "Failed to rename series download folder: ${oldFolder.name}" }
        }
    }

    /**
     * Renames an already downloaded issue
     *
     * @param source the source of the series.
     * @param series the series of the issue.
     * @param oldIssue the existing issue with the old name.
     * @param newIssue the target issue with the new name.
     */
    suspend fun renameIssue(source: Source, series: Series, oldIssue: Issue, newIssue: Issue) =
        withContext(Dispatchers.IO) {
            val oldNames = provider.getValidIssueDirNames(oldIssue.name, oldIssue.scanlator, oldIssue.url)
            val seriesDir = provider.getSeriesDir(series.title, source).getOrElse { e ->
                logcat(LogPriority.ERROR, e) {
                    "Series download folder doesn't exist. Skipping renaming after source sync"
                }
                return@withContext
            }

            // Assume there's only 1 version of the issue name formats present
            val oldDownload = oldNames.asSequence()
                .mapNotNull { seriesDir.findFile(it) }
                .firstOrNull() ?: return@withContext

            var newName = provider.getIssueDirName(newIssue.name, newIssue.scanlator, newIssue.url)
            if (oldDownload.isFile && oldDownload.extension == "cbz") {
                newName += ".cbz"
            }

            if (oldDownload.name == newName) return@withContext

            if (oldDownload.renameTo(newName)) {
                cache.removeIssue(oldIssue, series)
                cache.addIssue(newName, seriesDir, series)
            } else {
                logcat(LogPriority.ERROR) { "Could not rename downloaded issue: ${oldNames.joinToString()}" }
            }
        }

    private suspend fun getIssuesToDelete(issues: List<Issue>, series: Series): List<Issue> {
        // Retrieve the categories that are set to exclude from being deleted on read
        val categoriesToExclude = downloadPreferences.removeExcludeCategories.get().map(String::toLong)

        val categoriesForSeries = getCategories.await(series.id)
            .map { it.id }
            .ifEmpty { listOf(0) }
        val filteredCategorySeries = if (categoriesForSeries.intersect(categoriesToExclude).isNotEmpty()) {
            issues.filterNot { it.read }
        } else {
            issues
        }

        return if (!downloadPreferences.removeBookmarkedIssues.get()) {
            filteredCategorySeries.filterNot { it.bookmark }
        } else {
            filteredCategorySeries
        }
    }

    fun statusFlow(): Flow<Download> = queueState
        .flatMapLatest { downloads ->
            downloads
                .map { download ->
                    download.statusFlow.drop(1).map { download }
                }
                .merge()
        }
        .onStart {
            emitAll(
                queueState.value.filter { download -> download.status == Download.State.DOWNLOADING }.asFlow(),
            )
        }

    fun progressFlow(): Flow<Download> = queueState
        .flatMapLatest { downloads ->
            downloads
                .map { download ->
                    download.progressFlow.drop(1).map { download }
                }
                .merge()
        }
        .onStart {
            emitAll(
                queueState.value.filter { download -> download.status == Download.State.DOWNLOADING }
                    .asFlow(),
            )
        }
}
