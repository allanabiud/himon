package app.himon.domain.series.interactor

import app.himon.domain.series.model.SeriesUpdate
import app.himon.domain.series.repository.SeriesRepository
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
