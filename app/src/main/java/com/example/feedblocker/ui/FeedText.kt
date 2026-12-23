package com.example.feedblocker.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.feedblocker.R

/** A duration rendered into the current UI locale, with its value kept separate from its unit. */
data class DurationParts(val value: String, val unit: String, val spoken: String)

/** The existing formatter's public entry point now uses the active UI language. */
@Composable
fun formatDuration(millis: Long): String = durationParts(millis).let { it.value + " " + it.unit }

/** These are presentation amounts, in whole minutes. No screen-time or budget is calculated here. */
@Composable
fun durationParts(millis: Long): DurationParts {
    val minutes = (millis.coerceAtLeast(0L) / 60_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val hours = minutes / 60
    val remainder = minutes % 60
    val spoken = buildList {
        if (hours > 0) add(pluralStringResource(R.plurals.duration_hours, hours, hours))
        if (remainder > 0 || hours == 0) add(pluralStringResource(R.plurals.duration_minutes, minutes, remainder))
    }.joinToString(" ")
    return if (hours > 0) {
        DurationParts(
            value = if (remainder == 0) hours.toString() else stringResource(R.string.value_hm, hours, remainder),
            unit = if (remainder == 0) stringResource(R.string.hours_short) else stringResource(R.string.minutes_short),
            spoken = spoken,
        )
    } else {
        DurationParts(minutes.toString(), stringResource(R.string.minutes_short), spoken)
    }
}

/** The compact form preserves the existing "Nh Nm" convention for contexts with less room. */
@Composable
fun compactDuration(millis: Long): String {
    val minutes = (millis.coerceAtLeast(0L) / 60_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val hours = minutes / 60
    val remainder = minutes % 60
    return when {
        hours > 0 && remainder > 0 -> stringResource(R.string.compact_hm, hours, remainder)
        hours > 0 -> stringResource(R.string.compact_hours, hours)
        else -> stringResource(R.string.compact_minutes, minutes)
    }
}

@Composable
fun periodSpoken(label: String, millis: Long): String {
    return stringResource(R.string.period_accessibility, label, durationParts(millis).spoken)
}
