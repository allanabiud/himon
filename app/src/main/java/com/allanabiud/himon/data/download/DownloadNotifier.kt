package com.allanabiud.himon.data.download

import android.app.PendingIntent
import android.content.Context
import android.graphics.BitmapFactory
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.allanabiud.himon.R
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.security.SecurityPreferences
import com.allanabiud.himon.data.download.model.Download
import com.allanabiud.himon.data.notification.NotificationHandler
import com.allanabiud.himon.data.notification.NotificationReceiver
import com.allanabiud.himon.data.notification.Notifications
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.util.lang.chop
import com.allanabiud.himon.util.system.cancelNotification
import com.allanabiud.himon.util.system.notificationBuilder
import com.allanabiud.himon.util.system.notify
import dev.zacsweers.metro.Inject
import java.util.regex.Pattern
import com.allanabiud.himon.icons.materialsymbols.R as MaterialSymbolsR

/**
 * DownloadNotifier is used to show notifications when downloading one or multiple issues.
 *
 * @param context context of application
 */
@Inject
class DownloadNotifier(
    private val context: Context,
    private val preferences: SecurityPreferences,
) {

    private val progressNotificationBuilder by lazy {
        context.notificationBuilder(Notifications.CHANNEL_DOWNLOADER_PROGRESS) {
            setLargeIcon(BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher))
            setAutoCancel(false)
            setOnlyAlertOnce(true)
        }
    }

    /**
     * Status of download. Used for correct notification icon.
     */
    private var isDownloading = false

    /**
     * Shows a notification from this builder.
     *
     * @param id the id of the notification.
     */
    private fun NotificationCompat.Builder.show(id: Int) {
        context.notify(id, build())
    }

    /**
     * Dismiss the downloader's notification. Downloader error notifications use a different id, so
     * those can only be dismissed by the user.
     */
    fun dismissProgress() {
        context.cancelNotification(Notifications.ID_DOWNLOAD_ISSUE_PROGRESS)
        context.cancelNotification(Notifications.ID_DOWNLOAD_ISSUE_PAUSED)
    }

    private var lastProgressNotificationTime = 0L

    /**
     * Called when download progress changes.
     *
     * Called for every downloaded page from parallel downloads, so it shares the builder under a lock and skips
     * updates that come faster than the system would show them anyway.
     *
     * @param download download object containing download information.
     */
    @Synchronized
    fun onProgressChange(download: Download) {
        val now = SystemClock.elapsedRealtime()
        val isComplete = download.downloadedImages == download.pages?.size
        if (!isComplete && now - lastProgressNotificationTime < PROGRESS_NOTIFICATION_INTERVAL_MS) return
        lastProgressNotificationTime = now

        with(progressNotificationBuilder) {
            if (!isDownloading) {
                context.cancelNotification(Notifications.ID_DOWNLOAD_ISSUE_PAUSED)
                setSmallIcon(android.R.drawable.stat_sys_download)
                clearActions()
                // Open download manager when clicked
                setContentIntent(NotificationHandler.openDownloadManagerPendingActivity(context))
                isDownloading = true
                // Pause action
                addAction(
                    MaterialSymbolsR.drawable.rounded_filled_pause,
                    context.stringResource(MR.strings.action_pause),
                    NotificationReceiver.pauseDownloadsPendingBroadcast(context),
                )
                addAction(
                    MaterialSymbolsR.drawable.rounded_book,
                    context.stringResource(MR.strings.action_show_series),
                    NotificationReceiver.openEntryPendingActivity(context, download.series.id),
                )
            }

            val downloadingProgressText = if (download.isSingleFile) {
                "${download.progress}%"
            } else {
                context.stringResource(
                    MR.strings.issue_downloading_progress,
                    download.downloadedImages,
                    download.pages!!.size,
                )
            }

            if (preferences.hideNotificationContent.get()) {
                setContentTitle(downloadingProgressText)
                setContentText(null)
            } else {
                val title = download.series.title.chop(15)
                val quotedTitle = Pattern.quote(title)
                val issue = download.issue.name.replaceFirst(
                    "$quotedTitle[\\s]*[-]*[\\s]*".toRegex(RegexOption.IGNORE_CASE),
                    "",
                )
                setContentTitle("$title - $issue".chop(30))
                setContentText(downloadingProgressText)
            }

            if (download.isSingleFile) {
                setProgress(100, download.progress, false)
            } else {
                setProgress(download.pages!!.size, download.downloadedImages, false)
            }
            setOngoing(true)

            show(Notifications.ID_DOWNLOAD_ISSUE_PROGRESS)
        }
    }

    /**
     * Show notification when download is paused.
     */
    fun onPaused() {
        // The progress id belongs to the download worker's foreground service, which takes the
        // notification with it when the worker stops
        context.notify(
            Notifications.ID_DOWNLOAD_ISSUE_PAUSED,
            Notifications.CHANNEL_DOWNLOADER_PROGRESS,
        ) {
            setContentTitle(context.stringResource(MR.strings.issue_paused))
            setContentText(context.stringResource(MR.strings.download_notifier_download_paused))
            setSmallIcon(MaterialSymbolsR.drawable.rounded_filled_pause)
            setLargeIcon(BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher))
            setOnlyAlertOnce(true)
            // Open download manager when clicked
            setContentIntent(NotificationHandler.openDownloadManagerPendingActivity(context))
            // Resume action
            addAction(
                MaterialSymbolsR.drawable.rounded_filled_play_arrow,
                context.stringResource(MR.strings.action_resume),
                NotificationReceiver.resumeDownloadsPendingBroadcast(context),
            )
            // Clear action
            addAction(
                MaterialSymbolsR.drawable.rounded_close,
                context.stringResource(MR.strings.action_cancel_all),
                NotificationReceiver.clearDownloadsPendingBroadcast(context),
            )
        }

        // Reset initial values
        isDownloading = false
    }

    /**
     * Resets the state once downloads are completed.
     */
    @Synchronized
    fun onComplete() {
        dismissProgress()

        // Reset states to default
        isDownloading = false
    }

    /**
     * Called when the downloader receives a warning.
     *
     * @param reason the text to show.
     * @param timeout duration after which to automatically dismiss the notification.
     * @param seriesId the id of the entry being warned about
     * Only works on Android 8+.
     */
    fun onWarning(reason: String, timeout: Long? = null, contentIntent: PendingIntent? = null, seriesId: Long? = null) {
        context.notify(
            Notifications.ID_DOWNLOAD_ISSUE_ERROR,
            Notifications.CHANNEL_DOWNLOADER_ERROR,
        ) {
            setContentTitle(context.stringResource(MR.strings.download_notifier_downloader_title))
            setStyle(NotificationCompat.BigTextStyle().bigText(reason))
            setSmallIcon(MaterialSymbolsR.drawable.rounded_filled_warning)
            setAutoCancel(true)
            setContentIntent(NotificationHandler.openDownloadManagerPendingActivity(context))
            if (seriesId != null) {
                addAction(
                    MaterialSymbolsR.drawable.rounded_book,
                    context.stringResource(MR.strings.action_show_series),
                    NotificationReceiver.openEntryPendingActivity(context, seriesId),
                )
            }
            timeout?.let { setTimeoutAfter(it) }
            contentIntent?.let { setContentIntent(it) }
        }

        // Reset download information
        isDownloading = false
    }

    /**
     * Called when the downloader receives an error. It's shown as a separate notification to avoid
     * being overwritten.
     *
     * @param error string containing error information.
     * @param issue string containing issue title.
     * @param seriesId the id of the entry that the error occurred on
     */
    fun onError(error: String? = null, issue: String? = null, seriesTitle: String? = null, seriesId: Long? = null) {
        // Create notification
        context.notify(
            Notifications.ID_DOWNLOAD_ISSUE_ERROR,
            Notifications.CHANNEL_DOWNLOADER_ERROR,
        ) {
            setContentTitle(
                seriesTitle?.plus(": $issue") ?: context.stringResource(MR.strings.download_notifier_downloader_title),
            )
            setContentText(error ?: context.stringResource(MR.strings.download_notifier_unknown_error))
            setSmallIcon(MaterialSymbolsR.drawable.rounded_filled_warning)
            setContentIntent(NotificationHandler.openDownloadManagerPendingActivity(context))
            if (seriesId != null) {
                addAction(
                    MaterialSymbolsR.drawable.rounded_book,
                    context.stringResource(MR.strings.action_show_series),
                    NotificationReceiver.openEntryPendingActivity(context, seriesId),
                )
            }
        }

        // Reset download information
        isDownloading = false
    }
}

private const val PROGRESS_NOTIFICATION_INTERVAL_MS = 500L
