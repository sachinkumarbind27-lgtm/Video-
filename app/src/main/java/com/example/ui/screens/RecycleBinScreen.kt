package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Restore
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
import com.example.data.database.RecycleBinItem
import com.example.ui.viewmodel.MediaViewModel

@Composable
fun RecycleBinScreen(
    viewModel: MediaViewModel,
    onNavigateBack: () -> Unit
) {
    val recycledItems by viewModel.recycleBinItems.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("recycle_bin_screen")
        ) {
            AppHeader(
                title = "Recycle Bin",
                subtitle = "Items are kept for 30 days before purge",
                actions = {
                    if (recycledItems.isNotEmpty()) {
                        IconButton(onClick = { viewModel.performClearAllRecycleBin() }) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = "Empty Bin", tint = Color.Red)
                        }
                    }
                }
            )

            if (recycledItems.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Delete,
                    title = "Recycle Bin is Empty",
                    description = "Files deleted inside the app stay here for 30 days for easy recovery."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(recycledItems) { item ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Deleted • ${item.mediaType}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                                    )
                                }
                                Row {
                                    IconButton(onClick = { viewModel.performRestoreRecycled(item) }) {
                                        Icon(Icons.Outlined.Restore, contentDescription = "Restore", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { viewModel.performPermanentlyDeleteRecycled(item) }) {
                                        Icon(Icons.Outlined.DeleteForever, contentDescription = "Purge", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
