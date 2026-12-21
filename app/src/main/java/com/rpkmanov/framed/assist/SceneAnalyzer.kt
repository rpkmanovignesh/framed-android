package com.rpkmanov.framed.assist

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Lightweight on-device saliency and subject estimator.
 *
 * It reads a preview-oriented luminance/chroma grid, models the background from
 * the border ring, and blends color separation, local edge energy, saturation,
 * skin-tone likelihood, and an attention prior into a saliency map. The main
 * connected salient region becomes the tracked subject box.
 */
object SceneAnalyzer {

    private const val MIN_RAW_SALIENCY = 0.025f

    fun analyze(grid: SceneGrid, prior: NormRect? = null): SceneObservation {
        val w = grid.width
        val h = grid.height
        val n = w * h
        if (w <= 0 || h <= 0 || grid.luma.size < n) {
            return emptyObservation(n)
        }
        val luma = grid.luma
        val u = grid.u?.takeIf { it.size >= n }
        val v = grid.v?.takeIf { it.size >= n }

        var sum = 0.0
        var sumSq = 0.0
        var highlights = 0
        var shadows = 0
        var satSum = 0.0
        for (i in 0 until n) {
            val y = luma[i].coerceIn(0f, 1f)
            sum += y
            sumSq += y.toDouble() * y
            if (y >= 0.95f) highlights++
            if (y <= 0.045f) shadows++
            if (u != null && v != null) {
                val cu = u[i] - 0.5f
                val cv = v[i] - 0.5f
                satSum += (sqrt(cu * cu + cv * cv) * 2f).coerceAtMost(1f)
            }
        }
        val mean = (sum / n).toFloat().coerceIn(0f, 1f)
        val variance = (sumSq / n - mean.toDouble() * mean).coerceAtLeast(0.0)
        val contrast = (sqrt(variance) / 0.34).toFloat().coerceIn(0f, 1f)
        val clippedHighlights = highlights.toFloat() / n
        val clippedShadows = shadows.toFloat() / n
        val colorfulness = (satSum / n).toFloat().coerceIn(0f, 1f)

        // Background model from border ring.
        val ring = max(1, min(w, h) / 10)
        var borderCount = 0
        var bgY = 0f
        var bgU = 0f
        var bgV = 0f
        for (gy in 0 until h) {
            for (gx in 0 until w) {
                val isBorder = gx < ring || gx >= w - ring || gy < ring || gy >= h - ring
                if (!isBorder) continue
                val i = gy * w + gx
                bgY += luma[i].coerceIn(0f, 1f)
                if (u != null && v != null) {
                    bgU += u[i]
                    bgV += v[i]
                } else {
                    bgU += 0.5f
                    bgV += 0.5f
                }
                borderCount++
            }
        }
        if (borderCount > 0) {
            bgY /= borderCount
            bgU /= borderCount
            bgV /= borderCount
        } else {
            bgU = 0.5f
            bgV = 0.5f
        }

        val raw = FloatArray(n)
        val priorCenterX = prior?.centerX
        val priorCenterY = prior?.centerY
        val priorSigma = prior?.let { max(0.09f, it.extent * 0.95f) } ?: 0.25f

        for (gy in 0 until h) {
            for (gx in 0 until w) {
                val i = gy * w + gx
                val y = luma[i].coerceIn(0f, 1f)
                val left = luma[gy * w + max(0, gx - 1)].coerceIn(0f, 1f)
                val right = luma[gy * w + min(w - 1, gx + 1)].coerceIn(0f, 1f)
                val up = luma[max(0, gy - 1) * w + gx].coerceIn(0f, 1f)
                val down = luma[min(h - 1, gy + 1) * w + gx].coerceIn(0f, 1f)
                val gradX = right - left
                val gradY = down - up
                val edge = sqrt(gradX * gradX + gradY * gradY).coerceIn(0f, 1f)
                val localMean = (left + right + up + down) * 0.25f
                val localContrast = abs(y - localMean).coerceIn(0f, 1f)

                var colorDist: Float
                var sat = 0f
                var skin = 0f
                if (u != null && v != null) {
                    val cu = u[i]
                    val cv = v[i]
                    val du = (cu - bgU) * 2.4f
                    val dv = (cv - bgV) * 2.4f
                    val dy = y - bgY
                    colorDist = sqrt(du * du + dv * dv + dy * dy * 0.65f).coerceIn(0f, 1f)
                    val su = cu - 0.5f
                    val sv = cv - 0.5f
                    sat = (sqrt(su * su + sv * sv) * 2f).coerceIn(0f, 1f)
                    val isSkin = y in 0.12f..0.95f &&
                        cu in 0.33f..0.52f &&
                        cv in 0.50f..0.66f &&
                        (cv - cu) > 0.02f
                    if (isSkin) skin = 1f
                } else {
                    colorDist = abs(y - bgY).coerceIn(0f, 1f)
                }

                val nx = (gx + 0.5f) / w
                val ny = (gy + 0.5f) / h
                val centerDistance = (hypot(nx - 0.5f, ny - 0.5f) / 0.71f).coerceIn(0f, 1f)
                var priorWeight = 0.72f + 0.28f * (1f - centerDistance)
                if (priorCenterX != null && priorCenterY != null) {
                    val d = hypot(nx - priorCenterX, ny - priorCenterY)
                    val near = exp(-(d * d) / (2f * priorSigma * priorSigma))
                    priorWeight *= 0.78f + 1.08f * near
                }

                val base = 0.36f * colorDist +
                    0.30f * (edge * 2.6f).coerceAtMost(1f) +
                    0.10f * localContrast +
                    0.12f * sat +
                    0.16f * skin
                raw[i] = (base * priorWeight).coerceAtLeast(0f)
            }
        }

        var maxRaw = 0f
        for (value in raw) if (value > maxRaw) maxRaw = value
        if (maxRaw < MIN_RAW_SALIENCY) {
            return SceneObservation(
                subjectBox = null,
                confidence = 0f,
                brightness = mean,
                contrast = contrast,
                clippedHighlights = clippedHighlights,
                clippedShadows = clippedShadows,
                colorfulness = colorfulness,
                backgroundBrightness = bgY.coerceIn(0f, 1f),
                saliency = FloatArray(n),
            )
        }

        val saliency = FloatArray(n) { (raw[it] / maxRaw).coerceIn(0f, 1f) }
        val component = findMainComponent(raw, maxRaw, w, h, prior)
        if (component == null) {
            return SceneObservation(
                subjectBox = null,
                confidence = 0f,
                brightness = mean,
                contrast = contrast,
                clippedHighlights = clippedHighlights,
                clippedShadows = clippedShadows,
                colorfulness = colorfulness,
                backgroundBrightness = bgY.coerceIn(0f, 1f),
                saliency = saliency,
            )
        }

        val pad = 0.012f
        val box = NormRect(
            left = (component.minX.toFloat() / w - pad).coerceIn(0f, 1f),
            top = (component.minY.toFloat() / h - pad).coerceIn(0f, 1f),
            right = ((component.maxX + 1).toFloat() / w + pad).coerceIn(0f, 1f),
            bottom = ((component.maxY + 1).toFloat() / h + pad).coerceIn(0f, 1f),
        ).clampToUnit()

        val peakScore = (maxRaw / 0.44f).coerceIn(0f, 1f)
        val strengthScore = (component.meanStrength / 0.28f).coerceIn(0f, 1f)
        val area = box.area.coerceIn(0f, 1f)
        val areaScore = when {
            area < 0.006f -> (area / 0.006f).coerceIn(0f, 1f) * 0.6f
            area > 0.80f -> (1f - (area - 0.80f) / 0.20f).coerceIn(0f, 1f) * 0.6f + 0.4f
            else -> 1f
        }
        val confidence = (peakScore * 0.48f + strengthScore * 0.34f + areaScore * 0.18f)
            .coerceIn(0f, 1f)

        return SceneObservation(
            subjectBox = box,
            confidence = confidence,
            brightness = mean,
            contrast = contrast,
            clippedHighlights = clippedHighlights,
            clippedShadows = clippedShadows,
            colorfulness = colorfulness,
            backgroundBrightness = bgY.coerceIn(0f, 1f),
            saliency = saliency,
        )
    }

