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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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

/**
 * The future daily-budget model. It exists ONLY as a UI contract for designs/previews.
 * No preference, repository, editor, or production call site constructs a configured budget.
 * All values are minute amounts. A reset renders as a separate, locked new-day state.
 */
sealed interface BudgetPreview {
    data object NotConfigured : BudgetPreview
    data class Configured(
        val limitMinutes: Int,
        val usedMinutes: Int,
        val reset: Boolean = false,
    ) : BudgetPreview {
        val isExhausted: Boolean get() = !reset && usedMinutes >= limitMinutes
        val isNearlyExhausted: Boolean get() =
            // "Nearly exhausted" belongs to the remaining-budget state, never an exhausted/reset one.
            // At most five whole minutes or five percent remains, whichever gives the warning earlier.
            !reset && !isExhausted && (
                (limitMinutes - usedMinutes).toLong() * 20 <= limitMinutes.toLong() ||
                limitMinutes.toLong() - usedMinutes.toLong() <= 5L
            )

        init {
            require(limitMinutes > 0) { "A budget needs a positive limit" }
            require(usedMinutes >= 0) { "Used time cannot be negative" }
        }
    }
}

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
    val tint = when (state) {
        ProtectionState.On -> colors.accent
        ProtectionState.Paused -> colors.onPaused
        ProtectionState.Off -> colors.onOff
    }
    val container = when (state) {
        ProtectionState.On -> colors.accentSoft.copy(alpha = 0.60f)
        ProtectionState.Paused -> colors.pausedContainer
        ProtectionState.Off -> colors.offContainer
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
 * Production immediately shows the honest "not configured" state. The other branches are
 * statically typed future interface states only, reached from previews, never from preferences.
 */
@Composable
fun BudgetPanel(preview: BudgetPreview, modifier: Modifier = Modifier) {
    val colors = LocalFeedColors.current
    when (preview) {
        BudgetPreview.NotConfigured -> FeedCard(modifier.fillMaxWidth()) {
            Column(Modifier.padding(FeedTokens.cardPadding)) {
                Column {
                    Text(
                        stringResource(R.string.budget_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = stringResource(R.string.budget_coming_soon).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.budget_title), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.budget_body), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        }

        is BudgetPreview.Configured -> {
            val limit = preview.limitMinutes.coerceAtLeast(1)
            val used = preview.usedMinutes.coerceIn(0, limit)
            val exceeded = preview.usedMinutes > limit
            val remaining = if (preview.reset) limit else (limit - preview.usedMinutes).coerceAtLeast(0)
            val limitLabel = durationParts(limit.toLong() * 60_000L)
            // Coerce both display and spoken values: over-budget usage must never show a negative balance.
            val remainingLabel = durationParts(remaining.toLong() * 60_000L)
            val fraction = if (preview.reset) 0f else (preview.usedMinutes.toFloat() / limit).coerceIn(0f, 1f)
            val isExhausted = preview.isExhausted
            val isAlmost = preview.isNearlyExhausted
            val cardDescription = stringResource(R.string.budget_accessible)
            val remainingAmount = remainingLabel.value + " " + remainingLabel.unit
            val remainingCompact = stringResource(R.string.budget_remaining_compact, remainingAmount)
            val usedLabel = durationParts(preview.usedMinutes.toLong() * 60_000L)
            val exhaustedBody = stringResource(R.string.budget_exhausted_body, limitLabel.spoken)
            val progressSpoken = stringResource(
                R.string.budget_progress_accessibility,
                usedLabel.spoken,
                limitLabel.spoken,
            )
            FeedCard(
                modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = cardDescription },
                containerColor = if (isExhausted) colors.offContainer else colors.surface,
                borderColor = if (isExhausted) colors.onOff.copy(alpha = 0.42f) else colors.rule.copy(alpha = 0.75f),
            ) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 22.dp)) {
                    Column {
                        Text(
                            stringResource(R.string.budget_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            stringResource(R.string.budget_lock_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isExhausted) colors.onOff else colors.accent,
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    if (preview.reset) {
                        Text(stringResource(R.string.budget_reset_detail), style = MaterialTheme.typography.labelMedium, color = colors.accent)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.budget_renewed),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                        )
                    } else if (isExhausted) {
                        Text(
                            stringResource(R.string.budget_exhausted),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            exhaustedBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        if (exceeded) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                stringResource(R.string.budget_used_of_limit, durationParts(preview.usedMinutes.toLong() * 60_000L).value + " " + durationParts(preview.usedMinutes.toLong() * 60_000L).unit, limitLabel.value + " " + limitLabel.unit),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onOff,
                            )
                        }
                    } else {
                        Text(
                            stringResource(R.string.budget_left_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                        if (isAlmost) {
                            Text(
                                stringResource(R.string.budget_almost_gone),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onPaused,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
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
                    }
                    Spacer(Modifier.height(20.dp))
                    ProportionBar(
                        fraction = fraction,
                        description = progressSpoken,
                        height = 7,
                        fillColor = when {
                            isExhausted -> colors.onOff
                            isAlmost -> colors.onPaused
                            else -> colors.accent
                        },
                        trackColor = if (isExhausted) colors.onOff.copy(alpha = 0.16f) else colors.track,
                    )
                    Spacer(Modifier.height(18.dp))
                    if (preview.reset) {
                        DetailRow(
                            label = stringResource(R.string.budget_left_label),
                            value = remainingCompact,
                            strong = true,
                        )
                        DetailRow(label = stringResource(R.string.budget_limit), value = limitLabel.value + " " + limitLabel.unit)
                    } else {
                        DetailRow(
                            label = stringResource(R.string.budget_used),
                            value = stringResource(R.string.budget_used_of_limit, durationParts(preview.usedMinutes.toLong() * 60_000L).value + " " + durationParts(preview.usedMinutes.toLong() * 60_000L).unit, limitLabel.value + " " + limitLabel.unit),
                        )
                        DetailRow(label = stringResource(R.string.budget_limit), value = limitLabel.value + " " + limitLabel.unit)
                    }
                }
            }
        }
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
    onPauseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFeedColors.current
    val paused = remainingMillis > 0L
    if (!paused) {
        val description = stringResource(R.string.access_button_description)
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
                    text = stringResource(R.string.access_five_minutes),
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
        val total = 5 * 60_000L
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
