package com.example.feedblocker.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.feedblocker.AutoStartHelper
import com.example.feedblocker.ui.theme.FeedBlockerTheme
import com.example.feedblocker.R
import com.example.feedblocker.ui.theme.FeedTokens
import com.example.feedblocker.ui.theme.LocalFeedColors

/**
 * Full-height setup workspace, not a cramped alert. Every step and action is in one scroll
 * container, so large fonts, landscape and small screens can reach the final button without
 * hiding content behind a fixed footer. The same permission destinations as the old guide.
 */
@Composable
fun SetupGuide(
    onDismiss: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenAutoStart: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        SetupContent(
            onDismiss = onDismiss,
            onOpenAccessibility = onOpenAccessibility,
            onOpenAppSettings = onOpenAppSettings,
            onOpenAutoStart = onOpenAutoStart,
            includeWindowInsets = true,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetupContent(
    onDismiss: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenAutoStart: () -> Unit,
    includeWindowInsets: Boolean,
) {
    val colors = LocalFeedColors.current
    val hint = stringResource(autoStartHintResource())
    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (includeWindowInsets) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FeedTokens.gutter, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth()) {
                        CloseGlyph(
                            onClick = onDismiss,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FeedMark()
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.setup_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent,
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.setup_intro),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(28.dp))
                    GuideStep(1, R.string.setup_step_one_title, stringResource(R.string.setup_step_one_body))
                    GuideStep(2, R.string.setup_step_two_title, stringResource(R.string.setup_step_two_body))
                    GuideStep(3, R.string.setup_step_three_title, stringResource(R.string.setup_step_three_body))
                    GuideStep(4, R.string.setup_step_four_title, stringResource(R.string.setup_step_four_body))
                    GuideStep(5, R.string.setup_step_five_title, stringResource(R.string.setup_step_five_body, hint))
                    Spacer(Modifier.height(12.dp))
                    Rule()
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onOpenAccessibility,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent,
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Text(stringResource(R.string.setup_accessibility), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.foundation.layout.FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GuideSecondaryButton(
                            text = stringResource(R.string.setup_app_settings),
                            onClick = onOpenAppSettings,
                            modifier = Modifier.weight(1f).widthIn(min = 160.dp),
                        )
                        GuideSecondaryButton(
                            text = stringResource(R.string.setup_auto_start),
                            onClick = onOpenAutoStart,
                            modifier = Modifier.weight(1f).widthIn(min = 116.dp),
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        stringResource(R.string.setup_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun GuideStep(number: Int, @StringRes title: Int, body: String) {
    val colors = LocalFeedColors.current
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Box(
            modifier = Modifier.size(32.dp).background(colors.accentSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(number.toString(), style = MaterialTheme.typography.labelMedium, color = colors.accent)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun GuideSecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalFeedColors.current
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.rule),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun CloseGlyph(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = LocalFeedColors.current.textPrimary
    val description = stringResource(R.string.setup_close_description)
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(FeedTokens.touchTarget)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            },
        shape = CircleShape,
        color = LocalFeedColors.current.surfaceRaised,
    ) {
        Canvas(Modifier.fillMaxSize().padding(15.dp)) {
            val stroke = Stroke(size.width * 0.09f, cap = StrokeCap.Round)
            drawLine(color, Offset.Zero, Offset(size.width, size.height), stroke.width, StrokeCap.Round)
            drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), stroke.width, StrokeCap.Round)
        }
    }
}

@StringRes
private fun autoStartHintResource(): Int =
    AutoStartHelper.hintResourceForManufacturer()

@androidx.compose.ui.tooling.preview.Preview(name = "Setup • Dark", widthDp = 360, heightDp = 1460, backgroundColor = 0xFF09120F)
@Composable
private fun SetupDarkPreview() {
    FeedBlockerTheme(darkTheme = true) {
        SetupContent({}, {}, {}, {}, includeWindowInsets = false)
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Setup • English light", locale = "en", widthDp = 360, heightDp = 1460, backgroundColor = 0xFFF3F6EF)
@Composable
private fun SetupLightPreview() {
    FeedBlockerTheme(darkTheme = false) {
        SetupContent({}, {}, {}, {}, includeWindowInsets = false)
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Setup • Large text", widthDp = 360, heightDp = 2200, fontScale = 1.6f, backgroundColor = 0xFF09120F)
@Composable
private fun SetupLargePreview() {
    FeedBlockerTheme(darkTheme = true) {
        SetupContent({}, {}, {}, {}, includeWindowInsets = false)
    }
}
