package com.rpkmanov.framed.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CoachAnalyzerTest {

    private fun frame(width: Int, height: Int, fill: (Int, Int) -> Int): ByteArray {
        val data = ByteArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                data[y * width + x] = fill(x, y).coerceIn(0, 255).toByte()
            }
        }
        return data
    }

    @Test
    fun invalidInputFallsBackToNeutralReading() {
        val reading = CoachAnalyzer.analyze(ByteArray(0), 0, 0)
        assertEquals(0.5f, reading.subjectX, 0.0001f)
        assertFalse(reading.isAligned)
        assertEquals("Point the camera to scan", reading.guidance)
    }

    @Test
    fun brightFlatFrameRaisesExposureHint() {
        val width = 160
        val height = 120
        val bright = frame(width, height) { _, _ -> 240 }
        val reading = CoachAnalyzer.analyze(bright, width, height)
        assertTrue(reading.brightness > 0.85f)
        assertTrue(reading.guidance.isNotBlank())
        assertEquals("Bright scene — ease exposure down", reading.exposureHint)
        assertTrue(reading.score in 8..100)
    }

    @Test
    fun darkFrameAsksForMoreLight() {
        val width = 96
        val height = 72
        val dark = frame(width, height) { _, _ -> 12 }
        val reading = CoachAnalyzer.analyze(dark, width, height)
        assertTrue(reading.brightness < 0.1f)
        assertEquals("Low light — find a brighter angle", reading.exposureHint)
        assertEquals("Too dark to read — find more light", reading.guidance)
    }

    @Test
    fun highContrastSubjectNearLeftThirdIsRecognized() {
        val width = 240
        val height = 180
        // Dark background with a bright textured block centered near (80, 60), the upper-left third.
        val data = frame(width, height) { x, y ->
            val inBlock = x in 50..112 && y in 28..96
            val pattern = ((x / 3 + y / 3) % 2) * 90
            if (inBlock) 165 + pattern else 18
        }
        val reading = CoachAnalyzer.analyze(data, width, height)

        assertTrue("subject x=${reading.subjectX}", abs(reading.subjectX - 1f / 3f) < 0.18f)
        assertTrue("subject y=${reading.subjectY}", abs(reading.subjectY - 1f / 3f) < 0.22f)
        assertTrue(reading.targetX == 1f / 3f || reading.targetX == 2f / 3f)
        assertTrue(reading.targetY == 1f / 3f || reading.targetY == 2f / 3f)
        assertTrue(reading.contrast > 0.2f)
        assertTrue(reading.score >= 60)
    }

    @Test
    fun alignedReadingAlwaysScoresAtLeastThreshold() {
        val width = 200
        val height = 150
        // Bright crosshair at exact upper-left third intersection with strong edges.
        val tx = width / 3
        val ty = height / 3
        val data = frame(width, height) { x, y ->
            val dx = abs(x - tx)
            val dy = abs(y - ty)
            when {
                dx < 14 && dy < 14 -> 235
                dx in 18..28 && dy < 36 -> 140
                dy in 18..28 && dx < 36 -> 80
                else -> 10
            }
        }
        val reading = CoachAnalyzer.analyze(data, width, height)
        assertTrue(reading.score in 8..100)
        assertEquals(reading.score >= 82, reading.isAligned)
        assertEquals(1f / 3f, reading.targetX, 0.0001f)
        assertEquals(1f / 3f, reading.targetY, 0.0001f)
        assertNotNull(reading.guidance)
    }

    @Test
    fun flatMidGreyFrameFlagsLowContrast() {
        val width = 120
        val height = 90
        val grey = frame(width, height) { _, _ -> 128 }
        val reading = CoachAnalyzer.analyze(grey, width, height)
        assertTrue(reading.contrast < 0.1f)
        assertEquals("Flat light — look for stronger contrast", reading.exposureHint)
        assertTrue(reading.subjectX in 0f..1f && reading.subjectY in 0f..1f)
        assertTrue(reading.targetX in 0f..1f && reading.targetY in 0f..1f)
    }

    @Test
    fun shortLumaBufferIsRejected() {
        val reading = CoachAnalyzer.analyze(ByteArray(10), 10, 10)
        assertEquals(0.5f, reading.subjectX, 0.0001f)
        assertFalse(reading.isAligned)
    }
}
