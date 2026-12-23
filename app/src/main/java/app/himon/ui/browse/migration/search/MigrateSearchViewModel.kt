package app.himon.ui.browse.migration.search

import androidx.lifecycle.viewModelScope
import app.himon.domain.series.interactor.GetSeries
import app.himon.domain.series.interactor.NetworkToLocalSeries
import app.himon.domain.source.service.SourceManager
import app.himon.domain.source.service.SourcePreferences
import app.himon.extension.ExtensionManager
import app.himon.source.Source
import app.himon.ui.browse.source.globalsearch.SearchItemResult
import app.himon.ui.browse.source.globalsearch.SearchViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.launch

@AssistedInject
class MigrateSearchViewModel(
    @Assisted val seriesId: Long,
    sourcePreferences: SourcePreferences,
    extensionManager: ExtensionManager,
    networkToLocalSeries: NetworkToLocalSeries,
    getSeries: GetSeries,
    preferences: SourcePreferences,
    private val sourceManager: SourceManager,
) : SearchViewModel(
    sourcePreferences = sourcePreferences,
    sourceManager = sourceManager,
    extensionManager = extensionManager,
    networkToLocalSeries = networkToLocalSeries,
    getSeries = getSeries,
    preferences = preferences,
) {
    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(seriesId: Long): MigrateSearchViewModel
    }

    private val migrationSources by lazy { sourcePreferences.migrationSources.get() }

    override val sortComparator = { map: Map<Source, SearchItemResult> ->
        compareBy<Source>(
            { (map[it] as? SearchItemResult.Success)?.isEmpty ?: true },
            { migrationSources.indexOf(it.id) },
        )
    }

    init {
        viewModelScope.launch {
            val series = getSeries.await(seriesId)!!
            updateState {
                it.copy(
                    from = series,
                    searchQuery = series.title,
                )
            }
            search()
        }
    }

    override suspend fun getEnabledSources(): List<Source> {
        return migrationSources.mapNotNull { sourceManager.get(it) }
    }
}
