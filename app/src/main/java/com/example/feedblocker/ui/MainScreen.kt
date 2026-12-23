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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.feedblocker.ScreenTimeCounter
import com.example.feedblocker.ui.theme.FeedBlockerTheme
import com.example.feedblocker.ui.theme.FeedTokens
import com.example.feedblocker.ui.theme.LocalFeedColors

/**
 * Home = masthead, actual protection state, the feed-time ledger, and access control.
 * The daily budget is an informational, explicitly planned feature; a disabled or empty
 * preview never masquerades as a configured limit. The only callback on this screen which
 * changes state is onPauseClick, wired to the existing PauseController in MainActivity.
 */
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    pauseRemainingMs: Long,
    protection: ProtectionState,
    screenTime: ScreenTimeCounter.Snapshot,
    onEnableServiceClick: () -> Unit,
    onOpenBatterySettingsClick: () -> Unit,
    onOpenAutoStartClick: () -> Unit,
    onPauseClick: () -> Unit,
) {
    HomeContent(
        modifier = modifier,
        pauseRemainingMs = pauseRemainingMs,
        protection = protection,
        screenTime = screenTime,
        onEnableServiceClick = onEnableServiceClick,
        onOpenBatterySettingsClick = onOpenBatterySettingsClick,
        onOpenAutoStartClick = onOpenAutoStartClick,
        onPauseClick = onPauseClick,
    )
}

/**
 * Internal seam for previewing proposed budget states. Production [MainScreen] never supplies
 * a configured budget: the shipped screen always uses the honest, informational placeholder.
 */
@Composable
internal fun HomeContent(
    modifier: Modifier = Modifier,
    pauseRemainingMs: Long,
    protection: ProtectionState,
    screenTime: ScreenTimeCounter.Snapshot,
    onEnableServiceClick: () -> Unit,
    onOpenBatterySettingsClick: () -> Unit,
    onOpenAutoStartClick: () -> Unit,
    onPauseClick: () -> Unit,
    budgetPreview: BudgetPreview = BudgetPreview.NotConfigured,
) {
    var showSetupHelp by rememberSaveable { mutableStateOf(false) }
    val colors = LocalFeedColors.current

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
                UsageLedger(screenTime = screenTime)
                Spacer(Modifier.height(18.dp))
                BudgetPanel(preview = budgetPreview)
                Spacer(Modifier.height(26.dp))
                AccessControl(
                    remainingMillis = pauseRemainingMs,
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

/** Render symmetric states with the intended theme, including in host screenshot tests. */
@Composable
private fun ScreenPreview(
    dark: Boolean,
    protection: ProtectionState = ProtectionState.On,
    time: ScreenTimeCounter.Snapshot = PreviewUsage,
    pause: Long = 0L,
    budget: BudgetPreview = BudgetPreview.NotConfigured,
) {
    FeedBlockerTheme(darkTheme = dark) {
        androidx.compose.material3.Surface(color = com.example.feedblocker.ui.theme.LocalFeedColors.current.background) {
            HomeContent(
                modifier = Modifier.fillMaxSize(),
                pauseRemainingMs = pause,
                protection = protection,
                screenTime = time,
                onEnableServiceClick = {},
                onOpenBatterySettingsClick = {},
                onOpenAutoStartClick = {},
                onPauseClick = {},
                budgetPreview = budget,
            )
        }
    }
}

/** Preview-only demos of the future budget contract. Never passed a configured budget in prod. */
@Preview(locale = "ru", name = "Home • Dark", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 1100)
@Composable
private fun HomeDarkPreview() = ScreenPreview(dark = true)

@Preview(locale = "ru", name = "Home • Light", showBackground = true, backgroundColor = 0xFFF3F6EF, widthDp = 360, heightDp = 1100)
@Composable
private fun HomeLightPreview() = ScreenPreview(dark = false)

@Preview(locale = "ru", name = "Protection off • Small phone", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 320, heightDp = 568)
@Composable
private fun HomeSmallOffPreview() = ScreenPreview(
    dark = true, protection = ProtectionState.Off,
    time = ScreenTimeCounter.Snapshot(0L, 0L, 0L, 0L),
)

@Preview(locale = "ru", name = "Paused • Large text", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 1040, fontScale = 1.6f)
@Composable
private fun HomePausedLargePreview() = ScreenPreview(
    dark = true, protection = ProtectionState.Paused, pause = 272_000L,
)

@Preview(locale = "ru", name = "Future budget • Remaining", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 1150)
@Composable
private fun FutureBudgetRemainingPreview() = ScreenPreview(
    dark = true, budget = BudgetPreview.Configured(limitMinutes = 20, usedMinutes = 5),
)

@Preview(locale = "ru", name = "Future budget • Nearly exhausted", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 1150)
@Composable
private fun FutureBudgetLowPreview() {
    FeedBlockerTheme(darkTheme = true) {
        BudgetPanel(BudgetPreview.Configured(limitMinutes = 20, usedMinutes = 18))
    }
}

@Preview(locale = "ru", name = "Future budget • Exhausted", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 480)
@Composable
private fun FutureBudgetExhaustedPreview() {
    FeedBlockerTheme(darkTheme = true) {
        BudgetPanel(BudgetPreview.Configured(limitMinutes = 20, usedMinutes = 20))
    }
}

@Preview(locale = "ru", name = "Future budget • Daily reset", showBackground = true, backgroundColor = 0xFF09120F, widthDp = 360, heightDp = 480)
@Composable
private fun FutureBudgetResetPreview() {
    FeedBlockerTheme(darkTheme = true) {
        BudgetPanel(BudgetPreview.Configured(limitMinutes = 20, usedMinutes = 0, reset = true))
    }
}

@Preview(name = "Future budget • English light", locale = "en", showBackground = true, backgroundColor = 0xFFF3F6EF, widthDp = 360, heightDp = 520)
@Composable
private fun FutureBudgetEnglishPreview() {
    FeedBlockerTheme(darkTheme = false) {
        BudgetPanel(BudgetPreview.Configured(limitMinutes = 45, usedMinutes = 10))
    }
}
