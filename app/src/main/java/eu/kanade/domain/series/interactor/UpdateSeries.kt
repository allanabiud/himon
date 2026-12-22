package eu.kanade.domain.series.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.series.model.SeriesUpdate
import tachiyomi.domain.series.repository.SeriesRepository
import kotlin.time.Clock

@Inject
class UpdateSeries(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(seriesUpdate: SeriesUpdate): Boolean {
        return seriesRepository.update(seriesUpdate)
    }

    suspend fun awaitAll(seriesUpdates: List<SeriesUpdate>): Boolean {
        return seriesRepository.updateAll(seriesUpdates)
    }

    suspend fun awaitUpdateLastUpdate(seriesId: Long): Boolean {
        return seriesRepository.update(
            SeriesUpdate(seriesId) {
                lastUpdate = Clock.System.now()
            },
        )
    }

    suspend fun awaitUpdateCoverLastModified(seriesId: Long): Boolean {
        return seriesRepository.update(
            SeriesUpdate(seriesId) {
                coverLastModified = Clock.System.now()
            },
        )
    }

    suspend fun awaitUpdateFavorite(seriesId: Long, favorite: Boolean): Boolean {
        val update = when (favorite) {
            true -> SeriesUpdate(seriesId) { favoriteAt = Clock.System.now() }
            false -> SeriesUpdate(seriesId) { favoriteAt = null }
        }
        return seriesRepository.update(update)
    }
}
