package com.rpkmanov.framed.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rpkmanov.framed.FramedApplication
import com.rpkmanov.framed.data.FilmLooks
import com.rpkmanov.framed.data.FrameStyle
import com.rpkmanov.framed.data.LibraryItem
import com.rpkmanov.framed.data.PhotoAdjustments
import com.rpkmanov.framed.media.ImageRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EditorUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val item: LibraryItem? = null,
    val bitmap: Bitmap? = null,
    val dirty: Boolean = false,
    val saving: Boolean = false,
    val exporting: Boolean = false,
    val message: String? = null,
)

class EditorViewModel(
    application: Application,
    private val itemId: String,
) : AndroidViewModel(application) {

    private val app = application as FramedApplication
    private val libraryRepository = app.libraryRepository
    private val settingsRepository = app.settingsRepository

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val item = libraryRepository.get(itemId)
            if (item == null) {
                _state.value = EditorUiState(loading = false, missing = true)
                return@launch
            }
            val bitmap = withContext(Dispatchers.IO) {
                ImageRenderer.decodeFile(libraryRepository.originalFile(item.id), 1600)
            }
            if (bitmap == null) {
                _state.value = EditorUiState(loading = false, missing = true)
            } else {
                _state.value = EditorUiState(loading = false, item = item, bitmap = bitmap)
            }
        }
    }

    fun selectLook(lookId: String) {
        val look = FilmLooks.byId(lookId)
        mutateItem { it.copy(lookId = look.id, adjustments = look.adjustments) }
    }

    fun updateAdjustments(transform: (PhotoAdjustments) -> PhotoAdjustments) {
        mutateItem { item ->
            item.copy(adjustments = transform(item.adjustments).clamped())
        }
    }

    fun resetAdjustments() {
        val look = FilmLooks.byId(_state.value.item?.lookId)
        mutateItem { it.copy(adjustments = look.adjustments) }
    }

    fun setFrame(frame: FrameStyle) {
        mutateItem { it.copy(frameStyle = frame) }
    }

    fun toggleDateStamp() {
        mutateItem { it.copy(dateStamp = !it.dateStamp) }
    }

    private fun mutateItem(transform: (LibraryItem) -> LibraryItem) {
        _state.update { state ->
            val item = state.item ?: return@update state
            state.copy(item = transform(item), dirty = true)
        }
    }

    fun save() {
        val state = _state.value
        val item = state.item ?: return
        if (state.saving || state.exporting) return
        _state.update { it.copy(saving = true, message = null) }
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    libraryRepository.updateItem(item, state.bitmap)
                }
                _state.update {
                    it.copy(item = updated, dirty = false, saving = false, message = "Saved to library")
                }
            } catch (error: Exception) {
                _state.update {
                    it.copy(saving = false, message = error.message ?: "Could not save edits")
                }
            }
        }
    }

    fun export() {
        val state = _state.value
        val item = state.item ?: return
        if (state.saving || state.exporting) return
        _state.update { it.copy(exporting = true, message = null) }
        viewModelScope.launch {
            var resultMessage = "Export failed"
            val exportQuality = settingsRepository.current().exportQuality
            val outcome = withContext(Dispatchers.IO) {
                try {
                    val updated = libraryRepository.updateItem(item, state.bitmap)
                    val original = ImageRenderer.decodeFile(
                        libraryRepository.originalFile(item.id),
                        exportQuality.maxDimension,
                    ) ?: return@withContext Result.failure(IllegalStateException("Original photo missing"))
                    val rendered = try {
                        ImageRenderer.renderEdit(
                            context = app,
                            original = original,
                            item = updated,
                            maxDimension = exportQuality.maxDimension,
                            includeFrame = true,
                            includeOverlays = true,
                        )
                    } finally {
                        original.recycle()
                    }
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    val uri = try {
                        ImageRenderer.saveToGallery(app, rendered, "FRAMED_$stamp")
                    } finally {
                        rendered.recycle()
                    }
                    if (uri == null) {
                        Result.failure(IllegalStateException("Could not save to Photos"))
                    } else {
                        Result.success(updated)
                    }
                } catch (error: Exception) {
                    Result.failure(error)
                }
            }
            outcome.onSuccess { updated ->
                resultMessage = "Exported to Photos"
                _state.update {
                    it.copy(item = updated, dirty = false, exporting = false, message = resultMessage)
                }
            }.onFailure { error ->
                resultMessage = error.message ?: "Export failed"
                _state.update { it.copy(exporting = false, message = resultMessage) }
            }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
