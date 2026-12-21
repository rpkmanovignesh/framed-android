package com.rpkmanov.framed.media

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
}
