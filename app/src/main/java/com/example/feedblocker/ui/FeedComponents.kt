package com.example.feedblocker.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.alpha
import com.example.feedblocker.ui.theme.FeedTokens
import com.example.feedblocker.ui.theme.LocalFeedColors

/** The quiet base for all major surfaces. No elevation, shadows, or nested cards. */
@Composable
fun FeedCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalFeedColors.current.surface,
    borderColor: Color = LocalFeedColors.current.rule.copy(alpha = 0.75f),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(FeedTokens.cardCorner),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(content = content)
    }
}

/** Brand mark: two leaves opening out of a common stem. Deliberately not a lock or a clock. */
@Composable
fun FeedMark(modifier: Modifier = Modifier, color: Color = LocalFeedColors.current.accent) {
    androidx.compose.foundation.Canvas(modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(w * 0.078f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(w * 0.18f, h * 0.68f), Offset(w * 0.80f, h * 0.74f), stroke.width, StrokeCap.Round)
        drawPath(Path().apply {
            moveTo(w * 0.50f, h * 0.71f)
            cubicTo(w * 0.43f, h * 0.28f, w * 0.21f, h * 0.24f, w * 0.19f, h * 0.20f)
            cubicTo(w * 0.54f, h * 0.17f, w * 0.67f, h * 0.39f, w * 0.50f, h * 0.71f)
            close()
        }, color)
        drawPath(Path().apply {
            moveTo(w * 0.54f, h * 0.70f)
            cubicTo(w * 0.49f, h * 0.47f, w * 0.67f, h * 0.26f, w * 0.84f, h * 0.23f)
            cubicTo(w * 0.88f, h * 0.50f, w * 0.78f, h * 0.67f, w * 0.54f, h * 0.70f)
            close()
        }, color.copy(alpha = 0.74f))
    }
}

/** A fine-line help icon; its clickable parent supplies the 48dp target and accessible name. */
@Composable
fun HelpGlyph(modifier: Modifier = Modifier, color: Color = LocalFeedColors.current.accent) {
    androidx.compose.foundation.Canvas(modifier.size(22.dp)) {
        val stroke = Stroke(size.minDimension * 0.074f, cap = StrokeCap.Round)
        drawCircle(color, radius = size.minDimension * 0.44f, style = stroke)
        drawLine(color, Offset(size.width * 0.5f, size.height * 0.45f), Offset(size.width * 0.5f, size.height * 0.68f), stroke.width, StrokeCap.Round)
        drawCircle(color, radius = stroke.width * 0.62f, center = Offset(size.width * 0.5f, size.height * 0.31f))
    }
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(16.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)))
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        // The halo is drawn over the tinted circle so the light and dark treatments stay legible.
    }
}

/** Geometry is decorative; the surrounding heading and status text carry the meaning. */
@Composable
fun ProtectedWave(color: Color, modifier: Modifier = Modifier, progress: Float) {
    androidx.compose.foundation.Canvas(
        modifier.size(58.dp, 24.dp)
    ) {
        val steps = 23
        val path = Path()
        val span = size.width / (steps - 1)
        val centre = size.height / 2
        for (i in 0 until steps) {
            val x = i * span
            val envelope = kotlin.math.sin(i * Math.PI / (steps - 1)).toFloat()
            val phase = i * 0.58f + (1f - progress) * -5f
            val y = centre + kotlin.math.sin(phase) * size.height * 0.42f * envelope
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(span * 0.56f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** A proportional measure plus its text. Values are fixed snapshots; there is no fake clock. */
@Composable
fun ProportionBar(
    fraction: Float,
    description: String?,
    modifier: Modifier = Modifier,
    trackColor: Color = LocalFeedColors.current.track,
    fillColor: Color = LocalFeedColors.current.accent,
    height: Int = 6,
    order: Int = 0,
) {
    val value = fraction.coerceIn(0f, 1f)
    val widthFraction = if (value == 0f) 0f else value.coerceAtLeast(0.012f)
    val animated by animateFloatAsState(
        targetValue = widthFraction,
        animationSpec = tween(FeedTokens.durationBars + order * 75, easing = FastOutSlowInEasing, delayMillis = order * 60),
        label = "proportion",
    )
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .then(
                if (description == null) Modifier.clearAndSetSemantics { }
                else Modifier.clearAndSetSemantics {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                }
            )
    ) {
        val width = maxWidth
        Box(
            Modifier.fillMaxWidth().height(height.dp).clip(CircleShape).background(trackColor)
        ) {
            if (value > 0f) {
                Box(
                    Modifier
                        .width(width * animated)
                        .height(height.dp)
                        .clip(CircleShape)
                        .background(fillColor)
                )
            }
        }
    }
}

@Composable
fun ColumnScope.Rule(modifier: Modifier = Modifier) {
    Spacer(modifier.fillMaxWidth().height(1.dp).background(LocalFeedColors.current.rule.copy(alpha = 0.65f)))
}

@Composable
fun DetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalFeedColors.current.textSecondary,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (strong) FontWeight.Bold else FontWeight.Medium,
            color = if (strong) LocalFeedColors.current.accent else LocalFeedColors.current.textPrimary,
        )
    }
}
