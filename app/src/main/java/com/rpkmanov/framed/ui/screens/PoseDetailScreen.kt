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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpkmanov.framed.data.LearnContent
import com.rpkmanov.framed.ui.art.PoseArt
import com.rpkmanov.framed.ui.components.BackHeader
import com.rpkmanov.framed.ui.components.FramedButton
import com.rpkmanov.framed.ui.components.FramedButtonKind
import com.rpkmanov.framed.ui.components.InfoPill
import com.rpkmanov.framed.ui.components.SectionLabel
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.Ink
import com.rpkmanov.framed.ui.theme.Line
import com.rpkmanov.framed.ui.theme.Muted
import com.rpkmanov.framed.ui.theme.Paper
import com.rpkmanov.framed.ui.theme.Surface
import com.rpkmanov.framed.ui.theme.SurfaceHigh

@Composable
fun PoseDetailScreen(
    poseId: String,
    onBack: () -> Unit,
    onUsePose: (String) -> Unit,
) {
    val pose = LearnContent.pose(poseId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        BackHeader(
            title = "Pose guide",
            onBack = onBack,
        )
        if (pose == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "This pose isn't available.",
                    style = MaterialTheme.typography.titleLarge,
                    color = Paper,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                FramedButton(
                    text = "Back to poses",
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
                        .aspectRatio(0.86f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2A303A), Color(0xFF171A20), Color(0xFF0F1115)),
                            ),
                        )
                        .border(1.dp, Line, RoundedCornerShape(26.dp)),
                ) {
                    PoseArt(
                        shape = pose.shape,
                        color = Paper.copy(alpha = 0.92f),
                        accent = Amber,
                        mirrored = pose.mirrored,
                        showStage = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                    )
                    InfoPill(
                        text = pose.category.label.uppercase(),
                        color = Amber,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                    )
                    InfoPill(
                        text = "OVERLAY READY",
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp),
                    )
                }
                Spacer(Modifier.height(20.dp))
                SectionLabel("${pose.category.label} pose", color = Amber)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = pose.name,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 36.sp),
                    color = Paper,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Amber),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = pose.cue,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Paper.copy(alpha = 0.94f),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Surface(
                    color = SurfaceHigh,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Amber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = Amber,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            SectionLabel("Make it work", color = Amber)
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = pose.tip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Paper,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Surface(
                    color = Surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SectionLabel("In the viewfinder", color = Muted)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "Load this pose over your camera preview so your subject can copy the silhouette. Framed mirrors the guide automatically when you switch to the front camera.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                FramedButton(
                    text = "Use this pose in camera",
                    onClick = { onUsePose(pose.id) },
                    icon = Icons.Rounded.CameraAlt,
                    modifier = Modifier.fillMaxWidth(),
                    height = 54.dp,
                )
                Spacer(Modifier.height(10.dp))
                FramedButton(
                    text = "Back to poses",
                    onClick = onBack,
                    kind = FramedButtonKind.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}
