package com.example.feedblocker.ui.theme


import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** A quiet, botanical palette: ink and paper, with mint reserved for control. */
internal val DarkColors = FeedPalette(
    accent = Color(0xFF82E8C0),
    onAccent = Color(0xFF06271C),
    accentSoft = Color(0xFF17372D),
    background = Color(0xFF09120F),
    surface = Color(0xFF101C18),
    surfaceRaised = Color(0xFF17251F),
    textPrimary = Color(0xFFF1F5ED),
    textSecondary = Color(0xFFA5BAAF),
    rule = Color(0xFF294035),
    track = Color(0xFF263D32),
    pausedContainer = Color(0xFF2A2419),
    onPaused = Color(0xFFFFD092),
    offContainer = Color(0xFF28201C),
    onOff = Color(0xFFFFB59F),
    error = Color(0xFFFFB4AB),
)

internal val LightColors = FeedPalette(
    accent = Color(0xFF0B6953),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFDDF3E7),
    background = Color(0xFFF3F6EF),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFEAF1E8),
    textPrimary = Color(0xFF12241B),
    textSecondary = Color(0xFF4C6656),
    rule = Color(0xFFD1DDD3),
    track = Color(0xFFE0EAE0),
    pausedContainer = Color(0xFFFFF2D7),
    onPaused = Color(0xFF79500B),
    offContainer = Color(0xFFFCE9E2),
    onOff = Color(0xFF93452F),
    error = Color(0xFFBA1A1A),
)

/**
 * Semantic colours beyond Material's tonal roles. Keep decisions (pause, unavailable, etc.)
 * here, so screens never encode a state with an anonymous hex literal.
 */
@Immutable
internal data class FeedPalette(
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val rule: Color,
    val track: Color,
    val pausedContainer: Color,
    val onPaused: Color,
    val offContainer: Color,
    val onOff: Color,
    val error: Color,
)

internal val LocalFeedColors = staticCompositionLocalOf { DarkColors }
