package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.database.VirtualFile
import com.example.ui.viewmodel.MediaViewModel

@Composable
fun MusicScreen(viewModel: MediaViewModel) {
    val allFiles by viewModel.allFilesList.collectAsState()
    val favorites by viewModel.favorites.collectAsState()

    val audioTracks = remember(allFiles, viewModel.globalSearchQuery) {
        allFiles.filter { it.mediaType == "AUDIO" && it.name.contains(viewModel.globalSearchQuery, ignoreCase = true) }
    }

    var showFullPlayer by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("music_screen")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AppHeader(title = "Music Player", subtitle = "${audioTracks.size} Songs Found")

                // Search Bar
                TextField(
                    value = viewModel.globalSearchQuery,
                    onValueChange = { viewModel.globalSearchQuery = it },
                    placeholder = { Text("Search songs, artists...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("music_search_bar")
                )

                if (audioTracks.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.MusicOff,
                        title = "No Music Files",
                        description = "Add audio files to your folder structure to automatically play them."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        items(audioTracks) { track ->
                            val isCurrent = viewModel.currentPlayingTrack?.path == track.path
                            val isFav = favorites.any { it.filePath == track.path }

                            ListItem(
                                headlineContent = {
                                    Text(
                                        text = track.name.removeSuffix(".mp3"),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = if (track.name.contains("Midnight")) "Synthwave Dreamer"
                                               else if (track.name.contains("Acoustic")) "Acoustic Breeze"
                                               else if (track.name.contains("Ocean")) "Deep Mindfulness"
                                               else "Neon Pulse",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                        )
                                    )
                                },
                                leadingContent = {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isCurrent && viewModel.isAudioPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = { viewModel.toggleFavorite(track) }) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                                contentDescription = "Favorite",
                                                tint = if (isFav) Color.Red else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                                            )
                                        }
                                        IconButton(onClick = {
                                            // Action options menu
                                            viewModel.performImportToVault(track)
                                        }) {
                                            Icon(Icons.Outlined.Lock, contentDescription = "Lock", tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f))
                                        }
                                    }
                                },
                                colors = ListItemDefaults.colors(
                                    containerColor = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent
                                ),
                                modifier = Modifier
                                    .clickable {
                                        viewModel.selectTrack(track)
                                        showFullPlayer = true
                                    }
                                    .testTag("track_${track.name}")
                            )
                        }
                    }
                }
            }

            // Floating Mini Player Overlay at the bottom
            viewModel.currentPlayingTrack?.let { track ->
                AnimatedVisibility(
                    visible = !showFullPlayer,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clickable { showFullPlayer = true }
                            .testTag("mini_player")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Mini Rotating Vinyl/Album Cover
                                val infiniteTransition = rememberInfiniteTransition(label = "miniVinyl")
                                val rotation by infiniteTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 360f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(8000, easing = LinearEasing),
                                        repeatMode = RepeatMode.Restart
                                    ),
                                    label = "miniVinylRot"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black)
                                        .rotate(if (viewModel.isAudioPlaying) rotation else 0f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Album, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = track.name.removeSuffix(".mp3"),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (track.name.contains("Midnight")) "Synthwave Dreamer" else "Acoustic Breeze",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.playPreviousTrack() }) {
                                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous")
                                }
                                FloatingActionButton(
                                    onClick = { viewModel.toggleAudioPlayback() },
                                    shape = CircleShape,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (viewModel.isAudioPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = Color.White
                                    )
                                }
                                IconButton(onClick = { viewModel.playNextTrack() }) {
                                    Icon(Icons.Filled.SkipNext, contentDescription = "Next")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Full Screen Immersive Player Overlay
    if (showFullPlayer) {
        viewModel.currentPlayingTrack?.let { track: VirtualFile ->
            val isFav = favorites.any { it.filePath == track.path }
            Dialog(
                onDismissRequest = { showFullPlayer = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                            .testTag("full_player_dialog")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top Controls bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { showFullPlayer = false }) {
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Collapse")
                                }
                                Text(
                                    text = "Now Playing",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                IconButton(onClick = { showEqualizer = true }) {
                                    Icon(Icons.Default.Tune, contentDescription = "Equalizer")
                                }
                            }

                            // Spinning vinyl album art with gorgeous visual shadow
                            val infiniteTransition = rememberInfiniteTransition(label = "vinylBig")
                            val rotation by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(12000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "vinylBigRot"
                            )

                            Box(
                                modifier = Modifier
                                    .size(260.dp)
                                    .graphicsLayer {
                                        shadowElevation = 20.dp.toPx()
                                        shape = CircleShape
                                        clip = true
                                    }
                                    .background(Color.Black)
                                    .rotate(if (viewModel.isAudioPlaying) rotation else 0f),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Album,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(200.dp)
                                )
                                // Inner logo circle
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.background)
                                )
                            }

                            // Song Title & Artist Details
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = track.name.removeSuffix(".mp3"),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (track.name.contains("Midnight")) "Synthwave Dreamer" else "Acoustic Breeze",
                                    style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }

                            // Progress slider seek bar
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Slider(
                                    value = viewModel.audioProgress,
                                    onValueChange = { viewModel.audioProgress = it },
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = viewModel.audioCurrentTime, style = MaterialTheme.typography.bodySmall)
                                    Text(text = viewModel.audioTotalTime, style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            // Player Core Play/Pause controls row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Shuffle
                                IconButton(onClick = { viewModel.toggleShuffle() }) {
                                    Icon(
                                        imageVector = Icons.Default.Shuffle,
                                        contentDescription = "Shuffle",
                                        tint = if (viewModel.isShuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                                    )
                                }

                                // Skip Prev
                                IconButton(onClick = { viewModel.playPreviousTrack() }) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "Prev", modifier = Modifier.size(36.dp))
                                }

                                // Main Play Pause Float FAB
                                FloatingActionButton(
                                    onClick = { viewModel.toggleAudioPlayback() },
                                    shape = CircleShape,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Icon(
                                        imageVector = if (viewModel.isAudioPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }

                                // Skip Next
                                IconButton(onClick = { viewModel.playNextTrack() }) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Next", modifier = Modifier.size(36.dp))
                                }

                                // Repeat
                                IconButton(onClick = { viewModel.toggleRepeat() }) {
                                    Icon(
                                        imageVector = Icons.Default.Repeat,
                                        contentDescription = "Repeat",
                                        tint = if (viewModel.isRepeatEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                                    )
                                }
                            }

                            // Bottom Utilities (Sleep Timer & Favorite)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { showSleepTimer = true }) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Timer, contentDescription = "Timer", tint = if (viewModel.sleepTimerMinutes > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
                                        if (viewModel.sleepTimerMinutes > 0) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = String.format("%02d:%02d", viewModel.sleepTimerRemainingSeconds / 60, viewModel.sleepTimerRemainingSeconds % 60),
                                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }

                                IconButton(onClick = { viewModel.toggleFavorite(track) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (isFav) Color.Red else MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Sleep Timer Dialog
    if (showSleepTimer) {
        AlertDialog(
            onDismissRequest = { showSleepTimer = false },
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    Text("Auto-stop playback after selected time:")
                    Spacer(modifier = Modifier.height(16.dp))
                    listOf(5, 15, 30, 45, 60).forEach { mins ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    viewModel.setSleepTimer(mins)
                                    showSleepTimer = false
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (viewModel.sleepTimerMinutes == mins) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.CenterStart) {
                                Text("$mins Minutes", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            viewModel.setSleepTimer(0)
                            showSleepTimer = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Turn Off Timer", color = Color.Red)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepTimer = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Graphic Equalizer Dialog
    if (showEqualizer) {
        AlertDialog(
            onDismissRequest = { showEqualizer = false },
            title = { Text("Advanced Graphic Equalizer") },
            text = {
                Column {
                    Text("Preset settings:", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("Normal", "Classic", "Pop", "Jazz", "Rock").forEach { preset ->
                            FilterChip(
                                selected = viewModel.equalizerPreset == preset,
                                onClick = { viewModel.equalizerPreset = preset },
                                label = { Text(preset) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Simulated responsive 5-band control sliders:", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    // 5 Equalizer frequency band representations
                    val bands = listOf("60Hz", "230Hz", "910Hz", "4kHz", "14kHz")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        bands.forEach { band ->
                            var bandValue by remember { mutableFloatStateOf(0.5f) }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Slider(
                                    value = bandValue,
                                    onValueChange = { bandValue = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .width(32.dp),
                                    valueRange = 0f..1f
                                )
                                Text(band, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showEqualizer = false }) {
                    Text("Save Preset")
                }
            }
        )
    }
}
