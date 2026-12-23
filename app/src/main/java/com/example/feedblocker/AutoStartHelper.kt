package com.example.feedblocker

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.StringRes

/**
 * У чистого Android нет единого системного экрана "Автозапуск" —
 * у каждого производителя он свой, в отдельном системном приложении.
 * Здесь — известные экраны для основных вендоров; если ни один не
 * нашёлся (или это "чистый" Android/Pixel), просто открываем страницу
 * приложения в настройках как разумный запасной вариант.
 */
object AutoStartHelper {

    /** Пытается открыть экран управления автозапуском. true — если удалось. */
    fun open(context: Context): Boolean {
        for ((pkg, activity) in KNOWN_SCREENS) {
            try {
                val intent = Intent().apply {
                    component = android.content.ComponentName(pkg, activity)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // У этого производителя другой пакет/версия — пробуем следующий.
            } catch (_: Exception) {
                // Экран есть, но открыть не вышло (например, требует другие extra) — пробуем дальше.
            }
        }
        return false
    }

    /**
     * UI copy stays in the default and English resources. This helper only selects a resource
     * for the current manufacturer; it has no dependency on AccessibilityService recognition.
     */
    @StringRes
    fun hintResourceForManufacturer(manufacturer: String = Build.MANUFACTURER): Int {
        val maker = manufacturer.lowercase(java.util.Locale.ROOT)
        return when {
            maker.contains("xiaomi") -> R.string.manufacturer_xiaomi
            maker.contains("huawei") || maker.contains("honor") -> R.string.manufacturer_huawei
            maker.contains("oppo") || maker.contains("realme") || maker.contains("oneplus") -> R.string.manufacturer_oppo
            maker.contains("vivo") -> R.string.manufacturer_vivo
            maker.contains("meizu") -> R.string.manufacturer_meizu
            maker.contains("samsung") -> R.string.manufacturer_samsung
            else -> R.string.manufacturer_generic
        }
    }

    private val KNOWN_SCREENS = listOf(
        // Xiaomi / MIUI / HyperOS
        "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
        // Huawei
        "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        "com.huawei.systemmanager" to "com.huawei.systemmanager.optimize.process.ProtectActivity",
        // Honor (после разделения с Huawei)
        "com.hihonor.systemmanager" to "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        // Oppo / Realme / OnePlus (ColorOS)
        "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
        "com.coloros.safecenter" to "com.coloros.safecenter.startupapp.StartupAppListActivity",
        "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
        // Vivo / iQOO
        "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
        "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
        // Meizu
        "com.meizu.safe" to "com.meizu.safe.permission.SmartBGActivity",
        // Asus
        "com.asus.mobilemanager" to "com.asus.mobilemanager.autostart.AutoStartActivity",
        // Letv
        "com.letv.android.letvsafe" to "com.letv.android.letvsafe.AutobootManageActivity"
    )
}
