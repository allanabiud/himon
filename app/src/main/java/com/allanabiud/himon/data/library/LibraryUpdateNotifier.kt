package com.allanabiud.himon.data.library

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import coil3.asDrawable
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.transform.CircleCropTransformation
import com.allanabiud.himon.R
import com.allanabiud.himon.core.common.Constants
import com.allanabiud.himon.core.common.i18n.pluralStringResource
import com.allanabiud.himon.core.common.i18n.stringResource
import com.allanabiud.himon.core.security.SecurityPreferences
import com.allanabiud.himon.data.download.Downloader
import com.allanabiud.himon.data.notification.NotificationHandler
import com.allanabiud.himon.data.notification.NotificationReceiver
import com.allanabiud.himon.data.notification.Notifications
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.library.model.LibrarySeries
import com.allanabiud.himon.domain.series.model.Series
import com.allanabiud.himon.domain.source.service.SourceManager
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.presentation.util.formatIssueNumber
import com.allanabiud.himon.ui.main.MainActivity
import com.allanabiud.himon.util.lang.chop
import com.allanabiud.himon.util.system.cancelNotification
import com.allanabiud.himon.util.system.getBitmapOrNull
import com.allanabiud.himon.util.system.notificationBuilder
import com.allanabiud.himon.util.system.notify
import dev.zacsweers.metro.Inject
import java.math.RoundingMode
import java.text.NumberFormat
import com.allanabiud.himon.icons.materialsymbols.R as MaterialSymbolsR

