package com.rpkmanov.framed.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rpkmanov.framed.data.LearnContent
import com.rpkmanov.framed.ui.AppViewModel
import com.rpkmanov.framed.ui.art.LessonArt
import com.rpkmanov.framed.ui.components.BackHeader
import com.rpkmanov.framed.ui.components.FramedButton
import com.rpkmanov.framed.ui.components.FramedButtonKind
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
fun LessonDetailScreen(
    appVm: AppViewModel,
    lessonId: String,
    onBack: () -> Unit,
    onTryCamera: () -> Unit,
) {
    val settings by appVm.settings.collectAsStateWithLifecycle()
    val lesson = LearnContent.lesson(lessonId)
    val index = LearnContent.lessons.indexOfFirst { it.id == lessonId }
    val practiced = lesson != null && lesson.id in settings.practicedLessons

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        BackHeader(
            title = if (lesson != null) "Lesson ${index + 1}" else "Lesson",
            onBack = onBack,
        )
        if (lesson == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "This lesson isn't available.",
                    style = MaterialTheme.typography.titleLarge,
                    color = Paper,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                FramedButton(
                    text = "Back to guides",
                    onClick = onBack,
                    kind = FramedButtonKind.SECONDARY,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.48f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Surface)
                        .border(1.dp, Line, RoundedCornerShape(24.dp)),
                ) {
                    LessonArt(
                        diagram = lesson.diagram,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(lesson.kicker, color = Amber, modifier = Modifier.weight(1f))
                    if (practiced) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Teal.copy(alpha = 0.16f))
                                .border(1.dp, Teal.copy(alpha = 0.4f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Teal,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "PRACTICED",
                                style = MaterialTheme.typography.labelSmall,
                                color = Teal,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 38.sp, lineHeight = 38.sp),
                    color = Paper,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = lesson.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Paper.copy(alpha = 0.9f),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = lesson.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                )
                Spacer(Modifier.height(22.dp))

                Surface(
                    color = SurfaceHigh,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SectionLabel("Field drill", color = Amber)
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = lesson.drill,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Paper,
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                SectionLabel("Check your frame", color = Amber)
                Spacer(Modifier.height(10.dp))
                lesson.checks.forEachIndexed { checkIndex, check ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Surface)
                                .border(1.dp, Line, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${checkIndex + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Amber,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = check,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Paper.copy(alpha = 0.92f),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                FramedButton(
                    text = "Practice with the camera",
                    onClick = onTryCamera,
                    icon = Icons.Rounded.CameraAlt,
                    modifier = Modifier.fillMaxWidth(),
                    height = 54.dp,
                )
                Spacer(Modifier.height(10.dp))
                FramedButton(
                    text = if (practiced) "Mark as not practiced" else "Mark as practiced",
                    onClick = { appVm.setLessonPracticed(lesson.id, !practiced) },
                    kind = if (practiced) FramedButtonKind.SECONDARY else FramedButtonKind.GHOST,
                    icon = if (practiced) null else Icons.Rounded.Check,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}
