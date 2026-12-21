package com.rpkmanov.framed.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rpkmanov.framed.FramedApplication
import com.rpkmanov.framed.camera.FrameReading
import com.rpkmanov.framed.data.AspectOption
import com.rpkmanov.framed.data.FlashMode
import com.rpkmanov.framed.data.LibraryItem
import com.rpkmanov.framed.data.PhotoMetadata
import com.rpkmanov.framed.media.ImageRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class CameraUiState(
    val flash: FlashMode = FlashMode.OFF,
    val aspect: AspectOption = AspectOption.THREE_FOUR,
    val timerSeconds: Int = 0,
    val zoomMultiplier: Float = 1f,
    val exposure: Float = 0f,
    val exposureMaxEv: Float = 2f,
    val frontCamera: Boolean = false,
    val smartFrame: Boolean = false,
    val showGrid: Boolean = true,
    val reading: FrameReading? = null,
    val scanning: Boolean = false,
    val capturing: Boolean = false,
    val countdown: Int? = null,
    val error: String? = null,
)

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FramedApplication
    private val libraryRepository = app.libraryRepository

    private val _state = MutableStateFlow(CameraUiState())
    val state: StateFlow<CameraUiState> = _state.asStateFlow()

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
        _state.update { it.copy(zoomMultiplier = multiplier.coerceIn(1f, 3f)) }
    }

    fun setExposure(normalized: Float) {
        _state.update { it.copy(exposure = normalized.coerceIn(-1f, 1f)) }
    }

    fun updateExposureRange(maxEv: Float) {
        if (maxEv > 0f) {
            _state.update { it.copy(exposureMaxEv = maxEv.coerceIn(0.5f, 6f)) }
        }
    }

    fun toggleFrontCamera() {
        _state.update { current ->
            current.copy(
                frontCamera = !current.frontCamera,
                zoomMultiplier = 1f,
                flash = if (current.frontCamera) FlashMode.OFF else current.flash,
            )
        }
    }

    fun toggleSmartFrame() {
        _state.update { it.copy(smartFrame = !it.smartFrame) }
    }

    fun setSmartFrame(enabled: Boolean) {
        _state.update { it.copy(smartFrame = enabled) }
    }

    fun toggleGrid() {
        _state.update { it.copy(showGrid = !it.showGrid) }
    }

    fun onReading(reading: FrameReading) {
        _state.update { it.copy(reading = reading) }
    }

    fun beginScan() {
        _state.update { it.copy(scanning = true, smartFrame = true) }
    }

    fun finishScan() {
        _state.update { it.copy(scanning = false) }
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
            result.onFailure { error ->
                _state.update { it.copy(error = error.message ?: "Capture failed") }
            }
            onResult(result)
        }
    }
}
