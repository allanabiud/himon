package com.allanabiud.himon.ui.browse.source

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.data.source.Servers
import com.allanabiud.himon.domain.source.interactor.GetSources
import com.allanabiud.himon.domain.source.interactor.ToggleSourcePin
import com.allanabiud.himon.domain.source.model.Server
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.local.LocalSources
import com.allanabiud.himon.local.isLocal
import com.allanabiud.himon.source.LibraryScan
import com.allanabiud.himon.source.SourceSymbol
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SourcesViewModel(
    getSources: GetSources,
    private val toggleSourcePin: ToggleSourcePin,
    private val sourceManager: SourceManager,
    private val localSources: LocalSources,
    private val servers: Servers,
) : ViewModel() {

    private val _events = Channel<Event>(Int.MAX_VALUE)
    val events = _events.receiveAsFlow()

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val sources = getSources.subscribe()
        .catch {
            logcat(LogPriority.ERROR, it)
            _events.send(Event.FailedFetchingSources)
        }

    val state: StateFlow<State> = combine(
        sources,
        dialog,
    ) { items, dialog ->
        State(dialog = dialog, isLoading = false, items = items)
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    fun togglePin(source: Source) {
        toggleSourcePin.await(source)
    }

    fun editFolder(source: Source, name: String, symbol: SourceSymbol) {
        localSources.edit(source.id, name, symbol)
    }

    fun addFolder(uri: String) {
        localSources.add(uri)
    }

    fun getServer(source: Source): Server? = servers.get(source.id)

    fun remove(source: Source) {
        if (source.isLocal()) localSources.remove(source.id) else servers.remove(source.id)
    }

    fun scan(source: Source) {
        viewModelScope.launch {
            val scanner = sourceManager.get(source.id) as? LibraryScan ?: return@launch
            _events.send(Event.Scanning)
            val event = try {
                withContext(Dispatchers.IO) { scanner.scanLibrary() }
                Event.Scanned
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Event.Failed(e)
            }
            _events.send(event)
        }
    }

    fun openAddSheet() {
        dialog.update { Dialog.Add }
    }

    fun showSourceDialog(source: Source) {
        viewModelScope.launch {
            val canScan = sourceManager.get(source.id) is LibraryScan
            dialog.update { Dialog.Options(source, canScan) }
        }
    }

    fun closeDialog() {
        dialog.update { null }
    }

    sealed interface Event {
        data object FailedFetchingSources : Event
        data object Scanning : Event
        data object Scanned : Event
        data class Failed(val error: Exception) : Event
    }

    sealed interface Dialog {
        data object Add : Dialog
        data class Options(val source: Source, val canScan: Boolean) : Dialog
    }

    @Immutable
    data class State(
        val dialog: Dialog? = null,
        val isLoading: Boolean = true,
        val items: List<Source> = listOf(),
    ) {
        val hasServers = items.any { !it.isLocal() }

        val sections: List<Pair<Section, List<Source>>> = items
            .groupBy {
                when {
                    it.isPinned -> Section.PINNED
                    it.isLocal() -> Section.LOCAL
                    else -> Section.REMOTE
                }
            }
            .toList()
            .sortedBy { (section) -> section }
    }

    enum class Section(val titleRes: StringResource) {
        PINNED(MR.strings.pinned_sources),
        LOCAL(MR.strings.local_sources),
        REMOTE(MR.strings.remote_sources),
    }
}
