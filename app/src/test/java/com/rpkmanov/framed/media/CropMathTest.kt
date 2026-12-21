package com.rpkmanov.framed.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropMathTest {

    @Test
    fun matchingRatioKeepsWholeImage() {
        val crop = CropMath.centerCrop(1200, 1600, 3f / 4f)
        assertEquals(CropWindow(0, 0, 1200, 1600), crop)
    }

    @Test
    fun landscapeCentersSquareCropHorizontally() {
        val crop = CropMath.centerCrop(1600, 900, 1f)
        assertEquals(350, crop.left)
        assertEquals(0, crop.top)
        assertEquals(900, crop.width)
        assertEquals(900, crop.height)
    }

    @Test
    fun portraitCentersWideCropVertically() {
        val crop = CropMath.centerCrop(1080, 1920, 16f / 9f)
        assertEquals(0, crop.left)
        assertEquals((1920 - 607) / 2, crop.top)
        assertEquals(1080, crop.width)
        assertEquals(607, crop.height)
    }

    @Test
    fun cropStaysInsideSourceBounds() {
        val cases = listOf(
            Triple(4000, 3000, 3f / 4f),
            Triple(640, 480, 4f / 5f),
            Triple(33, 97, 9f / 16f),
        )
        for ((w, h, ratio) in cases) {
            val crop = CropMath.centerCrop(w, h, ratio)
            assertTrue(crop.left >= 0 && crop.top >= 0)
            assertTrue(crop.width > 0 && crop.height > 0)
            assertTrue(crop.left + crop.width <= w)
            assertTrue(crop.top + crop.height <= h)
            val actual = crop.width.toFloat() / crop.height.toFloat()
            assertEquals(ratio, actual, 0.03f)
        }
    }

    @Test
    fun invalidInputReturnsSafeWindow() {
        val crop = CropMath.centerCrop(800, 600, 0f)
        assertEquals(CropWindow(0, 0, 800, 600), crop)
        val empty = CropMath.centerCrop(-10, 20, 1f)
        assertEquals(CropWindow(0, 0, 0, 20), empty)
    }

    @Test
    fun normalizedCropMapsPreviewFrameToPixels() {
        val crop = CropMath.normalizedCrop(
            sourceWidth = 400,
            sourceHeight = 800,
            left = 0.25f,
            top = 0.25f,
            right = 0.75f,
            bottom = 0.75f,
        )
        assertEquals(CropWindow(100, 200, 200, 400), crop)
    }

    @Test
    fun normalizedCropClampsOutOfBoundsAndFixesOrder() {
        val clamped = CropMath.normalizedCrop(200, 100, -1f, -0.5f, 2f, 1.5f)
        assertEquals(CropWindow(0, 0, 200, 100), clamped)
        val reversed = CropMath.normalizedCrop(200, 100, 0.8f, 0.6f, 0.2f, 0.1f)
        assertEquals(CropWindow(40, 10, 120, 50), reversed)
        val tiny = CropMath.normalizedCrop(400, 400, 0.5f, 0.5f, 0.50001f, 0.50001f)
        assertTrue(tiny.width >= 1 && tiny.height >= 1)
        assertTrue(tiny.left + tiny.width <= 400 && tiny.top + tiny.height <= 400)
    }

    @Test
    fun normalizedCropHandlesEmptySourceSafely() {
        val crop = CropMath.normalizedCrop(0, 0, 0f, 0f, 1f, 1f)
        assertEquals(CropWindow(0, 0, 0, 0), crop)
    }
}
