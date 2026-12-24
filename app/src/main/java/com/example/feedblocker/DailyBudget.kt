package com.example.feedblocker

import java.time.LocalDate

/**
 * The daily feed budget for one local calendar day. Amounts are whole minutes of
 * *temporary access granted*, not measured viewing time.
 */
data class DailyBudgetDay(
    val date: LocalDate,
    val limitMinutes: Int = DailyBudgetRules.DEFAULT_LIMIT_MINUTES,
    val usedMinutes: Int = 0,
    val locked: Boolean = false,
) {
    val remainingMinutes: Int get() = (limitMinutes - usedMinutes).coerceAtLeast(0)
    val isExhausted: Boolean get() = remainingMinutes == 0
}

data class DailyBudgetGrant(
    val state: DailyBudgetDay,
    val grantedMinutes: Int,
) {
    val grantedMillis: Long get() = grantedMinutes * 60_000L
}

/** Pure budget rules; no Android or storage types, so every boundary is unit-testable. */
internal object DailyBudgetRules {
    const val MIN_LIMIT_MINUTES = 0
    const val MAX_LIMIT_MINUTES = 180
    const val STEP_MINUTES = 5
    const val DEFAULT_LIMIT_MINUTES = 120
    const val GRANT_MINUTES = 5

    /** The 37 values a slider can select: 0, 5, ... 180. */
    val LIMIT_VALUES: List<Int> =
        (MIN_LIMIT_MINUTES..MAX_LIMIT_MINUTES step STEP_MINUTES).toList()

    fun isValidLimit(minutes: Int): Boolean =
        minutes in MIN_LIMIT_MINUTES..MAX_LIMIT_MINUTES && minutes % STEP_MINUTES == 0

    /** Only a state saved for the same local date is still today's budget. */
    fun forDate(stored: DailyBudgetDay?, today: LocalDate): DailyBudgetDay =
        stored?.takeIf { it.date == today } ?: DailyBudgetDay(date = today)

    /**
     * Changing the limit is allowed only until the first successful grant.
     * Invalid amounts are a programming error, not a clamped selection.
     */
    fun changeLimit(state: DailyBudgetDay, newLimitMinutes: Int): DailyBudgetDay {
        require(isValidLimit(newLimitMinutes)) {
            "Budget limit must be in 0..$MAX_LIMIT_MINUTES in $STEP_MINUTES-minute steps"
        }
        return if (state.locked) state else state.copy(limitMinutes = newLimitMinutes)
    }

    /**
     * Debit one temporary access grant. Null means no budget remains.
     * Grants are at most [GRANT_MINUTES] and never exceed the remaining budget;
     * the first grant locks the day and no grant is refunded later.
     */
    fun grant(state: DailyBudgetDay): DailyBudgetGrant? {
        val minutes = minOf(GRANT_MINUTES, state.remainingMinutes)
        if (minutes <= 0) return null
        return DailyBudgetGrant(
            state = state.copy(
                usedMinutes = state.usedMinutes + minutes,
                locked = true,
            ),
            grantedMinutes = minutes,
        )
    }
}
