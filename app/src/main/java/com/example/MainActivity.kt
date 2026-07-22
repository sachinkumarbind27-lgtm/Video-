package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MediaViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MediaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(themeMode = viewModel.themeMode) {
                if (!viewModel.isOnboardingCompleted) {
                    OnboardingScreen(onFinished = { viewModel.completeOnboarding() })
                } else {
                    MainAppContent(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun MainAppContent(viewModel: MediaViewModel) {
    var activeRoute by remember { mutableStateOf("HOME") }
    // Backstack history helper
    val navigationBackstack = remember { mutableStateListOf("HOME") }

    fun navigateTo(route: String) {
        if (activeRoute != route) {
            navigationBackstack.add(route)
            activeRoute = route
        }
    }

    fun navigateBack(): Boolean {
        if (navigationBackstack.size > 1) {
            navigationBackstack.removeLast()
            activeRoute = navigationBackstack.last()
            return true
        }
        return false
    }

    // Capture standard system back presses to navigate up sandbox or back routes
    val isSandboxInChild = viewModel.currentFolderDir != "root"
    val isSubscreenActive = activeRoute != "HOME" && activeRoute != "GALLERY" && activeRoute != "MUSIC" && activeRoute != "VIDEO" && activeRoute != "SETTINGS"

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // Show Bottom Bar only for primary core screens
            val showBottomBar = activeRoute == "HOME" || activeRoute == "GALLERY" || activeRoute == "MUSIC" || activeRoute == "VIDEO" || activeRoute == "SETTINGS"
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.testTag("app_bottom_nav_bar")
                ) {
                    NavigationBarItem(
                        selected = activeRoute == "HOME",
                        onClick = { navigateTo("HOME") },
                        icon = { Icon(if (activeRoute == "HOME") Icons.Filled.Home else Icons.Outlined.Home, contentDescription = "Home") },
                        label = { Text("Home") },
                        modifier = Modifier.testTag("nav_home")
                    )
                    NavigationBarItem(
                        selected = activeRoute == "GALLERY",
                        onClick = { navigateTo("GALLERY") },
                        icon = { Icon(if (activeRoute == "GALLERY") Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary, contentDescription = "Gallery") },
                        label = { Text("Gallery") },
                        modifier = Modifier.testTag("nav_gallery")
                    )
                    NavigationBarItem(
                        selected = activeRoute == "MUSIC",
                        onClick = { navigateTo("MUSIC") },
                        icon = { Icon(if (activeRoute == "MUSIC") Icons.Filled.MusicNote else Icons.Outlined.MusicNote, contentDescription = "Music") },
                        label = { Text("Music") },
                        modifier = Modifier.testTag("nav_music")
                    )
                    NavigationBarItem(
                        selected = activeRoute == "VIDEO",
                        onClick = { navigateTo("VIDEO") },
                        icon = { Icon(if (activeRoute == "VIDEO") Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary, contentDescription = "Video") },
                        label = { Text("Video") },
                        modifier = Modifier.testTag("nav_video")
                    )
                    NavigationBarItem(
                        selected = activeRoute == "SETTINGS",
                        onClick = { navigateTo("SETTINGS") },
                        icon = { Icon(if (activeRoute == "SETTINGS") Icons.Filled.Settings else Icons.Outlined.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") },
                        modifier = Modifier.testTag("nav_settings")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Animated transitions between screen states
            AnimatedContent(
                targetState = activeRoute,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "screenTransition",
                modifier = Modifier.fillMaxSize()
            ) { route ->
                when (route) {
                    "HOME" -> HomeScreen(
                        viewModel = viewModel,
                        onNavigateToCategory = { cat -> navigateTo(cat) }
                    )
                    "GALLERY", "IMAGE" -> GalleryScreen(viewModel = viewModel)
                    "MUSIC", "AUDIO" -> MusicScreen(viewModel = viewModel)
                    "VIDEO" -> VideoScreen(viewModel = viewModel)
                    "SETTINGS" -> SettingsScreen(
                        viewModel = viewModel,
                        onNavigateToCategory = { cat -> navigateTo(cat) }
                    )
                    "CLEANER" -> CleanerScreen(viewModel = viewModel)
                    "VAULT" -> VaultScreen(viewModel = viewModel)
                    "DOCUMENTS", "DOCUMENT" -> DocumentsScreen(viewModel = viewModel)
                    "DOWNLOADS" -> DownloadsScreen(viewModel = viewModel)
                    "FILE_MANAGER" -> FileManagerScreen(viewModel = viewModel)
                    "RECYCLE_BIN" -> RecycleBinScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navigateBack() }
                    )
                }
            }

            // Floated Sticky Back Arrow on active subscreen pages
            if (isSubscreenActive) {
                IconButton(
                    onClick = { navigateBack() },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                        .size(44.dp)
                        .testTag("floating_back_btn")
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
