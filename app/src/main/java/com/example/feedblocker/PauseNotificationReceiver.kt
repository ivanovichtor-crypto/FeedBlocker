package com.example.feedblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Ловит нажатие кнопки «Пауза на 5 минут» в уведомлении.
 * Логика единая с кнопкой на главном экране — PauseController.start:
 * пауза на 5 минут + 5 минут в счётчик экранного времени одним действием.
 */
class PauseNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (PauseController.start(context) == null) {
            // The budget may have been spent or the pause may already be running.
            NotificationSync.sync(context)
            Toast.makeText(context, R.string.notification_pause_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
}
