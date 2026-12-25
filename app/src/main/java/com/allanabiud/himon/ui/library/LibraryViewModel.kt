package com.allanabiud.himon.ui.library

import androidx.compose.runtime.Immutable
import androidx.compose.ui.util.fastFilter
import androidx.compose.ui.util.fastMap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.allanabiud.himon.core.common.preference.CheckboxState
import com.allanabiud.himon.core.common.preference.TriState
import com.allanabiud.himon.core.common.util.lang.SubscriberGate
import com.allanabiud.himon.core.common.util.lang.compareToWithCollator
import com.allanabiud.himon.core.common.util.lang.pausedWhileUnsubscribed
import com.allanabiud.himon.core.common.utils.mutate
import com.allanabiud.himon.core.metro.AppCoroutineScope
import com.allanabiud.himon.core.preference.PreferenceMutableState
import com.allanabiud.himon.core.preference.asState
import com.allanabiud.himon.core.util.fastFilterNot
import com.allanabiud.himon.data.cache.CoverCache
import com.allanabiud.himon.data.download.DownloadCache
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.data.source.isOnline
import com.allanabiud.himon.domain.base.BasePreferences
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.category.interactor.SetSeriesCategories
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.history.interactor.GetHistory
import com.allanabiud.himon.domain.history.interactor.GetNextIssues
import com.allanabiud.himon.domain.history.interactor.GetUnfinishedIssues
import com.allanabiud.himon.domain.history.model.UnfinishedIssue
import com.allanabiud.himon.domain.issue.interactor.GetBookmarkedIssuesBySeriesId
import com.allanabiud.himon.domain.issue.interactor.GetIssuesBySeriesId
import com.allanabiud.himon.domain.issue.interactor.SetReadStatus
import com.allanabiud.himon.domain.issue.interactor.UpdateIssue
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.IssueUpdate
import com.allanabiud.himon.domain.issue.service.getIssueSort
import com.allanabiud.himon.domain.library.model.ContinueReadingStyle
import com.allanabiud.himon.domain.library.model.LibraryDisplayMode
import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.library.model.LibrarySort
import com.allanabiud.himon.domain.library.model.search.QueryNode
import com.allanabiud.himon.domain.library.model.sort
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.interactor.GetLibrarySeries
import com.allanabiud.himon.domain.series.interactor.UpdateSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesStatus
import com.allanabiud.himon.domain.series.model.SeriesUpdate
import com.allanabiud.himon.domain.series.model.applyFilter
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.domain.source.model.StubSource
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.feature.library.matches
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.presentation.library.components.LibraryToolbarTitle
import com.allanabiud.himon.presentation.series.DownloadAction
import com.allanabiud.himon.util.issue.getNextUnread
import com.allanabiud.himon.util.removeCovers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class LibraryViewModel(
    @AppCoroutineScope private val appScope: CoroutineScope,
    private val getLibrarySeries: GetLibrarySeries,
    private val getCategories: GetCategories,
    private val getNextIssues: GetNextIssues,
    private val getIssuesBySeriesId: GetIssuesBySeriesId,
    private val getHistory: GetHistory,
    getUnfinishedIssues: GetUnfinishedIssues,
    private val getBookmarkedIssuesBySeriesId: GetBookmarkedIssuesBySeriesId,
    private val setReadStatus: SetReadStatus,
    private val updateIssue: UpdateIssue,
    private val updateSeries: UpdateSeries,
    private val setSeriesCategories: SetSeriesCategories,
    private val preferences: BasePreferences,
    private val libraryPreferences: LibraryPreferences,
    private val coverCache: CoverCache,
    private val sourceManager: SourceManager,
    private val downloadManager: DownloadManager,
    private val downloadCache: DownloadCache,
) : ViewModel() {

    private val subscriberGate = SubscriberGate()

    private val searchQuery = MutableStateFlow<String?>(null)

    private val selection = MutableStateFlow(emptySet</* Series */ Long>())

    /** Of the issues to continue. Only these or series are selected, as their actions differ. */
    private val issueSelection = MutableStateFlow(emptySet</* Issue */ Long>())

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val activeCategoryIndex = MutableStateFlow(libraryPreferences.lastUsedCategory.get())

    private val displayPreferences = combine(
        libraryPreferences.categoryTabs.changes(),
        libraryPreferences.categoryNumberOfItems.changes(),
        libraryPreferences.showContinueReadingButton.changes(),
        libraryPreferences.continueReadingStyle.changes(),
        ::DisplayPreferences,
    )

    private val hasActiveFilters = getLibraryItemPreferencesFlow().map { prefs ->
        listOf(
            prefs.filterDownloaded,
            prefs.filterUnread,
            prefs.filterStarted,
            prefs.filterBookmarked,
            prefs.filterCompleted,
        )
            .any { it != TriState.DISABLED }
    }
        .distinctUntilChanged()

    // Shared separately so search, selection and dialog changes still reach [state] before the
    // first query result
    private val library = combine(
        searchQuery.debounce(0.25.seconds),
        getCategories.subscribe(),
        getFavoritesFlow(),
        getLibraryItemPreferencesFlow(),
    ) { searchQuery, categories, favorites, itemPreferences ->
        val showSystemCategory = favorites.any { it.librarySeries.categories.contains(0) }
        val filteredFavorites = favorites
            .applyFilters(itemPreferences)
            .let { libraryItems ->
                if (searchQuery.isNullOrEmpty()) {
                    libraryItems
                } else {
                    val queryNode = QueryNode.from(searchQuery)
                    libraryItems.filter { queryNode.matches(it) }
                }
            }

        LibraryData(
            isInitialized = true,
            showSystemCategory = showSystemCategory,
            categories = categories,
            favorites = filteredFavorites,
        )
    }
        .distinctUntilChanged()
        .map { data ->
            Library(
                data = data,
                groupedFavorites = data.favorites
                    .applyGrouping(data.categories, data.showSystemCategory)
                    .applySort(data.favoritesById),
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope + subscriberGate, SharingStarted.Eagerly, null)

    private val unfinishedIssues = libraryPreferences.continueReadingStyle.changes()
        .map { it != ContinueReadingStyle.HIDDEN }
        .distinctUntilChanged()
        .flatMapLatest { if (it) getUnfinishedIssues.subscribe() else flowOf(emptyList()) }
        .stateIn(viewModelScope + subscriberGate, SharingStarted.Eagerly, emptyList())

    private val selectedIssues = combine(unfinishedIssues, issueSelection) { unfinished, selection ->
        unfinished
            .filter { it.issue.id in selection }
            .map { (series, issue) -> SelectedIssue(series, issue, isDownloaded(series, issue)) }
    }

    val state: StateFlow<State> = combine(
        library,
        unfinishedIssues,
        selectedIssues,
        combine(searchQuery, selection, dialog, ::Triple),
        combine(activeCategoryIndex, displayPreferences, hasActiveFilters, ::Triple),
    ) { library, unfinished, selectedIssues, (searchQuery, selection, dialog), (activeIndex, display, hasFilters) ->
        State(
            isLoading = library == null,
            searchQuery = searchQuery,
            selection = selection,
            selectedIssues = selectedIssues,
            hasActiveFilters = hasFilters,
            showCategoryTabs = display.showCategoryTabs,
            showSeriesCount = display.showSeriesCount,
            showSeriesContinueButton = display.showSeriesContinueButton,
            continueReadingStyle = display.continueReadingStyle,
            dialog = dialog,
            unfinishedIssues = unfinished,
            libraryData = library?.data ?: LibraryData(),
            activeCategoryIndex = activeIndex,
            groupedFavorites = library?.groupedFavorites.orEmpty(),
        )
    }
        .stateIn(viewModelScope + subscriberGate, subscriberGate.whileSubscribed(5.seconds), State())

    private data class DisplayPreferences(
        val showCategoryTabs: Boolean,
        val showSeriesCount: Boolean,
        val showSeriesContinueButton: Boolean,
        val continueReadingStyle: ContinueReadingStyle,
    )

    private data class Library(
        val data: LibraryData,
        val groupedFavorites: Map<Category, List</* LibraryItem */ Long>>,
    )

    private fun List<LibraryItem>.applyFilters(
        preferences: ItemPreferences,
    ): List<LibraryItem> {
        val downloadedOnly = preferences.globalFilterDownloaded
        val filterDownloaded = if (downloadedOnly) TriState.ENABLED_IS else preferences.filterDownloaded
        val filterUnread = preferences.filterUnread
        val filterStarted = preferences.filterStarted
        val filterBookmarked = preferences.filterBookmarked
        val filterCompleted = preferences.filterCompleted

        val filterFnDownloaded: (LibraryItem) -> Boolean = {
            applyFilter(filterDownloaded) { it.isLocal || it.downloadCount > 0 }
        }

        val filterFnUnread: (LibraryItem) -> Boolean = {
            applyFilter(filterUnread) { it.librarySeries.unreadCount > 0 }
        }

        val filterFnStarted: (LibraryItem) -> Boolean = {
            applyFilter(filterStarted) { it.librarySeries.hasStarted }
        }

        val filterFnBookmarked: (LibraryItem) -> Boolean = {
            applyFilter(filterBookmarked) { it.librarySeries.hasBookmarks }
        }

        val filterFnCompleted: (LibraryItem) -> Boolean = {
            applyFilter(filterCompleted) { it.librarySeries.series.status == SeriesStatus.COMPLETED }
        }

        return fastFilter {
            filterFnDownloaded(it) &&
                filterFnUnread(it) &&
                filterFnStarted(it) &&
                filterFnBookmarked(it) &&
                filterFnCompleted(it)
        }
    }

    private fun List<LibraryItem>.applyGrouping(
        categories: List<Category>,
        showSystemCategory: Boolean,
    ): Map<Category, List</* LibraryItem */ Long>> {
        val groupCache = mutableMapOf</* Category */ Long, MutableList</* LibraryItem */ Long>>()
        forEach { item ->
            item.librarySeries.categories.forEach { categoryId ->
                groupCache.getOrPut(categoryId) { mutableListOf() }.add(item.id)
            }
        }
        return categories.filter { showSystemCategory || !it.isSystemCategory }
            .associateWith { groupCache[it.id]?.toList().orEmpty() }
    }

    private fun Map<Category, List</* LibraryItem */ Long>>.applySort(
        favoritesById: Map<Long, LibraryItem>,
    ): Map<Category, List</* LibraryItem */ Long>> {
        // The collator already ignores case, and lowercasing on every comparison is slow on large libraries
        val sortAlphabetically: (LibraryItem, LibraryItem) -> Int = { series1, series2 ->
            series1.librarySeries.series.title.compareToWithCollator(series2.librarySeries.series.title)
        }

        fun LibrarySort.comparator(): Comparator<LibraryItem> = Comparator { series1, series2 ->
            when (this.type) {
                LibrarySort.Type.Alphabetical -> {
                    sortAlphabetically(series1, series2)
                }
                LibrarySort.Type.LastRead -> {
                    compareValues(series1.librarySeries.lastRead, series2.librarySeries.lastRead)
                }
                LibrarySort.Type.LastUpdate -> {
                    compareValues(series1.librarySeries.series.lastUpdate, series2.librarySeries.series.lastUpdate)
                }
                LibrarySort.Type.UnreadCount -> when {
                    // Ensure unread content comes first
                    series1.librarySeries.unreadCount == series2.librarySeries.unreadCount -> 0
                    series1.librarySeries.unreadCount == 0L -> if (this.isAscending) 1 else -1
                    series2.librarySeries.unreadCount == 0L -> if (this.isAscending) -1 else 1
                    else -> series1.librarySeries.unreadCount.compareTo(series2.librarySeries.unreadCount)
                }
                LibrarySort.Type.TotalIssues -> {
                    series1.librarySeries.totalIssues.compareTo(series2.librarySeries.totalIssues)
                }
                LibrarySort.Type.LatestIssue -> {
                    compareValues(series1.librarySeries.latestUpload, series2.librarySeries.latestUpload)
                }
                LibrarySort.Type.IssueFetchDate -> {
                    compareValues(series1.librarySeries.issueFetchedAt, series2.librarySeries.issueFetchedAt)
                }
                LibrarySort.Type.DateAdded -> {
                    compareValues(series1.librarySeries.series.favoriteAt, series2.librarySeries.series.favoriteAt)
                }
                LibrarySort.Type.Random -> {
                    error("Why Are We Still Here? Just To Suffer?")
                }
            }
        }

        return mapValues { (key, value) ->
            if (key.sort.type == LibrarySort.Type.Random) {
                return@mapValues value.shuffled(Random(libraryPreferences.randomSortSeed.get()))
            }

            val series = value.mapNotNull { favoritesById[it] }

            val comparator = key.sort.comparator()
                .let { if (key.sort.isAscending) it else it.reversed() }
                .thenComparator(sortAlphabetically)

            series.sortedWith(comparator).map { it.id }
        }
    }

    private fun getLibraryItemPreferencesFlow(): Flow<ItemPreferences> {
        return combine<Any, ItemPreferences>(
            libraryPreferences.downloadBadge.changes(),
            libraryPreferences.unreadBadge.changes(),
            libraryPreferences.sourceBadge.changes(),

            preferences.downloadedOnly.changes(),
            libraryPreferences.filterDownloaded.changes(),
            libraryPreferences.filterUnread.changes(),
            libraryPreferences.filterStarted.changes(),
            libraryPreferences.filterBookmarked.changes(),
            libraryPreferences.filterCompleted.changes(),
        ) {
            ItemPreferences(
                downloadBadge = it[0] as Boolean,
                unreadBadge = it[1] as Boolean,
                sourceBadge = it[2] as Boolean,
                globalFilterDownloaded = it[3] as Boolean,
                filterDownloaded = it[4] as TriState,
                filterUnread = it[5] as TriState,
                filterStarted = it[6] as TriState,
                filterBookmarked = it[7] as TriState,
                filterCompleted = it[8] as TriState,
            )
        }
    }

    private fun getFavoritesFlow(): Flow<List<LibraryItem>> {
        return combine(
            getLibrarySeries.subscribe(),
            getLibraryItemPreferencesFlow(),
            downloadCache.changes.pausedWhileUnsubscribed(),
        ) { librarySeries, preferences, _ ->
            val sources = librarySeries
                .mapTo(mutableSetOf()) { it.series.source }
                .associateWith {
                    val source = sourceManager.getOrStub(it)
                    Source(
                        id = source.id,
                        lang = source.language,
                        name = source.name,
                        isStub = source is StubSource,
                        symbol = source.symbol,
                    )
                }
            val downloadCounts = downloadManager.getDownloadCounts(librarySeries.map { it.series })
            librarySeries.map { series ->
                val source = sources.getValue(series.series.source)
                val downloadCount = downloadCounts.getValue(series.id)
                LibraryItem(
                    librarySeries = series,
                    downloadCount = downloadCount,
                    unreadCount = series.unreadCount,
                    isLocal = series.series.isLocal(),
                    sourceName = source.name.lowercase(),
                    sourceLanguage = source.lang,
                    badges = LibraryItem.Badges(
                        downloadCount = if (preferences.downloadBadge) {
                            downloadCount
                        } else {
                            0
                        },
                        unreadCount = if (preferences.unreadBadge) {
                            series.unreadCount
                        } else {
                            0
                        },
                        source = source.takeIf { preferences.sourceBadge },
                    ),
                )
            }
        }
    }

    private suspend fun getCategoryIds(series: Series): Set<Long> {
        return state.value.libraryData.favoritesById[series.id]
            ?.librarySeries
            ?.categories
            // The library reports no category as 0
            ?.filterTo(mutableSetOf()) { it != 0L }
            ?: getCategories.await(series.id).mapTo(mutableSetOf()) { it.id }
    }

    suspend fun getNextUnreadIssue(series: Series): Issue? {
        val issues = getIssuesBySeriesId.await(series.id, applyScanlatorFilter = true)
        val lastOpenedId = getHistory.awaitLastOpenedIssueId(series.id)
        return withContext(Dispatchers.Default) {
            issues.getNextUnread(
                series = series,
                downloadedOnly = preferences.downloadedOnly.get(),
                downloadManager = downloadManager,
                lastOpenedId = lastOpenedId,
            )
        }
    }

    /**
     * Queues the amount specified of unread issues from the list of selected series
     */
    fun performDownloadAction(action: DownloadAction) {
        when (action) {
            DownloadAction.NEXT_1_ISSUE -> downloadNextIssues(1)
            DownloadAction.NEXT_5_ISSUES -> downloadNextIssues(5)
            DownloadAction.NEXT_10_ISSUES -> downloadNextIssues(10)
            DownloadAction.NEXT_25_ISSUES -> downloadNextIssues(25)
            DownloadAction.UNREAD_ISSUES -> downloadNextIssues(null)
            DownloadAction.BOOKMARKED_ISSUES -> downloadBookmarkedIssues()
        }
        clearSelection()
    }

    private fun downloadNextIssues(amount: Int?) {
        val seriesList = selectedSeries
        appScope.launch {
            seriesList.forEach { series ->
                val issues = getNextIssues.await(series.id)
                    .filterNotQueuedOrDownloaded(series)
                    .let { if (amount != null) it.take(amount) else it }

                downloadManager.downloadIssues(series, issues)
            }
        }
    }

    private fun downloadBookmarkedIssues() {
        val seriesList = selectedSeries
        appScope.launch {
            seriesList.forEach { series ->
                val issues = getBookmarkedIssuesBySeriesId.await(series.id)
                    .filterNotQueuedOrDownloaded(series)
                downloadManager.downloadIssues(series, issues)
            }
        }
    }

    private fun List<Issue>.filterNotQueuedOrDownloaded(series: Series): List<Issue> {
        val queuedDownloads = downloadManager.getQueuedDownloadsByIssueId()
        val downloadedIssueIds = downloadManager.getDownloadedIssueIds(this, series)
        return fastFilterNot { it.id in queuedDownloads || it.id in downloadedIssueIds }
    }

    /**
     * Marks series' issues read status.
     */
    fun markReadSelection(read: Boolean) {
        val selection = selectedSeries
        appScope.launch {
            selection.forEach { series ->
                setReadStatus.await(
                    series = series,
                    read = read,
                )
            }
        }
        clearSelection()
    }

    private fun isDownloaded(series: Series, issue: Issue): Boolean =
        !series.isLocal() &&
            downloadManager.isIssueDownloaded(issue.name, issue.scanlator, issue.url, series.title, series.source)

    /** Selects or unselects one of the issues to continue. */
    fun toggleIssueSelection(issue: Issue) {
        clearSeriesSelection()
        issueSelection.update { if (issue.id in it) it - issue.id else it + issue.id }
    }

    fun markSelectedIssuesRead(read: Boolean) {
        val issues = state.value.selectedIssues.map { it.issue }
        appScope.launch { setReadStatus.await(read, *issues.toTypedArray()) }
        clearSelection()
    }

    /** Marks the issues of its series before [selected] as read. */
    fun markPreviousIssuesRead(selected: SelectedIssue) {
        appScope.launch {
            val previous = getIssuesBySeriesId.await(selected.series.id, applyScanlatorFilter = true)
                .sortedWith(getIssueSort(selected.series, sortDescending = false))
                .takeWhile { it.id != selected.issue.id }
            setReadStatus.await(read = true, *previous.toTypedArray())
        }
        clearSelection()
    }

    fun bookmarkSelectedIssues(bookmark: Boolean) {
        val updates = state.value.selectedIssues
            .filter { it.issue.bookmark != bookmark }
            .map { IssueUpdate(it.issue.id) { this.bookmark = bookmark } }
        appScope.launch { updateIssue.awaitAll(updates) }
        clearSelection()
    }

    fun downloadSelectedIssues() {
        val selected = state.value.selectedIssues.filterNot { it.series.isLocal() }
        appScope.launch {
            selected.groupBy({ it.series }, { it.issue }).forEach { (series, issues) ->
                downloadManager.downloadIssues(series, issues.filterNotQueuedOrDownloaded(series))
            }
        }
        clearSelection()
    }

    fun openDeleteIssuesDialog() {
        dialog.update { Dialog.DeleteIssues(state.value.selectedIssues.filter { it.isDownloaded }) }
    }

    /** Deletes the downloads of [selected]. */
    fun deleteIssues(selected: List<SelectedIssue>) {
        appScope.launch {
            selected.groupBy({ it.series }, { it.issue }).forEach { (series, issues) ->
                val source = sourceManager.get(series.source) ?: return@forEach
                downloadManager.deleteIssues(issues, series, source)
            }
        }
        clearSelection()
    }

    /**
     * Remove the selected series.
     *
     * @param seriesList the list of series to delete.
     * @param deleteFromLibrary whether to delete series from library.
     * @param deleteIssues whether to delete downloaded issues.
     */
    fun removeSeriesList(seriesList: List<Series>, deleteFromLibrary: Boolean, deleteIssues: Boolean) {
        appScope.launch {
            if (deleteFromLibrary) {
                val toDelete = seriesList.map {
                    it.removeCovers(coverCache)
                    SeriesUpdate(it.id) {
                        favoriteAt = null
                    }
                }
                updateSeries.awaitAll(toDelete)
            }

            if (deleteIssues) {
                seriesList.forEach { series ->
                    val source = sourceManager.get(series.source) ?.takeIf { it.isOnline() }
                    if (source != null) {
                        downloadManager.deleteSeries(series, source)
                    }
                }
            }
        }
    }

    /**
     * Bulk update categories of series using old and new common categories.
     *
     * @param seriesList the list of series to move.
     * @param addCategories the categories to add for all series.
     * @param removeCategories the categories to remove in all series.
     */
    fun setSeriesCategories(seriesList: List<Series>, addCategories: List<Long>, removeCategories: List<Long>) {
        appScope.launch {
            seriesList.forEach { series ->
                val categoryIds = getCategoryIds(series)
                    .subtract(removeCategories.toSet())
                    .plus(addCategories)
                    .toList()

                setSeriesCategories.await(series.id, categoryIds)
            }
        }
    }

    fun getDisplayMode(): PreferenceMutableState<LibraryDisplayMode> {
        return libraryPreferences.displayMode.asState(viewModelScope)
    }

    fun getColumnsForOrientation(isLandscape: Boolean): PreferenceMutableState<Int> {
        return (if (isLandscape) libraryPreferences.landscapeColumns else libraryPreferences.portraitColumns)
            .asState(viewModelScope)
    }

    fun getRandomLibraryItemForCurrentCategory(): LibraryItem? {
        val state = state.value
        return state.getItemsForCategoryId(state.activeCategory?.id).randomOrNull()
    }

    fun showSettingsDialog() {
        dialog.update { Dialog.SettingsSheet }
    }

    private data class LastSelection(val categoryId: Long, val seriesId: Long)

    private var lastSelection: LastSelection? = null

    /**
     * Reads from [selection] rather than [state], which is derived asynchronously and can still
     * hold the previous selection immediately after a toggle.
     */
    private val selectedSeries: List<Series>
        get() {
            val favoritesById = state.value.libraryData.favoritesById
            return selection.value.mapNotNull { favoritesById[it]?.librarySeries?.series }
        }

    fun clearSelection() {
        clearSeriesSelection()
        issueSelection.update { setOf() }
    }

    private fun clearSeriesSelection() {
        lastSelection = null
        selection.update { setOf() }
    }

    fun toggleSelection(category: Category, series: LibrarySeries) {
        issueSelection.update { setOf() }
        selection.update { selection ->
            val newSelection = selection.mutate { set ->
                if (!set.remove(series.id)) set.add(series.id)
            }
            lastSelection = LastSelection(category.id, series.id).takeIf { series.id in newSelection }
            newSelection
        }
    }

    /**
     * Selects all series between and including the given series and the last pressed series from the
     * same category as the given series
     */
    fun toggleRangeSelection(category: Category, series: LibrarySeries) {
        issueSelection.update { setOf() }
        val state = state.value
        selection.update { selection ->
            val newSelection = selection.mutate { list ->
                val items = state.getItemsForCategoryId(category.id).fastMap { it.id }
                val lastSeriesIndex = lastSelection
                    ?.takeIf { it.categoryId == category.id && it.seriesId in list }
                    ?.let { items.indexOf(it.seriesId) }
                    ?: -1
                val curSeriesIndex = items.indexOf(series.id)
                if (lastSeriesIndex == -1 || curSeriesIndex == -1) {
                    list.add(series.id)
                    return@mutate
                }

                val selectionRange = when {
                    lastSeriesIndex < curSeriesIndex -> lastSeriesIndex..curSeriesIndex
                    else -> curSeriesIndex..lastSeriesIndex
                }
                list.addAll(items.subList(selectionRange.first, selectionRange.last + 1))
            }
            lastSelection = LastSelection(category.id, series.id)
            newSelection
        }
    }

    fun selectAll() {
        lastSelection = null
        val state = state.value
        if (state.selectedIssues.isNotEmpty()) {
            issueSelection.update { it + state.activeIssueIdsToContinue }
            return
        }
        selection.update { selection ->
            selection.mutate { list ->
                state.getItemsForCategoryId(state.activeCategory?.id).map { it.id }.let(list::addAll)
            }
        }
    }

    fun invertSelection() {
        lastSelection = null
        val state = state.value
        if (state.selectedIssues.isNotEmpty()) {
            val ids = state.activeIssueIdsToContinue
            issueSelection.update { (it - ids) + (ids - it) }
            return
        }
        selection.update { selection ->
            selection.mutate { list ->
                val itemIds = state.getItemsForCategoryId(state.activeCategory?.id).fastMap { it.id }
                val (toRemove, toAdd) = itemIds.partition { it in list }
                list.removeAll(toRemove)
                list.addAll(toAdd)
            }
        }
    }

    fun search(query: String?) {
        searchQuery.update { query }
    }

    fun updateActiveCategoryIndex(index: Int) {
        activeCategoryIndex.update { index }
        // Coerce here rather than reading it back off [state], which is derived asynchronously
        // and would still hold the previous index at this point.
        val lastIndex = state.value.displayedCategories.lastIndex.coerceAtLeast(0)
        libraryPreferences.lastUsedCategory.set(index.coerceIn(0, lastIndex))
    }

    fun openChangeCategoryDialog() {
        viewModelScope.launch {
            // Create a copy of selected series
            val seriesList = selectedSeries

            // Hide the default category because it has a different behavior than the ones from db.
            val categories = state.value.displayedCategories.filter { it.id != 0L }

            val seriesCategoryIds = seriesList.map { getCategoryIds(it) }
            val common = seriesCategoryIds.reduceOrNull { set1, set2 -> set1 intersect set2 }.orEmpty()
            val mix = seriesCategoryIds.flatten().toSet() - common
            val preselected = categories
                .map {
                    when (it.id) {
                        in common -> CheckboxState.State.Checked(it)
                        in mix -> CheckboxState.TriState.Exclude(it)
                        else -> CheckboxState.State.None(it)
                    }
                }

            dialog.update { Dialog.ChangeCategory(seriesList, preselected) }
        }
    }

    fun openDeleteSeriesDialog() {
        dialog.update { Dialog.DeleteSeries(selectedSeries) }
    }

    fun closeDialog() {
        dialog.update { null }
    }

    sealed interface Dialog {
        data object SettingsSheet : Dialog
        data class ChangeCategory(
            val series: List<Series>,
            val initialSelection: List<CheckboxState<Category>>,
        ) : Dialog

        data class DeleteSeries(val series: List<Series>) : Dialog

        data class DeleteIssues(val issues: List<SelectedIssue>) : Dialog
    }

    @Immutable
    data class SelectedIssue(val series: Series, val issue: Issue, val isDownloaded: Boolean)

    @Immutable
    private data class ItemPreferences(
        val downloadBadge: Boolean,
        val unreadBadge: Boolean,
        val sourceBadge: Boolean,

        val globalFilterDownloaded: Boolean,
        val filterDownloaded: TriState,
        val filterUnread: TriState,
        val filterStarted: TriState,
        val filterBookmarked: TriState,
        val filterCompleted: TriState,
    )

    @Immutable
    data class LibraryData(
        val isInitialized: Boolean = false,
        val showSystemCategory: Boolean = false,
        val categories: List<Category> = emptyList(),
        val favorites: List<LibraryItem> = emptyList(),
    ) {
        val favoritesById by lazy { favorites.associateBy { it.id } }
    }

    @Immutable
    data class State(
        val isInitialized: Boolean = false,
        val isLoading: Boolean = true,
        val searchQuery: String? = null,
        val selection: Set</* Series */ Long> = setOf(),
        val selectedIssues: List<SelectedIssue> = emptyList(),
        val hasActiveFilters: Boolean = false,
        val showCategoryTabs: Boolean = false,
        val showSeriesCount: Boolean = false,
        val showSeriesContinueButton: Boolean = false,
        val continueReadingStyle: ContinueReadingStyle = ContinueReadingStyle.CARDS,
        val dialog: Dialog? = null,
        private val unfinishedIssues: List<UnfinishedIssue> = emptyList(),
        val libraryData: LibraryData = LibraryData(),
        private val activeCategoryIndex: Int = 0,
        private val groupedFavorites: Map<Category, List</* LibraryItem */ Long>> = emptyMap(),
    ) {
        val displayedCategories: List<Category> = groupedFavorites.keys.toList()

        val coercedActiveCategoryIndex = activeCategoryIndex.coerceIn(
            minimumValue = 0,
            maximumValue = displayedCategories.lastIndex.coerceAtLeast(0),
        )

        val activeCategory: Category? = displayedCategories.getOrNull(coercedActiveCategoryIndex)

        val isLibraryEmpty = libraryData.favorites.isEmpty()

        val selectedCount = selection.size + selectedIssues.size

        val selectionMode = selectedCount > 0

        val selectedIssueIds: Set<Long> = selectedIssues.mapTo(mutableSetOf()) { it.issue.id }

        /** Those shown in the open category. */
        val activeIssueIdsToContinue: Set<Long>
            get() = activeCategory?.let(::getIssuesToContinue).orEmpty().mapTo(mutableSetOf()) { it.issue.id }

        val selectedSeries by lazy { selection.mapNotNull { libraryData.favoritesById[it]?.librarySeries?.series } }

        /**
         * Those of the series in [category], and in the default one also those of series outside the library. Left out
         * of search results and filtered series.
         */
        fun getIssuesToContinue(category: Category): List<UnfinishedIssue> {
            if (!searchQuery.isNullOrEmpty() || hasActiveFilters) return emptyList()
            return unfinishedIssues
                .filter { (series) ->
                    if (series.favorite) {
                        category.id in libraryData.favoritesById[series.id]?.librarySeries?.categories.orEmpty()
                    } else {
                        category.isSystemCategory
                    }
                }
                .take(MAX_ISSUES_TO_CONTINUE)
        }

        fun getItemsForCategoryId(categoryId: Long?): List<LibraryItem> {
            if (categoryId == null) return emptyList()
            val category = displayedCategories.find { it.id == categoryId } ?: return emptyList()
            return getItemsForCategory(category)
        }

        fun getItemsForCategory(category: Category): List<LibraryItem> {
            return groupedFavorites[category].orEmpty().mapNotNull { libraryData.favoritesById[it] }
        }

        fun getItemCountForCategory(category: Category): Int? {
            return if (showSeriesCount || !searchQuery.isNullOrEmpty()) groupedFavorites[category]?.size else null
        }

        fun getToolbarTitle(
            defaultTitle: String,
            defaultCategoryTitle: String,
            page: Int,
        ): LibraryToolbarTitle {
            val category = displayedCategories.getOrNull(page) ?: return LibraryToolbarTitle(defaultTitle)
            val categoryName = category.let {
                if (it.isSystemCategory) defaultCategoryTitle else it.name
            }
            val title = if (showCategoryTabs) defaultTitle else categoryName
            val count = when {
                !showSeriesCount -> null
                !showCategoryTabs -> getItemCountForCategory(category)
                // Whole library count
                else -> libraryData.favorites.size
            }
            return LibraryToolbarTitle(title, count)
        }
    }
}

/** In each category. */
private const val MAX_ISSUES_TO_CONTINUE = 20
