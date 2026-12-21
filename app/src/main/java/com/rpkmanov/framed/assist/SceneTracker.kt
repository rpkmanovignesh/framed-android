package com.rpkmanov.framed.assist

import kotlin.math.hypot

data class TrackerConfig(
    val smoothAlpha: Float = 0.38f,
    val jumpAlpha: Float = 0.68f,
    val metricAlpha: Float = 0.30f,
    val confidenceAlpha: Float = 0.35f,
    val minObservationConfidence: Float = 0.10f,
    val reportConfidence: Float = 0.09f,
    val maxLostFrames: Int = 8,
)

/**
 * Stateful temporal filter over [SceneAnalyzer] observations. It keeps the
 * subject box, exposure metrics, and confidence smooth from frame to frame and
 * holds the last subject briefly across occlusion or motion blur.
 */
class SceneTracker(private val config: TrackerConfig = TrackerConfig()) {

    private var smoothedSubject: NormRect? = null
    private var smoothedConfidence: Float = 0f
    private var lostFrames: Int = 0
    private var metricsInitialized: Boolean = false
    private var brightness: Float = 0.5f
    private var contrast: Float = 0f
    private var clippedHighlights: Float = 0f
    private var clippedShadows: Float = 0f
    private var colorfulness: Float = 0f
    private var backgroundBrightness: Float = 0.5f

    fun reset() {
        smoothedSubject = null
        smoothedConfidence = 0f
        lostFrames = 0
        metricsInitialized = false
        brightness = 0.5f
        contrast = 0f
        clippedHighlights = 0f
        clippedShadows = 0f
        colorfulness = 0f
        backgroundBrightness = 0.5f
    }

    fun process(grid: SceneGrid): TrackedScene {
        val observation = SceneAnalyzer.analyze(grid, smoothedSubject)
        if (!metricsInitialized) {
            metricsInitialized = true
            brightness = observation.brightness
            contrast = observation.contrast
            clippedHighlights = observation.clippedHighlights
            clippedShadows = observation.clippedShadows
            colorfulness = observation.colorfulness
            backgroundBrightness = observation.backgroundBrightness
        } else {
            val a = config.metricAlpha
            brightness = lerp(brightness, observation.brightness, a)
            contrast = lerp(contrast, observation.contrast, a)
            clippedHighlights = lerp(clippedHighlights, observation.clippedHighlights, a)
            clippedShadows = lerp(clippedShadows, observation.clippedShadows, a)
            colorfulness = lerp(colorfulness, observation.colorfulness, a)
            backgroundBrightness = lerp(backgroundBrightness, observation.backgroundBrightness, a)
        }

        val observedBox = observation.subjectBox
        if (observedBox != null && observation.confidence >= config.minObservationConfidence) {
            lostFrames = 0
            val previous = smoothedSubject
            if (previous == null) {
                smoothedSubject = observedBox
                smoothedConfidence = observation.confidence
            } else {
                val dx = observedBox.centerX - previous.centerX
                val dy = observedBox.centerY - previous.centerY
                val sizeRatio = observedBox.extent / previous.extent.coerceAtLeast(0.001f)
                val jumped = hypot(dx, dy) > 0.16f || sizeRatio > 1.55f || sizeRatio < 0.64f
                val alpha = if (jumped) config.jumpAlpha else config.smoothAlpha
                smoothedSubject = lerpRect(previous, observedBox, alpha)
                smoothedConfidence = lerp(smoothedConfidence, observation.confidence, config.confidenceAlpha)
            }
        } else {
            lostFrames++
            smoothedConfidence *= 0.82f
            if (lostFrames >= config.maxLostFrames) {
                smoothedSubject = null
                smoothedConfidence = 0f
            }
        }

        val activeBox = smoothedSubject?.takeIf { smoothedConfidence >= config.reportConfidence }
        val reading = SceneReading(
            subjectBox = activeBox,
            confidence = if (activeBox != null) smoothedConfidence.coerceIn(0f, 1f) else 0f,
            brightness = brightness,
            contrast = contrast,
            clippedHighlights = clippedHighlights,
            clippedShadows = clippedShadows,
            colorfulness = colorfulness,
            backgroundBrightness = backgroundBrightness,
        )
        return TrackedScene(reading, observation.saliency)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun lerpRect(a: NormRect, b: NormRect, t: Float): NormRect = NormRect(
        left = lerp(a.left, b.left, t),
        top = lerp(a.top, b.top, t),
        right = lerp(a.right, b.right, t),
        bottom = lerp(a.bottom, b.bottom, t),
    )
}