@Inject
class LibraryUpdateNotifier(
    private val context: Context,
    private val securityPreferences: SecurityPreferences,
    private val sourceManager: SourceManager,
) {

    private val percentFormatter = NumberFormat.getPercentInstance().apply {
        roundingMode = RoundingMode.DOWN
        maximumFractionDigits = 0
    }

    /**
     * Pending intent of action that cancels the library update
     */
    private val cancelIntent by lazy {
        NotificationReceiver.cancelLibraryUpdatePendingBroadcast(context)
    }

    /**
     * Bitmap of the app for notifications.
     */
    private val notificationBitmap by lazy {
        BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher)
    }

    /**
     * Cached progress notification to avoid creating a lot.
     */
    val progressNotificationBuilder by lazy {
        context.notificationBuilder(Notifications.CHANNEL_LIBRARY_PROGRESS) {
            setContentTitle(context.stringResource(MR.strings.app_name))
            setSmallIcon(MaterialSymbolsR.drawable.rounded_refresh)
            setLargeIcon(notificationBitmap)
            setOngoing(true)
            setOnlyAlertOnce(true)
            addAction(
                MaterialSymbolsR.drawable.rounded_close,
                context.stringResource(MR.strings.action_cancel),
                cancelIntent,
            )
        }
    }

    private var lastProgressNotificationTime = 0L

    /**
     * Shows the notification containing the currently updating series and the progress.
     *
     * Called from several update coroutines at once, so it shares the builder under a lock and skips updates that
     * come faster than the system would show them anyway.
     *
     * @param series the series that are being updated.
     * @param current the current progress.
     * @param total the total progress.
     */
    @Synchronized
    fun showProgressNotification(series: List<Series>, current: Int, total: Int) {
        val now = SystemClock.elapsedRealtime()
        if (current < total && now - lastProgressNotificationTime < NOTIF_PROGRESS_INTERVAL_MS) return
        lastProgressNotificationTime = now

        progressNotificationBuilder
            .setContentTitle(
                context.stringResource(
                    MR.strings.notification_updating_progress,
                    percentFormatter.format(current.toFloat() / total),
                ),
            )

        if (!securityPreferences.hideNotificationContent.get()) {
            val updatingText = series.joinToString("\n") { it.title.chop(40) }
            progressNotificationBuilder.setStyle(NotificationCompat.BigTextStyle().bigText(updatingText))
        }

        context.notify(
            Notifications.ID_LIBRARY_PROGRESS,
            progressNotificationBuilder
                .setProgress(total, current, false)
                .build(),
        )
    }

    /**
     * Warn when excessively checking any single source.
     */
    suspend fun showQueueSizeWarningNotificationIfNeeded(seriesToUpdate: List<LibrarySeries>) {
        val maxUpdatesFromSource = seriesToUpdate
            .groupBy { it.series.source }
            .filter { (sourceId, _) -> sourceManager.get(sourceId)?.isPersonalServer != true }
            .maxOfOrNull { it.value.size } ?: 0

        if (maxUpdatesFromSource <= SERIES_PER_SOURCE_QUEUE_WARNING_THRESHOLD) {
            return
        }

        context.notify(
            Notifications.ID_LIBRARY_SIZE_WARNING,
            Notifications.CHANNEL_LIBRARY_PROGRESS,
        ) {
            setContentTitle(context.stringResource(MR.strings.label_warning))
            setStyle(
                NotificationCompat.BigTextStyle().bigText(context.stringResource(MR.strings.notification_size_warning)),
            )
            setSmallIcon(MaterialSymbolsR.drawable.rounded_filled_warning)
            setTimeoutAfter(Downloader.WARNING_NOTIF_TIMEOUT_MS)
            setContentIntent(NotificationHandler.openUrl(context, HELP_WARNING_URL))
        }
    }

    /**
     * Shows notification containing update entries that failed with action to open full log.
     *
     * @param failed Number of entries that failed to update.
     * @param uri Uri for error log file containing all titles that failed.
     */
    fun showUpdateErrorNotification(failed: Int, uri: Uri) {
        if (failed == 0) {
            return
        }

        context.notify(
            Notifications.ID_LIBRARY_ERROR,
            Notifications.CHANNEL_LIBRARY_ERROR,
        ) {
            setContentTitle(context.pluralStringResource(MR.plurals.notification_update_error, failed, failed))
            setContentText(context.stringResource(MR.strings.action_show_errors))
            setSmallIcon(R.drawable.ic_himon)

            setContentIntent(NotificationReceiver.openErrorLogPendingActivity(context, uri))
        }
    }

    /**
     * Shows the notification containing the result of the update done by the service.
     *
     * @param updates a list of series with new updates.
     */
    suspend fun showUpdateNotifications(updates: List<Pair<Series, Array<Issue>>>) {
        // Parent group notification
        context.notify(
            Notifications.ID_NEW_ISSUES,
            Notifications.CHANNEL_NEW_ISSUES,
        ) {
            setContentTitle(context.stringResource(MR.strings.notification_new_issues))
            if (updates.size == 1 && !securityPreferences.hideNotificationContent.get()) {
                setContentText(updates.first().first.title.chop(NOTIF_TITLE_MAX_LEN))
            } else {
                setContentText(
                    context.pluralStringResource(
                        MR.plurals.notification_new_issues_summary,
                        updates.size,
                        updates.size,
                    ),
                )

                if (!securityPreferences.hideNotificationContent.get()) {
                    setStyle(
                        NotificationCompat.BigTextStyle().bigText(
                            updates.joinToString("\n") {
                                it.first.title.chop(NOTIF_TITLE_MAX_LEN)
                            },
                        ),
                    )
                }
            }

            setSmallIcon(R.drawable.ic_himon)
            setLargeIcon(notificationBitmap)

            setGroup(Notifications.GROUP_NEW_ISSUES)
            setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
            setGroupSummary(true)
            priority = NotificationCompat.PRIORITY_HIGH

            setContentIntent(getNotificationIntent())
            setAutoCancel(true)
        }

        // Per-series notification
        if (!securityPreferences.hideNotificationContent.get()) {
            context.notify(
                updates.map { (series, issues) ->
                    NotificationManagerCompat.NotificationWithIdAndTag(
                        series.id.hashCode(),
                        createNewIssuesNotification(series, issues),
                    )
                },
            )
        }
    }

    private suspend fun createNewIssuesNotification(series: Series, issues: Array<Issue>): Notification {
        val icon = getSeriesIcon(series)
        return context.notificationBuilder(Notifications.CHANNEL_NEW_ISSUES) {
            setContentTitle(series.title)

            val description = getNewIssuesDescription(issues)
            setContentText(description)
            setStyle(NotificationCompat.BigTextStyle().bigText(description))

            setSmallIcon(R.drawable.ic_himon)

            if (icon != null) {
                setLargeIcon(icon)
            }

            setGroup(Notifications.GROUP_NEW_ISSUES)
            setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
            priority = NotificationCompat.PRIORITY_HIGH

            // Open first issue on tap
            setContentIntent(NotificationReceiver.openIssuePendingActivity(context, series, issues.first()))
            setAutoCancel(true)

            // Mark issues as read action
            addAction(
                MaterialSymbolsR.drawable.rounded_check,
                context.stringResource(MR.strings.action_mark_as_read),
                NotificationReceiver.markAsReadPendingBroadcast(
                    context,
                    series,
                    issues,
                    Notifications.ID_NEW_ISSUES,
                ),
            )
            // View issues action
            addAction(
                MaterialSymbolsR.drawable.rounded_book,
                context.stringResource(MR.strings.action_view_issues),
                NotificationReceiver.openIssuePendingActivity(
                    context,
                    series,
                    Notifications.ID_NEW_ISSUES,
                ),
            )
            // Download issues action
            // Only add the action when issues is within threshold
            if (issues.size <= Downloader.ISSUES_PER_SOURCE_QUEUE_WARNING_THRESHOLD) {
                addAction(
                    android.R.drawable.stat_sys_download_done,
                    context.stringResource(MR.strings.action_download),
                    NotificationReceiver.downloadIssuesPendingBroadcast(
                        context,
                        series,
                        issues,
                        Notifications.ID_NEW_ISSUES,
                    ),
                )
            }
        }.build()
    }

    /**
     * Cancels the progress notification.
     */
    fun cancelProgressNotification() {
        context.cancelNotification(Notifications.ID_LIBRARY_PROGRESS)
    }

    private suspend fun getSeriesIcon(series: Series): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(series)
            .transformations(CircleCropTransformation())
            .size(NOTIF_ICON_SIZE)
            .build()
        val drawable = context.imageLoader.execute(request).image?.asDrawable(context.resources)
        return drawable?.getBitmapOrNull()
    }

    private fun getNewIssuesDescription(issues: Array<Issue>): String {
        val displayableIssueNumbers = issues
            .filter { it.isRecognizedNumber }
            .sortedBy { it.issueNumber }
            .map { formatIssueNumber(it) }
            .toSet()

        return when (displayableIssueNumbers.size) {
            // No sensible issue numbers to show (i.e. no issues have parsed issue number)
            0 -> {
                // "1 new issue" or "5 new issues"
                context.pluralStringResource(
                    MR.plurals.notification_issues_generic,
                    issues.size,
                    issues.size,
                )
            }
            // Only 1 issue has a parsed issue number
            1 -> {
                val remaining = issues.size - displayableIssueNumbers.size
                if (remaining == 0) {
                    // "Issue 2.5"
                    context.stringResource(
                        MR.strings.notification_issues_single,
                        displayableIssueNumbers.first(),
                    )
                } else {
                    // "Issue 2.5 and 10 more"
                    context.stringResource(
                        MR.strings.notification_issues_single_and_more,
                        displayableIssueNumbers.first(),
                        remaining,
                    )
                }
            }
            // Everything else (i.e. multiple parsed issue numbers)
            else -> {
                val shouldTruncate = displayableIssueNumbers.size > NOTIF_MAX_ISSUES
                if (shouldTruncate) {
                    // "Issues 1, 2.5, 3, 4, 5 and 10 more"
                    val remaining = displayableIssueNumbers.size - NOTIF_MAX_ISSUES
                    val joinedIssueNumbers = displayableIssueNumbers
                        .take(NOTIF_MAX_ISSUES)
                        .joinToString(", ")
                    context.pluralStringResource(
                        MR.plurals.notification_issues_multiple_and_more,
                        remaining,
                        joinedIssueNumbers,
                        remaining,
                    )
                } else {
                    // "Issues 1, 2.5, 3"
                    context.stringResource(
                        MR.strings.notification_issues_multiple,
                        displayableIssueNumbers.joinToString(", "),
                    )
                }
            }
        }
    }

    /**
     * Returns an intent to open the main activity.
     */
    private fun getNotificationIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            action = Constants.SHORTCUT_UPDATES
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val HELP_WARNING_URL = "https://github.com/allanabiud/himon/wiki/Help#large-updates"
    }
}

private const val NOTIF_MAX_ISSUES = 5
private const val NOTIF_TITLE_MAX_LEN = 45
private const val NOTIF_ICON_SIZE = 192
private const val SERIES_PER_SOURCE_QUEUE_WARNING_THRESHOLD = 60
private const val NOTIF_PROGRESS_INTERVAL_MS = 500L
