package com.rpkmanov.framed.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rpkmanov.framed.camera.CameraController
import com.rpkmanov.framed.camera.FrameReading
import com.rpkmanov.framed.data.AspectOption
import com.rpkmanov.framed.data.CoachingMode
import com.rpkmanov.framed.data.FlashMode
import com.rpkmanov.framed.data.GridStyle
import com.rpkmanov.framed.data.LessonDiagram
import com.rpkmanov.framed.data.PhotoMetadata
import com.rpkmanov.framed.data.Pose
import com.rpkmanov.framed.ui.AppViewModel
import com.rpkmanov.framed.ui.CameraViewModel
import com.rpkmanov.framed.ui.art.LessonArt
import com.rpkmanov.framed.ui.art.PoseArt
import com.rpkmanov.framed.ui.components.FileThumbnail
import com.rpkmanov.framed.ui.components.FramedButton
import com.rpkmanov.framed.ui.components.FramedButtonKind
import com.rpkmanov.framed.ui.components.FramedMark
import com.rpkmanov.framed.ui.components.IconRoundButton
import com.rpkmanov.framed.ui.components.LoadingView
import com.rpkmanov.framed.ui.components.SectionLabel
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.Ink
import com.rpkmanov.framed.ui.theme.Line
import com.rpkmanov.framed.ui.theme.Muted
import com.rpkmanov.framed.ui.theme.Paper
import com.rpkmanov.framed.ui.theme.Surface
import com.rpkmanov.framed.ui.theme.SurfaceHigh
import com.rpkmanov.framed.ui.theme.Teal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min

