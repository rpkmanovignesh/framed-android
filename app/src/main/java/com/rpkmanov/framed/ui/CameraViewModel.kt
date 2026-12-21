package com.rpkmanov.framed.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rpkmanov.framed.FramedApplication
import com.rpkmanov.framed.assist.AssistFrameSource
import com.rpkmanov.framed.assist.AssistGoal
import com.rpkmanov.framed.assist.AssistGuide
import com.rpkmanov.framed.assist.AutoFrameOutcome
import com.rpkmanov.framed.assist.GuideState
import com.rpkmanov.framed.assist.NormPoint
import com.rpkmanov.framed.assist.NormRect
import com.rpkmanov.framed.assist.SceneReading
import com.rpkmanov.framed.data.AspectOption
import com.rpkmanov.framed.data.FlashMode
import com.rpkmanov.framed.data.LibraryItem
import com.rpkmanov.framed.data.PhotoMetadata
import com.rpkmanov.framed.media.ImageRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class AssistHandle {
    NONE,
    MOVE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
}

data class CameraUiState(
    val flash: FlashMode = FlashMode.OFF,
    val aspect: AspectOption = AspectOption.THREE_FOUR,
    val timerSeconds: Int = 0,
    val zoomMultiplier: Float = 1f,
    val exposure: Float = 0f,
    val exposureMaxEv: Float = 2f,
    val frontCamera: Boolean = false,
    val showGrid: Boolean = true,
    val capturing: Boolean = false,
    val countdown: Int? = null,
    val error: String? = null,
    val assistScanning: Boolean = false,
    val assistDrawing: Boolean = false,
    val assistAdjustMode: Boolean = false,
    val assistAdjusting: Boolean = false,
    val assistSource: AssistFrameSource = AssistFrameSource.NONE,
    val assistFrame: NormRect? = null,
    val assistDraft: NormRect? = null,
    val assistSubject: NormRect? = null,
    val assistSubjectConfidence: Float = 0f,
    val assistGuide: GuideState? = null,
    val assistLocked: Boolean = false,
    val assistMessage: String? = null,
    val rollDegrees: Float = 0f,
)

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FramedApplication
    private val libraryRepository = app.libraryRepository

    private val _state = MutableStateFlow(CameraUiState())
    val state: StateFlow<CameraUiState> = _state.asStateFlow()

    private var latestReading: SceneReading? = null
    private var goal: AssistGoal? = null
    private var scanGeneration: Int = 0
    private var scanStartedAt: Long = 0L
    private var scanJob: Job? = null
    private var scanTimeoutJob: Job? = null
    private var alignedStreak: Int = 0
    private var unalignedStreak: Int = 0

    private var drawStart: NormPoint? = null
    private var adjustMode: AssistHandle = AssistHandle.NONE
    private var adjustStart: NormPoint? = null
    private var adjustOriginFrame: NormRect? = null
    private var adjustDraftFrame: NormRect? = null

    fun toggleFlash() {
        _state.update { current ->
            if (current.frontCamera) current else current.copy(
                flash = when (current.flash) {
                    FlashMode.OFF -> FlashMode.AUTO
                    FlashMode.AUTO -> FlashMode.ON
                    FlashMode.ON -> FlashMode.OFF
                },
            )
        }
    }

    fun setAspect(aspect: AspectOption) {
        if (_state.value.aspect == aspect) return
        clearAssistState()
        _state.update { it.copy(aspect = aspect) }
    }

    fun cycleTimer() {
        _state.update { current ->
            current.copy(
                timerSeconds = when (current.timerSeconds) {
                    0 -> 3
                    3 -> 10
                    else -> 0
                },
            )
        }
    }

    fun setZoom(multiplier: Float) {
        val clamped = multiplier.coerceIn(1f, 3f)
        if (abs(_state.value.zoomMultiplier - clamped) < 0.001f) return
        _state.update { it.copy(zoomMultiplier = clamped) }
        refreshGuide()
    }

    fun setExposure(normalized: Float) {
        val clamped = normalized.coerceIn(-1f, 1f)
        if (abs(_state.value.exposure - clamped) < 0.0005f) return
        _state.update { it.copy(exposure = clamped) }
        refreshGuide()
    }

    fun updateExposureRange(maxEv: Float) {
        if (maxEv > 0f) {
            _state.update { it.copy(exposureMaxEv = maxEv.coerceIn(0.5f, 6f)) }
        }
    }

    fun updateRoll(degrees: Float) {
        if (!degrees.isFinite()) return
        val clamped = degrees.coerceIn(-45f, 45f)
        if (abs(_state.value.rollDegrees - clamped) < 0.25f) return
        _state.update { it.copy(rollDegrees = clamped) }
        refreshGuide()
    }

    fun toggleFrontCamera() {
        clearAssistState()
        _state.update { current ->
            val nextFront = !current.frontCamera
            current.copy(
                frontCamera = nextFront,
                zoomMultiplier = 1f,
                flash = if (nextFront) FlashMode.OFF else current.flash,
            )
        }
    }

    fun toggleGrid() {
        _state.update { it.copy(showGrid = !it.showGrid) }
    }

    fun beginScan() {
        scanGeneration++
        val generation = scanGeneration
        scanJob?.cancel()
        scanTimeoutJob?.cancel()
        goal = null
        resetStreaks()
        drawStart = null
        adjustMode = AssistHandle.NONE
        scanStartedAt = System.currentTimeMillis()
        _state.update { current ->
            current.copy(
                assistScanning = true,
                assistDrawing = false,
                assistAdjustMode = false,
                assistAdjusting = false,
                assistSource = AssistFrameSource.NONE,
                assistFrame = null,
                assistDraft = null,
                assistGuide = null,
                assistLocked = false,
                assistMessage = null,
                error = null,
            )
        }
        scanTimeoutJob = viewModelScope.launch {
            delay(2400L)
            if (generation == scanGeneration && _state.value.assistScanning) {
                _state.update {
                    it.copy(
                        assistScanning = false,
                        assistMessage = "Scan timed out — tap Scan to try again",
                        error = "Scan timed out — try again",
                    )
                }
            }
        }
    }

    fun onAutoFrame(outcome: AutoFrameOutcome) {
        if (!_state.value.assistScanning) return
        val generation = scanGeneration
        val elapsed = System.currentTimeMillis() - scanStartedAt
        val wait = (MIN_SCAN_MS - elapsed).coerceAtLeast(0L)
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            if (wait > 0L) delay(wait)
            if (generation != scanGeneration || !_state.value.assistScanning) return@launch
            scanTimeoutJob?.cancel()
            val result = outcome.result
            if (result == null) {
                val message = outcome.error ?: "No clear subject — point at your subject and scan again"
                _state.update {
                    it.copy(
                        assistScanning = false,
                        assistMessage = message,
                        error = message,
                    )
                }
                return@launch
            }
            val newGoal = AssistGoal.create(
                frame = result.frame,
                referenceSubject = result.subjectBox,
                source = AssistFrameSource.AUTO,
            )
            goal = newGoal
            resetStreaks()
            _state.update { current ->
                current.copy(
                    assistScanning = false,
                    assistDrawing = false,
                    assistAdjustMode = false,
                    assistAdjusting = false,
                    assistSource = AssistFrameSource.AUTO,
                    assistFrame = newGoal.frame,
                    assistDraft = null,
                    assistSubject = result.subjectBox,
                    assistSubjectConfidence = result.subjectConfidence,
                    assistGuide = null,
                    assistLocked = false,
                    assistMessage = null,
                    error = null,
                )
            }
            latestReading?.let { reading ->
                val guide = AssistGuide.evaluate(
                    goal = newGoal,
                    reading = reading,
                    currentZoom = _state.value.zoomMultiplier,
                    exposureNormalized = _state.value.exposure,
                    rollDegrees = _state.value.rollDegrees,
                    frontCamera = _state.value.frontCamera,
                )
                publishGuide(guide)
            }
        }
    }

    fun startDrawMode() {
        scanGeneration++
        scanJob?.cancel()
        scanTimeoutJob?.cancel()
        goal = null
        resetStreaks()
        drawStart = null
        adjustMode = AssistHandle.NONE
        _state.update { current ->
            current.copy(
                assistScanning = false,
                assistDrawing = true,
                assistAdjustMode = false,
                assistAdjusting = false,
                assistSource = AssistFrameSource.NONE,
                assistFrame = null,
                assistDraft = null,
                assistGuide = null,
                assistLocked = false,
                assistMessage = "Drag across the viewfinder to draw your frame",
                error = null,
            )
        }
    }

    fun toggleAdjustMode() {
        val st = _state.value
        if (st.assistScanning || st.assistDrawing) return
        if (!st.assistAdjustMode) {
            if (goal == null || st.assistFrame == null) return
            adjustMode = AssistHandle.NONE
            resetStreaks()
            val source = st.assistFrame
            val size = min(source.width, source.height).coerceIn(MIN_FRAME_SIZE, 1f)
            val fitted = NormRect.fromCenter(
                cx = source.centerX.coerceIn(size / 2f, 1f - size / 2f),
                cy = source.centerY.coerceIn(size / 2f, 1f - size / 2f),
                size = size,
            )
            _state.update {
                it.copy(
                    assistAdjustMode = true,
                    assistLocked = false,
                    assistFrame = fitted,
                    assistMessage = "Drag frame to move · drag a corner to resize",
                )
            }
        } else {
            adjustMode = AssistHandle.NONE
            _state.update {
                it.copy(
                    assistAdjustMode = false,
                    assistAdjusting = false,
                    assistDraft = null,
                    assistMessage = null,
                )
            }
            refreshGuide()
        }
    }

    fun cancelDrawMode() {
        drawStart = null
        _state.update {
            it.copy(
                assistDrawing = false,
                assistDraft = null,
                assistMessage = null,
            )
        }
    }

    fun beginDrawGesture(point: NormPoint) {
        if (!_state.value.assistDrawing) return
        drawStart = point
        _state.update {
            it.copy(
                assistDraft = NormRect(point.x, point.y, point.x, point.y),
                assistMessage = null,
            )
        }
    }

    fun updateDrawGesture(point: NormPoint) {
        if (!_state.value.assistDrawing) return
        val start = drawStart ?: return
        val dx = point.x - start.x
        val dy = point.y - start.y
        val size = max(abs(dx), abs(dy)).coerceIn(MIN_FRAME_SIZE, 1f)
        val directionX = if (dx >= 0f) 1f else -1f
        val directionY = if (dy >= 0f) 1f else -1f
        val left = if (directionX > 0f) start.x else start.x - size
        val top = if (directionY > 0f) start.y else start.y - size
        val clampedLeft = left.coerceIn(0f, 1f - size)
        val clampedTop = top.coerceIn(0f, 1f - size)
        val rect = NormRect(
            left = clampedLeft,
            top = clampedTop,
            right = clampedLeft + size,
            bottom = clampedTop + size,
        )
        _state.update { it.copy(assistDraft = rect) }
    }

    fun finishDrawGesture() {
        if (!_state.value.assistDrawing) return
        val rect = _state.value.assistDraft
        drawStart = null
        if (rect == null || rect.width < MIN_FRAME_SIZE * 0.92f) {
            _state.update {
                it.copy(
                    assistDraft = null,
                    assistMessage = "Drag a larger frame",
                )
            }
            return
        }
        val reading = latestReading
        val subject = reading?.subjectBox
        if (reading == null || subject == null) {
            _state.update {
                it.copy(
                    assistDrawing = false,
                    assistDraft = null,
                    assistMessage = "Point at a clear subject, then draw the frame again",
                )
            }
            return
        }
        if (!rect.contains(subject.centerX, subject.centerY, margin = 0.02f)) {
            _state.update {
                it.copy(
                    assistDraft = null,
                    assistMessage = "Draw the frame around your subject",
                )
            }
            return
        }
        val newGoal = AssistGoal.create(rect, subject, AssistFrameSource.USER)
        goal = newGoal
        resetStreaks()
        _state.update { current ->
            current.copy(
                assistDrawing = false,
                assistAdjusting = false,
                assistDraft = null,
                assistSource = AssistFrameSource.USER,
                assistFrame = newGoal.frame,
                assistSubject = subject,
                assistSubjectConfidence = reading.confidence,
                assistGuide = null,
                assistLocked = false,
                assistMessage = null,
            )
        }
        refreshGuide()
    }

    fun beginAdjustGesture(mode: AssistHandle, point: NormPoint) {
        val st = _state.value
        if (mode == AssistHandle.NONE || st.assistScanning || st.assistDrawing) return
        val currentGoal = goal ?: return
        val frame = st.assistFrame ?: currentGoal.frame
        adjustMode = mode
        adjustStart = point
        adjustOriginFrame = frame
        adjustDraftFrame = frame
        _state.update { it.copy(assistAdjusting = true, assistDraft = frame) }
    }

    fun updateAdjustGesture(point: NormPoint) {
        if (adjustMode == AssistHandle.NONE) return
        val start = adjustStart ?: return
        val origin = adjustOriginFrame ?: return
        val dx = point.x - start.x
        val dy = point.y - start.y
        val updated: NormRect = when (adjustMode) {
            AssistHandle.MOVE -> {
                val left = (origin.left + dx).coerceIn(0f, 1f - origin.width)
                val top = (origin.top + dy).coerceIn(0f, 1f - origin.height)
                NormRect(left, top, left + origin.width, top + origin.height)
            }
            AssistHandle.TOP_LEFT -> {
                val maxSize = min(origin.right, origin.bottom).coerceAtLeast(MIN_FRAME_SIZE)
                val wanted = max(origin.width - dx, origin.height - dy)
                val size = wanted.coerceIn(MIN_FRAME_SIZE, maxSize)
                NormRect(origin.right - size, origin.bottom - size, origin.right, origin.bottom)
            }
            AssistHandle.TOP_RIGHT -> {
                val maxSize = min(1f - origin.left, origin.bottom).coerceAtLeast(MIN_FRAME_SIZE)
                val wanted = max(origin.width + dx, origin.height - dy)
                val size = wanted.coerceIn(MIN_FRAME_SIZE, maxSize)
                NormRect(origin.left, origin.bottom - size, origin.left + size, origin.bottom)
            }
            AssistHandle.BOTTOM_LEFT -> {
                val maxSize = min(origin.right, 1f - origin.top).coerceAtLeast(MIN_FRAME_SIZE)
                val wanted = max(origin.width - dx, origin.height + dy)
                val size = wanted.coerceIn(MIN_FRAME_SIZE, maxSize)
                NormRect(origin.right - size, origin.top, origin.right, origin.top + size)
            }
            AssistHandle.BOTTOM_RIGHT -> {
                val maxSize = min(1f - origin.left, 1f - origin.top).coerceAtLeast(MIN_FRAME_SIZE)
                val wanted = max(origin.width + dx, origin.height + dy)
                val size = wanted.coerceIn(MIN_FRAME_SIZE, maxSize)
                NormRect(origin.left, origin.top, origin.left + size, origin.top + size)
            }
            AssistHandle.NONE -> origin
        }
        adjustDraftFrame = updated
        _state.update { it.copy(assistDraft = updated, assistFrame = updated) }
    }

    fun finishAdjustGesture() {
        if (adjustMode == AssistHandle.NONE) return
        val mode = adjustMode
        val origin = adjustOriginFrame
        val updated = adjustDraftFrame
        adjustMode = AssistHandle.NONE
        adjustStart = null
        adjustOriginFrame = null
        adjustDraftFrame = null
        val st = _state.value
        if (mode == AssistHandle.NONE || updated == null) {
            _state.update { it.copy(assistAdjusting = false, assistDraft = null) }
            return
        }
        val reading = latestReading
        val subject = reading?.subjectBox
        if (reading == null || subject == null) {
            if (origin != null) {
                _state.update {
                    it.copy(
                        assistAdjusting = false,
                        assistDraft = null,
                        assistFrame = origin,
                        assistMessage = "Subject lost — frame kept as it was",
                    )
                }
            } else {
                _state.update { it.copy(assistAdjusting = false, assistDraft = null) }
            }
            return
        }
        val source = if (st.assistSource == AssistFrameSource.AUTO) AssistFrameSource.AUTO else AssistFrameSource.USER
        val newGoal = AssistGoal.create(updated, subject, source)
        goal = newGoal
        resetStreaks()
        val guide = AssistGuide.evaluate(
            goal = newGoal,
            reading = reading,
            currentZoom = st.zoomMultiplier,
            exposureNormalized = st.exposure,
            rollDegrees = st.rollDegrees,
            frontCamera = st.frontCamera,
        )
        _state.update { current ->
            current.copy(
                assistAdjusting = false,
                assistDraft = null,
                assistSource = source,
                assistFrame = newGoal.frame,
                assistSubject = subject,
                assistSubjectConfidence = reading.confidence,
                assistGuide = guide,
                assistLocked = false,
                assistMessage = "Drag frame to move · drag a corner to resize",
            )
        }
    }

    fun cancelAssist() {
        clearAssistState()
    }

    private fun clearAssistState() {
        scanGeneration++
        scanJob?.cancel()
        scanTimeoutJob?.cancel()
        goal = null
        resetStreaks()
        drawStart = null
        adjustMode = AssistHandle.NONE
        adjustStart = null
        adjustOriginFrame = null
        adjustDraftFrame = null
        _state.update { current ->
            current.copy(
                assistScanning = false,
                assistDrawing = false,
                assistAdjustMode = false,
                assistAdjusting = false,
                assistSource = AssistFrameSource.NONE,
                assistFrame = null,
                assistDraft = null,
                assistSubject = null,
                assistSubjectConfidence = 0f,
                assistGuide = null,
                assistLocked = false,
                assistMessage = null,
            )
        }
    }

    fun onReading(reading: SceneReading) {
        latestReading = reading
        val currentGoal = goal ?: return
        val st = _state.value
        if (st.assistScanning || st.assistDrawing || st.assistAdjusting || st.assistAdjustMode) return
        val guide = AssistGuide.evaluate(
            goal = currentGoal,
            reading = reading,
            currentZoom = st.zoomMultiplier,
            exposureNormalized = st.exposure,
            rollDegrees = st.rollDegrees,
            frontCamera = st.frontCamera,
        )
        val locked = updateLock(guide, st.assistLocked)
        _state.update { current ->
            current.copy(
                assistFrame = guide.trackedFrame ?: current.assistFrame,
                assistSubject = reading.subjectBox ?: current.assistSubject,
                assistSubjectConfidence = reading.confidence,
                assistGuide = guide,
                assistLocked = locked,
            )
        }
    }

    private fun refreshGuide() {
        val currentGoal = goal ?: return
        val st = _state.value
        if (st.assistScanning || st.assistDrawing || st.assistAdjusting || st.assistAdjustMode) return
        val reading = latestReading ?: return
        val guide = AssistGuide.evaluate(
            goal = currentGoal,
            reading = reading,
            currentZoom = st.zoomMultiplier,
            exposureNormalized = st.exposure,
            rollDegrees = st.rollDegrees,
            frontCamera = st.frontCamera,
        )
        publishGuide(guide)
    }

    private fun publishGuide(guide: GuideState) {
        val st = _state.value
        val locked = updateLock(guide, st.assistLocked)
        _state.update { current ->
            current.copy(
                assistFrame = guide.trackedFrame ?: current.assistFrame,
                assistGuide = guide,
                assistLocked = locked,
            )
        }
    }

    private fun updateLock(guide: GuideState, currentlyLocked: Boolean): Boolean {
        if (guide.subjectLost) {
            alignedStreak = 0
            unalignedStreak = 0
            return false
        }
        if (guide.aligned) {
            alignedStreak++
            unalignedStreak = 0
            return if (alignedStreak >= 2) true else currentlyLocked
        } else {
            alignedStreak = 0
            unalignedStreak++
            return if (unalignedStreak >= 2) false else currentlyLocked
        }
    }

    private fun resetStreaks() {
        alignedStreak = 0
        unalignedStreak = 0
    }

    fun setCountdown(seconds: Int?) {
        _state.update { it.copy(countdown = seconds) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun reportError(message: String) {
        _state.update { it.copy(error = message) }
    }

    fun saveCapture(
        tempFile: File,
        frontCamera: Boolean,
        aspect: AspectOption,
        assistFrame: NormRect?,
        metadata: PhotoMetadata,
        lookId: String,
        onResult: (Result<LibraryItem>) -> Unit,
    ) {
        _state.update { it.copy(capturing = true, countdown = null, error = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    var bitmap = ImageRenderer.decodeFile(tempFile, 2560)
                        ?: return@withContext Result.failure(IllegalStateException("Could not process capture"))
                    bitmap = ImageRenderer.centerCrop(bitmap, aspect.ratio)
                    if (frontCamera) {
                        bitmap = ImageRenderer.flipHorizontal(bitmap)
                    }
                    if (assistFrame != null && assistFrame.isUsable()) {
                        bitmap = ImageRenderer.cropToNormRect(bitmap, assistFrame)
                    }
                    try {
                        val item = libraryRepository.addFromBitmap(
                            bitmap = bitmap,
                            metadata = metadata,
                            lookId = lookId,
                            source = "camera",
                        )
                        Result.success(item)
                    } finally {
                        bitmap.recycle()
                    }
                } catch (error: Exception) {
                    Result.failure(error)
                } finally {
                    tempFile.delete()
                }
            }
            _state.update { it.copy(capturing = false) }
            if (result.isSuccess) {
                clearAssistState()
            } else {
                result.onFailure { error ->
                    _state.update { it.copy(error = error.message ?: "Capture failed") }
                }
            }
            onResult(result)
        }
    }

    companion object {
        private const val MIN_SCAN_MS = 650L
        private const val MIN_FRAME_SIZE = 0.18f
    }
}