    private data class Component(
        val minX: Int,
        val minY: Int,
        val maxX: Int,
        val maxY: Int,
        val meanStrength: Float,
    )

    private fun findMainComponent(
        raw: FloatArray,
        maxRaw: Float,
        w: Int,
        h: Int,
        prior: NormRect?,
    ): Component? {
        val n = w * h
        val seedThreshold = maxRaw * 0.40f
        val growThreshold = maxRaw * 0.18f
        val visited = BooleanArray(n)
        val queue = IntArray(n)
        var bestMass = -1f
        var bestIndex = -1

        // Find the strongest coherent seed region, weighted toward the tracked
        // prior when one exists, otherwise gently toward the frame center.
        for (start in 0 until n) {
            if (visited[start] || raw[start] < seedThreshold) continue
            var head = 0
            var tail = 0
            queue[tail++] = start
            visited[start] = true
            var mass = 0f
            while (head < tail) {
                val idx = queue[head++]
                val gx = idx % w
                val gy = idx / w
                val nx = (gx + 0.5f) / w
                val ny = (gy + 0.5f) / h
                val proximity = if (prior != null) {
                    val d = hypot(nx - prior.centerX, ny - prior.centerY)
                    val sigma = max(0.10f, prior.extent)
                    (0.35f + 0.65f * exp(-(d * d) / (2f * sigma * sigma))).coerceIn(0.25f, 1f)
                } else {
                    val d = hypot(nx - 0.5f, ny - 0.5f) / 0.71f
                    1f - 0.35f * d.coerceIn(0f, 1f)
                }
                mass += raw[idx] * proximity
                for (dy in -1..1) {
                    val yy = gy + dy
                    if (yy !in 0 until h) continue
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val xx = gx + dx
                        if (xx !in 0 until w) continue
                        val ni = yy * w + xx
                        if (!visited[ni] && raw[ni] >= seedThreshold) {
                            visited[ni] = true
                            queue[tail++] = ni
                        }
                    }
                }
            }
            if (mass > bestMass) {
                bestMass = mass
                bestIndex = start
            }
        }
        if (bestIndex < 0) return null

