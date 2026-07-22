package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(viewModel: MediaViewModel) {
    val files by viewModel.currentFolderFiles.collectAsState()

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var folderNameInput by remember { mutableStateOf("") }

    var selectedFileForOps by remember { mutableStateOf<VirtualFile?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf("") }
    var showDetailsDialog by remember { mutableStateOf(false) }

    // Clipboard for copy / move operations
    var copySourcePath by remember { mutableStateOf<String?>(null) }
    var moveSourcePath by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    folderNameInput = ""
                    showCreateFolderDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 80.dp).testTag("fab_create_folder")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Folder", tint = Color.White)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("file_manager_screen")
        ) {
            // Header with Directory breadcrumbs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (viewModel.currentFolderDir != "root") {
                    IconButton(onClick = { viewModel.navigateUpFolder() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Up Folder")
                    }
                }
                Column {
                    Text(
                        text = "File Manager",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Path: ${viewModel.currentFolderDir}",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Clipboard Action Bar for Copy & Move
            if (copySourcePath != null || moveSourcePath != null) {
                val operationType = if (copySourcePath != null) "Copy" else "Move"
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pending $operationType operation",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row {
                            TextButton(onClick = {
                                if (copySourcePath != null) {
                                    viewModel.performCopyFile(copySourcePath!!, viewModel.currentFolderDir)
                                } else if (moveSourcePath != null) {
                                    viewModel.performMoveFile(moveSourcePath!!, viewModel.currentFolderDir)
                                }
                                copySourcePath = null
                                moveSourcePath = null
                            }) {
                                Text("Paste Here", fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = {
                                copySourcePath = null
                                moveSourcePath = null
                            }) {
                                Text("Cancel", color = Color.Red)
                            }
                        }
                    }
                }
            }

            if (files.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.FolderOpen,
                    title = "Folder is Empty",
                    description = "Press the floating button to create folders or files."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(files) { file ->
                        val icon = if (file.isDirectory) Icons.Outlined.Folder else when (file.mediaType) {
                            "IMAGE" -> Icons.Outlined.Image
                            "VIDEO" -> Icons.Outlined.Movie
                            "AUDIO" -> Icons.Outlined.MusicNote
                            "DOCUMENT" -> Icons.Outlined.Description
                            "ZIP" -> Icons.Outlined.FolderZip
                            else -> Icons.Outlined.InsertDriveFile
                        }

                        val tint = if (file.isDirectory) Color(0xFFFFB300) else when (file.mediaType) {
                            "IMAGE" -> Color(0xFF00BCD4)
                            "VIDEO" -> Color(0xFF2196F3)
                            "AUDIO" -> Color(0xFF4CAF50)
                            "DOCUMENT" -> Color(0xFFFF9800)
                            "ZIP" -> Color(0xFF9C27B0)
                            else -> MaterialTheme.colorScheme.primary
                        }

                        ListItem(
                            headlineContent = {
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = if (file.isDirectory) "Folder"
                                           else String.format("%.1f MB • %s", file.size.toDouble() / (1024 * 1024), file.mediaType),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                    )
                                )
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = file.name,
                                    tint = tint,
                                    modifier = Modifier.size(32.dp)
                                )
                            },
                            trailingContent = {
                                IconButton(onClick = { selectedFileForOps = file }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "File Options")
                                }
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                .clickable {
                                    if (file.isDirectory) {
                                        viewModel.navigateToFolder(file.path)
                                    } else {
                                        // Play track if audio
                                        if (file.mediaType == "AUDIO") {
                                            viewModel.selectTrack(file)
                                        }
                                    }
                                }
                                .testTag("file_item_${file.name}")
                        )
                    }
                }
            }
        }
    }

    // Create folder dialog
    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                TextField(
                    value = folderNameInput,
                    onValueChange = { folderNameInput = it },
                    placeholder = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("folder_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (folderNameInput.isNotBlank()) {
                            viewModel.performCreateFolder(folderNameInput)
                        }
                        showCreateFolderDialog = false
                    },
                    modifier = Modifier.testTag("create_folder_confirm")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Contextual Bottom Sheet Menu
    selectedFileForOps?.let { file ->
        ModalBottomSheet(
            onDismissRequest = { selectedFileForOps = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Rename
                ListItem(
                    headlineContent = { Text("Rename") },
                    leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    modifier = Modifier.clickable {
                        renameInput = file.name
                        showRenameDialog = true
                        selectedFileForOps = null
                    }
                )

                // Copy
                ListItem(
                    headlineContent = { Text("Copy") },
                    leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                    modifier = Modifier.clickable {
                        copySourcePath = file.path
                        moveSourcePath = null
                        selectedFileForOps = null
                    }
                )

                // Move
                ListItem(
                    headlineContent = { Text("Move") },
                    leadingContent = { Icon(Icons.Outlined.MoveUp, contentDescription = null) },
                    modifier = Modifier.clickable {
                        moveSourcePath = file.path
                        copySourcePath = null
                        selectedFileForOps = null
                    }
                )

                // Compress ZIP
                if (!file.name.endsWith(".zip")) {
                    ListItem(
                        headlineContent = { Text("Compress into ZIP") },
                        leadingContent = { Icon(Icons.Outlined.FolderZip, contentDescription = null) },
                        modifier = Modifier.clickable {
                            viewModel.performZipCompress(listOf(file.path), file.name.substringBeforeLast("."))
                            selectedFileForOps = null
                        }
                    )
                } else {
                    // Extract ZIP
                    ListItem(
                        headlineContent = { Text("Extract ZIP Contents") },
                        leadingContent = { Icon(Icons.Outlined.Unarchive, contentDescription = null) },
                        modifier = Modifier.clickable {
                            viewModel.performZipExtract(file.path)
                            selectedFileForOps = null
                        }
                    )
                }

                // File Details
                ListItem(
                    headlineContent = { Text("File Details") },
                    leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showDetailsDialog = true
                        selectedFileForOps = null
                    }
                )

                // Delete
                ListItem(
                    headlineContent = { Text("Move to Recycle Bin", color = Color.Red) },
                    leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color.Red) },
                    modifier = Modifier.clickable {
                        viewModel.performDeleteFile(file)
                        selectedFileForOps = null
                    }
                )
            }
        }
    }

    // Details Dialog
    selectedFileForOps?.let { file ->
        if (showDetailsDialog) {
            AlertDialog(
                onDismissRequest = { showDetailsDialog = false },
                title = { Text("File Details") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "Name: ${file.name}", fontWeight = FontWeight.Bold)
                        Text(text = "Path: ${file.path}")
                        Text(text = "Size: ${String.format("%.2f MB", file.size.toDouble() / (1024 * 1024))}")
                        Text(text = "Media Type: ${file.mediaType}")
                        Text(text = "Is Directory: ${file.isDirectory}")
                    }
                },
                confirmButton = {
                    Button(onClick = { showDetailsDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }

    // Rename Dialog
    selectedFileForOps?.let { file ->
        if (showRenameDialog) {
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                title = { Text("Rename File") },
                text = {
                    TextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        if (renameInput.isNotBlank()) {
                            viewModel.performRenameFile(file, renameInput)
                        }
                        showRenameDialog = false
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
}
