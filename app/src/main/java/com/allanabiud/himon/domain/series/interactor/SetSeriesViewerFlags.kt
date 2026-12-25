package com.allanabiud.himon.domain.series.interactor

import com.allanabiud.himon.domain.series.model.SeriesUpdate
import com.allanabiud.himon.domain.series.repository.SeriesRepository
import com.allanabiud.himon.ui.reader.setting.ReaderOrientation
import com.allanabiud.himon.ui.reader.setting.ReadingMode
import dev.zacsweers.metro.Inject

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
