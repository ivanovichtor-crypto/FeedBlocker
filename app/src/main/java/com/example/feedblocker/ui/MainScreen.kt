package com.example.feedblocker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.feedblocker.DailyBudgetDay
import com.example.feedblocker.NotificationAccess
import com.example.feedblocker.ScreenTimeCounter
import com.example.feedblocker.ui.theme.FeedBlockerTheme
import com.example.feedblocker.ui.theme.FeedTokens
import java.time.LocalDate

/**
 * Home = masthead, actual protection state, the feed-time ledger, the daily budget, and access.
 * The budget card edits the persisted limit until the first grant, then shows the locked
 * summary. The only callbacks that change state are onLimitChange and onPauseClick, wired in
 * MainActivity to DailyBudgetStore and PauseController.
 */
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    pauseRemainingMs: Long,
    pauseTotalMs: Long,
    protection: ProtectionState,
    screenTime: ScreenTimeCounter.Snapshot,
    budget: DailyBudgetDay,
    notificationAccess: NotificationAccess = NotificationAccess.Ready,
    onLimitChange: (Int) -> Unit,
    onEnableServiceClick: () -> Unit,
    onOpenBatterySettingsClick: () -> Unit,
    onOpenAutoStartClick: () -> Unit,
    onOpenNotificationSettingsClick: () -> Unit = {},
    onPauseClick: () -> Unit,
) {
    HomeContent(
        modifier = modifier,
        pauseRemainingMs = pauseRemainingMs,
        pauseTotalMs = pauseTotalMs,
        protection = protection,
        screenTime = screenTime,
        budget = budget,
        notificationAccess = notificationAccess,
        onLimitChange = onLimitChange,
        onEnableServiceClick = onEnableServiceClick,
        onOpenBatterySettingsClick = onOpenBatterySettingsClick,
        onOpenAutoStartClick = onOpenAutoStartClick,
        onOpenNotificationSettingsClick = onOpenNotificationSettingsClick,
        onPauseClick = onPauseClick,
    )
}

@Composable
internal fun HomeContent(
    modifier: Modifier = Modifier,
    pauseRemainingMs: Long,
    pauseTotalMs: Long,
    protection: ProtectionState,
    screenTime: ScreenTimeCounter.Snapshot,
    budget: DailyBudgetDay,
    notificationAccess: NotificationAccess = NotificationAccess.Ready,
    onLimitChange: (Int) -> Unit,
    onEnableServiceClick: () -> Unit,
    onOpenBatterySettingsClick: () -> Unit,
    onOpenAutoStartClick: () -> Unit,
    onOpenNotificationSettingsClick: () -> Unit = {},
    onPauseClick: () -> Unit,
) {
    var showSetupHelp by rememberSaveable { mutableStateOf(false) }
    val colors = com.example.feedblocker.ui.theme.LocalFeedColors.current

    Box(modifier.fillMaxSize().background(colors.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 624.dp)
                    .padding(horizontal = FeedTokens.gutter)
                    .padding(top = 16.dp, bottom = 18.dp),
            ) {
                Masthead(onHelpClick = { showSetupHelp = true })
                Spacer(Modifier.height(22.dp))
                ProtectionStrip(state = protection)
                Spacer(Modifier.height(26.dp))
                if (notificationAccess != NotificationAccess.Ready) {
                    NotificationNotice(
                        access = notificationAccess,
                        onOpenSettings = onOpenNotificationSettingsClick,
                    )
                    Spacer(Modifier.height(18.dp))
                }
                UsageLedger(screenTime = screenTime)
                Spacer(Modifier.height(18.dp))
                BudgetPanel(budget = budget, protection = protection, onLimitChange = onLimitChange)
                Spacer(Modifier.height(26.dp))
                AccessControl(
                    remainingMillis = pauseRemainingMs,
                    pauseTotalMillis = pauseTotalMs,
                    budget = budget,
                    onPauseClick = onPauseClick,
                )
            }
        }
    }

    if (showSetupHelp) {
        SetupGuide(
            onDismiss = { showSetupHelp = false },
            onOpenAccessibility = onEnableServiceClick,
            onOpenAppSettings = onOpenBatterySettingsClick,
            onOpenAutoStart = onOpenAutoStartClick,
        )
    }
}

