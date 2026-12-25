package com.allanabiud.himon.data.download

import android.content.Context
import com.allanabiud.himon.core.archive.ZipWriter
import com.allanabiud.himon.core.archive.archiveReader
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.util.system.ImageUtil
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metadata.comicinfo.COMIC_INFO_FILE
import com.allanabiud.himon.core.metadata.comicinfo.ComicInfo
import com.allanabiud.himon.core.metro.AppCoroutineScope
import com.allanabiud.himon.data.cache.IssueCache
import com.allanabiud.himon.data.download.model.Download
import com.allanabiud.himon.data.library.LibraryUpdateNotifier
import com.allanabiud.himon.data.notification.NotificationHandler
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.data.source.fetchImage
import com.allanabiud.himon.data.source.isOnline
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.download.service.DownloadPreferences
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.getComicInfo
import com.allanabiud.himon.domain.source.model.toSourceIssue
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.network.HttpException
import com.allanabiud.himon.source.FileDownload
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.util.storage.DiskUtil
import com.allanabiud.himon.util.storage.DiskUtil.NOMEDIA_FILE
import com.allanabiud.himon.util.storage.saveTo
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import logcat.LogPriority
import nl.adaptivity.xmlutil.serialization.XML
import okhttp3.Request
import okhttp3.Response
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/**
 * This class is the one in charge of downloading issues.
 *
 * Its queue contains the list of issues to download.
 */
