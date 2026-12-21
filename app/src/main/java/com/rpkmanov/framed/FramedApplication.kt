package com.rpkmanov.framed

import android.app.Application
import com.rpkmanov.framed.data.LibraryRepository
import com.rpkmanov.framed.data.SettingsRepository
import com.rpkmanov.framed.media.ImageRenderer

class FramedApplication : Application() {

    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var libraryRepository: LibraryRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        libraryRepository = LibraryRepository(this)
        ImageRenderer.warmUpFonts(this)
    }
}
