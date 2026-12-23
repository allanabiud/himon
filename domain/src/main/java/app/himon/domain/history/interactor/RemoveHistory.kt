package app.himon.domain.history.interactor

import app.himon.domain.history.model.HistoryWithRelations
import app.himon.domain.history.repository.HistoryRepository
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
