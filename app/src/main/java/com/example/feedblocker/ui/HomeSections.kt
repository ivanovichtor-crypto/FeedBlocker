package com.example.feedblocker.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.stateDescription
import com.example.feedblocker.DailyBudgetDay
import com.example.feedblocker.DailyBudgetRules
import kotlin.math.roundToInt
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feedblocker.R
import com.example.feedblocker.ScreenTimeCounter
import com.example.feedblocker.ui.theme.FeedTokens
import com.example.feedblocker.ui.theme.LocalFeedColors

/** Whether the accessibility service is enabled is supplied by the activity, not inferred in UI. */
enum class ProtectionState { Off, On, Paused }

internal fun protectionState(serviceEnabled: Boolean, paused: Boolean): ProtectionState = when {
    !serviceEnabled -> ProtectionState.Off
    paused -> ProtectionState.Paused
    else -> ProtectionState.On
}

internal enum class ProtectionVisual { Mint, Amber, Terracotta }

internal fun protectionVisual(state: ProtectionState): ProtectionVisual = when (state) {
    ProtectionState.On -> ProtectionVisual.Mint
    ProtectionState.Paused -> ProtectionVisual.Amber
    ProtectionState.Off -> ProtectionVisual.Terracotta
}

/** "Nearly exhausted": at most five minutes or five percent remains, and some budget is left. */
internal fun DailyBudgetDay.isNearlyExhausted(): Boolean =
    !isExhausted && (remainingMinutes <= 5 || remainingMinutes.toLong() * 20 <= limitMinutes.toLong())

@Composable
fun Masthead(onHelpClick: () -> Unit, modifier: Modifier = Modifier) {
    val compactHelp = LocalDensity.current.fontScale >= 1.3f
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FeedMark(modifier = Modifier.padding(end = 6.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = LocalFeedColors.current.textPrimary,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 23.sp),
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodySmall,
                color = LocalFeedColors.current.textSecondary,
                modifier = Modifier.padding(start = 38.dp),
            )
        }
        val description = stringResource(R.string.help_button_description)
        Surface(
            onClick = onHelpClick,
            modifier = Modifier
                .heightIn(min = 56.dp)
                .widthIn(min = 56.dp)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                },
            shape = RoundedCornerShape(18.dp),
            color = LocalFeedColors.current.accentSoft,
        ) {
            if (compactHelp) {
                // Large system fonts: keep the target and accessible name, leave room for the wordmark.
                Box(Modifier.padding(17.dp)) { HelpGlyph() }
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HelpGlyph()
                    Text(
                        text = stringResource(R.string.help_button),
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalFeedColors.current.accent,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
fun ProtectionStrip(state: ProtectionState, modifier: Modifier = Modifier) {
    val colors = LocalFeedColors.current
    val visual = protectionVisual(state)
    val tint = when (visual) {
        ProtectionVisual.Mint -> colors.accent
        ProtectionVisual.Amber -> colors.onPaused
        ProtectionVisual.Terracotta -> colors.onOff
    }
    val container = when (visual) {
        ProtectionVisual.Mint -> colors.accentSoft.copy(alpha = 0.60f)
        ProtectionVisual.Amber -> colors.pausedContainer
        ProtectionVisual.Terracotta -> colors.offContainer
    }
    val title = stringResource(when (state) {
        ProtectionState.On -> R.string.protection_on_title
        ProtectionState.Paused -> R.string.protection_paused_title
        ProtectionState.Off -> R.string.protection_off_title
    })
    val body = stringResource(when (state) {
        ProtectionState.On -> R.string.protection_on_body
        ProtectionState.Paused -> R.string.protection_paused_body
        ProtectionState.Off -> R.string.protection_off_body
    })
    Surface(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(20.dp),
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusDot(color = tint)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        }
    }
}

/**
 * Today is a large editorial number; the longer intervals use horizontal measures on a shared
 * linear scale. The three stored period totals remain distinct: no daily history is fabricated.
 * The display window is 0–50 hours, with a zero value drawn as an empty track; that makes every
 * saved total visible without normalizing each bar to 100%, or implying a goal.
 */
@Composable
fun UsageLedger(
    screenTime: ScreenTimeCounter.Snapshot,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFeedColors.current
    val today = durationParts(screenTime.dayMillis)
    val todayDescription = stringResource(R.string.stat_today_accessibility, today.spoken)
    FeedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = FeedTokens.cardPadding, vertical = 24.dp)) {
            Text(
                text = stringResource(R.string.stat_today_label),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
                    contentDescription = todayDescription
                    liveRegion = LiveRegionMode.Polite
                    heading()
                },
                verticalAlignment = Alignment.Bottom,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.align(Alignment.BottomStart)) {
                        Text(
                            text = today.value,
                            style = MaterialTheme.typography.displayLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = 72.sp),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = today.unit,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 10.dp, bottom = 12.dp),
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.feed_time_note),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 6.dp),
            )
            Rule(Modifier.padding(top = 24.dp, bottom = 20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(17.dp)) {
                PeriodMetric(R.string.period_week, screenTime.weekMillis, order = 0)
                PeriodMetric(R.string.period_month, screenTime.monthMillis, order = 1)
                PeriodMetric(R.string.period_year, screenTime.yearMillis, order = 2)
            }
        }
    }
}

