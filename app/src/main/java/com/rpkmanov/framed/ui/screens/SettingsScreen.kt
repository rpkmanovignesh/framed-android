package com.rpkmanov.framed.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rpkmanov.framed.BuildConfig
import com.rpkmanov.framed.data.CoachingMode
import com.rpkmanov.framed.data.ExportQuality
import com.rpkmanov.framed.data.FilmLooks
import com.rpkmanov.framed.data.GridStyle
import com.rpkmanov.framed.data.LearnContent
import com.rpkmanov.framed.ui.AppViewModel
import com.rpkmanov.framed.ui.components.ChipPill
import com.rpkmanov.framed.ui.components.ConfirmDialog
import com.rpkmanov.framed.ui.components.FramedButton
import com.rpkmanov.framed.ui.components.FramedButtonKind
import com.rpkmanov.framed.ui.components.FramedMark
import com.rpkmanov.framed.ui.components.FramedSwitch
import com.rpkmanov.framed.ui.components.ScreenHeader
import com.rpkmanov.framed.ui.components.SectionLabel
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.Ink
import com.rpkmanov.framed.ui.theme.Line
import com.rpkmanov.framed.ui.theme.Muted
import com.rpkmanov.framed.ui.theme.Paper
import com.rpkmanov.framed.ui.theme.Surface
import com.rpkmanov.framed.ui.theme.SurfaceHigh
import com.rpkmanov.framed.ui.theme.Teal

@Composable
fun SettingsScreen(
    appVm: AppViewModel,
    onReplayOnboarding: () -> Unit,
) {
    val settings by appVm.settings.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }

    if (confirmReset) {
        ConfirmDialog(
            title = "Reset lesson progress?",
            message = "This clears the practiced marks on all ${LearnContent.lessons.size} composition lessons. Your photos and camera settings stay as they are.",
            confirmLabel = "Reset",
            onConfirm = {
                appVm.resetPracticedLessons()
                confirmReset = false
            },
            onDismiss = { confirmReset = false },
            dismissLabel = "Keep progress",
            destructive = true,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        ScreenHeader(
            title = "Settings",
            subtitle = "Tune your darkroom",
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            SettingsSection(title = "Frame assist")
            Surface(
                color = Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Assist intensity",
                        style = MaterialTheme.typography.titleSmall,
                        color = Paper,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Always shows live tracking, suggestions and guidance. Minimal keeps the frame, score and key instruction. Off hides frame assist.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CoachingMode.entries.forEach { mode ->
                            ChipPill(
                                text = when (mode) {
                                    CoachingMode.FULL -> "Always"
                                    CoachingMode.MINIMAL -> "Minimal"
                                    CoachingMode.OFF -> "Off"
                                },
                                selected = settings.coaching == mode,
                                onClick = { appVm.setCoaching(mode) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Line),
                    )
                    SettingToggle(
                        title = "Spirit level",
                        subtitle = "Show a tilt line so horizons stay straight.",
                        checked = settings.showLevel,
                        onChange = appVm::setShowLevel,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            SettingsSection(title = "Viewfinder")
            Surface(
                color = Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Grid overlay",
                        style = MaterialTheme.typography.titleSmall,
                        color = Paper,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Guides that stay on while you compose.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GridStyle.entries.forEach { style ->
                            ChipPill(
                                text = style.label,
                                selected = settings.defaultGrid == style,
                                onClick = { appVm.setDefaultGrid(style) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Line),
                    )
                    SettingToggle(
                        title = "Haptic feedback",
                        subtitle = "A subtle tap on the shutter and controls.",
                        checked = settings.haptics,
                        onChange = appVm::setHaptics,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            SettingsSection(title = "Film & export")
            Text(
                text = "Starter look for new captures and imports.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(FilmLooks.all, key = { it.id }) { look ->
                    val selected = settings.defaultLookId == look.id
                    Column(
                        modifier = Modifier
                            .width(88.dp)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) SurfaceHigh else Surface)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Amber else Line,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { appVm.setDefaultLook(look.id) }
                            .padding(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(look.swatch.map { Color(it) })),
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(Amber),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Ink,
                                        modifier = Modifier.size(10.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = look.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Paper else Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                color = Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Export size",
                        style = MaterialTheme.typography.titleSmall,
                        color = Paper,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Long edge of the photo saved to Photos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportQuality.entries.forEach { quality ->
                            ChipPill(
                                text = quality.label,
                                selected = settings.exportQuality == quality,
                                onClick = { appVm.setExportQuality(quality) },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            SettingsSection(title = "Guides progress")
            Surface(
                color = Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    val practiced = settings.practicedLessons.count { id ->
                        LearnContent.lessons.any { it.id == id }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$practiced of ${LearnContent.lessons.size} lessons practiced",
                                style = MaterialTheme.typography.titleSmall,
                                color = Paper,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (practiced == 0) {
                                    "Open Guides to start the composition path."
                                } else {
                                    "Keep going — practice is how the eye learns."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted,
                            )
                        }
                        if (practiced > 0) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Teal),
                            )
                        }
                    }
                    if (practiced > 0) {
                        Spacer(Modifier.height(10.dp))
                        FramedButton(
                            text = "Reset practiced lessons",
                            onClick = { confirmReset = true },
                            kind = FramedButtonKind.SECONDARY,
                            modifier = Modifier.fillMaxWidth(),
                            height = 42.dp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            SettingsSection(title = "About Framed")
            Surface(
                color = Surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FramedMark(modifier = Modifier.size(42.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Framed",
                                style = MaterialTheme.typography.titleLarge,
                                color = Paper,
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Amber,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Teal.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Teal,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "A frame assist camera, pose guide and film darkroom for people who want to make stronger photographs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Paper.copy(alpha = 0.9f),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Your photos, edits and lesson progress stay on this device. There is no account, no cloud sync and no tracking. Exports are written to Pictures/Framed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            FramedButton(
                text = "Replay introduction",
                onClick = onReplayOnboarding,
                kind = FramedButtonKind.GHOST,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SettingsSection(title: String) {
    SectionLabel(
        text = title,
        color = Amber,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Paper,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
        Spacer(Modifier.width(12.dp))
        FramedSwitch(checked = checked, onCheckedChange = onChange)
    }
}
