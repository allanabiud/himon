package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.model.SeriesUpdate
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class UpdateSeriesNotes(
    private val seriesRepository: SeriesRepository,
) {

    suspend operator fun invoke(seriesId: Long, notes: String): Boolean {
        return seriesRepository.update(
            SeriesUpdate(seriesId) {
                this.notes = notes
            },
        )
    }
}
