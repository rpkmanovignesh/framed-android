package com.rpkmanov.framed.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.rpkmanov.framed.ui.theme.Muted
import com.rpkmanov.framed.ui.theme.SurfaceHigh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun FileThumbnail(
    file: File?,
    loadKey: Any?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    placeholderIcon: ImageVector = Icons.Rounded.PhotoLibrary,
) {
    var bitmap by remember(file?.absolutePath, loadKey) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(file?.absolutePath, loadKey) {
        bitmap = withContext(Dispatchers.IO) {
            val target = file
            if (target != null && target.exists()) {
                try {
                    BitmapFactory.decodeFile(target.absolutePath)?.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }
        }
    }
    Box(
        modifier = modifier.background(SurfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = placeholderIcon,
                contentDescription = contentDescription,
                tint = Muted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
