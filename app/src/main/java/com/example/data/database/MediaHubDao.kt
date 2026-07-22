package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaHubDao {

    // Favorites
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun getAllFavorites(): Flow<List<FavoriteFile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteFile)

    @Query("DELETE FROM favorites WHERE filePath = :path")
    suspend fun deleteFavoriteByPath(path: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE filePath = :path)")
    fun isFavorite(path: String): Flow<Boolean>

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY name ASC")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Delete
    suspend fun deletePlaylist(playlist: Playlist)

    // Playlist Items
    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId")
    fun getPlaylistItems(playlistId: Int): Flow<List<PlaylistItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistItem(item: PlaylistItem)

    @Query("DELETE FROM playlist_items WHERE id = :itemId")
    suspend fun deletePlaylistItem(itemId: Int)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun clearPlaylistItems(playlistId: Int)

    // Recent Activity
    @Query("SELECT * FROM recent_activity ORDER BY timestamp DESC LIMIT 50")
    fun getRecentActivities(): Flow<List<RecentActivity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: RecentActivity)

    @Query("DELETE FROM recent_activity")
    suspend fun clearRecentActivities()

    // Recycle Bin
    @Query("SELECT * FROM recycle_bin ORDER BY deletedAt DESC")
    fun getRecycleBinItems(): Flow<List<RecycleBinItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecycleBinItem(item: RecycleBinItem)

    @Query("DELETE FROM recycle_bin WHERE originalPath = :path")
    suspend fun deleteRecycleBinItem(path: String)

    @Query("DELETE FROM recycle_bin")
    suspend fun clearRecycleBin()

    // Private Vault
    @Query("SELECT * FROM vault_items ORDER BY encryptedAt DESC")
    fun getVaultItems(): Flow<List<VaultItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultItem(item: VaultItem)

    @Query("DELETE FROM vault_items WHERE filePath = :path")
    suspend fun deleteVaultItem(path: String)

    // Virtual Files (For Demo & Sandbox File Explorer)
    @Query("SELECT * FROM virtual_files ORDER BY isDirectory DESC, name ASC")
    fun getAllVirtualFiles(): Flow<List<VirtualFile>>

    @Query("SELECT * FROM virtual_files WHERE parentPath = :parentPath ORDER BY isDirectory DESC, name ASC")
    fun getFilesByParent(parentPath: String): Flow<List<VirtualFile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: VirtualFile)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFiles(files: List<VirtualFile>)

    @Query("DELETE FROM virtual_files WHERE path = :path")
    suspend fun deleteFileByPath(path: String)

    @Query("DELETE FROM virtual_files WHERE path LIKE :pathPrefix || '%'")
    suspend fun deleteFilesWithPrefix(pathPrefix: String)
}