@Composable
private fun PeriodMetric(@StringRes label: Int, millis: Long, order: Int) {
    val colors = LocalFeedColors.current
    val name = stringResource(label)
    val value = compactDuration(millis)
    val spoken = periodSpoken(name, millis)
    // Shared linear display window. It is a presentation floor, not a target or a daily budget.
    val fraction = (millis / 180_000_000f).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken },
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 15.sp),
            )
        }
        Spacer(Modifier.height(10.dp))
        ProportionBar(
            fraction = fraction,
            description = null,
            height = 5,
            order = order + 1,
            trackColor = colors.track.copy(alpha = 0.78f),
            fillColor = if (order == 0) colors.accent else colors.textSecondary.copy(alpha = 0.72f),
        )
    }
}

/**
 * The daily-budget card. Before the first grant it edits the persisted limit; afterwards the
 * slider is replaced by a locked summary. Every action is supplied by the activity and writes
 * through DailyBudgetStore; nothing here keeps its own copy of the budget.
 */
@Composable
fun BudgetPanel(
    budget: DailyBudgetDay,
    protection: ProtectionState,
    onLimitChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFeedColors.current
    val limit = budget.limitMinutes
    val exhausted = budget.isExhausted
    FeedCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = if (exhausted) colors.offContainer else colors.surface,
        borderColor = if (exhausted) colors.onOff.copy(alpha = 0.42f) else colors.rule.copy(alpha = 0.75f),
    ) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 22.dp)) {
            Text(
                stringResource(R.string.budget_label),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.budget_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.budget_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(20.dp))
            if (budget.locked) {
                LockedBudget(budget, protection)
            } else {
                BudgetLimitSlider(
                    selectedMinutes = limit,
                    onSelect = onLimitChange,
                )
                if (limit == 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.budget_zero_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPaused,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.budget_edit_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun BudgetLimitSlider(selectedMinutes: Int, onSelect: (Int) -> Unit) {
    val colors = LocalFeedColors.current
    val valueLabel = durationParts(selectedMinutes.toLong() * 60_000L)
    val description = stringResource(R.string.budget_accessible)
    // The caller already holds the authoritative value; the local copy only keeps a drag fluid
    // and is snapped to the 5-minute steps before it is persisted.
    var draggingMinutes by remember(selectedMinutes) { mutableIntStateOf(selectedMinutes) }
    Column {
        Text(
            text = valueLabel.spoken,
            style = MaterialTheme.typography.displayMedium,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = 48.sp),
            modifier = Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
            },
        )
        Spacer(Modifier.height(12.dp))
        Slider(
            value = draggingMinutes.toFloat(),
            onValueChange = { draggingMinutes = snapLimit(it) },
            onValueChangeFinished = { onSelect(draggingMinutes) },
            valueRange = DailyBudgetRules.MIN_LIMIT_MINUTES.toFloat()..DailyBudgetRules.MAX_LIMIT_MINUTES.toFloat(),
            steps = DailyBudgetRules.LIMIT_VALUES.size - 2,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FeedTokens.touchTarget)
                .semantics {
                    contentDescription = description
                    stateDescription = valueLabel.spoken
                },
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.track,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("0", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Text(
                stringResource(R.string.budget_max_label),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
        }
    }
}

/** Snap an arbitrary slider position to the nearest valid step (clamped to the valid range). */
internal fun snapLimit(value: Float): Int =
    (value / DailyBudgetRules.STEP_MINUTES).roundToInt() * DailyBudgetRules.STEP_MINUTES

@Composable
private fun LockedBudget(budget: DailyBudgetDay, protection: ProtectionState) {
    val colors = LocalFeedColors.current
    val limitLabel = durationParts(budget.limitMinutes.toLong() * 60_000L)
    val usedLabel = durationParts(budget.usedMinutes.toLong() * 60_000L)
    val remainingLabel = durationParts(budget.remainingMinutes.toLong() * 60_000L)
    val exhausted = budget.isExhausted
    val almost = budget.isNearlyExhausted()
    val usedAmount = stringResource(
        R.string.budget_used_of_limit,
        usedLabel.value + " " + usedLabel.unit,
        limitLabel.value + " " + limitLabel.unit,
    )
    val progressSpoken = stringResource(
        R.string.budget_progress_accessibility,
        usedLabel.spoken,
        limitLabel.spoken,
    )
    val usedFraction = if (budget.limitMinutes > 0) {
        budget.usedMinutes.toFloat() / budget.limitMinutes
    } else {
        0f
    }
    Column {
        Text(
            stringResource(R.string.budget_lock_short),
            style = MaterialTheme.typography.labelSmall,
            color = if (exhausted) colors.onOff else colors.accent,
        )
        Spacer(Modifier.height(16.dp))
        if (exhausted) {
            Text(
                stringResource(R.string.budget_exhausted),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.budget_exhausted_body, limitLabel.spoken),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            DetailRow(
                label = stringResource(R.string.budget_left_label),
                value = remainingLabel.value + " " + remainingLabel.unit,
            )
            Spacer(Modifier.height(6.dp))
        } else {
            if (almost) {
                Text(
                    stringResource(R.string.budget_almost_gone),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onPaused,
                )
            }
            Text(
                stringResource(R.string.budget_left_label),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    remainingLabel.value,
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 22.sp, maxFontSize = 48.sp),
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    remainingLabel.unit,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        ProportionBar(
            fraction = usedFraction,
            description = progressSpoken,
            height = 7,
            fillColor = when {
                exhausted -> colors.onOff
                almost -> colors.onPaused
                else -> colors.accent
            },
            trackColor = if (exhausted) colors.onOff.copy(alpha = 0.16f) else colors.track,
        )
        Spacer(Modifier.height(16.dp))
        DetailRow(label = stringResource(R.string.budget_used), value = usedAmount)
        DetailRow(
            label = stringResource(R.string.budget_limit),
            value = limitLabel.value + " " + limitLabel.unit,
        )
        if (exhausted && protection == ProtectionState.On) {
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.budget_exhausted_protection),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onOff,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.budget_locked_note),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

/**
 * Shared control used for both available and paused states. During a pause there is deliberately
 * no action: the scheduled access ends without manual extension. All labels wrap when the user
 * increases system font size; the surrounding page scrolls to keep the complete state reachable.
 */
@Composable
fun AccessControl(
    remainingMillis: Long,
    pauseTotalMillis: Long,
    budget: DailyBudgetDay,
    onPauseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFeedColors.current
    val paused = remainingMillis > 0L
    if (!paused && budget.isExhausted) {
        // The budget is spent: the action stays visible but cannot be pressed.
        Surface(
            modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            shape = RoundedCornerShape(FeedTokens.controlCorner),
            color = colors.surfaceRaised,
            border = BorderStroke(1.dp, colors.rule),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.access_open_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.access_exhausted_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else if (!paused) {
        val minutes = minOf(DailyBudgetRules.GRANT_MINUTES, budget.remainingMinutes)
        val amount = formatDuration(minutes * 60_000L)
        val description = stringResource(R.string.access_button_description, amount)
        val shape = RoundedCornerShape(FeedTokens.controlCorner)
        Button(
            onClick = onPauseClick,
            modifier = modifier.fillMaxWidth().heightIn(min = 80.dp).semantics {
                contentDescription = description
            },
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent,
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.access_open_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.access_for_duration, amount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onAccent.copy(alpha = 0.84f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(11.dp))
        Text(
            stringResource(R.string.access_open_note),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    } else {
        val total = pauseTotalMillis.coerceAtLeast(remainingMillis).coerceAtLeast(1L)
        val remainingText = formatRemaining(remainingMillis)
        val spoken = stringResource(R.string.paused_title) + ". " +
            stringResource(R.string.paused_body, remainingText) + ". " +
            stringResource(R.string.paused_automatic)
        val progress = (remainingMillis.toFloat() / total).coerceIn(0f, 1f)
        Surface(
            modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken },
            shape = RoundedCornerShape(FeedTokens.controlCorner),
            color = colors.pausedContainer,
            border = BorderStroke(1.dp, colors.onPaused.copy(alpha = 0.24f)),
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Column(Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(R.string.paused_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPaused,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            stringResource(R.string.paused_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            stringResource(R.string.paused_body, remainingText),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                }
                ProtectedWave(
                    color = colors.onPaused,
                    progress = 1f - progress,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Spacer(Modifier.height(10.dp))
                ProportionBar(
                    fraction = progress,
                    description = null,
                    height = 5,
                    fillColor = colors.onPaused,
                    trackColor = colors.onPaused.copy(alpha = 0.16f),
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    stringResource(R.string.paused_automatic),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }
}

/** Remaining access is shown in clock notation; negative/late values never show as extra time. */
internal fun formatRemaining(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(java.util.Locale.ROOT, min, sec)
}