@Composable
fun CameraScreen(
    cameraVm: CameraViewModel,
    appVm: AppViewModel,
    onOpenEditor: (String) -> Unit,
    onOpenLibrary: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraState by cameraVm.state.collectAsStateWithLifecycle()
    val settings by appVm.settings.collectAsStateWithLifecycle()
    val selectedPose by appVm.selectedPose.collectAsStateWithLifecycle()
    val library by appVm.library.collectAsStateWithLifecycle()

    val haptic = LocalHapticFeedback.current
    val tapHaptic: () -> Unit = {
        if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    val strongHaptic: () -> Unit = {
        if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        if (!granted) permissionDenied = true
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var importing by remember { mutableStateOf(false) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            importing = true
            appVm.importPhoto(uri) { result ->
                importing = false
                result.onSuccess { onOpenEditor(it.id) }
                    .onFailure { cameraVm.reportError(it.message ?: "Could not import that photo") }
            }
        }
    }
    val launchImport: () -> Unit = {
        if (!importing) {
            tapHaptic()
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    val errorMessage = cameraState.error
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
            cameraVm.clearError()
        }
    }

    LaunchedEffect(cameraState.scanning) {
        if (cameraState.scanning) {
            delay(950)
            cameraVm.finishScan()
            strongHaptic()
        }
    }

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var boundCount by remember { mutableIntStateOf(0) }
    val controller = remember(previewView, hasPermission, lifecycleOwner) {
        val view = previewView
        if (hasPermission && view != null) {
            CameraController(
                context = context,
                lifecycleOwner = lifecycleOwner,
                previewView = view,
                onReading = { cameraVm.onReading(it) },
                onExposureRange = { cameraVm.updateExposureRange(it) },
                onBound = { boundCount++ },
                onError = { cameraVm.reportError(it) },
            )
        } else {
            null
        }
    }
    LaunchedEffect(controller) {
        controller?.start(cameraVm.state.value.frontCamera)
    }
    DisposableEffect(controller) {
        onDispose { controller?.release() }
    }
    LaunchedEffect(controller, boundCount, cameraState.frontCamera) {
        controller?.setLensFacing(cameraState.frontCamera)
    }
    LaunchedEffect(controller, boundCount, cameraState.flash, cameraState.zoomMultiplier, cameraState.exposure) {
        controller?.applySettings(cameraState.flash, cameraState.zoomMultiplier, cameraState.exposure)
    }
    DisposableEffect(Unit) {
        onDispose {
            cameraVm.setCountdown(null)
            cameraVm.finishScan()
        }
    }

    val scope = rememberCoroutineScope()
    var shutterBusy by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(focusPoint) {
        val point = focusPoint
        if (point != null) {
            delay(900)
            if (focusPoint == point) focusPoint = null
        }
    }

    val busy = shutterBusy || cameraState.capturing || cameraState.countdown != null
    val aligned = cameraState.smartFrame &&
        settings.coaching != CoachingMode.OFF &&
        cameraState.reading?.isAligned == true

    val performCapture: () -> Unit = {
        val current = cameraVm.state.value
        val tempFile = File(context.cacheDir, "capture_${System.currentTimeMillis()}.jpg")
        scope.launch {
            val ok = controller?.takePicture(tempFile) ?: false
            if (!ok) {
                tempFile.delete()
                cameraVm.setCountdown(null)
                cameraVm.reportError("Capture failed. Try again.")
                shutterBusy = false
            } else {
                strongHaptic()
                val metadata = PhotoMetadata(
                    lensLabel = if (current.frontCamera) "24 mm" else "26 mm",
                    zoomLabel = "${formatZoom(current.zoomMultiplier)}×",
                    exposureEv = current.exposure * current.exposureMaxEv,
                    flashUsed = !current.frontCamera && current.flash == FlashMode.ON,
                    capturedAt = System.currentTimeMillis(),
                    source = "camera",
                )
                cameraVm.saveCapture(
                    tempFile = tempFile,
                    frontCamera = current.frontCamera,
                    aspect = current.aspect,
                    metadata = metadata,
                    lookId = appVm.settings.value.defaultLookId,
                ) { result ->
                    shutterBusy = false
                    result.onSuccess { onOpenEditor(it.id) }
                }
            }
        }
    }

    val onShutter: () -> Unit = {
        if (!shutterBusy && !cameraState.capturing) {
            tapHaptic()
            shutterBusy = true
            val timer = cameraVm.state.value.timerSeconds
            if (timer <= 0) {
                performCapture()
            } else {
                scope.launch {
                    for (second in timer downTo 1) {
                        cameraVm.setCountdown(second)
                        tapHaptic()
                        delay(1000L)
                    }
                    cameraVm.setCountdown(null)
                    performCapture()
                }
            }
        }
    }

    val roll by rememberDeviceRoll()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CameraHeader(
                showGrid = cameraState.showGrid,
                onToggleGrid = {
                    tapHaptic()
                    cameraVm.toggleGrid()
                },
                onImport = launchImport,
            )

            if (!hasPermission) {
                CameraPermissionView(
                    denied = permissionDenied,
                    importing = importing,
                    onAllow = {
                        tapHaptic()
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onOpenSettings = {
                        tapHaptic()
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    },
                    onImport = launchImport,
                    modifier = Modifier.weight(1f),
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val targetRatio = cameraState.aspect.ratio
                    val availableRatio = maxWidth.value / maxHeight.value.coerceAtLeast(1f)
                    val viewWidth = if (targetRatio > availableRatio) maxWidth else maxHeight * targetRatio
                    val viewHeight = if (targetRatio > availableRatio) maxWidth / targetRatio else maxHeight
                    val shape = RoundedCornerShape(24.dp)
                    Box(
                        modifier = Modifier
                            .size(viewWidth.coerceAtLeast(80.dp), viewHeight.coerceAtLeast(80.dp))
                            .clip(shape)
                            .background(Color.Black)
                            .border(1.dp, Line, shape),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                    previewView = this
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Gentle vignette scrims keep controls legible over bright scenes.
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Ink.copy(alpha = 0.5f),
                                            Color.Transparent,
                                            Color.Transparent,
                                            Ink.copy(alpha = 0.55f),
                                        ),
                                    ),
                                ),
                        )

                        if (cameraState.showGrid && settings.defaultGrid != GridStyle.NONE) {
                            ViewGridOverlay(
                                style = settings.defaultGrid,
                                modifier = Modifier.matchParentSize(),
                            )
                        }

                        val pose = selectedPose
                        if (pose != null) {
                            PoseArt(
                                shape = pose.shape,
                                color = Paper.copy(alpha = 0.46f),
                                accent = Amber.copy(alpha = 0.72f),
                                mirrored = pose.mirrored,
                                showStage = false,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .fillMaxHeight(0.76f)
                                    .aspectRatio(0.7f),
                            )
                        }

                        val reading = cameraState.reading
                        if (cameraState.smartFrame && settings.coaching != CoachingMode.OFF && reading != null) {
                            CoachOverlay(
                                reading = reading,
                                aligned = reading.isAligned,
                                modifier = Modifier.matchParentSize(),
                            )
                        }

                        if (cameraState.scanning) {
                            ScanOverlay(modifier = Modifier.matchParentSize())
                        }

                        val focus = focusPoint
                        if (focus != null) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val radius = 28.dp.toPx()
                                drawCircle(
                                    color = Paper,
                                    radius = radius,
                                    center = focus,
                                    style = Stroke(1.8.dp.toPx()),
                                )
                                drawCircle(
                                    color = Amber,
                                    radius = radius * 0.16f,
                                    center = focus,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .pointerInput(controller) {
                                    detectTapGestures { offset ->
                                        controller?.focus(offset.x, offset.y)
                                        focusPoint = offset
                                        tapHaptic()
                                    }
                                },
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CameraPill(
                                    icon = when (cameraState.flash) {
                                        FlashMode.OFF -> Icons.Rounded.FlashOff
                                        FlashMode.AUTO -> Icons.Rounded.FlashAuto
                                        FlashMode.ON -> Icons.Rounded.FlashOn
                                    },
                                    text = cameraState.flash.label.uppercase(Locale.US),
                                    active = !cameraState.frontCamera && cameraState.flash != FlashMode.OFF,
                                    enabled = !cameraState.frontCamera,
                                    onClick = {
                                        tapHaptic()
                                        cameraVm.toggleFlash()
                                    },
                                )
                                CameraPill(
                                    icon = Icons.Rounded.Timer,
                                    text = if (cameraState.timerSeconds == 0) "TIMER" else "${cameraState.timerSeconds} SEC",
                                    active = cameraState.timerSeconds > 0,
                                    onClick = {
                                        tapHaptic()
                                        cameraVm.cycleTimer()
                                    },
                                )
                                Spacer(Modifier.weight(1f))
                                CameraPill(
                                    icon = Icons.Rounded.AspectRatio,
                                    text = cameraState.aspect.label,
                                    active = false,
                                    onClick = {
                                        tapHaptic()
                                        val options = AspectOption.entries
                                        val next = options[(options.indexOf(cameraState.aspect) + 1) % options.size]
                                        cameraVm.setAspect(next)
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (pose != null) {
                                    PoseChip(
                                        pose = pose,
                                        onClear = {
                                            tapHaptic()
                                            appVm.selectPose(null)
                                        },
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                if (settings.showLevel) {
                                    LevelIndicator(roll = roll)
                                }
                            }
                        }

                        if (settings.coaching != CoachingMode.OFF && cameraState.smartFrame && !cameraState.scanning) {
                            val cardReading = cameraState.reading
                            if (cardReading != null) {
                                ReadingCard(
                                    reading = cardReading,
                                    showExposure = settings.coaching == CoachingMode.FULL,
                                    onClose = {
                                        tapHaptic()
                                        cameraVm.setSmartFrame(false)
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                )
                            }
                        }

                        if (cameraState.scanning) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(14.dp)
                                    .clip(CircleShape)
                                    .background(Ink.copy(alpha = 0.82f))
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        color = Amber,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Text(
                                        text = "Reading light and balance…",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Paper,
                                    )
                                }
                            }
                        }

                        if (cameraState.countdown != null || cameraState.capturing) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Ink.copy(alpha = 0.62f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val count = cameraState.countdown
                                    if (count != null) {
                                        Text(
                                            text = count.toString(),
                                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 92.sp),
                                            color = Amber,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "HOLD STEADY",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Paper,
                                        )
                                    } else {
                                        CircularProgressIndicator(color = Amber, strokeWidth = 2.5.dp)
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            text = "SAVING CAPTURE",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Paper,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                CameraControls(
                    state = cameraState,
                    settings = settings,
                    aligned = aligned,
                    busy = busy,
                    canShoot = controller != null && hasPermission,
                    lastThumbnailFile = library.firstOrNull()?.let { appVm.thumbFile(it.id) },
                    lastThumbnailKey = library.firstOrNull()?.updatedAt,
                    onScan = {
                        if (!cameraState.scanning && settings.coaching != CoachingMode.OFF) {
                            tapHaptic()
                            cameraVm.beginScan()
                        }
                    },
                    onZoom = { multiplier ->
                        tapHaptic()
                        cameraVm.setZoom(multiplier)
                    },
                    onExposure = { value -> cameraVm.setExposure(value) },
                    onResetExposure = { cameraVm.setExposure(0f) },
                    onShutter = onShutter,
                    onSwitchCamera = {
                        tapHaptic()
                        cameraVm.toggleFrontCamera()
                    },
                    onOpenLibrary = onOpenLibrary,
                )
            }
        }

        if (importing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Ink.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center,
            ) {
                LoadingView(label = "Importing photo")
            }
        }
    }
}

