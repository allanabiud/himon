package com.allanabiud.himon.feature.migration.list

import androidx.annotation.FloatRange
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.source.getNameForSeriesInfo
import com.allanabiud.himon.domain.issue.interactor.GetIssueSummaryBySeriesId
import com.allanabiud.himon.domain.migration.usecases.MigrateSeriesUseCase
import com.allanabiud.himon.domain.series.interactor.GetSeries
import com.allanabiud.himon.domain.series.interactor.NetworkToLocalSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.interactor.UpdateSeriesFromRemote
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.domain.source.service.SourcePreferences
import com.allanabiud.himon.feature.migration.list.models.MigratingSeries
import com.allanabiud.himon.feature.migration.list.models.MigratingSeries.SearchResult
import com.allanabiud.himon.feature.migration.list.search.SmartSourceSearchEngine
import com.allanabiud.himon.source.Source
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import logcat.LogPriority

@AssistedInject
class MigrationListViewModel(
    @Assisted seriesIds: Collection<Long>,
    @Assisted extraSearchQuery: String?,
    private val preferences: SourcePreferences,
    private val sourceManager: SourceManager,
    private val getSeries: GetSeries,
    private val networkToLocalSeries: NetworkToLocalSeries,
    private val getIssueSummaryBySeriesId: GetIssueSummaryBySeriesId,
    private val migrateSeries: MigrateSeriesUseCase,
    private val updateSeriesFromRemote: UpdateSeriesFromRemote,
) : ViewModel() {

    val state: StateFlow<MigrationListViewModel.State>
        field = MutableStateFlow<MigrationListViewModel.State>(State())

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(seriesIds: Collection<Long>, extraSearchQuery: String?): MigrationListViewModel
    }

    private val smartSearchEngine = SmartSourceSearchEngine(extraSearchQuery)

    val items
        inline get() = state.value.items

    private val hideUnmatched = preferences.migrationHideUnmatched.get()
    private val hideWithoutUpdates = preferences.migrationHideWithoutUpdates.get()

    private val navigateBackChannel = Channel<Unit>()
    val navigateBackEvent = navigateBackChannel.receiveAsFlow()

    private val migrationFailedChannel = Channel<Int>()
    val migrationFailedEvent = migrationFailedChannel.receiveAsFlow()

    private var migrateJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val series = seriesIds
                .map {
                    async {
                        val series = getSeries.await(it) ?: return@async null
                        val issueInfo = getIssueInfo(it)
                        MigratingSeries(
                            series = series,
                            issueCount = issueInfo.issueCount,
                            latestIssue = issueInfo.latestIssue,
                            source = sourceManager.getOrStub(series.source).getNameForSeriesInfo(preferences),
                            parentContext = viewModelScope.coroutineContext,
                        )
                    }
                }
                .awaitAll()
                .filterNotNull()
            state.update { it.copy(items = series) }
            runMigrations(series)
        }
    }

    private suspend fun getIssueInfo(id: Long) = getIssueSummaryBySeriesId.await(id).let { summary ->
        IssueInfo(
            latestIssue = summary.latestIssueNumber,
            issueCount = summary.issueCount.toInt(),
        )
    }

    private suspend fun Series.toSuccessSearchResult(): SearchResult.Success {
        val issueInfo = getIssueInfo(id)
        val source = sourceManager.getOrStub(source).getNameForSeriesInfo(preferences)
        return SearchResult.Success(
            series = this,
            issueCount = issueInfo.issueCount,
            latestIssue = issueInfo.latestIssue,
            source = source,
        )
    }

    private suspend fun runMigrations(seriesList: List<MigratingSeries>) {
        val prioritizeByIssues = preferences.migrationPrioritizeByIssues.get()
        val deepSearchMode = preferences.migrationDeepSearchMode.get()

        val sources = preferences.migrationSources.get()
            .mapNotNull { sourceManager.get(it) }

        for (series in seriesList) {
            if (!currentCoroutineContext().isActive) break
            if (series.series.id !in state.value.seriesIds) continue
            if (series.searchResult.value != SearchResult.Searching) continue
            if (!series.migrationScope.isActive) continue

            val result = try {
                series.migrationScope.async {
                    if (prioritizeByIssues) {
                        val sourceSemaphore = Semaphore(5)
                        sources.map { source ->
                            async innerAsync@{
                                sourceSemaphore.withPermit {
                                    val result = searchSource(series.series, source, deepSearchMode)
                                    if (result == null || result.second.issueCount == 0) return@innerAsync null
                                    result
                                }
                            }
                        }
                            .mapNotNull { it.await() }
                            .maxByOrNull { it.second.latestIssue ?: 0.0 }
                    } else {
                        sources.forEach { source ->
                            val result = searchSource(series.series, source, deepSearchMode)
                            if (result != null) return@async result
                        }
                        null
                    }
                }
                    .await()
            } catch (_: CancellationException) {
                continue
            }

            if (result != null && result.first.thumbnailUrl == null) {
                try {
                    updateSeriesFromRemote(result.first, fetchDetails = true, manualFetch = true).getOrThrow().series
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }

            series.searchResult.value = result?.first?.toSuccessSearchResult() ?: SearchResult.NotFound

            if (result == null && hideUnmatched) {
                removeSeries(series)
            }
            if (result != null &&
                hideWithoutUpdates &&
                (result.second.latestIssue ?: 0.0) <= (series.latestIssue ?: 0.0)
            ) {
                removeSeries(series)
            }

            updateMigrationProgress()
        }
    }

    private suspend fun searchSource(
        series: Series,
        source: Source,
        deepSearchMode: Boolean,
    ): Pair<Series, IssueInfo>? {
        return try {
            val searchResult = if (deepSearchMode) {
                smartSearchEngine.deepSearch(source, series.title)
            } else {
                smartSearchEngine.regularSearch(source, series.title)
            }

            if (searchResult == null || (searchResult.url == series.url && source.id == series.source)) return null

            val localSeries = networkToLocalSeries(searchResult)
            try {
                updateSeriesFromRemote(localSeries, fetchIssues = true).getOrThrow()
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e)
            }
            localSeries to getIssueInfo(localSeries.id)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun updateFinishedCount() {
        state.update { state ->
            state.copy(
                finishedCount = items.count { it.searchResult.value != SearchResult.Searching },
                migrationComplete = migrationComplete(),
            )
        }
    }

    private suspend fun updateMigrationProgress() {
        updateFinishedCount()
        if (items.isEmpty()) {
            navigateBack()
        }
    }

    private fun migrationComplete() = items.all { it.searchResult.value != SearchResult.Searching } &&
        items.any { it.searchResult.value is SearchResult.Success }

    fun useSeriesForMigration(current: Long, target: Long, onMissingIssues: () -> Unit) {
        val migratingSeries = items.find { it.series.id == current } ?: return
        migratingSeries.searchResult.value = SearchResult.Searching
        viewModelScope.launch(Dispatchers.IO) {
            val result = migratingSeries.migrationScope.async {
                val series = getSeries.await(target) ?: return@async null
                try {
                    val source = sourceManager.get(series.source)!!
                    updateSeriesFromRemote(source = source, series = series, fetchIssues = true).getOrThrow().series
                } catch (_: Exception) {
                    null
                }
            }
                .await()

            if (result == null) {
                migratingSeries.searchResult.value = SearchResult.NotFound
                withContext(Dispatchers.Main) { onMissingIssues() }
                return@launch
            }

            migratingSeries.searchResult.value = result.toSuccessSearchResult()
            updateMigrationProgress()
        }
    }

    fun migrateSeriesList() {
        migrateSeriesList(replace = true)
    }

    fun copySeriesList() {
        migrateSeriesList(replace = false)
    }

    private fun migrateSeriesList(replace: Boolean) {
        migrateJob = viewModelScope.launch(Dispatchers.IO) {
            state.update { it.copy(dialog = Dialog.Progress(0f)) }
            val items = items
            var failedCount = 0
            try {
                items.forEachIndexed { index, series ->
                    try {
                        ensureActive()
                        val target = series.searchResult.value.let {
                            if (it is SearchResult.Success) {
                                it.series
                            } else {
                                null
                            }
                        }
                        if (target != null) {
                            if (migrateSeries(current = series.series, target = target, replace = replace)) {
                                removeSeries(series)
                            } else {
                                failedCount++
                            }
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        logcat(LogPriority.WARN, throwable = e)
                    }
                    state.update {
                        it.copy(dialog = Dialog.Progress((index.toFloat() / items.size).coerceAtMost(1f)))
                    }
                }

                // The failed ones stay in the list, to try them again
                if (failedCount == 0) navigateBack() else migrationFailedChannel.send(failedCount)
            } finally {
                updateFinishedCount()
                state.update { it.copy(dialog = null) }
                migrateJob = null
            }
        }
    }

    fun cancelMigrate() {
        migrateJob?.cancel()
        migrateJob = null
    }

    private suspend fun navigateBack() {
        navigateBackChannel.send(Unit)
    }

    fun migrateNow(seriesId: Long, replace: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val series = items.find { it.series.id == seriesId } ?: return@launch
            val target = (series.searchResult.value as? SearchResult.Success)?.series ?: return@launch
            if (migrateSeries(current = series.series, target = target, replace = replace)) {
                removeSeries(seriesId)
            } else {
                migrationFailedChannel.send(1)
            }
        }
    }

    fun removeSeries(seriesId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val item = items.find { it.series.id == seriesId } ?: return@launch
            removeSeries(item)
            item.migrationScope.cancel()
            updateMigrationProgress()
        }
    }

    private fun removeSeries(item: MigratingSeries) {
        state.update { it.copy(items = items.toMutableList().apply { remove(item) }) }
    }

    override fun onCleared() {
        items.forEach {
            it.migrationScope.cancel()
        }
    }

    fun showMigrateDialog(copy: Boolean) {
        state.update { state ->
            state.copy(
                dialog = Dialog.Migrate(
                    copy = copy,
                    totalCount = items.size,
                    skippedCount = items.count { it.searchResult.value == SearchResult.NotFound },
                ),
            )
        }
    }

    fun showExitDialog() {
        state.update {
            it.copy(dialog = Dialog.Exit)
        }
    }

    fun dismissDialog() {
        state.update { it.copy(dialog = null) }
    }

    data class IssueInfo(
        val latestIssue: Double?,
        val issueCount: Int,
    )

    sealed interface Dialog {
        data class Migrate(val copy: Boolean, val totalCount: Int, val skippedCount: Int) : Dialog
        data class Progress(@FloatRange(0.0, 1.0) val progress: Float) : Dialog
        data object Exit : Dialog
    }

    data class State(
        val items: List<MigratingSeries> = listOf(),
        val finishedCount: Int = 0,
        val migrationComplete: Boolean = false,
        val dialog: Dialog? = null,
    ) {
        val seriesIds: List<Long> = items.map { it.series.id }
    }
}
