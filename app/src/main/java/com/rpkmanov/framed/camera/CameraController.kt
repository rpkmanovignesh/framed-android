package com.rpkmanov.framed.camera

import android.content.Context
import android.os.SystemClock
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.rpkmanov.framed.data.FlashMode
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class CameraController(
    context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    private val onReading: (FrameReading) -> Unit,
    private val onExposureRange: (Float) -> Unit,
    private val onBound: () -> Unit,
    private val onError: (String) -> Unit,
) {
    private val appContext = context.applicationContext
    private val mainExecutor = ContextCompat.getMainExecutor(appContext)
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var boundFacing: Int? = null
    private var released = false
    private var lastAnalysisAt = 0L

    fun start(initialFrontCamera: Boolean) {
        lensFacing = if (initialFrontCamera) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
        val future = ProcessCameraProvider.getInstance(appContext)
        future.addListener({
            if (released) return@addListener
            try {
                provider = future.get()
                bindCurrent()
            } catch (_: Exception) {
                onError("Camera is not available on this device")
            }
        }, mainExecutor)
    }

    fun setLensFacing(frontCamera: Boolean) {
        val wanted = if (frontCamera) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
        if (wanted == lensFacing) return
        lensFacing = wanted
        if (provider != null) bindCurrent()
    }

    private fun bindCurrent() {
        if (released) return
        val p = provider ?: return
        val wanted = lensFacing
        val selector = try {
            CameraSelector.Builder().requireLensFacing(wanted).build()
        } catch (_: Exception) {
            onError("Camera is not available on this device")
            return
        }
        try {
            if (!p.hasCamera(selector)) {
                onError(if (wanted == CameraSelector.LENS_FACING_FRONT) "No front camera available" else "No back camera available")
                return
            }
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setJpegQuality(92)
                .build()
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .build()
            analysis.setAnalyzer(analysisExecutor) { image -> analyzeImage(image) }

            imageAnalysis?.clearAnalyzer()
            p.unbindAll()
            val bound = try {
                p.bindToLifecycle(lifecycleOwner, selector, preview, capture, analysis)
            } catch (second: Exception) {
                if (wanted == CameraSelector.LENS_FACING_FRONT) {
                    // Some devices report a front camera that cannot be bound; fall back gracefully.
                    lensFacing = CameraSelector.LENS_FACING_BACK
                    onError("Front camera unavailable — using back camera")
                    bindCurrent()
                } else {
                    throw second
                }
                return
            }
            camera = bound
            imageCapture = capture
            imageAnalysis = analysis
            boundFacing = wanted
            lastAnalysisAt = 0L
            val state = bound.cameraInfo.exposureState
            val step = state.exposureCompensationStep.toFloat()
            val range = state.exposureCompensationRange
            val maxEv = max(abs(range.lower), abs(range.upper)) * step
            onExposureRange(if (maxEv > 0f) maxEv else 2f)
            onBound()
        } catch (_: Exception) {
            onError("Could not start the camera")
        }
    }

    fun applySettings(flash: FlashMode, zoomMultiplier: Float, exposureNormalized: Float) {
        imageCapture?.flashMode = when (flash) {
            FlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashMode.ON -> ImageCapture.FLASH_MODE_ON
        }
        val cam = camera ?: return
        try {
            val zoomState = cam.cameraInfo.zoomState.value
            if (zoomState != null) {
                val ratio = zoomMultiplier.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
                cam.cameraControl.setZoomRatio(ratio)
            }
            val expState = cam.cameraInfo.exposureState
            val range = expState.exposureCompensationRange
            val index = if (exposureNormalized >= 0f) {
                (range.upper * exposureNormalized).roundToInt()
            } else {
                (range.lower * -exposureNormalized).roundToInt()
            }
            cam.cameraControl.setExposureCompensationIndex(index.coerceIn(range.lower, range.upper))
        } catch (_: Exception) {
            // Some devices do not support every control; capture still works.
        }
    }

    fun focus(x: Float, y: Float) {
        val cam = camera ?: return
        try {
            val width = previewView.width.toFloat().coerceAtLeast(1f)
            val height = previewView.height.toFloat().coerceAtLeast(1f)
            val point = previewView.meteringPointFactory.createPoint(
                x.coerceIn(0f, width),
                y.coerceIn(0f, height),
            )
            val action = FocusMeteringAction.Builder(
                point,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
            ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
            cam.cameraControl.startFocusAndMetering(action)
        } catch (_: Exception) {
            // Tap-to-focus is optional on fixed-focus cameras.
        }
    }

    suspend fun takePicture(outputFile: File): Boolean = suspendCancellableCoroutine { cont ->
        val capture = imageCapture
        if (capture == null) {
            if (cont.isActive) cont.resume(false)
            return@suspendCancellableCoroutine
        }
        val options = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        capture.takePicture(
            options,
            mainExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    if (cont.isActive) cont.resume(true)
                }

                override fun onError(exception: ImageCaptureException) {
                    if (cont.isActive) cont.resume(false)
                }
            },
        )
    }

    private fun analyzeImage(image: ImageProxy) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (now - lastAnalysisAt < 180L) return
            lastAnalysisAt = now
            val plane = image.planes[0]
            val w = image.width
            val h = image.height
            if (w <= 0 || h <= 0) return
            val buffer = plane.buffer.duplicate()
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val luma = ByteArray(w * h)
            if (pixelStride == 1) {
                for (row in 0 until h) {
                    val offset = row * rowStride
                    if (offset >= 0 && offset + w <= buffer.capacity()) {
                        buffer.position(offset)
                        buffer.get(luma, row * w, w)
                    } else if (offset < buffer.capacity()) {
                        buffer.position(offset)
                        val count = minOf(w, buffer.remaining())
                        buffer.get(luma, row * w, count)
                    }
                }
            } else {
                for (row in 0 until h) {
                    for (col in 0 until w) {
                        val idx = row * rowStride + col * pixelStride
                        if (idx < buffer.capacity()) {
                            luma[row * w + col] = buffer.get(idx)
                        }
                    }
                }
            }

            var reading = when (image.imageInfo.rotationDegrees) {
                90 -> {
                    val outW = h
                    val rotated = ByteArray(w * h)
                    for (row in 0 until h) {
                        for (col in 0 until w) {
                            val nx = h - 1 - row
                            val ny = col
                            rotated[ny * outW + nx] = luma[row * w + col]
                        }
                    }
                    CoachAnalyzer.analyze(rotated, h, w)
                }
                180 -> {
                    val rotated = ByteArray(w * h)
                    for (row in 0 until h) {
                        for (col in 0 until w) {
                            rotated[(h - 1 - row) * w + (w - 1 - col)] = luma[row * w + col]
                        }
                    }
                    CoachAnalyzer.analyze(rotated, w, h)
                }
                270 -> {
                    val outW = h
                    val rotated = ByteArray(w * h)
                    for (row in 0 until h) {
                        for (col in 0 until w) {
                            val nx = row
                            val ny = w - 1 - col
                            rotated[ny * outW + nx] = luma[row * w + col]
                        }
                    }
                    CoachAnalyzer.analyze(rotated, h, w)
                }
                else -> CoachAnalyzer.analyze(luma, w, h)
            }
            if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                reading = reading.copy(
                    subjectX = 1f - reading.subjectX,
                    targetX = 1f - reading.targetX,
                    guidance = reading.guidance
                        .replace("left", "__swap__")
                        .replace("right", "left")
                        .replace("__swap__", "right"),
                )
            }
            onReading(reading)
        } catch (_: Exception) {
            // Ignore frames that fail to decode while the camera is rebinding.
        } finally {
            image.close()
        }
    }

    fun release() {
        released = true
        try {
            imageAnalysis?.clearAnalyzer()
            provider?.unbindAll()
        } catch (_: Exception) {
            // Ignore teardown races.
        }
        imageAnalysis = null
        imageCapture = null
        camera = null
        analysisExecutor.shutdown()
    }
}
