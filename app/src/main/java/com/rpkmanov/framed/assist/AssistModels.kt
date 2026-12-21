package com.rpkmanov.framed.assist

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** A point in normalized preview coordinates (0..1, origin top-left). */
data class NormPoint(val x: Float, val y: Float)

/** A rectangle in normalized preview coordinates (0..1, origin top-left). */
data class NormRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val center: NormPoint get() = NormPoint(centerX, centerY)
    val extent: Float get() = max(width, height)
    val area: Float get() = (width * height).coerceAtLeast(0f)

    fun isUsable(): Boolean = width > 0.002f && height > 0.002f

    fun clampToUnit(): NormRect {
        val l = left.coerceIn(0f, 1f)
        val t = top.coerceIn(0f, 1f)
        val r = right.coerceIn(l, 1f)
        val b = bottom.coerceIn(t, 1f)
        return NormRect(l, t, r, b)
    }

    fun contains(x: Float, y: Float, margin: Float = 0f): Boolean =
        x >= left - margin && x <= right + margin &&
            y >= top - margin && y <= bottom + margin

    fun intersectionArea(other: NormRect): Float {
        val l = max(left, other.left)
        val t = max(top, other.top)
        val r = min(right, other.right)
        val b = min(bottom, other.bottom)
        return if (r <= l || b <= t) 0f else (r - l) * (b - t)
    }

    fun distanceTo(other: NormRect): Float =
        hypot(centerX - other.centerX, centerY - other.centerY)

    companion object {
        fun fromCenter(cx: Float, cy: Float, size: Float): NormRect = NormRect(
            left = cx - size / 2f,
            top = cy - size / 2f,
            right = cx + size / 2f,
            bottom = cy + size / 2f,
        )

        fun fromCorners(x0: Float, y0: Float, x1: Float, y1: Float): NormRect = NormRect(
            left = min(x0, x1),
            top = min(y0, y1),
            right = max(x0, x1),
            bottom = max(y0, y1),
        )
    }
}

/**
 * A coarse preview-oriented sample of a camera frame.
 * Coordinates are already rotated and mirrored into viewfinder space.
 */
data class SceneGrid(
    val width: Int,
    val height: Int,
    val luma: FloatArray,
    val u: FloatArray? = null,
    val v: FloatArray? = null,
) {
    companion object {
        fun fromLuma(width: Int, height: Int, fill: (Int, Int) -> Float): SceneGrid {
            val data = FloatArray(width * height)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    data[y * width + x] = fill(x, y)
                }
            }
            return SceneGrid(width, height, data)
        }
    }
}

/** Raw frame-level observation produced by [SceneAnalyzer]. */
data class SceneObservation(
    val subjectBox: NormRect?,
    val confidence: Float,
    val brightness: Float,
    val contrast: Float,
    val clippedHighlights: Float,
    val clippedShadows: Float,
    val colorfulness: Float,
    val backgroundBrightness: Float,
    val saliency: FloatArray,
)

/** Temporally stabilized reading shared with the UI and guidance engine. */
data class SceneReading(
    val subjectBox: NormRect? = null,
    val confidence: Float = 0f,
    val brightness: Float = 0.5f,
    val contrast: Float = 0f,
    val clippedHighlights: Float = 0f,
    val clippedShadows: Float = 0f,
    val colorfulness: Float = 0f,
    val backgroundBrightness: Float = 0.5f,
)

data class TrackedScene(
    val reading: SceneReading,
    val saliency: FloatArray,
)

enum class AssistFrameSource(val label: String) {
    NONE("None"),
    AUTO("Auto frame"),
    USER("Your frame"),
}

/**
 * A target frame anchored to a tracked subject. The frame and subject move
 * together with camera motion and zoom so the guide can steer the viewfinder
 * until the target frame fills it.
 */
data class AssistGoal(
    val frame: NormRect,
    val referenceSubject: NormRect,
    val source: AssistFrameSource,
) {
    val anchor: NormPoint
        get() = NormPoint(
            x = ((referenceSubject.centerX - frame.left) / frame.width.coerceAtLeast(0.001f)).coerceIn(-0.5f, 1.5f),
            y = ((referenceSubject.centerY - frame.top) / frame.height.coerceAtLeast(0.001f)).coerceIn(-0.5f, 1.5f),
        )

    companion object {
        fun create(frame: NormRect, referenceSubject: NormRect, source: AssistFrameSource): AssistGoal {
            val size = max(frame.width, frame.height).coerceAtLeast(0.16f)
            val square = NormRect.fromCenter(frame.centerX, frame.centerY, size).clampToUnit()
            return AssistGoal(
                frame = square,
                referenceSubject = referenceSubject,
                source = source,
            )
        }
    }
}

data class AutoFrameResult(
    val frame: NormRect,
    val anchor: NormPoint,
    val subjectBox: NormRect,
    val subjectConfidence: Float,
)

data class AutoFrameOutcome(
    val result: AutoFrameResult?,
    val error: String? = null,
)

enum class AssistHintKind {
    SUBJECT,
    MOVE,
    ZOOM,
    LEVEL,
    EXPOSURE,
    LIGHT,
}

enum class SuggestionAction {
    NONE,
    APPLY_ZOOM,
    APPLY_EXPOSURE,
}

data class AssistSuggestion(
    val kind: AssistHintKind,
    val text: String,
    val action: SuggestionAction = SuggestionAction.NONE,
    val value: Float? = null,
)

data class GuideState(
    val trackedFrame: NormRect? = null,
    val anchorPoint: NormPoint? = null,
    val guidance: String = "Point the camera at a scene",
    val score: Int = 0,
    val aligned: Boolean = false,
    val subjectLost: Boolean = false,
    val moveX: Int = 0,
    val tiltY: Int = 0,
    val zoomDirection: Int = 0,
    val zoomTarget: Float? = null,
    val stepCloser: Boolean = false,
    val levelOk: Boolean = true,
    val rollDegrees: Float = 0f,
    val suggestions: List<AssistSuggestion> = emptyList(),
)
