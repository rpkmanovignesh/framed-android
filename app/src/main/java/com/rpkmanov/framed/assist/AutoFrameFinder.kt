package com.rpkmanov.framed.assist

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Finds the strongest composition inside the current viewfinder: a square
 * normalized frame (matching the viewfinder aspect ratio) that places the
 * detected subject on a rule-of-thirds or golden-ratio point with balanced
 * subject scale and room around it.
 */
object AutoFrameFinder {

    private const val IDEAL_SUBJECT_FRACTION = 0.40f
    private const val MIN_FRAME = 0.34f
    private const val MAX_FRAME = 0.98f
    private const val MIN_FIT = 0.22f

    private val H_ANCHORS = floatArrayOf(1f / 3f, 2f / 3f, 0.382f, 0.618f)
    private val V_ANCHORS = floatArrayOf(1f / 3f, 0.382f, 2f / 3f, 0.618f)

    fun find(reading: SceneReading): AutoFrameOutcome {
        val subject = reading.subjectBox
        if (subject == null || !subject.isUsable() || reading.confidence < 0.15f) {
            return AutoFrameOutcome(
                result = null,
                error = "No clear subject — point at your subject and scan again",
            )
        }
        val cx = subject.centerX.coerceIn(0.02f, 0.98f)
        val cy = subject.centerY.coerceIn(0.02f, 0.98f)
        val extent = subject.extent.coerceIn(0.04f, 0.95f)
        val idealSize = (extent / IDEAL_SUBJECT_FRACTION).coerceIn(MIN_FRAME, MAX_FRAME)
        val portraitish = subject.height > subject.width * 1.15f

        var best: Candidate? = null
        for (ax in H_ANCHORS) {
            for (ay in V_ANCHORS) {
                val maxFit = minOf(
                    cx / ax,
                    (1f - cx) / (1f - ax),
                    cy / ay,
                    (1f - cy) / (1f - ay),
                )
                if (maxFit < MIN_FIT) continue
                val size = minOf(idealSize, maxFit, MAX_FRAME)
                if (size < MIN_FRAME * 0.75f) continue
                val frame = NormRect(
                    left = cx - ax * size,
                    top = cy - ay * size,
                    right = cx + (1f - ax) * size,
                    bottom = cy + (1f - ay) * size,
                ).clampToUnit()
                if (!frame.isUsable()) continue

                val fraction = (extent / size.coerceAtLeast(0.001f)).coerceIn(0f, 1.5f)
                val fractionScore = 1f - (abs(fraction - IDEAL_SUBJECT_FRACTION) / 0.32f).coerceIn(0f, 1f)
                val sizePreference = size.coerceIn(0f, 1f)
                val thirdsAnchor = isThird(ax) && isThird(ay)
                val anchorScore = if (thirdsAnchor) 1f else 0.76f
                val sideBonus = when {
                    cx < 0.46f && ax < 0.5f -> 0.12f
                    cx > 0.54f && ax > 0.5f -> 0.12f
                    else -> 0f
                }
                val verticalBonus = if (portraitish && ay <= 0.5f) 0.10f else 0f
                val overlap = frame.intersectionArea(subject) / max(subject.area, 1e-4f)
                val containScore = if (overlap >= 0.995f) 0.12f else -0.32f * (1f - overlap)

                val score = 0.44f * fractionScore +
                    0.20f * sizePreference +
                    0.15f * anchorScore +
                    sideBonus + verticalBonus + containScore
                var bestScore = score
                // Mild bonus for keeping the same anchor shape stable.
                if (best != null && bestScore <= best!!.score) continue

                best = Candidate(frame = frame, anchor = NormPoint(ax, ay), score = bestScore)
            }
        }
        val chosen = best
        if (chosen == null) {
            return AutoFrameOutcome(
                result = null,
                error = "Subject is near the edge — center it and scan again",
            )
        }
        return AutoFrameOutcome(
            result = AutoFrameResult(
                frame = chosen.frame,
                anchor = chosen.anchor,
                subjectBox = subject,
                subjectConfidence = reading.confidence,
            ),
            error = null,
        )
    }

    private fun isThird(value: Float): Boolean =
        abs(value - 1f / 3f) < 0.001f || abs(value - 2f / 3f) < 0.001f

    private data class Candidate(
        val frame: NormRect,
        val anchor: NormPoint,
        val score: Float,
    )
}
