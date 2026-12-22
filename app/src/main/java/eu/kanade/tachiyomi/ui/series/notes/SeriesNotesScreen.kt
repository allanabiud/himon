package eu.kanade.tachiyomi.ui.series.notes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.presentation.series.SeriesNotesScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mihon.core.metro.AppCoroutineScope
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.SeriesNotesRoute
import mihon.core.navigation.SeriesRoute
import tachiyomi.domain.series.interactor.GetSeries
import tachiyomi.domain.series.interactor.UpdateSeriesNotes
import tachiyomi.domain.series.model.Series
import tachiyomi.presentation.core.screens.LoadingScreen

@Composable
fun SeriesNotesScreen(seriesId: Long) {
    val navigator = LocalNavigator.current

    val viewModel = assistedMetroViewModel<SeriesNotesViewModel, SeriesNotesViewModel.Factory> {
        create(seriesId = seriesId)
    }
    val seriesMissing = viewModel.seriesMissing.collectAsState().value
    LaunchedEffect(seriesMissing) {
        // The series screen below can't load a missing series either
        if (seriesMissing) {
            navigator.popTo { it != SeriesNotesRoute(seriesId) && (it as? SeriesRoute)?.seriesId != seriesId }
        }
    }

    val state = viewModel.state.collectAsState().value
    if (state == null) {
        LoadingScreen()
        return
    }

    SeriesNotesScreen(
        state = state,
        navigateUp = navigator::pop,
        onUpdate = viewModel::updateNotes,
    )
}

@AssistedInject
class SeriesNotesViewModel(
    @Assisted private val seriesId: Long,
    @AppCoroutineScope private val appScope: CoroutineScope,
    private val getSeries: GetSeries,
    private val updateSeriesNotes: UpdateSeriesNotes,
) : ViewModel() {

    val state: StateFlow<State?>
        field = MutableStateFlow<State?>(null)

    val seriesMissing: StateFlow<Boolean>
        field = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            val series = getSeries.await(seriesId) ?: run {
                seriesMissing.value = true
                return@launch
            }
            state.value = State(series, series.notes)
        }
    }

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(seriesId: Long): SeriesNotesViewModel
    }

    fun updateNotes(content: String) {
        if (content == state.value?.notes) return

        state.update {
            it?.copy(notes = content)
        }

        // On Main so the debounced saves and the one on leaving are written in order
        appScope.launch(Dispatchers.Main.immediate) {
            updateSeriesNotes(seriesId, content)
        }
    }

    @Immutable
    data class State(
        val series: Series,
        val notes: String,
    )
}
