package com.rpkmanov.framed.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rpkmanov.framed.data.FilmLook
import com.rpkmanov.framed.data.FilmLooks
import com.rpkmanov.framed.data.FrameStyle
import com.rpkmanov.framed.data.LibraryItem
import com.rpkmanov.framed.data.PhotoAdjustments
import com.rpkmanov.framed.media.ImageMath
import com.rpkmanov.framed.ui.EditorViewModel
import com.rpkmanov.framed.ui.components.BackHeader
import com.rpkmanov.framed.ui.components.ConfirmDialog
import com.rpkmanov.framed.ui.components.FramedButton
import com.rpkmanov.framed.ui.components.FramedButtonKind
import com.rpkmanov.framed.ui.components.FramedSlider
import com.rpkmanov.framed.ui.components.FramedSwitch
import com.rpkmanov.framed.ui.components.FramedTabs
import com.rpkmanov.framed.ui.components.LoadingView
import com.rpkmanov.framed.ui.components.SectionLabel
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.Ink
import com.rpkmanov.framed.ui.theme.Line
import com.rpkmanov.framed.ui.theme.MonoFont
import com.rpkmanov.framed.ui.theme.Muted
import com.rpkmanov.framed.ui.theme.Paper
import com.rpkmanov.framed.ui.theme.PaperFrame
import com.rpkmanov.framed.ui.theme.Surface
import com.rpkmanov.framed.ui.theme.SurfaceHigh
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private enum class EditorTab(val label: String) {
    LOOKS("Looks"),
    LIGHT("Light"),
    COLOR("Color"),
    FILM("Film"),
    FRAME("Frame"),
}

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showOriginal by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    var pendingLegacyExport by remember { mutableStateOf(false) }
    val dirty = state.dirty
    val busy = state.saving || state.exporting
    val needsLegacyWritePermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && pendingLegacyExport) {
            viewModel.export()
        } else if (!granted && pendingLegacyExport) {
            Toast.makeText(
                context,
                "Storage permission is needed to save to Photos",
                Toast.LENGTH_SHORT,
            ).show()
        }
        pendingLegacyExport = false
    }
    val requestExport: () -> Unit = {
        if (
            needsLegacyWritePermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingLegacyExport = true
            writePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            viewModel.export()
        }
    }
    val requestBack: () -> Unit = {
        if (dirty && !busy) showDiscard = true else onBack()
    }

    BackHandler(enabled = dirty && !busy) {
        showDiscard = true
    }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.consumeMessage()
        }
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "Discard changes?",
            message = "Your capture is safe in the library, but these edits haven't been saved yet.",
            confirmLabel = "Discard",
            onConfirm = {
                showDiscard = false
                onBack()
            },
            onDismiss = { showDiscard = false },
            dismissLabel = "Keep editing",
            destructive = true,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        BackHeader(
            title = if (state.item != null) "Develop" else "Photo",
            onBack = requestBack,
            actions = {
                if (state.item != null) {
                    Surface(
                        onClick = { showOriginal = !showOriginal },
                        shape = CircleShape,
                        color = if (showOriginal) Amber else SurfaceHigh,
                        border = if (showOriginal) null else BorderStroke(1.dp, Line),
                    ) {
                        Text(
                            text = if (showOriginal) "ORIGINAL" else "COMPARE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showOriginal) Ink else Muted,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        )
                    }
                }
            },
        )

        when {
            state.loading -> {
                LoadingView(
                    label = "Opening darkroom",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }

            state.missing || state.item == null || state.bitmap == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "This photo isn't available.",
                        style = MaterialTheme.typography.titleLarge,
                        color = Paper,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "It may have been removed from your library.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    FramedButton(
                        text = "Back to library",
                        onClick = onBack,
                        kind = FramedButtonKind.SECONDARY,
                    )
                }
            }

            else -> {
                val item = state.item!!
                val bitmap = state.bitmap!!
                val tab = EditorTab.entries[tabIndex.coerceIn(0, EditorTab.entries.lastIndex)]

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    FilmPreview(
                        bitmap = bitmap,
                        item = item,
                        showOriginal = showOriginal,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Surface(
                    color = Surface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    border = BorderStroke(1.dp, Line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        FramedTabs(
                            tabs = EditorTab.entries.map { it.label },
                            selectedIndex = tabIndex,
                            onSelect = {
                                tabIndex = it
                                showOriginal = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(208.dp),
                        ) {
                            when (tab) {
                                EditorTab.LOOKS -> LooksTab(
                                    selectedId = item.lookId,
                                    onSelect = { look ->
                                        showOriginal = false
                                        viewModel.selectLook(look.id)
                                    },
                                )

                                EditorTab.LIGHT -> SlidersTab(
                                    sliders = listOf(
                                        SliderSpec(
                                            label = "Exposure",
                                            value = item.adjustments.exposure,
                                            range = -1f..1f,
                                            text = signed(item.adjustments.exposure),
                                            onReset = if (abs(item.adjustments.exposure) > 0.005f) {
                                                { viewModel.updateAdjustments { it.copy(exposure = 0f) } }
                                            } else null,
                                            onChange = { value -> viewModel.updateAdjustments { it.copy(exposure = value) } },
                                        ),
                                        SliderSpec(
                                            label = "Contrast",
                                            value = item.adjustments.contrast,
                                            range = -1f..1f,
                                            text = signed(item.adjustments.contrast),
                                            onReset = if (abs(item.adjustments.contrast) > 0.005f) {
                                                { viewModel.updateAdjustments { it.copy(contrast = 0f) } }
                                            } else null,
                                            onChange = { value -> viewModel.updateAdjustments { it.copy(contrast = value) } },
                                        ),
                                        SliderSpec(
                                            label = "Fade",
                                            value = item.adjustments.fade,
                                            range = 0f..1f,
                                            text = percent(item.adjustments.fade),
                                            onReset = if (item.adjustments.fade > 0.005f) {
                                                { viewModel.updateAdjustments { it.copy(fade = 0f) } }
                                            } else null,
                                            onChange = { value -> viewModel.updateAdjustments { it.copy(fade = value) } },
                                        ),
                                    ),
                                )

                                EditorTab.COLOR -> SlidersTab(
                                    sliders = listOf(
                                        SliderSpec(
                                            label = "Temperature",
                                            value = item.adjustments.temperature,
                                            range = -1f..1f,
                                            text = signed(item.adjustments.temperature),
                                            onReset = if (abs(item.adjustments.temperature) > 0.005f) {
                                                { viewModel.updateAdjustments { it.copy(temperature = 0f) } }
                                            } else null,
                                            onChange = { value -> viewModel.updateAdjustments { it.copy(temperature = value) } },
                                        ),
                                        SliderSpec(
                                            label = "Tint",
                                            value = item.adjustments.tint,
                                            range = -1f..1f,
                                            text = signed(item.adjustments.tint),
                                            onReset = if (abs(item.adjustments.tint) > 0.005f) {
                                                { viewModel.updateAdjustments { it.copy(tint = 0f) } }
                                            } else null,
                                            onChange = { value -> viewModel.updateAdjustments { it.copy(tint = value) } },
                                        ),
                                        SliderSpec(
                                            label = "Saturation",
                                            value = item.adjustments.saturation,
                                            range = -1f..1f,
                                            text = signed(item.adjustments.saturation),
                                            onReset = if (abs(item.adjustments.saturation) > 0.005f) {
                                                { viewModel.updateAdjustments { it.copy(saturation = 0f) } }
                                            } else null,
                                            onChange = { value -> viewModel.updateAdjustments { it.copy(saturation = value) } },
                                        ),
                                    ),
                                )

                                EditorTab.FILM -> SlidersTab(
                                    sliders = listOf(
                                        SliderSpec(
                                            label = "Grain",
                                            value = item.adjustments.grain,
                                            range = 0f..1f,
                                            text = percent(item.adjustments.grain),
                                            onReset = if (item.adjustments.grain > 0.005f) {
                                                { viewModel.updateAdjustments { it.copy(grain = 0f) } }
                                            } else null,
                                            onChange = { value -> viewModel.updateAdjustments { it.copy(grain = value) } },
                                        ),
                                        SliderSpec(
                                            label = "Halation",
                                            value = item.adjustments.halation,
                                            range = 0f..1f,
                                            text = percent(item.adjustments.halation),
                                            onReset = if (item.adjustments.halation > 0.005f) {
                                                { viewModel.updateAdjustments { it.copy(halation = 0f) } }
                                            } else null,
                                            onChange = { value -> viewModel.updateAdjustments { it.copy(halation = value) } },
                                        ),
                                        SliderSpec(
                                            label = "Vignette",
                                            value = item.adjustments.vignette,
                                            range = 0f..1f,
                                            text = percent(item.adjustments.vignette),
                                            onReset = if (item.adjustments.vignette > 0.005f) {
                                                { viewModel.updateAdjustments { it.copy(vignette = 0f) } }
                                            } else null,
                                            onChange = { value -> viewModel.updateAdjustments { it.copy(vignette = value) } },
                                        ),
                                    ),
                                )

                                EditorTab.FRAME -> FrameTab(
                                    item = item,
                                    onFrame = { frame ->
                                        viewModel.setFrame(frame)
                                    },
                                    onToggleDate = { viewModel.toggleDateStamp() },
                                    onResetAdjustments = { viewModel.resetAdjustments() },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 4.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FramedButton(
                                text = when {
                                    state.saving -> "Saving…"
                                    else -> "Save"
                                },
                                onClick = { viewModel.save() },
                                enabled = dirty && !busy,
                                kind = FramedButtonKind.SECONDARY,
                                icon = Icons.Rounded.Check,
                                modifier = Modifier.weight(1f),
                                height = 48.dp,
                            )
                            FramedButton(
                                text = if (state.exporting) "Exporting…" else "Export",
                                onClick = requestExport,
                                enabled = !busy,
                                kind = FramedButtonKind.PRIMARY,
                                icon = Icons.Rounded.Download,
                                modifier = Modifier.weight(1f),
                                height = 48.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class SliderSpec(
    val label: String,
    val value: Float,
    val range: ClosedFloatingPointRange<Float>,
    val text: String,
    val onReset: (() -> Unit)?,
    val onChange: (Float) -> Unit,
)

@Composable
private fun SlidersTab(sliders: List<SliderSpec>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        sliders.forEach { spec ->
            FramedSlider(
                label = spec.label,
                value = spec.value,
                range = spec.range,
                onChange = spec.onChange,
                valueText = spec.text,
                onReset = spec.onReset,
            )
        }
    }
}

@Composable
private fun LooksTab(
    selectedId: String,
    onSelect: (FilmLook) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(FilmLooks.all, key = { it.id }) { look ->
            val selected = look.id == selectedId
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(88.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) SurfaceHigh else Surface)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) Amber else Line,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable { onSelect(look) }
                    .padding(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(
                                look.swatch.map { Color(it) },
                            ),
                        ),
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(Amber),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Ink,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = look.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) Paper else Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = look.tagline,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                    color = Muted.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun FrameTab(
    item: LibraryItem,
    onFrame: (FrameStyle) -> Unit,
    onToggleDate: () -> Unit,
    onResetAdjustments: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            FrameStyle.entries.forEach { frame ->
                FrameChoice(
                    style = frame,
                    selected = item.frameStyle == frame,
                    onClick = { onFrame(frame) },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceHigh)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Date stamp",
                    style = MaterialTheme.typography.titleSmall,
                    color = Paper,
                )
                Text(
                    text = "Camera-style amber date in the corner",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
            FramedSwitch(checked = item.dateStamp, onCheckedChange = { onToggleDate() })
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Reset adjustments to ${FilmLooks.byId(item.lookId).name}",
            style = MaterialTheme.typography.labelMedium,
            color = Amber,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onResetAdjustments)
                .padding(vertical = 6.dp),
        )
    }
}

@Composable
private fun FrameChoice(
    style: FrameStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) SurfaceHigh else Surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Amber else Line,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(6.dp),
    ) {
        val background = when (style) {
            FrameStyle.NONE -> Color.Transparent
            FrameStyle.WHITE -> Color(0xFFF8F5EF)
            FrameStyle.BLACK -> Color(0xFF070809)
            FrameStyle.PAPER -> PaperFrame
            FrameStyle.SPECS -> Color(0xFF111317)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(background)
                .then(
                    if (style == FrameStyle.NONE) {
                        Modifier.border(1.dp, Line, RoundedCornerShape(8.dp))
                    } else {
                        Modifier
                    },
                )
                .padding(if (style == FrameStyle.NONE) 0.dp else 5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (style == FrameStyle.NONE) {
                            Brush.linearGradient(
                                listOf(Color(0xFF6D7D8A), Color(0xFFD9A06B), Color(0xFF473C39)),
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(Color(0xFF5D7080), Color(0xFFD7A170)),
                            )
                        },
                    ),
            )
            if (style == FrameStyle.SPECS) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(9.dp)
                        .background(Color(0xFF111317)),
                )
            }
            if (style == FrameStyle.PAPER) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(7.dp)
                        .background(PaperFrame),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = style.label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = if (selected) Paper else Muted,
            maxLines = 1,
        )
    }
}

