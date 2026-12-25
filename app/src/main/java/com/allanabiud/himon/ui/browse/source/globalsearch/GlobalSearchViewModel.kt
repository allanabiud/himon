package com.allanabiud.himon.ui.browse.source.globalsearch

import com.allanabiud.himon.domain.series.interactor.GetSeries
import com.allanabiud.himon.domain.series.interactor.NetworkToLocalSeries
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.domain.source.service.SourcePreferences
import com.allanabiud.himon.source.Source
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey

@AssistedInject
class GlobalSearchViewModel(
    @Assisted initialQuery: String,
    sourcePreferences: SourcePreferences,
    sourceManager: SourceManager,
    networkToLocalSeries: NetworkToLocalSeries,
    getSeries: GetSeries,
    preferences: SourcePreferences,
) : SearchViewModel(
    initialState = State(searchQuery = initialQuery),
    sourcePreferences = sourcePreferences,
    sourceManager = sourceManager,
    networkToLocalSeries = networkToLocalSeries,
    getSeries = getSeries,
    preferences = preferences,
) {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(initialQuery: String): GlobalSearchViewModel
    }

    init {
        if (initialQuery.isNotBlank()) search()
    }

    override suspend fun getSearchedSources(): List<Source> {
        return super.getSearchedSources()
            .filter { state.value.sourceFilter != SourceFilter.PinnedOnly || "${it.id}" in pinnedSources }
    }
}
