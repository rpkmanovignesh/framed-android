package com.rpkmanov.framed.media

import kotlin.math.roundToInt

data class CropWindow(val left: Int, val top: Int, val width: Int, val height: Int)

object CropMath {
    /** Returns the largest centered crop of [srcWidth] x [srcHeight] matching [targetRatio] (w / h). */
    fun centerCrop(srcWidth: Int, srcHeight: Int, targetRatio: Float): CropWindow {
        if (srcWidth <= 0 || srcHeight <= 0 || targetRatio <= 0f) {
            return CropWindow(0, 0, srcWidth.coerceAtLeast(0), srcHeight.coerceAtLeast(0))
        }
        val srcRatio = srcWidth.toFloat() / srcHeight.toFloat()
        return if (srcRatio > targetRatio) {
            val width = (srcHeight * targetRatio).toInt().coerceIn(1, srcWidth)
            CropWindow((srcWidth - width) / 2, 0, width, srcHeight)
        } else {
            val height = (srcWidth / targetRatio).toInt().coerceIn(1, srcHeight)
            CropWindow(0, (srcHeight - height) / 2, srcWidth, height)
        }
    }

    /**
     * Converts a rectangle normalized to 0..1 in preview space into pixel
     * bounds inside the source bitmap. Values outside 0..1 are clamped and at
     * least a single pixel is kept.
     */
    fun normalizedCrop(
        sourceWidth: Int,
        sourceHeight: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
    ): CropWindow {
        if (sourceWidth <= 0 || sourceHeight <= 0) {
            return CropWindow(0, 0, sourceWidth.coerceAtLeast(0), sourceHeight.coerceAtLeast(0))
        }
        val safeLeft = left.coerceIn(0f, 1f)
        val safeRight = right.coerceIn(0f, 1f)
        val safeTop = top.coerceIn(0f, 1f)
        val safeBottom = bottom.coerceIn(0f, 1f)
        val l = minOf(safeLeft, safeRight)
        val r = maxOf(safeLeft, safeRight)
        val t = minOf(safeTop, safeBottom)
        val b = maxOf(safeTop, safeBottom)
        val x = (l * sourceWidth).roundToInt().coerceIn(0, sourceWidth - 1)
        val y = (t * sourceHeight).roundToInt().coerceIn(0, sourceHeight - 1)
        val x2 = (r * sourceWidth).roundToInt().coerceIn(x + 1, sourceWidth)
        val y2 = (b * sourceHeight).roundToInt().coerceIn(y + 1, sourceHeight)
        return CropWindow(x, y, x2 - x, y2 - y)
    }
}
