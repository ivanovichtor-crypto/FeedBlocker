package com.example.feedblocker

import com.example.feedblocker.ui.BudgetPreview
import com.example.feedblocker.ui.ProtectionState
import com.example.feedblocker.ui.formatRemaining
import com.example.feedblocker.ui.protectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure presentation regressions. These do not change or simulate any service/budget persistence. */
class UiContractTest {
    @Test
    fun enabledServiceWithoutPauseIsProtected() {
        assertEquals(ProtectionState.On, protectionState(serviceEnabled = true, paused = false))
    }

    @Test
    fun activePauseOnlyChangesTheStatusOfAnEnabledService() {
        assertEquals(ProtectionState.Paused, protectionState(serviceEnabled = true, paused = true))
        assertEquals(ProtectionState.Off, protectionState(serviceEnabled = false, paused = false))
        assertEquals(ProtectionState.Off, protectionState(serviceEnabled = false, paused = true))
    }

    @Test
    fun countdownNeverShowsNegativeOrExtraTime() {
        assertEquals("0:00", formatRemaining(-25_000L))
        assertEquals("0:00", formatRemaining(0L))
        assertEquals("0:59", formatRemaining(59_999L))
        assertEquals("4:32", formatRemaining(272_450L))
        assertEquals("10:00", formatRemaining(600_000L))
    }

    @Test
    fun budgetPreviewCoversEveryNormalPhaseWithoutOverflow() {
        val available = BudgetPreview.Configured(limitMinutes = 20, usedMinutes = 5)
        assertFalse(available.isExhausted)
        assertFalse(available.isNearlyExhausted)

        val low = available.copy(usedMinutes = 19)
        assertFalse(low.isExhausted)
        assertTrue(low.isNearlyExhausted)

        val exhausted = available.copy(usedMinutes = 20)
        assertTrue(exhausted.isExhausted)
        assertFalse(exhausted.isNearlyExhausted)

        // Overspending a budget representation is clamped and never becomes a negative balance or reset.
        val overspent = available.copy(usedMinutes = 45)
        assertTrue(overspent.isExhausted)
        assertFalse(overspent.isNearlyExhausted)

        val reset = available.copy(usedMinutes = 0, reset = true)
        assertEquals(0, reset.usedMinutes)
        assertFalse(reset.isExhausted)
        assertFalse(reset.isNearlyExhausted)
    }

    @Test
    fun invalidConfiguredBudgetFixturesFailFast() {
        assertThrows(IllegalArgumentException::class.java) { BudgetPreview.Configured(0, 0) }
        assertThrows(IllegalArgumentException::class.java) { BudgetPreview.Configured(-5, 0) }
        assertThrows(IllegalArgumentException::class.java) { BudgetPreview.Configured(20, -1) }
    }

    @Test
    fun nearlySpentBoundaryUsesExactIntegerArithmetic() {
        // Warn with up to five minutes remaining, or while at most five percent remains.
        assertTrue(BudgetPreview.Configured(20, 19).isNearlyExhausted)
        assertTrue(BudgetPreview.Configured(100, 95).isNearlyExhausted)
        assertTrue(BudgetPreview.Configured(20, 15).isNearlyExhausted)
        assertFalse(BudgetPreview.Configured(100, 94).isNearlyExhausted)
        assertFalse(BudgetPreview.Configured(Int.MAX_VALUE, 0).isNearlyExhausted)
        assertTrue(BudgetPreview.Configured(Int.MAX_VALUE, Int.MAX_VALUE - 1).isNearlyExhausted)
    }
}
