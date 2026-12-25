package com.allanabiud.himon.ui.browse.source.browse

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.series.interactor.GetSeries
import com.allanabiud.himon.domain.series.interactor.NetworkToLocalSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.model.toSeries
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.source.FolderBrowsing
import com.allanabiud.himon.source.model.Listing
import com.allanabiud.himon.source.model.Shelf
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import logcat.LogPriority
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class SourceFolderViewModel(
    @Assisted private val sourceId: Long,
    @Assisted private val listing: Listing,
    private val sourceManager: SourceManager,
    private val networkToLocalSeries: NetworkToLocalSeries,
    private val getSeries: GetSeries,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(State.Loading)

    init {
        load()
    }

    fun load() {
        state.value = State.Loading
        viewModelScope.launch(Dispatchers.IO) {
            state.value = try {
                val content = (sourceManager.getOrStub(sourceId) as FolderBrowsing).getFolder(listing)
                val series = networkToLocalSeries(content.series.map { it.toSeries(sourceId) })
                State.Ready(content.folders, series.map(::observe))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to load a folder of source $sourceId" }
                State.Failed(e)
            }
        }
    }

    private fun observe(series: Series): StateFlow<Series> = getSeries.subscribe(series.url, series.source)
        .map { it ?: series }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), series)

    sealed interface State {
        data object Loading : State

        data class Failed(val error: Exception) : State

        @Immutable
        data class Ready(val folders: List<Shelf>, val series: List<StateFlow<Series>>) : State
    }

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(sourceId: Long, listing: Listing): SourceFolderViewModel
    }
}
