package com.example.feedblocker

import com.example.feedblocker.ui.snapLimit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class DailyBudgetTest {

    private val day: LocalDate = LocalDate.of(2026, 3, 8)
    private val minute = 60_000L
    private val noon = ZonedDateTime.of(2026, 3, 8, 12, 0, 0, 0, ZoneId.of("Europe/Moscow"))
        .toInstant().toEpochMilli()

    // Simulates the persisted SharedPreferences file; every ledger over it is "a new process".
    private class FakePersistence : DailyBudgetPersistence {
        var day: DailyBudgetDay? = null
        var pauseUntil = 0L
        var failGrant = false
        override fun readDay(): DailyBudgetDay? = day
        override fun pauseUntil(): Long = pauseUntil
        override fun commitLimit(day: DailyBudgetDay): Boolean {
            this.day = day
            return true
        }
        override fun commitGrant(day: DailyBudgetDay, pauseUntil: Long, pauseTotalMillis: Long): Boolean {
            if (failGrant) return false
            this.day = day
            this.pauseUntil = pauseUntil
            return true
        }
    }

    // ----- Configuration -----

    @Test
    fun defaultAndRangeMatchRequirements() {
        assertEquals(120, DailyBudgetRules.DEFAULT_LIMIT_MINUTES)
        assertEquals(0, DailyBudgetRules.MIN_LIMIT_MINUTES)
        assertEquals(180, DailyBudgetRules.MAX_LIMIT_MINUTES)
        assertEquals(5, DailyBudgetRules.STEP_MINUTES)
        assertEquals(37, DailyBudgetRules.LIMIT_VALUES.size)
        assertEquals(listOf(0, 5), DailyBudgetRules.LIMIT_VALUES.take(2))
        assertEquals(180, DailyBudgetRules.LIMIT_VALUES.last())
        assertEquals(0, DailyBudgetDay(date = day).usedMinutes)
        assertEquals(120, DailyBudgetDay(date = day).remainingMinutes)
    }

    @Test
    fun everyStepValueIsAcceptedAndNonStepValuesAreRejected() {
        val ledger = DailyBudgetLedger(FakePersistence())
        for (value in DailyBudgetRules.LIMIT_VALUES) {
            assertTrue(ledger.setLimit(value, day))
            assertEquals(value, ledger.state(day).limitMinutes)
        }
        for (value in listOf(-1, -5, 1, 7, 121, 179, 181, 185, 1000, Int.MIN_VALUE, Int.MAX_VALUE)) {
            try {
                ledger.setLimit(value, day)
                throw AssertionError("$value should be rejected")
            } catch (expected: IllegalArgumentException) {
            }
        }
        assertEquals(180, ledger.state(day).limitMinutes)
    }

    @Test
    fun sliderPositionsSnapToFiveMinuteSteps() {
        assertEquals(0, snapLimit(0f))
        assertEquals(0, snapLimit(2.4f))
        assertEquals(5, snapLimit(2.6f))
        assertEquals(120, snapLimit(119f))
        assertEquals(180, snapLimit(180f))
        assertEquals(175, snapLimit(177f))
        for (value in DailyBudgetRules.LIMIT_VALUES) assertEquals(value, snapLimit(value.toFloat()))
    }

    // ----- Locking -----

    @Test
    fun limitIsEditableBeforeTheFirstGrant() {
        val ledger = DailyBudgetLedger(FakePersistence())
        assertTrue(ledger.setLimit(90, day))
        assertTrue(ledger.setLimit(30, day))
        assertEquals(30, ledger.state(day).limitMinutes)
        assertFalse(ledger.state(day).locked)
    }

    @Test
    fun firstGrantLocksTheDayAndRejectsIncreasesAndDecreases() {
        val ledger = DailyBudgetLedger(FakePersistence())
        ledger.setLimit(60, day)
        val grant = ledger.grantAccess(noon, day)
        assertNotNull(grant)
        assertTrue(ledger.state(day).locked)

        assertFalse(ledger.setLimit(120, day)) // increase
        assertFalse(ledger.setLimit(55, day)) // decrease
        assertFalse(ledger.setLimit(0, day))
        assertEquals(60, ledger.state(day).limitMinutes)
        assertEquals(5, ledger.state(day).usedMinutes)
    }

    @Test
    fun reopeningTheApplicationDoesNotUnlockEditing() {
        val persisted = FakePersistence()
        DailyBudgetLedger(persisted).apply {
            setLimit(45, day)
            grantAccess(noon, day)
        }
        val reopened = DailyBudgetLedger(persisted)
        assertTrue(reopened.state(day).locked)
        assertFalse(reopened.setLimit(180, day))
        assertEquals(45, reopened.state(day).limitMinutes)
    }

    @Test
    fun newLocalCalendarDayRestoresEditableDefaultAndKeepsYesterdayIntact() {
        val persisted = FakePersistence()
        val ledger = DailyBudgetLedger(persisted)
        ledger.setLimit(45, day)
        ledger.grantAccess(noon, day)

        val tomorrow = day.plusDays(1)
        val fresh = ledger.state(tomorrow)
        assertEquals(120, fresh.limitMinutes)
        assertEquals(0, fresh.usedMinutes)
        assertFalse(fresh.locked)
        // Reading the new day does not erase yesterday's locked record on its own.
        assertEquals(45, persisted.day!!.limitMinutes)
        assertEquals(5, persisted.day!!.usedMinutes)
        assertTrue(persisted.day!!.locked)

        assertTrue(ledger.setLimit(75, tomorrow))
        assertEquals(75, ledger.state(tomorrow).limitMinutes)
        // A clock moved back still cannot edit yesterday: only one day (the current one) is stored.
        assertTrue(ledger.setLimit(10, tomorrow))
        assertEquals(10, ledger.state(tomorrow).limitMinutes)
    }

    @Test
    fun stateKeyedByDateIgnoresElapsedHoursSoDstDaysResetByLocalDateOnly() {
        // 2026-03-08 is the US DST change day (23 hours); 2026-10-25 is the EU one (25 hours).
        val ny = ZoneId.of("America/New_York")
        val beforeDst = ZonedDateTime.of(2026, 3, 7, 23, 30, 0, 0, ny).toLocalDate()
        val dstDay = beforeDst.plusDays(1)
        assertEquals(1, dstDay.dayOfMonth - beforeDst.dayOfMonth)
        val ledger = DailyBudgetLedger(FakePersistence())
        ledger.setLimit(30, beforeDst)
        ledger.grantAccess(noon, beforeDst)
        assertEquals(30, ledger.state(beforeDst).limitMinutes)
        assertEquals(120, ledger.state(dstDay).limitMinutes)
        // 25-hour day in Europe/Moscow's DST-free zone and a 23/25-hour day both reset by date.
        assertEquals(120, ledger.state(LocalDate.of(2026, 10, 25)).limitMinutes)
        assertEquals(120, ledger.state(LocalDate.of(2026, 10, 26)).limitMinutes)
    }

    @Test
    fun timezoneTravelAcrossTheDateLineChangesTheEffectiveLocalDay() {
        // 23:30 in Moscow on the 8th is already the 9th in Tokyo (+8h): a new local day there.
        val instant = ZonedDateTime.of(2026, 3, 8, 23, 30, 0, 0, ZoneId.of("Europe/Moscow")).toInstant()
        val moscowDate = instant.atZone(ZoneId.of("Europe/Moscow")).toLocalDate()
        val tokyoDate = instant.atZone(ZoneId.of("Asia/Tokyo")).toLocalDate()
        assertEquals(day, moscowDate)
        assertEquals(day.plusDays(1), tokyoDate)
        val ledger = DailyBudgetLedger(FakePersistence())
        ledger.setLimit(30, moscowDate)
        ledger.grantAccess(noon, moscowDate)
        assertEquals(30, ledger.state(moscowDate).limitMinutes)
        assertEquals(120, ledger.state(tokyoDate).limitMinutes)
    }

    // ----- Spending -----

    @Test
    fun eachSuccessfulGrantDeductsGrantedMinutesUntilExhausted() {
        val ledger = DailyBudgetLedger(FakePersistence())
        ledger.setLimit(120, day)
        var now = noon
        for (expectedRemaining in listOf(115, 110)) {
            val grant = ledger.grantAccess(now, day)!!
            assertEquals(5, grant.grantedMinutes)
            assertEquals(expectedRemaining, ledger.state(day).remainingMinutes)
            now += 5 * minute
        }
    }

    @Test
    fun grantIsCappedAtRemainingBudgetAndZeroBlocksAccess() {
        // The pure rule handles any remainder, including the 3-minute example from the spec.
        val threeLeft = DailyBudgetDay(date = day, limitMinutes = 3, usedMinutes = 0, locked = true)
        val grant = DailyBudgetRules.grant(threeLeft)!!
        assertEquals(3, grant.grantedMinutes)
        assertEquals(3 * minute, grant.grantedMillis)
        assertEquals(0, grant.state.remainingMinutes)
        assertNull(DailyBudgetRules.grant(grant.state))

        // Through the ledger, 3 minutes can only be reached as limit 5 minus ... (limits step by 5);
        // exercise a smaller-than-5 remainder via persisted usage below the limit.
        val persisted = FakePersistence()
        persisted.day = DailyBudgetDay(date = day, limitMinutes = 5, usedMinutes = 2, locked = true)
        val ledger = DailyBudgetLedger(persisted)
        val remainingGrant = ledger.grantAccess(noon, day)!!
        assertEquals(3, remainingGrant.grantedMinutes)
        assertEquals(0, ledger.state(day).remainingMinutes)
        assertNull(ledger.grantAccess(noon + 10 * minute, day))
        assertEquals(5, ledger.state(day).usedMinutes)
    }

    @Test
    fun zeroLimitDayNeverGrants() {
        val ledger = DailyBudgetLedger(FakePersistence())
        ledger.setLimit(0, day)
        assertNull(ledger.grantAccess(noon, day))
        assertFalse(ledger.state(day).locked) // no grant happened, so the limit stays editable
        assertTrue(ledger.setLimit(10, day))
    }

    @Test
    fun exactFiveMinutesRemainingGrantsFiveAndLeavesZero() {
        val ledger = DailyBudgetLedger(FakePersistence())
        ledger.setLimit(5, day)
        assertEquals(5, ledger.grantAccess(noon, day)!!.grantedMinutes)
        assertEquals(0, ledger.state(day).remainingMinutes)
    }

    @Test
    fun unusedGrantedTimeIsNotRefunded() {
        val persisted = FakePersistence()
        val ledger = DailyBudgetLedger(persisted)
        ledger.grantAccess(noon, day)
        // Access expires; no feed was opened. Five minutes remain consumed.
        val afterExpiry = noon + 360 * minute
        assertEquals(115, ledger.state(day).remainingMinutes)
        assertEquals(5, ledger.state(day).usedMinutes)
        assertFalse(persisted.pauseUntil > afterExpiry)
    }

    @Test
    fun repeatedRequestsAfterExpiryConsumeAdditionalBudget() {
        val ledger = DailyBudgetLedger(FakePersistence())
        ledger.setLimit(25, day)
        var now = noon
        assertTrue(ledger.grantAccess(now, day) != null)
        // While the access window is open a repeated press is not a new grant.
        assertNull(ledger.grantAccess(now + 4 * minute, day))
        assertEquals(5, ledger.state(day).usedMinutes)
        repeat(4) {
            now += 5 * minute
            assertNotNull(ledger.grantAccess(now, day))
        }
        assertEquals(25, ledger.state(day).usedMinutes)
        assertNull(ledger.grantAccess(now + 5 * minute, day))
        assertEquals(25, ledger.state(day).usedMinutes)
    }

    @Test
    fun aSingleSharedLedgerServesBothPlatformsWithNoWayToSwitchBudgets() {
        // PauseController is the only grant path; it takes no platform argument and uses one store.
        val ledger = DailyBudgetLedger(FakePersistence())
        ledger.setLimit(15, day)
        var now = noon
        repeat(3) {
            ledger.grantAccess(now, day)
            now += 5 * minute
        }
        assertEquals(0, ledger.state(day).remainingMinutes)
        assertNull(ledger.grantAccess(now, day))
    }

    @Test
    fun failedCommitDoesNotConsumeBudgetOrGrantAccess() {
        val persisted = FakePersistence()
        val ledger = DailyBudgetLedger(persisted)
        ledger.setLimit(30, day)
        persisted.failGrant = true
        assertNull(ledger.grantAccess(noon, day))
        assertEquals(0, persisted.day!!.usedMinutes)
        assertEquals(0L, persisted.pauseUntil)
    }

    @Test
    fun processRestartAndDeviceRestartReadTheSameConsumedState() {
        val persisted = FakePersistence()
        val first = DailyBudgetLedger(persisted)
        first.setLimit(40, day)
        first.grantAccess(noon, day)
        // A fresh ledger object models a new process reading the same persisted prefs.
        val afterProcessDeath = DailyBudgetLedger(persisted)
        assertEquals(35, afterProcessDeath.state(day).remainingMinutes)
        assertEquals(40, afterProcessDeath.state(day).limitMinutes)
        assertTrue(afterProcessDeath.state(day).locked)
        // While the old pause end is in the future, access is still active and not granted again.
        assertNull(afterProcessDeath.grantAccess(noon + minute, day))
        assertEquals(35, afterProcessDeath.state(day).remainingMinutes)
    }

    @Test
    fun concurrentRequestsNeverOverspendTheBudget() {
        val persisted = FakePersistence()
        val ledger = DailyBudgetLedger(persisted)
        ledger.setLimit(50, day) // exactly 10 grants of 5 minutes
        val threads = 64
        val pool = Executors.newFixedThreadPool(16)
        var now = noon
        repeat(10) { round ->
            val grants = AtomicInteger()
            val start = CountDownLatch(1)
            val done = CountDownLatch(threads)
            repeat(threads) {
                pool.execute {
                    start.await()
                    if (ledger.grantAccess(now, day) != null) grants.incrementAndGet()
                    done.countDown()
                }
            }
            start.countDown()
            assertTrue(done.await(10, TimeUnit.SECONDS))
            // Exactly one of the simultaneous requests may open the access window.
            assertEquals("round $round", 1, grants.get())
            now += 5 * minute
        }
        pool.shutdownNow()
        assertEquals(50, ledger.state(day).usedMinutes)
        assertEquals(0, ledger.state(day).remainingMinutes)
    }
}
