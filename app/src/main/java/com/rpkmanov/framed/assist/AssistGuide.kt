package com.rpkmanov.framed.assist

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Evaluates live tracking of an [AssistGoal] and turns it into steering
 * instructions: where to move, how much to zoom, when the horizon is level,
 * and when exposure needs help. The target frame stays anchored to the
 * tracked subject, so following the guidance brings the marked shot to fill
 * the viewfinder.
 */
object AssistGuide {

    const val ALIGN_MAX_EDGE_ERROR = 0.055f
    const val LEVEL_TOLERANCE_DEGREES = 3.5f
    const val MAX_ZOOM = 3f
    private const val POSITION_DEADBAND = 0.028f
    private const val SIZE_DEADBAND = 0.045f

    fun evaluate(
        goal: AssistGoal,
        reading: SceneReading,
        currentZoom: Float,
        exposureNormalized: Float,
        rollDegrees: Float,
        frontCamera: Boolean,
    ): GuideState {
        val subject = reading.subjectBox
        val safeRoll = if (rollDegrees.isFinite()) rollDegrees.coerceIn(-45f, 45f) else 0f
        val levelOk = abs(safeRoll) <= LEVEL_TOLERANCE_DEGREES
        if (subject == null || !subject.isUsable() || reading.confidence < 0.09f) {
            return GuideState(
                trackedFrame = null,
                anchorPoint = null,
                guidance = "Aim at your subject to resume tracking",
                score = 0,
                aligned = false,
                subjectLost = true,
                levelOk = levelOk,
                rollDegrees = safeRoll,
                suggestions = listOf(
                    AssistSuggestion(
                        kind = AssistHintKind.SUBJECT,
                        text = "Point at a clear subject",
                    ),
                ),
            )
        }

        val referenceExtent = goal.referenceSubject.extent.coerceAtLeast(0.02f)
        val currentExtent = subject.extent.coerceAtLeast(0.02f)
        val scale = (currentExtent / referenceExtent).coerceIn(0.35f, 3.2f)
        val referenceSize = max(goal.frame.width, goal.frame.height).coerceAtLeast(0.05f)
        val liveSize = (referenceSize * scale).coerceIn(0.05f, 4f)

        val refCenterX = goal.referenceSubject.centerX
        val refCenterY = goal.referenceSubject.centerY
        val frameCenterX = subject.centerX + (goal.frame.centerX - refCenterX) * scale
        val frameCenterY = subject.centerY + (goal.frame.centerY - refCenterY) * scale
        val trackedFrame = NormRect.fromCenter(frameCenterX, frameCenterY, liveSize)
        val anchorInFrame = goal.anchor
        val anchorPoint = NormPoint(
            x = trackedFrame.left + anchorInFrame.x * trackedFrame.width,
            y = trackedFrame.top + anchorInFrame.y * trackedFrame.height,
        )

        val edgeError = maxOf(
            abs(trackedFrame.left),
            abs(trackedFrame.top),
            abs(trackedFrame.right - 1f),
            abs(trackedFrame.bottom - 1f),
        )
        val score = scoreFor(edgeError)
        val aligned = edgeError <= ALIGN_MAX_EDGE_ERROR && levelOk && reading.confidence >= 0.11f

        val rawMoveX = when {
            trackedFrame.centerX < 0.5f - POSITION_DEADBAND -> -1
            trackedFrame.centerX > 0.5f + POSITION_DEADBAND -> 1
            else -> 0
        }
        // Front camera previews are mirrored, so horizontal camera movement
        // maps to the opposite preview direction.
        val moveX = if (frontCamera) -rawMoveX else rawMoveX
        val tiltY = when {
            trackedFrame.centerY < 0.5f - POSITION_DEADBAND -> -1
            trackedFrame.centerY > 0.5f + POSITION_DEADBAND -> 1
            else -> 0
        }
        val zoomDirection = when {
            liveSize < 1f - SIZE_DEADBAND -> 1
            liveSize > 1f + SIZE_DEADBAND -> -1
            else -> 0
        }
        val rawZoomTarget = currentZoom / liveSize.coerceAtLeast(0.05f)
        val stepCloser = zoomDirection > 0 && rawZoomTarget > MAX_ZOOM + 0.06f
        val zoomTarget = when {
            zoomDirection > 0 -> rawZoomTarget.coerceIn(1f, MAX_ZOOM)
            zoomDirection < 0 -> rawZoomTarget.coerceIn(1f, MAX_ZOOM)
            else -> null
        }

        val instructions = ArrayList<String>(3)
        when (moveX) {
            -1 -> instructions.add("Move left")
            1 -> instructions.add("Move right")
        }
        when (tiltY) {
            -1 -> instructions.add("Tilt up")
            1 -> instructions.add("Tilt down")
        }
        when {
            stepCloser -> instructions.add("Move closer")
            zoomDirection > 0 -> instructions.add("Zoom in")
            zoomDirection < 0 -> instructions.add("Zoom out")
        }
        val guidance = when {
            aligned -> "You're lined up — hold steady and shoot"
            instructions.isNotEmpty() -> instructions.joinToString(" · ") + " to line up"
            !levelOk -> "Level the horizon to line up"
            else -> "Hold steady — almost lined up"
        }

        val suggestions = ArrayList<AssistSuggestion>(4)
        if (zoomDirection != 0 && zoomTarget != null) {
            if (stepCloser) {
                suggestions.add(
                    AssistSuggestion(
                        kind = AssistHintKind.ZOOM,
                        text = "Move closer · zoom ${formatZoom(zoomTarget)}",
                        action = SuggestionAction.APPLY_ZOOM,
                        value = zoomTarget,
                    ),
                )
            } else {
                suggestions.add(
                    AssistSuggestion(
                        kind = AssistHintKind.ZOOM,
                        text = "Zoom to ${formatZoom(zoomTarget)}",
                        action = SuggestionAction.APPLY_ZOOM,
                        value = zoomTarget,
                    ),
                )
            }
        }
        if (!levelOk) {
            val degrees = (abs(safeRoll) * 10f).roundToInt() / 10f
            suggestions.add(
                AssistSuggestion(
                    kind = AssistHintKind.LEVEL,
                    text = "Level the phone — $degrees° off",
                ),
            )
        }
        addExposureSuggestion(suggestions, reading, exposureNormalized)

        return GuideState(
            trackedFrame = trackedFrame,
            anchorPoint = anchorPoint,
            guidance = guidance,
            score = score,
            aligned = aligned,
            subjectLost = false,
            moveX = moveX,
            tiltY = tiltY,
            zoomDirection = zoomDirection,
            zoomTarget = zoomTarget,
            stepCloser = stepCloser,
            levelOk = levelOk,
            rollDegrees = safeRoll,
            suggestions = suggestions,
        )
    }

