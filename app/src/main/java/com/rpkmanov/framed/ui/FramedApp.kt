package com.rpkmanov.framed.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rpkmanov.framed.data.LearnContent
import com.rpkmanov.framed.ui.components.FramedMark
import com.rpkmanov.framed.ui.components.LoadingView
import com.rpkmanov.framed.ui.screens.CameraScreen
import com.rpkmanov.framed.ui.screens.EditorScreen
import com.rpkmanov.framed.ui.screens.LearnScreen
import com.rpkmanov.framed.ui.screens.LessonDetailScreen
import com.rpkmanov.framed.ui.screens.LibraryScreen
import com.rpkmanov.framed.ui.screens.OnboardingScreen
import com.rpkmanov.framed.ui.screens.PoseDetailScreen
import com.rpkmanov.framed.ui.screens.SettingsScreen
import com.rpkmanov.framed.ui.theme.Amber
import com.rpkmanov.framed.ui.theme.Ink
import com.rpkmanov.framed.ui.theme.Line
import com.rpkmanov.framed.ui.theme.Muted
import com.rpkmanov.framed.ui.theme.Paper
import com.rpkmanov.framed.ui.theme.Surface

private const val ROUTE_CAMERA = "camera"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_GUIDES = "guides"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_EDITOR = "editor/{itemId}"
private const val ROUTE_LESSON = "lesson/{lessonId}"
private const val ROUTE_POSE = "pose/{poseId}"

private val mainRoutes = setOf(ROUTE_CAMERA, ROUTE_LIBRARY, ROUTE_GUIDES, ROUTE_SETTINGS)

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomDestinations = listOf(
    BottomDestination(ROUTE_CAMERA, "Camera", Icons.Rounded.CameraAlt),
    BottomDestination(ROUTE_LIBRARY, "Library", Icons.Rounded.PhotoLibrary),
    BottomDestination(ROUTE_GUIDES, "Guides", Icons.Rounded.Explore),
    BottomDestination(ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings),
)

@Composable
fun FramedApp(
    appViewModel: AppViewModel,
    cameraViewModel: CameraViewModel,
) {
    val settings by appViewModel.settings.collectAsStateWithLifecycle()

    when {
        !settings.loaded -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Ink),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FramedMark(modifier = Modifier.size(54.dp))
                    Spacer(Modifier.height(14.dp))
                    LoadingView(label = "Preparing darkroom")
                }
            }
        }

        !settings.onboardingDone -> {
            OnboardingScreen(onDone = appViewModel::completeOnboarding)
        }

        else -> {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route
            val showBottomBar = currentRoute in mainRoutes

            val navigateTab: (String) -> Unit = { route ->
                if (route != currentRoute) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

            Scaffold(
                containerColor = Ink,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showBottomBar) {
                        FramedBottomBar(
                            currentRoute = currentRoute,
                            onSelect = navigateTab,
                        )
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_CAMERA,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding()
                        .then(if (showBottomBar) Modifier else Modifier.navigationBarsPadding()),
                ) {
                    composable(ROUTE_CAMERA) {
                        CameraScreen(
                            cameraVm = cameraViewModel,
                            appVm = appViewModel,
                            onOpenEditor = { itemId -> navController.navigate("editor/$itemId") },
                            onOpenLibrary = { navigateTab(ROUTE_LIBRARY) },
                        )
                    }
                    composable(ROUTE_LIBRARY) {
                        LibraryScreen(
                            appVm = appViewModel,
                            onOpenEditor = { itemId -> navController.navigate("editor/$itemId") },
                            onOpenCamera = { navigateTab(ROUTE_CAMERA) },
                        )
                    }
                    composable(ROUTE_GUIDES) {
                        LearnScreen(
                            appVm = appViewModel,
                            onOpenLesson = { lessonId -> navController.navigate("lesson/$lessonId") },
                            onOpenPose = { poseId -> navController.navigate("pose/$poseId") },
                        )
                    }
                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            appVm = appViewModel,
                            onReplayOnboarding = appViewModel::replayOnboarding,
                        )
                    }
                    composable(ROUTE_EDITOR) { entry ->
                        val itemId = entry.arguments?.getString("itemId").orEmpty()
                        val app = LocalContext.current.applicationContext as Application
                        val editorViewModel: EditorViewModel = viewModel(
                            key = "editor-$itemId",
                            factory = viewModelFactory {
                                initializer {
                                    EditorViewModel(app, itemId)
                                }
                            },
                        )
                        EditorScreen(
                            viewModel = editorViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(ROUTE_LESSON) { entry ->
                        val lessonId = entry.arguments?.getString("lessonId").orEmpty()
                        LessonDetailScreen(
                            appVm = appViewModel,
                            lessonId = lessonId,
                            onBack = { navController.popBackStack() },
                            onTryCamera = { navigateTab(ROUTE_CAMERA) },
                        )
                    }
                    composable(ROUTE_POSE) { entry ->
                        val poseId = entry.arguments?.getString("poseId").orEmpty()
                        PoseDetailScreen(
                            poseId = poseId,
                            onBack = { navController.popBackStack() },
                            onUsePose = { id ->
                                appViewModel.selectPose(LearnContent.pose(id))
                                navigateTab(ROUTE_CAMERA)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FramedBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Line),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bottomDestinations.forEach { destination ->
                val selected = currentRoute == destination.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) Amber.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable(role = Role.Tab) { onSelect(destination.route) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.label,
                        tint = if (selected) Amber else Muted,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = destination.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (selected) Amber else Muted,
                    )
                }
            }
        }
    }
}
