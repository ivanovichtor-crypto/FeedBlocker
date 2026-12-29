package com.example.feedblocker

import android.content.Context

/**
 * Хранилище состояния "паузы" в SharedPreferences.
 * Отдельного флага "блокировка включена/выключена" больше нет:
 * защита активна всегда, пока включён сервис доступности,
 * — единственное временное исключение — эта пауза.
 */
object PrefsHelper {

    private const val PREFS_NAME = "feed_blocker_prefs"
    internal const val KEY_PAUSE_UNTIL = "pause_until"
    internal const val KEY_PAUSE_TOTAL = "pause_total"
    private const val KEY_NOTIFICATION_ASKED = "notification_permission_asked"

    internal fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPauseUntil(context: Context): Long {
        return prefs(context).getLong(KEY_PAUSE_UNTIL, 0L)
    }

    /** Length of the access window that was granted; shorter than 5 minutes near budget end. */
    fun getPauseTotalMillis(context: Context): Long =
        prefs(context).getLong(KEY_PAUSE_TOTAL, DailyBudgetRules.GRANT_MINUTES * 60_000L)

    fun remainingPauseMillis(context: Context): Long {
        return (getPauseUntil(context) - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun isPaused(context: Context): Boolean {
        return System.currentTimeMillis() < getPauseUntil(context)
    }

    /** True once the Android 13+ notification permission was requested (or declined) once. */
    fun wasNotificationPermissionAsked(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFICATION_ASKED, false)

    fun markNotificationPermissionAsked(context: Context) {
        prefs(context).edit().putBoolean(KEY_NOTIFICATION_ASKED, true).apply()
    }
}
