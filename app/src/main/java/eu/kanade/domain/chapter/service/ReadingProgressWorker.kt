package eu.kanade.domain.chapter.service

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.domain.chapter.interactor.SyncReadingProgress
import eu.kanade.tachiyomi.util.system.workManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mihon.app.di.AppGraph
import mihon.core.metro.metroGraph
import java.util.concurrent.TimeUnit

/**
 * Sends the queued reading progress, trying again until the source can be reached.
 */
class ReadingProgressWorker(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var syncReadingProgress: SyncReadingProgress

    override suspend fun doWork(): Result {
        graph.inject(this)

        val sentAll = withContext(Dispatchers.IO) { syncReadingProgress.push() }
        return if (sentAll) Result.success() else Result.retry()
    }

    companion object {
        private const val TAG = "ReadingProgress"

        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<ReadingProgressWorker>()
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                // Progress changes on every page, so wait for the reader to settle
                .setInitialDelay(5, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .addTag(TAG)
                .build()

            context.workManager.enqueueUniqueWork(TAG, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
