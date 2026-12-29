package com.example.feedblocker

import android.content.Context

/** Whether Android currently allows FeedBlocker to post its status notification. */
enum class NotificationAccess { Ready, NeedsPermission, DisabledInSettings }

/**
 * Pure decision table for notification availability. On Android 13+ a missing
 * POST_NOTIFICATIONS grant comes first; otherwise an app-level or channel-level block in
 * system settings is reported. Notification settings can disable notifications even when the
 * permission itself is granted.
 */
internal fun notificationAccess(
    permissionRequired: Boolean,
    permissionGranted: Boolean,
    appNotificationsEnabled: Boolean,
    channelEnabled: Boolean,
): NotificationAccess = when {
    permissionRequired && !permissionGranted -> NotificationAccess.NeedsPermission
    !appNotificationsEnabled || !channelEnabled -> NotificationAccess.DisabledInSettings
    else -> NotificationAccess.Ready
}

/** The single status notification FeedBlocker may show, chosen only from persisted state. */
internal enum class StatusNotification { None, Active, ActiveWithoutPause, Paused }

internal fun statusNotification(
    serviceEnabled: Boolean,
    paused: Boolean,
    budgetExhausted: Boolean,
): StatusNotification = when {
    !serviceEnabled -> StatusNotification.None
    paused -> StatusNotification.Paused
    budgetExhausted -> StatusNotification.ActiveWithoutPause
    else -> StatusNotification.Active
}

/**
 * Reconciles the status notification and the pause-end alarm with the persisted pause and
 * budget state. Safe to call repeatedly (app resume, receivers, service connect/disconnect):
 * one notification id and one alarm PendingIntent mean a call replaces rather than duplicates.
 */
object NotificationSync {
    fun sync(context: Context) {
        val app = context.applicationContext
        NotificationHelper.createNotificationChannel(app)
        val paused = PrefsHelper.isPaused(app)
        if (paused) {
            PauseEndScheduler.schedule(app)
        } else {
            PauseEndScheduler.cancel(app)
        }

        val notification = statusNotification(
            serviceEnabled = AccessibilityStatus.isEnabled(app),
            paused = paused,
            budgetExhausted = DailyBudgetStore.state(app).isExhausted,
        )
        if (notification == StatusNotification.None ||
            NotificationHelper.access(app) != NotificationAccess.Ready
        ) {
            NotificationHelper.dismissNotification(app)
            return
        }
        when (notification) {
            StatusNotification.Paused -> NotificationHelper.showPausedNotification(app)
            StatusNotification.Active ->
                NotificationHelper.showActiveNotification(app, allowPauseAction = true)
            StatusNotification.ActiveWithoutPause ->
                NotificationHelper.showActiveNotification(app, allowPauseAction = false)
            StatusNotification.None -> Unit
        }
    }
}
