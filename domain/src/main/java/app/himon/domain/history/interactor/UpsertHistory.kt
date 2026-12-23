package app.himon.domain.history.interactor

import app.himon.domain.history.model.HistoryUpdate
import app.himon.domain.history.repository.HistoryRepository
import dev.zacsweers.metro.Inject

@Inject
class UpsertHistory(
    private val historyRepository: HistoryRepository,
) {

    suspend fun await(historyUpdate: HistoryUpdate) {
        historyRepository.upsertHistory(historyUpdate)
    }
}