    private fun addExposureSuggestion(
        suggestions: MutableList<AssistSuggestion>,
        reading: SceneReading,
        exposureNormalized: Float,
    ) {
        val current = exposureNormalized.coerceIn(-1f, 1f)
        var target: Float? = null
        var text: String? = null
        when {
            reading.clippedHighlights > 0.14f ||
                (reading.brightness > 0.80f && reading.clippedHighlights > 0.06f) -> {
                target = (current - 0.35f).coerceIn(-1f, 1f)
                text = "Highlights clipping — lower exposure"
            }
            reading.clippedShadows > 0.32f && reading.brightness < 0.34f -> {
                target = (current + 0.35f).coerceIn(-1f, 1f)
                text = "Shadows deep — lift exposure"
            }
            reading.brightness < 0.18f -> {
                target = (current + 0.45f).coerceIn(-1f, 1f)
                text = "Low light — raise exposure"
            }
            reading.contrast < 0.08f && reading.brightness in 0.25f..0.75f -> {
                text = "Flat light — look for stronger contrast"
            }
        }
        val adviceText = text ?: return
        if (target != null && abs(target - current) >= 0.05f) {
            suggestions.add(
                AssistSuggestion(
                    kind = AssistHintKind.EXPOSURE,
                    text = adviceText,
                    action = SuggestionAction.APPLY_EXPOSURE,
                    value = target,
                ),
            )
        } else {
            suggestions.add(
                AssistSuggestion(
                    kind = if (target != null) AssistHintKind.EXPOSURE else AssistHintKind.LIGHT,
                    text = adviceText,
                ),
            )
        }
    }

    private fun scoreFor(edgeError: Float): Int {
        val score = when {
            edgeError <= 0.08f -> 100f - (edgeError / 0.08f) * 10f
            else -> 90f - ((edgeError - 0.08f) / 0.42f).coerceAtMost(1f) * 82f
        }
        return score.roundToInt().coerceIn(8, 100)
    }

    private fun formatZoom(value: Float): String {
        val rounded = (value * 10f).roundToInt() / 10f
        return if (abs(rounded - rounded.toInt()) < 0.01f) {
            "${rounded.toInt()}×"
        } else {
            "${rounded}×"
        }
    }
}
