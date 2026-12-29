package com.example.feedblocker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

object NotificationHelper {

    private const val CHANNEL_ID = "feed_blocker_channel"
    private const val NOTIFICATION_ID = 1
    private const val TAG = "FeedBlocker"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            channel.description = context.getString(R.string.notification_channel_description)

            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Checks Android's actual notification state: the Android 13+ runtime permission, the
     * app-level switch, and the importance of FeedBlocker's own channel. A declared permission
     * alone does not mean a notification can be shown.
     */
    fun access(context: Context): NotificationAccess {
        val permissionRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val permissionGranted = !permissionRequired ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        val manager = context.getSystemService(NotificationManager::class.java)
        val appNotificationsEnabled = manager?.areNotificationsEnabled() == true
        val channelEnabled = manager?.getNotificationChannel(CHANNEL_ID)?.importance !=
            NotificationManager.IMPORTANCE_NONE
        return notificationAccess(
            permissionRequired = permissionRequired,
            permissionGranted = permissionGranted,
            appNotificationsEnabled = appNotificationsEnabled,
            channelEnabled = channelEnabled,
        )
    }

    /** Opens FeedBlocker's channel settings when the channel itself is blocked, else app settings. */
    fun notificationSettingsIntent(context: Context): Intent {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channelBlocked = manager?.getNotificationChannel(CHANNEL_ID)?.importance ==
            NotificationManager.IMPORTANCE_NONE
        return if (channelBlocked) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    }

    fun showActiveNotification(context: Context, allowPauseAction: Boolean = true) {
        if (access(context) != NotificationAccess.Ready) return

        val pauseIntent = Intent(context, PauseNotificationReceiver::class.java)
        val pausePendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // A spent daily budget cannot grant anything: do not advertise a Pause action then.
        val includePauseAction = allowPauseAction && !DailyBudgetStore.state(context).isExhausted
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(context.getString(R.string.notification_active_title))
            .setContentText(context.getString(R.string.notification_active_body))
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
        if (includePauseAction) {
            builder.addAction(
                0,
                context.getString(R.string.notification_pause_action),
                pausePendingIntent
            )
        }

        post(context, builder.build())
    }

    fun showPausedNotification(context: Context) {
        if (access(context) != NotificationAccess.Ready) return

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(context.getString(R.string.notification_paused_title))
            .setContentText(context.getString(R.string.notification_paused_body))
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .build()

        post(context, notification)
    }

    // ============================================================
    // НОВЫЙ МЕТОД — скрывает уведомление
    // ============================================================

    fun dismissNotification(context: Context) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(NOTIFICATION_ID)
        } catch (_: SecurityException) {
            Log.w(TAG, "Could not dismiss status notification: permission changed")
        }
    }

    private fun post(context: Context, notification: android.app.Notification) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // The permission or app-level switch can change between the check and notify().
            Log.w(TAG, "Could not post status notification: permission changed")
        }
    }
}
