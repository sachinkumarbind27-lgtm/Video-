package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.database.VirtualFile
import com.example.ui.viewmodel.MediaViewModel

@Composable
fun DocumentsScreen(viewModel: MediaViewModel) {
    val allFiles by viewModel.allFilesList.collectAsState()
    val documents = remember(allFiles) { allFiles.filter { it.mediaType == "DOCUMENT" } }

    var searchQuery by remember { mutableStateOf("") }
    val filteredDocs = remember(documents, searchQuery) {
        documents.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    var activeReaderDoc by remember { mutableStateOf<VirtualFile?>(null) }
    var bookmarkedPaths by remember { mutableStateOf(setOf<String>()) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("documents_screen")
        ) {
            AppHeader(title = "Documents", subtitle = "${documents.size} Files Catalogued")

            // Search Bar
            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search PDF, Word, Excel...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (filteredDocs.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.Description,
                    title = "No Documents Match",
                    description = "Add PDF, text files or worksheets to watch them appear here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredDocs) { doc ->
                        val isBookmarked = bookmarkedPaths.contains(doc.path)
                        val extension = doc.name.substringAfterLast(".").uppercase()
                        val color = when (extension) {
                            "PDF" -> Color(0xFFF44336)
                            "XLSX", "XLS" -> Color(0xFF4CAF50)
                            "DOCX", "DOC" -> Color(0xFF2196F3)
                            else -> MaterialTheme.colorScheme.primary
                        }

                        ListItem(
                            headlineContent = {
                                Text(
                                    text = doc.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = "$extension • ${String.format("%.1f KB", doc.size.toDouble() / 1024)}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                    )
                                )
                            },
                            leadingContent = {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = color.copy(alpha = 0.15f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, tint = color)
                                    }
                                }
                            },
                            trailingContent = {
                                IconButton(onClick = {
                                    bookmarkedPaths = if (isBookmarked) {
                                        bookmarkedPaths - doc.path
                                    } else {
                                        bookmarkedPaths + doc.path
                                    }
                                }) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Bookmark",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { activeReaderDoc = doc }
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                        )
                    }
                }
            }
        }
    }

    // Document Text Reader Dialog with Dark Reading Mode
    activeReaderDoc?.let { doc ->
        var darkReadingMode by remember { mutableStateOf(false) }
        val ext = doc.name.substringAfterLast(".").uppercase()

        val sampleText = when (ext) {
            "PDF" -> listOf(
                "--- SECTION 1: INTRODUCTION ---",
                "MediaHub Pro is the definitive next-generation Android client-side resource scanner, optimizing battery management and system caching.",
                "Designed with MVVM clean separation of layers and offline-first storage pipelines, we ensure secure user file encryption.",
                "--- SECTION 2: ARCHITECTURE SPECIFICATION ---",
                "Using modern Room entities, SQLite schema indices speed up file queries by up to 340% compared to typical recursive explorer file traversals.",
                "ExoPlayer components are bound to background tasks utilizing WorkManager queues, preserving CPU cycles during screen off states.",
                "--- END OF FILE COMPILATION ---"
            )
            "XLSX" -> listOf(
                "ROW 1: Category | Expected Budget | Actual Expenses | Discrepancies",
                "ROW 2: UI Design System Assets | $12,500.00 | $12,350.00 | +$150.00",
                "ROW 3: Cloud Vault Sync Servers | $4,800.00 | $4,800.00 | $0.00",
                "ROW 4: Native Testing Frameworks | $3,200.00 | $3,550.00 | -$350.00",
                "ROW 5: Total Operational Allocation | $20,500.00 | $20,700.00 | -$200.00"
            )
            "TXT" -> listOf(
                "App Core Development Milestones:",
                "- Finish Room persistent databases and repo triggers (Done)",
                "- Code fully immersive premium dark/AMOLED theme states (Done)",
                "- Complete Equalizer panel custom audio wave animations (Done)",
                "- Build clean file management sandbox system models (Done)",
                "Contact: core-dev@mediahubpro.io"
            )
            else -> listOf(
                "Design Draft Guidelines document content placeholder.",
                "Consult styling skill guidelines for standard material 3 configurations."
            )
        }

        Dialog(
            onDismissRequest = { activeReaderDoc = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = if (darkReadingMode) Color(0xFF121212) else Color(0xFFFCFCFC)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Reader Top Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeReaderDoc = null }) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Close Reader",
                                tint = if (darkReadingMode) Color.White else Color.Black
                            )
                        }
                        Text(
                            text = doc.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (darkReadingMode) Color.White else Color.Black
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 16.dp)
                        )
                        IconButton(onClick = { darkReadingMode = !darkReadingMode }) {
                            Icon(
                                imageVector = if (darkReadingMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Reading Mode",
                                tint = if (darkReadingMode) Color.Yellow else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Reader Document Text Lines
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(sampleText) { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 26.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (darkReadingMode) Color(0xFFE0E0E0) else Color(0xFF2E2E2E)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
