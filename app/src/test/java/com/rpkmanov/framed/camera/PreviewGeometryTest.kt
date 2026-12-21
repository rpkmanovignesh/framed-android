package com.rpkmanov.framed.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewGeometryTest {

    @Test
    fun centerMapsToCenterForEveryRotationAndMirror() {
        for (rotation in listOf(0, 90, 180, 270)) {
            for (front in listOf(false, true)) {
                val raw = PreviewGeometry.rawPoint(
                    previewX = 0.5f,
                    previewY = 0.5f,
                    rotationDegrees = rotation,
                    frontCamera = front,
                    rawWidth = 4000,
                    rawHeight = 3000,
                    viewAspect = 3f / 4f,
                )
                assertEquals("rotation=$rotation front=$front", 0.5f, raw.x, 0.003f)
                assertEquals("rotation=$rotation front=$front", 0.5f, raw.y, 0.003f)
            }
        }
    }

    @Test
    fun portraitRotationMapsPreviewTopLeftToRawBottomLeft() {
        val raw = PreviewGeometry.rawPoint(
            previewX = 0f,
            previewY = 0f,
            rotationDegrees = 90,
            frontCamera = false,
            rawWidth = 4000,
            rawHeight = 3000,
            viewAspect = 3f / 4f,
        )
        assertEquals(0f, raw.x, 0.002f)
        assertEquals(1f, raw.y, 0.002f)
    }

    @Test
    fun frontCameraMirrorsHorizontallyBeforeMapping() {
        val back = PreviewGeometry.rawPoint(
            previewX = 0f,
            previewY = 0f,
            rotationDegrees = 90,
            frontCamera = false,
            rawWidth = 4000,
            rawHeight = 3000,
            viewAspect = 3f / 4f,
        )
        val front = PreviewGeometry.rawPoint(
            previewX = 0f,
            previewY = 0f,
            rotationDegrees = 90,
            frontCamera = true,
            rawWidth = 4000,
            rawHeight = 3000,
            viewAspect = 3f / 4f,
        )
        assertEquals(0f, front.x, 0.002f)
        assertEquals(0f, front.y, 0.002f)
        assertEquals(1f - back.y, front.y, 0.02f)
    }

    @Test
    fun widerSensorIsCenterCroppedForTallerViewAspect() {
        val raw = PreviewGeometry.rawPoint(
            previewX = 0f,
            previewY = 0.5f,
            rotationDegrees = 0,
            frontCamera = false,
            rawWidth = 1000,
            rawHeight = 1000,
            viewAspect = 9f / 16f,
        )
        val visibleFraction = (9f / 16f)
        assertEquals((1f - visibleFraction) / 2f, raw.x, 0.0001f)
        assertEquals(0.5f, raw.y, 0.0001f)
        assertTrue(raw.x > 0f)
    }

    @Test
    fun tallerSensorIsCenterCroppedForSquareViewAspect() {
        val raw = PreviewGeometry.rawPoint(
            previewX = 0.5f,
            previewY = 0f,
            rotationDegrees = 0,
            frontCamera = false,
            rawWidth = 600,
            rawHeight = 800,
            viewAspect = 1f,
        )
        assertEquals(0.5f, raw.x, 0.0001f)
        assertEquals((1f - 600f / 800f) / 2f, raw.y, 0.0001f)
    }

    @Test
    fun coordinatesAreClampedAndInvalidSizeIsSafe() {
        // Preview corners clamp to the visible crop, not the raw sensor edge.
        val clampedHigh = PreviewGeometry.rawPoint(4f, -3f, 0, false, 400, 300, 3f / 4f)
        assertEquals(0.78125f, clampedHigh.x, 0.001f)
        assertEquals(0f, clampedHigh.y, 0.001f)
        val invalid = PreviewGeometry.rawPoint(0.5f, 0.5f, 90, false, 0, 300, 3f / 4f)
        assertEquals(0f, invalid.x, 0.0001f)
        assertEquals(0f, invalid.y, 0.0001f)
    }
}
