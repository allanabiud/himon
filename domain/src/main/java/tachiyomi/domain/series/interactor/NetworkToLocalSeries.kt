package tachiyomi.domain.series.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.series.model.Series
import tachiyomi.domain.series.repository.SeriesRepository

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
