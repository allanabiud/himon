package app.himon.domain.series.interactor

import app.himon.core.common.util.system.logcat
import app.himon.domain.library.model.LibrarySeries
import app.himon.domain.series.repository.SeriesRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retry
import logcat.LogPriority
import kotlin.time.Duration.Companion.seconds

@Inject
class GetLibrarySeries(
    private val seriesRepository: SeriesRepository,
) {

    suspend fun await(): List<LibrarySeries> {
        return seriesRepository.getLibrarySeries()
    }

    fun subscribe(): Flow<List<LibrarySeries>> {
        return seriesRepository.getLibrarySeriesAsFlow()
            .retry {
                if (it is NullPointerException) {
                    delay(0.5.seconds)
                    true
                } else {
                    false
                }
            }.catch {
                this@GetLibrarySeries.logcat(LogPriority.ERROR, it)
            }
    }
}
