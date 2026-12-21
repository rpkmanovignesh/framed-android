package com.rpkmanov.framed.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.rpkmanov.framed.R
import com.rpkmanov.framed.data.FrameStyle
import com.rpkmanov.framed.data.LibraryItem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImageRenderer {

    fun decodeFile(file: File, maxDimension: Int): Bitmap? {
        if (!file.exists()) return null
        return decodeSource(maxDimension) { file.inputStream() }?.let { (bitmap, orientation) ->
            finishDecode(bitmap, orientation, maxDimension)
        }
    }

    fun decodeUri(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val resolver = context.contentResolver
        return decodeSource(maxDimension) { resolver.openInputStream(uri) }?.let { (bitmap, orientation) ->
            finishDecode(bitmap, orientation, maxDimension)
        }
    }

    private fun decodeSource(maxDimension: Int, open: () -> java.io.InputStream?): Pair<Bitmap, Int>? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDimension) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = open()?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        var orientation = ExifInterface.ORIENTATION_NORMAL
        try {
            open()?.use { stream ->
                orientation = ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        } catch (_: Exception) {
            // Missing or malformed EXIF is fine; use the decoded pixels as-is.
        }
        return bitmap to orientation
    }

    private fun finishDecode(bitmap: Bitmap, orientation: Int, maxDimension: Int): Bitmap {
        val oriented = applyOrientation(bitmap, orientation)
        return scaleDown(oriented, maxDimension)
    }

    private fun applyOrientation(source: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return source
        }
        val transformed = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (transformed !== source) source.recycle()
        return transformed
    }

    fun scaleDown(source: Bitmap, maxDimension: Int): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxDimension) return source
        val scale = maxDimension.toFloat() / longest
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, width, height, true)
        if (scaled !== source) source.recycle()
        return scaled
    }

    fun centerCrop(source: Bitmap, ratio: Float): Bitmap {
        val crop = CropMath.centerCrop(source.width, source.height, ratio)
        return cropBitmap(source, crop)
    }

    /**
     * Crops to a normalized rectangle expressed in the same orientation as the
     * viewfinder. Used to make a marked assist frame capture the exact region
     * visible inside it.
     */
    fun cropToNormRect(
        source: Bitmap,
        frame: com.rpkmanov.framed.assist.NormRect,
    ): Bitmap {
        val crop = CropMath.normalizedCrop(
            sourceWidth = source.width,
            sourceHeight = source.height,
            left = frame.left,
            top = frame.top,
            right = frame.right,
            bottom = frame.bottom,
        )
        return cropBitmap(source, crop)
    }

    private fun cropBitmap(source: Bitmap, crop: CropWindow): Bitmap {
        if (crop.left == 0 && crop.top == 0 && crop.width == source.width && crop.height == source.height) {
            return source
        }
        val cropped = Bitmap.createBitmap(source, crop.left, crop.top, crop.width, crop.height)
        if (cropped !== source) source.recycle()
        return cropped
    }

    fun flipHorizontal(source: Bitmap): Bitmap {
        val matrix = Matrix().apply { postScale(-1f, 1f) }
        val flipped = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (flipped !== source) source.recycle()
        return flipped
    }

    /**
     * Renders the full edit: color grade, optional film effects, date stamp and frame.
     * Call from a background thread.
     */
    fun renderEdit(
        context: Context,
        original: Bitmap,
        item: LibraryItem,
        maxDimension: Int? = null,
        includeFrame: Boolean = true,
        includeOverlays: Boolean = true,
    ): Bitmap {
        val source = if (maxDimension != null) scaleDown(original, maxDimension) else original
        val ownsSource = source !== original
        val w = source.width
        val h = source.height
        val frame = if (includeFrame) item.frameStyle else FrameStyle.NONE
        val shortSide = min(w, h)

        val margin = when (frame) {
            FrameStyle.NONE -> 0
            FrameStyle.WHITE, FrameStyle.BLACK -> (shortSide * 0.045f).roundToInt().coerceAtLeast(2)
            FrameStyle.PAPER -> (shortSide * 0.05f).roundToInt().coerceAtLeast(2)
            FrameStyle.SPECS -> (shortSide * 0.045f).roundToInt().coerceAtLeast(2)
        }
        val bottom = when (frame) {
            FrameStyle.PAPER -> (shortSide * 0.155f).roundToInt().coerceAtLeast(24)
            FrameStyle.SPECS -> (shortSide * 0.135f).roundToInt().coerceAtLeast(24)
            else -> margin
        }
        val top = margin
        val left = margin
        val right = margin

        val outW = w + left + right
        val outH = h + top + bottom
        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val frameColor = when (frame) {
            FrameStyle.NONE -> Color.TRANSPARENT
            FrameStyle.WHITE -> 0xFFF8F5EF.toInt()
            FrameStyle.BLACK -> 0xFF0B0C0E.toInt()
            FrameStyle.PAPER -> 0xFFF0E8D8.toInt()
            FrameStyle.SPECS -> 0xFF111317.toInt()
        }
        if (frame != FrameStyle.NONE) {
            canvas.drawColor(frameColor)
        }

        val imageRect = RectF(left.toFloat(), top.toFloat(), (left + w).toFloat(), (top + h).toFloat())
        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ImageMath.buildColorMatrix(item.adjustments))
        }
        canvas.drawBitmap(source, left.toFloat(), top.toFloat(), imagePaint)

        if (includeOverlays) {
            drawFilmEffects(canvas, imageRect, item)
            if (item.dateStamp) {
                drawDateStamp(canvas, imageRect, item.metadata.capturedAt)
            }
        }

        if (frame == FrameStyle.PAPER || frame == FrameStyle.SPECS) {
            drawFrameCaption(context, canvas, frame, item, imageRect, outW, outH, bottom)
        }
        if (frame == FrameStyle.WHITE || frame == FrameStyle.PAPER) {
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(1f, shortSide * 0.0025f)
                color = 0x22000000
            }
            canvas.drawRect(imageRect, border)
        }

        if (ownsSource) source.recycle()
        return output
    }

    private fun drawFilmEffects(canvas: Canvas, rect: RectF, item: LibraryItem) {
        val a = item.adjustments
        val save = canvas.save()
        canvas.clipRect(rect)

        if (a.halation > 0.01f) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val cx = rect.left + rect.width() * 0.82f
            val cy = rect.top + rect.height() * 0.16f
            val radius = max(rect.width(), rect.height()) * 0.62f
            val warm = (a.halation * 150).roundToInt().coerceIn(0, 255)
            paint.shader = RadialGradient(
                cx,
                cy,
                radius,
                intArrayOf(
                    Color.argb(warm, 255, 142, 72),
                    Color.argb((warm * 0.35f).roundToInt(), 255, 96, 52),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP,
            )
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            canvas.drawRect(rect, paint)
        }

        if (a.grain > 0.01f) {
            val noiseSize = 128
            val noise = Bitmap.createBitmap(noiseSize, noiseSize, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(noiseSize * noiseSize)
            val random = Random(item.id.hashCode().toLong() * 31L + 7L)
            for (i in pixels.indices) {
                val v = 96 + random.nextInt(64)
                val alpha = random.nextInt(128)
                pixels[i] = Color.argb(alpha, v, v, v)
            }
            noise.setPixels(pixels, 0, noiseSize, 0, 0, noiseSize, noiseSize)
            val shader = BitmapShader(noise, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            val scale = max(1f, rect.width() / 860f)
            val matrix = Matrix().apply { setScale(scale, scale) }
            shader.setLocalMatrix(matrix)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.shader = shader
                alpha = (a.grain * 185f).roundToInt().coerceIn(0, 255)
                xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
            }
            canvas.drawRect(rect, paint)
            noise.recycle()
        }

        if (a.vignette > 0.01f) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val maxAlpha = (a.vignette * 190f).roundToInt().coerceIn(0, 255)
            val radius = max(rect.width(), rect.height()) * 0.66f
            paint.shader = RadialGradient(
                rect.centerX(),
                rect.centerY(),
                radius,
                intArrayOf(Color.TRANSPARENT, Color.argb((maxAlpha * 0.4f).roundToInt(), 0, 0, 0), Color.argb(maxAlpha, 0, 0, 0)),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(rect, paint)
        }

        canvas.restoreToCount(save)
    }

    private fun drawDateStamp(canvas: Canvas, rect: RectF, timestamp: Long) {
        val text = SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date(timestamp))
        val size = (min(rect.width(), rect.height()) * 0.034f).coerceAtLeast(11f)
        val typeface = monoFont()
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x99000000.toInt()
            textSize = size
            this.typeface = typeface
            textAlign = Paint.Align.RIGHT
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFF9E45.toInt()
            textSize = size
            this.typeface = typeface
            textAlign = Paint.Align.RIGHT
        }
        val marginX = rect.width() * 0.035f
        val baseline = rect.bottom - rect.height() * 0.035f
        canvas.drawText(text, rect.right - marginX + size * 0.06f, baseline + size * 0.06f, shadow)
        canvas.drawText(text, rect.right - marginX, baseline, paint)
    }

    private fun drawFrameCaption(
        context: Context,
        canvas: Canvas,
        frame: FrameStyle,
        item: LibraryItem,
        imageRect: RectF,
        outW: Int,
        outH: Int,
        bottom: Int,
    ) {
        val typeface = monoFont()
        val date = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(item.metadata.capturedAt))
        val left = imageRect.left
        val right = imageRect.right
        val areaTop = imageRect.bottom
        val areaHeight = outH - areaTop
        if (frame == FrameStyle.PAPER) {
            val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF3A342E.toInt()
                this.typeface = typeface
            }
            val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF776D60.toInt()
                this.typeface = typeface
            }
            val big = (bottom * 0.22f).coerceAtLeast(10f)
            val small = (bottom * 0.14f).coerceAtLeast(8f)
            dark.textSize = big
            dark.letterSpacing = 0.12f
            canvas.drawText("FRAMED", left + imageRect.width() * 0.015f, areaTop + areaHeight * 0.48f, dark)
            muted.textSize = small
            muted.textAlign = Paint.Align.RIGHT
            canvas.drawText(date.uppercase(Locale.US), right - imageRect.width() * 0.015f, areaTop + areaHeight * 0.48f, muted)
            val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x223A342E
                strokeWidth = max(1f, outW * 0.0012f)
            }
            canvas.drawLine(
                left + imageRect.width() * 0.015f,
                areaTop + areaHeight * 0.63f,
                right - imageRect.width() * 0.015f,
                areaTop + areaHeight * 0.63f,
                rule,
            )
            val caption = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF8B8072.toInt()
                textSize = small * 0.88f
                this.typeface = typeface
            }
            canvas.drawText("A STUDY IN EVERYDAY LIGHT", left + imageRect.width() * 0.015f, areaTop + areaHeight * 0.82f, caption)
        } else {
            val meta = item.metadata
            val ev = String.format(Locale.US, "%+.1f", meta.exposureEv)
            val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE9E2D4.toInt()
                this.typeface = typeface
                textSize = (bottom * 0.19f).coerceAtLeast(10f)
                letterSpacing = 0.08f
            }
            val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFB05C.toInt()
                this.typeface = typeface
                textSize = (bottom * 0.155f).coerceAtLeast(8f)
                letterSpacing = 0.05f
            }
            val pad = imageRect.width() * 0.015f
            val line1 = "${meta.lensLabel.uppercase(Locale.US)}  ·  ${meta.zoomLabel}  ·  EV $ev"
            val line2 = "FRAMED  /  $date"
            canvas.drawText(line1, left + pad, areaTop + areaHeight * 0.38f, title)
            canvas.drawText(line2, left + pad, areaTop + areaHeight * 0.7f, sub)
            val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFB05C.toInt()
                style = Paint.Style.STROKE
                strokeWidth = max(1.2f, outW * 0.002f)
            }
            val box = outW * 0.035f
            val bx = right - pad
            val by = areaTop + areaHeight * 0.53f
            canvas.drawLine(bx - box, by, bx, by, mark)
            canvas.drawLine(bx, by, bx, by - box, mark)
        }
    }

    private fun monoFont(): Typeface = monoTypeface ?: Typeface.MONOSPACE

    private var monoTypeface: Typeface? = null

    fun warmUpFonts(context: Context) {
        if (monoTypeface == null) {
            monoTypeface = try {
                ResourcesCompat.getFont(context.applicationContext, R.font.space_mono_regular)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun compressToFile(bitmap: Bitmap, file: File, quality: Int = 90): Boolean {
        file.parentFile?.mkdirs()
        return try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun saveToGallery(context: Context, bitmap: Bitmap, baseName: String): Uri? {
        val resolver = context.contentResolver
        val displayName = "$baseName.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000)
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Framed")
                values.put(MediaStore.Images.Media.IS_PENDING, 1)
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
                } ?: return null
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "Framed",
                ).apply { mkdirs() }
                val file = File(dir, displayName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
                }
                @Suppress("DEPRECATION")
                values.put(MediaStore.Images.Media.DATA, file.absolutePath)
                resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            }
        } catch (_: Exception) {
            null
        }
    }
}
