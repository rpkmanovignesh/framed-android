package com.rpkmanov.framed.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.rpkmanov.framed.data.PoseShape
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.Ink
import com.rpkmanov.framed.ui.theme.Paper
import kotlin.math.abs
import kotlin.math.min

@Composable
fun PoseArt(
    shape: PoseShape,
    modifier: Modifier = Modifier,
    color: Color = Paper,
    accent: Color = Amber,
    mirrored: Boolean = false,
    showStage: Boolean = true,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = min(w, h) / 100f
        val ox = (w - 100f * s) / 2f
        val oy = (h - 100f * s) / 2f

        if (showStage) {
            drawCircle(
                color = accent.copy(alpha = 0.07f),
                radius = w * 0.36f,
                center = Offset(w * 0.5f, h * 0.38f),
            )
            drawLine(
                color = color.copy(alpha = 0.1f),
                start = Offset(w * 0.12f, oy + 95f * s),
                end = Offset(w * 0.88f, oy + 95f * s),
                strokeWidth = 1.2f * s,
            )
        }

        fun p(x: Float, y: Float): Offset {
            val mx = if (mirrored) 100f - x else x
            return Offset(ox + mx * s, oy + y * s)
        }

        fun limb(
            c: Color,
            width: Float,
            p0: Offset,
            p1: Offset,
            p2: Offset? = null,
            p3: Offset? = null,
            p4: Offset? = null,
        ) {
            val pts = listOfNotNull(p0, p1, p2, p3, p4)
            for (i in 0 until pts.size - 1) {
                drawLine(
                    color = c,
                    start = pts[i],
                    end = pts[i + 1],
                    strokeWidth = width * s,
                    cap = StrokeCap.Round,
                )
            }
        }

        fun body(
            p0: Offset,
            p1: Offset,
            p2: Offset? = null,
            p3: Offset? = null,
            p4: Offset? = null,
        ) = limb(color, 6.4f, p0, p1, p2, p3, p4)

        fun torso(
            p0: Offset,
            p1: Offset,
            p2: Offset? = null,
            p3: Offset? = null,
            p4: Offset? = null,
        ) = limb(color, 12.8f, p0, p1, p2, p3, p4)

        fun leg(
            p0: Offset,
            p1: Offset,
            p2: Offset? = null,
            p3: Offset? = null,
            p4: Offset? = null,
        ) = limb(color, 7.8f, p0, p1, p2, p3, p4)

        fun prop(
            p0: Offset,
            p1: Offset,
            p2: Offset? = null,
            p3: Offset? = null,
            p4: Offset? = null,
        ) = limb(accent, 4.4f, p0, p1, p2, p3, p4)

        fun propW(
            width: Float,
            p0: Offset,
            p1: Offset,
            p2: Offset? = null,
            p3: Offset? = null,
            p4: Offset? = null,
        ) = limb(accent, width, p0, p1, p2, p3, p4)
        fun head(x: Float = 50f, y: Float = 20f, r: Float = 7.6f, c: Color = color) {
            val ctr = p(x, y)
            drawCircle(c, radius = r * s, center = ctr)
        }

        fun box(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = accent, radius: Float = 1.6f) {
            val a = p(x1, y1)
            val b = p(x2, y2)
            drawRoundRect(
                color = c,
                topLeft = Offset(min(a.x, b.x), min(a.y, b.y)),
                size = Size(abs(a.x - b.x), abs(a.y - b.y)),
                cornerRadius = CornerRadius(radius * s),
            )
        }

        fun ring(cx: Float, cy: Float, r: Float, c: Color = accent, width: Float = 3.4f) {
            drawCircle(c, radius = r * s, center = p(cx, cy), style = Stroke(width * s))
        }

        fun lineProp(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = accent, width: Float = 4f) {
            drawLine(c, p(x1, y1), p(x2, y2), width * s, StrokeCap.Round)
        }

        when (shape) {
            PoseShape.RELAXED -> {
                head()
                torso(p(50f, 29f), p(50f, 56f))
                body(p(43f, 34f), p(37f, 50f), p(39f, 66f))
                body(p(57f, 34f), p(63f, 50f), p(61f, 66f))
                leg(p(48f, 56f), p(45f, 74f), p(43f, 93f))
                leg(p(52f, 56f), p(55f, 74f), p(57f, 93f))
            }

            PoseShape.HAND_IN_HAIR -> {
                head(49f, 21f)
                torso(p(50f, 30f), p(50f, 56f))
                body(p(43f, 34f), p(37f, 50f), p(39f, 64f))
                body(p(57f, 34f), p(68f, 38f), p(62f, 19f))
                leg(p(48f, 56f), p(45f, 74f), p(44f, 93f))
                leg(p(52f, 56f), p(55f, 74f), p(57f, 93f))
                prop(p(62f, 19f), p(59f, 15f))
                prop(p(62f, 19f), p(65f, 14f))
            }

            PoseShape.HAND_ON_HIP -> {
                head(50f, 20f)
                torso(p(50f, 29f), p(48f, 56f))
                body(p(43f, 34f), p(36f, 49f), p(38f, 65f))
                body(p(57f, 34f), p(70f, 47f), p(58f, 55f))
                leg(p(48f, 56f), p(43f, 74f), p(44f, 93f))
                leg(p(51f, 56f), p(57f, 73f), p(55f, 93f))
            }

            PoseShape.ARMS_CROSSED -> {
                head(50f, 20f)
                torso(p(50f, 29f), p(50f, 56f))
                body(p(43f, 34f), p(38f, 46f), p(55f, 44f))
                body(p(57f, 34f), p(62f, 46f), p(45f, 44f))
                leg(p(48f, 56f), p(45f, 74f), p(44f, 93f))
                leg(p(52f, 56f), p(55f, 74f), p(56f, 93f))
            }

            PoseShape.WALK -> {
                head(51f, 19f)
                torso(p(51f, 28f), p(50f, 55f))
                body(p(44f, 33f), p(37f, 45f), p(40f, 57f))
                body(p(58f, 33f), p(65f, 44f), p(62f, 56f))
                leg(p(48f, 55f), p(41f, 72f), p(34f, 92f))
                leg(p(52f, 55f), p(60f, 72f), p(67f, 90f))
            }

            PoseShape.LOOK_BACK -> {
                head(45f, 20f)
                torso(p(48f, 29f), p(52f, 56f))
                body(p(42f, 34f), p(37f, 48f), p(40f, 62f))
                body(p(55f, 34f), p(65f, 44f), p(55f, 53f))
                leg(p(51f, 56f), p(47f, 74f), p(45f, 93f))
                leg(p(54f, 56f), p(59f, 74f), p(58f, 93f))
            }

            PoseShape.POCKETS -> {
                head(50f, 20f)
                torso(p(50f, 29f), p(50f, 56f))
                body(p(43f, 34f), p(35f, 47f), p(43f, 57f))
                body(p(57f, 34f), p(65f, 47f), p(57f, 57f))
                leg(p(48f, 56f), p(46f, 75f), p(45f, 93f))
                leg(p(52f, 56f), p(54f, 75f), p(55f, 93f))
            }

            PoseShape.PEACE -> {
                head(50f, 19f)
                torso(p(50f, 28f), p(50f, 56f))
                body(p(43f, 34f), p(37f, 50f), p(39f, 65f))
                body(p(57f, 34f), p(71f, 30f), p(70f, 13f))
                prop(p(70f, 13f), p(67f, 7f))
                prop(p(70f, 13f), p(73f, 6f))
                leg(p(48f, 56f), p(45f, 74f), p(44f, 93f))
                leg(p(52f, 56f), p(56f, 74f), p(57f, 93f))
            }

            PoseShape.PHONE_SELFIE -> {
                head(49f, 21f)
                torso(p(50f, 30f), p(50f, 56f))
                body(p(43f, 34f), p(37f, 50f), p(39f, 65f))
                body(p(57f, 34f), p(72f, 34f), p(73f, 18f))
                box(70f, 9f, 78f, 20f)
                leg(p(48f, 56f), p(45f, 74f), p(44f, 93f))
                leg(p(52f, 56f), p(55f, 74f), p(57f, 93f))
            }

            PoseShape.SELFIE_SIDE -> {
                head(47f, 21f)
                torso(p(48f, 30f), p(51f, 56f))
                body(p(41f, 34f), p(33f, 48f), p(35f, 63f))
                body(p(55f, 34f), p(70f, 26f), p(76f, 13f))
                box(72f, 6f, 80f, 17f)
                leg(p(49f, 56f), p(46f, 74f), p(45f, 93f))
                leg(p(53f, 56f), p(58f, 74f), p(60f, 93f))
            }

            PoseShape.SIT_CHAIR -> {
                prop(p(34f, 38f), p(34f, 71f))
                prop(p(34f, 58f), p(66f, 58f))
                prop(p(38f, 58f), p(37f, 91f))
                prop(p(62f, 58f), p(63f, 91f))
                head(50f, 20f)
                torso(p(50f, 29f), p(50f, 55f))
                leg(p(50f, 56f), p(66f, 59f), p(65f, 88f))
                leg(p(47f, 56f), p(62f, 61f), p(60f, 86f))
                body(p(43f, 34f), p(40f, 48f), p(54f, 55f))
                body(p(57f, 34f), p(62f, 48f), p(66f, 58f))
            }

            PoseShape.SIT_STEPS -> {
                propW(5f, p(20f, 68f), p(80f, 68f))
                propW(5f, p(20f, 82f), p(80f, 82f))
                head(47f, 21f)
                torso(p(47f, 30f), p(48f, 56f))
                leg(p(48f, 56f), p(64f, 64f), p(62f, 86f))
                leg(p(46f, 56f), p(60f, 67f), p(58f, 88f))
                body(p(40f, 35f), p(36f, 50f), p(31f, 61f))
                body(p(54f, 35f), p(57f, 47f), p(62f, 59f))
            }

            PoseShape.LEAN_WALL -> {
                propW(4.2f, p(30f, 12f), p(30f, 92f))
                head(43f, 21f)
                torso(p(45f, 30f), p(52f, 56f))
                body(p(39f, 35f), p(33f, 48f), p(36f, 61f))
                body(p(50f, 35f), p(58f, 47f), p(55f, 62f))
                leg(p(52f, 56f), p(48f, 74f), p(54f, 92f))
                leg(p(52f, 56f), p(56f, 73f), p(61f, 88f))
            }

            PoseShape.SQUAT -> {
                head(48f, 29f)
                torso(p(48f, 38f), p(50f, 61f))
                leg(p(50f, 61f), p(65f, 68f), p(63f, 92f))
                leg(p(47f, 61f), p(35f, 68f), p(38f, 92f))
                body(p(42f, 42f), p(52f, 50f), p(63f, 60f))
                body(p(54f, 42f), p(60f, 51f), p(66f, 62f))
            }

            PoseShape.JUMP -> {
                head(50f, 14f)
                torso(p(50f, 22f), p(50f, 46f))
                body(p(44f, 28f), p(34f, 15f))
                body(p(56f, 28f), p(66f, 14f))
                leg(p(48f, 46f), p(38f, 61f), p(31f, 78f))
                leg(p(52f, 46f), p(62f, 60f), p(69f, 75f))
            }

            PoseShape.TWIRL -> {
                val skirt = Path().apply {
                    val a = p(45f, 49f)
                    val b = p(55f, 49f)
                    val c = p(72f, 66f)
                    val d = p(28f, 68f)
                    moveTo(a.x, a.y)
                    lineTo(b.x, b.y)
                    lineTo(c.x, c.y)
                    quadraticTo(p(50f, 72f).x, p(50f, 72f).y, d.x, d.y)
                    close()
                }
                drawPath(skirt, color = color.copy(alpha = 0.92f))
                head(50f, 18f)
                torso(p(50f, 27f), p(50f, 49f))
                body(p(43f, 32f), p(28f, 25f))
                body(p(57f, 32f), p(72f, 26f))
                leg(p(47f, 64f), p(40f, 78f), p(34f, 92f))
                leg(p(53f, 64f), p(62f, 77f), p(70f, 90f))
            }

            PoseShape.COUPLE, PoseShape.COUPLE_WALK -> {
                val second = color.copy(alpha = 0.72f)
                // Partner A
                head(38f, 20f)
                torso(p(38f, 29f), p(38f, 56f))
                body(p(32f, 34f), p(27f, 48f), p(30f, 62f))
                body(p(44f, 34f), p(54f, 42f), p(61f, 36f))
                if (shape == PoseShape.COUPLE_WALK) {
                    leg(p(36f, 56f), p(28f, 72f), p(22f, 91f))
                    leg(p(40f, 56f), p(49f, 72f), p(55f, 89f))
                } else {
                    leg(p(36f, 56f), p(34f, 74f), p(33f, 93f))
                    leg(p(40f, 56f), p(43f, 74f), p(43f, 93f))
                }
                // Partner B
                head(64f, 21f, r = 7.2f, c = second)
                limb(second, 12f, p(63f, 30f), p(62f, 56f))
                limb(second, 6.2f, p(57f, 34f), p(48f, 42f), p(40f, 36f))
                limb(second, 6.2f, p(69f, 35f), p(75f, 49f), p(72f, 63f))
                if (shape == PoseShape.COUPLE_WALK) {
                    limb(second, 7.4f, p(60f, 56f), p(52f, 72f), p(46f, 90f))
                    limb(second, 7.4f, p(65f, 56f), p(74f, 72f), p(80f, 89f))
                } else {
                    limb(second, 7.4f, p(60f, 56f), p(58f, 74f), p(57f, 93f))
                    limb(second, 7.4f, p(65f, 56f), p(68f, 74f), p(68f, 93f))
                }
            }

            PoseShape.BIKE -> {
                ring(28f, 72f, 13f)
                ring(72f, 72f, 13f)
                prop(p(28f, 72f), p(48f, 57f), p(62f, 72f), p(28f, 72f))
                prop(p(48f, 57f), p(70f, 55f), p(72f, 72f))
                prop(p(70f, 55f), p(74f, 48f))
                prop(p(42f, 49f), p(42f, 57f))
                head(50f, 19f)
                torso(p(50f, 28f), p(48f, 50f))
                body(p(43f, 34f), p(42f, 46f), p(58f, 48f))
                body(p(57f, 34f), p(66f, 47f), p(73f, 48f))
                leg(p(46f, 51f), p(57f, 62f), p(52f, 74f))
                leg(p(50f, 51f), p(60f, 63f), p(55f, 76f))
            }

            PoseShape.RAILING -> {
                propW(4.6f, p(14f, 60f), p(86f, 60f))
                head(50f, 20f)
                torso(p(50f, 29f), p(50f, 58f))
                body(p(43f, 34f), p(38f, 52f), p(47f, 59f))
                body(p(57f, 34f), p(62f, 52f), p(53f, 59f))
                leg(p(48f, 58f), p(46f, 75f), p(45f, 93f))
                leg(p(52f, 58f), p(54f, 75f), p(55f, 93f))
            }

            PoseShape.WINDOW -> {
                propW(4.4f, p(22f, 8f), p(78f, 8f), p(78f, 92f), p(22f, 92f), p(22f, 8f))
                propW(2.8f, p(50f, 8f), p(50f, 92f))
                propW(2.8f, p(22f, 50f), p(78f, 50f))
                head(50f, 24f)
                torso(p(50f, 33f), p(50f, 60f))
                body(p(43f, 38f), p(37f, 52f), p(39f, 66f))
                body(p(57f, 38f), p(66f, 48f), p(74f, 44f))
                leg(p(48f, 60f), p(45f, 77f), p(44f, 91f))
                leg(p(52f, 60f), p(55f, 77f), p(57f, 91f))
            }

            PoseShape.COFFEE -> {
                head(50f, 20f)
                torso(p(50f, 29f), p(50f, 56f))
                body(p(43f, 34f), p(37f, 50f), p(39f, 65f))
                body(p(57f, 34f), p(64f, 45f), p(58f, 49f))
                box(55f, 43f, 64f, 53f)
                drawArc(
                    color = accent,
                    startAngle = -70f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = p(62f, 45f),
                    size = Size(6f * s, 6f * s),
                    style = Stroke(2.4f * s, cap = StrokeCap.Round),
                )
                leg(p(48f, 56f), p(45f, 74f), p(44f, 93f))
                leg(p(52f, 56f), p(55f, 74f), p(57f, 93f))
            }

            PoseShape.BOOK -> {
                head(50f, 20f)
                torso(p(50f, 29f), p(50f, 56f))
                body(p(43f, 34f), p(39f, 47f), p(52f, 48f))
                body(p(57f, 34f), p(61f, 47f), p(57f, 49f))
                propW(3.2f, p(52f, 45f), p(59f, 50f), p(67f, 46f))
                propW(2.8f, p(52f, 45f), p(52f, 55f), p(59f, 59f), p(59f, 50f))
                leg(p(48f, 56f), p(45f, 74f), p(44f, 93f))
                leg(p(52f, 56f), p(55f, 74f), p(57f, 93f))
            }

            PoseShape.CAMERA_HOLD -> {
                head(50f, 20f)
                torso(p(50f, 29f), p(50f, 56f))
                body(p(43f, 34f), p(40f, 47f), p(49f, 49f))
                body(p(57f, 34f), p(60f, 47f), p(51f, 49f))
                box(44f, 42f, 56f, 52f, c = accent)
                ring(50f, 47f, 3.1f, c = Ink, width = 2.4f)
                leg(p(48f, 56f), p(45f, 74f), p(44f, 93f))
                leg(p(52f, 56f), p(55f, 74f), p(57f, 93f))
            }
        }
    }
}
