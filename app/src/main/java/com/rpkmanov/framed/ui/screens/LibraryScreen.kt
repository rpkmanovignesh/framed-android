package com.rpkmanov.framed.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rpkmanov.framed.data.FilmLooks
import com.rpkmanov.framed.data.FrameStyle
import com.rpkmanov.framed.data.LibraryItem
import com.rpkmanov.framed.ui.AppViewModel
import com.rpkmanov.framed.ui.components.ChipPill
import com.rpkmanov.framed.ui.components.ConfirmDialog
import com.rpkmanov.framed.ui.components.FileThumbnail
import com.rpkmanov.framed.ui.components.FramedButton
import com.rpkmanov.framed.ui.components.FramedButtonKind
import com.rpkmanov.framed.ui.components.FramedMark
import com.rpkmanov.framed.ui.components.IconRoundButton
import com.rpkmanov.framed.ui.components.InfoPill
import com.rpkmanov.framed.ui.components.LoadingView
import com.rpkmanov.framed.ui.components.ScreenHeader
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.Ink
import com.rpkmanov.framed.ui.theme.Line
import com.rpkmanov.framed.ui.theme.Muted
import com.rpkmanov.framed.ui.theme.Paper
import com.rpkmanov.framed.ui.theme.Surface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    appVm: AppViewModel,
    onOpenEditor: (String) -> Unit,
    onOpenCamera: () -> Unit,
) {
    val library by appVm.library.collectAsStateWithLifecycle()
    val loaded by appVm.libraryLoaded.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var filterIndex by rememberSaveable { mutableIntStateOf(0) }
    var deleteTarget by remember { mutableStateOf<LibraryItem?>(null) }
    var importing by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            importing = true
            appVm.importPhoto(uri) { result ->
                importing = false
                result.onSuccess { onOpenEditor(it.id) }
                    .onFailure {
                        Toast.makeText(
                            context,
                            it.message ?: "Could not import that photo",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
            }
        }
    }
    val launchImport: () -> Unit = {
        if (!importing) {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = "Delete this photo?",
            message = "This removes the photo and its saved edits from your library. This can't be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                appVm.deleteItem(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
            dismissLabel = "Keep",
            destructive = true,
        )
    }

    val favorites = library.count { it.favorite }
    val shown = if (filterIndex == 1) library.filter { it.favorite } else library

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        ScreenHeader(
            title = "Library",
            subtitle = "Local darkroom",
            actions = {
                IconRoundButton(
                    icon = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = "Import a photo",
                    onClick = launchImport,
                    enabled = !importing,
                    background = Surface,
                    borderColor = Line,
                )
            },
        )

        when {
            !loaded -> {
                LoadingView(
                    label = "Opening your library",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }

            library.isEmpty() -> {
                EmptyLibrary(
                    icon = true,
                    title = "No frames yet.",
                    body = "Capture a moment with the camera, or bring in a photo that's already on your device. Every edit stays saved here on this phone.",
                    primaryLabel = "Open camera",
                    onPrimary = onOpenCamera,
                    secondaryLabel = if (importing) "Importing…" else "Import a photo",
                    onSecondary = launchImport,
                    secondaryEnabled = !importing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }

            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChipPill(
                        text = "All ${library.size}",
                        selected = filterIndex == 0,
                        onClick = { filterIndex = 0 },
                    )
                    ChipPill(
                        text = "Favorites $favorites",
                        selected = filterIndex == 1,
                        onClick = { filterIndex = 1 },
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "ON THIS DEVICE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                    )
                }
                Spacer(Modifier.height(12.dp))

                if (shown.isEmpty()) {
                    EmptyLibrary(
                        icon = false,
                        title = "No favorites yet.",
                        body = "Tap the heart on a frame to keep the ones you love close at hand.",
                        primaryLabel = "Show all frames",
                        onPrimary = { filterIndex = 0 },
                        secondaryLabel = null,
                        onSecondary = {},
                        secondaryEnabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 2.dp,
                            bottom = 24.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(shown, key = { it.id }) { item ->
                            LibraryCard(
                                item = item,
                                thumbFile = appVm.thumbFile(item.id),
                                onOpen = { onOpenEditor(item.id) },
                                onFavorite = { appVm.toggleFavorite(item) },
                                onDelete = { deleteTarget = item },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibrary(
    icon: Boolean,
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String?,
    onSecondary: () -> Unit,
    secondaryEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Surface),
                contentAlignment = Alignment.Center,
            ) {
                FramedMark(modifier = Modifier.size(44.dp))
            }
            Spacer(Modifier.height(20.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Paper,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        FramedButton(
            text = primaryLabel,
            onClick = onPrimary,
            icon = if (icon) Icons.Rounded.CameraAlt else null,
            modifier = Modifier.fillMaxWidth(),
        )
        if (secondaryLabel != null) {
            Spacer(Modifier.height(10.dp))
            FramedButton(
                text = secondaryLabel,
                onClick = onSecondary,
                enabled = secondaryEnabled,
                kind = FramedButtonKind.SECONDARY,
                icon = Icons.Rounded.AddPhotoAlternate,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LibraryCard(
    item: LibraryItem,
    thumbFile: java.io.File,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val look = FilmLooks.byId(item.lookId)
    val shape = RoundedCornerShape(20.dp)
    val date = remember(item.metadata.capturedAt) {
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(item.metadata.capturedAt))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.76f)
            .clip(shape)
            .background(Surface)
            .border(1.dp, Line, shape)
            .clickable(onClick = onOpen),
    ) {
        FileThumbnail(
            file = thumbFile,
            loadKey = item.updatedAt,
            contentDescription = "${look.name} frame",
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Ink.copy(alpha = 0.35f),
                            0.32f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1f to Ink.copy(alpha = 0.88f),
                        ),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InfoPill(text = look.name)
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Ink.copy(alpha = 0.6f))
                    .clickable(onClick = onFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (item.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (item.favorite) "Remove from favorites" else "Add to favorites",
                    tint = if (item.favorite) Amber else Paper,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp),
        ) {
            if (item.frameStyle != FrameStyle.NONE) {
                Text(
                    text = "${item.frameStyle.label.uppercase(Locale.US)} FRAME",
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Paper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.dateStamp) {
                        Text(
                            text = "DATE STAMP",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Ink.copy(alpha = 0.62f))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete photo",
                        tint = Muted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