@Inject
@SingleIn(AppScope::class)
class Downloader(
    @AppCoroutineScope private val scope: CoroutineScope,
    private val context: Context,
    private val provider: DownloadProvider,
    private val cache: DownloadCache,
    private val sourceManager: SourceManager,
    private val issueCache: IssueCache,
    private val downloadPreferences: DownloadPreferences,
    private val xml: XML,
    private val getCategories: GetCategories,
    private val store: DownloadStore,
    private val notifier: DownloadNotifier,
) {
    /**
     * Queue where active downloads are kept.
     */
    private val _queueState = MutableStateFlow<List<Download>>(emptyList())
    val queueState = _queueState.asStateFlow()

    // Held by every start, stop and queue edit, which come from the main thread, the download worker and the
    // deletion jobs, so a check of isRunning can't interleave with another caller's start or stop
    private val lock = Mutex()

    // Kept when canceled, so the next job can wait for it to finish
    @Volatile
    private var downloaderJob: Job? = null

    /**
     * Whether the downloader is running.
     */
    val isRunning: Boolean
        get() = downloaderJob?.isActive ?: false

    /**
     * Whether the downloader is paused
     */
    @Volatile
    var isPaused: Boolean = false

    init {
        scope.launch(Dispatchers.Main, CoroutineStart.UNDISPATCHED) {
            addAllToQueue(withContext(Dispatchers.IO) { store.restore() })
        }
    }

    /**
     * Starts the downloader. It doesn't do anything if it's already running or there isn't anything
     * to download.
     *
     * @return true if the downloader is started, false otherwise.
     */
    suspend fun start(): Boolean = lock.withLock { startLocked() }

    /**
     * Stops the downloader.
     */
    suspend fun stop(reason: String? = null) = lock.withLock { stopLocked(reason) }

    // Download jobs check these under the lock: by the time they get it, issues may have been queued or the
    // downloader stopped and started again, and that newer run must not be stopped
    private suspend fun stopIfFinished(owner: Job) = lock.withLock {
        if (downloaderJob === owner && owner.isActive && areAllDownloadsFinished()) stopLocked()
    }

    private suspend fun stopIfCurrent(owner: Job) = lock.withLock {
        if (downloaderJob === owner && owner.isActive) stopLocked()
    }

    /**
     * Pauses and stops the downloader, keeping the queue for a later start
     */
    suspend fun pause() = lock.withLock {
        pauseLocked()
        stopLocked()
    }

    /**
     * Removes everything from the queue.
     */
    suspend fun clearQueue() = lock.withLock {
        cancelDownloaderJob()

        deletingPartialFiles { internalClearQueue() }
        notifier.dismissProgress()
    }

    private fun startLocked(): Boolean {
        if (isRunning || queueState.value.isEmpty()) {
            return false
        }

        val pending = queueState.value.filter { it.status != Download.State.DOWNLOADED }
        pending.forEach { if (it.status != Download.State.QUEUE) it.status = Download.State.QUEUE }

        isPaused = false

        launchDownloaderJob()

        return pending.isNotEmpty()
    }

    private fun stopLocked(reason: String? = null) {
        cancelDownloaderJob()
        queueState.value
            .filter { it.status == Download.State.DOWNLOADING }
            .forEach { it.status = Download.State.ERROR }

        if (reason != null) {
            notifier.onWarning(reason)
            return
        }

        if (isPaused && queueState.value.isNotEmpty()) {
            notifier.onPaused()
        } else {
            notifier.onComplete()
        }

        isPaused = false
    }

    private fun pauseLocked() {
        cancelDownloaderJob()
        queueState.value
            .filter { it.status == Download.State.DOWNLOADING }
            .forEach { it.status = Download.State.QUEUE }
        isPaused = true
    }

    /**
     * Prepares the subscriptions to start downloading.
     */
    private fun launchDownloaderJob() {
        if (isRunning) return

        val previousJob = downloaderJob
        downloaderJob = scope.launch {
            // Page writes block, so a canceled job can still be writing the pages this one would start on. Not
            // cancelable, so a job canceled while waiting still finishes after the one before it.
            withContext(NonCancellable) { previousJob?.join() }
            val owner = coroutineContext.job

            val activeDownloadsFlow = combine(
                queueState,
                downloadPreferences.parallelSourceLimit.changes(),
            ) { a, b -> a to b }.transformLatest { (queue, parallelCount) ->
                while (true) {
                    val activeDownloads = queue.asSequence()
                        // Ignore completed downloads, leave them in the queue
                        .filter { it.status.value <= Download.State.DOWNLOADING.value }
                        .groupBy { it.source }
                        .toList()
                        .take(parallelCount)
                        .map { (_, downloads) -> downloads.first() }
                    emit(activeDownloads)

                    if (activeDownloads.isEmpty()) break
                    // Suspend until a download enters the ERROR state
                    val activeDownloadsErroredFlow =
                        combine(activeDownloads.map(Download::statusFlow)) { states ->
                            states.contains(Download.State.ERROR)
                        }.filter { it }
                    activeDownloadsErroredFlow.first()
                }
            }
                .distinctUntilChanged()

            // Use supervisorScope to cancel child jobs when the downloader job is cancelled
            supervisorScope {
                val sourceJobs = mutableMapOf<Source, Job>()
                val downloadJobs = ConcurrentHashMap<Download, Job>()

                // A source runs several of its issues at once, so a removed one is stopped by itself
                launch {
                    queueState.collect { queue ->
                        downloadJobs.keys.filter { it !in queue }.forEach { downloadJobs.remove(it)?.cancel() }
                    }
                }

                activeDownloadsFlow.collectLatest { activeDownloads ->
                    val activeSources = activeDownloads.map { it.source }
                    val sourceJobsToStop = sourceJobs.filter { it.key !in activeSources }
                    sourceJobsToStop.forEach { (source, job) ->
                        job.cancel()
                        sourceJobs.remove(source)
                    }

                    val sourcesToStart = activeSources.filter { it !in sourceJobs }
                    sourcesToStart.forEach { source ->
                        sourceJobs[source] = launchSourceJob(source, downloadJobs, owner)
                    }
                }
            }
        }
    }

    /**
     * Downloads the queued issues of [source] in queue order. They share the source's page slots, and the next
     * issue starts once every page of the current one has a slot, so slots don't sit idle while an issue's last
     * pages finish and it's archived.
     */
    private fun CoroutineScope.launchSourceJob(
        source: Source,
        downloadJobs: MutableMap<Download, Job>,
        owner: Job,
    ) = launch(Dispatchers.IO) {
        val slots = Semaphore(downloadPreferences.parallelPageLimit.get())
        while (true) {
            // A canceled job can mark an issue as downloading after it's been reset, so that counts as waiting too
            val download = queueState
                .map { queue ->
                    queue.firstOrNull {
                        it.source == source &&
                            (it.status == Download.State.QUEUE || it.status == Download.State.DOWNLOADING) &&
                            it !in downloadJobs
                    }
                }
                .filterNotNull()
                .first()
            val pagesStarted = CompletableDeferred<Unit>()
            val job = launchDownloadJob(download, slots, pagesStarted, owner)
            downloadJobs[download] = job
            job.invokeOnCompletion {
                downloadJobs.remove(download, job)
                // A job canceled before it starts never reaches its finally block
                pagesStarted.complete(Unit)
            }
            pagesStarted.await()
        }
    }

    private fun CoroutineScope.launchDownloadJob(
        download: Download,
        slots: Semaphore,
        pagesStarted: CompletableDeferred<Unit>,
        owner: Job,
    ) = launch(Dispatchers.IO) {
        try {
            // Removed from the queue between being picked and starting
            if (download !in queueState.value) return@launch

            downloadIssue(download, slots, pagesStarted)

            // Remove successful download from queue
            if (download.status == Download.State.DOWNLOADED) {
                removeFromQueue(download)
            }
            stopIfFinished(owner)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e)
            notifier.onError(e.message)
            stopIfCurrent(owner)
        } finally {
            // Also when the issue fails before its pages, so the source moves on to the next one
            pagesStarted.complete(Unit)
        }
    }

    /**
     * Destroys the downloader subscriptions.
     */
    private fun cancelDownloaderJob() {
        downloaderJob?.cancel()
    }

    /**
     * Creates a download object for every issue and adds them to the downloads queue.
     *
     * @param series the series of the issues to download.
     * @param issues the list of issues to download.
     * @param autoStart whether to start the downloader after enqueing the issues.
     * @return true if the downloader should be started.
     */
    suspend fun queueIssues(series: Series, issues: List<Issue>, autoStart: Boolean): Boolean {
        if (issues.isEmpty()) return false

        val source = sourceManager.get(series.source) ?.takeIf { it.isOnline() } ?: return false
        val wasEmpty = queueState.value.isEmpty()
        val issuesToQueue = withContext(Dispatchers.IO) {
            val downloadedIssueIds = provider.findDownloadedIssueIds(issues, series, source)
            val queuedIssueIds = queueState.value.mapTo(HashSet()) { it.issue.id }
            issues
                // Filter out those already downloaded.
                .filter { it.id !in downloadedIssueIds }
                .asSequence()
                // Add issues to queue from the start.
                .sortedByDescending { it.sourceOrder }
                // Filter out those already enqueued.
                .filter { it.id !in queuedIssueIds }
                // Create a download for each one.
                .map { Download(source, series, it) }
                .toList()
        }

        if (issuesToQueue.isNotEmpty()) {
            addAllToQueue(issuesToQueue)

            // Start downloader if needed
            if (autoStart && wasEmpty) {
                val queuedDownloads = queueState.value.count { !it.source.isPersonalServer }
                val maxDownloadsFromSource = queueState.value
                    .groupBy { it.source }
                    .filterKeys { !it.isPersonalServer }
                    .maxOfOrNull { it.value.size }
                    ?: 0
                if (
                    queuedDownloads > DOWNLOADS_QUEUED_WARNING_THRESHOLD ||
                    maxDownloadsFromSource > ISSUES_PER_SOURCE_QUEUE_WARNING_THRESHOLD
                ) {
                    notifier.onWarning(
                        context.stringResource(
                            MR.strings.download_queue_size_warning,
                            context.stringResource(MR.strings.app_name),
                        ),
                        WARNING_NOTIF_TIMEOUT_MS,
                        NotificationHandler.openUrl(context, LibraryUpdateNotifier.HELP_WARNING_URL),
                    )
                }
                return true
            }
        }
        return false
    }

    /**
     * Downloads an issue.
     *
     * @param download the issue to be downloaded.
     * @param slots the page download slots of the issue's source.
     * @param pagesStarted completed once every page has a slot.
     */
    private suspend fun downloadIssue(download: Download, slots: Semaphore, pagesStarted: CompletableDeferred<Unit>) {
        val seriesDir = provider.getSeriesDir(download.series.title, download.source).getOrElse { e ->
            download.status = Download.State.ERROR
            notifier.onError(e.message, download.issue.name, download.series.title, download.series.id)
            return
        }

        val availSpace = DiskUtil.getAvailableStorageSpace(seriesDir)
        if (availSpace != -1L && availSpace < MIN_DISK_SPACE) {
            download.status = Download.State.ERROR
            notifier.onError(
                context.stringResource(MR.strings.download_insufficient_space),
                download.issue.name,
                download.series.title,
                download.series.id,
            )
            return
        }

        val issueDirname = provider.getIssueDirName(
            download.issue.name,
            download.issue.scanlator,
            download.issue.url,
        )

        // Being stopped after the download is moved into place but before it's indexed leaves a finished download
        // on disk that is still queued, and downloading it again would save a second copy next to it
        if (seriesDir.findFile("$issueDirname.cbz") != null || seriesDir.findFile(issueDirname) != null) {
            seriesDir.findFile(issueDirname + TMP_DIR_SUFFIX)?.delete()
            cache.addIssue(issueDirname, seriesDir, download.series)
            download.status = Download.State.DOWNLOADED
            return
        }

        try {
            val fileRequest = (download.source as? FileDownload)
                ?.takeIf { downloadPreferences.saveIssuesAsCBZ.get() }
                ?.getFileRequest(download.issue.toSourceIssue())
            if (fileRequest != null) {
                slots.withPermit {
                    pagesStarted.complete(Unit)
                    downloadFile(fileRequest, download, seriesDir, issueDirname)
                }
                cache.addIssue(issueDirname, seriesDir, download.series)
                download.status = Download.State.DOWNLOADED
                return
            }

            val tmpDir = seriesDir.createDirectory(issueDirname + TMP_DIR_SUFFIX)!!

            // An unfinished file is downloaded by page if the settings changed since
            tmpDir.findFile(PartialFile.ETAG_FILE)?.let {
                it.delete()
                seriesDir.findFile("$issueDirname.cbz$TMP_DIR_SUFFIX")?.delete()
            }
            if (download.isSingleFile) {
                download.isSingleFile = false
                download.pages = null
            }

            // If the page list already exists, start from the file
            val pageList = download.pages ?: run {
                // Otherwise, pull page list from network and add them to download object
                val pages = download.source.getPages(download.issue.toSourceIssue())

                if (pages.isEmpty()) {
                    throw Exception(context.stringResource(MR.strings.page_list_empty_error))
                }
                pages.mapIndexed { index, page -> Page(index, page.imageUrl) }.also { download.pages = it }
            }

            download.status = Download.State.DOWNLOADING

            // Start downloading images, consider we can have downloaded images already
            coroutineScope {
                pageList.forEach { page ->
                    slots.acquire()
                    // Released on completion, since a page canceled before it starts never runs its body
                    launch(Dispatchers.IO) {
                        getOrDownloadImage(page, download, tmpDir)
                        notifier.onProgressChange(download)
                    }.invokeOnCompletion { slots.release() }
                }
                pagesStarted.complete(Unit)
            }

            // Do after download completes

            if (!isDownloadSuccessful(download, tmpDir)) {
                download.status = Download.State.ERROR
                return
            }

            createComicInfoFile(
                tmpDir,
                download.series,
                download.issue,
                download.source,
            )

            // Only rename the directory if it's downloaded
            if (downloadPreferences.saveIssuesAsCBZ.get()) {
                archiveIssue(seriesDir, issueDirname, tmpDir)
            } else {
                tmpDir.renameTo(issueDirname)
            }
            cache.addIssue(issueDirname, seriesDir, download.series)

            DiskUtil.createNoMediaFile(tmpDir, context)

            download.status = Download.State.DOWNLOADED
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            // If the page list threw, it will resume here
            logcat(LogPriority.ERROR, error)
            download.status = Download.State.ERROR
            notifier.onError(error.message, download.issue.name, download.series.title, download.series.id)
        }
    }

    /**
     * Downloads the issue's own CBZ file, which already has its metadata.
     */
    private suspend fun downloadFile(
        request: Request,
        download: Download,
        seriesDir: UniFile,
        issueDirname: String,
    ) = coroutineScope {
        val progress = Page(0)
        download.isSingleFile = true
        download.pages = listOf(progress)
        download.status = Download.State.DOWNLOADING
        progress.status = Page.State.DownloadImage
        val notifierJob = launch { progress.progressFlow.collect { notifier.onProgressChange(download) } }

        val tmpDir = seriesDir.createDirectory(issueDirname + TMP_DIR_SUFFIX)!!
        val tmpName = "$issueDirname.cbz$TMP_DIR_SUFFIX"
        val file = seriesDir.findFile(tmpName) ?: seriesDir.createFile(tmpName)!!
        val partialFile = PartialFile(file, tmpDir)
        try {
            withRetries { download.source.client.download(request, partialFile, progress) }
        } finally {
            notifierJob.cancel()
        }
        if (!hasPages(file)) {
            file.delete()
            tmpDir.delete()
            throw Exception(context.stringResource(MR.strings.page_list_empty_error))
        }
        check(file.renameTo("$issueDirname.cbz")) { "Failed to rename $tmpName" }
        tmpDir.delete()
        progress.progress = 100
        progress.status = Page.State.Ready
        notifier.onProgressChange(download)
    }

    private fun hasPages(file: UniFile): Boolean = file.length() > 0 && file.archiveReader(context).use { reader ->
        reader.useEntries { entries ->
            entries.any { it.isFile && ImageUtil.isImage(it.name) { reader.getInputStream(it.name)!! } }
        }
    }

    /**
     * Gets the image from the filesystem if it exists or downloads it otherwise.
     *
     * @param page the page to download.
     * @param download the download of the page.
     * @param tmpDir the temporary directory of the download.
     */
    private suspend fun getOrDownloadImage(page: Page, download: Download, tmpDir: UniFile) {
        // If the image URL is empty, do nothing
        if (page.imageUrl == null) {
            return
        }

        val digitCount = (download.pages?.size ?: 0).toString().length.coerceAtLeast(3)
        val filename = "%0${digitCount}d".format(Locale.ENGLISH, page.number)

        // Try to find the image file
        val imageFile = tmpDir.listFiles()?.firstOrNull {
            isDownloadedPageImage(it.name ?: return@firstOrNull false, filename)
        }

        try {
            // If the image is already downloaded, do nothing. Otherwise download from network
            val file = when {
                imageFile != null -> imageFile
                else -> copyImageFromCache(page.imageUrl, tmpDir, filename)
                    ?: downloadImage(page, download.source, tmpDir, filename)
            }

            // When the page is ready, set page path, progress (just in case) and status
            page.uri = file.uri
            page.progress = 100
            page.status = Page.State.Ready
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            // Mark this page as error and allow to download the remaining
            page.progress = 0
            page.status = Page.State.Error(e)
            notifier.onError(e.message, download.issue.name, download.series.title, download.series.id)
        }
    }

    /**
     * Downloads the image from network to a file in tmpDir.
     *
     * @param page the page to download.
     * @param source the source of the page.
     * @param tmpDir the temporary directory of the download.
     * @param filename the filename of the image.
     */
    private suspend fun downloadImage(page: Page, source: Source, tmpDir: UniFile, filename: String): UniFile {
        page.status = Page.State.DownloadImage
        page.progress = 0
        return withRetries {
            val file = tmpDir.findFile("$filename.tmp")
                ?: tmpDir.createFile("$filename.tmp")!!

            try {
                source.fetchImage(page.imageUrl!!, page, file.length()).use {
                    it.body.source().saveTo(
                        // If the server supports partial downloads (HTTP 206),
                        // append to the existing file.
                        // Otherwise, start from scratch and overwrite the file.
                        stream = file.openOutputStream(it.code == 206),
                    )
                    val extension = getImageExtension(it, file)
                    file.renameTo("$filename.$extension")
                }
            } catch (e: HttpException) {
                if (e.code == 416) {
                    file.delete()
                }
                throw e
            }
            file
        }
    }

    /**
     * Retries 3 times, waiting 2, 4 and 8 seconds between attempts.
     */
    private suspend fun <T> withRetries(block: suspend () -> T): T = flow { emit(block()) }
        .retryWhen { _, attempt ->
            if (attempt < 3) {
                delay((2L shl attempt.toInt()).seconds)
                true
            } else {
                false
            }
        }
        .first()

    /**
     * Copies the image from cache to file in tmpDir, or returns null when it isn't cached.
     *
     * @param imageUrl the url of the image.
     * @param tmpDir the temporary directory of the download.
     * @param filename the filename of the image.
     */
    private suspend fun copyImageFromCache(imageUrl: String, tmpDir: UniFile, filename: String): UniFile? {
        val tmpFile = issueCache.openImage(imageUrl)?.use { input ->
            // Delete temp file if it exists
            tmpDir.findFile("$filename.tmp")?.delete()
            tmpDir.createFile("$filename.tmp")!!.also { tmpFile ->
                tmpFile.openOutputStream().use { output ->
                    input.copyTo(output)
                }
            }
        } ?: return null
        issueCache.removeImage(imageUrl)
        val extension = tmpFile.openInputStream().use { ImageUtil.findImageType(it) } ?: return tmpFile
        tmpFile.renameTo("$filename.${extension.extension}")
        return tmpFile
    }

    /**
     * Returns the extension of the downloaded image from the network response, or if it's null,
     * analyze the file. If everything fails, assume it's a jpg.
     *
     * @param response the network response of the image.
     * @param file the file where the image is already downloaded.
     */
    private fun getImageExtension(response: Response, file: UniFile): String {
        val mime = response.body.contentType()?.run { if (type == "image") "image/$subtype" else null }
        return ImageUtil.getExtensionFromMimeType(mime) { file.openInputStream() }
    }

    /**
     * Checks if the download was successful.
     *
     * @param download the download to check.
     * @param tmpDir the directory where the download is currently stored.
     */
    private fun isDownloadSuccessful(
        download: Download,
        tmpDir: UniFile,
    ): Boolean {
        // Page list hasn't been initialized
        val downloadPageCount = download.pages?.size ?: return false

        // Ensure that all pages have been downloaded
        if (download.downloadedImages != downloadPageCount) {
            return false
        }

        // Ensure that the issue folder has all the pages
        val downloadedImagesCount = tmpDir.listFiles().orEmpty().count {
            val fileName = it.name.orEmpty()
            when {
                fileName in listOf(COMIC_INFO_FILE, NOMEDIA_FILE) -> false
                fileName.endsWith(".tmp") -> false
                // Only count the first split page and not the others
                fileName.contains("__") && !fileName.endsWith("__001.jpg") -> false
                else -> true
            }
        }
        return downloadedImagesCount == downloadPageCount
    }

    /**
     * Checks if the file name matches a downloaded page image.
     *
     * @param fileName Name of the file to check
     * @param pagePrefix Expected page prefix (e.g., "001")
     */
    private fun isDownloadedPageImage(fileName: String, pagePrefix: String): Boolean =
        !fileName.endsWith(".tmp") && (
            fileName.startsWith("$pagePrefix.") ||
                fileName.startsWith("${pagePrefix}__001.")
            )

    /**
     * Archive the issue pages as a CBZ.
     */
    private fun archiveIssue(
        seriesDir: UniFile,
        dirname: String,
        tmpDir: UniFile,
    ) {
        val zip = seriesDir.createFile("$dirname.cbz$TMP_DIR_SUFFIX")!!
        ZipWriter(context, zip).use { writer ->
            tmpDir.listFiles()?.forEach { file ->
                writer.write(file)
            }
        }
        zip.renameTo("$dirname.cbz")
        tmpDir.delete()
    }

    /**
     * Creates a ComicInfo.xml file inside the given directory.
     */
    private suspend fun createComicInfoFile(
        dir: UniFile,
        series: Series,
        issue: Issue,
        source: Source,
    ) {
        val categories = getCategories.await(series.id).map { it.name.trim() }.takeUnless { it.isEmpty() }
        val urls = listOfNotNull(source.getWebUrl(issue.toSourceIssue()))

        val comicInfo = getComicInfo(
            series,
            issue,
            urls,
            categories,
            source.name,
        )

        // Remove the old file
        dir.findFile(COMIC_INFO_FILE)?.delete()
        dir.createFile(COMIC_INFO_FILE)!!.openOutputStream().use {
            val comicInfoString = xml.encodeToString(ComicInfo.serializer(), comicInfo)
            it.write(comicInfoString.toByteArray())
        }
    }

    /**
     * Returns true if all the queued downloads are in DOWNLOADED or ERROR state.
     */
    private fun areAllDownloadsFinished(): Boolean {
        return queueState.value.none { it.status.value <= Download.State.DOWNLOADING.value }
    }

    private fun addAllToQueue(downloads: List<Download>) {
        _queueState.update { queue ->
            // Callers filter off the queue's thread, so an issue may have been queued in the meantime
            val queuedIssueIds = queue.mapTo(HashSet()) { it.issue.id }
            val toAdd = downloads.filter { it.issue.id !in queuedIssueIds }
            toAdd.forEach { download ->
                download.status = Download.State.QUEUE
            }
            store.addAll(toAdd)
            queue + toAdd
        }
    }

    private fun removeFromQueue(download: Download) {
        _queueState.update {
            store.remove(download)
            if (download.status == Download.State.DOWNLOADING || download.status == Download.State.QUEUE) {
                download.status = Download.State.NOT_DOWNLOADED
            }
            it - download
        }
    }

    private inline fun removeFromQueueIf(predicate: (Download) -> Boolean) {
        _queueState.update { queue ->
            val downloads = queue.filter { predicate(it) }
            store.removeAll(downloads)
            downloads.forEach { download ->
                if (download.status == Download.State.DOWNLOADING || download.status == Download.State.QUEUE) {
                    download.status = Download.State.NOT_DOWNLOADED
                }
            }
            queue - downloads
        }
    }

    private fun removeFromQueue(issues: List<Issue>) {
        val issueIds = issues.map { it.id }
        removeFromQueueIf { it.issue.id in issueIds }
    }

    suspend fun removeFromQueue(series: Series) = lock.withLock {
        deletingPartialFiles { removeFromQueueIf { it.series.id == series.id } }
    }

    private fun internalClearQueue() {
        _queueState.update {
            it.forEach { download ->
                if (download.status == Download.State.DOWNLOADING || download.status == Download.State.QUEUE) {
                    download.status = Download.State.NOT_DOWNLOADED
                }
            }
            store.clear()
            emptyList()
        }
    }

    /**
     * Replaces the queue with [transform] applied to the current queue. It runs under the lock, so downloads
     * queued or removed meanwhile aren't lost to a stale copy of the queue.
     */
    suspend fun updateQueue(transform: (List<Download>) -> List<Download>) = editQueue {
        // One update, since issues are queued without the lock
        _queueState.update { queue ->
            val downloads = transform(queue).distinctBy { it.issue.id }
            val kept = downloads.mapTo(HashSet()) { it.issue.id }
            queue.forEach { download ->
                if (download.issue.id !in kept &&
                    (download.status == Download.State.DOWNLOADING || download.status == Download.State.QUEUE)
                ) {
                    download.status = Download.State.NOT_DOWNLOADED
                }
            }
            downloads.forEach { it.status = Download.State.QUEUE }
            store.clear()
            store.addAll(downloads)
            downloads
        }
    }

    /**
     * Removes [issues] from the queue, keeping the state of the downloads that stay.
     */
    suspend fun dequeue(issues: List<Issue>) = editQueue {
        removeFromQueue(issues)
    }

    /**
     * Files can be large, so the unfinished ones of the downloads that [edit] removes aren't kept.
     */
    private inline fun deletingPartialFiles(edit: () -> Unit) {
        val before = queueState.value
        edit()
        val kept = queueState.value.mapTo(HashSet()) { it.issue.id }
        val removed = before.filter { it.source is FileDownload && it.issue.id !in kept }
        if (removed.isNotEmpty()) deletePartialFiles(removed)
    }

    private fun deletePartialFiles(downloads: List<Download>) {
        val previousJob = downloaderJob
        scope.launch(Dispatchers.IO) {
            // Canceled by now, but it can still be writing
            if (previousJob?.isCancelled == true) previousJob.join()
            downloads.forEach { download ->
                val issue = download.issue
                if (queueState.value.any { it.issue.id == issue.id }) return@forEach
                val seriesDir = provider.findSeriesDir(download.series.title, download.source) ?: return@forEach
                val dirname = provider.getIssueDirName(issue.name, issue.scanlator, issue.url)
                seriesDir.findFile("$dirname.cbz$TMP_DIR_SUFFIX")?.delete()
                seriesDir.findFile(dirname + TMP_DIR_SUFFIX)?.delete()
            }
        }
    }

    private suspend inline fun editQueue(edit: () -> Unit) = lock.withLock {
        val wasRunning = isRunning
        if (wasRunning) pauseLocked()

        deletingPartialFiles(edit)

        if (wasRunning) {
            if (queueState.value.isEmpty()) stopLocked() else startLocked()
        }
    }

    companion object {
        const val TMP_DIR_SUFFIX = "_tmp"
        const val WARNING_NOTIF_TIMEOUT_MS = 30_000L
        const val ISSUES_PER_SOURCE_QUEUE_WARNING_THRESHOLD = 15
        private const val DOWNLOADS_QUEUED_WARNING_THRESHOLD = 30
    }
}

// Arbitrary minimum required space to start a download: 200 MB
private const val MIN_DISK_SPACE = 200L * 1024 * 1024
