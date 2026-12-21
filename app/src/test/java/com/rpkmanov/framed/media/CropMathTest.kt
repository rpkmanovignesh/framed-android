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
        assertEquals(450, crop.left)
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
}
