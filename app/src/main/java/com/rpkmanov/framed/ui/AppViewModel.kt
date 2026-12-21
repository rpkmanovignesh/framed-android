package com.rpkmanov.framed.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rpkmanov.framed.FramedApplication
import com.rpkmanov.framed.data.AppSettings
import com.rpkmanov.framed.data.CoachingMode
import com.rpkmanov.framed.data.ExportQuality
import com.rpkmanov.framed.data.GridStyle
import com.rpkmanov.framed.data.LibraryItem
import com.rpkmanov.framed.data.PhotoMetadata
import com.rpkmanov.framed.data.Pose
import com.rpkmanov.framed.media.ImageRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FramedApplication
    private val settingsRepository = app.settingsRepository
    private val libraryRepository = app.libraryRepository

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val library: StateFlow<List<LibraryItem>> = libraryRepository.items
    val libraryLoaded: StateFlow<Boolean> = libraryRepository.loaded

    private val _selectedPose = MutableStateFlow<Pose?>(null)
    val selectedPose: StateFlow<Pose?> = _selectedPose.asStateFlow()

    init {
        viewModelScope.launch { libraryRepository.load() }
    }

    fun selectPose(pose: Pose?) {
        _selectedPose.value = pose
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsRepository.setOnboardingDone(true) }
    }

    fun replayOnboarding() {
        viewModelScope.launch { settingsRepository.setOnboardingDone(false) }
    }

    fun setDefaultGrid(style: GridStyle) {
        viewModelScope.launch { settingsRepository.setDefaultGrid(style) }
    }

    fun setShowLevel(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowLevel(show) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHaptics(enabled) }
    }

    fun setCoaching(mode: CoachingMode) {
        viewModelScope.launch { settingsRepository.setCoaching(mode) }
    }

    fun setDefaultLook(lookId: String) {
        viewModelScope.launch { settingsRepository.setDefaultLook(lookId) }
    }

    fun setExportQuality(quality: ExportQuality) {
        viewModelScope.launch { settingsRepository.setExportQuality(quality) }
    }

    fun setLessonPracticed(lessonId: String, practiced: Boolean) {
        viewModelScope.launch { settingsRepository.setLessonPracticed(lessonId, practiced) }
    }

    fun resetPracticedLessons() {
        viewModelScope.launch { settingsRepository.resetPracticedLessons() }
    }

    fun toggleFavorite(item: LibraryItem) {
        viewModelScope.launch { libraryRepository.setFavorite(item, !item.favorite) }
    }

    fun deleteItem(item: LibraryItem) {
        viewModelScope.launch { libraryRepository.delete(item.id) }
    }

    fun originalFile(id: String) = libraryRepository.originalFile(id)
    fun thumbFile(id: String) = libraryRepository.thumbFile(id)

    fun importPhoto(uri: Uri, onResult: (Result<LibraryItem>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val bitmap = ImageRenderer.decodeUri(getApplication<Application>(), uri, 2560)
                        ?: return@withContext Result.failure(IllegalStateException("Could not read that image"))
                    try {
                        val metadata = PhotoMetadata(
                            lensLabel = "Library",
                            zoomLabel = "1×",
                            exposureEv = 0f,
                            capturedAt = System.currentTimeMillis(),
                            source = "import",
                        )
                        val item = libraryRepository.addFromBitmap(
                            bitmap = bitmap,
                            metadata = metadata,
                            lookId = settings.value.defaultLookId,
                            source = "import",
                        )
                        Result.success(item)
                    } finally {
                        bitmap.recycle()
                    }
                } catch (error: Exception) {
                    Result.failure(error)
                }
            }
            onResult(result)
        }
    }
}
