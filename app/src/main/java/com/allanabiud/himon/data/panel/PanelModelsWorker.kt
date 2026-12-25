package com.allanabiud.himon.data.panel

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.core.metro.metroGraph
import com.allanabiud.himon.data.notification.Notifications
import com.allanabiud.himon.di.AppGraph
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.util.system.notificationBuilder
import com.allanabiud.himon.util.system.notify
import com.allanabiud.himon.util.system.setForegroundSafely
import com.allanabiud.himon.util.system.workManager
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import logcat.LogPriority
import java.util.concurrent.TimeUnit

/** Downloads the [PanelModels], also while the app is closed. */
class PanelModelsWorker(private val context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var panelModels: PanelModels

    override suspend fun doWork(): Result {
        graph.inject(this)
        setForegroundSafely()

        return try {
            panelModels.download { percent ->
                setProgress(workDataOf(PERCENT to percent))
                context.notify(Notifications.ID_DOWNLOAD_MODELS, notification(percent))
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to download the guided reading models" }
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo = ForegroundInfo(
        Notifications.ID_DOWNLOAD_MODELS,
        notification(0),
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0,
    )

    private fun notification(percent: Int): Notification =
        context.notificationBuilder(Notifications.CHANNEL_DOWNLOADER_PROGRESS) {
            setSmallIcon(android.R.drawable.stat_sys_download)
            setContentTitle(context.stringResource(MR.strings.guided_reading))
            setContentText(context.stringResource(MR.strings.guided_models_downloading, percent))
            setProgress(100, percent, percent == 0)
            setOngoing(true)
            setOnlyAlertOnce(true)
        }.build()

    companion object {
        internal const val TAG = "PanelModels"
        internal const val PERCENT = "percent"
        private const val MAX_RETRIES = 3

        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<PanelModelsWorker>()
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
                .addTag(TAG)
                .build()
            context.workManager.enqueueUniqueWork(TAG, ExistingWorkPolicy.KEEP, request)
        }

        fun stop(context: Context) {
            context.workManager.cancelUniqueWork(TAG)
        }
    }
}
