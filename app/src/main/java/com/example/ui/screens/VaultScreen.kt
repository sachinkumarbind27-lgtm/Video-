package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.VaultItem
import com.example.data.database.VirtualFile
import com.example.ui.viewmodel.MediaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VaultScreen(viewModel: MediaViewModel) {
    val vaultItems by viewModel.vaultItems.collectAsState()
    val allFiles by viewModel.allFilesList.collectAsState()

    var enteredPin by remember { mutableStateOf("") }
    var setupStep by remember { mutableIntStateOf(0) } // 0: Normal lock, 1: Create PIN first, 2: Confirm PIN
    var firstPinInput by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showImportPicker by remember { mutableStateOf(false) }

    // Init state based on whether PIN exists
    LaunchedEffect(viewModel.vaultPin) {
        if (viewModel.vaultPin == null) {
            setupStep = 1
        } else {
            setupStep = 0
        }
    }

    if (viewModel.isVaultLocked) {
        // Locked Screen: Dynamic numeric keypad
        val headingText = when (setupStep) {
            1 -> "Create Secure Vault PIN"
            2 -> "Confirm Secure PIN"
            else -> "Vault Encrypted Lock"
        }
        val subHeadingText = when (setupStep) {
            1 -> "Set a 4-digit numeric code to protect your files"
            2 -> "Type the 4-digit code again to verify"
            else -> "Enter 4-digit PIN to decrypt Private Vault"
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
                    .testTag("vault_lock_screen"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Lock Icon
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Lock Logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = headingText,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subHeadingText,
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray),
                        textAlign = TextAlign.Center
                    )
                }

                // 4 dots PIN indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        val filled = enteredPin.length > idx
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)
                                )
                        )
                    }
                }

                // Error message
                Box(modifier = Modifier.height(24.dp)) {
                    if (errorMessage != null) {
                        Text(text = errorMessage!!, color = Color.Red, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Keypad layout
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val keys = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("FINGER", "0", "DEL")
                    )

                    keys.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { key ->
                                if (key == "FINGER") {
                                    // Simulated Biometric Check
                                    IconButton(
                                        onClick = {
                                            if (viewModel.vaultPin != null) {
                                                coroutineScope.launch {
                                                    errorMessage = "Scanning fingerprint..."
                                                    delay(1000)
                                                    viewModel.checkVaultPin(viewModel.vaultPin!!) // Auto-unlock
                                                    errorMessage = null
                                                }
                                            } else {
                                                errorMessage = "Configure PIN first!"
                                            }
                                        },
                                        modifier = Modifier.size(68.dp)
                                    ) {
                                        Icon(Icons.Default.Fingerprint, contentDescription = "Biometrics", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                                    }
                                } else if (key == "DEL") {
                                    IconButton(
                                        onClick = { if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1) },
                                        modifier = Modifier.size(68.dp)
                                    ) {
                                        Icon(Icons.Default.Backspace, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onBackground)
                                    }
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clickable {
                                                if (enteredPin.length < 4) {
                                                    enteredPin += key
                                                    if (enteredPin.length == 4) {
                                                        // Complete input check
                                                        handlePinComplete(
                                                            input = enteredPin,
                                                            currentStep = setupStep,
                                                            onReset = { enteredPin = "" },
                                                            onSetStep = { setupStep = it },
                                                            onSetFirstInput = { firstPinInput = it },
                                                            onSavePin = { viewModel.saveVaultPin(it) },
                                                            onCheckPin = { viewModel.checkVaultPin(it) },
                                                            onSetError = { errorMessage = it },
                                                            firstInput = firstPinInput,
                                                            correctPin = viewModel.vaultPin
                                                        )
                                                    }
                                                }
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Text(text = key, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Unlocked State Screen
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    text = { Text("Hide File") },
                    icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    onClick = { showImportPicker = true },
                    modifier = Modifier.padding(bottom = 80.dp).testTag("fab_hide_file")
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("vault_unlocked_screen")
            ) {
                // Header inside Vault
                AppHeader(
                    title = "Private Vault",
                    subtitle = "${vaultItems.size} Encrypted Items",
                    actions = {
                        IconButton(onClick = { viewModel.lockVault() }) {
                            Icon(Icons.Default.LockOpen, contentDescription = "Lock Vault", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                )

                if (vaultItems.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.NoEncryption,
                        title = "Vault is Empty",
                        description = "Move confidential photos, videos or documents here to lock them behind your PIN."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(vaultItems) { item ->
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
                                            text = "Encrypted • ${item.mediaType}",
                                            style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { viewModel.performRestoreFromVault(item) }) {
                                            Icon(Icons.Outlined.Restore, contentDescription = "Restore File", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { viewModel.performPermanentlyDeleteVault(item) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "Delete Permanent", tint = Color.Red)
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

    // Import file picker from general files list
    if (showImportPicker) {
        val photosAndDocs = remember(allFiles) {
            allFiles.filter { (it.mediaType == "IMAGE" || it.mediaType == "DOCUMENT" || it.mediaType == "VIDEO" || it.mediaType == "AUDIO") && !it.isDirectory }
        }

        AlertDialog(
            onDismissRequest = { showImportPicker = false },
            title = { Text("Encrypt and Hide File") },
            text = {
                Column {
                    Text("Select a file from system folder structure to encrypt:")
                    Spacer(modifier = Modifier.height(12.dp))
                    if (photosAndDocs.isEmpty()) {
                        Text("No eligible public files to hide.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(250.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(photosAndDocs) { file ->
                                Card(
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.performImportToVault(file)
                                            showImportPicker = false
                                        },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                ) {
                                    Box(modifier = Modifier.padding(12.dp)) {
                                        Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImportPicker = false }) {
                    Text("Close")
                }
            }
        )
    }
}

// Keypad controller logic helper
private fun handlePinComplete(
    input: String,
    currentStep: Int,
    onReset: () -> Unit,
    onSetStep: (Int) -> Unit,
    onSetFirstInput: (String) -> Unit,
    onSavePin: (String) -> Unit,
    onCheckPin: (String) -> Boolean,
    onSetError: (String?) -> Unit,
    firstInput: String,
    correctPin: String?
) {
    onReset()
    when (currentStep) {
        1 -> {
            onSetFirstInput(input)
            onSetStep(2)
            onSetError(null)
        }
        2 -> {
            if (input == firstInput) {
                onSavePin(input)
                onSetStep(0)
                onSetError(null)
            } else {
                onSetStep(1)
                onSetError("PIN codes do not match. Start over!")
            }
        }
        0 -> {
            val ok = onCheckPin(input)
            if (ok) {
                onSetError(null)
            } else {
                onSetError("Incorrect PIN. Please retry!")
            }
        }
    }
}
