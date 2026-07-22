package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.InsertDriveFile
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
import com.example.data.database.VirtualFile
import com.example.ui.viewmodel.MediaViewModel

@Composable
fun FavoritesScreen(
    viewModel: MediaViewModel,
    onNavigateToCategory: (String) -> Unit
) {
    val favorites by viewModel.favorites.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("favorites_screen")
        ) {
            AppHeader(title = "Favorites", subtitle = "${favorites.size} Starred Files")

            if (favorites.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = "No Favorites Starred",
                    description = "Mark pictures, videos or document files as favorites to display them inside this window."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(favorites) { fav ->
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = fav.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = "${fav.mediaType} • ${String.format("%.1f MB", fav.size.toDouble() / (1024 * 1024))}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                                )
                            },
                            leadingContent = {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            },
                            trailingContent = {
                                IconButton(onClick = {
                                    viewModel.toggleFavorite(
                                        VirtualFile(
                                            path = fav.filePath,
                                            name = fav.name,
                                            parentPath = "",
                                            isDirectory = false,
                                            size = fav.size,
                                            mediaType = fav.mediaType
                                        )
                                    )
                                }) {
                                    Icon(Icons.Filled.Favorite, contentDescription = "Unstar", tint = Color.Red)
                                }
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                                .clickable {
                                    // Navigate to specific player or tab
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
                                    }
                                    onNavigateToCategory(fav.mediaType)
                                }
                        )
                    }
                }
            }
        }
    }
}
