package com.pulsebento.monitor.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pulsebento.monitor.ui.theme.PulseSemanticColors
import com.pulsebento.monitor.ui.theme.PulseTheme
import kotlin.math.max

/**
 * 240° open radial arc gauge (start 150°, sweep 240°), rounded cap, subtle glow halo.
 */
@Composable
fun RadialArcGauge(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = PulseTheme.colors.surfaceTrack,
    strokeWidth: Dp = 10.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "RadialArcProgress"
    )

    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f + 4.dp.toPx()
        val arcSize = Size(
            width = (size.width - inset * 2f).coerceAtLeast(1f),
            height = (size.height - inset * 2f).coerceAtLeast(1f)
        )
        val topLeft = Offset(inset, inset)
        val startAngle = 150f
        val maxSweep = 240f

        drawArc(
            color = trackColor,
            startAngle = startAngle,
            sweepAngle = maxSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        val activeSweep = maxSweep * animatedProgress
        if (activeSweep > 0.5f) {
            // Subtle glow halo behind active arc
            drawArc(
                color = accentColor.copy(alpha = 0.22f),
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 1.75f, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * 10 rounded pill segments with proportional partial fill on the active boundary segment.
 */
@Composable
fun SegmentedCapsuleMeter(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    segmentCount: Int = 10,
    trackColor: Color = PulseTheme.colors.surfaceTrack
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "SegmentedMeterProgress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val gap = 4.dp.toPx()
        val totalGap = gap * (segmentCount - 1)
        val segWidth = ((size.width - totalGap) / segmentCount).coerceAtLeast(2f)
        val segHeight = size.height
        val radius = CornerRadius(segHeight / 2f, segHeight / 2f)
        val exactSegments = animatedProgress * segmentCount

        for (i in 0 until segmentCount) {
            val left = i * (segWidth + gap)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(segWidth, segHeight),
                cornerRadius = radius
            )

            val segmentFill = (exactSegments - i).coerceIn(0f, 1f)
            if (segmentFill > 0.01f) {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(left, 0f),
                    size = Size(segWidth * segmentFill, segHeight),
                    cornerRadius = radius
                )
            }
        }
    }
}

/**
 * Centered horizontal divider, upper Sky Cyan download Bezier curve + gradient fill,
 * lower Soft Violet upload mirrored Bezier curve + gradient fill.
 */
@Composable
fun DualStreamSparkline(
    downloadHistory: List<Float>,
    uploadHistory: List<Float>,
    modifier: Modifier = Modifier,
    dividerColor: Color = PulseTheme.colors.borderSubtle,
    downloadColor: Color = PulseSemanticColors.wifiDownload,
    uploadColor: Color = PulseSemanticColors.wifiUpload
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp)
    ) {
        val centerY = size.height / 2f
        val halfHeight = (centerY - 4.dp.toPx()).coerceAtLeast(4f)

        drawLine(
            color = dividerColor,
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 1.dp.toPx()
        )

        val maxSample = max(
            1f,
            max(
                downloadHistory.maxOrNull() ?: 1f,
                uploadHistory.maxOrNull() ?: 1f
            )
        )

        val downSamples = if (downloadHistory.size >= 2) downloadHistory else listOf(0f, 0f)
        drawStreamCurve(
            samples = downSamples,
            maxSample = maxSample,
            centerY = centerY,
            halfHeight = halfHeight,
            upward = true,
            strokeColor = downloadColor
        )

        val upSamples = if (uploadHistory.size >= 2) uploadHistory else listOf(0f, 0f)
        drawStreamCurve(
            samples = upSamples,
            maxSample = maxSample,
            centerY = centerY,
            halfHeight = halfHeight,
            upward = false,
            strokeColor = uploadColor
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStreamCurve(
    samples: List<Float>,
    maxSample: Float,
    centerY: Float,
    halfHeight: Float,
    upward: Boolean,
    strokeColor: Color
) {
    val count = samples.size
    val stepX = size.width / (count - 1).coerceAtLeast(1)
    val points = samples.mapIndexed { idx, value ->
        val norm = (value / maxSample).coerceIn(0f, 1f)
        val yOffset = norm * halfHeight
        val y = if (upward) centerY - yOffset else centerY + yOffset
        Offset(idx * stepX, y)
    }

    val strokePath = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 0 until points.size - 1) {
            val p0 = points[i]
            val p1 = points[i + 1]
            val midX = (p0.x + p1.x) / 2f
            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
        }
    }

    val fillPath = Path().apply {
        addPath(strokePath)
        lineTo(points.last().x, centerY)
        lineTo(points.first().x, centerY)
        close()
    }

    val brush = if (upward) {
        Brush.verticalGradient(
            colors = listOf(strokeColor.copy(alpha = 0.30f), strokeColor.copy(alpha = 0.02f)),
            startY = centerY - halfHeight,
            endY = centerY
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(strokeColor.copy(alpha = 0.02f), strokeColor.copy(alpha = 0.30f)),
            startY = centerY,
            endY = centerY + halfHeight
        )
    }

    drawPath(path = fillPath, brush = brush)
    drawPath(
        path = strokePath,
        color = strokeColor,
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )
}

/**
 * 4-stop thermal gradient (#38BDF8 -> #2DD4BF -> #FBBF24 -> #FB7185) mapped 20°C-55°C with thumb marker.
 */
@Composable
fun ThermalSpectrumBar(
    celsius: Float,
    modifier: Modifier = Modifier
) {
    val normalized = ((celsius - 20f) / 35f).coerceIn(0f, 1f)
    val animatedPos by animateFloatAsState(
        targetValue = normalized,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "ThermalSpectrumPos"
    )
    val surfaceColor = PulseTheme.colors.surfaceCard

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
    ) {
        val barHeight = 8.dp.toPx()
        val barTop = (size.height - barHeight) / 2f
        val thumbRadius = 7.dp.toPx()
        val usableWidth = (size.width - thumbRadius * 2f).coerceAtLeast(1f)

        val gradient = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF38BDF8),
                Color(0xFF2DD4BF),
                Color(0xFFFBBF24),
                Color(0xFFFB7185)
            ),
            startX = thumbRadius,
            endX = size.width - thumbRadius
        )

        drawRoundRect(
            brush = gradient,
            topLeft = Offset(thumbRadius, barTop),
            size = Size(usableWidth, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
        )

        val thumbX = thumbRadius + usableWidth * animatedPos
        val thumbY = size.height / 2f

        drawCircle(
            color = surfaceColor,
            radius = thumbRadius + 2.dp.toPx(),
            center = Offset(thumbX, thumbY)
        )
        drawCircle(
            color = Color.White,
            radius = thumbRadius,
            center = Offset(thumbX, thumbY)
        )
    }
}
