package com.allanabiud.himon.ui.browse.source

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.source.interactor.GetEnabledSources
import com.allanabiud.himon.domain.source.interactor.ToggleSource
import com.allanabiud.himon.domain.source.interactor.ToggleSourcePin
import com.allanabiud.himon.domain.source.model.LocalSourceIcon
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.local.LocalSources
import com.allanabiud.himon.local.isLocal
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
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
import logcat.LogPriority
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SourcesViewModel(
    private val getEnabledSources: GetEnabledSources,
    private val toggleSource: ToggleSource,
    private val toggleSourcePin: ToggleSourcePin,
    private val localSources: LocalSources,
) : ViewModel() {

    private val _events = Channel<Event>(Int.MAX_VALUE)
    val events = _events.receiveAsFlow()

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val enabledSources = getEnabledSources.subscribe()
        .catch {
            logcat(LogPriority.ERROR, it)
            _events.send(Event.FailedFetchingSources)
        }

    val state: StateFlow<State> = combine(
        enabledSources,
        dialog,
    ) { items, dialog ->
        State(dialog = dialog, isLoading = false, items = items)
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    fun toggleSource(source: Source) {
        toggleSource.await(source)
    }

    fun togglePin(source: Source) {
        toggleSourcePin.await(source)
    }

    fun edit(source: Source, name: String, icon: LocalSourceIcon) {
        localSources.edit(source.id, name, icon)
    }

    fun showSourceDialog(source: Source) {
        dialog.update { Dialog(source) }
    }

    fun closeDialog() {
        dialog.update { null }
    }

    sealed interface Event {
        data object FailedFetchingSources : Event
    }

    data class Dialog(val source: Source)

    @Immutable
    data class State(
        val dialog: Dialog? = null,
        val isLoading: Boolean = true,
        val items: List<Source> = listOf(),
    ) {
        val isEmpty = items.isEmpty()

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
