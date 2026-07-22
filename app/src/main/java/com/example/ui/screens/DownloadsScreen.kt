package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.VirtualFile
import com.example.ui.viewmodel.MediaViewModel

@Composable
fun DownloadsScreen(viewModel: MediaViewModel) {
    val allFiles by viewModel.allFilesList.collectAsState()

    // Filter files containing "Downloads" in parentPath
    val downloads = remember(allFiles) {
        allFiles.filter { it.parentPath == "root/Downloads" || it.mediaType == "DOWNLOAD" }
    }

    // Categories definition
    val categories = listOf("All", "Images", "Videos", "Music", "Documents", "APKs", "ZIPs")
    var activeCategory by remember { mutableStateOf("All") }

    val filteredDownloads = remember(downloads, activeCategory) {
        when (activeCategory) {
            "All" -> downloads
            "Images" -> downloads.filter { it.mediaType == "IMAGE" }
            "Videos" -> downloads.filter { it.mediaType == "VIDEO" }
            "Music" -> downloads.filter { it.mediaType == "AUDIO" }
            "Documents" -> downloads.filter { it.mediaType == "DOCUMENT" }
            "APKs" -> downloads.filter { it.name.endsWith(".apk", ignoreCase = true) }
            "ZIPs" -> downloads.filter { it.name.endsWith(".zip", ignoreCase = true) || it.mediaType == "ZIP" }
            else -> downloads
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("downloads_screen")
        ) {
            AppHeader(title = "Downloads Manager", subtitle = "${downloads.size} Downloaded Files")

            // Scrollable Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.take(4).forEach { cat ->
                    FilterChip(
                        selected = activeCategory == cat,
                        onClick = { activeCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.drop(4).forEach { cat ->
                    FilterChip(
                        selected = activeCategory == cat,
                        onClick = { activeCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            if (filteredDownloads.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.CloudDownload,
                    title = "No Files in Category",
                    description = "Downloaded files of style $activeCategory will populate here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredDownloads) { file ->
                        val icon = when {
                            file.name.endsWith(".apk") -> Icons.Outlined.Android
                            file.name.endsWith(".zip") -> Icons.Outlined.FolderZip
                            file.mediaType == "IMAGE" -> Icons.Outlined.Image
                            file.mediaType == "VIDEO" -> Icons.Outlined.Movie
                            file.mediaType == "AUDIO" -> Icons.Outlined.MusicNote
                            else -> Icons.Outlined.InsertDriveFile
                        }

                        val tint = when {
                            file.name.endsWith(".apk") -> Color(0xFF4CAF50)
                            file.name.endsWith(".zip") -> Color(0xFF9C27B0)
                            file.mediaType == "IMAGE" -> Color(0xFF00BCD4)
                            file.mediaType == "VIDEO" -> Color(0xFF2196F3)
                            file.mediaType == "AUDIO" -> Color(0xFFE91E63)
                            else -> MaterialTheme.colorScheme.primary
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tint.copy(alpha = 0.15f),
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(imageVector = icon, contentDescription = null, tint = tint)
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = String.format("%.1f MB", file.size.toDouble() / (1024 * 1024)),
                                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary)
                                        )
                                        Text(
                                            text = "• Completed",
                                            style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.toggleFavorite(file) }) {
                                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = "Favorite")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
