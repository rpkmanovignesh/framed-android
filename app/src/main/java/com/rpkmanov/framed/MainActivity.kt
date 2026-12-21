package com.rpkmanov.framed

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.rpkmanov.framed.ui.AppViewModel
import com.rpkmanov.framed.ui.CameraViewModel
import com.rpkmanov.framed.ui.FramedApp
import com.rpkmanov.framed.ui.theme.FramedTheme

class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()
    private val cameraViewModel: CameraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            FramedTheme {
                FramedApp(appViewModel = appViewModel, cameraViewModel = cameraViewModel)
            }
        }
    }
}
