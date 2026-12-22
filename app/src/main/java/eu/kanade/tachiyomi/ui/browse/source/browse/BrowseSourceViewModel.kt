package eu.kanade.tachiyomi.ui.browse.source.browse

import android.content.res.Configuration
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import app.himon.source.Source
import app.himon.source.model.Filter
import app.himon.source.model.Listing
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import eu.kanade.core.preference.asState
import eu.kanade.domain.series.interactor.UpdateSeries
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.data.cache.CoverCache
import eu.kanade.tachiyomi.util.removeCovers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.core.metro.AppCoroutineScope
import tachiyomi.core.common.preference.CheckboxState
import tachiyomi.core.common.preference.mapAsCheckboxState
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.interactor.GetCategories
import tachiyomi.domain.category.interactor.SetSeriesCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.issue.interactor.SetSeriesDefaultIssueFlags
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.series.interactor.GetDuplicateLibrarySeries
import tachiyomi.domain.series.interactor.GetSeries
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.model.SeriesUpdate
import tachiyomi.domain.series.model.SeriesWithIssueCount
import tachiyomi.domain.source.repository.SourceRepository
import tachiyomi.domain.source.service.SourceManager
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class BrowseSourceViewModel(
    @Assisted private val sourceId: Long,
    @Assisted searchQuery: String?,
    @AppCoroutineScope private val appScope: CoroutineScope,
    private val sourceManager: SourceManager,
    sourcePreferences: SourcePreferences,
    private val libraryPreferences: LibraryPreferences,
    private val coverCache: CoverCache,
    private val sourceRepository: SourceRepository,
    private val getDuplicateLibrarySeries: GetDuplicateLibrarySeries,
    private val getCategories: GetCategories,
    private val setSeriesCategories: SetSeriesCategories,
    private val setSeriesDefaultIssueFlags: SetSeriesDefaultIssueFlags,
    private val getSeries: GetSeries,
    private val updateSeries: UpdateSeries,
) : ViewModel() {

    val state: StateFlow<BrowseSourceViewModel.State>
        field = MutableStateFlow<BrowseSourceViewModel.State>(State())

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(sourceId: Long, searchQuery: String?): BrowseSourceViewModel
    }

    var displayMode by sourcePreferences.sourceDisplayMode.asState(viewModelScope)

    private val source: Source? get() = state.value.source

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val source = sourceManager.getOrStub(sourceId)

            val listing = source.listings.firstOrNull()
            if (searchQuery == null && listing != null) {
                state.update { it.copy(source = source, content = Content.Browse(listing)) }
                state.update { it.copy(filters = loadFilters()) }
            } else {
                state.update { it.copy(source = source, toolbarQuery = searchQuery) }
                val filters = loadFilters()
                state.update { it.copy(content = Content.Search(searchQuery, filters), filters = filters) }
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

    /**
     * Flow of Pager flow tied to [State.content]
     */
    private val hideInLibraryItems = sourcePreferences.hideInLibraryItems.get()
    val seriesPagerFlowFlow = state.mapNotNull { it.content }
        .distinctUntilChanged()
        .map { content ->
            Pager(PagingConfig(pageSize = 25)) {
                when (content) {
                    is Content.Browse -> sourceRepository.browse(sourceId, content.listing)
                    is Content.Search -> sourceRepository.search(sourceId, content.query.orEmpty(), content.filters)
                }
            }.flow.map { pagingData ->
                pagingData.map { series ->
                    getSeries.subscribe(series.url, series.source)
                        .map { it ?: series }
                        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), series)
                }
                    .filter { !hideInLibraryItems || !it.value.favorite }
            }
                .cachedIn(viewModelScope)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyFlow())

    fun getColumnsPreference(orientation: Int): GridCells {
        val isLandscape = orientation == Configuration.ORIENTATION_LANDSCAPE
        val columns = if (isLandscape) {
            libraryPreferences.landscapeColumns
        } else {
            libraryPreferences.portraitColumns
        }.get()
        return if (columns == 0) GridCells.Adaptive(128.dp) else GridCells.Fixed(columns)
    }

    fun resetFilters() {
        viewModelScope.launch {
            val filters = loadFilters()
            state.update { it.copy(filters = filters) }
        }
    }

    fun browse(listing: Listing) {
        state.update { it.copy(content = Content.Browse(listing), toolbarQuery = null) }
        resetFilters()
    }

    fun search(query: String) {
        state.update {
            it.copy(content = Content.Search(query, it.filters), toolbarQuery = query)
        }
    }

    /**
     * Applies what the user chose in [State.filters].
     */
    fun applyFilters() {
        state.update {
            it.copy(content = Content.Search((it.content as? Content.Search)?.query, it.filters))
        }
    }

    fun searchGenre(genreName: String) {
        viewModelScope.launch {
            val filters = loadFilters()
            val query = genreName.takeUnless { filters.selectGenre(genreName) }
            state.update {
                it.copy(content = Content.Search(query, filters), filters = filters, toolbarQuery = query)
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

    fun addFavorite(series: Series) {
        viewModelScope.launch {
            val categories = getCategories()
            val defaultCategoryId = libraryPreferences.defaultCategory.get()
            val defaultCategory = categories.find { it.id == defaultCategoryId.toLong() }

            when {
                // Default category set
                defaultCategory != null -> {
                    moveSeriesToCategories(series, defaultCategory)

                    changeSeriesFavorite(series)
                }

                // Automatic 'Default' or no categories
                defaultCategoryId == 0 || categories.isEmpty() -> {
                    moveSeriesToCategories(series)

                    changeSeriesFavorite(series)
                }

                // Choose a category
                else -> {
                    val preselectedIds = getCategories.await(series.id).map { it.id }
                    setDialog(
                        Dialog.ChangeSeriesCategory(
                            series,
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

    /** What the source is asked for. */
    sealed interface Content {
        class Browse(val listing: Listing) : Content
        class Search(val query: String?, val filters: List<Filter>) : Content
    }

    sealed interface Dialog {
        data object Filter : Dialog
        data class RemoveSeries(val series: Series) : Dialog
        data class AddDuplicateSeries(val series: Series, val duplicates: List<SeriesWithIssueCount>) : Dialog
        data class ChangeSeriesCategory(
            val series: Series,
            val initialSelection: List<CheckboxState.State<Category>>,
        ) : Dialog
        data class Migrate(val target: Series, val current: Series) : Dialog
    }

    @Immutable
    data class State(
        val source: Source? = null,
        val content: Content? = null,
        val filters: List<Filter> = emptyList(),
        val toolbarQuery: String? = null,
        val dialog: Dialog? = null,
    ) {
        val isUserQuery get() = content is Content.Search && !content.query.isNullOrEmpty()
    }
}
