package app.himon.domain.series.interactor

import app.himon.domain.series.model.Series
import app.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject

@Inject
class NetworkToLocalSeries(
    private val seriesRepository: SeriesRepository,
) {

    suspend operator fun invoke(series: Series): Series {
        return invoke(listOf(series)).single()
    }

    suspend operator fun invoke(series: List<Series>): List<Series> {
        return seriesRepository.insertNetworkSeries(series)
    }
}
