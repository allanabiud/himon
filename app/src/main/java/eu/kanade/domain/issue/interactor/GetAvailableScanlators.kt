package eu.kanade.domain.issue.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tachiyomi.domain.issue.repository.IssueRepository

@Inject
class GetAvailableScanlators(
    private val repository: IssueRepository,
) {

    private fun List<String>.cleanupAvailableScanlators(): Set<String> {
        return mapNotNull { it.ifBlank { null } }.toSet()
    }

    suspend fun await(seriesId: Long): Set<String> {
        return repository.getScanlatorsBySeriesId(seriesId)
            .cleanupAvailableScanlators()
    }

    fun subscribe(seriesId: Long): Flow<Set<String>> {
        return repository.getScanlatorsBySeriesIdAsFlow(seriesId)
            .map { it.cleanupAvailableScanlators() }
    }
}