        // Grow from the chosen seed into adjacent, weaker saliency cells to
        // capture the full subject body.
        val inRegion = BooleanArray(n)
        val region = ArrayList<Int>(64)
        queue[0] = bestIndex
        inRegion[bestIndex] = true
        var head = 0
        var tail = 1
        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        var strengthSum = 0f
        while (head < tail) {
            val idx = queue[head++]
            val gx = idx % w
            val gy = idx / w
            region.add(idx)
            if (gx < minX) minX = gx
            if (gx > maxX) maxX = gx
            if (gy < minY) minY = gy
            if (gy > maxY) maxY = gy
            strengthSum += raw[idx]
            for (dy in -1..1) {
                val yy = gy + dy
                if (yy !in 0 until h) continue
                for (dx in -1..1) {
                    if (dx == 0 && dy == 0) continue
                    val xx = gx + dx
                    if (xx !in 0 until w) continue
                    val ni = yy * w + xx
                    if (!inRegion[ni] && raw[ni] >= growThreshold) {
                        inRegion[ni] = true
                        queue[tail++] = ni
                    }
                }
            }
        }
        if (region.isEmpty()) return null

        // If the grown region swallowed nearly the whole frame, trim it back to
        // the stronger seed threshold so the subject box stays meaningful.
        if ((maxX - minX + 1) * (maxY - minY + 1) > n * 0.72) {
            val trimmed = ArrayList<Int>()
            var tMinX = w
            var tMinY = h
            var tMaxX = 0
            var tMaxY = 0
            var tSum = 0f
            for (idx in region) {
                if (raw[idx] < seedThreshold * 0.85f) continue
                val gx = idx % w
                val gy = idx / w
                trimmed.add(idx)
                if (gx < tMinX) tMinX = gx
                if (gx > tMaxX) tMaxX = gx
                if (gy < tMinY) tMinY = gy
                if (gy > tMaxY) tMaxY = gy
                tSum += raw[idx]
            }
            if (trimmed.isNotEmpty()) {
                return Component(
                    minX = tMinX,
                    minY = tMinY,
                    maxX = tMaxX,
                    maxY = tMaxY,
                    meanStrength = tSum / trimmed.size,
                )
            }
        }

        return Component(
            minX = minX,
            minY = minY,
            maxX = maxX,
            maxY = maxY,
            meanStrength = strengthSum / region.size,
        )
    }

    private fun emptyObservation(n: Int): SceneObservation = SceneObservation(
        subjectBox = null,
        confidence = 0f,
        brightness = 0.5f,
        contrast = 0f,
        clippedHighlights = 0f,
        clippedShadows = 0f,
        colorfulness = 0f,
        backgroundBrightness = 0.5f,
        saliency = FloatArray(n.coerceAtLeast(0)),
    )

    internal fun roundedTenth(value: Float): Float = (value * 10f).roundToInt() / 10f
}
