package com.allanabiud.himon.ui.updates

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.util.fastFilter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.core.common.util.lang.SubscriberGate
import com.allanabiud.himon.core.common.util.lang.pausedWhileUnsubscribed
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.AppCoroutineScope
import com.allanabiud.himon.core.preference.asState
import com.allanabiud.himon.core.util.addOrRemove
import com.allanabiud.himon.core.util.insertSeparators
import com.allanabiud.himon.data.download.DownloadCache
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.data.download.model.Download
import com.allanabiud.himon.data.library.LibraryUpdateWorker
import com.allanabiud.himon.domain.issue.interactor.GetIssue
import com.allanabiud.himon.domain.issue.interactor.SetReadStatus
import com.allanabiud.himon.domain.issue.interactor.UpdateIssue
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.interactor.GetSeries
import com.allanabiud.himon.domain.series.model.applyFilter
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.domain.updates.interactor.GetUpdates
import com.allanabiud.himon.domain.updates.model.UpdatesWithRelations
import com.allanabiud.himon.domain.updates.service.UpdatesPreferences
import com.allanabiud.himon.presentation.series.components.IssueDownloadAction
import com.allanabiud.himon.presentation.updates.UpdatesUiModel
import com.allanabiud.himon.util.lang.toLocalDate
import com.allanabiud.himon.util.system.workManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import logcat.LogPriority
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class UpdatesViewModel(
    @AppCoroutineScope private val appScope: CoroutineScope,
    private val context: Context,
    private val sourceManager: SourceManager,
    private val downloadManager: DownloadManager,
    private val downloadCache: DownloadCache,
    private val updateIssue: UpdateIssue,
    private val setReadStatus: SetReadStatus,
    private val getUpdates: GetUpdates,
    private val getSeries: GetSeries,
    private val getIssue: GetIssue,
    private val libraryPreferences: LibraryPreferences,
    private val updatesPreferences: UpdatesPreferences,
) : ViewModel() {

    private val subscriberGate = SubscriberGate()

    val snackbarHostState: SnackbarHostState = SnackbarHostState()

    private val _events: Channel<Event> = Channel(Int.MAX_VALUE)
    val events: Flow<Event> = _events.receiveAsFlow()

    val lastUpdated by libraryPreferences.lastUpdatedTimestamp.asState(viewModelScope)

    // First and last selected index in list
    private val selectedPositions: Array<Int> = arrayOf(-1, -1)
    private val selectedIssueIds = MutableStateFlow(emptySet<Long>())

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val downloadStates = MutableStateFlow(emptyMap<Long, Download.State>())

    // Progress ticks often, so only the download indicators that read it recompose instead of every tick rebuilding
    // the list
    private val downloadProgress = mutableStateMapOf<Long, Int>()

    // A finished issue leaves the queue, and its last status change can be lost with it, so its state is left to
    // the queried item once it's no longer queued
    private val queuedDownloadStates = combine(downloadStates, downloadManager.queueState) { states, queue ->
        val queuedIssueIds = queue.mapTo(HashSet()) { it.issue.id }
        states.filterKeys { it in queuedIssueIds }
    }

    init {
        viewModelScope.launch {
            downloadManager.statusFlow()
                .catch { logcat(LogPriority.ERROR, it) }
                .collect(this@UpdatesViewModel::updateDownloadState)
        }
        viewModelScope.launch {
            downloadManager.progressFlow()
                .catch { logcat(LogPriority.ERROR, it) }
                .collect { downloadProgress[it.issue.id] = it.progress }
        }
    }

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

    private val hasActiveFilters = getUpdatesItemPreferenceFlow()
        .map { prefs ->
            listOf(
                prefs.filterUnread,
                prefs.filterDownloaded,
                prefs.filterStarted,
                prefs.filterBookmarked,
            )
                .any { it != TriState.DISABLED } ||
                prefs.filterExcludedScanlators ||
                listOf(
                    prefs.filterIncludedCategories,
                    prefs.filterExcludedCategories,
                )
                    .any { it.isNotEmpty() }
        }
        .distinctUntilChanged()

    private val updateItems = combine(
        // needed for SQL filters (unread, started, bookmarked, etc)
        getUpdatesItemPreferenceFlow()
            .distinctUntilChanged()
            .flatMapLatest {
                getUpdates.subscribe(
                    Clock.System.now().minus(3, DateTimeUnit.MONTH, TimeZone.currentSystemDefault()),
                    unread = it.filterUnread.toBooleanOrNull(),
                    started = it.filterStarted.toBooleanOrNull(),
                    bookmarked = it.filterBookmarked.toBooleanOrNull(),
                    hideExcludedScanlators = it.filterExcludedScanlators,
                    includedCategories = it.filterIncludedCategories,
                    excludedCategories = it.filterExcludedCategories,
                ).distinctUntilChanged()
            },
        downloadCache.changes.pausedWhileUnsubscribed(),
        downloadManager.queueState.pausedWhileUnsubscribed(),
        // needed for Kotlin filters (downloaded)
        getUpdatesItemPreferenceFlow().distinctUntilChanged { old, new ->
            old.filterDownloaded == new.filterDownloaded
        },
    ) { updates, _, _, itemPreferences ->
        updates
            .toUpdateItems()
            .applyFilters(itemPreferences)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope + subscriberGate, SharingStarted.Eagerly, null)

    val state: StateFlow<State> = combine(
        updateItems,
        selectedIssueIds,
        queuedDownloadStates.pausedWhileUnsubscribed(),
        dialog,
        hasActiveFilters,
    ) { items, selectedIds, downloads, dialog, hasActiveFilters ->
        State(
            isLoading = items == null,
            hasActiveFilters = hasActiveFilters,
            items = items.orEmpty().map { item ->
                val downloadState = downloads[item.update.issueId]
                item.copy(
                    selected = item.update.issueId in selectedIds,
                    downloadStateProvider = if (downloadState != null) {
                        { downloadState }
                    } else {
                        item.downloadStateProvider
                    },
                )
            },
            dialog = dialog,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope + subscriberGate, subscriberGate.whileSubscribed(5.seconds), State())

    private fun List<UpdatesItem>.applyFilters(
        preferences: ItemPreferences,
    ): List<UpdatesItem> {
        val filterDownloaded = preferences.filterDownloaded

        val filterFnDownloaded: (UpdatesItem) -> Boolean = {
            applyFilter(filterDownloaded) {
                it.downloadStateProvider() == Download.State.DOWNLOADED
            }
        }

        return fastFilter {
            filterFnDownloaded(it)
        }
    }

    private fun List<UpdatesWithRelations>.toUpdateItems(): List<UpdatesItem> {
        val queuedDownloads = downloadManager.getQueuedDownloadsByIssueId()
        return this
            .map { update ->
                val activeDownload = queuedDownloads[update.issueId]
                val downloaded = downloadManager.isIssueDownloaded(
                    update.issueName,
                    update.scanlator,
                    update.issueUrl,
                    update.seriesTitle,
                    update.sourceId,
                )
                val downloadState = when {
                    activeDownload != null -> activeDownload.status
                    downloaded -> Download.State.DOWNLOADED
                    else -> Download.State.NOT_DOWNLOADED
                }
                UpdatesItem(
                    update = update,
                    downloadStateProvider = { downloadState },
                    downloadProgressProvider = { downloadProgress[update.issueId] ?: 0 },
                )
            }
    }

    suspend fun updateLibrary(): Boolean {
        val started = LibraryUpdateWorker.startNow(context.workManager)
        _events.send(Event.LibraryUpdateTriggered(started))
        return started
    }

    fun downloadIssues(items: List<UpdatesItem>, action: IssueDownloadAction) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            when (action) {
                IssueDownloadAction.START -> {
                    downloadIssues(items)
                    if (items.any { it.downloadStateProvider() == Download.State.ERROR }) {
                        downloadManager.startDownloads()
                    }
                }
                IssueDownloadAction.START_NOW -> {
                    val issueId = items.singleOrNull()?.update?.issueId ?: return@launch
                    startDownloadingNow(issueId)
                }
                IssueDownloadAction.CANCEL -> {
                    val issueId = items.singleOrNull()?.update?.issueId ?: return@launch
                    cancelDownload(issueId)
                }
                IssueDownloadAction.DELETE -> {
                    deleteIssues(items)
                }
            }
            toggleAllSelection(false)
        }
    }

    private suspend fun startDownloadingNow(issueId: Long) {
        downloadManager.startDownloadNow(issueId)
    }

    private suspend fun cancelDownload(issueId: Long) {
        val activeDownload = downloadManager.getQueuedDownloadOrNull(issueId) ?: return
        downloadManager.cancelQueuedDownloads(listOf(activeDownload))
        updateDownloadState(activeDownload.apply { status = Download.State.NOT_DOWNLOADED })
    }

    /**
     * Mark the selected updates list as read/unread.
     * @param updates the list of selected updates.
     * @param read whether to mark issues as read or unread.
     */
    fun markUpdatesRead(updates: List<UpdatesItem>, read: Boolean) {
        appScope.launch {
            setReadStatus.await(
                read = read,
                issues = updates
                    .mapNotNull { getIssue.await(it.update.issueId) }
                    .toTypedArray(),
            )
        }
        toggleAllSelection(false)
    }

    /**
     * Bookmarks the given list of issues.
     * @param updates the list of issues to bookmark.
     */
    fun bookmarkUpdates(updates: List<UpdatesItem>, bookmark: Boolean) {
        viewModelScope.launch {
            updates
                .filterNot { it.update.bookmark == bookmark }
                .map { IssueUpdate(it.update.issueId) { this.bookmark = bookmark } }
                .let { updateIssue.awaitAll(it) }
        }
        toggleAllSelection(false)
    }

    /**
     * Downloads the given list of issues with the manager.
     * @param updatesItem the list of issues to download.
     */
    private fun downloadIssues(updatesItem: List<UpdatesItem>) {
        appScope.launch {
            val groupedUpdates = updatesItem.groupBy { it.update.seriesId }.values
            for (updates in groupedUpdates) {
                val seriesId = updates.first().update.seriesId
                val series = getSeries.await(seriesId) ?: continue
                // Don't download if source isn't available
                sourceManager.get(series.source) ?: continue
                val issues = updates.mapNotNull { getIssue.await(it.update.issueId) }
                downloadManager.downloadIssues(series, issues)
            }
        }
    }

    /**
     * Delete selected issues
     *
     * @param updatesItem list of issues
     */
    fun deleteIssues(updatesItem: List<UpdatesItem>) {
        appScope.launch {
            updatesItem
                .groupBy { it.update.seriesId }
                .entries
                .forEach { (seriesId, updates) ->
                    val series = getSeries.await(seriesId) ?: return@forEach
                    val source = sourceManager.get(series.source) ?: return@forEach
                    val issues = updates.mapNotNull { getIssue.await(it.update.issueId) }
                    downloadManager.deleteIssues(issues, series, source)
                }
        }
        toggleAllSelection(false)
    }

    fun showConfirmDeleteIssues(updatesItem: List<UpdatesItem>) {
        setDialog(Dialog.DeleteConfirmation(updatesItem))
    }

    fun toggleSelection(
        item: UpdatesItem,
        selected: Boolean,
        fromLongPress: Boolean = false,
    ) {
        val items = state.value.items
        val selectedIndex = items.indexOfFirst { it.update.issueId == item.update.issueId }
        if (selectedIndex < 0) return

        // Read selection from its own flow, not the derived items, which lag behind it.
        val currentSelection = selectedIssueIds.value
        if ((item.update.issueId in currentSelection) == selected) return

        // Only visible items count, since the id set can retain ids filtered out of the list
        val firstSelection = items.none { it.update.issueId in currentSelection }
        val newSelection = currentSelection.toHashSet()
        newSelection.addOrRemove(item.update.issueId, selected)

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

                range.forEach { newSelection.add(items[it].update.issueId) }
            }
        } else if (!fromLongPress) {
            if (!selected) {
                if (selectedIndex == selectedPositions[0]) {
                    selectedPositions[0] = items.indexOfFirst { it.update.issueId in newSelection }
                } else if (selectedIndex == selectedPositions[1]) {
                    selectedPositions[1] = items.indexOfLast { it.update.issueId in newSelection }
                }
            } else {
                if (selectedIndex < selectedPositions[0]) {
                    selectedPositions[0] = selectedIndex
                } else if (selectedIndex > selectedPositions[1]) {
                    selectedPositions[1] = selectedIndex
                }
            }
        }

        selectedIssueIds.update { newSelection }
    }

    fun toggleAllSelection(selected: Boolean) {
        val ids = if (selected) state.value.items.map { it.update.issueId }.toSet() else emptySet()
        selectedIssueIds.update { ids }

        selectedPositions[0] = -1
        selectedPositions[1] = -1
    }

    fun invertSelection() {
        val current = selectedIssueIds.value
        val ids = state.value.items
            .map { it.update.issueId }
            .filterNot { it in current }
            .toSet()
        selectedIssueIds.update { ids }

        selectedPositions[0] = -1
        selectedPositions[1] = -1
    }

    fun setDialog(dialog: Dialog?) {
        this.dialog.update { dialog }
    }

    fun resetNewUpdatesCount() {
        libraryPreferences.newUpdatesCount.set(0)
    }

    private fun getUpdatesItemPreferenceFlow(): Flow<ItemPreferences> {
        return combine(
            updatesPreferences.filterDownloaded.changes(),
            updatesPreferences.filterUnread.changes(),
            updatesPreferences.filterStarted.changes(),
            updatesPreferences.filterBookmarked.changes(),
            updatesPreferences.filterExcludedScanlators.changes(),
            updatesPreferences.filterIncludedCategories.changes(),
            updatesPreferences.filterExcludedCategories.changes(),
        ) {
            @Suppress("UNCHECKED_CAST")
            ItemPreferences(
                filterDownloaded = it[0] as TriState,
                filterUnread = it[1] as TriState,
                filterStarted = it[2] as TriState,
                filterBookmarked = it[3] as TriState,
                filterExcludedScanlators = it[4] as Boolean,
                filterIncludedCategories = it[5] as List<Long>,
                filterExcludedCategories = it[6] as List<Long>,
            )
        }
    }

    fun showFilterDialog() {
        dialog.update { Dialog.FilterSheet }
    }

    @Immutable
    private data class ItemPreferences(
        val filterDownloaded: TriState,
        val filterUnread: TriState,
        val filterStarted: TriState,
        val filterBookmarked: TriState,
        val filterExcludedScanlators: Boolean,
        val filterIncludedCategories: List<Long>,
        val filterExcludedCategories: List<Long>,
    )

    @Immutable
    data class State(
        val isLoading: Boolean = true,
        val hasActiveFilters: Boolean = false,
        val items: List<UpdatesItem> = listOf(),
        val dialog: Dialog? = null,
    ) {
        val selected = items.filter { it.selected }
        val selectionMode = selected.isNotEmpty()

        fun getUiModel(): List<UpdatesUiModel> {
            return items
                .map { UpdatesUiModel.Item(it) }
                .insertSeparators { before, after ->
                    val beforeDate = before?.item?.update?.dateFetch?.toLocalDate()
                    val afterDate = after?.item?.update?.dateFetch?.toLocalDate()
                    when {
                        beforeDate != afterDate && afterDate != null -> UpdatesUiModel.Header(afterDate)
                        // Return null to avoid adding a separator between two items.
                        else -> null
                    }
                }
        }
    }

    sealed interface Dialog {
        data class DeleteConfirmation(val toDelete: List<UpdatesItem>) : Dialog
        data object FilterSheet : Dialog
    }

    sealed interface Event {
        data object InternalError : Event
        data class LibraryUpdateTriggered(val started: Boolean) : Event
    }
}

private fun TriState.toBooleanOrNull(): Boolean? {
    return when (this) {
        TriState.DISABLED -> null
        TriState.ENABLED_IS -> true
        TriState.ENABLED_NOT -> false
    }
}

@Immutable
data class UpdatesItem(
    val update: UpdatesWithRelations,
    val downloadStateProvider: () -> Download.State,
    val downloadProgressProvider: () -> Int,
    val selected: Boolean = false,
)
