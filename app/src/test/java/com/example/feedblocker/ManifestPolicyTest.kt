package com.example.feedblocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Regression checks for the privacy/isolation configuration shipped in the release manifest. */
class ManifestPolicyTest {

    private val androidNamespace = "http://schemas.android.com/apk/res/android"

    private fun document(path: String) =
        DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder()
            .parse(listOf(File(path), File("app/$path")).first { it.isFile })

    private fun Element.android(name: String): String = getAttributeNS(androidNamespace, name)

    private fun manifest(): Element = document("src/main/AndroidManifest.xml").documentElement
    private fun application(): Element =
        manifest().getElementsByTagName("application").item(0) as Element

    @Test
    fun backupIsDisabledAndBothRuleSetsAreReferenced() {
        val app = application()
        assertEquals("false", app.android("allowBackup"))
        assertEquals("@xml/backup_rules", app.android("fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", app.android("dataExtractionRules"))
        assertFalse(app.android("restoreAnyVersion").isNotEmpty())
    }

    @Test
    fun legacyBackupExcludesEveryDataDomain() {
        val root = document("src/main/res/xml/backup_rules.xml").documentElement
        assertEquals("full-backup-content", root.tagName)
        val excludes = root.getElementsByTagName("exclude")
        val domains = (0 until excludes.length).map { (excludes.item(it) as Element).getAttribute("domain") }
        assertEquals(DATA_DOMAINS.toSet(), domains.toSet())
        assertEquals(0, root.getElementsByTagName("include").length)
        for (i in 0 until excludes.length) {
            assertEquals(".", (excludes.item(i) as Element).getAttribute("path"))
        }
    }

    @Test
    fun cloudBackupAndDeviceTransferExcludeEveryDataDomain() {
        val root = document("src/main/res/xml/data_extraction_rules.xml").documentElement
        assertEquals("data-extraction-rules", root.tagName)
        for (sectionName in listOf("cloud-backup", "device-transfer")) {
            val sections = root.getElementsByTagName(sectionName)
            assertEquals(1, sections.length)
            val section = sections.item(0) as Element
            val excludes = section.getElementsByTagName("exclude")
            val domains = (0 until excludes.length).map { (excludes.item(it) as Element).getAttribute("domain") }
            assertEquals("$sectionName domains", DATA_DOMAINS.toSet(), domains.toSet())
            assertEquals("$sectionName includes", 0, section.getElementsByTagName("include").length)
            for (i in 0 until excludes.length) {
                assertEquals(".", (excludes.item(i) as Element).getAttribute("path"))
            }
        }
    }

    @Test
    fun bootReceiverIsNotExportedAndOnlyListensToBootCompleted() {
        val receivers = manifest().getElementsByTagName("receiver")
        var boot: Element? = null
        for (i in 0 until receivers.length) {
            val receiver = receivers.item(i) as Element
            if (receiver.android("name") == ".BootReceiver") boot = receiver
        }
        assertNotNull("BootReceiver declared", boot)
        assertEquals("false", boot!!.android("exported"))
        val actions = boot.getElementsByTagName("action")
        val names = (0 until actions.length).map { (actions.item(it) as Element).android("name") }
        assertEquals(listOf("android.intent.action.BOOT_COMPLETED"), names)
    }

    @Test
    fun permissionsAreOnlyTheExpectedOnesAndNoInternet() {
        val permissions = manifest().getElementsByTagName("uses-permission")
        val names = (0 until permissions.length).map { (permissions.item(it) as Element).android("name") }
        assertEquals(
            setOf("android.permission.POST_NOTIFICATIONS", "android.permission.RECEIVE_BOOT_COMPLETED"),
            names.toSet(),
        )
        assertFalse(names.any { it.contains("INTERNET") || it.contains("NETWORK") })
    }

    @Test
    fun accessibilityConfigDropsInteractiveWindowsAndIsNotMarkedAsAnAssistiveTool() {
        val root = document("src/main/res/xml/accessibility_service_config.xml").documentElement
        val flags = root.android("accessibilityFlags").split("|")
        assertTrue("view IDs are still reported", flags.contains("flagReportViewIds"))
        assertFalse("no getWindows() usage, so no interactive windows", flags.contains("flagRetrieveInteractiveWindows"))
        assertEquals("true", root.android("canRetrieveWindowContent"))
        assertEquals(
            "com.zhiliaoapp.musically,com.google.android.youtube",
            root.android("packageNames"),
        )
        val meta = root.getElementsByTagName("meta-data")
        for (i in 0 until meta.length) {
            assertFalse(
                (meta.item(i) as Element).android("name") == "android.accessibilityservice.isAccessibilityTool",
            )
        }
        // The raw file must not keep the misleading claim either.
        val text = File("src/main/res/xml/accessibility_service_config.xml")
            .takeIf { it.isFile }
            ?: File("app/src/main/res/xml/accessibility_service_config.xml")
        assertFalse(text.readText().contains("isAccessibilityTool\""))
    }

    @Test
    fun serviceIsBindGuardedAndNotExported() {
        val services = manifest().getElementsByTagName("service")
        val service = (0 until services.length)
            .map { services.item(it) as Element }
            .single { it.android("name") == ".FeedBlockerAccessibilityService" }
        assertEquals("android.permission.BIND_ACCESSIBILITY_SERVICE", service.android("permission"))
        assertEquals("false", service.android("exported"))
    }

    @Test
    fun onlyMainActivityIsExported() {
        val exported = mutableListOf<String>()
        val activity = manifest().getElementsByTagName("activity")
        for (i in 0 until activity.length) {
            val a = activity.item(i) as Element
            if (a.android("exported") == "true") exported += a.android("name")
        }
        val others = listOf("service", "receiver", "provider")
        for (tag in others) {
            val nodes = manifest().getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val n = nodes.item(i) as Element
                assertFalse("$tag must not be exported", n.android("exported") == "true")
            }
        }
        assertEquals(listOf(".MainActivity"), exported)
        val meta = manifest().getElementsByTagName("provider")
        assertEquals(0, meta.length)
        assertNull(manifest().getElementsByTagName("uses-permission-sdk-23").item(0))
    }

    private companion object {
        val DATA_DOMAINS = listOf(
            "root", "file", "database", "sharedpref", "external",
            "device_root", "device_file", "device_database", "device_sharedpref",
        )
    }
}
