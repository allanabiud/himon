package com.allanabiud.himon.domain.history.interactor

import com.allanabiud.himon.domain.history.model.HistoryUpdate
import com.allanabiud.himon.domain.history.repository.HistoryRepository
import dev.zacsweers.metro.Inject

@Inject
class UpsertHistory(
    private val historyRepository: HistoryRepository,
) {

    suspend fun await(historyUpdate: HistoryUpdate) {
        historyRepository.upsertHistory(historyUpdate)
    }
}
