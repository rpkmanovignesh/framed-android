package com.rpkmanov.framed.media

import com.rpkmanov.framed.data.PhotoAdjustments

object ImageMath {
    private const val LR = 0.213f
    private const val LG = 0.715f
    private const val LB = 0.072f

    /**
     * Builds a 4x5 row-major color matrix in 0..255 channel space.
     * Applies saturation, contrast/fade, white balance and exposure-like lift.
     */
    fun buildColorMatrix(adjustments: PhotoAdjustments): FloatArray {
        val a = adjustments.clamped()
        val saturation = 1f + a.saturation
        val fade = a.fade
        val contrast = (1f + a.contrast) * (1f - 0.32f * fade)

        val sr = LR * (1f - saturation) + saturation
        val sg = LG * (1f - saturation)
        val sb = LB * (1f - saturation)
        val gr = LR * (1f - saturation)
        val gg = LG * (1f - saturation) + saturation
        val gb = LB * (1f - saturation)
        val br = LR * (1f - saturation)
        val bg = LG * (1f - saturation)
        val bb = LB * (1f - saturation) + saturation

        val pivot = 127.5f
        val fadeLift = fade * 42f
        val exposureLift = a.exposure * 58f
        val temp = a.temperature * 34f
        val tint = a.tint

        val rOffset = pivot * (1f - contrast) + fadeLift + exposureLift + temp + tint * 10f
        val gOffset = pivot * (1f - contrast) + fadeLift + exposureLift + temp * 8f - tint * 18f
        val bOffset = pivot * (1f - contrast) + fadeLift + exposureLift - temp + tint * 10f

        return floatArrayOf(
            sr * contrast, sg * contrast, sb * contrast, 0f, rOffset,
            gr * contrast, gg * contrast, gb * contrast, 0f, gOffset,
            br * contrast, bg * contrast, bb * contrast, 0f, bOffset,
            0f, 0f, 0f, 1f, 0f,
        )
    }
}
