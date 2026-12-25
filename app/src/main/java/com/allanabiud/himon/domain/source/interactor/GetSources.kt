package com.allanabiud.himon.domain.source.interactor

import com.allanabiud.himon.data.source.Servers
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
class GetSources(
    private val repository: SourceRepository,
    private val preferences: SourcePreferences,
    private val localSources: LocalSources,
    private val servers: Servers,
) {

    fun subscribe(): Flow<List<Source>> {
        return combine(
            preferences.pinnedSources.changes(),
            repository.getSources(),
        ) { pinnedSourceIds, sources ->
            sources
                .map {
                    it.copy(
                        isPinned = it.id.toString() in pinnedSourceIds,
                        location = if (it.isLocal()) {
                            localSources.get(
                                it.id,
                            )?.path
                        } else {
                            servers.get(it.id)?.displayAddress
                        },
                    )
                }
                .sortedWith(
                    compareByDescending<Source> { it.isPinned }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.location.orEmpty() },
                )
        }
            .distinctUntilChanged()
    }
}
