package com.allanabiud.himon.data.library

import android.content.Context
import android.content.pm.ServiceInfo
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.allanabiud.himon.core.common.Constants
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.preference.getAndSet
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.metroGraph
import com.allanabiud.himon.data.download.DownloadManager
import com.allanabiud.himon.data.notification.Notifications
import com.allanabiud.himon.di.AppGraph
import com.allanabiud.himon.di.appGraph
import com.allanabiud.himon.domain.category.model.Category
import com.allanabiud.himon.domain.issue.interactor.FilterIssuesForDownload
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.model.NoIssuesException
import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.library.service.LibraryPreferences
import com.allanabiud.himon.domain.library.service.LibraryPreferences.Companion.DEVICE_CHARGING
import com.allanabiud.himon.domain.library.service.LibraryPreferences.Companion.DEVICE_NETWORK_NOT_METERED
import com.allanabiud.himon.domain.library.service.LibraryPreferences.Companion.DEVICE_ONLY_ON_WIFI
import com.allanabiud.himon.domain.library.service.LibraryPreferences.Companion.SERIES_HAS_UNREAD
import com.allanabiud.himon.domain.library.service.LibraryPreferences.Companion.SERIES_NON_COMPLETED
import com.allanabiud.himon.domain.library.service.LibraryPreferences.Companion.SERIES_NON_READ
import com.allanabiud.himon.domain.series.interactor.GetLibrarySeries
import com.allanabiud.himon.domain.series.interactor.GetSeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.series.model.SeriesStatus
import com.allanabiud.himon.domain.source.interactor.UpdateSeriesFromRemote
import com.allanabiud.himon.domain.source.model.SourceNotInstalledException
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.util.storage.getUriCompat
import com.allanabiud.himon.util.system.createFileInCacheDir
import com.allanabiud.himon.util.system.isConnectedToWifi
import com.allanabiud.himon.util.system.isRunning
import com.allanabiud.himon.util.system.setForegroundSafely
import com.allanabiud.himon.util.system.workManager
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import logcat.LogPriority
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import kotlin.time.Clock

