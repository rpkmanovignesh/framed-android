package com.rpkmanov.framed.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rpkmanov.framed.data.LessonDiagram
import com.rpkmanov.framed.data.PoseShape
import com.rpkmanov.framed.ui.art.LessonArt
import com.rpkmanov.framed.ui.art.PoseArt
import com.rpkmanov.framed.ui.components.FramedButton
import com.rpkmanov.framed.ui.components.FramedMark
import com.rpkmanov.framed.ui.components.SectionLabel
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.Ink
import com.rpkmanov.framed.ui.theme.Line
import com.rpkmanov.framed.ui.theme.Muted
import com.rpkmanov.framed.ui.theme.Paper
import com.rpkmanov.framed.ui.theme.Surface
import com.rpkmanov.framed.ui.theme.SurfaceHigh
import kotlinx.coroutines.launch

private enum class OnboardArt { COACH, POSES, LOOKS }

private data class OnboardPage(
    val eyebrow: String,
    val title: String,
    val body: String,
    val art: OnboardArt,
)

private val pages = listOf(
    OnboardPage(
        eyebrow = "01 · Frame assist",
        title = "Find the\nframe.",
        body = "Scan for a suggested frame, draw your own or adjust it. Live tracking guides your move, zoom and level, flags exposure, and glows when the shot locks in.",
        art = OnboardArt.COACH,
    ),
    OnboardPage(
        eyebrow = "02 · Pose guides",
        title = "Direct\nthe shot.",
        body = "Choose from a library of relaxed portrait, street and selfie poses. Ghost the pose over your viewfinder so your subject always knows what to do.",
        art = OnboardArt.POSES,
    ),
    OnboardPage(
        eyebrow = "03 · Film darkroom",
        title = "Develop\nyour look.",
        body = "Shape light, color and grain with film-inspired looks. Finish with a paper, white or spec sheet frame, then save a re-editable edit to your library.",
        art = OnboardArt.LOOKS,
    ),
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FramedMark(modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "FRAMED",
                    style = MaterialTheme.typography.titleLarge,
                    color = Paper,
                )
                Text(
                    text = "SHOOT BETTER",
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "SKIP",
                style = MaterialTheme.typography.labelLarge,
                color = Muted,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDone)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { index ->
            val page = pages[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Surface)
                        .border(1.dp, Line, RoundedCornerShape(26.dp)),
                ) {
                    OnboardingArt(
                        kind = page.art,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                    )
                }
                Spacer(Modifier.height(24.dp))
                SectionLabel(page.eyebrow, color = Amber)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 44.sp,
                        lineHeight = 42.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Paper,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = page.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Muted,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pages.indices.forEach { index ->
                        val selected = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(if (selected) 26.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (selected) Amber else Line),
                        )
                    }
                }
                Text(
                    text = "${pagerState.currentPage + 1} / ${pages.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Muted,
                )
            }
            Spacer(Modifier.height(12.dp))
            FramedButton(
                text = if (pagerState.currentPage == pages.lastIndex) "Start shooting" else "Next",
                onClick = {
                    if (pagerState.currentPage == pages.lastIndex) {
                        onDone()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                height = 56.dp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "No account. No cloud. Your photos stay on this device.",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun OnboardingArt(kind: OnboardArt, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceHigh),
    ) {
        when (kind) {
            OnboardArt.COACH -> {
                LessonArt(
                    diagram = LessonDiagram.THIRDS,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)),
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = size.minDimension * 0.06f
                    val arm = size.minDimension * 0.12f
                    val sw = size.minDimension * 0.012f
                    val c = Color.White.copy(alpha = 0.9f)
                    fun bracket(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
                        drawLine(c, Offset(x1, y1), Offset(x2, y2), sw, StrokeCap.Round)
                        drawLine(c, Offset(x2, y2), Offset(x3, y3), sw, StrokeCap.Round)
                    }
                    bracket(pad, pad + arm, pad, pad, pad + arm, pad)
                    bracket(size.width - pad - arm, pad, size.width - pad, pad, size.width - pad, pad + arm)
                    bracket(size.width - pad, size.height - pad - arm, size.width - pad, size.height - pad, size.width - pad - arm, size.height - pad)
                    bracket(pad + arm, size.height - pad, pad, size.height - pad, pad, size.height - pad - arm)
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(18.dp)
                        .clip(CircleShape)
                        .background(Ink.copy(alpha = 0.72f))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Amber))
                    Spacer(Modifier.width(7.dp))
                    Text("COMPOSITION LOCKED", style = MaterialTheme.typography.labelSmall, color = Paper)
                }
                Text(
                    text = "MOVE LEFT · TILT UP",
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(18.dp)
                        .clip(CircleShape)
                        .background(Ink.copy(alpha = 0.78f))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }

            OnboardArt.POSES -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(Color(0xFF25303C), Color(0xFF13161B), Color(0xFF0C0E11)),
                        ),
                    )
                    drawCircle(
                        color = Amber.copy(alpha = 0.08f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(size.width * 0.5f, size.height * 0.44f),
                    )
                }
                PoseArt(
                    shape = PoseShape.HAND_IN_HAIR,
                    color = Paper.copy(alpha = 0.92f),
                    accent = Amber,
                    showStage = false,
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(18.dp)
                        .clip(CircleShape)
                        .background(Ink.copy(alpha = 0.72f))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text("POSE OVERLAY · 92%", style = MaterialTheme.typography.labelSmall, color = Paper)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Amber)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text("HANDS IN HAIR", style = MaterialTheme.typography.labelMedium, color = Ink)
                }
            }

            OnboardArt.LOOKS -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionLabel("Film looks", color = Amber)
                    LookSample(
                        name = "Warm 400",
                        caption = "Soft daylight film",
                        colors = listOf(Color(0xFFF2C078), Color(0xFFE8A06A), Color(0xFF7A4B3A)),
                        modifier = Modifier.weight(1f),
                    )
                    LookSample(
                        name = "Coast",
                        caption = "Cool air, clean tones",
                        colors = listOf(Color(0xFF9CC7D9), Color(0xFFDBE7E8), Color(0xFF4D6B78)),
                        modifier = Modifier.weight(1f),
                    )
                    LookSample(
                        name = "Silver Mono",
                        caption = "Graphic black & white",
                        colors = listOf(Color(0xFFE5E5E5), Color(0xFF8A8A8A), Color(0xFF202020)),
                        modifier = Modifier.weight(0.8f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LookSample(
    name: String,
    caption: String,
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Ink.copy(alpha = 0.62f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(84.dp)
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(colors)),
        )
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.Center) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = Paper)
            Spacer(Modifier.height(2.dp))
            Text(caption, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}
