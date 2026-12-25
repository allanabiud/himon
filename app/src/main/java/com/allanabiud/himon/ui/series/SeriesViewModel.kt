package com.allanabiud.himon.ui.series

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastFilter
import androidx.compose.ui.util.fastMap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.preference.CheckboxState
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.core.common.preference.mapAsCheckboxState
import com.allanabiud.himon.core.common.util.lang.SubscriberGate
import com.allanabiud.himon.core.common.util.lang.pausedWhileUnsubscribed
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.AppCoroutineScope
import com.allanabiud.himon.core.preference.asState
import com.allanabiud.himon.core.util.addOrRemove
import com.allanabiud.himon.core.util.insertSeparators
import com.allanabiud.himon.data.cache.CoverCache
import com.allanabiud.himon.data.download.DownloadCache
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.data.download.model.Download
import com.allanabiud.himon.data.source.getNameForSeriesInfo
import com.allanabiud.himon.domain.base.BasePreferences
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.category.interactor.SetSeriesCategories
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.history.interactor.GetHistory
import com.allanabiud.himon.domain.issue.interactor.FilterIssuesForDownload
import com.allanabiud.himon.domain.issue.interactor.GetAvailableScanlators
import com.allanabiud.himon.domain.issue.interactor.RateIssue
import com.allanabiud.himon.domain.issue.interactor.SetReadStatus
import com.allanabiud.himon.domain.issue.interactor.SetSeriesDefaultIssueFlags
import com.allanabiud.himon.domain.issue.interactor.SyncReadingProgress
import com.allanabiud.himon.domain.issue.interactor.UpdateIssue
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.issue.model.NoIssuesException
import com.allanabiud.himon.domain.issue.service.calculateIssueGap
import com.allanabiud.himon.domain.issue.service.getIssueSort
import com.allanabiud.himon.domain.issue.service.missingIssuesCount
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.interactor.GetDuplicateLibrarySeries
import com.allanabiud.himon.domain.series.interactor.GetExcludedScanlators
import com.allanabiud.himon.domain.series.interactor.GetSeriesWithIssues
import com.allanabiud.himon.domain.series.interactor.SetExcludedScanlators
import com.allanabiud.himon.domain.series.interactor.SetSeriesIssueFlags
import com.allanabiud.himon.domain.series.interactor.UpdateSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesWithIssueCount
import com.allanabiud.himon.domain.series.model.applyFilter
import com.allanabiud.himon.domain.series.model.downloadedFilter
import com.allanabiud.himon.domain.series.model.issuesFiltered
import com.allanabiud.himon.domain.source.interactor.UpdateSeriesFromRemote
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.domain.source.service.SourcePreferences
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.presentation.series.DownloadAction
import com.allanabiud.himon.presentation.series.components.IssueDownloadAction
import com.allanabiud.himon.presentation.series.components.averageRating
import com.allanabiud.himon.presentation.util.formattedMessage
import com.allanabiud.himon.source.IssueRating
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.model.IssueFormat
import com.allanabiud.himon.ui.reader.setting.ReaderPreferences
import com.allanabiud.himon.util.issue.getNextUnread
import com.allanabiud.himon.util.removeCovers
import com.allanabiud.himon.util.system.toast
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import logcat.LogPriority
import kotlin.math.floor
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class SeriesViewModel(
    @Assisted private val seriesId: Long,
    @AppCoroutineScope private val appScope: CoroutineScope,
    private val context: Context,
    private val basePreferences: BasePreferences,
    private val sourcePreferences: SourcePreferences,
    private val libraryPreferences: LibraryPreferences,
    readerPreferences: ReaderPreferences,
    private val downloadManager: DownloadManager,
    private val downloadCache: DownloadCache,
    private val getSeriesAndIssues: GetSeriesWithIssues,
    private val getDuplicateLibrarySeries: GetDuplicateLibrarySeries,
    private val getAvailableScanlators: GetAvailableScanlators,
    private val getExcludedScanlators: GetExcludedScanlators,
    private val setExcludedScanlators: SetExcludedScanlators,
    private val setSeriesIssueFlags: SetSeriesIssueFlags,
    private val setSeriesDefaultIssueFlags: SetSeriesDefaultIssueFlags,
    private val setReadStatus: SetReadStatus,
    private val updateIssue: UpdateIssue,
    private val rateIssue: RateIssue,
    private val updateSeries: UpdateSeries,
    private val getCategories: GetCategories,
    private val setSeriesCategories: SetSeriesCategories,
    private val filterIssuesForDownload: FilterIssuesForDownload,
    private val updateSeriesFromRemote: UpdateSeriesFromRemote,
    private val syncReadingProgress: SyncReadingProgress,
    private val getHistory: GetHistory,
    private val sourceManager: SourceManager,
    private val coverCache: CoverCache,
) : ViewModel() {

    private val subscriberGate = SubscriberGate()

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(seriesId: Long): SeriesViewModel
    }

    val snackbarHostState: SnackbarHostState = SnackbarHostState()

    private val successState: State.Success?
        get() = state.value as? State.Success

    val series: Series?
        get() = successState?.series

    val source: Source?
        get() = successState?.source

    private val isFavorited: Boolean
        get() = series?.favorite ?: false

    private val allIssues: List<IssueList.Item>?
        get() = successState?.issues

    private val filteredIssues: List<IssueList.Item>?
        get() = successState?.processedIssues

    val issueSwipeStartAction = libraryPreferences.swipeToEndAction.get()
    val issueSwipeEndAction = libraryPreferences.swipeToStartAction.get()

    private val skipFiltered by readerPreferences.skipFiltered.asState(viewModelScope)

    private val selectedPositions: Array<Int> = arrayOf(-1, -1) // first and last selected index in list
    private val selectedIssueIds = MutableStateFlow(emptySet<Long>())

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val isRefreshingData = MutableStateFlow(false)

    private val downloadStates = MutableStateFlow(emptyMap<Long, Download.State>())

    // Progress ticks often, so only the download indicators that read it recompose instead of every tick rebuilding
    // the issue list
    private val downloadProgress = mutableStateMapOf<Long, Int>()

    // A finished issue leaves the queue, and its last status change can be lost with it, so its state is left to
    // the queried item once it's no longer queued
    private val queuedDownloadStates = combine(downloadStates, downloadManager.queueState) { states, queue ->
        val queuedIssueIds = queue.mapTo(HashSet()) { it.issue.id }
        states.filterKeys { it in queuedIssueIds }
    }

    val portraitIssueColumns = libraryPreferences.portraitIssueColumns
    val landscapeIssueColumns = libraryPreferences.landscapeIssueColumns

    private val hideMissingIssues = libraryPreferences.hideMissingIssues.get()

    private var hasPromptedToAddBefore = false

    private val defaultIssueFlagsJob = viewModelScope.launch {
        val series = getSeriesAndIssues.awaitSeries(seriesId)
        if (!series.favorite) {
            setSeriesDefaultIssueFlags.await(series)
        }
    }

    private val seriesAndIssues = combine(
        flow {
            // So an entry outside the library isn't shown with its old issue settings first
            defaultIssueFlagsJob.join()
            emitAll(getSeriesAndIssues.subscribe(seriesId, applyScanlatorFilter = true))
        }
            .distinctUntilChanged(),
        downloadCache.changes.pausedWhileUnsubscribed(),
        downloadManager.queueState.pausedWhileUnsubscribed(),
    ) { (series, issues), _, _ ->
        val source = sourceManager.getOrStub(series.source)
        SeriesAndIssues(
            series = series,
            source = source,
            sourceName = source.getNameForSeriesInfo(sourcePreferences),
            issues = issues.toIssueListItems(series),
        )
    }

    private val scanlators = combine(
        getAvailableScanlators.subscribe(seriesId).distinctUntilChanged(),
        getExcludedScanlators.subscribe(seriesId).distinctUntilChanged(),
        ::Pair,
    )

    val state: StateFlow<State> = combine(
        seriesAndIssues,
        scanlators,
        combine(selectedIssueIds, queuedDownloadStates.pausedWhileUnsubscribed(), ::Pair),
        combine(dialog, isRefreshingData, basePreferences.downloadedOnly.changes(), ::Triple),
    ) {
            seriesAndIssues,
            (availableScanlators, excludedScanlators),
            (selectedIds, downloads),
            (dialog, isRefreshingData, downloadedOnly),
        ->
        State.Success(
            series = seriesAndIssues.series,
            source = seriesAndIssues.source,
            sourceName = seriesAndIssues.sourceName,
            issues = seriesAndIssues.issues.map { item ->
                val downloadState = downloads[item.id]
                val selected = item.id in selectedIds
                if (downloadState == null && !selected) return@map item
                item.copy(
                    downloadState = downloadState ?: item.downloadState,
                    selected = selected,
                )
            },
            availableScanlators = availableScanlators,
            excludedScanlators = excludedScanlators,
            isRefreshingData = isRefreshingData,
            dialog = dialog,
            hideMissingIssues = hideMissingIssues,
            downloadedOnly = downloadedOnly,
        )
    }
        // Composition would otherwise build these on first read, on the main thread, for every new state
        .onEach {
            it.processedIssues
            it.issueListItems
            it.isAnySelected
            it.selectedIssues
            it.hasUnreadIssues
            it.hasStarted
            it.missingIssueCount
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope + subscriberGate, subscriberGate.whileSubscribed(5.seconds), State.Loading)

    init {
        viewModelScope.launch(Dispatchers.Default) {
            downloadManager.statusFlow()
                .filter { it.series.id == seriesId }
                .catch { logcat(LogPriority.ERROR, it) }
                .collect(::updateDownloadState)
        }
        viewModelScope.launch(Dispatchers.Default) {
            downloadManager.progressFlow()
                .filter { it.series.id == seriesId }
                .catch { logcat(LogPriority.ERROR, it) }
                .collect { downloadProgress[it.issue.id] = it.progress }
        }

        viewModelScope.launch {
            // The state loads the entry and its issues anyway, so they aren't queried separately
            val loadedState = state.filterIsInstance<State.Success>().first()
            val series = loadedState.series
            val needRefreshInfo = !series.initialized
            val needRefreshIssue = loadedState.issues.isEmpty()

            // Fetch the details and issues when needed
            if (needRefreshInfo || needRefreshIssue) {
                isRefreshingData.value = true
                fetchAllFromSource(
                    series = series,
                    manualFetch = false,
                    fetchDetails = needRefreshInfo,
                    fetchIssues = needRefreshIssue,
                )
                isRefreshingData.value = false
            }
            // Fetching the issues gets their progress too
            if (!needRefreshIssue) syncReadingProgress.pull(series)
        }
    }

    fun fetchAllFromSource(manualFetch: Boolean = true) {
        viewModelScope.launch {
            isRefreshingData.value = true
            fetchAllFromSource(
                series = getSeriesAndIssues.awaitSeries(seriesId),
                manualFetch = manualFetch,
                fetchDetails = true,
                fetchIssues = true,
            )
            isRefreshingData.value = false
        }
    }

    private suspend fun fetchAllFromSource(
        series: Series,
        manualFetch: Boolean,
        fetchDetails: Boolean,
        fetchIssues: Boolean,
    ) {
        try {
            val update = updateSeriesFromRemote(
                source = sourceManager.getOrStub(series.source),
                series = series,
                fetchDetails = fetchDetails,
                fetchIssues = fetchIssues,
                manualFetch = manualFetch,
            )
                .getOrThrow()

            if (manualFetch) {
                downloadNewIssues(update.newIssues)
            }
        } catch (_: CancellationException) {
            // ignore
        } catch (e: Exception) {
            val message = if (e is NoIssuesException) {
                context.stringResource(MR.strings.no_issues_error)
            } else {
                logcat(LogPriority.ERROR, e)
                with(context) { e.formattedMessage }
            }

            viewModelScope.launch {
                snackbarHostState.showSnackbar(message = message)
            }
        }
    }

    // Series info - start

    fun toggleFavorite() {
        toggleFavorite(
            onRemoved = {
                viewModelScope.launch {
                    if (!hasDownloads()) return@launch
                    val result = snackbarHostState.showSnackbar(
                        message = context.stringResource(MR.strings.delete_downloads_for_series),
                        actionLabel = context.stringResource(MR.strings.action_delete),
                        withDismissAction = true,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        deleteDownloads()
                    }
                }
            },
        )
    }

    /**
     * Update favorite status of series, (removes / adds) series (to / from) library.
     */
    fun toggleFavorite(
        onRemoved: () -> Unit,
        checkDuplicate: Boolean = true,
    ) {
        val state = successState ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val series = state.series

            if (isFavorited) {
                // Remove from library
                if (updateSeries.awaitUpdateFavorite(series.id, false)) {
                    series.removeCovers(coverCache)
                    onRemoved()
                }
            } else {
                // Add to library
                // First, check if duplicate exists if callback is provided
                if (checkDuplicate) {
                    val duplicates = getDuplicateLibrarySeries(series)

                    if (duplicates.isNotEmpty()) {
                        dialog.value = Dialog.DuplicateSeries(series, duplicates)
                        return@launch
                    }
                }

                // Now check if user previously set categories, when available
                val categories = getCategories()
                val defaultCategoryId = libraryPreferences.defaultCategory.get().toLong()
                val defaultCategory = categories.find { it.id == defaultCategoryId }
                when {
                    // Default category set
                    defaultCategory != null -> {
                        val result = updateSeries.awaitUpdateFavorite(series.id, true)
                        if (!result) return@launch
                        moveSeriesToCategory(defaultCategory)
                    }

                    // Automatic 'Default' or no categories
                    defaultCategoryId == 0L || categories.isEmpty() -> {
                        val result = updateSeries.awaitUpdateFavorite(series.id, true)
                        if (!result) return@launch
                        moveSeriesToCategory(null)
                    }

                    // Choose a category
                    else -> showChangeCategoryDialog()
                }
            }
        }
    }

    fun showRemoveFromLibraryDialog() {
        if (successState?.series?.favorite == true) dialog.value = Dialog.RemoveFromLibrary
    }

    fun showChangeCategoryDialog() {
        val series = successState?.series ?: return
        viewModelScope.launch {
            val categories = getCategories()
            val selection = getSeriesCategoryIds(series)
            dialog.value = Dialog.ChangeCategory(
                series = series,
                initialSelection = categories.mapAsCheckboxState { it.id in selection },
            )
        }
    }

    /**
     * Returns true if the series has any downloads.
     */
    private fun hasDownloads(): Boolean {
        val series = successState?.series ?: return false
        return downloadManager.getDownloadCount(series) > 0
    }

    /**
     * Deletes all the downloads for the series.
     */
    private fun deleteDownloads() {
        val state = successState ?: return
        appScope.launch { downloadManager.deleteSeries(state.series, state.source) }
    }

    /**
     * Get user categories.
     *
     * @return List of categories, not including the default category
     */
    suspend fun getCategories(): List<Category> {
        return getCategories.await().filterNot { it.isSystemCategory }
    }

    /**
     * Gets the category id's the series is in, if the series is not in a category, returns the default id.
     *
     * @param series the series to get categories from.
     * @return Array of category ids the series is in, if none returns default id
     */
    private suspend fun getSeriesCategoryIds(series: Series): List<Long> {
        return getCategories.await(series.id)
            .map { it.id }
    }

    fun moveSeriesToCategoriesAndAddToLibrary(series: Series, categories: List<Long>) {
        moveSeriesToCategory(categories)
        if (series.favorite) return

        viewModelScope.launch {
            updateSeries.awaitUpdateFavorite(series.id, true)
        }
    }

    /**
     * Move the given series to categories.
     *
     * @param categories the selected categories.
     */
    private fun moveSeriesToCategories(categories: List<Category>) {
        val categoryIds = categories.map { it.id }
        moveSeriesToCategory(categoryIds)
    }

    private fun moveSeriesToCategory(categoryIds: List<Long>) {
        viewModelScope.launch {
            setSeriesCategories.await(seriesId, categoryIds)
        }
    }

    /**
     * Move the given series to the category.
     *
     * @param category the selected category, or null for default category.
     */
    private fun moveSeriesToCategory(category: Category?) {
        moveSeriesToCategories(listOfNotNull(category))
    }

    // Series info - end

    // Issues list - start

    private fun updateDownloadState(download: Download) {
        val issueId = download.issue.id
        downloadStates.update {
            // Terminal states are derived by the queried item itself, so drop the override instead
            // of letting it outlive reality, e.g. showing a since deleted issue as downloaded.
            if (download.status == Download.State.NOT_DOWNLOADED || download.status == Download.State.DOWNLOADED) {
                it - issueId
            } else {
                it + (issueId to download.status)
            }
        }
        if (download.status == Download.State.DOWNLOADING) {
            downloadProgress[issueId] = download.progress
        } else {
            downloadProgress.remove(issueId)
        }
    }

    fun getDownloadProgress(issueId: Long): Int {
        return downloadProgress[issueId] ?: 0
    }

    private fun List<Issue>.toIssueListItems(series: Series): List<IssueList.Item> {
        val isLocal = series.isLocal()
        val queuedDownloads = if (isLocal) emptyMap() else downloadManager.getQueuedDownloadsByIssueId()
        val downloadedIssueIds = if (isLocal) emptySet() else downloadManager.getDownloadedIssueIds(this, series)
        return map { issue ->
            val activeDownload = queuedDownloads[issue.id]
            val downloaded = isLocal || issue.id in downloadedIssueIds
            val downloadState = when {
                activeDownload != null -> activeDownload.status
                downloaded -> Download.State.DOWNLOADED
                else -> Download.State.NOT_DOWNLOADED
            }

            IssueList.Item(
                issue = issue,
                downloadState = downloadState,
            )
        }
    }

    /**
     * @throws IllegalStateException if the swipe action is [LibraryPreferences.IssueSwipeAction.Disabled]
     */
    fun issueSwipe(issueItem: IssueList.Item, swipeAction: LibraryPreferences.IssueSwipeAction) {
        viewModelScope.launch {
            executeIssueSwipeAction(issueItem, swipeAction)
        }
    }

    /**
     * @throws IllegalStateException if the swipe action is [LibraryPreferences.IssueSwipeAction.Disabled]
     */
    private fun executeIssueSwipeAction(
        issueItem: IssueList.Item,
        swipeAction: LibraryPreferences.IssueSwipeAction,
    ) {
        val issue = issueItem.issue
        when (swipeAction) {
            LibraryPreferences.IssueSwipeAction.ToggleRead -> {
                markIssuesRead(listOf(issue), !issue.read)
            }
            LibraryPreferences.IssueSwipeAction.ToggleBookmark -> {
                bookmarkIssues(listOf(issue), !issue.bookmark)
            }
            LibraryPreferences.IssueSwipeAction.Download -> {
                val downloadAction: IssueDownloadAction = when (issueItem.downloadState) {
                    Download.State.ERROR,
                    Download.State.NOT_DOWNLOADED,
                    -> IssueDownloadAction.START_NOW
                    Download.State.QUEUE,
                    Download.State.DOWNLOADING,
                    -> IssueDownloadAction.CANCEL
                    Download.State.DOWNLOADED -> IssueDownloadAction.DELETE
                }
                runIssueDownloadActions(
                    items = listOf(issueItem),
                    action = downloadAction,
                )
            }
            LibraryPreferences.IssueSwipeAction.Disabled -> throw IllegalStateException()
        }
    }

    /**
     * Returns the issue to continue with or null if everything is read.
     */
    suspend fun getNextUnreadIssue(): Issue? {
        val lastOpenedId = getHistory.awaitLastOpenedIssueId(seriesId)
        val successState = successState ?: return null
        return successState.issues.getNextUnread(successState.series, successState.downloadedOnly, lastOpenedId)
    }

    private fun getUnreadIssues(): List<Issue> {
        val issueItems = if (skipFiltered) filteredIssues.orEmpty() else allIssues.orEmpty()
        return issueItems
            .filter { (issue, dlStatus) -> !issue.read && dlStatus == Download.State.NOT_DOWNLOADED }
            .map { it.issue }
    }

    private fun getUnreadIssuesSorted(): List<Issue> {
        val series = successState?.series ?: return emptyList()
        val issuesSorted = getUnreadIssues().sortedWith(getIssueSort(series))
        return if (series.sortDescending()) issuesSorted.reversed() else issuesSorted
    }

    private fun getBookmarkedIssues(): List<Issue> {
        val issueItems = if (skipFiltered) filteredIssues.orEmpty() else allIssues.orEmpty()
        return issueItems
            .filter { (issue, dlStatus) -> issue.bookmark && dlStatus == Download.State.NOT_DOWNLOADED }
            .map { it.issue }
    }

    private fun startDownload(
        issues: List<Issue>,
        startNow: Boolean,
    ) {
        if (successState == null) return
        val startNowId = if (startNow) issues.singleOrNull()?.id ?: return else null

        viewModelScope.launch {
            // The queueing outlives the screen, the add to library prompt doesn't
            appScope.launch {
                if (startNowId != null) {
                    downloadManager.startDownloadNow(startNowId)
                } else {
                    downloadIssues(issues)
                }
            }.join()
            if (startNowId == null) toggleAllSelection(false)

            if (!isFavorited && !hasPromptedToAddBefore) {
                hasPromptedToAddBefore = true
                val result = snackbarHostState.showSnackbar(
                    message = context.stringResource(MR.strings.snack_add_to_library),
                    actionLabel = context.stringResource(MR.strings.action_add),
                    withDismissAction = true,
                )
                if (result == SnackbarResult.ActionPerformed && !isFavorited) {
                    toggleFavorite()
                }
            }
        }
    }

    fun runIssueDownloadActions(
        items: List<IssueList.Item>,
        action: IssueDownloadAction,
    ) {
        when (action) {
            IssueDownloadAction.START -> {
                startDownload(items.map { it.issue }, false)
                if (items.any { it.downloadState == Download.State.ERROR }) {
                    downloadManager.startDownloads()
                }
            }
            IssueDownloadAction.START_NOW -> {
                val issue = items.singleOrNull()?.issue ?: return
                startDownload(listOf(issue), true)
            }
            IssueDownloadAction.CANCEL -> {
                val issueId = items.singleOrNull()?.id ?: return
                cancelDownload(issueId)
            }
            IssueDownloadAction.DELETE -> {
                deleteIssues(items.map { it.issue })
            }
        }
    }

    fun runDownloadAction(action: DownloadAction) {
        val issuesToDownload = when (action) {
            DownloadAction.NEXT_1_ISSUE -> getUnreadIssuesSorted().take(1)
            DownloadAction.NEXT_5_ISSUES -> getUnreadIssuesSorted().take(5)
            DownloadAction.NEXT_10_ISSUES -> getUnreadIssuesSorted().take(10)
            DownloadAction.NEXT_25_ISSUES -> getUnreadIssuesSorted().take(25)
            DownloadAction.UNREAD_ISSUES -> getUnreadIssues()
            DownloadAction.BOOKMARKED_ISSUES -> getBookmarkedIssues()
        }
        if (issuesToDownload.isNotEmpty()) {
            startDownload(issuesToDownload, false)
        }
    }

    private fun cancelDownload(issueId: Long) {
        val activeDownload = downloadManager.getQueuedDownloadOrNull(issueId) ?: return
        viewModelScope.launch {
            downloadManager.cancelQueuedDownloads(listOf(activeDownload))
            updateDownloadState(activeDownload.apply { status = Download.State.NOT_DOWNLOADED })
        }
    }

    fun markPreviousIssueRead(pointer: Issue) {
        val series = successState?.series ?: return
        val issues = filteredIssues.orEmpty().map { it.issue }
        val prevIssues = if (series.sortDescending()) issues.asReversed() else issues
        val pointerPos = prevIssues.indexOf(pointer)
        if (pointerPos != -1) markIssuesRead(prevIssues.take(pointerPos), true)
    }

    /**
     * Mark the selected issue list as read/unread.
     * @param issues the list of selected issues.
     * @param read whether to mark issues as read or unread.
     */
    fun markIssuesRead(issues: List<Issue>, read: Boolean) {
        toggleAllSelection(false)
        if (issues.isEmpty()) return
        // The read state is written even if the screen closes
        appScope.launch {
            setReadStatus.await(
                read = read,
                issues = issues.toTypedArray(),
            )
        }
    }

    /**
     * Downloads the given list of issues with the manager.
     * @param issues the list of issues to download.
     */
    private suspend fun downloadIssues(issues: List<Issue>) {
        val series = successState?.series ?: return
        downloadManager.downloadIssues(series, issues)
    }

    /**
     * Bookmarks the given list of issues.
     * @param issues the list of issues to bookmark.
     */
    fun bookmarkIssues(issues: List<Issue>, bookmarked: Boolean) {
        viewModelScope.launch {
            issues
                .filterNot { it.bookmark == bookmarked }
                .map { IssueUpdate(it.id) { bookmark = bookmarked } }
                .let { updateIssue.awaitAll(it) }
        }
        toggleAllSelection(false)
    }

    /**
     * Deletes the given list of issue.
     *
     * @param issues the list of issues to delete.
     */
    fun deleteIssues(issues: List<Issue>) {
        val state = successState ?: return
        // Outlives the screen, which the delete dialog usually closes along with
        appScope.launch {
            try {
                downloadManager.deleteIssues(issues, state.series, state.source)
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e)
            }
        }
    }

    private fun downloadNewIssues(issues: List<Issue>) {
        appScope.launch {
            val series = successState?.series ?: return@launch
            val issuesToDownload = filterIssuesForDownload.await(series, issues)

            if (issuesToDownload.isNotEmpty()) {
                downloadIssues(issuesToDownload)
            }
        }
    }

    /**
     * Sets the read filter and requests an UI update.
     * @param state whether to display only unread issues or all issues.
     */
    fun setUnreadFilter(state: TriState) {
        val series = successState?.series ?: return

        val flag = when (state) {
            TriState.DISABLED -> Series.SHOW_ALL
            TriState.ENABLED_IS -> Series.ISSUE_SHOW_UNREAD
            TriState.ENABLED_NOT -> Series.ISSUE_SHOW_READ
        }
        appScope.launch {
            setSeriesIssueFlags.awaitSetUnreadFilter(series, flag)
        }
    }

    /**
     * Sets the download filter and requests an UI update.
     * @param state whether to display only downloaded issues or all issues.
     */
    fun setDownloadedFilter(state: TriState) {
        val series = successState?.series ?: return

        val flag = when (state) {
            TriState.DISABLED -> Series.SHOW_ALL
            TriState.ENABLED_IS -> Series.ISSUE_SHOW_DOWNLOADED
            TriState.ENABLED_NOT -> Series.ISSUE_SHOW_NOT_DOWNLOADED
        }

        appScope.launch {
            setSeriesIssueFlags.awaitSetDownloadedFilter(series, flag)
        }
    }

    /**
     * Sets the bookmark filter and requests an UI update.
     * @param state whether to display only bookmarked issues or all issues.
     */
    fun setBookmarkedFilter(state: TriState) {
        val series = successState?.series ?: return

        val flag = when (state) {
            TriState.DISABLED -> Series.SHOW_ALL
            TriState.ENABLED_IS -> Series.ISSUE_SHOW_BOOKMARKED
            TriState.ENABLED_NOT -> Series.ISSUE_SHOW_NOT_BOOKMARKED
        }

        appScope.launch {
            setSeriesIssueFlags.awaitSetBookmarkFilter(series, flag)
        }
    }

    /**
     * Sets the active display mode.
     * @param mode the mode to set.
     */
    fun setDisplayMode(mode: Long) {
        val series = successState?.series ?: return

        appScope.launch {
            setSeriesIssueFlags.awaitSetDisplayMode(series, mode)
        }
    }

    fun setIssueDisplayMode(mode: LibraryDisplayMode) {
        val series = successState?.series ?: return

        appScope.launch {
            setSeriesIssueFlags.awaitSetIssueLayout(series, Series.issueLayoutOf(mode))
        }
    }

    /**
     * Sets the sorting method and requests an UI update.
     * @param sort the sorting mode.
     */
    fun setSorting(sort: Long) {
        val series = successState?.series ?: return

        appScope.launch {
            setSeriesIssueFlags.awaitSetSortingModeOrFlipOrder(series, sort)
        }
    }

    fun setCurrentSettingsAsDefault(applyToExisting: Boolean) {
        val series = successState?.series ?: return
        viewModelScope.launch {
            appScope.launch {
                libraryPreferences.setIssueSettingsDefault(series)
                if (applyToExisting) {
                    setSeriesDefaultIssueFlags.awaitAll()
                }
            }.join()
            snackbarHostState.showSnackbar(message = context.stringResource(MR.strings.issue_settings_updated))
        }
    }

    fun resetToDefaultSettings() {
        val series = successState?.series ?: return
        viewModelScope.launch {
            setSeriesDefaultIssueFlags.await(series)
        }
    }

    fun toggleSelection(
        item: IssueList.Item,
        selected: Boolean,
        fromLongPress: Boolean = false,
    ) {
        val issues = successState?.processedIssues ?: return
        val selectedIndex = issues.indexOfFirst { it.id == item.issue.id }
        if (selectedIndex < 0) return

        // Read from the ids, as the state catches up with a selection only after it's been made
        val selectedIds = HashSet(selectedIssueIds.value)
        if ((item.id in selectedIds) == selected) return

        val firstSelection = issues.none { it.id in selectedIds }
        selectedIds.addOrRemove(item.id, selected)

        if (selected && fromLongPress) {
            if (firstSelection) {
                selectedPositions[0] = selectedIndex
                selectedPositions[1] = selectedIndex
            } else {
                // Try to select the items in-between when possible
                val range: IntRange
                if (selectedIndex < selectedPositions[0]) {
                    range = selectedIndex + 1..<selectedPositions[0]
                    selectedPositions[0] = selectedIndex
                } else if (selectedIndex > selectedPositions[1]) {
                    range = (selectedPositions[1] + 1)..<selectedIndex
                    selectedPositions[1] = selectedIndex
                } else {
                    // Just select itself
                    range = IntRange.EMPTY
                }

                range.forEach { selectedIds.add(issues[it].id) }
            }
        } else if (!fromLongPress) {
            if (!selected) {
                if (selectedIndex == selectedPositions[0]) {
                    selectedPositions[0] = issues.indexOfFirst { it.id in selectedIds }
                } else if (selectedIndex == selectedPositions[1]) {
                    selectedPositions[1] = issues.indexOfLast { it.id in selectedIds }
                }
            } else {
                if (selectedIndex < selectedPositions[0]) {
                    selectedPositions[0] = selectedIndex
                } else if (selectedIndex > selectedPositions[1]) {
                    selectedPositions[1] = selectedIndex
                }
            }
        }
        selectedIssueIds.value = selectedIds
    }

    fun toggleAllSelection(selected: Boolean) {
        selectedIssueIds.value = if (selected) allIssues.orEmpty().mapTo(HashSet()) { it.id } else emptySet()
        selectedPositions[0] = -1
        selectedPositions[1] = -1
    }

    fun invertSelection() {
        val selectedIds = selectedIssueIds.value
        selectedIssueIds.value = allIssues.orEmpty().filterNot { it.id in selectedIds }.mapTo(HashSet()) { it.id }
        selectedPositions[0] = -1
        selectedPositions[1] = -1
    }

    // Issues list - end

    sealed interface Dialog {
        data class ChangeCategory(
            val series: Series,
            val initialSelection: List<CheckboxState<Category>>,
        ) : Dialog
        data class DeleteIssues(val issues: List<Issue>) : Dialog
        data class DuplicateSeries(val series: Series, val duplicates: List<SeriesWithIssueCount>) : Dialog
        data class Migrate(val target: Series, val current: Series) : Dialog
        data object RemoveFromLibrary : Dialog
        data object SettingsSheet : Dialog
        data object FullCover : Dialog
        data object Ratings : Dialog
    }

    fun dismissDialog() {
        dialog.value = null
    }

    fun showDeleteIssueDialog(issues: List<Issue>) {
        dialog.value = Dialog.DeleteIssues(issues)
    }

    fun showSettingsDialog() {
        dialog.value = Dialog.SettingsSheet
    }

    fun showCoverDialog() {
        dialog.value = Dialog.FullCover
    }

    fun showRatingsDialog() {
        dialog.value = Dialog.Ratings
    }

    fun rateIssue(issue: Issue, rating: Int) {
        val source = successState?.source as? IssueRating ?: return
        // Saved even if the screen closes
        appScope.launch {
            try {
                rateIssue.await(source, issue, rating)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e)
                withContext(Dispatchers.Main) { context.toast(with(context) { e.formattedMessage }) }
            }
        }
    }

    fun showMigrateDialog(duplicate: Series) {
        val series = successState?.series ?: return
        dialog.value = Dialog.Migrate(target = series, current = duplicate)
    }

    fun setExcludedScanlators(excludedScanlators: Set<String>) {
        viewModelScope.launch {
            setExcludedScanlators.await(seriesId, excludedScanlators)
        }
    }

    private data class SeriesAndIssues(
        val series: Series,
        val source: Source,
        val sourceName: String,
        val issues: List<IssueList.Item>,
    )

    sealed interface State {
        @Immutable
        data object Loading : State

        @Immutable
        data class Success(
            val series: Series,
            val source: Source,
            val sourceName: String,
            val issues: List<IssueList.Item>,
            val availableScanlators: Set<String>,
            val excludedScanlators: Set<String>,
            val isRefreshingData: Boolean = false,
            val dialog: Dialog? = null,
            val hideMissingIssues: Boolean = false,
            val downloadedOnly: Boolean = false,
        ) : State {
            val processedIssues by lazy {
                issues.applyFilters(series).toList()
            }

            val isAnySelected by lazy {
                issues.fastAny { it.selected }
            }

            val selectedIssues by lazy {
                processedIssues.fastFilter { it.selected }
            }

            val hasUnreadIssues by lazy {
                processedIssues.fastAny { !it.issue.read }
            }

            val hasStarted by lazy {
                issues.fastAny { it.issue.read || it.issue.lastPageRead > 0 }
            }

            val unreadCount by lazy {
                issues.count { !it.issue.read }
            }

            /** Null if the source has no ratings. */
            val averageRating by lazy {
                if (source is IssueRating) issues.fastMap { it.issue }.averageRating() else null
            }

            val missingIssueCount by lazy {
                if (hideMissingIssues) return@lazy 0
                processedIssues.fastMap { it.issue }.missingIssuesCount()
            }

            /** How many issues were published, if the source knows and not all of them are here. */
            val publishedCount by lazy {
                series.issueCount?.takeIf { count ->
                    count > issues.size && issues.fastAll { it.issue.format == IssueFormat.ISSUE }
                }
            }

            val issueListItems by lazy {
                if (hideMissingIssues) {
                    return@lazy processedIssues
                }

                processedIssues.insertSeparators { before, after ->
                    val (lowerIssue, higherIssue) = if (series.sortDescending()) {
                        after to before
                    } else {
                        before to after
                    }
                    if (higherIssue == null) return@insertSeparators null

                    if (higherIssue.issue.format != IssueFormat.ISSUE) return@insertSeparators null

                    if (lowerIssue == null) {
                        floor(higherIssue.issue.issueNumber)
                            .toInt()
                            .minus(1)
                            .coerceAtLeast(0)
                    } else {
                        calculateIssueGap(higherIssue.issue, lowerIssue.issue)
                    }
                        .takeIf { it > 0 }
                        ?.let { missingCount ->
                            IssueList.MissingCount(
                                id = "${lowerIssue?.id}-${higherIssue.id}",
                                count = missingCount,
                            )
                        }
                }
            }

            val scanlatorFilterActive: Boolean
                get() = excludedScanlators.intersect(availableScanlators).isNotEmpty()

            val filterActive: Boolean
                get() = scanlatorFilterActive || series.issuesFiltered(downloadedOnly)

            /**
             * Applies the view filters to the list of issues obtained from the database.
             * @return an observable of the list of issues filtered and sorted.
             */
            private fun List<IssueList.Item>.applyFilters(series: Series): Sequence<IssueList.Item> {
                val isLocalSeries = series.isLocal()
                val unreadFilter = series.unreadFilter
                val downloadedFilter = series.downloadedFilter(downloadedOnly)
                val bookmarkedFilter = series.bookmarkedFilter
                val issueSort = getIssueSort(series)
                return asSequence()
                    .filter { (issue) -> applyFilter(unreadFilter) { !issue.read } }
                    .filter { (issue) -> applyFilter(bookmarkedFilter) { issue.bookmark } }
                    .filter { applyFilter(downloadedFilter) { it.isDownloaded || isLocalSeries } }
                    .sortedWith { (issue1), (issue2) -> issueSort(issue1, issue2) }
            }
        }
    }
}

@Immutable
sealed class IssueList {
    @Immutable
    data class MissingCount(
        val id: String,
        val count: Int,
    ) : IssueList()

    @Immutable
    data class Item(
        val issue: Issue,
        val downloadState: Download.State,
        val selected: Boolean = false,
    ) : IssueList() {
        val id = issue.id
        val isDownloaded = downloadState == Download.State.DOWNLOADED
    }
}
