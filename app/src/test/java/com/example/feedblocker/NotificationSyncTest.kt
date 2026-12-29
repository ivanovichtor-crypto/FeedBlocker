package com.example.feedblocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationSyncTest {

    @Test
    fun android13PermissionIsRequiredBeforeSettingsStatesAreConsidered() {
        assertEquals(
            NotificationAccess.NeedsPermission,
            notificationAccess(
                permissionRequired = true,
                permissionGranted = false,
                appNotificationsEnabled = false,
                channelEnabled = false,
            ),
        )
        assertEquals(
            NotificationAccess.Ready,
            notificationAccess(
                permissionRequired = true,
                permissionGranted = true,
                appNotificationsEnabled = true,
                channelEnabled = true,
            ),
        )
    }

    @Test
    fun preAndroid13NeverNeedsRuntimePermission() {
        assertEquals(
            NotificationAccess.Ready,
            notificationAccess(
                permissionRequired = false,
                permissionGranted = false,
                appNotificationsEnabled = true,
                channelEnabled = true,
            ),
        )
    }

    @Test
    fun settingsOrChannelDisabledIsReportedEvenWhenPermissionIsGranted() {
        assertEquals(
            NotificationAccess.DisabledInSettings,
            notificationAccess(
                permissionRequired = true,
                permissionGranted = true,
                appNotificationsEnabled = false,
                channelEnabled = true,
            ),
        )
        assertEquals(
            NotificationAccess.DisabledInSettings,
            notificationAccess(
                permissionRequired = false,
                permissionGranted = true,
                appNotificationsEnabled = true,
                channelEnabled = false,
            ),
        )
    }

    @Test
    fun disabledServiceHasNoStatusNotificationRegardlessOfPauseOrBudget() {
        for (paused in listOf(false, true)) {
            for (exhausted in listOf(false, true)) {
                assertEquals(
                    StatusNotification.None,
                    statusNotification(serviceEnabled = false, paused = paused, budgetExhausted = exhausted),
                )
            }
        }
    }

    @Test
    fun enabledServiceShowsPausedStateWhileAPauseIsActive() {
        assertEquals(
            StatusNotification.Paused,
            statusNotification(serviceEnabled = true, paused = true, budgetExhausted = false),
        )
    }

    @Test
    fun exhaustedBudgetNeverGetsTheActivePauseAction() {
        assertEquals(
            StatusNotification.ActiveWithoutPause,
            statusNotification(serviceEnabled = true, paused = false, budgetExhausted = true),
        )
        assertEquals(
            StatusNotification.Active,
            statusNotification(serviceEnabled = true, paused = false, budgetExhausted = false),
        )
    }

    @Test
    fun everyServicePauseBudgetCombinationIsDeterministic() {
        val expected = mapOf(
            Triple(false, false, false) to StatusNotification.None,
            Triple(false, false, true) to StatusNotification.None,
            Triple(false, true, false) to StatusNotification.None,
            Triple(false, true, true) to StatusNotification.None,
            Triple(true, false, false) to StatusNotification.Active,
            Triple(true, false, true) to StatusNotification.ActiveWithoutPause,
            Triple(true, true, false) to StatusNotification.Paused,
            Triple(true, true, true) to StatusNotification.Paused,
        )
        for ((input, expectation) in expected) {
            val (service, paused, exhausted) = input
            assertEquals("$service/$paused/$exhausted", expectation, statusNotification(service, paused, exhausted))
        }
    }

    @Test
    fun noticeStringsExistInBothLocales() {
        val ru = readStrings("src/main/res/values/strings.xml")
        val en = readStrings("src/main/res/values-en/strings.xml")
        val keys = listOf(
            "notification_rationale_title", "notification_rationale_body",
            "notification_rationale_allow", "notification_rationale_not_now",
            "notification_denied_title", "notification_denied_body",
            "notification_denied_settings", "notification_denied_close",
            "notification_off_title", "notification_off_body",
            "notification_off_action", "notification_pause_unavailable",
        )
        for (key in keys) {
            assertTrue("ru $key", !ru[key].isNullOrBlank())
            assertTrue("en $key", !en[key].isNullOrBlank())
        }
        // Both locales must explain the same promise: blocking still works without notifications.
        assertTrue(en.getValue("notification_denied_body").contains("Blocking"))
        assertTrue(ru.getValue("notification_denied_body").contains("Блокировка"))
        assertFalse(en.getValue("notification_off_body").isBlank())
    }

    private fun readStrings(path: String): Map<String, String> {
        val file = listOf(java.io.File(path), java.io.File("app/$path")).firstOrNull { it.isFile }
            ?: error("Strings file not found: $path")
        val document = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).associate { index ->
            val element = nodes.item(index) as org.w3c.dom.Element
            element.getAttribute("name") to element.textContent
        }
    }
}
