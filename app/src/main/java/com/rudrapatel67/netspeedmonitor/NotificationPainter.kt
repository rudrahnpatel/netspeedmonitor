package com.rudrapatel67.netspeedmonitor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.rudrapatel67.netspeedmonitor.data.GlobalSpeedUnit
import com.rudrapatel67.netspeedmonitor.data.NotificationStyle
import com.rudrapatel67.netspeedmonitor.data.SpeedDisplayMode

object NotificationPainter {

    fun formatSpeedParts(
        bytesPerSecond: Long,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES
    ): Pair<String, String> {
        return when (speedUnit) {
            GlobalSpeedUnit.BYTES -> {
                val kb = bytesPerSecond / 1024.0
                val mb = kb / 1024.0
                when {
                    mb >= 1.0 -> Pair(String.format("%.1f", mb), "MB/s")
                    kb >= 0.1 -> Pair(String.format("%.1f", kb), "KB/s")
                    else -> Pair(bytesPerSecond.toString(), "B/s")
                }
            }
            GlobalSpeedUnit.BITS -> {
                val bits = bytesPerSecond * 8L
                val kbps = bits / 1000.0
                val mbps = kbps / 1000.0
                when {
                    mbps >= 1.0 -> Pair(String.format("%.1f", mbps), "Mbps")
                    kbps >= 0.1 -> Pair(String.format("%.1f", kbps), "Kbps")
                    else -> Pair("$bits", "bps")
                }
            }
        }
    }

    fun formatSpeed(
        bytesPerSecond: Long,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES
    ): String {
        val (valStr, unitStr) = formatSpeedParts(bytesPerSecond, speedUnit)
        return "$valStr $unitStr"
    }

    fun createNotificationBitmap(
        style: NotificationStyle,
        speedDisplayMode: SpeedDisplayMode = SpeedDisplayMode.SEPARATED,
        globalSpeedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES,
        downSpeed: Long,
        upSpeed: Long,
        maxDownSpeed: Long,
        maxUpSpeed: Long,
        downHistory: List<Long>,
        upHistory: List<Long>,
        width: Int = 800,
        height: Int = 180,
        accentArgb: Int? = null,
        isExpanded: Boolean = true
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat())

        // Color definitions - use accentArgb when provided, else default palette
        val downColor: Int
        val upColor: Int
        val combinedColor: Int
        if (accentArgb != null) {
            val accentHsv = FloatArray(3)
            Color.colorToHSV(accentArgb, accentHsv)
            val upHsv = floatArrayOf((accentHsv[0] + 60f) % 360f, accentHsv[1], accentHsv[2])
            downColor = accentArgb
            upColor = Color.HSVToColor(upHsv)
            combinedColor = accentArgb
        } else {
            downColor = Color.parseColor("#38BDF8")
            upColor = Color.parseColor("#C084FC")
            combinedColor = Color.parseColor("#34D399")
        }
        val downTrackColor = Color.argb(60, Color.red(downColor), Color.green(downColor), Color.blue(downColor))
        val upTrackColor = Color.argb(60, Color.red(upColor), Color.green(upColor), Color.blue(upColor))
        val combinedTrackColor = Color.argb(60, Color.red(combinedColor), Color.green(combinedColor), Color.blue(combinedColor))
        val textPrimary = Color.parseColor("#FFFFFF")
        val textMuted = Color.parseColor("#94A3B8")
        val dividerColor = Color.parseColor("#333842")

