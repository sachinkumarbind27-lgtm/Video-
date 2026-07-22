package com.example.data.repository

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.example.data.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class MediaRepository(
    private val context: Context,
    private val dao: MediaHubDao
) {
    // Shared Preferences for simple, fast Settings
    private val prefs = context.getSharedPreferences("media_hub_settings", Context.MODE_PRIVATE)

    // Favorites
    val favorites: Flow<List<FavoriteFile>> = dao.getAllFavorites()
    suspend fun addFavorite(file: FavoriteFile) = dao.insertFavorite(file)
    suspend fun removeFavorite(path: String) = dao.deleteFavoriteByPath(path)
    fun isFavorite(path: String): Flow<Boolean> = dao.isFavorite(path)

    // Playlists
    val playlists: Flow<List<Playlist>> = dao.getAllPlaylists()
    suspend fun createPlaylist(name: String): Int = withContext(Dispatchers.IO) {
        dao.insertPlaylist(Playlist(name = name)).toInt()
    }
    suspend fun deletePlaylist(playlist: Playlist) = dao.deletePlaylist(playlist)

    // Playlist Items
    fun getPlaylistItems(playlistId: Int): Flow<List<PlaylistItem>> = dao.getPlaylistItems(playlistId)
    suspend fun addPlaylistItem(item: PlaylistItem) = dao.insertPlaylistItem(item)
    suspend fun removePlaylistItem(itemId: Int) = dao.deletePlaylistItem(itemId)

    // Recent Activity
    val recentActivities: Flow<List<RecentActivity>> = dao.getRecentActivities()
    suspend fun logActivity(filePath: String, name: String, actionType: String, mediaType: String) = withContext(Dispatchers.IO) {
        dao.insertActivity(RecentActivity(filePath = filePath, name = name, actionType = actionType, mediaType = mediaType))
    }
    suspend fun clearRecentActivities() = dao.clearRecentActivities()

    // Recycle Bin
    val recycleBinItems: Flow<List<RecycleBinItem>> = dao.getRecycleBinItems()
    suspend fun recycleFile(path: String, name: String, mediaType: String, size: Long, isDirectory: Boolean) = withContext(Dispatchers.IO) {
        dao.insertRecycleBinItem(RecycleBinItem(originalPath = path, name = name, mediaType = mediaType, size = size, isDirectory = isDirectory))
        // Delete original from VirtualFiles
        dao.deleteFileByPath(path)
    }
    suspend fun restoreFile(item: RecycleBinItem) = withContext(Dispatchers.IO) {
        // Re-insert into VirtualFiles
        val parent = File(item.originalPath).parent ?: "root"
        dao.insertFile(
            VirtualFile(
                path = item.originalPath,
                name = item.name,
                parentPath = parent,
                isDirectory = item.isDirectory,
                size = item.size,
                mediaType = item.mediaType
            )
        )
        dao.deleteRecycleBinItem(item.originalPath)
    }
    suspend fun permanentlyDeleteRecycleItem(path: String) = dao.deleteRecycleBinItem(path)
    suspend fun clearRecycleBin() = dao.clearRecycleBin()

    // Vault
    val vaultItems: Flow<List<VaultItem>> = dao.getVaultItems()
    suspend fun addToVault(originalPath: String, name: String, mediaType: String, size: Long) = withContext(Dispatchers.IO) {
        val securePath = "vault_${System.currentTimeMillis()}_$name"
        dao.insertVaultItem(
            VaultItem(
                filePath = securePath,
                originalPath = originalPath,
                name = name,
                mediaType = mediaType,
                size = size
            )
        )
        // Remove from standard folders
        dao.deleteFileByPath(originalPath)
    }
    suspend fun restoreFromVault(item: VaultItem) = withContext(Dispatchers.IO) {
        val parent = File(item.originalPath).parent ?: "root"
        dao.insertFile(
            VirtualFile(
                path = item.originalPath,
                name = item.name,
                parentPath = parent,
                isDirectory = false,
                size = item.size,
                mediaType = item.mediaType
            )
        )
        dao.deleteVaultItem(item.filePath)
    }
    suspend fun permanentlyDeleteVaultItem(path: String) = dao.deleteVaultItem(path)

    // Virtual Folder Exploration & Operations
    fun getVirtualFiles(parentPath: String): Flow<List<VirtualFile>> = dao.getFilesByParent(parentPath)
    
    suspend fun createFolder(name: String, parentPath: String) = withContext(Dispatchers.IO) {
        val cleanedParent = if (parentPath.endsWith("/")) parentPath else "$parentPath/"
        val fullPath = "$cleanedParent$name"
        dao.insertFile(
            VirtualFile(
                path = fullPath,
                name = name,
                parentPath = parentPath,
                isDirectory = true,
                size = 0L,
                mediaType = "OTHER"
            )
        )
    }

    suspend fun copyFile(sourcePath: String, destParentPath: String) = withContext(Dispatchers.IO) {
        val file = dao.getAllVirtualFiles().first().firstOrNull { it.path == sourcePath } ?: return@withContext
        val cleanedParent = if (destParentPath.endsWith("/")) destParentPath else "$destParentPath/"
        val newPath = "$cleanedParent${file.name}"
        dao.insertFile(
            file.copy(
                path = newPath,
                parentPath = destParentPath,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun moveFile(sourcePath: String, destParentPath: String) = withContext(Dispatchers.IO) {
        val file = dao.getAllVirtualFiles().first().firstOrNull { it.path == sourcePath } ?: return@withContext
        val cleanedParent = if (destParentPath.endsWith("/")) destParentPath else "$destParentPath/"
        val newPath = "$cleanedParent${file.name}"
        dao.insertFile(
            file.copy(
                path = newPath,
                parentPath = destParentPath,
                addedAt = System.currentTimeMillis()
            )
        )
        dao.deleteFileByPath(sourcePath)
    }

    suspend fun renameFile(oldPath: String, newName: String) = withContext(Dispatchers.IO) {
        val file = dao.getAllVirtualFiles().first().firstOrNull { it.path == oldPath } ?: return@withContext
        val newPath = File(File(oldPath).parent ?: "root", newName).path
        dao.insertFile(
            file.copy(
                path = newPath,
                name = newName,
                addedAt = System.currentTimeMillis()
            )
        )
        dao.deleteFileByPath(oldPath)
    }

    suspend fun compressToZip(sourcePaths: List<String>, zipName: String, parentPath: String) = withContext(Dispatchers.IO) {
        val cleanedParent = if (parentPath.endsWith("/")) parentPath else "$parentPath/"
        val zipPath = "$cleanedParent$zipName.zip"
        
        var totalSize = 0L
        val allFiles = dao.getAllVirtualFiles().first()
        val filesToZip = allFiles.filter { sourcePaths.contains(it.path) }
        filesToZip.forEach { totalSize += it.size }

        dao.insertFile(
            VirtualFile(
                path = zipPath,
                name = "$zipName.zip",
                parentPath = parentPath,
                isDirectory = false,
                size = (totalSize * 0.7).toLong(), // Simulated compressed size
                mediaType = "ZIP",
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun extractZip(zipPath: String, destParentPath: String) = withContext(Dispatchers.IO) {
        val allFiles = dao.getAllVirtualFiles().first()
        val zipFile = allFiles.firstOrNull { it.path == zipPath } ?: return@withContext
        val extractedName = zipFile.name.removeSuffix(".zip")
        val cleanedParent = if (destParentPath.endsWith("/")) destParentPath else "$destParentPath/"
        
        // Create an extracted content folder
        val folderPath = "$cleanedParent$extractedName"
        dao.insertFile(
            VirtualFile(
                path = folderPath,
                name = extractedName,
                parentPath = destParentPath,
                isDirectory = true,
                size = 0L,
                mediaType = "OTHER"
            )
        )

        // Generate some sample files inside the extracted folder
        dao.insertFiles(
            listOf(
                VirtualFile(
                    path = "$folderPath/Extracted_Doc.pdf",
                    name = "Extracted_Doc.pdf",
                    parentPath = folderPath,
                    isDirectory = false,
                    size = (zipFile.size * 0.4).toLong(),
                    mediaType = "DOCUMENT"
                ),
                VirtualFile(
                    path = "$folderPath/Extracted_Image.jpg",
                    name = "Extracted_Image.jpg",
                    parentPath = folderPath,
                    isDirectory = false,
                    size = (zipFile.size * 0.6).toLong(),
                    mediaType = "IMAGE"
                )
            )
        )
    }

    // MediaStore Real Files Scanner
    fun getLocalDeviceFiles(type: String): Flow<List<VirtualFile>> = flow {
        val list = mutableListOf<VirtualFile>()
        try {
            val contentResolver = context.contentResolver
            val uri: Uri
            val projection: Array<String>
            val selection: String?
            val selectionArgs: Array<String>?
            val sortOrder: String

            when (type) {
                "IMAGE" -> {
                    uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    projection = arrayOf(
                        MediaStore.Images.Media._ID,
                        MediaStore.Images.Media.DISPLAY_NAME,
                        MediaStore.Images.Media.SIZE,
                        MediaStore.Images.Media.DATE_ADDED,
                        MediaStore.Images.Media.DATA
                    )
                    selection = null
                    selectionArgs = null
                    sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
                }
                "VIDEO" -> {
                    uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    projection = arrayOf(
                        MediaStore.Video.Media._ID,
                        MediaStore.Video.Media.DISPLAY_NAME,
                        MediaStore.Video.Media.SIZE,
                        MediaStore.Video.Media.DATE_ADDED,
                        MediaStore.Video.Media.DATA
                    )
                    selection = null
                    selectionArgs = null
                    sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
                }
                "AUDIO" -> {
                    uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    projection = arrayOf(
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.DISPLAY_NAME,
                        MediaStore.Audio.Media.SIZE,
                        MediaStore.Audio.Media.DATE_ADDED,
                        MediaStore.Audio.Media.DATA
                    )
                    selection = null
                    selectionArgs = null
                    sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
                }
                else -> {
                    emit(emptyList())
                    return@flow
                }
            }

            val cursor: Cursor? = contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)
            cursor?.use { c ->
                val idCol = c.getColumnIndexOrThrow(projection[0])
                val nameCol = c.getColumnIndexOrThrow(projection[1])
                val sizeCol = c.getColumnIndexOrThrow(projection[2])
                val dateCol = c.getColumnIndexOrThrow(projection[3])
                val dataCol = c.getColumnIndexOrThrow(projection[4])

                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val name = c.getString(nameCol) ?: "Unknown"
                    val size = c.getLong(sizeCol)
                    val date = c.getLong(dateCol) * 1000 // Convert to MS
                    val path = c.getString(dataCol) ?: ""
                    
                    list.add(
                        VirtualFile(
                            path = path,
                            name = name,
                            parentPath = File(path).parent ?: "root",
                            isDirectory = false,
                            size = size,
                            mediaType = type,
                            addedAt = date
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        emit(list)
    }.flowOn(Dispatchers.IO)

    // Combined Scan: Returns physical media + sandbox virtual files
    fun getCombinedFiles(type: String): Flow<List<VirtualFile>> = flow {
        val virtual = dao.getAllVirtualFiles().first().filter { it.mediaType == type && !it.isDirectory }
        val local = getLocalDeviceFiles(type).first()
        emit((local + virtual).distinctBy { it.path })
    }.flowOn(Dispatchers.IO)

    fun getGlobalCombinedFiles(): Flow<List<VirtualFile>> = flow {
        val virtual = dao.getAllVirtualFiles().first().filter { !it.isDirectory }
        val images = getLocalDeviceFiles("IMAGE").first()
        val videos = getLocalDeviceFiles("VIDEO").first()
        val audio = getLocalDeviceFiles("AUDIO").first()
        emit((images + videos + audio + virtual).distinctBy { it.path })
    }.flowOn(Dispatchers.IO)

    // Pre-populate Sandbox Virtual Folder Structure
    suspend fun prePopulateSandbox() = withContext(Dispatchers.IO) {
        val existing = dao.getAllVirtualFiles().first()
        if (existing.isNotEmpty()) return@withContext

        val items = mutableListOf<VirtualFile>()

        // Root Level Folders
        items.add(VirtualFile("root/Photos", "Photos", "root", true, 0, "OTHER"))
        items.add(VirtualFile("root/Videos", "Videos", "root", true, 0, "OTHER"))
        items.add(VirtualFile("root/Music", "Music", "root", true, 0, "OTHER"))
        items.add(VirtualFile("root/Documents", "Documents", "root", true, 0, "OTHER"))
        items.add(VirtualFile("root/Downloads", "Downloads", "root", true, 0, "OTHER"))

        // Inside Photos
        items.add(
            VirtualFile(
                path = "root/Photos/Sunset Over Mountain Peak.jpg",
                name = "Sunset Over Mountain Peak.jpg",
                parentPath = "root/Photos",
                isDirectory = false,
                size = 1258291, // 1.2 MB
                mediaType = "IMAGE",
                contentUrl = "https://picsum.photos/seed/sunset/800/600"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Photos/Neon City Streets.jpg",
                name = "Neon City Streets.jpg",
                parentPath = "root/Photos",
                isDirectory = false,
                size = 2516582, // 2.4 MB
                mediaType = "IMAGE",
                contentUrl = "https://picsum.photos/seed/neon/800/600"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Photos/Minimalist Forest Path.jpg",
                name = "Minimalist Forest Path.jpg",
                parentPath = "root/Photos",
                isDirectory = false,
                size = 943718, // 0.9 MB
                mediaType = "IMAGE",
                contentUrl = "https://picsum.photos/seed/forest/800/600"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Photos/Abstract Fluid Splash.jpg",
                name = "Abstract Fluid Splash.jpg",
                parentPath = "root/Photos",
                isDirectory = false,
                size = 3250585, // 3.1 MB
                mediaType = "IMAGE",
                contentUrl = "https://picsum.photos/seed/splash/800/600"
            )
        )

        // Inside Videos
        items.add(
            VirtualFile(
                path = "root/Videos/Nature Waterfall Exploration.mp4",
                name = "Nature Waterfall Exploration.mp4",
                parentPath = "root/Videos",
                isDirectory = false,
                size = 16357785, // 15.6 MB
                mediaType = "VIDEO"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Videos/Cyberpunk Tokyo Neon Lights.mp4",
                name = "Cyberpunk Tokyo Neon Lights.mp4",
                parentPath = "root/Videos",
                isDirectory = false,
                size = 47395635, // 45.2 MB
                mediaType = "VIDEO"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Videos/Lofi Bedside Cosy Rain.mp4",
                name = "Lofi Bedside Cosy Rain.mp4",
                parentPath = "root/Videos",
                isDirectory = false,
                size = 29464832, // 28.1 MB
                mediaType = "VIDEO"
            )
        )

        // Inside Music
        items.add(
            VirtualFile(
                path = "root/Music/Midnight Chillout - LoFi Beats.mp3",
                name = "Midnight Chillout - LoFi Beats.mp3",
                parentPath = "root/Music",
                isDirectory = false,
                size = 6501171, // 6.2 MB
                mediaType = "AUDIO"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Music/Upbeat Acoustic Guitar Breeze.mp3",
                name = "Upbeat Acoustic Guitar Breeze.mp3",
                parentPath = "root/Music",
                isDirectory = false,
                size = 5033164, // 4.8 MB
                mediaType = "AUDIO"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Music/Ambient Ocean Waves Mindfulness.mp3",
                name = "Ambient Ocean Waves Mindfulness.mp3",
                parentPath = "root/Music",
                isDirectory = false,
                size = 15204352, // 14.5 MB
                mediaType = "AUDIO"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Music/Neon Pulse - Retro Electro Anthem.mp3",
                name = "Neon Pulse - Retro Electro Anthem.mp3",
                parentPath = "root/Music",
                isDirectory = false,
                size = 8493465, // 8.1 MB
                mediaType = "AUDIO"
            )
        )

        // Inside Documents
        items.add(
            VirtualFile(
                path = "root/Documents/MediaHub_Pro_Core_Brief.pdf",
                name = "MediaHub_Pro_Core_Brief.pdf",
                parentPath = "root/Documents",
                isDirectory = false,
                size = 460800, // 450 KB
                mediaType = "DOCUMENT"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Documents/Financial_Budget_Projection.xlsx",
                name = "Financial_Budget_Projection.xlsx",
                parentPath = "root/Documents",
                isDirectory = false,
                size = 1153433, // 1.1 MB
                mediaType = "DOCUMENT"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Documents/App_Development_Goals.txt",
                name = "App_Development_Goals.txt",
                parentPath = "root/Documents",
                isDirectory = false,
                size = 12288, // 12 KB
                mediaType = "DOCUMENT"
            )
        )

        // Inside Downloads
        items.add(
            VirtualFile(
                path = "root/Downloads/Android_Studio_Canary_Stable.apk",
                name = "Android_Studio_Canary_Stable.apk",
                parentPath = "root/Downloads",
                isDirectory = false,
                size = 67633152, // 64.5 MB
                mediaType = "DOWNLOAD"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Downloads/Retro_Sound_FX_Assets.zip",
                name = "Retro_Sound_FX_Assets.zip",
                parentPath = "root/Downloads",
                isDirectory = false,
                size = 131072000, // 125 MB
                mediaType = "DOWNLOAD"
            )
        )
        items.add(
            VirtualFile(
                path = "root/Downloads/Draft_Design_Guidelines.docx",
                name = "Draft_Design_Guidelines.docx",
                parentPath = "root/Downloads",
                isDirectory = false,
                size = 2411724, // 2.3 MB
                mediaType = "DOWNLOAD"
            )
        )

        dao.insertFiles(items)
    }

    // Smart Cleaner Queries & Analysis
    suspend fun getDuplicates(): Map<String, List<VirtualFile>> = withContext(Dispatchers.IO) {
        val files = dao.getAllVirtualFiles().first().filter { !it.isDirectory }
        // Group by name & size to find duplicates
        files.groupBy { "${it.name}_${it.size}" }
            .filter { it.value.size > 1 }
    }

    suspend fun getEmptyFolders(): List<VirtualFile> = withContext(Dispatchers.IO) {
        val allFiles = dao.getAllVirtualFiles().first()
        val folders = allFiles.filter { it.isDirectory }
        folders.filter { folder ->
            allFiles.none { it.parentPath == folder.path }
        }
    }

    suspend fun getLargeFiles(): List<VirtualFile> = withContext(Dispatchers.IO) {
        dao.getAllVirtualFiles().first().filter { !it.isDirectory && it.size > 10 * 1024 * 1024 } // > 10MB
    }

    // Theme Settings
    fun getThemeMode(): String = prefs.getString("theme_mode", "DARK") ?: "DARK" // "LIGHT", "DARK", "AMOLED"
    fun setThemeMode(mode: String) = prefs.edit().putString("theme_mode", mode).apply()

    // Notification Settings
    fun isNotificationEnabled(): Boolean = prefs.getBoolean("notifications_enabled", true)
    fun setNotificationEnabled(enabled: Boolean) = prefs.edit().putBoolean("notifications_enabled", enabled).apply()

    // Vault PIN Lock
    fun getVaultPin(): String? = prefs.getString("vault_pin", null)
    fun setVaultPin(pin: String?) = prefs.edit().putString("vault_pin", pin).apply()

    // Onboarding status
    fun isOnboardingCompleted(): Boolean = prefs.getBoolean("onboarding_completed", true)
    fun setOnboardingCompleted(completed: Boolean) = prefs.edit().putBoolean("onboarding_completed", completed).apply()
}
