package com.example.feedblocker

import android.content.Context

/**
 * Единая точка «включить ленту»: кнопка на главном экране и действие в уведомлении.
 *
 * Временный доступ оплачивается из общего дневного бюджета TikTok и YouTube Shorts:
 * обычно 5 минут, но не больше остатка. Бюджет списывается и пауза выставляется одной
 * атомарной записью (DailyBudgetStore.grantAccess). Если бюджета нет или доступ уже
 * открыт, ничего не меняется и возвращается null.
 */
object PauseController {

    /** Стандартная длительность временного доступа. */
    const val DURATION_MS: Long = DailyBudgetRules.GRANT_MINUTES * 60_000L

    /** Возвращает выданный доступ или null, если бюджет не позволил его выдать. */
    fun start(context: Context): DailyBudgetGrant? {
        val grant = DailyBudgetStore.grantAccess(context) ?: return null
        ScreenTimeCounter.add(context, grant.grantedMillis)
        PauseEndScheduler.schedule(context)
        NotificationHelper.showPausedNotification(context)
        return grant
    }

    /**
     * Перепланировать авто-возврат уведомления (например, после
     * перезагрузки устройства, когда AlarmManager-будильники сбрасываются).
     */
    fun reschedule(context: Context) {
        PauseEndScheduler.schedule(context)
    }
}
