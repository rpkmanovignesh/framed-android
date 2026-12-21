package com.rpkmanov.framed.data

import android.content.Context
import android.graphics.Bitmap
import com.rpkmanov.framed.media.ImageRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID

class LibraryRepository(context: Context) {

    private val appContext = context.applicationContext
    private val root = File(appContext.filesDir, "library")
    private val _items = MutableStateFlow<List<LibraryItem>>(emptyList())
    val items: StateFlow<List<LibraryItem>> = _items.asStateFlow()
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private fun dirFor(id: String) = File(root, id)
    private fun metaFile(id: String) = File(dirFor(id), "item.json")
    fun originalFile(id: String): File = File(dirFor(id), "original.jpg")
    fun thumbFile(id: String): File = File(dirFor(id), "thumb.jpg")

    suspend fun load() = withContext(Dispatchers.IO) {
        ImageRenderer.warmUpFonts(appContext)
        root.mkdirs()
        val parsed = root.listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { dir ->
                val file = File(dir, "item.json")
                if (!file.exists()) return@mapNotNull null
                try {
                    decodeItem(JSONObject(file.readText()))
                } catch (_: Exception) {
                    null
                }
            }
            ?.sortedByDescending { it.createdAt }
            ?: emptyList()
        _items.value = parsed
        _loaded.value = true
    }

