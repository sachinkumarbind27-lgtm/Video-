package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.*
import com.example.data.repository.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MediaViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = MediaRepository(application, database.mediaHubDao())

    // App Startup and Settings States
    var isOnboardingCompleted by mutableStateOf(repository.isOnboardingCompleted())
        private set

    var themeMode by mutableStateOf(repository.getThemeMode())
        private set

    var notificationsEnabled by mutableStateOf(repository.isNotificationEnabled())
        private set

    var vaultPin by mutableStateOf(repository.getVaultPin())
        private set

    // Folder and Sandboxed File Explorer Paths
    var currentFolderDir by mutableStateOf("root")
        private set

    // Playback and Players States
    var currentPlayingTrack by mutableStateOf<VirtualFile?>(null)
        private set
    var isAudioPlaying by mutableStateOf(false)
        private set
    var audioProgress by mutableStateOf(0f) // 0.0 to 1.0
    var audioCurrentTime by mutableStateOf("0:00")
    var audioTotalTime by mutableStateOf("0:00")
    var isShuffleEnabled by mutableStateOf(false)
        private set
    var isRepeatEnabled by mutableStateOf(false)
        private set

    // Equalizer & Timer
    var equalizerPreset by mutableStateOf("Normal")
    var sleepTimerMinutes by mutableStateOf(0)
    var sleepTimerRemainingSeconds by mutableStateOf(0)

    // Private Vault Lock
    var isVaultLocked by mutableStateOf(true)

    // Lists observed from DB
    val favorites: StateFlow<List<FavoriteFile>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentActivities: StateFlow<List<RecentActivity>> = repository.recentActivities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recycleBinItems: StateFlow<List<RecycleBinItem>> = repository.recycleBinItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaultItems: StateFlow<List<VaultItem>> = repository.vaultItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active File Lists in Screen Components
    private val _currentFolderFiles = MutableStateFlow<List<VirtualFile>>(emptyList())
    val currentFolderFiles: StateFlow<List<VirtualFile>> = _currentFolderFiles.asStateFlow()

    private val _allFilesList = MutableStateFlow<List<VirtualFile>>(emptyList())
    val allFilesList: StateFlow<List<VirtualFile>> = _allFilesList.asStateFlow()

    // Query & Search States
    var globalSearchQuery by mutableStateOf("")

    // Simulated playback loop job
    private var playbackJob: Job? = null
    private var sleepTimerJob: Job? = null

    init {
        viewModelScope.launch {
            // First prep sandbox files if empty
            repository.prePopulateSandbox()
            loadCurrentFolderFiles()
            loadAllFiles()
        }
    }

    // Load sandbox explorer files
    fun loadCurrentFolderFiles() {
        viewModelScope.launch {
            repository.getVirtualFiles(currentFolderDir).collect {
                _currentFolderFiles.value = it
            }
        }
    }

    fun loadAllFiles() {
        viewModelScope.launch {
            repository.getGlobalCombinedFiles().collect {
                _allFilesList.value = it
            }
        }
    }

    // Set active sandbox folder path
    fun navigateToFolder(path: String) {
        currentFolderDir = path
        loadCurrentFolderFiles()
    }

    fun navigateUpFolder(): Boolean {
        if (currentFolderDir == "root") return false
        val lastSlash = currentFolderDir.lastIndexOf("/")
        currentFolderDir = if (lastSlash == -1 || lastSlash == 0) "root" else currentFolderDir.substring(0, lastSlash)
        loadCurrentFolderFiles()
        return true
    }

    // Settings
    fun completeOnboarding() {
        repository.setOnboardingCompleted(true)
        isOnboardingCompleted = true
    }

    fun changeThemeMode(mode: String) {
        repository.setThemeMode(mode)
        themeMode = mode
    }

    fun toggleNotifications() {
        val next = !notificationsEnabled
        repository.setNotificationEnabled(next)
        notificationsEnabled = next
    }

    fun clearRecentActivities() {
        viewModelScope.launch {
            repository.clearRecentActivities()
        }
    }

    fun saveVaultPin(pin: String?) {
        repository.setVaultPin(pin)
        vaultPin = pin
    }

    // File Explorer Operations
    fun performCreateFolder(name: String) {
        viewModelScope.launch {
            repository.createFolder(name, currentFolderDir)
            loadCurrentFolderFiles()
            loadAllFiles()
            repository.logActivity(
                filePath = "$currentFolderDir/$name",
                name = name,
                actionType = "CREATED",
                mediaType = "OTHER"
            )
        }
    }

    fun performDeleteFile(file: VirtualFile) {
        viewModelScope.launch {
            repository.recycleFile(
                path = file.path,
                name = file.name,
                mediaType = file.mediaType,
                size = file.size,
                isDirectory = file.isDirectory
            )
            loadCurrentFolderFiles()
            loadAllFiles()
            repository.logActivity(
                filePath = file.path,
                name = file.name,
                actionType = "DELETED",
                mediaType = file.mediaType
            )
        }
    }

    fun performRenameFile(file: VirtualFile, newName: String) {
        viewModelScope.launch {
            repository.renameFile(file.path, newName)
            loadCurrentFolderFiles()
            loadAllFiles()
            repository.logActivity(
                filePath = file.path,
                name = newName,
                actionType = "RENAMED",
                mediaType = file.mediaType
            )
        }
    }

    fun performCopyFile(sourcePath: String, destParentPath: String) {
        viewModelScope.launch {
            repository.copyFile(sourcePath, destParentPath)
            loadCurrentFolderFiles()
            loadAllFiles()
        }
    }

    fun performMoveFile(sourcePath: String, destParentPath: String) {
        viewModelScope.launch {
            repository.moveFile(sourcePath, destParentPath)
            loadCurrentFolderFiles()
            loadAllFiles()
        }
    }

    fun performZipCompress(sourcePaths: List<String>, zipName: String) {
        viewModelScope.launch {
            repository.compressToZip(sourcePaths, zipName, currentFolderDir)
            loadCurrentFolderFiles()
            loadAllFiles()
        }
    }

    fun performZipExtract(zipPath: String) {
        viewModelScope.launch {
            repository.extractZip(zipPath, currentFolderDir)
            loadCurrentFolderFiles()
            loadAllFiles()
        }
    }

    // Favorite Actions
    fun toggleFavorite(file: VirtualFile) {
        viewModelScope.launch {
            val isFav = favorites.value.any { it.filePath == file.path }
            if (isFav) {
                repository.removeFavorite(file.path)
            } else {
                repository.addFavorite(
                    FavoriteFile(
                        filePath = file.path,
                        name = file.name,
                        mediaType = file.mediaType,
                        size = file.size
                    )
                )
            }
        }
    }

    // Playlists
    fun addPlaylist(name: String) {
        viewModelScope.launch {
            repository.createPlaylist(name)
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist)
        }
    }

    // Music Player Control Simulator
    fun selectTrack(track: VirtualFile) {
        currentPlayingTrack = track
        isAudioPlaying = true
        audioProgress = 0f
        audioCurrentTime = "0:00"
        
        // Match duration to random length or file specs
        val durationSec = when {
            track.name.contains("Midnight") -> 265
            track.name.contains("Acoustic") -> 195
            track.name.contains("Ocean") -> 600
            else -> 225
        }
        audioTotalTime = String.format("%d:%02d", durationSec / 60, durationSec % 60)
        
        startSimulatedPlayback(durationSec)
        
        viewModelScope.launch {
            repository.logActivity(track.path, track.name, "OPENED", "AUDIO")
        }
    }

    private fun startSimulatedPlayback(durationSeconds: Int) {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch(Dispatchers.Main) {
            var currentSec = 0
            while (currentSec < durationSeconds) {
                if (isAudioPlaying) {
                    currentSec++
                    audioProgress = currentSec.toFloat() / durationSeconds.toFloat()
                    audioCurrentTime = String.format("%d:%02d", currentSec / 60, currentSec % 60)
                }
                delay(1000)
            }
            // Track completed, handle queue / repeat
            if (isRepeatEnabled) {
                currentPlayingTrack?.let { selectTrack(it) }
            } else {
                playNextTrack()
            }
        }
    }

    fun playNextTrack() {
        val tracks = allFilesList.value.filter { it.mediaType == "AUDIO" }
        if (tracks.isEmpty()) return
        val currentIndex = tracks.indexOfFirst { it.path == currentPlayingTrack?.path }
        
        val nextTrack = if (isShuffleEnabled) {
            tracks.random()
        } else {
            val nextIndex = (currentIndex + 1) % tracks.size
            tracks[nextIndex]
        }
        selectTrack(nextTrack)
    }

    fun playPreviousTrack() {
        val tracks = allFilesList.value.filter { it.mediaType == "AUDIO" }
        if (tracks.isEmpty()) return
        val currentIndex = tracks.indexOfFirst { it.path == currentPlayingTrack?.path }
        val prevIndex = if (currentIndex <= 0) tracks.size - 1 else currentIndex - 1
        selectTrack(tracks[prevIndex])
    }

    fun toggleAudioPlayback() {
        isAudioPlaying = !isAudioPlaying
    }

    fun toggleShuffle() {
        isShuffleEnabled = !isShuffleEnabled
    }

    fun toggleRepeat() {
        isRepeatEnabled = !isRepeatEnabled
    }

    // Sleep Timer Trigger
    fun setSleepTimer(minutes: Int) {
        sleepTimerMinutes = minutes
        sleepTimerRemainingSeconds = minutes * 60
        sleepTimerJob?.cancel()
        if (minutes > 0) {
            sleepTimerJob = viewModelScope.launch {
                while (sleepTimerRemainingSeconds > 0) {
                    delay(1000)
                    sleepTimerRemainingSeconds--
                }
                isAudioPlaying = false
                sleepTimerMinutes = 0
            }
        }
    }

    // Vault Pin Unlock helper
    fun checkVaultPin(entered: String): Boolean {
        return if (entered == vaultPin) {
            isVaultLocked = false
            true
        } else {
            false
        }
    }

    fun lockVault() {
        isVaultLocked = true
    }

    fun performImportToVault(file: VirtualFile) {
        viewModelScope.launch {
            repository.addToVault(file.path, file.name, file.mediaType, file.size)
            loadCurrentFolderFiles()
            loadAllFiles()
        }
    }

    fun performRestoreFromVault(item: VaultItem) {
        viewModelScope.launch {
            repository.restoreFromVault(item)
            loadCurrentFolderFiles()
            loadAllFiles()
        }
    }

    fun performPermanentlyDeleteVault(item: VaultItem) {
        viewModelScope.launch {
            repository.permanentlyDeleteVaultItem(item.filePath)
        }
    }

    // Recycle Bin Operations
    fun performRestoreRecycled(item: RecycleBinItem) {
        viewModelScope.launch {
            repository.restoreFile(item)
            loadCurrentFolderFiles()
            loadAllFiles()
        }
    }

    fun performPermanentlyDeleteRecycled(item: RecycleBinItem) {
        viewModelScope.launch {
            repository.permanentlyDeleteRecycleItem(item.originalPath)
        }
    }

    fun performClearAllRecycleBin() {
        viewModelScope.launch {
            repository.clearRecycleBin()
        }
    }

    // Cleaner Actions
    fun performEmptyJunkCache() {
        viewModelScope.launch {
            // Empties cache virtually
            repository.logActivity("cleaner/junk", "Cleared System Junk Cache", "DELETED", "OTHER")
        }
    }

    fun performDeleteEmptyFolders(folders: List<VirtualFile>) {
        viewModelScope.launch {
            folders.forEach {
                repository.permanentlyDeleteRecycleItem(it.path)
                database.mediaHubDao().deleteFileByPath(it.path)
            }
            loadCurrentFolderFiles()
            loadAllFiles()
        }
    }
}
