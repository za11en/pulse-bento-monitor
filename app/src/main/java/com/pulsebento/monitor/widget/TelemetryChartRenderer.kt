package com.pulsebento.monitor.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.pulsebento.monitor.data.model.SparklineScaleMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object TelemetryChartRenderer {

    private fun dpToPx(context: Context, dp: Float): Float {
        return dp * context.resources.displayMetrics.density
    }

    fun renderRadialArcGauge(
        context: Context,
        progress: Float,
        accentColorInt: Int,
        trackColorInt: Int,
        secondaryColorInt: Int? = null,
        sizeDp: Float = 84f,
        strokeDp: Float = 8f
    ): Bitmap {
        val px = dpToPx(context, sizeDp).toInt().coerceAtLeast(32)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val strokePx = dpToPx(context, strokeDp)
        val inset = strokePx * 0.85f + dpToPx(context, 1f)
        val rect = RectF(inset, inset, px - inset, px - inset)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
            color = trackColorInt
        }
        canvas.drawArc(rect, 150f, 240f, false, trackPaint)

        val sweep = 240f * progress.coerceIn(0f, 1f)
        if (sweep > 0.5f) {
            val glowColor = Color.argb(
                56,
                Color.red(accentColorInt),
                Color.green(accentColorInt),
                Color.blue(accentColorInt)
            )
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx * 1.7f
                strokeCap = Paint.Cap.ROUND
                color = glowColor
            }
            canvas.drawArc(rect, 150f, sweep, false, glowPaint)

            val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                if (secondaryColorInt != null) {
                    shader = LinearGradient(
                        0f, 0f, px.toFloat(), px.toFloat(),
                        accentColorInt, secondaryColorInt,
                        Shader.TileMode.CLAMP
                    )
                } else {
                    color = accentColorInt
                }
            }
            canvas.drawArc(rect, 150f, sweep, false, activePaint)
        }
        return bitmap
    }

    fun renderHalfCircleGauge(
        context: Context,
        progress: Float,
        accentColorInt: Int,
        trackColorInt: Int,
        secondaryColorInt: Int? = null,
        widthDp: Float = 104f,
        strokeDp: Float = 8f
    ): Bitmap {
        val widthPx = dpToPx(context, widthDp).toInt().coerceAtLeast(48)
        val strokePx = dpToPx(context, strokeDp)
        val inset = strokePx * 0.85f + dpToPx(context, 1f)
        val arcDiameter = (widthPx - inset * 2f).coerceAtLeast(16f)
        val heightPx = (inset + arcDiameter / 2f + strokePx * 0.7f).toInt().coerceAtLeast(28)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val rect = RectF(inset, inset, inset + arcDiameter, inset + arcDiameter)
        val centerX = widthPx / 2f
        val centerY = inset + arcDiameter / 2f
        val radius = arcDiameter / 2f

        // Tick marks
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(context, 1.3f)
            strokeCap = Paint.Cap.ROUND
            color = trackColorInt
        }
        val tickCount = 9
        for (i in 0..tickCount) {
            val angleDeg = 180.0 + (180.0 / tickCount) * i
            val rad = angleDeg * PI / 180.0
            val rOuter = radius - strokePx * 0.72f
            val rInner = rOuter - dpToPx(context, 3.5f)
            canvas.drawLine(
                centerX + (rInner * cos(rad)).toFloat(),
                centerY + (rInner * sin(rad)).toFloat(),
                centerX + (rOuter * cos(rad)).toFloat(),
                centerY + (rOuter * sin(rad)).toFloat(),
                tickPaint
            )
        }

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
            color = trackColorInt
        }
        canvas.drawArc(rect, 180f, 180f, false, trackPaint)

        val sweep = 180f * progress.coerceIn(0f, 1f)
        if (sweep > 0.5f) {
            val glowColor = Color.argb(
                56,
                Color.red(accentColorInt),
                Color.green(accentColorInt),
                Color.blue(accentColorInt)
            )
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx * 1.65f
                strokeCap = Paint.Cap.ROUND
                color = glowColor
            }
            canvas.drawArc(rect, 180f, sweep, false, glowPaint)

            val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                if (secondaryColorInt != null) {
                    shader = LinearGradient(
                        inset, 0f, widthPx - inset, 0f,
                        accentColorInt, secondaryColorInt,
                        Shader.TileMode.CLAMP
                    )
                } else {
                    color = accentColorInt
                }
            }
            canvas.drawArc(rect, 180f, sweep, false, activePaint)
        }
        return bitmap
    }

    fun renderGradientBar(
        context: Context,
        progress: Float,
        startColorInt: Int,
        endColorInt: Int,
        trackColorInt: Int,
        widthDp: Float = 180f,
        heightDp: Float = 12f
    ): Bitmap {
        val widthPx = dpToPx(context, widthDp).toInt().coerceAtLeast(48)
        val heightPx = dpToPx(context, heightDp).toInt().coerceAtLeast(8)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val radius = heightPx / 2f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColorInt
        }
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), radius, radius, trackPaint)

        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0.01f) {
            val fillWidth = (widthPx * clamped).coerceAtLeast(heightPx.toFloat()).coerceAtMost(widthPx.toFloat())
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, 0f, widthPx.toFloat(), 0f,
                    startColorInt, endColorInt,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(0f, 0f, fillWidth, heightPx.toFloat()), radius, radius, fillPaint)
        }
        return bitmap
    }

    fun renderSegmentedCapsuleMeter(
        context: Context,
        progress: Float,
        accentColorInt: Int,
        trackColorInt: Int,
        secondaryColorInt: Int? = null,
        widthDp: Float = 180f,
        heightDp: Float = 14f,
        segmentCount: Int = 10
    ): Bitmap {
        val widthPx = dpToPx(context, widthDp).toInt().coerceAtLeast(48)
        val heightPx = dpToPx(context, heightDp).toInt().coerceAtLeast(10)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val gap = dpToPx(context, 3.5f)
        val segWidth = ((widthPx - gap * (segmentCount - 1)) / segmentCount).coerceAtLeast(2f)
        val radius = heightPx / 2f
        val exactSegments = progress.coerceIn(0f, 1f) * segmentCount

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColorInt
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            if (secondaryColorInt != null) {
                shader = LinearGradient(
                    0f, 0f, widthPx.toFloat(), 0f,
                    accentColorInt, secondaryColorInt,
                    Shader.TileMode.CLAMP
                )
            } else {
                color = accentColorInt
            }
        }

        for (i in 0 until segmentCount) {
            val left = i * (segWidth + gap)
            val trackRect = RectF(left, 0f, left + segWidth, heightPx.toFloat())
            canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

            val fill = (exactSegments - i).coerceIn(0f, 1f)
            if (fill > 0.01f) {
                val fillRect = RectF(left, 0f, left + segWidth * fill, heightPx.toFloat())
                canvas.drawRoundRect(fillRect, radius, radius, activePaint)
            }
        }
        return bitmap
    }

    fun renderDualStreamSparkline(
        context: Context,
        downloadHistory: List<Float>,
        uploadHistory: List<Float>,
        dividerColorInt: Int,
        downloadColorInt: Int = 0xFF38BDF8.toInt(),
        uploadColorInt: Int = 0xFFA78BFA.toInt(),
        widthDp: Float = 220f,
        heightDp: Float = 56f,
        scaleMode: SparklineScaleMode = SparklineScaleMode.AUTO_SCALE
    ): Bitmap {
        val widthPx = dpToPx(context, widthDp).toInt().coerceAtLeast(48)
        val heightPx = dpToPx(context, heightDp).toInt().coerceAtLeast(28)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val centerY = heightPx / 2f
        val halfHeight = (centerY - dpToPx(context, 3f)).coerceAtLeast(4f)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(context, 1f)
            color = dividerColorInt
        }
        canvas.drawLine(0f, centerY, widthPx.toFloat(), centerY, dividerPaint)

        val maxSample = if (scaleMode == SparklineScaleMode.FIXED_100) {
            100f
        } else {
            max(1f, max(downloadHistory.maxOrNull() ?: 1f, uploadHistory.maxOrNull() ?: 1f))
        }

        drawCurveOnCanvas(
            context = context,
            canvas = canvas,
            samples = if (downloadHistory.size >= 2) downloadHistory else listOf(0f, 0f),
            maxSample = maxSample,
            widthPx = widthPx.toFloat(),
            centerY = centerY,
            halfHeight = halfHeight,
            upward = true,
            strokeColor = downloadColorInt
        )
        drawCurveOnCanvas(
            context = context,
            canvas = canvas,
            samples = if (uploadHistory.size >= 2) uploadHistory else listOf(0f, 0f),
            maxSample = maxSample,
            widthPx = widthPx.toFloat(),
            centerY = centerY,
            halfHeight = halfHeight,
            upward = false,
            strokeColor = uploadColorInt
        )

        return bitmap
    }

    private fun drawCurveOnCanvas(
        context: Context,
        canvas: Canvas,
        samples: List<Float>,
        maxSample: Float,
        widthPx: Float,
        centerY: Float,
        halfHeight: Float,
        upward: Boolean,
        strokeColor: Int
    ) {
        val stepX = widthPx / (samples.size - 1).coerceAtLeast(1)
        val xs = FloatArray(samples.size)
        val ys = FloatArray(samples.size)

        for (i in samples.indices) {
            val norm = (samples[i] / maxSample).coerceIn(0f, 1f)
            xs[i] = i * stepX
            ys[i] = if (upward) centerY - norm * halfHeight else centerY + norm * halfHeight
        }

        val strokePath = Path().apply {
            moveTo(xs[0], ys[0])
            for (i in 0 until samples.size - 1) {
                val midX = (xs[i] + xs[i + 1]) / 2f
                cubicTo(midX, ys[i], midX, ys[i + 1], xs[i + 1], ys[i + 1])
            }
        }

        val fillPath = Path(strokePath).apply {
            lineTo(xs.last(), centerY)
            lineTo(xs.first(), centerY)
            close()
        }

        val topColor = Color.argb(78, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor))
        val bottomColor = Color.argb(6, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor))

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = if (upward) {
                LinearGradient(0f, centerY - halfHeight, 0f, centerY, topColor, bottomColor, Shader.TileMode.CLAMP)
            } else {
                LinearGradient(0f, centerY, 0f, centerY + halfHeight, bottomColor, topColor, Shader.TileMode.CLAMP)
            }
        }
        canvas.drawPath(fillPath, fillPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(context, 1.8f)
            strokeCap = Paint.Cap.ROUND
            color = strokeColor
        }
        canvas.drawPath(strokePath, strokePaint)
    }

    fun renderThermalSpectrumBar(
        context: Context,
        celsius: Float,
        surfaceColorInt: Int,
        widthDp: Float = 180f,
        heightDp: Float = 18f
    ): Bitmap {
        val widthPx = dpToPx(context, widthDp).toInt().coerceAtLeast(48)
        val heightPx = dpToPx(context, heightDp).toInt().coerceAtLeast(16)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val thumbRadius = dpToPx(context, 6f)
        val edgeMargin = thumbRadius + dpToPx(context, 2f)
        val barHeight = dpToPx(context, 7f)
        val barTop = (heightPx - barHeight) / 2f
        val usableWidth = (widthPx - edgeMargin * 2f).coerceAtLeast(1f)

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                edgeMargin,
                0f,
                widthPx - edgeMargin,
                0f,
                intArrayOf(
                    0xFF38BDF8.toInt(),
                    0xFF2DD4BF.toInt(),
                    0xFFFBBF24.toInt(),
                    0xFFFB7185.toInt()
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val barRect = RectF(edgeMargin, barTop, widthPx - edgeMargin, barTop + barHeight)
        canvas.drawRoundRect(barRect, barHeight / 2f, barHeight / 2f, barPaint)

        val norm = ((celsius - 20f) / 35f).coerceIn(0f, 1f)
        val thumbX = edgeMargin + usableWidth * norm
        val thumbY = heightPx / 2f

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = surfaceColorInt
        }
        canvas.drawCircle(thumbX, thumbY, thumbRadius + dpToPx(context, 1.5f), haloPaint)

        val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        canvas.drawCircle(thumbX, thumbY, thumbRadius, thumbPaint)

        return bitmap
    }
}