    suspend fun addFromBitmap(
        bitmap: Bitmap,
        metadata: PhotoMetadata,
        lookId: String,
        source: String,
    ): LibraryItem = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val id = "F${now.toString(36)}${UUID.randomUUID().toString().take(6)}"
        val dir = dirFor(id).apply { mkdirs() }
        val original = File(dir, "original.jpg")
        if (!ImageRenderer.compressToFile(bitmap, original, quality = 93)) {
            throw IllegalStateException("Could not store photo")
        }
        val look = FilmLooks.byId(lookId)
        val item = LibraryItem(
            id = id,
            createdAt = now,
            updatedAt = now,
            lookId = look.id,
            adjustments = look.adjustments,
            frameStyle = FrameStyle.NONE,
            dateStamp = false,
            favorite = false,
            metadata = metadata.copy(
                width = bitmap.width,
                height = bitmap.height,
                source = source,
            ),
        )
        writeMeta(item)
        renderThumb(item, bitmap)
        publish(insert = item)
        item
    }

    suspend fun updateItem(item: LibraryItem, previewBitmap: Bitmap? = null): LibraryItem =
        withContext(Dispatchers.IO) {
            val updated = item.copy(updatedAt = System.currentTimeMillis())
            writeMeta(updated)
            val bitmap = previewBitmap ?: ImageRenderer.decodeFile(originalFile(updated.id), 1280)
            try {
                if (bitmap != null) {
                    renderThumb(updated, bitmap)
                }
            } finally {
                if (previewBitmap == null) bitmap?.recycle()
            }
            publish(update = updated)
            updated
        }

    suspend fun setFavorite(item: LibraryItem, favorite: Boolean): LibraryItem =
        withContext(Dispatchers.IO) {
            if (item.favorite == favorite) return@withContext item
            val updated = item.copy(favorite = favorite, updatedAt = System.currentTimeMillis())
            writeMeta(updated)
            publish(update = updated)
            updated
        }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        dirFor(id).deleteRecursively()
        _items.value = _items.value.filterNot { it.id == id }
    }

    fun cached(id: String): LibraryItem? = _items.value.firstOrNull { it.id == id }

    suspend fun get(id: String): LibraryItem? = withContext(Dispatchers.IO) {
        _items.value.firstOrNull { it.id == id } ?: run {
            val file = metaFile(id)
            if (!file.exists()) null else try {
                decodeItem(JSONObject(file.readText()))
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun publish(insert: LibraryItem? = null, update: LibraryItem? = null) {
        val current = _items.value
        val next = when {
            insert != null -> listOf(insert) + current
            update != null -> current.map { if (it.id == update.id) update else it }
            else -> current
        }.sortedByDescending { it.createdAt }
        _items.value = next
    }

    private fun renderThumb(item: LibraryItem, source: Bitmap) {
        val thumb = ImageRenderer.renderEdit(
            context = appContext,
            original = source,
            item = item,
            maxDimension = 560,
            includeFrame = true,
            includeOverlays = true,
        )
        try {
            ImageRenderer.compressToFile(thumb, thumbFile(item.id), quality = 86)
        } finally {
            thumb.recycle()
        }
    }

    private fun writeMeta(item: LibraryItem) {
        val dir = dirFor(item.id).apply { mkdirs() }
        val target = File(dir, "item.json")
        val temp = File(dir, "item.json.tmp")
        temp.writeText(encodeItem(item).toString())
        if (!temp.renameTo(target)) {
            target.writeText(temp.readText())
            temp.delete()
        }
    }

    private fun encodeItem(item: LibraryItem): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("createdAt", item.createdAt)
        put("updatedAt", item.updatedAt)
        put("lookId", item.lookId)
        put("frameStyle", item.frameStyle.name)
        put("dateStamp", item.dateStamp)
        put("favorite", item.favorite)
        put("adjustments", JSONObject().apply {
            val a = item.adjustments
            put("exposure", a.exposure.toDouble())
            put("contrast", a.contrast.toDouble())
            put("saturation", a.saturation.toDouble())
            put("temperature", a.temperature.toDouble())
            put("tint", a.tint.toDouble())
            put("fade", a.fade.toDouble())
            put("grain", a.grain.toDouble())
            put("vignette", a.vignette.toDouble())
            put("halation", a.halation.toDouble())
        })
        put("metadata", JSONObject().apply {
            val m = item.metadata
            put("lensLabel", m.lensLabel)
            put("zoomLabel", m.zoomLabel)
            put("exposureEv", m.exposureEv.toDouble())
            put("flashUsed", m.flashUsed)
            put("capturedAt", m.capturedAt)
            put("width", m.width)
            put("height", m.height)
            put("source", m.source)
        })
    }

    private fun decodeItem(json: JSONObject): LibraryItem {
        val a = json.optJSONObject("adjustments")
        val m = json.optJSONObject("metadata")
        val lookId = json.optString("lookId", FilmLooks.natural.id)
        val adjustments = if (a != null) {
            PhotoAdjustments(
                exposure = a.optDouble("exposure", 0.0).toFloat(),
                contrast = a.optDouble("contrast", 0.0).toFloat(),
                saturation = a.optDouble("saturation", 0.0).toFloat(),
                temperature = a.optDouble("temperature", 0.0).toFloat(),
                tint = a.optDouble("tint", 0.0).toFloat(),
                fade = a.optDouble("fade", 0.0).toFloat(),
                grain = a.optDouble("grain", 0.0).toFloat(),
                vignette = a.optDouble("vignette", 0.0).toFloat(),
                halation = a.optDouble("halation", 0.0).toFloat(),
            ).clamped()
        } else {
            FilmLooks.byId(lookId).adjustments
        }
        return LibraryItem(
            id = json.getString("id"),
            createdAt = json.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = json.optLong("updatedAt", System.currentTimeMillis()),
            lookId = lookId,
            adjustments = adjustments,
            frameStyle = FrameStyle.entries.firstOrNull { it.name == json.optString("frameStyle") } ?: FrameStyle.NONE,
            dateStamp = json.optBoolean("dateStamp", false),
            favorite = json.optBoolean("favorite", false),
            metadata = PhotoMetadata(
                lensLabel = m?.optString("lensLabel", "26 mm") ?: "26 mm",
                zoomLabel = m?.optString("zoomLabel", "1×") ?: "1×",
                exposureEv = m?.optDouble("exposureEv", 0.0)?.toFloat() ?: 0f,
                flashUsed = m?.optBoolean("flashUsed", false) ?: false,
                capturedAt = m?.optLong("capturedAt", json.optLong("createdAt", System.currentTimeMillis()))
                    ?: json.optLong("createdAt", System.currentTimeMillis()),
                width = m?.optInt("width", 0) ?: 0,
                height = m?.optInt("height", 0) ?: 0,
                source = m?.optString("source", "camera") ?: "camera",
            ),
        )
    }
}
