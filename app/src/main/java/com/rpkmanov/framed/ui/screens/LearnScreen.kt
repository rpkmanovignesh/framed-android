package com.rpkmanov.framed.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.rpkmanov.framed.data.CompositionLesson
import com.rpkmanov.framed.data.LearnContent
import com.rpkmanov.framed.data.Pose
import com.rpkmanov.framed.data.PoseCategory
import com.rpkmanov.framed.ui.AppViewModel
import com.rpkmanov.framed.ui.art.LessonArt
import com.rpkmanov.framed.ui.art.PoseArt
import com.rpkmanov.framed.ui.components.ChipPill
import com.rpkmanov.framed.ui.components.FramedTabs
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
fun LearnScreen(
    appVm: AppViewModel,
    onOpenLesson: (String) -> Unit,
    onOpenPose: (String) -> Unit,
) {
    val settings by appVm.settings.collectAsStateWithLifecycle()
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var categoryIndex by rememberSaveable { mutableIntStateOf(0) }

    val categories = PoseCategory.entries
    val selectedCategory = categories.getOrNull(categoryIndex - 1)
    val poses = if (selectedCategory == null) {
        LearnContent.poses
    } else {
        LearnContent.poses.filter { it.category == selectedCategory }
    }
    val practicedCount = LearnContent.lessons.count { it.id in settings.practicedLessons }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        ScreenHeader(
            title = "Guides",
            subtitle = "See, pose, shoot",
        )
        FramedTabs(
            tabs = listOf("Composition", "Poses"),
            selectedIndex = tabIndex,
            onSelect = { tabIndex = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(12.dp))

        if (tabIndex == 0) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "progress") {
                    LessonProgressCard(
                        practiced = practicedCount,
                        total = LearnContent.lessons.size,
                    )
                }
                itemsIndexed(
                    items = LearnContent.lessons,
                    key = { _, lesson -> lesson.id },
                ) { index, lesson ->
                    LessonCard(
                        index = index,
                        lesson = lesson,
                        practiced = lesson.id in settings.practicedLessons,
                        onClick = { onOpenLesson(lesson.id) },
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "all") {
                        ChipPill(
                            text = "All ${LearnContent.poses.size}",
                            selected = categoryIndex == 0,
                            onClick = { categoryIndex = 0 },
                        )
                    }
                    items(categories.size, key = { it }) { index ->
                        val category = categories[index]
                        val count = LearnContent.poses.count { it.category == category }
                        ChipPill(
                            text = "${category.label} $count",
                            selected = categoryIndex == index + 1,
                            onClick = { categoryIndex = index + 1 },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = 24.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(poses, key = { it.id }) { pose ->
                        PoseCard(
                            pose = pose,
                            onClick = { onOpenPose(pose.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonProgressCard(
    practiced: Int,
    total: Int,
) {
    val fraction = if (total == 0) 0f else practiced.toFloat() / total
    Surface(
        color = Surface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionLabel("Composition path", color = Amber)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (practiced == 0) "Start with the rule of thirds" else "$practiced of $total lessons practiced",
                        style = MaterialTheme.typography.titleMedium,
                        color = Paper,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (practiced > 0) Teal.copy(alpha = 0.16f) else SurfaceHigh)
                        .border(1.dp, if (practiced > 0) Teal.copy(alpha = 0.45f) else Line, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$practiced/$total",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (practiced > 0) Teal else Muted,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(SurfaceHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Amber),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Each lesson has a frame diagram, a field drill and a three-point check.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
    }
}

@Composable
private fun LessonCard(
    index: Int,
    lesson: CompositionLesson,
    practiced: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        onClick = onClick,
        color = Surface,
        shape = shape,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (practiced) Teal.copy(alpha = 0.32f) else Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 104.dp, height = 88.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceHigh),
            ) {
                LessonArt(
                    diagram = lesson.diagram,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${(index + 1).toString().padStart(2, '0')} · ${lesson.kicker.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (practiced) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Practiced",
                            tint = Teal,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    color = Paper,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = lesson.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PoseCard(
    pose: Pose,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Surface)
            .border(1.dp, Line, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.02f)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF262B33), Color(0xFF15181D)),
                    ),
                ),
        ) {
            PoseArt(
                shape = pose.shape,
                color = Paper.copy(alpha = 0.88f),
                accent = Amber,
                mirrored = pose.mirrored,
                showStage = true,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(themePosePadding()),
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = pose.category.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Amber,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = pose.name,
            style = MaterialTheme.typography.titleSmall,
            color = Paper,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = pose.cue,
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun themePosePadding() = 6.dp
