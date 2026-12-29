package com.example.feedblocker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.feedblocker.NotificationAccess
import com.example.feedblocker.R
import com.example.feedblocker.ui.theme.FeedTokens
import com.example.feedblocker.ui.theme.LocalFeedColors

/**
 * Inline, persistent explanation when Android (or FeedBlocker's channel) blocks notifications.
 * Blocking keeps working; only the status notification and its Pause action are unavailable.
 */
@Composable
fun NotificationNotice(
    access: NotificationAccess,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalFeedColors.current
    if (access == NotificationAccess.Ready) return
    FeedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = FeedTokens.cardPadding, vertical = 16.dp)) {
            Text(
                text = stringResource(R.string.notification_off_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = stringResource(R.string.notification_off_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            TextButton(onClick = onOpenSettings) {
                Text(
                    text = stringResource(R.string.notification_off_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                )
            }
        }
    }
}

/**
 * Shown once on first launch on Android 13+ before the system permission dialog, so the user
 * knows why the status notification needs permission. Declining does not stop blocking.
 */
@Composable
fun NotificationRationaleDialog(
    onAllow: () -> Unit,
    onDismiss: () -> Unit,
) {
    NotificationDialog(
        title = stringResource(R.string.notification_rationale_title),
        body = stringResource(R.string.notification_rationale_body),
        confirm = stringResource(R.string.notification_rationale_allow),
        dismiss = stringResource(R.string.notification_rationale_not_now),
        onConfirm = onAllow,
        onDismiss = onDismiss,
    )
}

/** Shown after a denial: explains what still works and leads to the system settings. */
@Composable
fun NotificationDisabledDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    NotificationDialog(
        title = stringResource(R.string.notification_denied_title),
        body = stringResource(R.string.notification_denied_body),
        confirm = stringResource(R.string.notification_denied_settings),
        dismiss = stringResource(R.string.notification_denied_close),
        onConfirm = onOpenSettings,
        onDismiss = onDismiss,
    )
}

@Composable
private fun NotificationDialog(
    title: String,
    body: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalFeedColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceRaised,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(text = body, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End,
                ) {
                    TextButton(onClick = onConfirm) {
                        Text(confirm, color = colors.accent, style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(onClick = onDismiss) {
                        Text(dismiss, color = colors.textSecondary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
