package com.example.feedblocker

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

/**
 * Storage for the daily budget. [commitGrant] must persist the day's state and the new pause
 * end together, all-or-nothing: a killed process must never see access without its debit.
 */
internal interface DailyBudgetPersistence {
    fun readDay(): DailyBudgetDay?
    fun pauseUntil(): Long
    fun commitLimit(day: DailyBudgetDay): Boolean
    fun commitGrant(day: DailyBudgetDay, pauseUntil: Long, pauseTotalMillis: Long): Boolean
}

/**
 * Budget transactions, serialised by one process-wide lock. All mutations read the persisted
 * state, apply the pure rules and then commit, so concurrent requests cannot spend the same
 * minutes twice. The lock is shared by every instance because the UI, the notification
 * receiver and the service can all reach the budget in the same process.
 */
internal class DailyBudgetLedger(private val persistence: DailyBudgetPersistence) {

    fun state(today: LocalDate = LocalDate.now()): DailyBudgetDay = synchronized(lock) {
        DailyBudgetRules.forDate(persistence.readDay(), today)
    }

    /** Returns true only when the stored value changed. Locked days ignore both directions. */
    fun setLimit(limitMinutes: Int, today: LocalDate = LocalDate.now()): Boolean =
        synchronized(lock) {
            require(DailyBudgetRules.isValidLimit(limitMinutes)) {
                "Budget limit must be one of ${DailyBudgetRules.LIMIT_VALUES}"
            }
            val current = DailyBudgetRules.forDate(persistence.readDay(), today)
            val next = DailyBudgetRules.changeLimit(current, limitMinutes)
            if (next == current) false else persistence.commitLimit(next)
        }

    /**
     * Atomically debit one temporary-access grant and set the pause that grants access.
     * Null means nothing was consumed or changed (no budget, or access already open).
     */
    fun grantAccess(
        nowMillis: Long = System.currentTimeMillis(),
        today: LocalDate = LocalDate.now(),
    ): DailyBudgetGrant? = synchronized(lock) {
        if (nowMillis < persistence.pauseUntil()) return@synchronized null
        val current = DailyBudgetRules.forDate(persistence.readDay(), today)
        val grant = DailyBudgetRules.grant(current) ?: return@synchronized null
        val pauseUntil = nowMillis + grant.grantedMillis
        // A failed write must not report access as granted.
        if (persistence.commitGrant(grant.state, pauseUntil, grant.grantedMillis)) grant else null
    }

    private companion object {
        val lock = Any()
    }
}

/**
 * The SharedPreferences implementation: budget state and the pause end share the app's existing
 * prefs file and editor, so one commit applies both. State is keyed by the device's local
 * calendar date, not by a 24-hour countdown; a read on a later date presents the 120-minute
 * default without touching disk until the day is edited or a grant is committed.
 *
 * Clock/timezone limitations: the date comes from [LocalDate.now] and pause expiry from
 * [System.currentTimeMillis]. Moving the clock or timezone forward can roll over to a new
 * budget (or end a pause early), and moving it back could see a still-stored earlier day again.
 * This is a device-local convenience budget, not tamper-proof enforcement.
 */
internal object DailyBudgetStore {

    fun ledger(context: Context): DailyBudgetLedger =
        DailyBudgetLedger(PrefsBudgetPersistence(PrefsHelper.prefs(context.applicationContext)))

    fun state(context: Context, today: LocalDate = LocalDate.now()): DailyBudgetDay =
        ledger(context).state(today)

    fun setLimit(context: Context, limitMinutes: Int, today: LocalDate = LocalDate.now()): Boolean =
        ledger(context).setLimit(limitMinutes, today)

    fun grantAccess(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        today: LocalDate = LocalDate.now(),
    ): DailyBudgetGrant? = ledger(context).grantAccess(nowMillis, today)
}

private const val KEY_DATE = "daily_budget_date"
private const val KEY_LIMIT = "daily_budget_limit_minutes"
private const val KEY_USED = "daily_budget_used_minutes"
private const val KEY_LOCKED = "daily_budget_locked"

internal class PrefsBudgetPersistence(private val prefs: SharedPreferences) : DailyBudgetPersistence {

    override fun readDay(): DailyBudgetDay? {
        val date = runCatching { LocalDate.parse(prefs.getString(KEY_DATE, null)) }.getOrNull()
            ?: return null
        val limit = prefs.getInt(KEY_LIMIT, DailyBudgetRules.DEFAULT_LIMIT_MINUTES)
        if (!DailyBudgetRules.isValidLimit(limit)) return null
        val used = prefs.getInt(KEY_USED, 0).coerceIn(0, limit)
        return DailyBudgetDay(
            date = date,
            limitMinutes = limit,
            usedMinutes = used,
            // Any consumed budget implies a successful grant today, so the day stays locked.
            locked = prefs.getBoolean(KEY_LOCKED, false) || used > 0,
        )
    }

    override fun pauseUntil(): Long = prefs.getLong(PrefsHelper.KEY_PAUSE_UNTIL, 0L)

    override fun commitLimit(day: DailyBudgetDay): Boolean =
        dayEditor(day).commit()

    override fun commitGrant(day: DailyBudgetDay, pauseUntil: Long, pauseTotalMillis: Long): Boolean =
        dayEditor(day)
            .putLong(PrefsHelper.KEY_PAUSE_UNTIL, pauseUntil)
            .putLong(PrefsHelper.KEY_PAUSE_TOTAL, pauseTotalMillis)
            .commit()

    private fun dayEditor(day: DailyBudgetDay) = prefs.edit()
        .putString(KEY_DATE, day.date.toString())
        .putInt(KEY_LIMIT, day.limitMinutes)
        .putInt(KEY_USED, day.usedMinutes)
        .putBoolean(KEY_LOCKED, day.locked)
}
