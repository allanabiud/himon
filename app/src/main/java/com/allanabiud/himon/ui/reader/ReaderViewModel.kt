package com.allanabiud.himon.ui.reader

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.allanabiud.himon.core.common.storage.nameWithoutExtension
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.AppCoroutineScope
import com.allanabiud.himon.data.cache.CoverCache
import com.allanabiud.himon.data.cache.IssueCache
import com.allanabiud.himon.data.download.DownloadCache
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.data.download.DownloadProvider
import com.allanabiud.himon.data.download.model.Download
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.data.saver.Image
import com.allanabiud.himon.data.saver.ImageSaver
import com.allanabiud.himon.data.saver.Location
import com.allanabiud.himon.domain.base.BasePreferences
import com.allanabiud.himon.domain.download.service.DownloadPreferences
import com.allanabiud.himon.domain.history.interactor.GetNextIssues
import com.allanabiud.himon.domain.history.interactor.UpsertHistory
import com.allanabiud.himon.domain.history.model.HistoryUpdate
import com.allanabiud.himon.domain.issue.interactor.GetIssuesBySeriesId
import com.allanabiud.himon.domain.issue.interactor.SyncReadingProgress
import com.allanabiud.himon.domain.issue.interactor.UpdateIssue
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.issue.service.getIssueSort
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.interactor.GetSeries
import com.allanabiud.himon.domain.series.interactor.SetSeriesViewerFlags
import com.allanabiud.himon.domain.series.interactor.UpdateSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.readerOrientation
import com.allanabiud.himon.domain.series.model.readingMode
import com.allanabiud.himon.domain.source.model.toSourceIssue
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.local.LocalSource
import com.allanabiud.himon.local.LocalSources
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.ui.reader.loader.DownloadPageLoader
import com.allanabiud.himon.ui.reader.loader.HttpPageLoader
import com.allanabiud.himon.ui.reader.loader.IssueLoader
import com.allanabiud.himon.ui.reader.model.InsertPage
import com.allanabiud.himon.ui.reader.model.ReaderIssue
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.ui.reader.model.ViewerIssues
import com.allanabiud.himon.ui.reader.panel.GuidedStep
import com.allanabiud.himon.ui.reader.setting.ReaderOrientation
import com.allanabiud.himon.ui.reader.setting.ReaderPreferences
import com.allanabiud.himon.ui.reader.setting.ReadingMode
import com.allanabiud.himon.util.editCover
import com.allanabiud.himon.util.issue.filterDownloaded
import com.allanabiud.himon.util.issue.removeDuplicates
import com.allanabiud.himon.util.lang.byteSize
import com.allanabiud.himon.util.storage.DiskUtil
import com.allanabiud.himon.util.storage.cacheImageDir
import com.allanabiud.himon.util.system.activeNetworkState
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Presenter used by the activity to perform background operations.
 */
