package com.example.feedblocker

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

}