        when (style) {
            NotificationStyle.CIRCULAR_GAUGE -> {
                if (speedDisplayMode == SpeedDisplayMode.COMBINED) {
                    drawCombinedCircularStyle(
                        canvas, bounds, downSpeed + upSpeed, maxDownSpeed + maxUpSpeed,
                        combinedColor, combinedTrackColor, textPrimary, textMuted, globalSpeedUnit, isExpanded
                    )
                } else {
                    drawCircularStyle(
                        canvas, bounds, downSpeed, upSpeed, maxDownSpeed, maxUpSpeed,
                        downColor, downTrackColor, upColor, upTrackColor, textPrimary, textMuted, globalSpeedUnit, isExpanded
                    )
                }
            }
            NotificationStyle.PROGRESS_BAR -> {
                if (speedDisplayMode == SpeedDisplayMode.COMBINED) {
                    drawCombinedProgressBarStyle(
                        canvas, bounds, downSpeed + upSpeed, maxDownSpeed + maxUpSpeed,
                        combinedColor, combinedTrackColor, textPrimary, textMuted, globalSpeedUnit, isExpanded
                    )
                } else {
                    drawProgressBarStyle(
                        canvas, bounds, downSpeed, upSpeed, maxDownSpeed, maxUpSpeed,
                        downColor, downTrackColor, upColor, upTrackColor, textPrimary, textMuted, globalSpeedUnit, isExpanded
                    )
                }
            }
            NotificationStyle.GRAPH -> {
                if (speedDisplayMode == SpeedDisplayMode.COMBINED) {
                    val combinedHistory = if (downHistory.size == upHistory.size && downHistory.isNotEmpty()) {
                        downHistory.zip(upHistory) { d, u -> d + u }
                    } else downHistory
                    drawCombinedGraphStyle(
                        canvas, bounds, downSpeed + upSpeed, maxDownSpeed + maxUpSpeed,
                        combinedHistory, combinedColor, textPrimary, textMuted, globalSpeedUnit, isExpanded
                    )
                } else {
                    drawGraphStyle(
                        canvas, bounds, downSpeed, upSpeed, maxDownSpeed, maxUpSpeed,
                        downHistory, upHistory, downColor, upColor, textPrimary, textMuted, dividerColor, globalSpeedUnit, isExpanded
                    )
                }
            }
        }

