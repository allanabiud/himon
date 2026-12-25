package com.allanabiud.himon.ui.history

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.allanabiud.himon.core.common.preference.CheckboxState
import com.allanabiud.himon.core.common.preference.mapAsCheckboxState
import com.allanabiud.himon.core.common.util.lang.SubscriberGate
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.util.insertSeparators
import com.allanabiud.himon.domain.category.interactor.GetCategories
import com.allanabiud.himon.domain.category.interactor.SetSeriesCategories
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.history.interactor.GetHistory
import com.allanabiud.himon.domain.history.interactor.GetNextIssues
import com.allanabiud.himon.domain.history.interactor.RemoveHistory
import com.allanabiud.himon.domain.history.model.HistoryWithRelations
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.series.interactor.GetDuplicateLibrarySeries
import com.allanabiud.himon.domain.series.interactor.GetSeries
import com.allanabiud.himon.domain.series.interactor.UpdateSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesWithIssueCount
import com.allanabiud.himon.presentation.history.HistoryUiModel
import com.allanabiud.himon.util.lang.toLocalDate
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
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
import logcat.LogPriority
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class HistoryViewModel(
    private val getCategories: GetCategories,
    private val getDuplicateLibrarySeries: GetDuplicateLibrarySeries,
    private val getHistory: GetHistory,
    private val getSeries: GetSeries,
    private val getNextIssues: GetNextIssues,
    private val libraryPreferences: LibraryPreferences,
    private val removeHistory: RemoveHistory,
    private val setSeriesCategories: SetSeriesCategories,
    private val updateSeries: UpdateSeries,
) : ViewModel() {

    private val subscriberGate = SubscriberGate()

    val snackbarHostState: SnackbarHostState = SnackbarHostState()

    private val _events: Channel<Event> = Channel(Channel.UNLIMITED)
    val events: Flow<Event> = _events.receiveAsFlow()

    private val searchQuery = MutableStateFlow<String?>(null)

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val history = searchQuery
        .flatMapLatest { query ->
            getHistory.subscribe(query ?: "")
                .distinctUntilChanged()
                .catch { error ->
                    logcat(LogPriority.ERROR, error)
                    _events.send(Event.InternalError)
                }
                .map { it.toHistoryUiModels() }
                .flowOn(Dispatchers.Default)
        }
        .stateIn(viewModelScope + subscriberGate, SharingStarted.Eagerly, emptyList())

    val state: StateFlow<State> = combine(
        searchQuery,
        history,
        dialog,
    ) { searchQuery, history, dialog ->
        State(searchQuery = searchQuery, list = history, dialog = dialog)
    }
        .stateIn(viewModelScope + subscriberGate, subscriberGate.whileSubscribed(5.seconds), State())

    private fun List<HistoryWithRelations>.toHistoryUiModels(): List<HistoryUiModel> {
        return map { HistoryUiModel.Item(it) }
            .insertSeparators { before, after ->
                val beforeDate = before?.item?.readAt?.toLocalDate()
                val afterDate = after?.item?.readAt?.toLocalDate()
                when {
                    beforeDate != afterDate && afterDate != null -> HistoryUiModel.Header(afterDate)
                    // Return null to avoid adding a separator between two items.
                    else -> null
                }
            }
    }

    fun getNextIssueForSeries(seriesId: Long, issueId: Long) {
        viewModelScope.launch {
            sendNextIssueEvent(getNextIssues.await(seriesId, issueId, onlyUnread = false))
        }
    }

    private suspend fun sendNextIssueEvent(issues: List<Issue>) {
        val issue = issues.firstOrNull()
        _events.send(Event.OpenIssue(issue))
    }

    fun removeFromHistory(history: HistoryWithRelations) {
        viewModelScope.launch {
            removeHistory.await(history)
        }
    }

    fun removeAllFromHistory(seriesId: Long) {
        viewModelScope.launch {
            removeHistory.await(seriesId)
        }
    }

    fun removeAllHistory() {
        viewModelScope.launch {
            val result = removeHistory.awaitAll()
            if (!result) return@launch
            _events.send(Event.HistoryCleared)
        }
    }

    fun updateSearchQuery(query: String?) {
        searchQuery.update { query }
    }

    fun setDialog(dialog: Dialog?) {
        this.dialog.update { dialog }
    }

    /**
     * Get user categories.
     *
     * @return List of categories, not including the default category
     */
    suspend fun getCategories(): List<Category> {
        return getCategories.await().filterNot { it.isSystemCategory }
    }

    private fun moveSeriesToCategory(seriesId: Long, categories: Category?) {
        val categoryIds = listOfNotNull(categories).map { it.id }
        moveSeriesToCategory(seriesId, categoryIds)
    }

    private fun moveSeriesToCategory(seriesId: Long, categoryIds: List<Long>) {
        viewModelScope.launch {
            setSeriesCategories.await(seriesId, categoryIds)
        }
    }

    fun moveSeriesToCategoriesAndAddToLibrary(series: Series, categories: List<Long>) {
        moveSeriesToCategory(series.id, categories)
        if (series.favorite) return

        viewModelScope.launch {
            updateSeries.awaitUpdateFavorite(series.id, true)
        }
    }

    private suspend fun getSeriesCategoryIds(series: Series): List<Long> {
        return getCategories.await(series.id)
            .map { it.id }
    }

    fun addFavorite(seriesId: Long) {
        viewModelScope.launch {
            val series = getSeries.await(seriesId) ?: return@launch

            val duplicates = getDuplicateLibrarySeries(series)
            if (duplicates.isNotEmpty()) {
                dialog.update { Dialog.DuplicateSeries(series, duplicates) }
                return@launch
            }

            addFavorite(series)
        }
    }

    fun addFavorite(series: Series) {
        viewModelScope.launch {
            // Move to default category if applicable
            val categories = getCategories()
            val defaultCategoryId = libraryPreferences.defaultCategory.get().toLong()
            val defaultCategory = categories.find { it.id == defaultCategoryId }

            when {
                // Default category set
                defaultCategory != null -> {
                    val result = updateSeries.awaitUpdateFavorite(series.id, true)
                    if (!result) return@launch
                    moveSeriesToCategory(series.id, defaultCategory)
                }

                // Automatic 'Default' or no categories
                defaultCategoryId == 0L || categories.isEmpty() -> {
                    val result = updateSeries.awaitUpdateFavorite(series.id, true)
                    if (!result) return@launch
                    moveSeriesToCategory(series.id, null)
                }

                // Choose a category
                else -> showChangeCategoryDialog(series)
            }
        }
    }

    fun showMigrateDialog(target: Series, current: Series) {
        dialog.update { Dialog.Migrate(target = target, current = current) }
    }

    fun showChangeCategoryDialog(series: Series) {
        viewModelScope.launch {
            val categories = getCategories()
            val selection = getSeriesCategoryIds(series)
            dialog.update {
                Dialog.ChangeCategory(
                    series = series,
                    initialSelection = categories.mapAsCheckboxState { it.id in selection },
                )
            }
        }
    }

    @Immutable
    data class State(
        val searchQuery: String? = null,
        val list: List<HistoryUiModel>? = null,
        val dialog: Dialog? = null,
    )

    sealed interface Dialog {
        data object DeleteAll : Dialog
        data class Delete(val history: HistoryWithRelations) : Dialog
        data class DuplicateSeries(val series: Series, val duplicates: List<SeriesWithIssueCount>) : Dialog
        data class ChangeCategory(
            val series: Series,
            val initialSelection: List<CheckboxState<Category>>,
        ) : Dialog
        data class Migrate(val target: Series, val current: Series) : Dialog
    }

    sealed interface Event {
        data class OpenIssue(val issue: Issue?) : Event
        data object InternalError : Event
        data object HistoryCleared : Event
    }
}
