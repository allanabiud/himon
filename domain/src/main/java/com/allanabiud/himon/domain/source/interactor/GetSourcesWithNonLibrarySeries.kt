package com.allanabiud.himon.domain.source.interactor

import com.allanabiud.himon.domain.source.model.SourceWithCount
import com.allanabiud.himon.domain.source.repository.SourceRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
class GetSourcesWithNonLibrarySeries(
    private val repository: SourceRepository,
) {

    fun subscribe(): Flow<List<SourceWithCount>> {
        return repository.getSourcesWithNonLibrarySeries()
    }
}
