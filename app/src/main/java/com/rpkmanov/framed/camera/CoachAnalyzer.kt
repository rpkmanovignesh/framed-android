package com.rpkmanov.framed.camera

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class FrameReading(
    val brightness: Float = 0.5f,
    val contrast: Float = 0.2f,
    val subjectX: Float = 0.5f,
    val subjectY: Float = 0.5f,
    val targetX: Float = 1f / 3f,
    val targetY: Float = 1f / 3f,
    val score: Int = 0,
    val guidance: String = "Point the camera to scan",
    val exposureHint: String = "",
    val isAligned: Boolean = false,
)

object CoachAnalyzer {
    private val thirdPoints = arrayOf(
        1f / 3f to 1f / 3f,
        2f / 3f to 1f / 3f,
        1f / 3f to 2f / 3f,
        2f / 3f to 2f / 3f,
    )

    /**
     * Analyzes a luminance plane using edge energy to estimate where the visual subject sits,
     * then coaches the photographer toward the nearest rule-of-thirds intersection.
     */
    fun analyze(luma: ByteArray, width: Int, height: Int): FrameReading {
        if (width <= 0 || height <= 0 || luma.size < width * height) {
            return FrameReading()
        }
        val sampleStep = (minOf(width, height) / 72).coerceAtLeast(1)
        var count = 0
        var sum = 0.0
        var sumSq = 0.0
        var y = 0
        while (y < height) {
            val row = y * width
            var x = 0
            while (x < width) {
                val v = (luma[row + x].toInt() and 0xFF) / 255f
                sum += v
                sumSq += v * v
                count++
                x += sampleStep
            }
            y += sampleStep
        }
        if (count == 0) return FrameReading()
        val mean = (sum / count).toFloat()
        val variance = (sumSq / count - mean.toDouble() * mean).coerceAtLeast(0.0)
        val contrast = (sqrt(variance) / 0.34).toFloat().coerceIn(0f, 1f)

        // Build a coarse luminance map, then use local gradients as saliency.
        val gridW = 32
        val gridH = 24
        val cells = FloatArray(gridW * gridH)
        for (gy in 0 until gridH) {
            val y0 = (gy * height) / gridH
            val y1 = (((gy + 1) * height) / gridH).coerceAtLeast(y0 + 1).coerceAtMost(height)
            for (gx in 0 until gridW) {
                val x0 = (gx * width) / gridW
                val x1 = (((gx + 1) * width) / gridW).coerceAtLeast(x0 + 1).coerceAtMost(width)
                var cellSum = 0f
                var cellCount = 0
                var cy = y0
                while (cy < y1) {
                    val row = cy * width
                    var cx = x0
                    while (cx < x1) {
                        cellSum += (luma[row + cx].toInt() and 0xFF) / 255f
                        cellCount++
                        cx += 1
                    }
                    cy += 1
                }
                cells[gy * gridW + gx] = if (cellCount > 0) cellSum / cellCount else mean
            }
        }

        var weightedX = 0f
        var weightedY = 0f
        var totalWeight = 0f
        for (gy in 0 until gridH) {
            for (gx in 0 until gridW) {
                val here = cells[gy * gridW + gx]
                val left = cells[gy * gridW + (gx - 1).coerceAtLeast(0)]
                val right = cells[gy * gridW + (gx + 1).coerceAtMost(gridW - 1)]
                val up = cells[(gy - 1).coerceAtLeast(0) * gridW + gx]
                val down = cells[(gy + 1).coerceAtMost(gridH - 1) * gridW + gx]
                val gradX = abs(right - left)
                val gradY = abs(down - up)
                val edge = gradX * gradX + gradY * gradY
                val nx = (gx + 0.5f) / gridW
                val ny = (gy + 0.5f) / gridH
                val centerBias = 1f - 0.45f * hypot(nx - 0.5f, ny - 0.5f).coerceAtMost(0.71f) / 0.71f
                val weight = (edge + 0.00002f) * centerBias
                weightedX += nx * weight
                weightedY += ny * weight
                totalWeight += weight
            }
        }

        val subjectX: Float
        val subjectY: Float
        if (totalWeight > 0f) {
            subjectX = (weightedX / totalWeight).coerceIn(0.06f, 0.94f)
            subjectY = (weightedY / totalWeight).coerceIn(0.06f, 0.94f)
        } else {
            subjectX = 0.5f
            subjectY = 0.5f
        }

        var targetX = thirdPoints[0].first
        var targetY = thirdPoints[0].second
        var bestDistance = Float.MAX_VALUE
        for ((tx, ty) in thirdPoints) {
            val d = hypot(subjectX - tx, subjectY - ty)
            if (d < bestDistance) {
                bestDistance = d
                targetX = tx
                targetY = ty
            }
        }

        val score = (100f - (bestDistance / 0.26f).coerceIn(0f, 1f) * 92f)
            .roundToInt().coerceIn(8, 100)
        val isAligned = score >= 82

        val dx = targetX - subjectX
        val dy = targetY - subjectY
        val moveCameraX = when {
            dx > 0.055f -> "left"
            dx < -0.055f -> "right"
            else -> null
        }
        val moveCameraY = when {
            dy > 0.055f -> "up"
            dy < -0.055f -> "down"
            else -> null
        }

        val exposureHint = when {
            mean < 0.24f -> "Low light — find a brighter angle"
            mean > 0.8f -> "Bright scene — ease exposure down"
            contrast < 0.1f -> "Flat light — look for stronger contrast"
            else -> ""
        }

        val guidance = when {
            isAligned -> "Composition locked — hold steady"
            mean < 0.18f -> "Too dark to read — find more light"
            else -> when {
                moveCameraX != null && moveCameraY != null ->
                    "Move $moveCameraX, tilt $moveCameraY"
                moveCameraX != null -> "Move $moveCameraX to land on the grid"
                moveCameraY != null -> "Tilt $moveCameraY to land on the grid"
                else -> "Hold steady — almost on the grid"
            }
        }

        return FrameReading(
            brightness = mean.coerceIn(0f, 1f),
            contrast = contrast,
            subjectX = subjectX,
            subjectY = subjectY,
            targetX = targetX,
            targetY = targetY,
            score = score,
            guidance = guidance,
            exposureHint = exposureHint,
            isAligned = isAligned,
        )
    }
}
