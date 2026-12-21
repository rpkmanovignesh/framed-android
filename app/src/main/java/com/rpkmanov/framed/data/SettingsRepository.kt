package com.rpkmanov.framed.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.framedDataStore: DataStore<Preferences> by preferencesDataStore(name = "framed_settings")

data class AppSettings(
    val loaded: Boolean = false,
    val onboardingDone: Boolean = false,
    val defaultGrid: GridStyle = GridStyle.THIRDS,
    val showLevel: Boolean = true,
    val haptics: Boolean = true,
    val coaching: CoachingMode = CoachingMode.FULL,
    val defaultLookId: String = FilmLooks.natural.id,
    val exportQuality: ExportQuality = ExportQuality.HIGH,
    val practicedLessons: Set<String> = emptySet(),
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val defaultGrid = stringPreferencesKey("default_grid")
        val showLevel = booleanPreferencesKey("show_level")
        val haptics = booleanPreferencesKey("haptics")
        val coaching = stringPreferencesKey("coaching")
        val defaultLook = stringPreferencesKey("default_look")
        val exportQuality = stringPreferencesKey("export_quality")
        val practicedLessons = stringSetPreferencesKey("practiced_lessons")
    }

    val settings: Flow<AppSettings> = context.framedDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppSettings(
                loaded = true,
                onboardingDone = prefs[Keys.onboardingDone] ?: false,
                defaultGrid = prefs[Keys.defaultGrid]?.let { value ->
                    GridStyle.entries.firstOrNull { it.name == value }
                } ?: GridStyle.THIRDS,
                showLevel = prefs[Keys.showLevel] ?: true,
                haptics = prefs[Keys.haptics] ?: true,
                coaching = prefs[Keys.coaching]?.let { value ->
                    CoachingMode.entries.firstOrNull { it.name == value }
                } ?: CoachingMode.FULL,
                defaultLookId = prefs[Keys.defaultLook]
                    ?.takeIf { id -> FilmLooks.all.any { it.id == id } }
                    ?: FilmLooks.natural.id,
                exportQuality = prefs[Keys.exportQuality]?.let { value ->
                    ExportQuality.entries.firstOrNull { it.name == value }
                } ?: ExportQuality.HIGH,
                practicedLessons = prefs[Keys.practicedLessons] ?: emptySet(),
            )
        }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setOnboardingDone(done: Boolean) {
        context.framedDataStore.edit { it[Keys.onboardingDone] = done }
    }

    suspend fun setDefaultGrid(style: GridStyle) {
        context.framedDataStore.edit { it[Keys.defaultGrid] = style.name }
    }

    suspend fun setShowLevel(show: Boolean) {
        context.framedDataStore.edit { it[Keys.showLevel] = show }
    }

    suspend fun setHaptics(enabled: Boolean) {
        context.framedDataStore.edit { it[Keys.haptics] = enabled }
    }

    suspend fun setCoaching(mode: CoachingMode) {
        context.framedDataStore.edit { it[Keys.coaching] = mode.name }
    }

    suspend fun setDefaultLook(lookId: String) {
        context.framedDataStore.edit { it[Keys.defaultLook] = lookId }
    }

    suspend fun setExportQuality(quality: ExportQuality) {
        context.framedDataStore.edit { it[Keys.exportQuality] = quality.name }
    }

    suspend fun setLessonPracticed(lessonId: String, practiced: Boolean) {
        context.framedDataStore.edit { prefs ->
            val current = prefs[Keys.practicedLessons] ?: emptySet()
            prefs[Keys.practicedLessons] = if (practiced) current + lessonId else current - lessonId
        }
    }

    suspend fun resetPracticedLessons() {
        context.framedDataStore.edit { it[Keys.practicedLessons] = emptySet() }
    }
}
