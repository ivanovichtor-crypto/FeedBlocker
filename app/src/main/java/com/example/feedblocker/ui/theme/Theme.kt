package com.example.feedblocker.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ColorOnErrorDark = Color(0xFF350903)
private val ColorOnErrorLight = Color(0xFFFFFFFF)

private val DarkColorScheme = darkColorScheme(
    primary = DarkColors.accent,
    onPrimary = DarkColors.onAccent,
    primaryContainer = DarkColors.accentSoft,
    onPrimaryContainer = DarkColors.accent,
    secondary = DarkColors.onPaused,
    onSecondary = DarkColors.pausedContainer,
    secondaryContainer = DarkColors.pausedContainer,
    onSecondaryContainer = DarkColors.onPaused,
    background = DarkColors.background,
    onBackground = DarkColors.textPrimary,
    surface = DarkColors.surface,
    onSurface = DarkColors.textPrimary,
    surfaceVariant = DarkColors.surfaceRaised,
    onSurfaceVariant = DarkColors.textSecondary,
    surfaceContainer = DarkColors.surface,
    surfaceContainerHigh = DarkColors.surfaceRaised,
    outline = DarkColors.rule,
    outlineVariant = DarkColors.rule,
    error = DarkColors.error,
    onError = ColorOnErrorDark,
)

private val LightColorScheme = lightColorScheme(
    primary = LightColors.accent,
    onPrimary = LightColors.onAccent,
    primaryContainer = LightColors.accentSoft,
    onPrimaryContainer = LightColors.accent,
    secondary = LightColors.onPaused,
    onSecondary = LightColors.pausedContainer,
    secondaryContainer = LightColors.pausedContainer,
    onSecondaryContainer = LightColors.onPaused,
    background = LightColors.background,
    onBackground = LightColors.textPrimary,
    surface = LightColors.surface,
    onSurface = LightColors.textPrimary,
    surfaceVariant = LightColors.surfaceRaised,
    onSurfaceVariant = LightColors.textSecondary,
    surfaceContainer = LightColors.surface,
    surfaceContainerHigh = LightColors.surfaceRaised,
    outline = LightColors.rule,
    outlineVariant = LightColors.rule,
    error = LightColors.error,
    onError = ColorOnErrorLight,
)

private val FeedShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FeedBlockerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val scheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalFeedColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = FeedTypography,
            shapes = FeedShapes,
            content = content,
        )
    }
}

/** Consistent gutters, touch geometry and motion; all values scale with density. */
object FeedTokens {
    val gutter = 24.dp
    val sectionGap = 20.dp
    val cardPadding = 20.dp
    val cardCorner = 26.dp
    val controlCorner = 20.dp
    val touchTarget = 48.dp
    val actionHeight = 80.dp
    const val durationQuick = 180
    const val durationBars = 650
}
