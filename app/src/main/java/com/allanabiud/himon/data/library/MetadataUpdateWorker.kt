package com.allanabiud.himon.data.library

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.metroGraph
import com.allanabiud.himon.data.notification.Notifications
import com.allanabiud.himon.di.AppGraph
import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.series.interactor.GetLibrarySeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.interactor.UpdateSeriesFromRemote
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.util.system.isRunning
import com.allanabiud.himon.util.system.setForegroundSafely
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import logcat.LogPriority
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.fetchAndIncrement

@OptIn(ExperimentalAtomicApi::class)
class MetadataUpdateWorker(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var sourceManager: SourceManager

    @Inject private lateinit var getLibrarySeries: GetLibrarySeries

    @Inject private lateinit var updateSeriesFromRemote: UpdateSeriesFromRemote

    @Inject private lateinit var notifier: LibraryUpdateNotifier

    private var seriesToUpdate: List<LibrarySeries> = mutableListOf()

    override suspend fun doWork(): Result {
        graph.inject(this)

        setForegroundSafely()

        addSeriesToQueue()

        return withContext(Dispatchers.IO) {
            try {
                updateMetadata()
                Result.success()
            } catch (e: Exception) {
                if (e is CancellationException) {
                    // Assume success although cancelled
                    Result.success()
                } else {
                    logcat(LogPriority.ERROR, e)
                    Result.failure()
                }
            } finally {
                notifier.cancelProgressNotification()
            }
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        return ForegroundInfo(
            Notifications.ID_LIBRARY_PROGRESS,
            notifier.progressNotificationBuilder.build(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
    }

    /**
     * Adds list of series to be updated.
     */
    private suspend fun addSeriesToQueue() {
        seriesToUpdate = getLibrarySeries.await()
        notifier.showQueueSizeWarningNotificationIfNeeded(seriesToUpdate)
    }

    private suspend fun updateMetadata() {
        val semaphore = Semaphore(5)
        val progressCount = AtomicInt(0)
        val currentlyUpdatingSeries = CopyOnWriteArrayList<Series>()

        coroutineScope {
            seriesToUpdate.groupBy { it.series.source }
                .values
                .map { seriesInSource ->
                    async {
                        semaphore.withPermit {
                            seriesInSource.forEach { librarySeries ->
                                val series = librarySeries.series
                                ensureActive()

                                withUpdateNotification(
                                    currentlyUpdatingSeries,
                                    progressCount,
                                    series,
                                ) {
                                    val source = sourceManager.get(series.source) ?: return@withUpdateNotification
                                    try {
                                        updateSeriesFromRemote(
                                            source = source,
                                            series = series,
                                            fetchDetails = true,
                                        ).getOrThrow()
                                    } catch (e: Throwable) {
                                        // Ignore errors and continue
                                        logcat(LogPriority.ERROR, e)
                                    }
                                }
                            }
                        }
                    }
                }
                .awaitAll()
        }

        notifier.cancelProgressNotification()
    }

    private suspend fun withUpdateNotification(
        updatingSeries: CopyOnWriteArrayList<Series>,
        completed: AtomicInt,
        series: Series,
        block: suspend () -> Unit,
    ) = coroutineScope {
        ensureActive()

        updatingSeries.add(series)
        notifier.showProgressNotification(
            updatingSeries,
            completed.load(),
            seriesToUpdate.size,
        )

        block()

        ensureActive()

        updatingSeries.remove(series)
        completed.fetchAndIncrement()
        notifier.showProgressNotification(
            updatingSeries,
            completed.load(),
            seriesToUpdate.size,
        )
    }

    companion object {
        private const val TAG = "MetadataUpdate"
        private const val WORK_NAME_MANUAL = "MetadataUpdate"

        private const val SERIES_PER_SOURCE_QUEUE_WARNING_THRESHOLD = 60

        suspend fun startNow(workManager: WorkManager): Boolean {
            if (workManager.isRunning(TAG)) {
                // Already running either as a scheduled or manual job
                return false
            }
            val request = OneTimeWorkRequestBuilder<MetadataUpdateWorker>()
                .addTag(TAG)
                .addTag(WORK_NAME_MANUAL)
                .build()
            workManager.enqueueUniqueWork(WORK_NAME_MANUAL, ExistingWorkPolicy.KEEP, request)

            return true
        }
    }
}