private val PreviewUsage = ScreenTimeCounter.Snapshot(
    dayMillis = 25 * 60_000L,
    weekMillis = 290 * 60_000L,
    monthMillis = 800 * 60_000L,
    yearMillis = 6_950 * 60_000L,
)

private val PreviewDate: LocalDate = LocalDate.of(2026, 1, 1)

/** Render symmetric states with the intended theme, including in host screenshot tests. */
@Composable
private fun ScreenPreview(
    dark: Boolean,
    protection: ProtectionState = ProtectionState.On,
    time: ScreenTimeCounter.Snapshot = PreviewUsage,
    pause: Long = 0L,
    budget: DailyBudgetDay = DailyBudgetDay(date = PreviewDate),
) {
    FeedBlockerTheme(darkTheme = dark) {
        androidx.compose.material3.Surface(color = com.example.feedblocker.ui.theme.LocalFeedColors.current.background) {
            HomeContent(
                modifier = Modifier.fillMaxSize(),
                pauseRemainingMs = pause,
                pauseTotalMs = 5 * 60_000L,
                protection = protection,
                screenTime = time,
                budget = budget,
                onLimitChange = {},
                onEnableServiceClick = {},
                onOpenBatterySettingsClick = {},
                onOpenAutoStartClick = {},
                onOpenNotificationSettingsClick = {},
                onPauseClick = {},
            )
        }
    }
}

@Preview(locale = "ru", name = "Home • Dark • editable", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 1150)
@Composable
private fun HomeDarkPreview() = ScreenPreview(dark = true)

@Preview(locale = "en", name = "Home • Light • editable", showBackground = true, backgroundColor = 0xFFF3F6EF, widthDp = 360, heightDp = 1150)
@Composable
private fun HomeLightEnPreview() = ScreenPreview(dark = false)

@Preview(locale = "ru", name = "Protection off • Small phone", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 320, heightDp = 568)
@Composable
private fun HomeSmallOffPreview() = ScreenPreview(
    dark = true, protection = ProtectionState.Off,
    time = ScreenTimeCounter.Snapshot(0L, 0L, 0L, 0L),
)

@Preview(locale = "ru", name = "Paused • Large text", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 1040, fontScale = 1.6f)
@Composable
private fun HomePausedLargePreview() = ScreenPreview(
    dark = true,
    protection = ProtectionState.Paused,
    pause = 3 * 60_000L,
    budget = DailyBudgetDay(date = PreviewDate, limitMinutes = 60, usedMinutes = 10, locked = true),
)

@Preview(locale = "ru", name = "Budget • Locked • Dark", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 700)
@Composable
private fun BudgetLockedPreview() {
    FeedBlockerTheme(darkTheme = true) {
        BudgetPanel(budget = DailyBudgetDay(date = PreviewDate, limitMinutes = 60, usedMinutes = 10, locked = true), protection = ProtectionState.On, onLimitChange = {})
    }
}

@Preview(locale = "ru", name = "Budget • Partial • Light", showBackground = true, backgroundColor = 0xFFF3F6EF, widthDp = 360, heightDp = 700)
@Composable
private fun BudgetNearPreview() {
    FeedBlockerTheme(darkTheme = false) {
        BudgetPanel(budget = DailyBudgetDay(date = PreviewDate, limitMinutes = 60, usedMinutes = 55, locked = true), protection = ProtectionState.On, onLimitChange = {})
    }
}

@Preview(locale = "ru", name = "Budget • Exhausted", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 700)
@Composable
private fun BudgetExhaustedPreview() {
    FeedBlockerTheme(darkTheme = true) {
        BudgetPanel(budget = DailyBudgetDay(date = PreviewDate, limitMinutes = 60, usedMinutes = 60, locked = true), protection = ProtectionState.On, onLimitChange = {})
    }
}

@Preview(locale = "en", name = "Budget • Zero limit • Light", showBackground = true, backgroundColor = 0xFFF3F6EF, widthDp = 360, heightDp = 700)
@Composable
private fun BudgetZeroPreview() {
    FeedBlockerTheme(darkTheme = false) {
        BudgetPanel(budget = DailyBudgetDay(date = PreviewDate, limitMinutes = 0), protection = ProtectionState.On, onLimitChange = {})
    }
}
