package com.example.feedblocker

import androidx.compose.ui.graphics.Color
import com.example.feedblocker.ui.ProtectionState
import com.example.feedblocker.ui.ProtectionVisual
import com.example.feedblocker.ui.protectionState
import com.example.feedblocker.ui.protectionVisual
import com.example.feedblocker.ui.theme.DarkColors
import com.example.feedblocker.ui.theme.LightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class AccessibilityStatusTest {
    private val packageName = "com.example.feedblocker"
    private val serviceClass = "com.example.feedblocker.FeedBlockerAccessibilityService"
    private val shortComponent = "$packageName/.FeedBlockerAccessibilityService"
    private val fullComponent = "$packageName/$serviceClass"

    @Test
    fun disabledWhenAndroidReportsNoEnabledServices() {
        assertFalse(AccessibilityStatus.isEnabledService(null, packageName, serviceClass))
        assertFalse(AccessibilityStatus.isEnabledService("", packageName, serviceClass))
        assertFalse(AccessibilityStatus.isEnabledService("   ", packageName, serviceClass))
        assertFalse(
            AccessibilityStatus.isEnabledService(
                "com.other.app/com.other.app.OtherAccessibilityService",
                packageName,
                serviceClass,
            )
        )
    }

    @Test
    fun recognizesShortAndFullEnabledComponentNames() {
        assertTrue(AccessibilityStatus.isEnabledService(shortComponent, packageName, serviceClass))
        assertTrue(AccessibilityStatus.isEnabledService(fullComponent, packageName, serviceClass))
        assertTrue(
            AccessibilityStatus.isEnabledService(
                "com.other.app/.OtherService:$shortComponent",
                packageName,
                serviceClass,
            )
        )
    }

    @Test
    fun statusRefreshesWhenServiceIsEnabledAndThenDisabledExternally() {
        var enabledServices: String? = null
        assertFalse(AccessibilityStatus.isEnabledService(enabledServices, packageName, serviceClass))

        // Returning from Accessibility settings after enabling the service.
        enabledServices = "com.other.app/.OtherService:$fullComponent"
        assertTrue(AccessibilityStatus.isEnabledService(enabledServices, packageName, serviceClass))

        // Returning after disabling the service again.
        enabledServices = "com.other.app/.OtherService"
        assertFalse(AccessibilityStatus.isEnabledService(enabledServices, packageName, serviceClass))
    }

    @Test
    fun similarPackageOrClassNameDoesNotCountAsEnabled() {
        assertFalse(
            AccessibilityStatus.isEnabledService(
                "com.example.feedblocker.other/$serviceClass",
                packageName,
                serviceClass,
            )
        )
        assertFalse(
            AccessibilityStatus.isEnabledService(
                "$packageName/.FeedBlockerAccessibilityServiceExtra",
                packageName,
                serviceClass,
            )
        )
        assertFalse(
            AccessibilityStatus.isEnabledService(
                "$packageName.NewFeedBlockerAccessibilityService",
                packageName,
                serviceClass,
            )
        )
    }

    @Test
    fun disabledAndEnabledStatesMapToTerracottaAndMint() {
        assertEquals(ProtectionState.Off, protectionState(serviceEnabled = false, paused = false))
        assertEquals(ProtectionState.On, protectionState(serviceEnabled = true, paused = false))
        assertEquals(ProtectionState.Paused, protectionState(serviceEnabled = true, paused = true))

        assertEquals(ProtectionVisual.Terracotta, protectionVisual(ProtectionState.Off))
        assertEquals(ProtectionVisual.Mint, protectionVisual(ProtectionState.On))
        assertEquals(ProtectionVisual.Amber, protectionVisual(ProtectionState.Paused))

        assertEquals(Color(0xFF82E8C0), DarkColors.accent)
        assertEquals(Color(0xFFFFB59F), DarkColors.onOff)
        assertEquals(Color(0xFF0B6953), LightColors.accent)
        assertEquals(Color(0xFF93452F), LightColors.onOff)
    }

    @Test
    fun russianStatusStringsCoverDisabledAndActiveStates() {
        val strings = readStrings("src/main/res/values/strings.xml")
        assertEquals("Защита выключена", strings["protection_off_title"])
        assertEquals("Включите специальные возможности, чтобы начать", strings["protection_off_body"])
        assertEquals("Защита активна", strings["protection_on_title"])
        assertEquals("Ленты рекомендаций блокируются", strings["protection_on_body"])
    }

    @Test
    fun englishStatusStringsCoverDisabledAndActiveStates() {
        val strings = readStrings("src/main/res/values-en/strings.xml")
        assertEquals("Protection is off", strings["protection_off_title"])
        assertEquals("Enable accessibility to get started", strings["protection_off_body"])
        assertEquals("Protection is active", strings["protection_on_title"])
        assertEquals("Recommendation feeds are blocked", strings["protection_on_body"])
    }

    private fun readStrings(path: String): Map<String, String> {
        val file = listOf(File(path), File("app/$path")).firstOrNull { it.isFile }
            ?: error("Strings file not found: $path")
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).associate { index ->
            val element = nodes.item(index) as Element
            element.getAttribute("name") to element.textContent
        }
    }
}
