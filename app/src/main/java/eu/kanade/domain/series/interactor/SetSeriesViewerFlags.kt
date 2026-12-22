package eu.kanade.domain.series.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import tachiyomi.domain.series.model.SeriesUpdate
import tachiyomi.domain.series.repository.SeriesRepository

@Inject
class SetSeriesViewerFlags(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun awaitSetReadingMode(id: Long, flag: Long) {
        val series = seriesRepository.getSeriesById(id)
        seriesRepository.update(
            SeriesUpdate(id) {
                viewerFlags = series.viewerFlags.setFlag(flag, ReadingMode.MASK.toLong())
            },
        )
    }

    suspend fun awaitSetOrientation(id: Long, flag: Long) {
        val series = seriesRepository.getSeriesById(id)
        seriesRepository.update(
            SeriesUpdate(id) {
                viewerFlags = series.viewerFlags.setFlag(flag, ReaderOrientation.MASK.toLong())
            },
        )
    }

    private fun Long.setFlag(flag: Long, mask: Long): Long {
        return this and mask.inv() or (flag and mask)
    }
}
