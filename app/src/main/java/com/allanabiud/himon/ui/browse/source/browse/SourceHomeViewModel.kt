package com.allanabiud.himon.ui.browse.source.browse

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.history.interactor.GetUnfinishedIssues
import com.allanabiud.himon.domain.history.model.UnfinishedIssue
import com.allanabiud.himon.domain.issue.interactor.GetIssue
import com.allanabiud.himon.domain.issue.interactor.SyncReadingProgress
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.series.interactor.NetworkToLocalSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.interactor.UpdateSeriesFromRemote
import com.allanabiud.himon.domain.source.model.toIssue
import com.allanabiud.himon.domain.source.model.toSeries
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.source.ProgressSync
import com.allanabiud.himon.source.model.HomeItem
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.source.model.Shelf
import com.allanabiud.himon.source.model.SourceHome
import com.allanabiud.himon.source.model.SourceIssue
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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class SourceHomeViewModel(
    @Assisted private val sourceId: Long,
    private val sourceManager: SourceManager,
    private val networkToLocalSeries: NetworkToLocalSeries,
    private val syncReadingProgress: SyncReadingProgress,
    private val updateSeriesFromRemote: UpdateSeriesFromRemote,
    private val getIssue: GetIssue,
    getUnfinishedIssues: GetUnfinishedIssues,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow(State())

    private val eventChannel = Channel<Event>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            if (sourceManager.getOrStub(sourceId) is ProgressSync) return@launch
            getUnfinishedIssues.subscribe().collect { issues ->
                state.update { it.copy(history = issues.filter { issue -> issue.series.source == sourceId }) }
            }
        }
    }

    /** Keeps showing what is there until the new content has loaded. */
    fun load(isManual: Boolean = false) {
        if (loadJob?.isActive == true) return
        state.update { it.copy(isRefreshing = isManual, error = null) }
        loadJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val source = sourceManager.getOrStub(sourceId)
                // The source would still have the page from before what was just read
                if (source is ProgressSync) withTimeoutOrNull(MAX_PUSH_TIME) { syncReadingProgress.push() }
                val home = source.getHome().toHome()
                state.update { it.copy(home = home, isRefreshing = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to load the home page of source $sourceId" }
                state.update { it.copy(error = e, isRefreshing = false) }
            }
        }
    }

    private suspend fun SourceHome.toHome(): Home {
        val items = reading?.items.orEmpty() + recentlyAdded?.items.orEmpty()
        val series = networkToLocalSeries(items.map { it.series.toSeries(sourceId) }.distinctBy { it.url })
            .associateBy { it.url }
        fun List<HomeItem>.toItems() = mapNotNull { item ->
            series[item.series.key]?.let { Item(it, item.issue?.toIssue(it, item.pageIndex)) }
        }
        return Home(
            everything = everything,
            readingListing = reading?.listing,
            reading = reading?.items.orEmpty().toItems()
                .mapNotNull { (series, issue) -> issue?.let { UnfinishedIssue(series, it) } },
            recentListing = recentlyAdded?.listing,
            recentlyAdded = recentlyAdded?.items.orEmpty().toItems(),
            libraries = libraries,
            favorites = favorites?.takeIf { it.count > 0 },
            lists = lists?.takeIf { it.count > 0 },
        )
    }

    private fun SourceIssue.toIssue(series: Series, pageIndex: Int): Issue =
        toIssue().copy(seriesId = series.id, lastPageRead = pageIndex)

    /** Its series may never have been opened, so the issue isn't always in Himon yet. */
    fun open(unfinished: UnfinishedIssue) {
        val (series, issue) = unfinished
        if (state.value.openingUrl != null) return
        state.update { it.copy(openingUrl = issue.url) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (getIssue.await(issue.url, series.id) != null) {
                    syncReadingProgress.pull(series)
                } else {
                    updateSeriesFromRemote(series, fetchDetails = true, fetchIssues = true).getOrThrow()
                }
                val known = getIssue.await(issue.url, series.id)
                eventChannel.send(if (known != null) Event.OpenIssue(known) else Event.OpenSeries(series))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.send(Event.Failed(e))
            } finally {
                state.update { it.copy(openingUrl = null) }
            }
        }
    }

    /** @property issue what is new in the series, if known. */
    data class Item(val series: Series, val issue: Issue?)

    @Immutable
    class Home(
        val everything: Shelf,
        val readingListing: Listing?,
        val reading: List<UnfinishedIssue>,
        val recentListing: Listing?,
        val recentlyAdded: List<Item>,
        val libraries: List<Shelf>,
        val favorites: Shelf?,
        val lists: Shelf?,
    )

    /**
     * @property history the unfinished issues of a source that doesn't keep the progress itself.
     * @property openingUrl of the issue that is about to open.
     */
    @Immutable
    data class State(
        val home: Home? = null,
        val history: List<UnfinishedIssue> = emptyList(),
        val error: Exception? = null,
        val isRefreshing: Boolean = false,
        val openingUrl: String? = null,
    )

    sealed interface Event {
        data class OpenIssue(val issue: Issue) : Event
        data class OpenSeries(val series: Series) : Event
        data class Failed(val error: Exception) : Event
    }

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(sourceId: Long): SourceHomeViewModel
    }

    private companion object {
        val MAX_PUSH_TIME = 5.seconds
    }
}
