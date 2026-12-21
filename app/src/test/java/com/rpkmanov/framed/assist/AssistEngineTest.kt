package com.rpkmanov.framed.assist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AssistEngineTest {

    private fun checkerGrid(
        width: Int = 48,
        height: Int = 36,
        blockLeft: Int = 10,
        blockTop: Int = 8,
        blockRight: Int = 26,
        blockBottom: Int = 26,
    ): SceneGrid = SceneGrid.fromLuma(width, height) { x, y ->
        val inBlock = x in blockLeft until blockRight && y in blockTop until blockBottom
        if (inBlock) {
            0.78f + (if ((x / 2 + y / 2) % 2 == 0) 0.16f else -0.08f)
        } else {
            0.08f
        }
    }

    private fun flatGrid(width: Int = 32, height: Int = 24, value: Float = 0.5f): SceneGrid =
        SceneGrid.fromLuma(width, height) { _, _ -> value }

    private fun reading(
        subject: NormRect?,
        confidence: Float = 0.8f,
        brightness: Float = 0.5f,
        contrast: Float = 0.4f,
        clippedHighlights: Float = 0f,
        clippedShadows: Float = 0f,
    ) = SceneReading(
        subjectBox = subject,
        confidence = confidence,
        brightness = brightness,
        contrast = contrast,
        clippedHighlights = clippedHighlights,
        clippedShadows = clippedShadows,
        backgroundBrightness = 0.5f,
    )

    @Test
    fun emptyGridProducesNeutralObservation() {
        val grid = SceneGrid(0, 0, FloatArray(0))
        val observation = SceneAnalyzer.analyze(grid)
        assertNull(observation.subjectBox)
        assertEquals(0f, observation.confidence, 0.0001f)
        assertEquals(0.5f, observation.brightness, 0.0001f)
        assertTrue(observation.saliency.isEmpty())
    }

    @Test
    fun brightTexturedSubjectIsFoundAgainstDarkBackground() {
        val grid = checkerGrid()
        val observation = SceneAnalyzer.analyze(grid)
        val box = observation.subjectBox
        assertNotNull(box)
        box!!
        assertTrue(observation.confidence > 0.15f)
        val expectedCenterX = (10f + 26f) / 2f / grid.width
        val expectedCenterY = (8f + 26f) / 2f / grid.height
        assertEquals(expectedCenterX, box.centerX, 0.12f)
        assertEquals(expectedCenterY, box.centerY, 0.12f)
        assertTrue(observation.contrast > 0.2f)
        assertTrue(observation.saliency.any { it > 0.2f })
    }

    @Test
    fun chromaticBlockIsRecognizedWithChromaInformation() {
        val w = 40
        val h = 30
        val n = w * h
        val luma = FloatArray(n) { 0.5f }
        val u = FloatArray(n) { 0.5f }
        val v = FloatArray(n) { 0.5f }
        for (y in 9 until 22) {
            for (x in 22 until 33) {
                val i = y * w + x
                luma[i] = 0.42f
                u[i] = 0.37f
                v[i] = 0.61f
            }
        }
        val observation = SceneAnalyzer.analyze(SceneGrid(w, h, luma, u, v))
        val box = observation.subjectBox
        assertNotNull(box)
        assertTrue(observation.colorfulness > 0.01f)
        assertEquals(27.5f / w, box!!.centerX, 0.2f)
        assertEquals(15.5f / h, box.centerY, 0.2f)
    }

    @Test
    fun flatFrameHasNoSubjectAndReportsLightingMetrics() {
        val observation = SceneAnalyzer.analyze(flatGrid(value = 0.5f))
        assertNull(observation.subjectBox)
        assertEquals(0f, observation.confidence, 0.0001f)
        assertEquals(0.5f, observation.brightness, 0.01f)
        assertEquals(0f, observation.contrast, 0.001f)
        assertEquals(0f, observation.clippedHighlights, 0.001f)
        assertEquals(0f, observation.clippedShadows, 0.001f)
    }

    @Test
    fun clippingAndBrightnessAreMeasured() {
        val bright = SceneAnalyzer.analyze(flatGrid(value = 1f))
        assertEquals(1f, bright.brightness, 0.01f)
        assertEquals(1f, bright.clippedHighlights, 0.01f)
        val dark = SceneAnalyzer.analyze(flatGrid(value = 0f))
        assertEquals(0f, dark.brightness, 0.01f)
        assertEquals(1f, dark.clippedShadows, 0.01f)
    }

    @Test
    fun trackerSmoothsSubjectMovementAcrossFrames() {
        val tracker = SceneTracker(TrackerConfig(smoothAlpha = 0.35f))
        val first = tracker.process(checkerGrid(blockLeft = 10, blockRight = 26)).reading
        val second = tracker.process(checkerGrid(blockLeft = 13, blockRight = 29)).reading
        val firstBox = first.subjectBox
        val secondBox = second.subjectBox
        assertNotNull(firstBox)
        assertNotNull(secondBox)
        assertEquals(firstBox!!.centerY, secondBox!!.centerY, 0.01f)
        val moved = secondBox.centerX - firstBox.centerX
        assertTrue("subject should drift smoothly, moved=$moved", moved > 0.005f && moved < 0.14f)
    }

    @Test
    fun trackerBrieflyHoldsSubjectThenDropsIt() {
        val tracker = SceneTracker(TrackerConfig(maxLostFrames = 4))
        val initial = tracker.process(checkerGrid()).reading
        assertNotNull(initial.subjectBox)
        var held = initial
        repeat(2) { held = tracker.process(flatGrid()).reading }
        assertNotNull(held.subjectBox)
        assertTrue(held.confidence < initial.confidence)
        repeat(4) { held = tracker.process(flatGrid()).reading }
        assertNull(held.subjectBox)
        assertEquals(0f, held.confidence, 0.0001f)
    }

    @Test
    fun trackerResetClearsHistory() {
        val tracker = SceneTracker()
        assertNotNull(tracker.process(checkerGrid()).reading.subjectBox)
        tracker.reset()
        val afterReset = tracker.process(flatGrid()).reading
        assertNull(afterReset.subjectBox)
        assertEquals(0.5f, afterReset.brightness, 0.01f)
    }

    @Test
    fun autoFrameFindsCompositionAroundSubject() {
        val subject = NormRect(left = 0.24f, top = 0.28f, right = 0.42f, bottom = 0.50f)
        val outcome = AutoFrameFinder.find(reading(subject, confidence = 0.8f))
        val result = outcome.result
        assertNotNull(result)
        assertNull(outcome.error)
        result!!
        assertEquals(subject, result.subjectBox)
        assertEquals(result.frame.width, result.frame.height, 0.001f)
        assertTrue(result.frame.width >= 0.17f && result.frame.width <= 1.001f)
        assertTrue(result.frame.contains(subject.centerX, subject.centerY))
        assertTrue(
            abs(result.anchor.x - 1f / 3f) < 0.01f || abs(result.anchor.x - 2f / 3f) < 0.01f,
        )
        assertTrue(
            abs(result.anchor.y - 1f / 3f) < 0.01f ||
                abs(result.anchor.y - 0.382f) < 0.01f ||
                abs(result.anchor.y - 2f / 3f) < 0.01f ||
                abs(result.anchor.y - 0.618f) < 0.01f,
        )
    }

    @Test
    fun autoFrameReportsClearErrorsWithoutSubjectOrNearEdge() {
        val missing = AutoFrameFinder.find(reading(null, confidence = 0f))
        assertNull(missing.result)
        assertTrue(missing.error!!.contains("No clear subject"))

        val edge = NormRect(0.0f, 0.0f, 0.02f, 0.02f)
        val clipped = AutoFrameFinder.find(reading(edge, confidence = 0.9f))
        assertNull(clipped.result)
        assertTrue(clipped.error!!.contains("near the edge"))
    }

    @Test
    fun guideLocksWhenTrackedFrameFillsViewfinder() {
        val subject = NormRect(0.4f, 0.4f, 0.6f, 0.6f)
        val goal = AssistGoal.create(NormRect(0f, 0f, 1f, 1f), subject, AssistFrameSource.AUTO)
        val guide = AssistGuide.evaluate(
            goal = goal,
            reading = reading(subject, confidence = 0.8f),
            currentZoom = 1f,
            exposureNormalized = 0f,
            rollDegrees = 0.5f,
            frontCamera = false,
        )
        assertFalse(guide.subjectLost)
        assertTrue(guide.aligned)
        assertTrue(guide.levelOk)
        assertEquals(100, guide.score)
        assertTrue(guide.guidance.contains("lined up"))
        assertTrue(guide.suggestions.isEmpty())
        assertEquals(NormRect(0f, 0f, 1f, 1f), guide.trackedFrame)
    }

    @Test
    fun guideGivesMoveAndTiltDirectionsForUncenteredFrame() {
        val reference = NormRect(0.4f, 0.4f, 0.6f, 0.6f)
        val offsetGoal = AssistGoal.create(
            frame = NormRect(0.1f, 0.1f, 0.6f, 0.6f),
            referenceSubject = reference,
            source = AssistFrameSource.USER,
        )
        val back = AssistGuide.evaluate(
            goal = offsetGoal,
            reading = reading(reference, confidence = 0.8f),
            currentZoom = 1f,
            exposureNormalized = 0f,
            rollDegrees = 0f,
            frontCamera = false,
        )
        assertEquals(-1, back.moveX)
        assertEquals(-1, back.tiltY)
        assertTrue(back.guidance.contains("Move left"))
        assertTrue(back.guidance.contains("Tilt up"))
        assertFalse(back.aligned)

        val front = AssistGuide.evaluate(
            goal = offsetGoal,
            reading = reading(reference, confidence = 0.8f),
            currentZoom = 1f,
            exposureNormalized = 0f,
            rollDegrees = 0f,
            frontCamera = true,
        )
        assertEquals(1, front.moveX)
        assertTrue(front.guidance.contains("Move right"))
    }

    @Test
    fun guideSuggestsZoomInAndMoveCloserWhenTargetExceedsMaxZoom() {
        val reference = NormRect(0.45f, 0.45f, 0.55f, 0.55f)
        val goal = AssistGoal.create(
            frame = NormRect(0.25f, 0.25f, 0.75f, 0.75f),
            referenceSubject = reference,
            source = AssistFrameSource.AUTO,
        )
        val smallerSubject = NormRect(0.475f, 0.475f, 0.525f, 0.525f)
        val guide = AssistGuide.evaluate(
            goal = goal,
            reading = reading(smallerSubject, confidence = 0.8f),
            currentZoom = 1f,
            exposureNormalized = 0f,
            rollDegrees = 0f,
            frontCamera = false,
        )
        assertEquals(1, guide.zoomDirection)
        assertTrue(guide.stepCloser)
        val zoomSuggestion = guide.suggestions.firstOrNull { it.kind == AssistHintKind.ZOOM }
        assertNotNull(zoomSuggestion)
        assertEquals(SuggestionAction.APPLY_ZOOM, zoomSuggestion!!.action)
        assertEquals(3f, zoomSuggestion.value!!, 0.001f)
        assertTrue(zoomSuggestion.text.contains("Move closer"))
        assertTrue(guide.guidance.contains("Move closer"))
    }

    @Test
    fun guideSuggestsZoomOutForOversizedFrame() {
        val reference = NormRect(0.4f, 0.4f, 0.6f, 0.6f)
        val goal = AssistGoal.create(
            frame = NormRect(0.25f, 0.25f, 0.75f, 0.75f),
            referenceSubject = reference,
            source = AssistFrameSource.AUTO,
        )
        val largerSubject = NormRect(0.25f, 0.25f, 0.75f, 0.75f)
        val guide = AssistGuide.evaluate(
            goal = goal,
            reading = reading(largerSubject, confidence = 0.8f),
            currentZoom = 2f,
            exposureNormalized = 0f,
            rollDegrees = 0f,
            frontCamera = false,
        )
        assertEquals(-1, guide.zoomDirection)
        val zoomSuggestion = guide.suggestions.firstOrNull { it.kind == AssistHintKind.ZOOM }
        assertNotNull(zoomSuggestion)
        assertTrue(zoomSuggestion!!.text.contains("Zoom to 1.6×"))
        assertEquals(1.6f, zoomSuggestion.value!!, 0.001f)
    }

    @Test
    fun guideHandlesLostSubject() {
        val goal = AssistGoal.create(
            frame = NormRect(0f, 0f, 1f, 1f),
            referenceSubject = NormRect(0.4f, 0.4f, 0.6f, 0.6f),
            source = AssistFrameSource.AUTO,
        )
        val guide = AssistGuide.evaluate(
            goal = goal,
            reading = reading(null, confidence = 0f),
            currentZoom = 1f,
            exposureNormalized = 0f,
            rollDegrees = 20f,
            frontCamera = false,
        )
        assertTrue(guide.subjectLost)
        assertNull(guide.trackedFrame)
        assertNull(guide.anchorPoint)
        assertFalse(guide.aligned)
        assertFalse(guide.levelOk)
        assertEquals(0, guide.score)
        assertTrue(guide.guidance.contains("resume tracking"))
    }

    @Test
    fun guideFlagsTiltedHorizon() {
        val subject = NormRect(0.4f, 0.4f, 0.6f, 0.6f)
        val goal = AssistGoal.create(NormRect(0f, 0f, 1f, 1f), subject, AssistFrameSource.AUTO)
        val guide = AssistGuide.evaluate(
            goal = goal,
            reading = reading(subject),
            currentZoom = 1f,
            exposureNormalized = 0f,
            rollDegrees = -7.4f,
            frontCamera = false,
        )
        assertFalse(guide.levelOk)
        assertFalse(guide.aligned)
        val level = guide.suggestions.firstOrNull { it.kind == AssistHintKind.LEVEL }
        assertNotNull(level)
        assertTrue(level!!.text.contains("7.4°"))
        assertTrue(guide.guidance.contains("Level"))
    }

    @Test
    fun guideProducesActionableExposureSuggestions() {
        val subject = NormRect(0.4f, 0.4f, 0.6f, 0.6f)
        val goal = AssistGoal.create(NormRect(0f, 0f, 1f, 1f), subject, AssistFrameSource.AUTO)

        val bright = AssistGuide.evaluate(
            goal = goal,
            reading = reading(subject, brightness = 0.9f, clippedHighlights = 0.3f),
            currentZoom = 1f,
            exposureNormalized = 0f,
            rollDegrees = 0f,
            frontCamera = false,
        )
        val lower = bright.suggestions.firstOrNull { it.kind == AssistHintKind.EXPOSURE }
        assertNotNull(lower)
        assertEquals(SuggestionAction.APPLY_EXPOSURE, lower!!.action)
        assertEquals(-0.35f, lower.value!!, 0.001f)
        assertTrue(lower.text.contains("lower exposure"))

        val dark = AssistGuide.evaluate(
            goal = goal,
            reading = reading(subject, brightness = 0.1f, contrast = 0.2f, clippedShadows = 0.2f),
            currentZoom = 1f,
            exposureNormalized = -0.2f,
            rollDegrees = 0f,
            frontCamera = false,
        )
        val raise = dark.suggestions.firstOrNull { it.kind == AssistHintKind.EXPOSURE }
        assertNotNull(raise)
        assertEquals(SuggestionAction.APPLY_EXPOSURE, raise!!.action)
        assertEquals(0.25f, raise.value!!, 0.001f)
        assertTrue(raise.text.contains("Low light"))

        val flat = AssistGuide.evaluate(
            goal = goal,
            reading = reading(subject, brightness = 0.5f, contrast = 0.02f),
            currentZoom = 1f,
            exposureNormalized = 0f,
            rollDegrees = 0f,
            frontCamera = false,
        )
        val light = flat.suggestions.firstOrNull { it.kind == AssistHintKind.LIGHT }
        assertNotNull(light)
        assertEquals(SuggestionAction.NONE, light!!.action)
        assertTrue(light.text.contains("Flat light"))
    }

    @Test
    fun normRectHelpersClampAndMeasure() {
        val rect = NormRect(-0.2f, 0.1f, 1.3f, 0.9f)
        val clamped = rect.clampToUnit()
        assertEquals(NormRect(0f, 0.1f, 1f, 0.9f), clamped)
        assertEquals(1f, clamped.width, 0.0001f)
        assertTrue(clamped.contains(0.5f, 0.5f))
        assertFalse(clamped.contains(0.5f, 0.05f))
        val overlap = clamped.intersectionArea(NormRect(0f, 0.5f, 0.5f, 1f))
        assertEquals(0.5f * 0.4f, overlap, 0.0001f)
        assertEquals(NormRect(0.2f, 0.2f, 0.4f, 0.4f), NormRect.fromCorners(0.4f, 0.4f, 0.2f, 0.2f))
        assertTrue(NormRect.fromCenter(0.5f, 0.5f, 0.4f).isUsable())
        assertFalse(NormRect(0.5f, 0.5f, 0.5f, 0.5f).isUsable())
    }
}
