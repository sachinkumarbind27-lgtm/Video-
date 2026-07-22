package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.database.VirtualFile
import com.example.ui.viewmodel.MediaViewModel
import kotlinx.coroutines.delay

@Composable
fun VideoScreen(viewModel: MediaViewModel) {
    val allFiles by viewModel.allFilesList.collectAsState()
    val videos = remember(allFiles) { allFiles.filter { it.mediaType == "VIDEO" } }

    var activeVideoPlayer by remember { mutableStateOf<VirtualFile?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("video_screen")
        ) {
            AppHeader(title = "Video Player", subtitle = "${videos.size} Videos Detected")

            if (videos.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.VideoLibrary,
                    title = "No Video Files",
                    description = "Store mp4/mkv files in your folder explorer to display and watch them."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(videos) { video ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeVideoPlayer = video },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Thumbnail Placeholder
                                Box(
                                    modifier = Modifier
                                        .size(110.dp, 75.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video.name.removeSuffix(".mp4"),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Duration: 2:45 • MP4",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                        )
                                    )
                                    Text(
                                        text = String.format("%.1f MB", video.size.toDouble() / (1024 * 1024)),
                                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Theater Immersive Video Player Overlay
    activeVideoPlayer?.let { video ->
        var isPlaying by remember { mutableStateOf(true) }
        var playProgress by remember { mutableFloatStateOf(0f) }
        var isPipMode by remember { mutableStateOf(false) }
        var subtitlesEnabled by remember { mutableStateOf(true) }
        var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

        // Gestures drag values
        var gestureVolumeValue by remember { mutableFloatStateOf(0.7f) } // Left side drag
        var gestureBrightnessValue by remember { mutableFloatStateOf(0.6f) } // Right side drag

        // Subtitles cycling strings
        val movieSubtitles = listOf(
            "[Atmospheric Cinematic Sound FX]",
            "In a world where digital organization is supreme...",
            "One media application unites all of them.",
            "Introducing MediaHub Pro.",
            "Enjoy fluid transitions and premium design.",
            "[Soft synthwave audio fade out]"
        )
        val currentSubtitle = remember(playProgress) {
            val step = (playProgress * movieSubtitles.size).toInt()
            movieSubtitles.getOrNull(step.coerceIn(0, movieSubtitles.size - 1)) ?: ""
        }

        LaunchedEffect(isPlaying, playbackSpeed) {
            while (isPlaying) {
                delay((100 / playbackSpeed).toLong())
                playProgress = (playProgress + 0.005f)
                if (playProgress >= 1f) {
                    playProgress = 0f
                }
            }
        }

        Dialog(
            onDismissRequest = { activeVideoPlayer = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Handle dual-side sliding gestures
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { change, dragAmount ->
                                val xPos = change.position.x
                                val screenWidth = size.width
                                if (xPos < screenWidth / 2) {
                                    // Left Side: Brightness
                                    gestureBrightnessValue = (gestureBrightnessValue - (dragAmount / 500f)).coerceIn(0f, 1f)
                                } else {
                                    // Right Side: Volume
                                    gestureVolumeValue = (gestureVolumeValue - (dragAmount / 500f)).coerceIn(0f, 1f)
                                }
                            }
                        }
                        .testTag("theater_player")
                ) {
                    // Video simulation frame (Ambient glow gradient background)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.77f)
                            .align(Alignment.Center)
                            .background(Color(0xFF0F0F1A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), modifier = Modifier.size(64.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Playing: ${video.name}",
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Subtitle overlay
                        if (subtitlesEnabled) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = currentSubtitle,
                                    color = Color.Yellow,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Gesture indicator overlay: Brightness (Left)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.LightMode, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.size(width = 4.dp, height = 100.dp).background(Color.DarkGray)) {
                            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(gestureBrightnessValue).background(MaterialTheme.colorScheme.primary))
                        }
                    }

                    // Gesture indicator overlay: Volume (Right)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.size(width = 4.dp, height = 100.dp).background(Color.DarkGray)) {
                            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(gestureVolumeValue).background(MaterialTheme.colorScheme.primary))
                        }
                    }

                    // Top Action bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeVideoPlayer = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White)
                        }
                        Text(
                            text = video.name,
                            style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                            textAlign = TextAlign.Center
                        )
                        IconButton(onClick = { isPipMode = !isPipMode }) {
                            Icon(Icons.Outlined.PictureInPicture, contentDescription = "PiP", tint = if (isPipMode) MaterialTheme.colorScheme.primary else Color.White)
                        }
                    }

                    // Bottom Player controllers HUD
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = 32.dp)
                    ) {
                        // Slider seekbar
                        Slider(
                            value = playProgress,
                            onValueChange = { playProgress = it },
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left buttons (Speed & CC)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = {
                                    playbackSpeed = when (playbackSpeed) {
                                        1.0f -> 1.5f
                                        1.5f -> 2.0f
                                        else -> 1.0f
                                    }
                                }) {
                                    Text("${playbackSpeed}x", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                IconButton(onClick = { subtitlesEnabled = !subtitlesEnabled }) {
                                    Icon(
                                        imageVector = Icons.Outlined.ClosedCaption,
                                        contentDescription = "Subtitles",
                                        tint = if (subtitlesEnabled) MaterialTheme.colorScheme.primary else Color.White
                                    )
                                }
                            }

                            // Center Play controller
                            IconButton(
                                onClick = { isPlaying = !isPlaying },
                                modifier = Modifier.size(54.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Outlined.PauseCircle else Icons.Outlined.PlayCircle,
                                    contentDescription = "PlayPause",
                                    tint = Color.White,
                                    modifier = Modifier.size(48.dp)
                                )
                            }

                            // Right info text
                            Text(
                                text = String.format("%02d:%02d / 02:45", (playProgress * 165).toInt() / 60, (playProgress * 165).toInt() % 60),
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Simulated PiP floating box
                    if (isPipMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 80.dp, end = 20.dp)
                                .size(140.dp, 90.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.DarkGray)
                                .clickable { isPipMode = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Floating PiP", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
