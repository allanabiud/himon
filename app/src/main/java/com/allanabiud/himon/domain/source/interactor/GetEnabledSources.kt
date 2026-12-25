package com.allanabiud.himon.domain.source.interactor

import com.allanabiud.himon.domain.source.model.LocalSourceIcon
import com.allanabiud.himon.domain.source.model.Source
import com.allanabiud.himon.domain.source.repository.SourceRepository
import com.allanabiud.himon.domain.source.service.SourcePreferences
import com.allanabiud.himon.local.LocalSources
import com.allanabiud.himon.local.isLocal
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

@Inject
class GetEnabledSources(
    private val repository: SourceRepository,
    private val preferences: SourcePreferences,
    private val localSources: LocalSources,
) {

    fun subscribe(): Flow<List<Source>> {
        return combine(
            preferences.pinnedSources.changes(),
            preferences.enabledLanguages.changes(),
            preferences.disabledSources.changes(),
            repository.getSources(),
        ) { pinnedSourceIds, enabledLanguages, disabledSources, sources ->
            sources
                .filter { it.lang in enabledLanguages || it.isLocal() }
                .filterNot { it.id.toString() in disabledSources }
                .map {
                    val local = if (it.isLocal()) localSources.get(it.id) else null
                    it.copy(
                        isPinned = it.id.toString() in pinnedSourceIds,
                        path = local?.path,
                        localIcon = local?.icon ?: LocalSourceIcon.FOLDER,
                    )
                }
                .sortedWith(
                    compareByDescending<Source> { it.isPinned }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.path.orEmpty() },
                )
        }
            .distinctUntilChanged()
    }
}
