package com.rpkmanov.framed.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.rpkmanov.framed.data.LessonDiagram
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.Ink

@Composable
fun LessonArt(
    diagram: LessonDiagram,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        fun x(v: Float) = v / 120f * w
        fun y(v: Float) = v / 90f * h
        fun pt(px: Float, py: Float) = Offset(x(px), y(py))

        fun rect(color: Color, l: Float, t: Float, r: Float, b: Float) {
            drawRect(color, pt(l, t), Size(x(r - l), y(b - t)))
        }

        fun poly(color: Color, vararg points: Float) {
            val path = Path()
            var i = 0
            while (i + 1 < points.size) {
                val p = pt(points[i], points[i + 1])
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                i += 2
            }
            path.close()
            drawPath(path, color)
        }

        fun silhouette(cx: Float, footY: Float, height: Float, color: Color = Color(0xFF08090B), rim: Color? = null) {
            val headR = height * 0.115f
            val headY = footY - height + headR
            val shoulderY = footY - height * 0.78f
            val hipY = footY - height * 0.43f
            if (rim != null) {
                drawLine(rim, pt(cx, shoulderY), pt(cx, hipY), height * 0.14f * (w / 120f) / (h / 90f), StrokeCap.Round)
                drawCircle(rim, headR * 1.28f * (w / 120f), pt(cx, headY), style = Stroke((w / 120f) * 0.9f))
            }
            drawLine(color, pt(cx - height * 0.12f, footY), pt(cx, hipY), height * 0.09f * (w / 120f) / (h / 90f), StrokeCap.Round)
            drawLine(color, pt(cx + height * 0.12f, footY), pt(cx, hipY), height * 0.09f * (w / 120f) / (h / 90f), StrokeCap.Round)
            drawLine(color, pt(cx, hipY), pt(cx, shoulderY), height * 0.16f * (w / 120f) / (h / 90f), StrokeCap.Round)
            drawCircle(color, radius = headR * w / 120f, center = pt(cx, headY))
        }

        fun thirdsGrid(alpha: Float = 0.35f) {
            val lineColor = Color.White.copy(alpha = alpha)
            val sw = 1.2f * density
            for (i in 1..2) {
                val gx = 40f * i
                val gy = 30f * i
                drawLine(lineColor, pt(gx, 0f), pt(gx, 90f), sw)
                drawLine(lineColor, pt(0f, gy), pt(120f, gy), sw)
            }
        }

        when (diagram) {
            LessonDiagram.THIRDS -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF223247), Color(0xFF6B5B6E), Color(0xFFE3A56B)),
                        startY = 0f,
                        endY = h,
                    ),
                )
                drawCircle(Color(0xFFFFD39A), radius = w * 0.075f, center = pt(88f, 25f))
                val hills = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, y(68f))
                    quadraticTo(x(28f), y(54f), x(58f), y(64f))
                    quadraticTo(x(88f), y(74f), w, y(55f))
                    lineTo(w, h)
                    close()
                }
                drawPath(hills, Color(0xFF272532))
                val ridge = Path().apply {
                    moveTo(0f, h)
                    lineTo(x(0f), y(81f))
                    quadraticTo(x(40f), y(70f), x(72f), y(80f))
                    quadraticTo(x(98f), y(86f), w, y(76f))
                    lineTo(w, h)
                    close()
                }
                drawPath(ridge, Color(0xFF14151B))
                silhouette(40f, 75f, 38f, Color(0xFF0A0B0E), Amber.copy(alpha = 0.8f))
                thirdsGrid(0.42f)
                drawCircle(Amber, radius = w * 0.021f, center = pt(40f, 67f), style = Stroke(2.2f * density))
                drawCircle(Amber.copy(alpha = 0.25f), radius = w * 0.05f, center = pt(40f, 67f))
            }

            LessonDiagram.LINES -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF8095A6), Color(0xFFD8B18A), Color(0xFF8C7B72))))
                poly(Color(0xFF3A3D46), 0f, 90f, 46f, 90f, 70f, 40f, 64f, 40f)
                poly(Color(0xFF4C515C), 120f, 90f, 78f, 90f, 74f, 40f, 70f, 40f)
                poly(Color(0xFF22252D), 46f, 90f, 78f, 90f, 74f, 40f, 70f, 40f)
                for (i in 0..5) {
                    val t = i / 5f
                    val yy = 90f - (90f - 41f) * t
                    val spread = 60f - 26f * t
                    drawLine(Color(0xFFB7A18B).copy(alpha = 0.55f), pt(60f - spread, yy), pt(60f + spread, yy), 1.2f * density)
                    drawLine(Color(0xFFD6B16F).copy(alpha = 0.75f), pt(60f - spread * 0.32f, yy), pt(60f + spread * 0.32f, yy), 1.6f * density)
                }
                drawLine(Color(0xFFFFD28A), pt(0f, 14f), pt(62f, 40f), 1.4f * density)
                drawLine(Color(0xFFFFD28A), pt(120f, 12f), pt(68f, 40f), 1.4f * density)
                silhouette(67f, 44f, 16f, Color(0xFF090A0D), Amber)
                drawCircle(Amber.copy(alpha = 0.22f), radius = w * 0.075f, center = pt(67f, 38f))
                drawCircle(Amber, radius = w * 0.016f, center = pt(67f, 38f), style = Stroke(2f * density))
            }

            LessonDiagram.FRAME -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF4A6E82), Color(0xFFE7B47C), Color(0xFF5B4746))))
                drawCircle(Color(0xFFFFE0AE), radius = w * 0.085f, center = pt(62f, 38f))
                poly(Color(0xFF2B2C35), 20f, 90f, 46f, 68f, 80f, 62f, 100f, 90f)
                silhouette(60f, 78f, 46f, Color(0xFF0D0E12), Amber.copy(alpha = 0.45f))
                // Dark interior walls framing a doorway.
                rect(Color(0xFF0C0D10), 0f, 0f, 28f, 90f)
                rect(Color(0xFF0C0D10), 92f, 0f, 120f, 90f)
                rect(Color(0xFF0C0D10), 0f, 0f, 120f, 12f)
                rect(Color(0xFF0C0D10), 0f, 82f, 120f, 90f)
                rect(Color(0xFF1B1D22), 28f, 12f, 30.5f, 82f)
                rect(Color(0xFF1B1D22), 89.5f, 12f, 92f, 82f)
                drawLine(Amber.copy(alpha = 0.5f), pt(30.5f, 14f), pt(30.5f, 80f), 1.1f * density)
                drawLine(Color.White.copy(alpha = 0.12f), pt(36f, 16f), pt(84f, 16f), 1f * density)
                drawCircle(Amber.copy(alpha = 0.14f), radius = w * 0.24f, center = pt(60f, 50f), style = Stroke(1.4f * density))
            }

            LessonDiagram.SPACE -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFFD7DBDD), Color(0xFFEAE5DB), Color(0xFFC8BBB0))))
                drawCircle(Color(0xFFF7F2E8), radius = w * 0.1f, center = pt(76f, 26f))
                rect(Color(0xFF9EA4A7), 0f, 68f, 120f, 90f)
                drawLine(Color(0xFF5C5F63), pt(0f, 68f), pt(120f, 68f), 1.3f * density)
                silhouette(38f, 68f, 18f, Color(0xFF1B1C20))
                drawCircle(Amber, radius = w * 0.024f, center = pt(38f, 58f), style = Stroke(2f * density))
                val bird = Path().apply {
                    moveTo(x(78f), y(18f))
                    quadraticTo(x(82f), y(14f), x(86f), y(19f))
                    quadraticTo(x(90f), y(14f), x(94f), y(17f))
                }
                drawPath(bird, Color(0xFF4A4D53), style = Stroke(1.4f * density, cap = StrokeCap.Round))
                thirdsGrid(0.16f)
            }

            LessonDiagram.SYMMETRY -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF10252C), Color(0xFF274B54), Color(0xFF0D171B))))
                poly(Color(0xFF1C3A43), 0f, 90f, 120f, 90f, 72f, 58f, 48f, 58f)
                drawLine(Color(0xFF8BC4BC).copy(alpha = 0.5f), pt(60f, 42f), pt(60f, 90f), 1.2f * density)
                for (i in 0..3) {
                    val inset = 10f + i * 11f
                    val alpha = 0.18f + i * 0.1f
                    val color = Color(0xFF9CCFC6).copy(alpha = alpha)
                    drawRoundRect(
                        color,
                        topLeft = pt(60f - (48f - inset), 18f + inset * 0.4f),
                        size = Size(x((48f - inset) * 2f), y(58f - (18f + inset * 0.4f))),
                        cornerRadius = CornerRadius((22f - i * 4f) * w / 120f),
                        style = Stroke(1.5f * density),
                    )
                }
                rect(Color(0xFF0C1619).copy(alpha = 0.55f), 0f, 64f, 120f, 90f)
                silhouette(86f, 64f, 20f, Color(0xFF090C0E), Amber)
                drawCircle(Amber.copy(alpha = 0.25f), radius = w * 0.045f, center = pt(86f, 58f))
                drawLine(Color.White.copy(alpha = 0.1f), pt(20f, 78f), pt(100f, 78f), 1f * density)
                drawLine(Color.White.copy(alpha = 0.07f), pt(30f, 83f), pt(90f, 83f), 1f * density)
            }

            LessonDiagram.GOLDEN -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1B1614), Color(0xFF3A2A23), Color(0xFF120F0E))))
                val grid = Color(0xFFFFD7A3).copy(alpha = 0.2f)
                val boxes = listOf(
                    floatArrayOf(12f, 10f, 108f, 82f),
                    floatArrayOf(36f, 10f, 108f, 82f),
                    floatArrayOf(36f, 38f, 108f, 82f),
                    floatArrayOf(36f, 38f, 66f, 82f),
                    floatArrayOf(36f, 38f, 66f, 60f),
                    floatArrayOf(54f, 38f, 66f, 60f),
                )
                for (b in boxes) {
                    drawRect(
                        grid,
                        topLeft = pt(b[0], b[1]),
                        size = Size(x(b[2] - b[0]), y(b[3] - b[1])),
                        style = Stroke(1f * density),
                    )
                }
                val spiral = Path().apply {
                    moveTo(x(22f), y(68f))
                    cubicTo(x(18f), y(28f), x(62f), y(9f), x(88f), y(30f))
                    cubicTo(x(112f), y(50f), x(88f), y(79f), x(62f), y(68f))
                    cubicTo(x(44f), y(60f), x(47f), y(40f), x(66f), y(41f))
                    cubicTo(x(78f), y(42f), x(80f), y(55f), x(67f), y(57f))
                }
                drawPath(spiral, Amber, style = Stroke(2.6f * density, cap = StrokeCap.Round))
                drawCircle(Amber.copy(alpha = 0.1f), radius = w * 0.07f, center = pt(67f, 57f))
                drawCircle(Amber, radius = w * 0.018f, center = pt(67f, 57f))
                silhouette(67f, 57f, 11f, Color(0xFF0D0B0A))
                drawCircle(Amber, radius = w * 0.038f, center = pt(67f, 52f), style = Stroke(1.6f * density))
                thirdsGrid(0.08f)
            }

            LessonDiagram.DEPTH -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF314358), Color(0xFF8D7F86), Color(0xFFE1A77D))))
                drawCircle(Color(0xFFFFE0B2), radius = w * 0.055f, center = pt(78f, 30f))
                poly(Color(0xFF3A4758), 0f, 62f, 28f, 44f, 56f, 58f, 88f, 38f, 120f, 60f, 120f, 90f, 0f, 90f)
                poly(Color(0xFF27323F), 0f, 74f, 34f, 56f, 66f, 68f, 94f, 52f, 120f, 72f, 120f, 90f, 0f, 90f)
                silhouette(62f, 72f, 30f, Color(0xFF11141A), Amber.copy(alpha = 0.4f))
                val foreground = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, y(62f))
                    quadraticTo(x(20f), y(70f), x(30f), y(90f))
                    lineTo(x(30f), h)
                    close()
                }
                drawPath(foreground, Color(0xFF090B0E))
                val foregroundRight = Path().apply {
                    moveTo(w, h)
                    lineTo(w, y(64f))
                    quadraticTo(x(102f), y(76f), x(94f), y(90f))
                    lineTo(x(94f), h)
                    close()
                }
                drawPath(foregroundRight, Color(0xFF090B0E))
                drawCircle(Amber.copy(alpha = 0.22f), radius = w * 0.055f, center = pt(62f, 52f), style = Stroke(1.7f * density))
            }

            LessonDiagram.LIGHT -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF111418), Color(0xFF1D1C1C))))
                rect(Color(0xFF131A21), 64f, 8f, 108f, 58f)
                rect(Color(0xFFF5D9A8), 67f, 11f, 105f, 55f)
                rect(Color(0xFF131A21), 84f, 11f, 87f, 55f)
                rect(Color(0xFF131A21), 67f, 31f, 105f, 34f)
                poly(Color(0xFFFFD59A).copy(alpha = 0.16f), 67f, 11f, 67f, 55f, 12f, 90f, 38f, 90f)
                poly(Color(0xFFFFD59A).copy(alpha = 0.1f), 87f, 11f, 105f, 55f, 80f, 90f, 48f, 90f)
                silhouette(45f, 82f, 46f, Color(0xFF08090B), Amber.copy(alpha = 0.7f))
                for (i in 0..9) {
                    val px = 30f + (i * 13) % 50
                    val py = 24f + (i * 17) % 48
                    drawCircle(Color(0xFFFFE1B5).copy(alpha = 0.3f + (i % 3) * 0.12f), radius = (0.5f + i % 2 * 0.4f) * density, center = pt(px, py))
                }
                drawCircle(Amber.copy(alpha = 0.12f), radius = w * 0.2f, center = pt(46f, 60f))
            }
        }
    }
}
