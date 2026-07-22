package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CleanerScreen(viewModel: MediaViewModel) {
    val allFiles by viewModel.allFilesList.collectAsState()

    var isScanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableFloatStateOf(0f) }
    var showResults by remember { mutableStateOf(false) }

    var duplicatePhotos by remember { mutableStateOf<Map<String, List<VirtualFile>>>(emptyMap()) }
    var emptyFolders by remember { mutableStateOf<List<VirtualFile>>(emptyList()) }
    var largeFiles by remember { mutableStateOf<List<VirtualFile>>(emptyList()) }
    var junkCacheBytes by remember { mutableLongStateOf(1450000000L) } // 1.45 GB Simulated

    val coroutineScope = rememberCoroutineScope()

    // Trigger full analysis
    fun triggerScan() {
        isScanning = true
        scanProgress = 0f
        showResults = false
        coroutineScope.launch {
            while (scanProgress < 1.0f) {
                delay(80)
                scanProgress += 0.05f
            }
            // Fetch duplicate, empty, and large file info
            val files = allFiles.filter { !it.isDirectory }
            duplicatePhotos = files.groupBy { "${it.name}_${it.size}" }.filter { it.value.size > 1 }
            emptyFolders = allFiles.filter { it.isDirectory }.filter { folder ->
                allFiles.none { it.parentPath == folder.path }
            }
            largeFiles = files.filter { it.size > 10 * 1024 * 1024 } // >10MB

            isScanning = false
            showResults = true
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
                .testTag("cleaner_screen")
        ) {
            AppHeader(title = "Smart Cleaner", subtitle = "Optimize Device Storage")

            if (!showResults && !isScanning) {
                // Initial scan dashboard screen
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = "Cleaner Logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(110.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "System Deep Scan",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Deep search for Duplicate pictures, Large videos, Cache dumps, Empty folders and residual files.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        ),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                    Button(
                        onClick = { triggerScan() },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("clean_scan_btn")
                    ) {
                        Text("Start Scan", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }

            if (isScanning) {
                // Scanning Progress Bar State
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        progress = { scanProgress },
                        modifier = Modifier.size(100.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 8.dp,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = String.format("Scanning System Storage... %d%%", (scanProgress * 100).toInt()),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Checking database index signatures...",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                    )
                }
            }

            if (showResults) {
                // Scan Results screen list
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Junk Cache Card Header
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Temporary System Junk Cache",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = if (junkCacheBytes > 0) String.format("Size: %.2f GB of useless dump logs", junkCacheBytes.toDouble() / (1024 * 1024 * 1024))
                                               else "System fully Optimized!",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = if (junkCacheBytes > 0) MaterialTheme.colorScheme.primary else Color.Gray,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                                if (junkCacheBytes > 0) {
                                    Button(
                                        onClick = {
                                            viewModel.performEmptyJunkCache()
                                            junkCacheBytes = 0L
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text("Clean")
                                    }
                                } else {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Clean", tint = Color(0xFF4CAF50), modifier = Modifier.size(32.dp))
                                }
                            }
                        }
                    }

                    // Duplicate Files Section
                    if (duplicatePhotos.isNotEmpty()) {
                        item {
                            Text(
                                text = "Duplicate Media Groups (${duplicatePhotos.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        items(duplicatePhotos.keys.toList()) { groupKey ->
                            val dupFiles = duplicatePhotos[groupKey] ?: emptyList()
                            val firstFile = dupFiles.first()

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.FilterNone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = firstFile.name,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${dupFiles.size} duplicate copies • ${String.format("%.1f MB", firstFile.size.toDouble() / (1024 * 1024))}",
                                                style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    // List copies
                                    dupFiles.drop(1).forEach { dup ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = dup.path,
                                                style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = {
                                                    viewModel.performDeleteFile(dup)
                                                    // Trigger manual updates in results
                                                    coroutineScope.launch {
                                                        delay(300)
                                                        triggerScan()
                                                    }
                                                }
                                            ) {
                                                Text("Delete Copy", color = Color.Red, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Empty Folders Detector
                    if (emptyFolders.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Empty Folders (${emptyFolders.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                TextButton(onClick = {
                                    viewModel.performDeleteEmptyFolders(emptyFolders)
                                    emptyFolders = emptyList()
                                }) {
                                    Text("Purge All", color = Color.Red)
                                }
                            }
                        }

                        items(emptyFolders) { folder ->
                            ListItem(
                                headlineContent = { Text(folder.name, fontWeight = FontWeight.Bold) },
                                supportingContent = { Text(folder.path, color = Color.Gray, fontSize = 11.sp, maxLines = 1) },
                                leadingContent = { Icon(Icons.Outlined.Folder, contentDescription = null, tint = Color.Gray) },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                            )
                        }
                    }

                    // Large Files Tracking List
                    if (largeFiles.isNotEmpty()) {
                        item {
                            Text(
                                text = "Large Files (>10MB)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        items(largeFiles) { file ->
                            val icon = when (file.mediaType) {
                                "VIDEO" -> Icons.Outlined.Movie
                                "ZIP" -> Icons.Outlined.FolderZip
                                else -> Icons.Outlined.InsertDriveFile
                            }

                            ListItem(
                                headlineContent = { Text(file.name, fontWeight = FontWeight.SemiBold) },
                                supportingContent = { Text(file.path, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                trailingContent = {
                                    Text(
                                        text = String.format("%.0f MB", file.size.toDouble() / (1024 * 1024)),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Red
                                    )
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                            )
                        }
                    }

                    // Scan Again button at bottom
                    item {
                        Button(
                            onClick = { triggerScan() },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Text("Re-Scan System", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
