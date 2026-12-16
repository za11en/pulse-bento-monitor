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
import com.pulsebento.monitor.data.model.SparklineScaleMode
import com.pulsebento.monitor.ui.theme.PulseSemanticColors
import com.pulsebento.monitor.ui.theme.PulseTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * 240° open radial arc gauge (start 150°, sweep 240°), rounded cap, subtle glow halo.
 */
@Composable
fun RadialArcGauge(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    secondaryColor: Color? = null,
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
        val inset = strokePx * 0.85f + 2.dp.toPx()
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
            drawArc(
                color = accentColor.copy(alpha = 0.22f),
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 1.75f, cap = StrokeCap.Round)
            )
            if (secondaryColor != null) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentColor, secondaryColor, accentColor)),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            } else {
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
}

/**
 * 180° half-circle speedometer arc (start 180°, sweep 180°) with tick marks.
 */
@Composable
fun HalfCircleGauge(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    secondaryColor: Color? = null,
    trackColor: Color = PulseTheme.colors.surfaceTrack,
    strokeWidth: Dp = 10.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "HalfCircleProgress"
    )

    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx * 0.85f + 2.dp.toPx()
        val arcDiameter = (size.width - inset * 2f).coerceAtLeast(1f)
        val arcSize = Size(arcDiameter, arcDiameter)
        val topLeft = Offset(inset, inset)
        val center = Offset(size.width / 2f, inset + arcDiameter / 2f)
        val radius = arcDiameter / 2f

        // Tick marks along inner perimeter
        val tickCount = 9
        for (i in 0..tickCount) {
            val angleDeg = 180.0 + (180.0 / tickCount) * i
            val rad = angleDeg * PI / 180.0
            val rOuter = radius - strokePx * 0.72f
            val rInner = rOuter - 4.dp.toPx()
            drawLine(
                color = trackColor.copy(alpha = 0.85f),
                start = Offset(
                    center.x + (rInner * cos(rad)).toFloat(),
                    center.y + (rInner * sin(rad)).toFloat()
                ),
                end = Offset(
                    center.x + (rOuter * cos(rad)).toFloat(),
                    center.y + (rOuter * sin(rad)).toFloat()
                ),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        drawArc(
            color = trackColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        val activeSweep = 180f * animatedProgress
        if (activeSweep > 0.5f) {
            drawArc(
                color = accentColor.copy(alpha = 0.22f),
                startAngle = 180f,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 1.65f, cap = StrokeCap.Round)
            )
            if (secondaryColor != null) {
                drawArc(
                    brush = Brush.horizontalGradient(listOf(accentColor, secondaryColor)),
                    startAngle = 180f,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            } else {
                drawArc(
                    color = accentColor,
                    startAngle = 180f,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Smooth rounded capsule progress bar with continuous horizontal gradient.
 */
@Composable
fun GradientCapsuleBar(
    progress: Float,
    startColor: Color,
    endColor: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = PulseTheme.colors.surfaceTrack
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "GradientBarProgress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = radius
        )
        val fillWidth = (size.width * animatedProgress).coerceAtLeast(if (animatedProgress > 0.01f) size.height else 0f)
        if (fillWidth > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(startColor, endColor)),
                topLeft = Offset.Zero,
                size = Size(fillWidth.coerceAtMost(size.width), size.height),
                cornerRadius = radius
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
    secondaryColor: Color? = null,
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
                if (secondaryColor != null) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accentColor, secondaryColor),
                            startX = 0f,
                            endX = size.width
                        ),
                        topLeft = Offset(left, 0f),
                        size = Size(segWidth * segmentFill, segHeight),
                        cornerRadius = radius
                    )
                } else {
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
    uploadColor: Color = PulseSemanticColors.wifiUpload,
    scaleMode: SparklineScaleMode = SparklineScaleMode.AUTO_SCALE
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

        val maxSample = if (scaleMode == SparklineScaleMode.FIXED_100) {
            100f
        } else {
            max(
                1f,
                max(
                    downloadHistory.maxOrNull() ?: 1f,
                    uploadHistory.maxOrNull() ?: 1f
                )
            )
        }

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
        val edgeMargin = thumbRadius + 2.dp.toPx()
        val usableWidth = (size.width - edgeMargin * 2f).coerceAtLeast(1f)

        val gradient = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF38BDF8),
                Color(0xFF2DD4BF),
                Color(0xFFFBBF24),
                Color(0xFFFB7185)
            ),
            startX = edgeMargin,
            endX = size.width - edgeMargin
        )

        drawRoundRect(
            brush = gradient,
            topLeft = Offset(edgeMargin, barTop),
            size = Size(usableWidth, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
        )

        val thumbX = edgeMargin + usableWidth * animatedPos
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