@Composable
private fun CameraHeader(
    showGrid: Boolean,
    onToggleGrid: () -> Unit,
    onImport: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FramedMark(modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "Framed",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                color = Paper,
            )
            Text(
                text = "CAMERA COACH",
                style = MaterialTheme.typography.labelSmall,
                color = Amber,
            )
        }
        Spacer(Modifier.weight(1f))
        IconRoundButton(
            icon = if (showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
            contentDescription = if (showGrid) "Hide grid" else "Show grid",
            onClick = onToggleGrid,
            tint = if (showGrid) Amber else Paper,
            background = Surface,
        )
        Spacer(Modifier.width(8.dp))
        IconRoundButton(
            icon = Icons.Rounded.AddPhotoAlternate,
            contentDescription = "Import a photo",
            onClick = onImport,
            background = Surface,
        )
    }
}

@Composable
private fun CameraPermissionView(
    denied: Boolean,
    importing: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.65f)
                .clip(RoundedCornerShape(24.dp))
                .background(Surface)
                .border(1.dp, Line, RoundedCornerShape(24.dp)),
        ) {
            LessonArt(
                diagram = LessonDiagram.FRAME,
                modifier = Modifier.fillMaxSize(),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
                    .clip(CircleShape)
                    .background(Ink.copy(alpha = 0.8f))
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Amber))
                Spacer(Modifier.width(6.dp))
                Text("FIND THE FRAME", style = MaterialTheme.typography.labelSmall, color = Paper)
            }
        }
        Spacer(Modifier.height(22.dp))
        SectionLabel("Camera + composition coach", color = Amber)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Bring the scene\ninto focus.",
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 35.sp),
            color = Paper,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Framed uses the camera to show a live viewfinder, read the light and guide your framing. Everything stays on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(20.dp))
        FramedButton(
            text = if (importing) "Importing…" else "Allow camera access",
            onClick = onAllow,
            enabled = !importing,
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Rounded.CameraAlt,
        )
        if (denied) {
            Spacer(Modifier.height(10.dp))
            FramedButton(
                text = "Open system settings",
                onClick = onOpenSettings,
                enabled = !importing,
                modifier = Modifier.fillMaxWidth(),
                kind = FramedButtonKind.SECONDARY,
                icon = Icons.Rounded.Settings,
            )
        }
        Spacer(Modifier.height(10.dp))
        FramedButton(
            text = "Import a photo instead",
            onClick = onImport,
            enabled = !importing,
            modifier = Modifier.fillMaxWidth(),
            kind = FramedButtonKind.GHOST,
            icon = Icons.Rounded.AddPhotoAlternate,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "You can also edit photos already on your device.",
            style = MaterialTheme.typography.labelSmall,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CameraControls(
    state: com.rpkmanov.framed.ui.CameraUiState,
    settings: com.rpkmanov.framed.data.AppSettings,
    aligned: Boolean,
    busy: Boolean,
    canShoot: Boolean,
    lastThumbnailFile: File?,
    lastThumbnailKey: Any?,
    onScan: () -> Unit,
    onZoom: (Float) -> Unit,
    onExposure: (Float) -> Unit,
    onResetExposure: () -> Unit,
    onShutter: () -> Unit,
    onSwitchCamera: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shutterScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        label = "shutterScale",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val coachEnabled = settings.coaching != CoachingMode.OFF
            Surface(
                onClick = onScan,
                enabled = coachEnabled && !state.scanning,
                shape = CircleShape,
                color = when {
                    !coachEnabled -> SurfaceHigh
                    state.smartFrame -> Amber
                    else -> SurfaceHigh
                },
                border = if (state.smartFrame && coachEnabled) null else BorderStroke(1.dp, Line),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = when {
                            !coachEnabled -> Muted
                            state.smartFrame -> Ink
                            else -> Amber
                        },
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = when {
                            !coachEnabled -> "Coach off"
                            state.scanning -> "Scanning…"
                            state.smartFrame -> "Rescan scene"
                            else -> "Scan scene"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = when {
                            !coachEnabled -> Muted
                            state.smartFrame -> Ink
                            else -> Paper
                        },
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(1f, 2f, 3f).forEach { multiplier ->
                    val selected = abs(state.zoomMultiplier - multiplier) < 0.01f
                    Surface(
                        onClick = { onZoom(multiplier) },
                        shape = CircleShape,
                        color = if (selected) Amber else SurfaceHigh,
                        border = if (selected) null else BorderStroke(1.dp, Line),
                    ) {
                        Text(
                            text = "${multiplier.toInt()}×",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (selected) Ink else Muted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "EV",
                style = MaterialTheme.typography.labelMedium,
                color = if (state.exposure == 0f) Muted else Amber,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onResetExposure)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
            )
            Slider(
                value = state.exposure,
                onValueChange = onExposure,
                valueRange = -1f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Amber,
                    activeTrackColor = Amber,
                    inactiveTrackColor = SurfaceHigh,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            )
            Text(
                text = String.format(Locale.US, "%+.1f", state.exposure * state.exposureMaxEv),
                style = MaterialTheme.typography.labelMedium,
                color = Amber,
                textAlign = TextAlign.End,
                modifier = Modifier.width(40.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                onClick = onOpenLibrary,
                shape = RoundedCornerShape(14.dp),
                color = SurfaceHigh,
                border = BorderStroke(1.dp, Line),
                modifier = Modifier
                    .size(50.dp)
                    .semantics { contentDescription = "Open library" },
            ) {
                FileThumbnail(
                    file = lastThumbnailFile,
                    loadKey = lastThumbnailKey,
                    contentDescription = "Open library",
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Box(
                modifier = Modifier
                    .size(84.dp)
                    .graphicsLayer {
                        scaleX = shutterScale
                        scaleY = shutterScale
                    }
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = !busy && canShoot,
                        role = Role.Button,
                        onClick = onShutter,
                    )
                    .semantics { contentDescription = "Capture photo" },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .border(
                            width = 3.dp,
                            color = Paper.copy(alpha = if (!busy && canShoot) 0.92f else 0.35f),
                            shape = CircleShape,
                        ),
                )
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !canShoot || busy -> Paper.copy(alpha = 0.32f)
                                aligned -> Teal
                                else -> Paper
                            },
                        ),
                )
            }

            IconRoundButton(
                icon = Icons.Rounded.Cameraswitch,
                contentDescription = "Switch camera",
                onClick = onSwitchCamera,
                background = SurfaceHigh,
                borderColor = Line,
                size = 50.dp,
            )
        }
    }
}

