package com.allanabiud.himon.domain.history.interactor

import com.allanabiud.himon.domain.history.model.HistoryWithRelations
import com.allanabiud.himon.domain.history.repository.HistoryRepository
import dev.zacsweers.metro.Inject

@Inject
class RemoveHistory(
    private val repository: HistoryRepository,
) {

    suspend fun awaitAll(): Boolean {
        return repository.deleteAllHistory()
    }

    suspend fun await(history: HistoryWithRelations) {
        repository.resetHistory(history.id)
    }

    suspend fun await(seriesId: Long) {
        repository.resetHistoryBySeriesId(seriesId)
    }
}
