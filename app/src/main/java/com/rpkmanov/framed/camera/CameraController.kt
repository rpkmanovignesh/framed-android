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
import com.rpkmanov.framed.assist.AutoFrameFinder
import com.rpkmanov.framed.assist.AutoFrameOutcome
import com.rpkmanov.framed.assist.SceneGrid
import com.rpkmanov.framed.assist.SceneReading
import com.rpkmanov.framed.assist.SceneTracker
import com.rpkmanov.framed.data.FlashMode
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class CameraController(
    context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    private val onReading: (SceneReading) -> Unit,
    private val onAutoFrame: (AutoFrameOutcome) -> Unit,
    private val onExposureRange: (Float) -> Unit,
    private val onBound: () -> Unit,
    private val onError: (String) -> Unit,
) {
    private val appContext = context.applicationContext
    private val mainExecutor = ContextCompat.getMainExecutor(appContext)
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private val tracker = SceneTracker()
    private val scanRequested = AtomicBoolean(false)

    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var released = false
    private var lastAnalysisAt = 0L

    @Volatile
    private var viewAspect = 0.75f

    private var samplingMap: SamplingMap? = null
    private var lumaGrid: FloatArray? = null
    private var uGrid: FloatArray? = null
    private var vGrid: FloatArray? = null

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

    fun setViewAspect(ratio: Float) {
        if (ratio > 0.2f && abs(ratio - viewAspect) > 0.001f) {
            viewAspect = ratio
        }
    }

    fun requestAutoScan() {
        scanRequested.set(true)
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
            tracker.reset()
            samplingMap = null
            lastAnalysisAt = 0L
            scanRequested.set(false)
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
            if (lastAnalysisAt != 0L && now - lastAnalysisAt < 70L) return
            lastAnalysisAt = now

            val rawW = image.width
            val rawH = image.height
            if (rawW <= 0 || rawH <= 0 || image.planes.size < 3) return
            val yPlane = image.planes[0]
            val uPlane = image.planes[1]
            val vPlane = image.planes[2]
            val rotation = image.imageInfo.rotationDegrees
            val front = lensFacing == CameraSelector.LENS_FACING_FRONT
            val aspect = viewAspect
            val key = SampleKey(
                width = rawW,
                height = rawH,
                rotation = rotation,
                front = front,
                aspect = aspect,
                yRowStride = yPlane.rowStride,
                yPixelStride = yPlane.pixelStride,
                uRowStride = uPlane.rowStride,
                uPixelStride = uPlane.pixelStride,
                vRowStride = vPlane.rowStride,
                vPixelStride = vPlane.pixelStride,
            )
            val map = samplingMap?.takeIf { it.key == key } ?: buildSamplingMap(key).also {
                samplingMap = it
            }
            val n = map.gridW * map.gridH
            val luma = lumaGrid?.takeIf { it.size == n } ?: FloatArray(n).also { lumaGrid = it }
            val u = uGrid?.takeIf { it.size == n } ?: FloatArray(n).also { uGrid = it }
            val v = vGrid?.takeIf { it.size == n } ?: FloatArray(n).also { vGrid = it }

            val yBuf = yPlane.buffer.duplicate()
            val uBuf = uPlane.buffer.duplicate()
            val vBuf = vPlane.buffer.duplicate()
            val yLimit = yBuf.limit()
            val uLimit = uBuf.limit()
            val vLimit = vBuf.limit()
            for (i in 0 until n) {
                val yi = map.yIndex[i]
                luma[i] = if (yi in 0 until yLimit) (yBuf.get(yi).toInt() and 0xFF) / 255f else 0f
                val ui = map.uIndex[i]
                u[i] = if (ui in 0 until uLimit) (uBuf.get(ui).toInt() and 0xFF) / 255f else 0.5f
                val vi = map.vIndex[i]
                v[i] = if (vi in 0 until vLimit) (vBuf.get(vi).toInt() and 0xFF) / 255f else 0.5f
            }

            val grid = SceneGrid(map.gridW, map.gridH, luma, u, v)
            val reading = tracker.process(grid).reading
            val scanNow = scanRequested.getAndSet(false)
            val scanOutcome = if (scanNow) AutoFrameFinder.find(reading) else null
            mainExecutor.execute {
                onReading(reading)
                if (scanOutcome != null) onAutoFrame(scanOutcome)
            }
        } catch (_: Exception) {
            // Ignore individual frames that fail while the camera is rebinding.
        } finally {
            image.close()
        }
    }

    private data class SampleKey(
        val width: Int,
        val height: Int,
        val rotation: Int,
        val front: Boolean,
        val aspect: Float,
        val yRowStride: Int,
        val yPixelStride: Int,
        val uRowStride: Int,
        val uPixelStride: Int,
        val vRowStride: Int,
        val vPixelStride: Int,
    )

    private class SamplingMap(
        val key: SampleKey,
        val gridW: Int,
        val gridH: Int,
        val yIndex: IntArray,
        val uIndex: IntArray,
        val vIndex: IntArray,
    )

    private fun buildSamplingMap(key: SampleKey): SamplingMap {
        val gridW = 32
        val gridH = (gridW / key.aspect.coerceIn(0.45f, 1.2f)).roundToInt().coerceIn(24, 64)
        val n = gridW * gridH
        val yIndex = IntArray(n)
        val uIndex = IntArray(n)
        val vIndex = IntArray(n)

        for (gy in 0 until gridH) {
            for (gx in 0 until gridW) {
                val out = gy * gridW + gx
                val previewX = (gx + 0.5f) / gridW
                val previewY = (gy + 0.5f) / gridH
                val raw = PreviewGeometry.rawPoint(
                    previewX = previewX,
                    previewY = previewY,
                    rotationDegrees = key.rotation,
                    frontCamera = key.front,
                    rawWidth = key.width,
                    rawHeight = key.height,
                    viewAspect = key.aspect,
                )
                val rx = (raw.x * (key.width - 1)).roundToInt().coerceIn(0, key.width - 1)
                val ry = (raw.y * (key.height - 1)).roundToInt().coerceIn(0, key.height - 1)
                yIndex[out] = ry * key.yRowStride + rx * key.yPixelStride
                val cx = rx / 2
                val cy = ry / 2
                uIndex[out] = cy * key.uRowStride + cx * key.uPixelStride
                vIndex[out] = cy * key.vRowStride + cx * key.vPixelStride
            }
        }
        return SamplingMap(key, gridW, gridH, yIndex, uIndex, vIndex)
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
