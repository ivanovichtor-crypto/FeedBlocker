package com.example.feedblocker

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.feedblocker.ui.MainScreen
import com.example.feedblocker.ui.protectionState
import com.example.feedblocker.ui.theme.FeedBlockerTheme
import com.example.feedblocker.ui.NotificationDisabledDialog
import com.example.feedblocker.ui.NotificationRationaleDialog
import kotlinx.coroutines.delay

/**
 * Ручного вкл/выкл больше нет: защита работает всегда, пока включён
 * сервис доступности. Единственное временное исключение — пауза на
 * 5 минут, которая запускается одним действием (PauseController.start):
 * ставит паузу и добавляет ровно 5 минут к счётчику экранного времени.
 * Снять паузу вручную нельзя — она заканчивается сама.
 */
class MainActivity : ComponentActivity() {

    private var serviceEnabled by mutableStateOf(false)
    private var pauseRemainingMs by mutableLongStateOf(0L)
    private var pauseTotalMs by mutableLongStateOf(PauseController.DURATION_MS)
    private var budget by mutableStateOf(DailyBudgetDay(date = java.time.LocalDate.now()))
    private var notificationAccess by mutableStateOf(NotificationAccess.Ready)
    private var showNotificationRationale by mutableStateOf(false)
    private var showNotificationDisabled by mutableStateOf(false)
    private var screenTime by mutableStateOf(
        ScreenTimeCounter.Snapshot(dayMillis = 0L, weekMillis = 0L, monthMillis = 0L, yearMillis = 0L)
    )

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshStatus()
        NotificationSync.sync(this)
        if (!granted) showNotificationDisabled = true
    }

    /** Setup is entering Accessibility settings; ask for notifications when we come back. */
    private var askForNotificationsOnReturn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.createNotificationChannel(this)
        refreshStatus()
        if (notificationAccess == NotificationAccess.NeedsPermission &&
            !PrefsHelper.wasNotificationPermissionAsked(this)
        ) {
            showNotificationRationale = true
        }

        setContent {
            FeedBlockerTheme(darkTheme = isSystemInDarkTheme()) {
                LaunchedEffect(Unit) {
                    while (true) {
                        pauseRemainingMs = PrefsHelper.remainingPauseMillis(this@MainActivity)
                        pauseTotalMs = PrefsHelper.getPauseTotalMillis(this@MainActivity)
                        // Also rolls over to the default budget at the local midnight.
                        budget = DailyBudgetStore.state(this@MainActivity)
                        // Чтение снимка заодно применяет строгие сбросы
                        // периодов: ровно в 0:00 ночью — день, в ночь
                        // вс→пн — неделя, 1-го числа — месяц, 1 января — год.
                        screenTime = ScreenTimeCounter.snapshot(this@MainActivity)
                        delay(1000)
                    }
                }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
                ) { innerPadding ->
                    MainScreen(
                        modifier = Modifier.padding(innerPadding),
                        pauseRemainingMs = pauseRemainingMs,
                        // The app is always intended to protect; pause only overrides an enabled service.
                        protection = protectionState(serviceEnabled, pauseRemainingMs > 0L),
                        screenTime = screenTime,
                        budget = budget,
                        notificationAccess = notificationAccess,
                        pauseTotalMs = pauseTotalMs,
                        onLimitChange = { minutes ->
                            DailyBudgetStore.setLimit(this, minutes)
                            budget = DailyBudgetStore.state(this)
                            NotificationSync.sync(this)
                        },
                        onEnableServiceClick = {
                            askForNotificationsOnReturn =
                                notificationAccess == NotificationAccess.NeedsPermission
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        onOpenBatterySettingsClick = {
                            startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", packageName, null)
                                )
                            )
                        },
                        onOpenAutoStartClick = {
                            if (!AutoStartHelper.open(this)) {
                                startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", packageName, null)
                                    )
                                )
                            }
                        },
                        onOpenNotificationSettingsClick = { openNotificationSettings() },
                        onPauseClick = {
                            // Grants 5 minutes, or less near the end of the daily budget.
                            // A null grant (no budget, or access already open) changes nothing.
                            PauseController.start(this)
                            pauseRemainingMs = PrefsHelper.remainingPauseMillis(this)
                            pauseTotalMs = PrefsHelper.getPauseTotalMillis(this)
                            budget = DailyBudgetStore.state(this)
                            screenTime = ScreenTimeCounter.snapshot(this)
                        }
                    )
                }
                if (showNotificationRationale) {
                    NotificationRationaleDialog(
                        onAllow = {
                            showNotificationRationale = false
                            PrefsHelper.markNotificationPermissionAsked(this@MainActivity)
                            requestNotificationPermissionIfNeeded()
                        },
                        onDismiss = {
                            showNotificationRationale = false
                            PrefsHelper.markNotificationPermissionAsked(this@MainActivity)
                        },
                    )
                }
                if (showNotificationDisabled) {
                    NotificationDisabledDialog(
                        onOpenSettings = {
                            showNotificationDisabled = false
                            openNotificationSettings()
                        },
                        onDismiss = { showNotificationDisabled = false },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        if (askForNotificationsOnReturn) {
            askForNotificationsOnReturn = false
            // The service is now enabled in system setup; ask for notifications at this point,
            // once per install, with the rationale (setup step three).
            if (notificationAccess == NotificationAccess.NeedsPermission &&
                !PrefsHelper.wasNotificationPermissionAsked(this)
            ) {
                showNotificationRationale = true
            }
        }
        // Reconciles notification (paused/active/no pause action on exhausted budget) and the
        // pause-end alarm with the persisted state after returning from system settings.
        NotificationSync.sync(this)
    }

    private fun refreshStatus() {
        serviceEnabled = AccessibilityStatus.isEnabled(this)
        pauseRemainingMs = PrefsHelper.remainingPauseMillis(this)
        pauseTotalMs = PrefsHelper.getPauseTotalMillis(this)
        budget = DailyBudgetStore.state(this)
        notificationAccess = NotificationHelper.access(this)
        screenTime = ScreenTimeCounter.snapshot(this)
    }

    private fun openNotificationSettings() {
        try {
            startActivity(NotificationHelper.notificationSettingsIntent(this))
        } catch (_: android.content.ActivityNotFoundException) {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)
                )
            )
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            NotificationHelper.access(this) == NotificationAccess.NeedsPermission
        ) {
            requestNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
