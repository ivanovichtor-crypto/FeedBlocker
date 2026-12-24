package com.example.feedblocker

import android.content.Context
import android.provider.Settings

/**
 * Проверка, включена ли наша AccessibilityService в системных настройках.
 * Раньше эта же логика была продублирована в MainActivity и требовалась
 * ещё и в BootReceiver — вынесена сюда, чтобы не разъезжаться в двух местах.
 */
object AccessibilityStatus {
    fun isEnabled(context: Context): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        return isEnabledService(
            enabledServices = enabledServices,
            packageName = context.packageName,
            serviceClassName = FeedBlockerAccessibilityService::class.java.name,
        )
    }

    /**
     * Android stores enabled accessibility services as a colon-separated list of component
     * names. Depending on the system/app version an entry can be either
     * `package/.Service` or `package/package.Service`, so compare the resolved component
     * instead of looking for one hard-coded short form.
     */
    internal fun isEnabledService(
        enabledServices: String?,
        packageName: String,
        serviceClassName: String,
    ): Boolean {
        if (enabledServices.isNullOrBlank()) return false
        return enabledServices
            .split(':')
            .any { entry -> matchesComponent(entry.trim(), packageName, serviceClassName) }
    }

    private fun matchesComponent(
        entry: String,
        packageName: String,
        serviceClassName: String,
    ): Boolean {
        val separator = entry.indexOf('/')
        if (separator <= 0 || separator != entry.lastIndexOf('/') || separator == entry.lastIndex) {
            return false
        }
        val entryPackage = entry.substring(0, separator).trim()
        if (entryPackage != packageName) return false

        val entryClass = entry.substring(separator + 1).trim()
        val resolvedClass = when {
            entryClass.startsWith(".") -> entryPackage + entryClass
            entryClass.contains('.') -> entryClass
            else -> "$entryPackage.$entryClass"
        }
        return resolvedClass == serviceClassName
    }
}