@AssistedInject
class ReaderViewModel(
    @Assisted private val savedState: SavedStateHandle,
    @AppCoroutineScope private val appScope: CoroutineScope,
    private val context: Context,
    private val sourceManager: SourceManager,
    private val downloadManager: DownloadManager,
    private val downloadProvider: DownloadProvider,
    private val imageSaver: ImageSaver,
    val readerPreferences: ReaderPreferences,
    private val basePreferences: BasePreferences,
    private val downloadPreferences: DownloadPreferences,
    private val getSeries: GetSeries,
    private val getIssuesBySeriesId: GetIssuesBySeriesId,
    private val getNextIssues: GetNextIssues,
    private val upsertHistory: UpsertHistory,
    private val updateIssue: UpdateIssue,
    private val syncReadingProgress: SyncReadingProgress,
    private val setSeriesViewerFlags: SetSeriesViewerFlags,
    private val libraryPreferences: LibraryPreferences,
    private val localSources: LocalSources,
    private val updateSeries: UpdateSeries,
    private val coverCache: CoverCache,
    private val issueCache: IssueCache,
    private val downloadCache: DownloadCache,
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(ReaderViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): ReaderViewModel {
            return create(extras.createSavedStateHandle())
        }

        fun create(@Assisted savedState: SavedStateHandle): ReaderViewModel
    }

    private val mutableState = MutableStateFlow(State())
    val state = mutableState.asStateFlow()

    /**
     * Ids of the series and issue the reader was launched with, taken from the activity intent.
     */
    val seriesId = savedState.get<Long>("series") ?: -1L
    private val initialIssueId = savedState.get<Long>("issue") ?: -1L

    /**
     * The comic file the reader was opened with from another app. Nothing is saved about it, so it has a series and
     * issue that aren't in the database.
     */
    private val openedFile = savedState.get<String>("file")?.toUri()

    val isOpenedFile = openedFile != null

    val hasValidArgs = isOpenedFile || (seriesId != -1L && initialIssueId != -1L)

    private val eventChannel = Channel<Event>()
    val eventFlow = eventChannel.receiveAsFlow()

    /**
     * The series loaded in the reader. It can be null when instantiated for a short time.
     */
    val series: Series?
        get() = state.value.series

    /**
     * The source of the series loaded in the reader. Null until it has been resolved.
     */
    val source: Source?
        get() = state.value.source

    /**
     * The issue id of the currently loaded issue. Used to restore from process kill.
     */
    private var issueId = savedState.get<Long>("issue_id") ?: -1L
        set(value) {
            savedState["issue_id"] = value
            field = value
        }

    /**
     * The visible page index of the currently loaded issue. Used to restore from process kill.
     */
    private var issuePageIndex = savedState.get<Int>("page_index") ?: -1
        set(value) {
            savedState["page_index"] = value
            field = value
        }

    /**
     * What guided reading last showed, to go on from there once the screen was rotated. Null while it isn't active.
     */
    var guidedStep: GuidedStep? = null

    /**
     * The issue loader for the loaded series. It'll be null until [series] is set.
     */
    private var loader: IssueLoader? = null

    /**
     * The time the issue was started reading
     */
    private var issueReadStartTime: Instant? = null

    // Serializes the progress writes, which outlive the reader, so they are applied in order
    private val progressWrites = Mutex()

    // Set on Main, flushed from the issue load too
    @Volatile
    private var pendingProgressIssue: ReaderIssue? = null
    private var pendingProgressSave: Job? = null

    private var issueToDownload: Download? = null

    private var unfilteredIssueList: List<Issue>? = null

    private suspend fun getUnfilteredIssueList(): List<Issue> {
        return unfilteredIssueList
            ?: getIssuesBySeriesId.await(series!!.id, applyScanlatorFilter = false)
                .also { unfilteredIssueList = it }
    }

    /**
     * Issue list for the active series. Loaded by [init].
     */
    private lateinit var issueList: List<ReaderIssue>

    private suspend fun loadIssueList(): List<ReaderIssue> {
        val series = series!!
        val issues = getIssuesBySeriesId.await(series.id, applyScanlatorFilter = true)
            .let { filtered ->
                if (filtered.any { it.id == issueId }) {
                    filtered
                } else {
                    filtered + getUnfilteredIssueList().filter { it.id == issueId }
                }
            }

        val selectedIssue = issues.find { it.id == issueId }
            ?: error("Requested issue of id $issueId not found in issue list")

        val issuesForReader = when {
            (readerPreferences.skipRead.get() || readerPreferences.skipFiltered.get()) -> {
                val filteredIssues = issues.filterNot {
                    when {
                        readerPreferences.skipRead.get() && it.read -> true
                        readerPreferences.skipFiltered.get() -> {
                            (series.unreadFilterRaw == Series.ISSUE_SHOW_READ && !it.read) ||
                                (series.unreadFilterRaw == Series.ISSUE_SHOW_UNREAD && it.read) ||
                                (
                                    series.downloadedFilterRaw == Series.ISSUE_SHOW_DOWNLOADED &&
                                        !downloadManager.isIssueDownloaded(
                                            it.name,
                                            it.scanlator,
                                            it.url,
                                            series.title,
                                            series.source,
                                        )
                                    ) ||
                                (
                                    series.downloadedFilterRaw == Series.ISSUE_SHOW_NOT_DOWNLOADED &&
                                        downloadManager.isIssueDownloaded(
                                            it.name,
                                            it.scanlator,
                                            it.url,
                                            series.title,
                                            series.source,
                                        )
                                    ) ||
                                (series.bookmarkedFilterRaw == Series.ISSUE_SHOW_BOOKMARKED && !it.bookmark) ||
                                (series.bookmarkedFilterRaw == Series.ISSUE_SHOW_NOT_BOOKMARKED && it.bookmark)
                        }
                        else -> false
                    }
                }

                if (filteredIssues.any { it.id == issueId }) {
                    filteredIssues
                } else {
                    filteredIssues + listOf(selectedIssue)
                }
            }
            else -> issues
        }

        return issuesForReader
            .sortedWith(getIssueSort(series, sortDescending = false))
            .run {
                if (readerPreferences.skipDupe.get()) {
                    removeDuplicates(selectedIssue)
                } else {
                    this
                }
            }
            .run {
                if (basePreferences.downloadedOnly.get()) {
                    filterDownloaded(series, downloadCache)
                } else {
                    this
                }
            }
            .map(::ReaderIssue)
    }

    private var incognitoMode: Boolean = false
    private val downloadAheadAmount = downloadPreferences.autoDownloadWhileReading.get()

    init {
        // To save state
        state.map { it.viewerIssues?.currIssue }
            .distinctUntilChanged()
            .filterNotNull()
            .onEach { currentIssue ->
                if (issuePageIndex >= 0) {
                    // Restore from SavedState
                    currentIssue.requestedPage = issuePageIndex
                } else if (!currentIssue.issue.read) {
                    currentIssue.requestedPage = currentIssue.issue.lastPageRead
                }
                issueId = currentIssue.issue.id
            }
            .launchIn(viewModelScope)

        if (hasValidArgs) {
            viewModelScope.launch { init() }
        }
    }

    override fun onCleared() {
        val currentIssues = state.value.viewerIssues
        if (currentIssues != null) {
            currentIssues.unref()
            issueToDownload?.let {
                // viewModelScope is already cancelled here
                appScope.launch { downloadManager.addDownloadsToStartOfQueue(listOf(it)) }
            }
        }
    }

    /**
     * Called when the user pressed the back button and is going to leave the reader. Used to
     * trigger deletion of the downloaded issues.
     */
    fun onActivityFinish() {
        deletePendingIssues()
    }

    /**
     * Initializes this presenter with the [seriesId] and [initialIssueId] the reader was launched
     * with. This method will fetch the series from the database and initialize the initial issue.
     * Failures are reported through [State.initError].
     */
    private suspend fun init() {
        withContext(Dispatchers.IO) {
            try {
                if (openedFile != null) {
                    openFile(openedFile)
                    return@withContext
                }
                val series = getSeries.await(seriesId) ?: error("Requested series of id $seriesId not found")
                val source = sourceManager.getOrStub(series.source)
                incognitoMode = basePreferences.incognitoMode.get()
                mutableState.update { it.copy(series = series, source = source) }
                if (issueId == -1L) issueId = initialIssueId

                loader = IssueLoader(
                    context,
                    downloadManager,
                    downloadProvider,
                    issueCache,
                    appScope,
                    ::canLoadAhead,
                    series,
                    source,
                )

                if (!incognitoMode) {
                    withTimeoutOrNull(PROGRESS_PULL_TIMEOUT) { syncReadingProgress.pull(series) }
                }
                issueList = loadIssueList()
                loadIssue(loader!!, issueList.first { issueId == it.issue.id })
            } catch (e: Throwable) {
                if (e is CancellationException) {
                    throw e
                }
                mutableState.update { it.copy(initError = e) }
            }
        }
    }

    private suspend fun openFile(uri: Uri) {
        val file = UniFile.fromUri(context, uri) ?: error("Failed to open $uri")
        val name = file.nameWithoutExtension ?: uri.lastPathSegment.orEmpty()
        val series = Series.create().copy(source = LocalSource.ID, title = name, initialized = true)
        incognitoMode = true
        mutableState.update { it.copy(series = series) }

        val loader = IssueLoader(
            context,
            downloadManager,
            downloadProvider,
            issueCache,
            appScope,
            ::canLoadAhead,
            series,
            sourceManager.getOrStub(series.source),
            openedFile = file,
        )
        this.loader = loader
        issueList = listOf(ReaderIssue(Issue.create().copy(name = name, url = uri.toString())))
        loadIssue(loader, issueList.single())
    }

    /**
     * Loads the given [issue] with this [loader] and updates the currently active issues.
     * Callers must handle errors.
     */
    private suspend fun loadIssue(
        loader: IssueLoader,
        issue: ReaderIssue,
    ): ViewerIssues {
        loader.loadIssue(issue)

        val issuePos = issueList.indexOf(issue)
        val newIssues = ViewerIssues(
            issue,
            issueList.getOrNull(issuePos - 1),
            issueList.getOrNull(issuePos + 1),
        )
        preloadNextIssueAfter(newIssues)

        withContext(Dispatchers.Main) {
            val toDownload = cancelQueuedDownloads(newIssues.currIssue)
            mutableState.update {
                // Add new references first to avoid unnecessary recycling
                newIssues.ref()
                it.viewerIssues?.unref()

                issueToDownload = toDownload
                it.copy(
                    viewerIssues = newIssues,
                    bookmarked = newIssues.currIssue.issue.bookmark,
                )
            }
        }
        return newIssues
    }

    /**
     * Called when the user changed to the given [issue] when changing pages from the viewer.
     * It's used only to set this issue as active.
     */
    private fun loadNewIssue(issue: ReaderIssue) {
        val loader = loader ?: return

        viewModelScope.launch(Dispatchers.IO) {
            logcat { "Loading ${issue.issue.url}" }

            updateHistory()
            restartReadTimer()

            try {
                loadIssue(loader, issue)
            } catch (e: Throwable) {
                if (e is CancellationException) {
                    throw e
                }
                logcat(LogPriority.ERROR, e)
            }
        }
    }

    /**
     * Called when the user is going to load the prev/next issue through the toolbar buttons.
     */
    private suspend fun loadAdjacent(issue: ReaderIssue) {
        val loader = loader ?: return

        logcat { "Loading adjacent ${issue.issue.url}" }

        mutableState.update { it.copy(isLoadingAdjacentIssue = true) }
        try {
            withContext(Dispatchers.IO) {
                loadIssue(loader, issue)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) {
                throw e
            }
            logcat(LogPriority.ERROR, e)
        } finally {
            mutableState.update { it.copy(isLoadingAdjacentIssue = false) }
        }
    }

    private var nextIssuePreloadJob: Job? = null

    /**
     * Preloads the next issue of [issues] once the current one has loaded, so it doesn't take bandwidth from the
     * pages being read. Skipped when loading ahead isn't allowed on this network.
     */
    private fun preloadNextIssueAfter(issues: ViewerIssues) {
        val nextIssue = issues.nextIssue ?: return
        nextIssuePreloadJob?.cancel()
        nextIssuePreloadJob = viewModelScope.launch(Dispatchers.IO) {
            if (!canLoadAhead()) return@launch
            val current = issues.currIssue
            // Only online pages load in the background; other loaders load a page once it's shown
            if (current.pageLoader is HttpPageLoader) {
                current.pages.orEmpty().forEach { page ->
                    page.statusFlow.first { it == Page.State.Ready || it is Page.State.Error }
                }
            }
            preload(nextIssue)
        }
    }

    /**
     * Whether online issues may load past the pages near the one being read.
     */
    private fun canLoadAhead(): Boolean =
        !readerPreferences.loadAheadOnlyOverWifi.get() || context.activeNetworkState().isWifi

    /**
     * Called when the viewers decide it's a good time to preload an [issue] and improve the UX so
     * that the user doesn't have to wait too long to continue reading.
     */
    suspend fun preload(issue: ReaderIssue) {
        if (issue.state is ReaderIssue.State.Loaded || issue.state == ReaderIssue.State.Loading) {
            return
        }

        if (issue.pageLoader?.isLocal == false) {
            val series = series ?: return
            val dbIssue = issue.issue
            val source = state.value.source ?: return
            val isDownloaded = downloadManager.isIssueDownloadedOnDisk(
                dbIssue.name,
                dbIssue.scanlator,
                dbIssue.url,
                series.title,
                source,
            )
            if (isDownloaded) {
                issue.state = ReaderIssue.State.Wait
            }
        }

        if (issue.state != ReaderIssue.State.Wait && issue.state !is ReaderIssue.State.Error) {
            return
        }

        val loader = loader ?: return
        try {
            logcat { "Preloading ${issue.issue.url}" }
            loader.loadIssue(issue)
        } catch (e: Throwable) {
            if (e is CancellationException) {
                throw e
            }
            return
        }
        eventChannel.trySend(Event.ReloadViewerIssues)
    }

    /**
     * Called every time a page changes on the reader. Used to mark the flag of issues being
     * read, enqueue downloaded issue deletion, and updating the active issue if this
     * [page]'s issue is different from the currently active.
     */
    fun onPageSelected(page: ReaderPage) {
        // InsertPage doesn't change page progress
        if (page is InsertPage) {
            return
        }

        val selectedIssue = page.issue
        val pages = selectedIssue.pages ?: return

        // Save last page read and mark as read if needed
        updateIssueProgress(selectedIssue, page)

        if (selectedIssue != getCurrentIssue()) {
            logcat { "Setting ${selectedIssue.issue.url} as active" }
            loadNewIssue(selectedIssue)
        }

        val inDownloadRange = page.number.toDouble() / pages.size > 0.25
        if (inDownloadRange) {
            downloadNextIssues()
        }

        eventChannel.trySend(Event.PageChanged)
    }

    private fun downloadNextIssues() {
        if (downloadAheadAmount == 0) return
        val series = series ?: return

        // Only download ahead if current + next issue is already downloaded too to avoid jank
        if (getCurrentIssue()?.pageLoader !is DownloadPageLoader) return
        val nextIssue = state.value.viewerIssues?.nextIssue?.issue ?: return

        viewModelScope.launch(Dispatchers.IO) {
            val isNextIssueDownloaded = downloadManager.isIssueDownloaded(
                nextIssue.name,
                nextIssue.scanlator,
                nextIssue.url,
                series.title,
                series.source,
            )
            if (!isNextIssueDownloaded) return@launch

            val issuesToDownload = getNextIssues.await(series.id, nextIssue.id).run {
                if (readerPreferences.skipDupe.get()) {
                    removeDuplicates(nextIssue)
                } else {
                    this
                }
            }.take(downloadAheadAmount)

            downloadManager.downloadIssues(
                series,
                issuesToDownload,
            )
        }
    }

    /**
     * Removes [currentIssue] from download queue
     * if setting is enabled and [currentIssue] is queued for download
     */
    private suspend fun cancelQueuedDownloads(currentIssue: ReaderIssue): Download? {
        return downloadManager.getQueuedDownloadOrNull(currentIssue.issue.id)?.also {
            downloadManager.cancelQueuedDownloads(listOf(it))
        }
    }

    /**
     * Determines if deleting option is enabled and nth to last issue actually exists.
     * If both conditions are satisfied enqueues issue for delete
     * @param currentIssue current issue, which is going to be marked as read.
     */
    private suspend fun deleteIssueIfNeeded(currentIssue: ReaderIssue) {
        val removeAfterReadSlots = downloadPreferences.removeAfterReadSlots.get()
        if (removeAfterReadSlots == -1) return

        // Determine which issue should be deleted and enqueue
        val currentIssuePosition = issueList.indexOf(currentIssue)
        val issueToDelete = issueList.getOrNull(currentIssuePosition - removeAfterReadSlots)

        // If issue is completely read, no need to download it
        issueToDownload = null

        if (issueToDelete == null || !issueToDelete.issue.read) return

        val markDuplicateAsRead = libraryPreferences.markDuplicateReadIssueAsRead.get()
            .contains(LibraryPreferences.MARK_DUPLICATE_ISSUE_READ_EXISTING)
        val duplicateIssues = if (markDuplicateAsRead) {
            getUnfilteredIssueList()
                .filter {
                    it.id != issueToDelete.issue.id &&
                        it.isRecognizedNumber &&
                        it.duplicateKey == issueToDelete.issue.duplicateKey
                }
                // The list is loaded once, before these were marked read along with issueToDelete
                .map { it.copy(read = true) }
        } else {
            emptyList()
        }
        enqueueDeleteIssues(listOf(issueToDelete.issue) + duplicateIssues)
    }

    /**
     * Saves the issue progress (last read page and whether it's read)
     * if incognito mode isn't on.
     *
     * Completing an issue is saved right away. Other page changes are saved once the reader settles on a page, or
     * when [saveIssueProgress] is called, so flipping through pages doesn't write to the database on every page.
     */
    private fun updateIssueProgress(readerIssue: ReaderIssue, page: Page) {
        val pageIndex = page.index

        mutableState.update {
            it.copy(currentPage = pageIndex + 1)
        }
        readerIssue.requestedPage = pageIndex
        issuePageIndex = pageIndex

        if (incognitoMode || page.status is Page.State.Error) return

        val read = readerIssue.issue.read || readerIssue.pages?.lastIndex == pageIndex
        // A page change in another issue would replace that issue's pending save
        if (pendingProgressIssue != readerIssue) saveIssueProgress()
        readerIssue.update { it.copy(lastPageRead = pageIndex, read = read) }
        pendingProgressSave?.cancel()

        if (readerIssue.pages?.lastIndex == pageIndex) {
            pendingProgressIssue = null
            writeIssueProgress(readerIssue, onComplete = true)
        } else {
            pendingProgressIssue = readerIssue
            pendingProgressSave = viewModelScope.launch {
                delay(PROGRESS_SAVE_DELAY)
                saveIssueProgress()
            }
        }
    }

    /**
     * Writes the progress of the issue whose page change hasn't been saved yet.
     */
    private fun saveIssueProgress() {
        val readerIssue = pendingProgressIssue ?: return
        pendingProgressIssue = null
        writeIssueProgress(readerIssue, onComplete = false)
    }

    /**
     * Writes the progress of [readerIssue] on the app scope, so it's saved even when the reader is closing.
     */
    private fun writeIssueProgress(readerIssue: ReaderIssue, onComplete: Boolean) {
        // Immediate and through the mutex, which is fair, so the writes land in the order they were made
        appScope.launch(Dispatchers.Main.immediate) {
            progressWrites.withLock {
                if (onComplete) updateIssueProgressOnComplete(readerIssue)

                val issue = readerIssue.issue
                updateIssue.await(
                    IssueUpdate(issue.id) {
                        read = issue.read
                        lastPageRead = issue.lastPageRead
                        // Not every source tells it, and the progress is shown out of it
                        pageCount = readerIssue.pages?.size
                    },
                )
                // Just opening an issue would otherwise reset the progress its source has
                if (issue.read || issue.lastPageRead > 0) syncReadingProgress.queue(listOf(issue))
            }
        }
    }

    private suspend fun updateIssueProgressOnComplete(readerIssue: ReaderIssue) {
        deleteIssueIfNeeded(readerIssue)

        val markDuplicateAsRead = libraryPreferences.markDuplicateReadIssueAsRead.get()
            .contains(LibraryPreferences.MARK_DUPLICATE_ISSUE_READ_EXISTING)
        if (!markDuplicateAsRead) return

        val duplicateUnreadIssues = getUnfilteredIssueList()
            .filter { issue ->
                !issue.read &&
                    issue.isRecognizedNumber &&
                    issue.duplicateKey == readerIssue.issue.duplicateKey
            }
        updateIssue.awaitAll(duplicateUnreadIssues.map { IssueUpdate(it.id) { read = true } })
        syncReadingProgress.queue(duplicateUnreadIssues)
    }

    fun restartReadTimer() {
        issueReadStartTime = Clock.System.now()
    }

    /**
     * Saves the issue last read history on the app scope, so it's written even when the reader is closing.
     */
    fun saveHistory() {
        // Immediate so the read time is taken when the reader pauses
        appScope.launch(Dispatchers.Main.immediate) { updateHistory() }
    }

    /**
     * Saves the issue last read history if incognito mode isn't on.
     */
    private suspend fun updateHistory() {
        saveIssueProgress()
        getCurrentIssue()?.let { readerIssue ->
            if (incognitoMode) return@let

            val issueId = readerIssue.issue.id
            val endTime = Clock.System.now()
            val sessionReadDuration = issueReadStartTime?.let { (endTime - it).inWholeMilliseconds } ?: 0
            issueReadStartTime = null

            upsertHistory.await(HistoryUpdate(issueId, endTime, sessionReadDuration))
        }
    }

    /**
     * Called from the activity to load and set the next issue as active.
     */
    suspend fun loadNextIssue() {
        val nextIssue = state.value.viewerIssues?.nextIssue ?: return
        loadAdjacent(nextIssue)
    }

    /**
     * Called from the activity to load and set the previous issue as active.
     */
    suspend fun loadPreviousIssue() {
        val prevIssue = state.value.viewerIssues?.prevIssue ?: return
        loadAdjacent(prevIssue)
    }

    /**
     * Returns the currently active issue.
     */
    private fun getCurrentIssue(): ReaderIssue? {
        return state.value.currentIssue
    }

    fun getIssueUrl(): String? {
        val issue = getCurrentIssue()?.issue ?: return null
        val source = state.value.source ?: return null

        return try {
            source.getWebUrl(issue.toSourceIssue())
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            null
        }
    }

    /**
     * Bookmarks the currently active issue.
     */
    fun toggleIssueBookmark() {
        val readerIssue = getCurrentIssue() ?: return
        val bookmarked = !readerIssue.issue.bookmark
        readerIssue.update { it.copy(bookmark = bookmarked) }

        // On Main so quick toggles are saved in order
        viewModelScope.launch {
            updateIssue.await(
                IssueUpdate(readerIssue.issue.id) {
                    bookmark = bookmarked
                },
            )
        }

        mutableState.update {
            it.copy(
                bookmarked = bookmarked,
            )
        }
    }

    /**
     * Returns the viewer position used by this series or the default one.
     */
    fun getSeriesReadingMode(): Int {
        val readingMode = ReadingMode.fromPreference(series?.readingMode?.toInt())
        return if (readingMode == ReadingMode.DEFAULT) defaultReadingMode.flagValue else readingMode.flagValue
    }

    /**
     * The mode this series is read in unless another one was picked for it.
     */
    val defaultReadingMode: ReadingMode
        get() = ReadingMode.fromPreference(readerPreferences.defaultReadingMode.get())
            .adaptTo(series?.readingDirection)

    private var readingModeJob: Job? = null

    /**
     * Updates the viewer position for the open series.
     */
    fun setSeriesReadingMode(readingMode: ReadingMode) {
        val series = series ?: return
        if (isOpenedFile) {
            val flags = series.viewerFlags and ReadingMode.MASK.toLong().inv() or readingMode.flagValue.toLong()
            mutableState.update { it.copy(series = series.copy(viewerFlags = flags)) }
            eventChannel.trySend(Event.ReloadViewerIssues)
            return
        }
        // Only the latest pick matters, and letting an older one finish last would restore its choice
        readingModeJob?.cancel()
        readingModeJob = viewModelScope.launch(Dispatchers.IO) {
            setSeriesViewerFlags.awaitSetReadingMode(series.id, readingMode.flagValue.toLong())
            val updatedSeries = getSeries.await(series.id)
            val currIssues = state.value.viewerIssues
            if (currIssues != null) {
                // Save current page
                val currIssue = currIssues.currIssue
                currIssue.requestedPage = currIssue.issue.lastPageRead

                mutableState.update { it.copy(series = updatedSeries) }
                eventChannel.send(Event.ReloadViewerIssues)
            }
        }
    }

    /**
     * Returns the orientation type used by this series or the default one.
     */
    fun getSeriesOrientation(): Int {
        val orientation = ReaderOrientation.fromPreference(series?.readerOrientation?.toInt())
        return if (orientation == ReaderOrientation.DEFAULT) {
            readerPreferences.defaultOrientationType.get()
        } else {
            orientation.flagValue
        }
    }

    private var orientationJob: Job? = null

    /**
     * Updates the orientation type for the open series.
     */
    fun setSeriesOrientationType(orientation: ReaderOrientation) {
        val series = series ?: return
        if (isOpenedFile) {
            val flags = series.viewerFlags and ReaderOrientation.MASK.toLong().inv() or orientation.flagValue.toLong()
            mutableState.update { it.copy(series = series.copy(viewerFlags = flags)) }
            eventChannel.trySend(Event.SetOrientation(getSeriesOrientation()))
            return
        }
        // Only the latest pick matters, and letting an older one finish last would restore its choice
        orientationJob?.cancel()
        orientationJob = viewModelScope.launch(Dispatchers.IO) {
            setSeriesViewerFlags.awaitSetOrientation(series.id, orientation.flagValue.toLong())
            val updatedSeries = getSeries.await(series.id)
            val currIssues = state.value.viewerIssues
            if (currIssues != null) {
                // Save current page
                val currIssue = currIssues.currIssue
                currIssue.requestedPage = currIssue.issue.lastPageRead

                mutableState.update { it.copy(series = updatedSeries) }
                eventChannel.send(Event.SetOrientation(getSeriesOrientation()))
                eventChannel.send(Event.ReloadViewerIssues)
            }
        }
    }

    /**
     * Generate a filename for the given [series] and [page]
     */
    private fun generateFilename(
        series: Series,
        page: ReaderPage,
    ): String {
        val issue = page.issue.issue
        val filenameSuffix = " - ${page.number}"
        return DiskUtil.buildValidFilename(
            listOf(series.title, issue.name).distinct().joinToString(" - "),
            DiskUtil.MAX_FILE_NAME_BYTES - filenameSuffix.byteSize(),
        ) + filenameSuffix
    }

    /**
     * Shows or hides the reader's bars, along with the options that open above them.
     */
    fun showMenus(visible: Boolean) {
        mutableState.update { it.copy(menuVisible = visible, optionsVisible = visible && it.optionsVisible) }
    }

    fun showOptions(visible: Boolean) {
        mutableState.update { it.copy(optionsVisible = visible) }
    }

    fun openPageDialog(page: ReaderPage) {
        mutableState.update { it.copy(dialog = Dialog.PageActions(page)) }
    }

    fun closeDialog() {
        mutableState.update { it.copy(dialog = null) }
    }

    /**
     * Saves the image of the selected page on the pictures directory and notifies the UI of the result.
     * There's also a notification to allow sharing the image somewhere else or deleting it.
     */
    fun saveImage() {
        val page = (state.value.dialog as? Dialog.PageActions)?.page
        if (page?.status != Page.State.Ready) return
        val series = series ?: return

        val notifier = SaveImageNotifier(context)
        notifier.onClear()

        val filename = generateFilename(series, page)

        // Pictures directory.
        val relativePath = if (readerPreferences.folderPerSeries.get()) {
            DiskUtil.buildValidFilename(
                series.title,
            )
        } else {
            ""
        }

        // The save and its notification outlive the reader, the result event doesn't
        viewModelScope.launch {
            val result = appScope.async {
                try {
                    val uri = imageSaver.save(
                        image = Image.Page(
                            inputStream = page.stream!!,
                            name = filename,
                            location = Location.Pictures.create(relativePath),
                        ),
                    )
                    withContext(Dispatchers.Main) { notifier.onComplete(uri) }
                    SaveImageResult.Success(uri)
                } catch (e: Throwable) {
                    notifier.onError(e.message)
                    SaveImageResult.Error(e)
                }
            }.await()
            eventChannel.send(Event.SavedImage(result))
        }
    }

    /**
     * Shares the image of the selected page and notifies the UI with the path of the file to share.
     * The image must be first copied to the internal partition because there are many possible
     * formats it can come from, like a zipped issue, in which case it's not possible to directly
     * get a path to the file and it has to be decompressed somewhere first. Only the last shared
     * image will be kept so it won't be taking lots of internal disk space.
     */
    fun shareImage(copyToClipboard: Boolean) {
        val page = (state.value.dialog as? Dialog.PageActions)?.page
        if (page?.status != Page.State.Ready) return
        val series = series ?: return

        val destDir = context.cacheImageDir

        val filename = generateFilename(series, page)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                destDir.deleteRecursively()
                val uri = imageSaver.save(
                    image = Image.Page(
                        inputStream = page.stream!!,
                        name = filename,
                        location = Location.Cache,
                    ),
                )
                eventChannel.send(if (copyToClipboard) Event.CopyImage(uri) else Event.ShareImage(uri, page))
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e)
            }
        }
    }

    /**
     * Sets the image of the selected page as cover and notifies the UI of the result.
     */
    fun setAsCover() {
        val page = (state.value.dialog as? Dialog.PageActions)?.page
        if (page?.status != Page.State.Ready) return
        val series = series ?: return
        val stream = page.stream ?: return

        viewModelScope.launch {
            val result = appScope.async {
                try {
                    series.editCover(localSources, stream(), updateSeries, coverCache)
                    if (series.isLocal() || series.favorite) {
                        SetAsCoverResult.Success
                    } else {
                        SetAsCoverResult.AddToLibraryFirst
                    }
                } catch (e: Exception) {
                    SetAsCoverResult.Error
                }
            }.await()
            eventChannel.send(Event.SetCoverResult(result))
        }
    }

    enum class SetAsCoverResult {
        Success,
        AddToLibraryFirst,
        Error,
    }

    sealed interface SaveImageResult {
        class Success(val uri: Uri) : SaveImageResult
        class Error(val error: Throwable) : SaveImageResult
    }

    /**
     * Enqueues these [issues] to be deleted when [deletePendingIssues] is called. The download
     * manager handles persisting them across process deaths.
     */
    private suspend fun enqueueDeleteIssues(issues: List<Issue>) {
        val series = series ?: return
        downloadManager.enqueueIssuesToDelete(issues, series)
    }

    /**
     * Deletes all the pending issues. This operation will run in a background thread and errors
     * are ignored.
     */
    private fun deletePendingIssues() {
        appScope.launch {
            // Progress writes started before leaving may still enqueue the issue just finished
            progressWrites.withLock {}
            downloadManager.deletePendingIssues()
        }
    }

    @Immutable
    data class State(
        val series: Series? = null,
        val source: Source? = null,
        val initError: Throwable? = null,
        val viewerIssues: ViewerIssues? = null,
        val bookmarked: Boolean = false,
        val isLoadingAdjacentIssue: Boolean = false,
        val currentPage: Int = -1,
        val dialog: Dialog? = null,
        val menuVisible: Boolean = false,
        val optionsVisible: Boolean = false,
    ) {
        val currentIssue: ReaderIssue?
            get() = viewerIssues?.currIssue

        val totalPages: Int
            get() = currentIssue?.pages?.size ?: -1
    }

    sealed interface Dialog {
        data class PageActions(val page: ReaderPage) : Dialog
    }

    sealed interface Event {
        data object ReloadViewerIssues : Event
        data object PageChanged : Event
        data class SetOrientation(val orientation: Int) : Event
        data class SetCoverResult(val result: SetAsCoverResult) : Event

        data class SavedImage(val result: SaveImageResult) : Event
        data class ShareImage(val uri: Uri, val page: ReaderPage) : Event
        data class CopyImage(val uri: Uri) : Event
    }
}

private val PROGRESS_SAVE_DELAY = 2.seconds

// Short, as the server may be out of reach and the issue downloaded
private val PROGRESS_PULL_TIMEOUT = 2.seconds
