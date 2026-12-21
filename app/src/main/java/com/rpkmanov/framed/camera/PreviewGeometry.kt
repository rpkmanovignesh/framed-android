package com.rpkmanov.framed.camera

/**
 * Converts normalized coordinates in the viewfinder into normalized
 * coordinates in the raw analysis image.
 *
 * Camera analysis frames are often rotated relative to the display, are
 * mirrored for the front lens, and are center-cropped by the viewfinder's
 * aspect ratio. Keeping this mapping pure makes it testable and keeps every
 * assist frame aligned with what the photographer actually sees.
 */
object PreviewGeometry {

    data class RawPoint(val x: Float, val y: Float)

    fun rawPoint(
        previewX: Float,
        previewY: Float,
        rotationDegrees: Int,
        frontCamera: Boolean,
        rawWidth: Int,
        rawHeight: Int,
        viewAspect: Float,
    ): RawPoint {
        val px = previewX.coerceIn(0f, 1f)
        val py = previewY.coerceIn(0f, 1f)
        if (rawWidth <= 0 || rawHeight <= 0) return RawPoint(0f, 0f)
        val rotation = ((rotationDegrees % 360) + 360) % 360
        val sideways = rotation == 90 || rotation == 270
        val uprightW = if (sideways) rawHeight else rawWidth
        val uprightH = if (sideways) rawWidth else rawHeight
        val sensorAspect = uprightW.toFloat() / uprightH.toFloat().coerceAtLeast(1f)
        val safeViewAspect = viewAspect.coerceIn(0.2f, 3f)

        val visibleX: Float
        val visibleY: Float
        val offsetX: Float
        val offsetY: Float
        if (sensorAspect > safeViewAspect) {
            visibleX = safeViewAspect / sensorAspect
            visibleY = 1f
            offsetX = (1f - visibleX) / 2f
            offsetY = 0f
        } else {
            visibleX = 1f
            visibleY = sensorAspect / safeViewAspect
            offsetX = 0f
            offsetY = (1f - visibleY) / 2f
        }

        val sensorNX = if (frontCamera) 1f - px else px
        val u = (offsetX + sensorNX * visibleX).coerceIn(0f, 1f)
        val v = (offsetY + py * visibleY).coerceIn(0f, 1f)
        val rawNX: Float
        val rawNY: Float
        when (rotation) {
            90 -> {
                rawNX = v
                rawNY = 1f - u
            }
            180 -> {
                rawNX = 1f - u
                rawNY = 1f - v
            }
            270 -> {
                rawNX = 1f - v
                rawNY = u
            }
            else -> {
                rawNX = u
                rawNY = v
            }
        }
        return RawPoint(rawNX.coerceIn(0f, 1f), rawNY.coerceIn(0f, 1f))
    }
}