        return bitmap
    }

    private fun drawCircularStyle(
        canvas: Canvas,
        bounds: RectF,
        downSpeed: Long,
        upSpeed: Long,
        maxDownSpeed: Long,
        maxUpSpeed: Long,
        downColor: Int,
        downTrackColor: Int,
        upColor: Int,
        upTrackColor: Int,
        textPrimary: Int,
        textMuted: Int,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES,
        isExpanded: Boolean = true
    ) {
        val leftMargin = 30f
        val rightMargin = bounds.right - 30f
        val safeMaxDown = maxOf(1L, maxDownSpeed, downSpeed)
        val safeMaxUp = maxOf(1L, maxUpSpeed, upSpeed)

        if (isExpanded) {
            val labelPaintLeft = Paint().apply {
                color = textMuted
                textSize = 20f
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val labelPaintRight = Paint().apply {
                color = textMuted
                textSize = 20f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Current", leftMargin, 30f, labelPaintLeft)
            canvas.drawText("Max", rightMargin, 30f, labelPaintRight)

            val ringDiameter = 100f
            val ringRadius = ringDiameter / 2f
            val strokeWidth = 10f
            val ringCenterY = 108f

            // Down Gauge (Left side)
            val downCenterX = leftMargin + ringRadius + 10f
            drawSingleGaugeRing(
                canvas, downCenterX, ringCenterY, ringRadius - strokeWidth / 2, strokeWidth,
                downSpeed, safeMaxDown, downColor, downTrackColor, "↓", textPrimary, textMuted, speedUnit
            )

            val downMaxStr = formatSpeed(safeMaxDown, speedUnit)
            val textPaintDownMax = Paint().apply {
                color = textPrimary
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val labelPaintDown = Paint().apply {
                color = textMuted
                textSize = 16f
                isAntiAlias = true
            }
            val textX1 = downCenterX + ringRadius + 16f
            canvas.drawText("Down Max", textX1, ringCenterY - 6f, labelPaintDown)
            canvas.drawText(downMaxStr, textX1, ringCenterY + 20f, textPaintDownMax)

            // Up Gauge (Right side)
            val upCenterX = bounds.width() / 2f + ringRadius + 10f
            drawSingleGaugeRing(
                canvas, upCenterX, ringCenterY, ringRadius - strokeWidth / 2, strokeWidth,
                upSpeed, safeMaxUp, upColor, upTrackColor, "↑", textPrimary, textMuted, speedUnit
            )

            val upMaxStr = formatSpeed(safeMaxUp, speedUnit)
            val textPaintUpMax = Paint().apply {
                color = textPrimary
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val labelPaintUp = Paint().apply {
                color = textMuted
                textSize = 16f
                isAntiAlias = true
            }
            val textX2 = upCenterX + ringRadius + 16f
            canvas.drawText("Up Max", textX2, ringCenterY - 6f, labelPaintUp)
            canvas.drawText(upMaxStr, textX2, ringCenterY + 20f, textPaintUpMax)

        } else {
            val availableHeight = bounds.bottom - bounds.top
            val ringDiameter = availableHeight.coerceAtMost(80f)
            val ringRadius = ringDiameter / 2f
            val strokeWidth = 8f
            val ringCenterY = bounds.top + availableHeight / 2f

            // Down Gauge (Left half)
            val leftCenterX = leftMargin + ringRadius + 10f
            drawSingleGaugeRing(
                canvas, leftCenterX, ringCenterY, ringRadius - strokeWidth / 2, strokeWidth,
                downSpeed, safeMaxDown, downColor, downTrackColor, "↓", textPrimary, textMuted, speedUnit
            )
            val downSpeedStr = "↓ ${formatSpeed(downSpeed, speedUnit)}"
            val textPaintDown = Paint().apply {
                color = downColor
                textSize = 24f
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText(downSpeedStr, leftCenterX + ringRadius + 16f, ringCenterY + 8f, textPaintDown)

            // Up Gauge (Right half)
            val rightCenterX = bounds.width() / 2f + ringRadius + 10f
            drawSingleGaugeRing(
                canvas, rightCenterX, ringCenterY, ringRadius - strokeWidth / 2, strokeWidth,
                upSpeed, safeMaxUp, upColor, upTrackColor, "↑", textPrimary, textMuted, speedUnit
            )
            val upSpeedStr = "↑ ${formatSpeed(upSpeed, speedUnit)}"
            val textPaintUp = Paint().apply {
                color = upColor
                textSize = 24f
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText(upSpeedStr, rightCenterX + ringRadius + 16f, ringCenterY + 8f, textPaintUp)
        }
    }

    private fun drawCombinedCircularStyle(
        canvas: Canvas,
        bounds: RectF,
        totalSpeed: Long,
        maxTotalSpeed: Long,
        accentColor: Int,
        trackColor: Int,
        textPrimary: Int,
        textMuted: Int,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES,
        isExpanded: Boolean = true
    ) {
        val leftMargin = 30f
        val rightMargin = bounds.right - 30f
        val safeMax = maxOf(1L, maxTotalSpeed, totalSpeed)

        if (isExpanded) {
            val labelPaintLeft = Paint().apply {
                color = textMuted
                textSize = 22f
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val labelPaintRight = Paint().apply {
                color = textMuted
                textSize = 22f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Current", leftMargin, 38f, labelPaintLeft)
            canvas.drawText("Max", rightMargin, 38f, labelPaintRight)

            val ringDiameter = 110f
            val ringRadius = ringDiameter / 2f
            val strokeWidth = 11f
            val ringCenterY = 110f
            val centerX = leftMargin + ringRadius + 20f

            drawSingleGaugeRing(
                canvas, centerX, ringCenterY, ringRadius - strokeWidth / 2, strokeWidth,
                totalSpeed, safeMax, accentColor, trackColor, "↕", textPrimary, textMuted, speedUnit
            )

            val speedStr = formatSpeed(totalSpeed, speedUnit)
            val maxStr = formatSpeed(safeMax, speedUnit)

            val textX = centerX + ringRadius + 30f
            val valPaint = Paint().apply {
                color = textPrimary
                textSize = 30f
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText(speedStr, textX, ringCenterY - 8f, valPaint)

            val maxValPaint = Paint().apply {
                color = textPrimary
                textSize = 30f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(maxStr, rightMargin, ringCenterY - 8f, maxValPaint)

            val subPaint = Paint().apply {
                color = textMuted
                textSize = 18f
                isAntiAlias = true
            }
            canvas.drawText("Combined Speed", textX, ringCenterY + 24f, subPaint)

            val maxSubPaint = Paint().apply {
                color = textMuted
                textSize = 18f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Max Combined", rightMargin, ringCenterY + 24f, maxSubPaint)
        } else {
            val availableHeight = bounds.bottom - bounds.top
            val ringDiameter = availableHeight.coerceAtMost(80f)
            val ringRadius = ringDiameter / 2f
            val strokeWidth = 8f

            val centerX = leftMargin + ringRadius + 10f
            val ringCenterY = bounds.top + availableHeight / 2f

            drawSingleGaugeRing(
                canvas, centerX, ringCenterY, ringRadius - strokeWidth / 2, strokeWidth,
                totalSpeed, safeMax, accentColor, trackColor, "↕", textPrimary, textMuted, speedUnit
            )

            val speedStr = formatSpeed(totalSpeed, speedUnit)
            val maxStr = "Max: ${formatSpeed(safeMax, speedUnit)}"

            val labelX = centerX + ringRadius + 20f
            val textPaint = Paint().apply {
                color = textPrimary
                textSize = 28f
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText(speedStr, labelX, ringCenterY + 10f, textPaint)

            val maxPaint = Paint().apply {
                color = textMuted
                textSize = 24f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(maxStr, rightMargin, ringCenterY + 10f, maxPaint)
        }
    }

    private fun drawSingleGaugeRing(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        strokeWidth: Float,
        speed: Long,
        maxSpeed: Long,
        accentColor: Int,
        trackColor: Int,
        arrowSymbol: String,
        textColor: Int,
        mutedColor: Int,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES
    ) {
        val oval = RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius)

        val trackPaint = Paint().apply {
            color = trackColor
            setStyle(Paint.Style.STROKE)
            this.strokeWidth = strokeWidth
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
        }

        val startAngle = 135f
        val sweepMaxAngle = 270f
        canvas.drawArc(oval, startAngle, sweepMaxAngle, false, trackPaint)

        val safeMax = maxOf(1L, maxSpeed, speed)
        val ratio = (speed.toFloat() / safeMax.toFloat()).coerceIn(0.05f, 1.0f)
        val activeSweep = ratio * sweepMaxAngle

        val activePaint = Paint().apply {
            color = accentColor
            setStyle(Paint.Style.STROKE)
            this.strokeWidth = strokeWidth
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(oval, startAngle, activeSweep, false, activePaint)

        val arrowPaint = Paint().apply {
            color = accentColor
            textSize = radius * 0.35f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(arrowSymbol, centerX, centerY - radius * 0.3f, arrowPaint)

        val (valStr, unitStr) = formatSpeedParts(speed, speedUnit)
        val valPaint = Paint().apply {
            color = textColor
            textSize = radius * 0.42f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(valStr, centerX, centerY + radius * 0.15f, valPaint)

        val unitPaint = Paint().apply {
            color = mutedColor
            textSize = radius * 0.28f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(unitStr, centerX, centerY + radius * 0.55f, unitPaint)
    }

    private fun drawProgressBarStyle(
        canvas: Canvas,
        bounds: RectF,
        downSpeed: Long,
        upSpeed: Long,
        maxDownSpeed: Long,
        maxUpSpeed: Long,
        downColor: Int,
        downTrackColor: Int,
        upColor: Int,
        upTrackColor: Int,
        textPrimary: Int,
        textMuted: Int,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES,
        isExpanded: Boolean = true
    ) {
        val leftMargin = 30f
        val rightMargin = bounds.right - 30f
        val safeMaxDown = maxOf(1L, maxDownSpeed, downSpeed)
        val safeMaxUp = maxOf(1L, maxUpSpeed, upSpeed)

        if (isExpanded) {
            val labelPaintLeft = Paint().apply {
                color = textMuted
                textSize = 20f
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val labelPaintRight = Paint().apply {
                color = textMuted
                textSize = 20f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Current", leftMargin, 30f, labelPaintLeft)
            canvas.drawText("Max", rightMargin, 30f, labelPaintRight)

            // Download Row
            val downStr = "↓ ${formatSpeed(downSpeed, speedUnit)}"
            val maxDownStr = formatSpeed(safeMaxDown, speedUnit)

            val downPaintLeft = Paint().apply {
                color = downColor
                textSize = 26f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val maxPaintRight = Paint().apply {
                color = textPrimary
                textSize = 26f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }

            val valY1 = 80f
            canvas.drawText(downStr, leftMargin, valY1, downPaintLeft)
            canvas.drawText(maxDownStr, rightMargin, valY1, maxPaintRight)

            val downWidth = downPaintLeft.measureText(downStr)
            val maxDownWidth = maxPaintRight.measureText(maxDownStr)

            val barLeft1 = leftMargin + downWidth + 18f
            val barRight1 = rightMargin - maxDownWidth - 18f
            val barTop1 = 66f
            val barHeight = 12f

            if (barRight1 > barLeft1 + 20f) {
                val trackPaint = Paint().apply {
                    color = downTrackColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                canvas.drawRoundRect(RectF(barLeft1, barTop1, barRight1, barTop1 + barHeight), 6f, 6f, trackPaint)

                val ratio = (downSpeed.toFloat() / safeMaxDown.toFloat()).coerceIn(0.04f, 1.0f)
                val activePaint = Paint().apply {
                    color = downColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                canvas.drawRoundRect(RectF(barLeft1, barTop1, barLeft1 + (barRight1 - barLeft1) * ratio, barTop1 + barHeight), 6f, 6f, activePaint)
            }

            // Upload Row
            val upStr = "↑ ${formatSpeed(upSpeed, speedUnit)}"
            val maxUpStr = formatSpeed(safeMaxUp, speedUnit)

            val upPaintLeft = Paint().apply {
                color = upColor
                textSize = 26f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }

            val valY2 = 142f
            canvas.drawText(upStr, leftMargin, valY2, upPaintLeft)
            canvas.drawText(maxUpStr, rightMargin, valY2, maxPaintRight)

            val upWidth = upPaintLeft.measureText(upStr)
            val maxUpWidth = maxPaintRight.measureText(maxUpStr)

            val barLeft2 = leftMargin + upWidth + 18f
            val barRight2 = rightMargin - maxUpWidth - 18f
            val barTop2 = 128f

            if (barRight2 > barLeft2 + 20f) {
                val trackPaint = Paint().apply {
                    color = upTrackColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                canvas.drawRoundRect(RectF(barLeft2, barTop2, barRight2, barTop2 + barHeight), 6f, 6f, trackPaint)

                val ratio = (upSpeed.toFloat() / safeMaxUp.toFloat()).coerceIn(0.04f, 1.0f)
                val activePaint = Paint().apply {
                    color = upColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                canvas.drawRoundRect(RectF(barLeft2, barTop2, barLeft2 + (barRight2 - barLeft2) * ratio, barTop2 + barHeight), 6f, 6f, activePaint)
            }
        } else {
            // Collapsed 2 Rows Layout
            val downStr = "↓ ${formatSpeed(downSpeed, speedUnit)}"
            val maxDownStr = formatSpeed(safeMaxDown, speedUnit)

            val downPaintLeft = Paint().apply {
                color = downColor
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val maxPaintRight = Paint().apply {
                color = textPrimary
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }

            val valY1 = 40f
            canvas.drawText(downStr, leftMargin, valY1, downPaintLeft)
            canvas.drawText(maxDownStr, rightMargin, valY1, maxPaintRight)

            val downWidth = downPaintLeft.measureText(downStr)
            val maxDownWidth = maxPaintRight.measureText(maxDownStr)

            val barLeft1 = leftMargin + downWidth + 14f
            val barRight1 = rightMargin - maxDownWidth - 14f
            val barTop1 = 28f
            val barHeight = 10f

            if (barRight1 > barLeft1 + 15f) {
                val trackPaint = Paint().apply {
                    color = downTrackColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                canvas.drawRoundRect(RectF(barLeft1, barTop1, barRight1, barTop1 + barHeight), 5f, 5f, trackPaint)

                val ratio = (downSpeed.toFloat() / safeMaxDown.toFloat()).coerceIn(0.04f, 1.0f)
                val activePaint = Paint().apply {
                    color = downColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                canvas.drawRoundRect(RectF(barLeft1, barTop1, barLeft1 + (barRight1 - barLeft1) * ratio, barTop1 + barHeight), 5f, 5f, activePaint)
            }

            // Upload Row
            val upStr = "↑ ${formatSpeed(upSpeed, speedUnit)}"
            val maxUpStr = formatSpeed(safeMaxUp, speedUnit)

            val upPaintLeft = Paint().apply {
                color = upColor
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }

            val valY2 = 82f
            canvas.drawText(upStr, leftMargin, valY2, upPaintLeft)
            canvas.drawText(maxUpStr, rightMargin, valY2, maxPaintRight)

            val upWidth = upPaintLeft.measureText(upStr)
            val maxUpWidth = maxPaintRight.measureText(maxUpStr)

            val barLeft2 = leftMargin + upWidth + 14f
            val barRight2 = rightMargin - maxUpWidth - 14f
            val barTop2 = 70f

            if (barRight2 > barLeft2 + 15f) {
                val trackPaint = Paint().apply {
                    color = upTrackColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                canvas.drawRoundRect(RectF(barLeft2, barTop2, barRight2, barTop2 + barHeight), 5f, 5f, trackPaint)

                val ratio = (upSpeed.toFloat() / safeMaxUp.toFloat()).coerceIn(0.04f, 1.0f)
                val activePaint = Paint().apply {
                    color = upColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                canvas.drawRoundRect(RectF(barLeft2, barTop2, barLeft2 + (barRight2 - barLeft2) * ratio, barTop2 + barHeight), 5f, 5f, activePaint)
            }
        }
    }

    private fun drawCombinedProgressBarStyle(
        canvas: Canvas,
        bounds: RectF,
        totalSpeed: Long,
        maxTotalSpeed: Long,
        accentColor: Int,
        trackColor: Int,
        textPrimary: Int,
        textMuted: Int,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES,
        isExpanded: Boolean = true
    ) {
        val leftMargin = 30f
        val rightMargin = bounds.right - 30f
        val safeMax = maxOf(1L, maxTotalSpeed, totalSpeed)

        if (isExpanded) {
            val labelPaintLeft = Paint().apply {
                color = textMuted
                textSize = 22f
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val labelPaintRight = Paint().apply {
                color = textMuted
                textSize = 22f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Current", leftMargin, 38f, labelPaintLeft)
            canvas.drawText("Max", rightMargin, 38f, labelPaintRight)

            val speedStr = formatSpeed(totalSpeed, speedUnit)
            val maxStr = formatSpeed(safeMax, speedUnit)

            val valPaintLeft = Paint().apply {
                color = textPrimary
                textSize = 32f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val valPaintRight = Paint().apply {
                color = textPrimary
                textSize = 32f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }

            val valY = 102f
            canvas.drawText(speedStr, leftMargin, valY, valPaintLeft)
            canvas.drawText(maxStr, rightMargin, valY, valPaintRight)

            val speedWidth = valPaintLeft.measureText(speedStr)
            val maxWidth = valPaintRight.measureText(maxStr)

            val barLeft = leftMargin + speedWidth + 24f
            val barRight = rightMargin - maxWidth - 24f
            val barTop = 86f
            val barHeight = 14f

            if (barRight > barLeft + 20f) {
                val trackPaint = Paint().apply {
                    color = trackColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                val trackRect = RectF(barLeft, barTop, barRight, barTop + barHeight)
                canvas.drawRoundRect(trackRect, 7f, 7f, trackPaint)

                val ratio = (totalSpeed.toFloat() / safeMax.toFloat()).coerceIn(0.04f, 1.0f)
                val activeWidth = (barRight - barLeft) * ratio
                val activePaint = Paint().apply {
                    color = accentColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                val activeRect = RectF(barLeft, barTop, barLeft + activeWidth, barTop + barHeight)
                canvas.drawRoundRect(activeRect, 7f, 7f, activePaint)
            }
        } else {
            // Collapsed Single Row Layout
            val speedStr = formatSpeed(totalSpeed, speedUnit)
            val maxStr = formatSpeed(safeMax, speedUnit)

            val valPaintLeft = Paint().apply {
                color = textPrimary
                textSize = 30f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val valPaintRight = Paint().apply {
                color = textPrimary
                textSize = 30f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }

            val valY = 62f
            canvas.drawText(speedStr, leftMargin, valY, valPaintLeft)
            canvas.drawText(maxStr, rightMargin, valY, valPaintRight)

            val speedWidth = valPaintLeft.measureText(speedStr)
            val maxWidth = valPaintRight.measureText(maxStr)

            val barLeft = leftMargin + speedWidth + 20f
            val barRight = rightMargin - maxWidth - 20f
            val barTop = 46f
            val barHeight = 14f

            if (barRight > barLeft + 20f) {
                val trackPaint = Paint().apply {
                    color = trackColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                val trackRect = RectF(barLeft, barTop, barRight, barTop + barHeight)
                canvas.drawRoundRect(trackRect, 7f, 7f, trackPaint)

                val ratio = (totalSpeed.toFloat() / safeMax.toFloat()).coerceIn(0.04f, 1.0f)
                val activeWidth = (barRight - barLeft) * ratio
                val activePaint = Paint().apply {
                    color = accentColor
                    setStyle(Paint.Style.FILL)
                    isAntiAlias = true
                }
                val activeRect = RectF(barLeft, barTop, barLeft + activeWidth, barTop + barHeight)
                canvas.drawRoundRect(activeRect, 7f, 7f, activePaint)
            }
        }
    }

    private fun drawGraphStyle(
        canvas: Canvas,
        bounds: RectF,
        downSpeed: Long,
        upSpeed: Long,
        maxDownSpeed: Long,
        maxUpSpeed: Long,
        downHistory: List<Long>,
        upHistory: List<Long>,
        downColor: Int,
        upColor: Int,
        textPrimary: Int,
        textMuted: Int,
        dividerColor: Int,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES,
        isExpanded: Boolean = true
    ) {
        val leftMargin = 30f
        val rightMargin = bounds.right - 30f
        val safeMaxDown = maxOf(1L, maxDownSpeed, downSpeed)
        val safeMaxUp = maxOf(1L, maxUpSpeed, upSpeed)

        if (isExpanded) {
            val labelPaintLeft = Paint().apply {
                color = textMuted
                textSize = 20f
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val labelPaintRight = Paint().apply {
                color = textMuted
                textSize = 20f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Current", leftMargin, 28f, labelPaintLeft)
            canvas.drawText("Max", rightMargin, 28f, labelPaintRight)

            val availableWidth = rightMargin - leftMargin
            val halfWidth = (availableWidth - 30f) / 2f
            val sparklineTop = 68f
            val sparklineHeight = 85f

            // Down Graph (Left half)
            val downStr = "↓ ${formatSpeed(downSpeed, speedUnit)}"
            val maxDownStr = formatSpeed(safeMaxDown, speedUnit)

            val downValPaint = Paint().apply {
                color = downColor
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val maxDownValPaint = Paint().apply {
                color = textMuted
                textSize = 20f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }

            val divX = leftMargin + halfWidth + 15f
            canvas.drawText(downStr, leftMargin, 58f, downValPaint)
            canvas.drawText(maxDownStr, divX - 10f, 58f, maxDownValPaint)

            drawSingleGraphColumn(
                canvas, leftMargin, sparklineTop, halfWidth, sparklineHeight,
                downSpeed, safeMaxDown, downHistory, downColor, "", textPrimary, textMuted, speedUnit,
                drawHeaderText = false
            )

            val dividerPaint = Paint().apply {
                color = dividerColor
                strokeWidth = 2f
            }
            canvas.drawLine(divX, 35f, divX, bounds.bottom - 15f, dividerPaint)

            // Up Graph (Right half)
            val upStr = "↑ ${formatSpeed(upSpeed, speedUnit)}"
            val maxUpStr = formatSpeed(safeMaxUp, speedUnit)

            val upValPaint = Paint().apply {
                color = upColor
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val maxUpValPaint = Paint().apply {
                color = textMuted
                textSize = 20f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }

            canvas.drawText(upStr, divX + 15f, 58f, upValPaint)
            canvas.drawText(maxUpStr, rightMargin, 58f, maxUpValPaint)

            drawSingleGraphColumn(
                canvas, divX + 15f, sparklineTop, halfWidth, sparklineHeight,
                upSpeed, safeMaxUp, upHistory, upColor, "", textPrimary, textMuted, speedUnit,
                drawHeaderText = false
            )

        } else {
            val contentLeft = bounds.left + 30f
            val contentRight = bounds.right - 30f
            val graphTop = 10f
            val availableWidth = contentRight - contentLeft
            val halfWidth = (availableWidth - 30f) / 2f
            val graphHeight = bounds.bottom - 10f - graphTop

            drawSingleGraphColumn(
                canvas, contentLeft, graphTop, halfWidth, graphHeight,
                downSpeed, safeMaxDown, downHistory, downColor, "↓", textPrimary, textMuted, speedUnit,
                drawHeaderText = true
            )

            val divX = contentLeft + halfWidth + 15f
            val dividerPaint = Paint().apply {
                color = dividerColor
                strokeWidth = 2f
            }
            canvas.drawLine(divX, graphTop + 10f, divX, bounds.bottom - 15f, dividerPaint)

            drawSingleGraphColumn(
                canvas, divX + 15f, graphTop, halfWidth, graphHeight,
                upSpeed, safeMaxUp, upHistory, upColor, "↑", textPrimary, textMuted, speedUnit,
                drawHeaderText = true
            )
        }
    }

    private fun drawCombinedGraphStyle(
        canvas: Canvas,
        bounds: RectF,
        totalSpeed: Long,
        maxTotalSpeed: Long,
        history: List<Long>,
        accentColor: Int,
        textPrimary: Int,
        textMuted: Int,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES,
        isExpanded: Boolean = true
    ) {
        val leftMargin = 30f
        val rightMargin = bounds.right - 30f
        val safeMax = maxOf(1L, maxTotalSpeed, totalSpeed)

        if (isExpanded) {
            val labelPaintLeft = Paint().apply {
                color = textMuted
                textSize = 22f
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val labelPaintRight = Paint().apply {
                color = textMuted
                textSize = 22f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Current", leftMargin, 35f, labelPaintLeft)
            canvas.drawText("Max", rightMargin, 35f, labelPaintRight)

            val speedStr = "↕ ${formatSpeed(totalSpeed, speedUnit)}"
            val maxStr = formatSpeed(safeMax, speedUnit)

            val valPaintLeft = Paint().apply {
                color = accentColor
                textSize = 26f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            val valPaintRight = Paint().apply {
                color = textPrimary
                textSize = 26f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }

            canvas.drawText(speedStr, leftMargin, 70f, valPaintLeft)
            canvas.drawText(maxStr, rightMargin, 70f, valPaintRight)

            val sparklineTop = 82f
            val fullWidth = rightMargin - leftMargin
            val sparklineHeight = (bounds.bottom - 15f - sparklineTop).coerceAtLeast(20f)

            drawSingleGraphColumn(
                canvas, leftMargin, sparklineTop, fullWidth, sparklineHeight,
                totalSpeed, safeMax, history, accentColor, "", textPrimary, textMuted, speedUnit,
                drawHeaderText = false
            )
        } else {
            val contentLeft = bounds.left + 30f
            val contentRight = bounds.right - 30f
            val graphTop = 10f
            val fullWidth = contentRight - contentLeft
            val graphHeight = bounds.bottom - 10f - graphTop

            drawSingleGraphColumn(
                canvas, contentLeft, graphTop, fullWidth, graphHeight,
                totalSpeed, safeMax, history, accentColor, "↕", textPrimary, textMuted, speedUnit,
                drawHeaderText = true
            )
        }
    }

    private fun drawSingleGraphColumn(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        speed: Long,
        maxSpeed: Long,
        history: List<Long>,
        accentColor: Int,
        arrowSymbol: String,
        textPrimary: Int,
        textMuted: Int,
        speedUnit: GlobalSpeedUnit = GlobalSpeedUnit.BYTES,
        drawHeaderText: Boolean = true
    ) {
        val sparklineTop: Float
        val sparklineHeight: Float

        if (drawHeaderText) {
            val (valStr, unitStr) = formatSpeedParts(speed, speedUnit)

            val arrowPaint = Paint().apply {
                color = accentColor
                textSize = 20f
                isAntiAlias = true
            }
            canvas.drawText(arrowSymbol, left, top + 18f, arrowPaint)

            val valPaint = Paint().apply {
                color = textPrimary
                textSize = 24f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val valX = if (arrowSymbol.isNotEmpty()) left + 20f else left
            canvas.drawText(valStr, valX, top + 18f, valPaint)

            val unitX = valX + valPaint.measureText(valStr) + 6f
            val unitPaint = Paint().apply {
                color = textMuted
                textSize = 16f
                isAntiAlias = true
            }
            canvas.drawText(unitStr, unitX, top + 18f, unitPaint)

            sparklineTop = top + 30f
            sparklineHeight = (height - 35f).coerceAtLeast(20f)
        } else {
            sparklineTop = top
            sparklineHeight = height.coerceAtLeast(20f)
        }

        val sparklineBottom = sparklineTop + sparklineHeight

        val path = Path()
        val fillPath = Path()

        val data = if (history.isEmpty()) listOf(0L, 0L) else history
        val safeMax = maxOf(1f, maxSpeed.toFloat(), data.maxOrNull()?.toFloat() ?: 1f)

        val stepX = width / (data.size - 1).coerceAtLeast(1)

        path.moveTo(left, sparklineBottom - (data[0] / safeMax) * sparklineHeight)
        fillPath.moveTo(left, sparklineBottom)
        fillPath.lineTo(left, sparklineBottom - (data[0] / safeMax) * sparklineHeight)

        for (i in 1 until data.size) {
            val x = left + i * stepX
            val y = sparklineBottom - (data[i] / safeMax) * sparklineHeight
            path.lineTo(x, y)
            fillPath.lineTo(x, y)
        }

        fillPath.lineTo(left + width, sparklineBottom)
        fillPath.close()

        val fillGradient = LinearGradient(
            left, sparklineTop, left, sparklineBottom,
            Color.argb(80, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
            Color.argb(0, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
            Shader.TileMode.CLAMP
        )

        val fillPaint = Paint().apply {
            shader = fillGradient
            setStyle(Paint.Style.FILL)
            isAntiAlias = true
        }
        canvas.drawPath(fillPath, fillPaint)

        val strokePaint = Paint().apply {
            color = accentColor
            setStyle(Paint.Style.STROKE)
            strokeWidth = 4f
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(path, strokePaint)
    }
}
