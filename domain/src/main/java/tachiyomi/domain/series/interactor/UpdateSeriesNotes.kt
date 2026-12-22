package tachiyomi.domain.series.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.series.model.SeriesUpdate
import tachiyomi.domain.series.repository.SeriesRepository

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
