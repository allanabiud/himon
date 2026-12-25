package com.allanabiud.himon.ui.browse.source.browse

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import com.allanabiud.himon.core.common.preference.CheckboxState
import com.allanabiud.himon.core.common.preference.mapAsCheckboxState
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.AppCoroutineScope
import com.allanabiud.himon.core.preference.asState
import com.allanabiud.himon.data.cache.CoverCache
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.category.interactor.SetSeriesCategories
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.issue.interactor.GetIssuesBySeriesId
import com.allanabiud.himon.domain.issue.interactor.SetReadStatus
import com.allanabiud.himon.domain.issue.interactor.SetSeriesDefaultIssueFlags
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.interactor.GetDuplicateLibrarySeries
import com.allanabiud.himon.domain.series.interactor.GetSeries
import com.allanabiud.himon.domain.series.interactor.UpdateSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesUpdate
import com.allanabiud.himon.domain.series.model.SeriesWithIssueCount
import com.allanabiud.himon.domain.source.interactor.UpdateSeriesFromRemote
import com.allanabiud.himon.domain.source.repository.SourcePagingSource
import com.allanabiud.himon.domain.source.repository.SourceRepository
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.domain.source.service.SourcePreferences
import com.allanabiud.himon.domain.storage.service.StoragePreferences
import com.allanabiud.himon.source.Source
import com.allanabiud.himon.source.model.Filter
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.util.removeCovers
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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class BrowseSourceViewModel(
    @Assisted private val sourceId: Long,
    @Assisted searchQuery: String?,
    @Assisted private val listing: Listing?,
    @AppCoroutineScope private val appScope: CoroutineScope,
    private val sourceManager: SourceManager,
    sourcePreferences: SourcePreferences,
    storagePreferences: StoragePreferences,
    private val libraryPreferences: LibraryPreferences,
    private val coverCache: CoverCache,
    private val sourceRepository: SourceRepository,
    private val getDuplicateLibrarySeries: GetDuplicateLibrarySeries,
    private val getCategories: GetCategories,
    private val setSeriesCategories: SetSeriesCategories,
    private val setSeriesDefaultIssueFlags: SetSeriesDefaultIssueFlags,
    private val getSeries: GetSeries,
    private val updateSeries: UpdateSeries,
    private val updateSeriesFromRemote: UpdateSeriesFromRemote,
    private val getIssuesBySeriesId: GetIssuesBySeriesId,
    private val downloadManager: DownloadManager,
    private val setReadStatus: SetReadStatus,
) : ViewModel() {

    val state: StateFlow<BrowseSourceViewModel.State>
        field = MutableStateFlow<BrowseSourceViewModel.State>(State())

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(sourceId: Long, searchQuery: String?, listing: Listing?): BrowseSourceViewModel
    }

    var displayMode by sourcePreferences.sourceDisplayMode.asState(viewModelScope)
    val continueReadingStyle = sourcePreferences.continueReadingStyle
    val portraitColumns = sourcePreferences.portraitColumns
    val landscapeColumns = sourcePreferences.landscapeColumns
    val hideInLibraryItems = sourcePreferences.hideInLibraryItems
    val localOrder = storagePreferences.localOrder

    private val source: Source? get() = state.value.source

    private val eventChannel = Channel<Event>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val source = sourceManager.getOrStub(sourceId)

            if (searchQuery == null && source.listings.isNotEmpty()) {
                state.update { it.copy(source = source) }
                state.update { it.copy(filters = loadFilters()) }
            } else {
                state.update { it.copy(source = source, toolbarQuery = searchQuery, isOpenedWithSearch = true) }
                val filters = loadFilters()
                state.update { it.copy(search = Search(searchQuery, filters), filters = filters) }
            }
        }
    }

    /** Asks for new ones each time, as they hold the user's choices. */
    private suspend fun loadFilters(): List<Filter> = withContext(Dispatchers.IO) {
        try {
            source?.getFilters().orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to load the filters of ${source?.name}" }
            emptyList()
        }
    }

    private val listingSeries = mutableMapOf<String, Flow<PagingData<StateFlow<Series>>>>()

    /** Kept, so going back to a listing doesn't load it again. */
    fun getSeries(listing: Listing): Flow<PagingData<StateFlow<Series>>> =
        listingSeries.getOrPut(listing.key) { loadSeries { sourceRepository.browse(sourceId, listing) } }

    val searchResults: StateFlow<Flow<PagingData<StateFlow<Series>>>> = state.map { it.search }
        .distinctUntilChanged()
        .map { search ->
            if (search == null) return@map emptyFlow()
            loadSeries { sourceRepository.search(sourceId, search.query.orEmpty(), search.filters, listing) }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyFlow())

    private fun loadSeries(pagingSource: () -> SourcePagingSource): Flow<PagingData<StateFlow<Series>>> =
        localOrder.changes()
            .flatMapLatest { Pager(PagingConfig(pageSize = 25), pagingSourceFactory = pagingSource).flow }
            .map { pagingData ->
                pagingData.map { series ->
                    getSeries.subscribe(series.url, series.source)
                        .map { it ?: series }
                        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), series)
                }
            }
            .cachedIn(viewModelScope)
            .combine(hideInLibraryItems.changes()) { pagingData, hideInLibraryItems ->
                pagingData.filter { !hideInLibraryItems || !it.value.favorite }
            }
            .cachedIn(viewModelScope)

    /** Also stops filtering, but keeps searching for what the user typed. */
    fun resetFilters() {
        viewModelScope.launch {
            val filters = loadFilters()
            state.update {
                val search = it.search?.takeUnless { search -> search.query == null && it.canBrowse }
                it.copy(search = search?.let { Search(search.query, filters) }, filters = filters)
            }
        }
    }

    /** Goes back to the listings. */
    fun closeSearch() {
        val hadSearch = state.value.search != null
        state.update { it.copy(search = null, toolbarQuery = null) }
        if (!hadSearch) return
        viewModelScope.launch {
            val filters = loadFilters()
            state.update { it.copy(filters = filters) }
        }
    }

    fun search(query: String) {
        state.update {
            it.copy(search = Search(query, it.filters, it.search?.isFiltered == true), toolbarQuery = query)
        }
    }

    /**
     * Applies what the user chose in [State.filters].
     */
    fun applyFilters() {
        state.update {
            it.copy(search = Search(it.search?.query, it.filters, isFiltered = true))
        }
    }

    fun searchGenre(genreName: String) {
        viewModelScope.launch {
            val filters = loadFilters()
            val query = genreName.takeUnless { filters.selectGenre(genreName) }
            state.update {
                it.copy(
                    search = Search(query, filters, isFiltered = query == null),
                    filters = filters,
                    toolbarQuery = query,
                )
            }
        }
    }

    private fun List<Filter>.selectGenre(name: String): Boolean = any { filter ->
        when (filter) {
            is Filter.Group -> filter.filters.selectGenre(name)
            is Filter.TriState -> filter.name.equals(name, ignoreCase = true)
                .also { if (it) filter.state = Filter.TriState.State.INCLUDED }
            is Filter.Toggle -> filter.name.equals(name, ignoreCase = true).also { if (it) filter.isOn = true }
            is Filter.Choice -> {
                val index = filter.options.indexOfFirst { it.equals(name, ignoreCase = true) }
                if (index != -1) filter.selected = index
                index != -1
            }
            is Filter.Text, is Filter.Sort -> false
        }
    }

    /**
     * Adds or removes a series from the library.
     *
     * @param series the series to update.
     */
    fun changeSeriesFavorite(series: Series) {
        appScope.launch {
            val update = if (series.favorite) {
                series.removeCovers(coverCache)
                SeriesUpdate(series.id) { favoriteAt = null }
            } else {
                setSeriesDefaultIssueFlags.await(series)
                SeriesUpdate(series.id) { favoriteAt = Clock.System.now() }
            }

            updateSeries.await(update)
        }
    }

    fun toggleSelection(series: Series) {
        viewModelScope.launch {
            // With whether it's in the library by now
            val current = getSeries.await(series.id) ?: series
            state.update {
                it.copy(
                    selection = if (series.id in it.selection) {
                        it.selection - series.id
                    } else {
                        it.selection + (series.id to current)
                    },
                )
            }
        }
    }

    fun clearSelection() {
        state.update { it.copy(selection = emptyMap()) }
    }

    fun addSelectionToLibrary() {
        val series = state.value.selection.values.filterNot { it.favorite }
        clearSelection()
        viewModelScope.launch {
            val single = series.singleOrNull()
            val duplicates = single?.let { getDuplicateLibrarySeries(it) }.orEmpty()
            if (single != null && duplicates.isNotEmpty()) {
                setDialog(Dialog.AddDuplicateSeries(single, duplicates))
            } else {
                addFavorites(series)
            }
        }
    }

    fun openRemoveSelectionDialog() {
        setDialog(Dialog.RemoveSeries(state.value.selection.values.toList()))
        clearSelection()
    }

    /** Downloads the issues of the selected series that aren't downloaded yet. */
    fun downloadSelection() {
        val selected = state.value.selection.values.toList()
        clearSelection()
        appScope.launch {
            var count = 0
            var error: Throwable? = null
            selected.forEach { series ->
                loadIssues(series).onFailure { error = it }
                val current = getSeries.await(series.id) ?: series
                val issues = getIssuesBySeriesId.await(series.id)
                downloadManager.downloadIssues(current, downloadManager.filterMissing(current, issues))
                count += issues.size - downloadManager.getDownloadedIssueIds(issues, current).size
            }
            // Those that are still in the queue, as after an error, start again as well
            if (count > 0) downloadManager.startDownloads()
            eventChannel.send(error?.let(Event::Failed) ?: Event.Downloading(count))
        }
    }

    fun markSelectionRead(read: Boolean) {
        val selected = state.value.selection.values.toList()
        clearSelection()
        appScope.launch {
            var error: Throwable? = null
            selected.forEach { series ->
                loadIssues(series).onFailure { error = it }
                setReadStatus.await(series, read)
            }
            error?.let { eventChannel.send(Event.Failed(it)) }
        }
    }

    /** The series may never have been opened, so Himon doesn't always know its issues. */
    private suspend fun loadIssues(series: Series) =
        updateSeriesFromRemote(series, fetchDetails = true, fetchIssues = true)

    fun addFavorites(seriesList: List<Series>) {
        viewModelScope.launch {
            val categories = getCategories()
            val defaultCategoryId = libraryPreferences.defaultCategory.get()
            val defaultCategory = categories.find { it.id == defaultCategoryId.toLong() }

            when {
                // Default category set
                defaultCategory != null -> {
                    seriesList.forEach {
                        moveSeriesToCategories(it, defaultCategory)
                        changeSeriesFavorite(it)
                    }
                }

                // Automatic 'Default' or no categories
                defaultCategoryId == 0 || categories.isEmpty() -> {
                    seriesList.forEach {
                        moveSeriesToCategories(it)
                        changeSeriesFavorite(it)
                    }
                }

                // Choose a category
                else -> {
                    val preselectedIds = seriesList.singleOrNull()
                        ?.let { getCategories.await(it.id) }
                        .orEmpty()
                        .map { it.id }
                    setDialog(
                        Dialog.ChangeSeriesCategory(
                            seriesList,
                            categories.mapAsCheckboxState { it.id in preselectedIds },
                        ),
                    )
                }
            }
        }
    }

    /**
     * Get user categories.
     *
     * @return List of categories, not including the default category
     */
    suspend fun getCategories(): List<Category> {
        return getCategories.subscribe()
            .firstOrNull()
            ?.filterNot { it.isSystemCategory }
            .orEmpty()
    }

    suspend fun getDuplicateLibrarySeries(series: Series): List<SeriesWithIssueCount> {
        return getDuplicateLibrarySeries.invoke(series)
    }

    private fun moveSeriesToCategories(series: Series, vararg categories: Category) {
        moveSeriesToCategories(series, categories.filter { it.id != 0L }.map { it.id })
    }

    fun moveSeriesToCategories(series: Series, categoryIds: List<Long>) {
        viewModelScope.launch(Dispatchers.IO) {
            setSeriesCategories.await(
                seriesId = series.id,
                categoryIds = categoryIds.toList(),
            )
        }
    }

    fun openFilterSheet() {
        setDialog(Dialog.Filter)
    }

    fun setDialog(dialog: Dialog?) {
        state.update { it.copy(dialog = dialog) }
    }

    fun showMigrateDialog(currentSeriesId: Long, target: Series) {
        viewModelScope.launch {
            val current = getSeries.await(currentSeriesId) ?: return@launch
            setDialog(Dialog.Migrate(target = target, current = current))
        }
    }

    fun setToolbarQuery(query: String?) {
        state.update { it.copy(toolbarQuery = query) }
    }

    /**
     * What the source is asked for.
     *
     * @property isFiltered whether the user chose any of the [filters].
     */
    class Search(val query: String?, val filters: List<Filter>, val isFiltered: Boolean = false)

    sealed interface Dialog {
        data object Filter : Dialog
        data class RemoveSeries(val series: List<Series>) : Dialog
        data class AddDuplicateSeries(val series: Series, val duplicates: List<SeriesWithIssueCount>) : Dialog
        data class ChangeSeriesCategory(
            val series: List<Series>,
            val initialSelection: List<CheckboxState.State<Category>>,
        ) : Dialog
        data class Migrate(val target: Series, val current: Series) : Dialog
    }

    sealed interface Event {
        data class Downloading(val issueCount: Int) : Event
        data class Failed(val error: Throwable) : Event
    }

    /** @property selection the selected series by their ids. */
    @Immutable
    data class State(
        val source: Source? = null,
        val search: Search? = null,
        val filters: List<Filter> = emptyList(),
        val toolbarQuery: String? = null,
        val dialog: Dialog? = null,
        val selection: Map<Long, Series> = emptyMap(),
        private val isOpenedWithSearch: Boolean = false,
    ) {
        val listings: List<Listing> get() = source?.listings.orEmpty()

        /** Whether there are listings to go back to from a search. */
        val canBrowse get() = !isOpenedWithSearch && listings.isNotEmpty()

        val canCloseSearch get() = canBrowse && (search != null || toolbarQuery != null)
    }
}