@Composable
private fun FilmPreview(
    bitmap: Bitmap,
    item: LibraryItem,
    showOriginal: Boolean,
    modifier: Modifier = Modifier,
) {
    val shown = if (showOriginal) {
        item.copy(
            adjustments = PhotoAdjustments.DEFAULT,
            frameStyle = FrameStyle.NONE,
            dateStamp = false,
        )
    } else {
        item
    }
    val frame = shown.frameStyle
    val margin: Dp = when (frame) {
        FrameStyle.NONE -> 0.dp
        FrameStyle.WHITE, FrameStyle.BLACK -> 8.dp
        FrameStyle.PAPER -> 9.dp
        FrameStyle.SPECS -> 8.dp
    }
    val captionHeight: Dp = when (frame) {
        FrameStyle.PAPER -> 28.dp
        FrameStyle.SPECS -> 36.dp
        else -> 0.dp
    }
    val grain = remember { createGrainImage() }
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val ratio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
    val frameColor = when (frame) {
        FrameStyle.NONE -> Color.Transparent
        FrameStyle.WHITE -> Color(0xFFF8F5EF)
        FrameStyle.BLACK -> Color(0xFF070809)
        FrameStyle.PAPER -> PaperFrame
        FrameStyle.SPECS -> Color(0xFF111317)
    }
    val dateText = remember(shown.metadata.capturedAt) {
        SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date(shown.metadata.capturedAt))
    }
    val formattedDate = remember(shown.metadata.capturedAt) {
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(shown.metadata.capturedAt)).uppercase(Locale.US)
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val availableW = (maxWidth - margin * 2).coerceAtLeast(40.dp)
        val availableH = (maxHeight - margin * 2 - captionHeight).coerceAtLeast(40.dp)
        val imgW = if (availableH * ratio < availableW) availableH * ratio else availableW
        val imgH = imgW / ratio
        val outerShape = RoundedCornerShape(if (frame == FrameStyle.NONE) 18.dp else 7.dp)

        Box(
            modifier = Modifier
                .width(imgW + margin * 2)
                .height(imgH + margin * 2 + captionHeight)
                .clip(outerShape)
                .background(frameColor)
                .then(
                    if (frame == FrameStyle.WHITE || frame == FrameStyle.PAPER) {
                        Modifier.border(1.dp, Color.Black.copy(alpha = 0.12f), outerShape)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .padding(margin)
                    .width(imgW),
            ) {
                Box(
                    modifier = Modifier
                        .width(imgW)
                        .height(imgH)
                        .clip(RoundedCornerShape(if (frame == FrameStyle.NONE) 16.dp else 3.dp))
                        .background(Color.Black),
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "Photo preview",
                        contentScale = ContentScale.Crop,
                        colorFilter = if (showOriginal) {
                            null
                        } else {
                            ColorFilter.colorMatrix(
                                ColorMatrix(ImageMath.buildColorMatrix(shown.adjustments)),
                            )
                        },
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (!showOriginal) {
                        val adjustments = shown.adjustments
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            if (adjustments.halation > 0.01f) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFFF8E48).copy(alpha = adjustments.halation * 0.42f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(w * 0.82f, h * 0.16f),
                                        radius = max(w, h) * 0.88f,
                                    ),
                                    blendMode = BlendMode.Screen,
                                )
                            }
                            if (adjustments.vignette > 0.01f) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = adjustments.vignette * 0.72f),
                                        ),
                                        center = Offset(w / 2f, h / 2f),
                                        radius = max(w, h) * 0.72f,
                                    ),
                                )
                            }
                            if (adjustments.grain > 0.01f) {
                                drawRect(
                                    brush = ShaderBrush(
                                        ImageShader(grain, TileMode.Repeated, TileMode.Repeated),
                                    ),
                                    alpha = adjustments.grain * 0.55f,
                                    blendMode = BlendMode.Overlay,
                                )
                            }
                        }
                        if (shown.dateStamp) {
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.65f),
                                        offset = Offset(1f, 1f),
                                        blurRadius = 2f,
                                    ),
                                ),
                                color = Color(0xFFFF9E45),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clip(CircleShape)
                                .background(Ink.copy(alpha = 0.72f))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "ORIGINAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = Paper,
                            )
                        }
                    }
                }

                if (frame == FrameStyle.PAPER) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(captionHeight - 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "FRAMED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFont,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color(0xFF3A342E),
                        )
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFont,
                                fontSize = 7.sp,
                            ),
                            color = Color(0xFF776D60),
                        )
                    }
                } else if (frame == FrameStyle.SPECS) {
                    Spacer(Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(captionHeight - 4.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "${shown.metadata.lensLabel.uppercase(Locale.US)}  ·  ${shown.metadata.zoomLabel}  ·  EV ${
                                String.format(Locale.US, "%+.1f", shown.metadata.exposureEv)
                            }",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFont,
                                fontSize = 7.sp,
                            ),
                            color = Color(0xFFE9E2D4),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "FRAMED  /  $formattedDate",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFont,
                                fontSize = 7.sp,
                            ),
                            color = Amber,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun createGrainImage(): ImageBitmap {
    val size = 128
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    val random = Random(42L)
    for (i in pixels.indices) {
        val value = 90 + random.nextInt(76)
        pixels[i] = android.graphics.Color.argb(random.nextInt(150), value, value, value)
    }
    bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
    return bitmap.asImageBitmap()
}

private fun signed(value: Float): String = String.format(Locale.US, "%+.2f", value)
private fun percent(value: Float): String = "${(value * 100f).roundToInt()}%"