@OptIn(ExperimentalAtomicApi::class)
class LibraryUpdateWorker(private val context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var sourceManager: SourceManager

    @Inject private lateinit var libraryPreferences: LibraryPreferences

    @Inject private lateinit var downloadManager: DownloadManager

    @Inject private lateinit var getLibrarySeries: GetLibrarySeries

    @Inject private lateinit var getSeries: GetSeries

    @Inject private lateinit var filterIssuesForDownload: FilterIssuesForDownload

    @Inject private lateinit var updateSeriesFromRemote: UpdateSeriesFromRemote

    @Inject private lateinit var notifier: LibraryUpdateNotifier

    private var seriesToUpdate: List<LibrarySeries> = mutableListOf()

    override suspend fun doWork(): Result {
        graph.inject(this)

        if (tags.contains(WORK_NAME_AUTO)) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                val restrictions = libraryPreferences.autoUpdateDeviceRestrictions.get()
                if ((DEVICE_ONLY_ON_WIFI in restrictions) && !context.isConnectedToWifi()) {
                    return Result.retry()
                }
            }

            // Find a running manual worker. If exists, try again later
            if (context.workManager.isRunning(WORK_NAME_MANUAL)) {
                return Result.retry()
            }
        }

        setForegroundSafely()

        libraryPreferences.lastUpdatedTimestamp.set(Clock.System.now().toEpochMilliseconds())

        val categoryId = inputData.getLong(KEY_CATEGORY, -1L)
        addSeriesToQueue(categoryId)

        return withContext(Dispatchers.IO) {
            try {
                updateIssueList()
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
     *
     * @param categoryId the ID of the category to update, or -1 if no category specified.
     */
    private suspend fun addSeriesToQueue(categoryId: Long) {
        val librarySeries = getLibrarySeries.await()

        val listToUpdate = if (categoryId != -1L) {
            librarySeries.filter { categoryId in it.categories }
        } else {
            val includedCategories = libraryPreferences.updateCategories.get().map { it.toLong() }
            val excludedCategories = libraryPreferences.updateCategoriesExclude.get().map { it.toLong() }

            librarySeries.filter {
                val included = includedCategories.isEmpty() || it.categories.intersect(includedCategories).isNotEmpty()
                val excluded = it.categories.intersect(excludedCategories).isNotEmpty()
                included && !excluded
            }
        }

        val restrictions = libraryPreferences.autoUpdateSeriesRestrictions.get()
        val skippedUpdates = mutableListOf<Pair<Series, String?>>()

        seriesToUpdate = listToUpdate
            .filter {
                when {
                    SERIES_NON_COMPLETED in restrictions && it.series.status == SeriesStatus.COMPLETED -> {
                        skippedUpdates.add(it.series to context.stringResource(MR.strings.skipped_reason_completed))
                        false
                    }

                    SERIES_HAS_UNREAD in restrictions && it.unreadCount != 0L -> {
                        skippedUpdates.add(it.series to context.stringResource(MR.strings.skipped_reason_not_caught_up))
                        false
                    }

                    SERIES_NON_READ in restrictions && it.totalIssues > 0L && !it.hasStarted -> {
                        skippedUpdates.add(it.series to context.stringResource(MR.strings.skipped_reason_not_started))
                        false
                    }

                    else -> true
                }
            }
            .sortedBy { it.series.title }

        notifier.showQueueSizeWarningNotificationIfNeeded(seriesToUpdate)

        if (skippedUpdates.isNotEmpty()) {
            // TODO: surface skipped reasons to user?
            logcat {
                skippedUpdates
                    .groupBy { it.second }
                    .map { (reason, entries) -> "$reason: [${entries.map { it.first.title }.sorted().joinToString()}]" }
                    .joinToString()
            }
        }
    }

    /**
     * Method that updates series in [seriesToUpdate]. It's called in a background thread, so it's safe
     * to do heavy operations or network calls here.
     * For each series it calls [updateSeries] and updates the notification showing the current
     * progress.
     *
     * @return an observable delivering the progress of each update.
     */
    private suspend fun updateIssueList() {
        val semaphore = Semaphore(5)
        val progressCount = AtomicInt(0)
        val currentlyUpdatingSeries = CopyOnWriteArrayList<Series>()
        val newUpdates = CopyOnWriteArrayList<Pair<Series, Array<Issue>>>()
        val failedUpdates = CopyOnWriteArrayList<Pair<Series, String?>>()
        val hasDownloads = AtomicBoolean(false)

        coroutineScope {
            seriesToUpdate.groupBy { it.series.source }.values
                .sortedByDescending { it.size }
                .map { seriesInSource ->
                    async {
                        semaphore.withPermit {
                            seriesInSource.forEach { librarySeries ->
                                val series = librarySeries.series
                                ensureActive()

                                // Don't continue to update if series is not in library
                                if (getSeries.await(series.id)?.favorite != true) {
                                    return@forEach
                                }

                                withUpdateNotification(
                                    currentlyUpdatingSeries,
                                    progressCount,
                                    series,
                                ) {
                                    try {
                                        val newIssues = updateSeries(series)
                                            .sortedByDescending { it.sourceOrder }

                                        if (newIssues.isNotEmpty()) {
                                            val issuesToDownload = filterIssuesForDownload.await(series, newIssues)

                                            if (issuesToDownload.isNotEmpty()) {
                                                downloadIssues(series, issuesToDownload)
                                                hasDownloads.store(true)
                                            }

                                            // Sources update concurrently, and getAndSet is a separate read and write
                                            synchronized(libraryPreferences.newUpdatesCount) {
                                                libraryPreferences.newUpdatesCount.getAndSet { it + newIssues.size }
                                            }

                                            // Convert to the series that contains new issues
                                            newUpdates.add(series to newIssues.toTypedArray())
                                        }
                                    } catch (e: Throwable) {
                                        val errorMessage = when (e) {
                                            is NoIssuesException -> context.stringResource(
                                                MR.strings.no_issues_error,
                                            )
                                            // failedUpdates will already have the source, don't need to copy it into the message
                                            is SourceNotInstalledException -> context.stringResource(
                                                MR.strings.loader_not_implemented_error,
                                            )
                                            else -> e.message
                                        }
                                        failedUpdates.add(series to errorMessage)
                                    }
                                }
                            }
                        }
                    }
                }
                .awaitAll()
        }

        notifier.cancelProgressNotification()

        if (newUpdates.isNotEmpty()) {
            notifier.showUpdateNotifications(newUpdates)
            if (hasDownloads.load()) {
                downloadManager.startDownloads()
            }
        }

        if (failedUpdates.isNotEmpty()) {
            val errorFile = writeErrorFile(failedUpdates)
            notifier.showUpdateErrorNotification(
                failedUpdates.size,
                errorFile.getUriCompat(context),
            )
        }
    }

    private suspend fun downloadIssues(series: Series, issues: List<Issue>) {
        // We don't want to start downloading while the library is updating, because websites
        // may don't like it and they could ban the user.
        downloadManager.downloadIssues(series, issues, false)
    }

    /**
     * Updates the issues for the given series and adds them to the database.
     *
     * @param series the series to update.
     * @return a pair of the inserted and removed issues.
     */
    private suspend fun updateSeries(series: Series): List<Issue> {
        val source = sourceManager.getOrStub(series.source)

        val update = updateSeriesFromRemote(
            source = source,
            series = series,
            fetchDetails = libraryPreferences.autoUpdateMetadata.get(),
            fetchIssues = true,
        )
            .getOrThrow()

        return if (update.series.favorite) update.newIssues else emptyList()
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
        completed.incrementAndFetch()
        notifier.showProgressNotification(
            updatingSeries,
            completed.load(),
            seriesToUpdate.size,
        )
    }

    /**
     * Writes basic file of update errors to cache dir.
     */
    private suspend fun writeErrorFile(errors: List<Pair<Series, String?>>): File {
        try {
            if (errors.isNotEmpty()) {
                val file = context.createFileInCacheDir("himon_update_errors.txt")
                file.bufferedWriter().use { out ->
                    out.write(context.stringResource(MR.strings.library_errors_help, Constants.URL_HELP) + "\n\n")
                    // Error file format:
                    // ! Error
                    //   # Source
                    //     - Series
                    errors.groupBy({ it.second }, { it.first }).forEach { (error, seriesList) ->
                        out.write("\n! ${error}\n")
                        seriesList.groupBy { it.source }.forEach { (srcId, seriesList) ->
                            val source = sourceManager.getOrStub(srcId)
                            out.write("  # $source\n")
                            seriesList.forEach { series ->
                                out.write("    - ${series.title}\n")
                            }
                        }
                    }
                }
                return file
            }
        } catch (_: Exception) {}
        return File("")
    }

    companion object {
        private const val TAG = "LibraryUpdate"
        private const val WORK_NAME_AUTO = "LibraryUpdate-auto"
        private const val WORK_NAME_MANUAL = "LibraryUpdate-manual"

        private const val SERIES_PER_SOURCE_QUEUE_WARNING_THRESHOLD = 60

        /**
         * Key for category to update.
         */
        private const val KEY_CATEGORY = "category"

        fun setupTask(
            context: Context,
            prefInterval: Int? = null,
        ) {
            val preferences = context.appGraph.libraryPreferences
            val interval = prefInterval ?: preferences.autoUpdateInterval.get()
            if (interval > 0) {
                val restrictions = preferences.autoUpdateDeviceRestrictions.get()
                val networkType = if (DEVICE_NETWORK_NOT_METERED in restrictions) {
                    NetworkType.UNMETERED
                } else {
                    NetworkType.CONNECTED
                }
                val networkRequest = NetworkRequest.Builder().apply {
                    removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                    if (DEVICE_ONLY_ON_WIFI in restrictions) {
                        addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    }
                    if (DEVICE_NETWORK_NOT_METERED in restrictions) {
                        addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                    }
                }
                    .build()
                val constraints = Constraints.Builder()
                    // 'networkRequest' only applies to Android 9+, otherwise 'networkType' is used
                    .setRequiredNetworkRequest(networkRequest, networkType)
                    .setRequiresCharging(DEVICE_CHARGING in restrictions)
                    .setRequiresBatteryNotLow(true)
                    .build()

                val request = PeriodicWorkRequestBuilder<LibraryUpdateWorker>(
                    interval.toLong(),
                    TimeUnit.HOURS,
                    10,
                    TimeUnit.MINUTES,
                )
                    .addTag(TAG)
                    .addTag(WORK_NAME_AUTO)
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.MINUTES)
                    .build()

                context.workManager.enqueueUniquePeriodicWork(
                    WORK_NAME_AUTO,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request,
                )
            } else {
                context.workManager.cancelUniqueWork(WORK_NAME_AUTO)
            }
        }

        suspend fun startNow(
            workManager: WorkManager,
            category: Category? = null,
        ): Boolean {
            if (workManager.isRunning(TAG)) {
                // Already running either as a scheduled or manual job
                return false
            }

            val inputData = workDataOf(
                KEY_CATEGORY to category?.id,
            )
            val request = OneTimeWorkRequestBuilder<LibraryUpdateWorker>()
                .addTag(TAG)
                .addTag(WORK_NAME_MANUAL)
                .setInputData(inputData)
                .build()
            workManager.enqueueUniqueWork(WORK_NAME_MANUAL, ExistingWorkPolicy.KEEP, request)

            return true
        }

        suspend fun stop(context: Context) {
            val workManager = context.workManager
            val workQuery = WorkQuery.Builder.fromTags(listOf(TAG))
                .addStates(listOf(WorkInfo.State.RUNNING))
                .build()
            workManager.getWorkInfosFlow(workQuery).first()
                // Should only return one work but just in case
                .forEach {
                    workManager.cancelWorkById(it.id)

                    // Re-enqueue cancelled scheduled work
                    if (it.tags.contains(WORK_NAME_AUTO)) {
                        setupTask(context)
                    }
                }
        }
    }
}
