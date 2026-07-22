package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.database.VirtualFile
import com.example.ui.viewmodel.MediaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GalleryScreen(viewModel: MediaViewModel) {
    val allFiles by viewModel.allFilesList.collectAsState()
    val favorites by viewModel.favorites.collectAsState()

    val photos = remember(allFiles) {
        allFiles.filter { it.mediaType == "IMAGE" }
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Timeline, 1: Albums
    var activeViewerPhoto by remember { mutableStateOf<VirtualFile?>(null) }
    var showSlideshow by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("gallery_screen")
        ) {
            AppHeader(title = "Gallery", subtitle = "${photos.size} Photos Detected")

            // Tab Rows
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Timeline", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Albums", fontWeight = FontWeight.SemiBold) }
                )
            }

            if (photos.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.PhotoLibrary,
                    title = "Gallery is Empty",
                    description = "Take photos or import images into your explorer to display them here.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                if (selectedTab == 0) {
                    // Timeline Grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(photos) { photo ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { activeViewerPhoto = photo }
                            ) {
                                AsyncImage(
                                    model = photo.contentUrl ?: "https://picsum.photos/seed/${photo.name}/300/300",
                                    contentDescription = photo.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                // Favorite Indicator Badge
                                val isFav = favorites.any { it.filePath == photo.path }
                                if (isFav) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = "Favorite",
                                        tint = Color.Red,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Albums Grid View
                    val albums = remember(photos) {
                        photos.groupBy { File(it.path).parent ?: "Photos" }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(albums.keys.toList()) { albumName ->
                            val albumPhotos = albums[albumName] ?: emptyList()
                            val coverPhoto = albumPhotos.firstOrNull()
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedTab = 0 }, // Navigate to timeline on click
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                )
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.2f)
                                            .clip(RoundedCornerShape(16.dp))
                                    ) {
                                        AsyncImage(
                                            model = coverPhoto?.contentUrl ?: "https://picsum.photos/seed/cover/300/300",
                                            contentDescription = albumName,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = albumName.substringAfterLast("/"),
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${albumPhotos.size} items",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Fullscreen viewer dialog
    activeViewerPhoto?.let { photo ->
        var isZoomed by remember { mutableStateOf(false) }
        val isFav = favorites.any { it.filePath == photo.path }
        var showRenameDialog by remember { mutableStateOf(false) }

        Dialog(
            onDismissRequest = { activeViewerPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Photo View Space
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { isZoomed = !isZoomed },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = photo.contentUrl ?: "https://picsum.photos/seed/${photo.name}/800/800",
                            contentDescription = photo.name,
                            modifier = Modifier.fillMaxWidth(if (isZoomed) 1.5f else 1f),
                            contentScale = ContentScale.Fit
                        )
                    }

                    // Header Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeViewerPhoto = null }) {
                            Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text(
                            text = photo.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                            textAlign = TextAlign.Center
                        )
                        IconButton(onClick = { showSlideshow = true }) {
                            Icon(Icons.Outlined.PlayCircle, contentDescription = "Slideshow", tint = Color.White)
                        }
                    }

                    // Bottom Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Favorite
                        IconButton(onClick = { viewModel.toggleFavorite(photo) }) {
                            Icon(
                                imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFav) Color.Red else Color.White
                            )
                        }
                        // Hide to Vault
                        IconButton(onClick = {
                            viewModel.performImportToVault(photo)
                            activeViewerPhoto = null
                        }) {
                            Icon(Icons.Outlined.Lock, contentDescription = "Hide in Vault", tint = Color.White)
                        }
                        // Rename
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Rename", tint = Color.White)
                        }
                        // Share simulation
                        IconButton(onClick = {
                            // Simulated photo sharing action
                        }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share", tint = Color.White)
                        }
                        // Delete
                        IconButton(onClick = {
                            viewModel.performDeleteFile(photo)
                            activeViewerPhoto = null
                        }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = Color.Red)
                        }
                    }
                }
            }
        }

        // Rename dialog inside Viewer
        if (showRenameDialog) {
            var newName by remember { mutableStateOf(photo.name) }
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                title = { Text("Rename Photo") },
                text = {
                    TextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.performRenameFile(photo, newName)
                        showRenameDialog = false
                        activeViewerPhoto = null
                    }) {
                        Text("Rename")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRenameDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    // Slideshow player dialog
    if (showSlideshow && photos.isNotEmpty()) {
        var currentSlideshowIndex by remember { mutableIntStateOf(0) }
        val currentPhoto = photos[currentSlideshowIndex]

        LaunchedEffect(showSlideshow) {
            while (showSlideshow) {
                delay(3000) // Slide interval
                currentSlideshowIndex = (currentSlideshowIndex + 1) % photos.size
            }
        }

        Dialog(
            onDismissRequest = { showSlideshow = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = currentPhoto,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(1000)) togetherWith fadeOut(animationSpec = tween(1000))
                        },
                        label = "slideshowTransition"
                    ) { targetPhoto ->
                        AsyncImage(
                            model = targetPhoto.contentUrl ?: "https://picsum.photos/seed/${targetPhoto.name}/800/800",
                            contentDescription = targetPhoto.name,
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.Fit
                        )
                    }

                    // Pause / Close Slideshow Button Overlay
                    IconButton(
                        onClick = { showSlideshow = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(20.dp)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Stop Slideshow", tint = Color.White)
                    }
                }
            }
        }
    }
}

// Simple Helper class to allow easy parent retrieval
private fun File(path: String): FileHelper {
    return FileHelper(path)
}

private class FileHelper(val path: String) {
    val parent: String?
        get() {
            val idx = path.lastIndexOf("/")
            return if (idx == -1) null else path.substring(0, idx)
        }
}
