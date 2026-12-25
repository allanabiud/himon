package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.model.SeriesUpdate
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject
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