@Composable
private fun CameraPill(
    icon: ImageVector,
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (active) Amber else Ink.copy(alpha = 0.7f),
        contentColor = if (active) Ink else Paper,
        border = if (active) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.alpha(if (enabled) 1f else 0.48f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) Ink else Paper,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PoseChip(
    pose: Pose,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClear,
        shape = CircleShape,
        color = Ink.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "POSE · ${pose.name.uppercase(Locale.US)}",
                style = MaterialTheme.typography.labelSmall,
                color = Paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear pose",
                tint = Muted,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun ReadingCard(
    reading: FrameReading,
    showExposure: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (reading.isAligned) Teal else Amber
    Surface(
        color = Ink.copy(alpha = 0.84f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (reading.isAligned) Teal.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .border(2.dp, accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = reading.score.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Paper,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reading.guidance,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    color = Paper,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showExposure && reading.exposureHint.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = reading.exposureHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            IconRoundButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Hide composition coach",
                onClick = onClose,
                size = 28.dp,
                background = SurfaceHigh,
                borderColor = Color.Transparent,
                tint = Muted,
            )
        }
    }
}

@Composable
private fun LevelIndicator(roll: Float, modifier: Modifier = Modifier) {
    val level = abs(roll) < 1.6f
    Box(
        modifier = modifier
            .size(68.dp, 24.dp)
            .clip(CircleShape)
            .background(Ink.copy(alpha = 0.62f)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val color = if (level) Amber else Color.White.copy(alpha = 0.72f)
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(center.x, size.height * 0.2f),
                end = Offset(center.x, size.height * 0.34f),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
            rotate(degrees = -roll, pivot = center) {
                drawLine(
                    color = color,
                    start = Offset(size.width * 0.18f, center.y),
                    end = Offset(size.width * 0.82f, center.y),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(color = color, radius = 2.2.dp.toPx(), center = center)
            }
        }
    }
}

@Composable
private fun ViewGridOverlay(style: GridStyle, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val color = Color.White.copy(alpha = 0.36f)
        val sw = 1.1.dp.toPx()
        if (style == GridStyle.THIRDS) {
            val xs = listOf(size.width / 3f, size.width * 2f / 3f)
            val ys = listOf(size.height / 3f, size.height * 2f / 3f)
            xs.forEach { x -> drawLine(color, Offset(x, 0f), Offset(x, size.height), sw) }
            ys.forEach { y -> drawLine(color, Offset(0f, y), Offset(size.width, y), sw) }
        } else if (style == GridStyle.GOLDEN) {
            val xs = listOf(size.width * 0.382f, size.width * 0.618f)
            val ys = listOf(size.height * 0.382f, size.height * 0.618f)
            xs.forEach { x -> drawLine(color, Offset(x, 0f), Offset(x, size.height), sw) }
            ys.forEach { y -> drawLine(color, Offset(0f, y), Offset(size.width, y), sw) }
            val faint = Color.White.copy(alpha = 0.14f)
            drawLine(faint, Offset(0f, 0f), Offset(size.width, size.height), sw)
            drawLine(faint, Offset(size.width, 0f), Offset(0f, size.height), sw)
        }
    }
}

@Composable
private fun CoachOverlay(
    reading: FrameReading,
    aligned: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "coachPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    Canvas(modifier = modifier) {
        val accent = if (aligned) Teal else Amber
        val target = Offset(size.width * reading.targetX, size.height * reading.targetY)
        val subject = Offset(size.width * reading.subjectX, size.height * reading.subjectY)

        val inset = 14.dp.toPx()
        val arm = 26.dp.toPx()
        val sw = 2.4.dp.toPx()
        val left = inset
        val top = inset
        val right = size.width - inset
        val bottom = size.height - inset
        fun bracket(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            drawLine(accent.copy(alpha = 0.78f), Offset(x1, y1), Offset(x2, y2), sw, StrokeCap.Round)
            drawLine(accent.copy(alpha = 0.78f), Offset(x2, y2), Offset(x3, y3), sw, StrokeCap.Round)
        }
        bracket(left, top + arm, left, top, left + arm, top)
        bracket(right - arm, top, right, top, right, top + arm)
        bracket(right, bottom - arm, right, bottom, right - arm, bottom)
        bracket(left + arm, bottom, left, bottom, left, bottom - arm)

        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        drawLine(
            color = accent.copy(alpha = 0.55f),
            start = subject,
            end = target,
            strokeWidth = 1.4.dp.toPx(),
            pathEffect = dash,
        )

        val targetRadius = 21.dp.toPx()
        drawCircle(
            color = accent.copy(alpha = if (aligned) 0.22f * pulse else 0.12f),
            radius = targetRadius * (if (aligned) 1.35f * pulse else 1.2f),
            center = target,
        )
        drawCircle(
            color = accent,
            radius = targetRadius,
            center = target,
            style = Stroke(2.dp.toPx()),
        )
        val tick = 5.dp.toPx()
        drawLine(accent, target.copy(x = target.x - targetRadius - tick), target.copy(x = target.x - targetRadius), 1.8.dp.toPx(), StrokeCap.Round)
        drawLine(accent, target.copy(x = target.x + targetRadius), target.copy(x = target.x + targetRadius + tick), 1.8.dp.toPx(), StrokeCap.Round)
        drawLine(accent, target.copy(y = target.y - targetRadius - tick), target.copy(y = target.y - targetRadius), 1.8.dp.toPx(), StrokeCap.Round)
        drawLine(accent, target.copy(y = target.y + targetRadius), target.copy(y = target.y + targetRadius + tick), 1.8.dp.toPx(), StrokeCap.Round)

        drawCircle(Paper, radius = 5.dp.toPx(), center = subject)
        drawCircle(Ink, radius = 2.dp.toPx(), center = subject)
    }
}

@Composable
private fun ScanOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scanLine")
    val progress by transition.animateFloat(
        initialValue = 0.04f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scanProgress",
    )
    Canvas(modifier = modifier) {
        val y = size.height * progress
        val beam = 46.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Amber.copy(alpha = 0.18f), Amber.copy(alpha = 0.32f)),
                startY = y - beam,
                endY = y,
            ),
            topLeft = Offset(0f, y - beam),
            size = androidx.compose.ui.geometry.Size(size.width, beam),
        )
        drawRect(
            color = Amber.copy(alpha = 0.92f),
            topLeft = Offset(0f, y),
            size = androidx.compose.ui.geometry.Size(size.width, 1.8.dp.toPx()),
        )
    }
}

@Composable
private fun rememberDeviceRoll(): androidx.compose.runtime.State<Float> {
    val context = LocalContext.current
    val roll = remember { mutableFloatStateOf(0f) }
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.values.size >= 2) {
                    val x = event.values[0]
                    val y = event.values[1]
                    if (abs(y) > 0.5f || abs(x) > 0.5f) {
                        val degrees = Math.toDegrees(atan2(x.toDouble(), y.toDouble())).toFloat()
                        if (degrees.isFinite()) {
                            roll.floatValue = (roll.floatValue * 0.7f + degrees.coerceIn(-30f, 30f) * 0.3f)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        try {
            if (sensorManager != null && sensor != null) {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        } catch (_: Exception) {
            // Level indicator simply stays at zero on devices without an accelerometer.
        }
        onDispose {
            try {
                sensorManager?.unregisterListener(listener)
            } catch (_: Exception) {
                Unit
            }
        }
    }
    return roll
}

private fun formatZoom(value: Float): String {
    val rounded = value.toInt()
    return if (abs(value - rounded) < 0.01f) rounded.toString() else String.format(Locale.US, "%.1f", value)
}
