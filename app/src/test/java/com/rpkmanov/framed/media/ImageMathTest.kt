package com.rpkmanov.framed.media

import com.rpkmanov.framed.data.PhotoAdjustments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageMathTest {

    @Test
    fun neutralAdjustmentsProduceIdentityMatrix() {
        val m = ImageMath.buildColorMatrix(PhotoAdjustments.DEFAULT)
        val expected = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        assertEquals(expected.size, m.size)
        for (i in expected.indices) {
            assertEquals("index $i", expected[i], m[i], 0.0001f)
        }
    }

    @Test
    fun fullDesaturationMakesAllColorRowsEqual() {
        val m = ImageMath.buildColorMatrix(PhotoAdjustments(saturation = -1f))
        assertEquals(m[0], m[5], 0.0001f)
        assertEquals(m[0], m[10], 0.0001f)
        assertEquals(m[1], m[6], 0.0001f)
        assertEquals(m[1], m[11], 0.0001f)
        assertEquals(m[2], m[7], 0.0001f)
        assertEquals(m[2], m[12], 0.0001f)
        assertTrue(m[0] > 0f && m[1] > 0f && m[2] > 0f)
    }

    @Test
    fun exposureRaisesOffsetsWithoutChangingWeights() {
        val base = ImageMath.buildColorMatrix(PhotoAdjustments.DEFAULT)
        val bright = ImageMath.buildColorMatrix(PhotoAdjustments(exposure = 0.5f))
        assertTrue(bright[4] > base[4])
        assertTrue(bright[9] > base[9])
        assertTrue(bright[14] > base[14])
        assertEquals(base[0], bright[0], 0.0001f)
        assertEquals(base[6], bright[6], 0.0001f)
        assertEquals(bright[4] - base[4], bright[9] - base[9], 0.001f)
    }

    @Test
    fun temperatureWarmsRedAndCoolsBlue() {
        val warm = ImageMath.buildColorMatrix(PhotoAdjustments(temperature = 0.6f))
        val cool = ImageMath.buildColorMatrix(PhotoAdjustments(temperature = -0.6f))
        assertTrue(warm[4] > 0f)
        assertTrue(warm[14] < 0f)
        assertTrue(cool[4] < 0f)
        assertTrue(cool[14] > 0f)
    }

    @Test
    fun fadeLiftsBlackPointAndSoftensContrast() {
        val base = ImageMath.buildColorMatrix(PhotoAdjustments.DEFAULT)
        val faded = ImageMath.buildColorMatrix(PhotoAdjustments(fade = 0.8f, contrast = 0.4f))
        assertTrue(faded[4] > 0f)
        assertTrue(faded[0] < base[0])
        assertTrue(faded[5] < base[5])
        assertTrue(faded[10] < base[10])
    }

    @Test
    fun clampingKeepsAdjustmentsInsideSupportedRanges() {
        val clamped = PhotoAdjustments(
            exposure = 4f,
            contrast = -3f,
            saturation = 2f,
            temperature = 9f,
            tint = -5f,
            fade = 2f,
            grain = -1f,
            vignette = 3f,
            halation = -4f,
        ).clamped()
        assertEquals(PhotoAdjustments(
            exposure = 1f,
            contrast = -1f,
            saturation = 1f,
            temperature = 1f,
            tint = -1f,
            fade = 1f,
            grain = 0f,
            vignette = 1f,
            halation = 0f,
        ), clamped)
    }
}
