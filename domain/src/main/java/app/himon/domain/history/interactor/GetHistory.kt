package app.himon.domain.history.interactor

import app.himon.domain.history.model.History
import app.himon.domain.history.model.HistoryWithRelations
import app.himon.domain.history.repository.HistoryRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

@Inject
class GetHistory(
    private val repository: HistoryRepository,
) {

    suspend fun await(seriesId: Long): List<History> {
        return repository.getHistoryBySeriesId(seriesId)
    }

    fun subscribe(query: String): Flow<List<HistoryWithRelations>> {
        return repository.getHistory(query)
    }
}
