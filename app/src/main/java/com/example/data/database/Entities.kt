package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteFile(
    @PrimaryKey val filePath: String,
    val name: String,
    val mediaType: String, // "IMAGE", "VIDEO", "AUDIO", "DOCUMENT", "OTHER"
    val size: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlist_items")
data class PlaylistItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val playlistId: Int,
    val filePath: String,
    val title: String,
    val artist: String = "Unknown Artist",
    val duration: Long = 0L
)

@Entity(tableName = "recent_activity")
data class RecentActivity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val filePath: String,
    val name: String,
    val actionType: String, // "OPENED", "DOWNLOADED", "DELETED", "SHARED"
    val mediaType: String, // "IMAGE", "VIDEO", "AUDIO", "DOCUMENT", "OTHER"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "recycle_bin")
data class RecycleBinItem(
    @PrimaryKey val originalPath: String,
    val name: String,
    val mediaType: String, // "IMAGE", "VIDEO", "AUDIO", "DOCUMENT", "OTHER"
    val size: Long,
    val deletedAt: Long = System.currentTimeMillis(),
    val isDirectory: Boolean = false
)

@Entity(tableName = "vault_items")
data class VaultItem(
    @PrimaryKey val filePath: String, // Original or relative private path
    val originalPath: String, // Original public path (for restoring)
    val name: String,
    val mediaType: String, // "IMAGE", "VIDEO", "AUDIO", "DOCUMENT"
    val size: Long,
    val encryptedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "virtual_files")
data class VirtualFile(
    @PrimaryKey val path: String,
    val name: String,
    val parentPath: String,
    val isDirectory: Boolean,
    val size: Long,
    val mediaType: String, // "IMAGE", "VIDEO", "AUDIO", "DOCUMENT", "DOWNLOAD", "APK", "ZIP", "OTHER"
    val addedAt: Long = System.currentTimeMillis(),
    val contentUrl: String? = null // Demo images or streaming video/audio links
)
