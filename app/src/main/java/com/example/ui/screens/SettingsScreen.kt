package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.MediaViewModel

@Composable
fun SettingsScreen(
    viewModel: MediaViewModel,
    onNavigateToCategory: (String) -> Unit
) {
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .testTag("settings_screen"),
        ) {
            AppHeader(title = "Settings", subtitle = "App Configuration & Customization")

            // Themes Section
            Text(
                text = "Theme & Visuals",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp)
            )

            // Dynamic Segmented Theme Selectors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("LIGHT", "DARK", "AMOLED").forEach { mode ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.changeThemeMode(mode) }
                            .testTag("theme_btn_$mode"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (viewModel.themeMode == mode) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                           else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Box(modifier = Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = mode,
                                fontWeight = FontWeight.Bold,
                                color = if (viewModel.themeMode == mode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // General Settings List
            Text(
                text = "General Preferences",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp)
            )

            // Notifications
            ListItem(
                headlineContent = { Text("Push Notifications") },
                supportingContent = { Text("Get cleaner suggestions and track finished downloads") },
                leadingContent = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                trailingContent = {
                    Switch(
                        checked = viewModel.notificationsEnabled,
                        onCheckedChange = { viewModel.toggleNotifications() },
                        modifier = Modifier.testTag("settings_notif_switch")
                    )
                }
            )

            // Language
            ListItem(
                headlineContent = { Text("App Language") },
                supportingContent = { Text("Currently set to English (US)") },
                leadingContent = { Icon(Icons.Outlined.Language, contentDescription = null) },
                modifier = Modifier.clickable { showLanguagePicker = true }
            )

            // File Tools
            Text(
                text = "Tools & Safety",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp)
            )

            // Recycle Bin Navigate Link
            ListItem(
                headlineContent = { Text("Recycle Bin") },
                supportingContent = { Text("Recover recently deleted folders and records") },
                leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                modifier = Modifier.clickable { onNavigateToCategory("RECYCLE_BIN") }
            )

            // Reset vault PIN
            ListItem(
                headlineContent = { Text("Vault Security PIN") },
                supportingContent = { Text(if (viewModel.vaultPin == null) "Not Configured" else "PIN active. Tap to reset") },
                leadingContent = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                modifier = Modifier.clickable {
                    viewModel.saveVaultPin(null)
                    viewModel.lockVault()
                }
            )

            // Backup Restore
            ListItem(
                headlineContent = { Text("Backup & Restore") },
                supportingContent = { Text("Save app database indexes locally") },
                leadingContent = { Icon(Icons.Outlined.Backup, contentDescription = null) },
                modifier = Modifier.clickable {
                    // Quick confirmation snackbar trigger
                }
            )

            // About Section
            Text(
                text = "App Details",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp)
            )

            ListItem(
                headlineContent = { Text("MediaHub Pro Version") },
                supportingContent = { Text("v1.0.4 Premium • Stable Release") },
                leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                modifier = Modifier.clickable { showAboutDialog = true }
            )
        }
    }

    // Language picker popup dialog
    if (showLanguagePicker) {
        AlertDialog(
            onDismissRequest = { showLanguagePicker = false },
            title = { Text("Select Language") },
            text = {
                Column {
                    listOf("English (US)", "Español (Spain)", "Français (France)", "Deutsch (Germany)", "Hindi (India)").forEach { lang ->
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { showLanguagePicker = false },
                            colors = CardDefaults.cardColors(
                                containerColor = if (lang.startsWith("English")) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                               else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Box(modifier = Modifier.padding(14.dp)) {
                                Text(lang, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguagePicker = false }) {
                    Text("Close")
                }
            }
        )
    }

    // About Dialog
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About MediaHub Pro") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MediaHub Pro is the ultimate lightweight client-side resource management application.", fontSize = 14.sp)
                    Text("Crafted lovingly using Jetpack Compose, Kotlin, Room databases and Material 3 design directives.", fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("© 2026 Google AI Studio Developer", fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) {
                    Text("Awesome")
                }
            }
        )
    }
}
