package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.VirtualFile
import com.example.ui.viewmodel.MediaViewModel

@Composable
fun HomeScreen(
    viewModel: MediaViewModel,
    onNavigateToCategory: (String) -> Unit
) {
    val favorites by viewModel.favorites.collectAsState()
    val recentActivities by viewModel.recentActivities.collectAsState()
    val allFiles by viewModel.allFilesList.collectAsState()

    // Calculate Storage Stats
    val totalStorageBytes = 128 * 1024 * 1024 * 1024L // 128 GB Standard Simulated Storage
    var usedBytes = 42.6 * 1024 * 1024 * 1024L // Pre-allocated system storage

    // Sum virtual files sizes
    allFiles.forEach { usedBytes += it.size }
    val freeBytes = totalStorageBytes - usedBytes
    val usedPercentage = (usedBytes.toFloat() / totalStorageBytes.toFloat())

    val formattedUsed = String.format("%.1f GB", usedBytes.toDouble() / (1024 * 1024 * 1024))
    val formattedFree = String.format("%.1f GB", freeBytes.toDouble() / (1024 * 1024 * 1024))

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("home_screen"),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // Header
            item {
                AppHeader(
                    title = "MediaHub Pro",
                    subtitle = "Ultimate Device Media Manager",
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleNotifications() },
                            modifier = Modifier.testTag("notification_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (viewModel.notificationsEnabled) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsOff,
                                contentDescription = "Toggle Notifications",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }

            // Storage Overview Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StorageCircularGraph(
                            percentage = usedPercentage,
                            innerValue = String.format("%.0f%%", usedPercentage * 100),
                            innerLabel = "Used",
                            primaryColor = MaterialTheme.colorScheme.primary,
                            secondaryColor = MaterialTheme.colorScheme.primaryContainer,
                            size = 110.dp,
                            strokeWidth = 10.dp
                        )
                        Spacer(modifier = Modifier.width(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Device Storage",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Used: $formattedUsed / 128 GB",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                                )
                            )
                            Text(
                                text = "Free: $formattedFree available",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { usedPercentage },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                        }
                    }
                }
            }

            // Quick Actions Title
            item {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            // Quick Actions Buttons Row 1
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    QuickActionButton(
                        label = "Music",
                        icon = Icons.Outlined.MusicNote,
                        color = Color(0xFF10B981), // Modern Emerald Green
                        onClick = { onNavigateToCategory("MUSIC") }
                    )
                    QuickActionButton(
                        label = "Videos",
                        icon = Icons.Outlined.VideoLibrary,
                        color = Color(0xFF0EA5E9), // Modern Sky Blue
                        onClick = { onNavigateToCategory("VIDEO") }
                    )
                    QuickActionButton(
                        label = "Photos",
                        icon = Icons.Outlined.Photo,
                        color = Color(0xFF06B6D4), // Modern Cyan
                        onClick = { onNavigateToCategory("GALLERY") }
                    )
                    QuickActionButton(
                        label = "Documents",
                        icon = Icons.Outlined.Description,
                        color = Color(0xFFF59E0B), // Modern Amber Gold
                        onClick = { onNavigateToCategory("DOCUMENTS") }
                    )
                }
            }

            // Quick Actions Buttons Row 2
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    QuickActionButton(
                        label = "Explorer",
                        icon = Icons.Outlined.Folder,
                        color = Color(0xFF8B5CF6), // Modern Violet Purple
                        onClick = { onNavigateToCategory("FILE_MANAGER") }
                    )
                    QuickActionButton(
                        label = "Vault",
                        icon = Icons.Outlined.Lock,
                        color = Color(0xFFEC4899), // Modern Cyber Rose
                        onClick = { onNavigateToCategory("VAULT") }
                    )
                    QuickActionButton(
                        label = "Downloads",
                        icon = Icons.Outlined.Download,
                        color = Color(0xFF6366F1), // Modern Indigo
                        onClick = { onNavigateToCategory("DOWNLOADS") }
                    )
                    QuickActionButton(
                        label = "Cleaner",
                        icon = Icons.Outlined.CleaningServices,
                        color = Color(0xFF14B8A6), // Modern Teal
                        onClick = { onNavigateToCategory("CLEANER") }
                    )
                }
            }

            // Favorites Horizontal Grid
            if (favorites.isNotEmpty()) {
                item {
                    Text(
                        text = "Favorite Files",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                item {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(favorites) { fav ->
                            val icon = when (fav.mediaType) {
                                "IMAGE" -> Icons.Outlined.Image
                                "VIDEO" -> Icons.Outlined.Movie
                                "AUDIO" -> Icons.Outlined.MusicNote
                                "DOCUMENT" -> Icons.Outlined.Description
                                else -> Icons.Outlined.InsertDriveFile
                            }
                            val tint = when (fav.mediaType) {
                                "IMAGE" -> Color(0xFF06B6D4)
                                "VIDEO" -> Color(0xFF0EA5E9)
                                "AUDIO" -> Color(0xFF10B981)
                                "DOCUMENT" -> Color(0xFFF59E0B)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(130.dp)
                                    .clickable {
                                        // Play track or open screen
                                        if (fav.mediaType == "AUDIO") {
                                            viewModel.selectTrack(
                                                VirtualFile(
                                                    path = fav.filePath,
                                                    name = fav.name,
                                                    parentPath = "",
                                                    isDirectory = false,
                                                    size = fav.size,
                                                    mediaType = "AUDIO"
                                                )
                                            )
                                            onNavigateToCategory("MUSIC")
                                        } else {
                                            onNavigateToCategory(fav.mediaType)
                                        }
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = fav.name,
                                        tint = tint,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = fav.name,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                    Text(
                                        text = fav.mediaType,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent activity list
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Activity",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    if (recentActivities.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearRecentActivities() }) {
                            Text("Clear")
                        }
                    }
                }
            }

            if (recentActivities.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.HistoryToggleOff,
                        title = "No Recent Activities",
                        description = "Opened files and downloads will show up here."
                    )
                }
            } else {
                items(recentActivities.take(10)) { act ->
                    val icon = when (act.mediaType) {
                        "IMAGE" -> Icons.Outlined.Image
                        "VIDEO" -> Icons.Outlined.Movie
                        "AUDIO" -> Icons.Outlined.MusicNote
                        "DOCUMENT" -> Icons.Outlined.Description
                        else -> Icons.Outlined.InsertDriveFile
                    }
                    val actionLabel = when (act.actionType) {
                        "OPENED" -> "Opened"
                        "DOWNLOADED" -> "Downloaded"
                        "DELETED" -> "Deleted"
                        "SHARED" -> "Shared"
                        else -> "Accessed"
                    }
                    ListItem(
                        headlineContent = {
                            Text(
                                text = act.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        supportingContent = {
                            Text(
                                text = "$actionLabel • ${act.mediaType}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }
        }
    }
}
