package com.rudrapatel67.netspeedmonitor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path

object GraphPainter {
    fun createGraphBitmap(
        speeds: List<Long>,
        maxSpeed: Long,
        width: Int = 400,
        height: Int = 100
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Material 3 style colors (Primary tone)
        val fillColor = Color.parseColor("#4D6650A4") // Semi-transparent purple
        val lineColor = Color.parseColor("#6650A4") // Solid purple
        val barColor = Color.parseColor("#336650A4") // Very light for bar background

        val fillPaint = Paint().apply {
            color = fillColor
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val linePaint = Paint().apply {
            color = lineColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
            isAntiAlias = true
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        
        val barPaint = Paint().apply {
            color = barColor
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        if (speeds.isEmpty()) return bitmap

        val pointCount = 30 // Track last 30 points
        val stepX = width.toFloat() / (pointCount - 1).coerceAtLeast(1)
        val maxVal = maxSpeed.coerceAtLeast(1024L).toFloat() // Min scale 1KB/s

        val linePath = Path()
        val fillPath = Path()
        
        val paddedSpeeds = MutableList(pointCount) { 0L }
        val startIndex = (pointCount - speeds.size).coerceAtLeast(0)
        speeds.takeLast(pointCount).forEachIndexed { index, speed ->
            paddedSpeeds[startIndex + index] = speed
        }

        paddedSpeeds.forEachIndexed { index, speed ->
            val x = index * stepX
            val y = height - ((speed.toFloat() / maxVal) * height).coerceIn(0f, height.toFloat())
            
            // Draw subtle bar behind
            val barWidth = stepX * 0.7f
            canvas.drawRect(x - barWidth/2, y, x + barWidth/2, height.toFloat(), barPaint)

            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, height.toFloat()) // Start from bottom
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            
            if (index == pointCount - 1) {
                fillPath.lineTo(x, height.toFloat()) // End at bottom
                fillPath.close()
            }
        }
        
        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)

        return bitmap
    }
}
