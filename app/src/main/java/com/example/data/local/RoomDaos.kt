package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedVideoDao {
    @Query("SELECT * FROM saved_videos WHERE accountScope = :scope ORDER BY savedAtMs DESC")
    fun observeAll(scope: String): Flow<List<SavedVideoEntity>>

    @Query("SELECT * FROM saved_videos WHERE accountScope = :scope AND isShort = 1 ORDER BY savedAtMs DESC")
    fun observeSavedShorts(scope: String): Flow<List<SavedVideoEntity>>

    @Query("SELECT videoId FROM saved_videos WHERE accountScope = :scope")
    fun observeSavedIds(scope: String): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_videos WHERE videoId = :videoId AND accountScope = :scope)")
    suspend fun isSaved(videoId: String, scope: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedVideoEntity)

    @Query("DELETE FROM saved_videos WHERE videoId = :videoId AND accountScope = :scope")
    suspend fun delete(videoId: String, scope: String)
}

@Dao
interface WatchLaterDao {
    @Query("SELECT * FROM watch_later WHERE accountScope = :scope ORDER BY addedAtMs DESC")
    fun observeAll(scope: String): Flow<List<WatchLaterEntity>>

    @Query("SELECT videoId FROM watch_later WHERE accountScope = :scope")
    fun observeIds(scope: String): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM watch_later WHERE videoId = :videoId AND accountScope = :scope)")
    suspend fun exists(videoId: String, scope: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WatchLaterEntity)

    @Query("DELETE FROM watch_later WHERE videoId = :videoId AND accountScope = :scope")
    suspend fun delete(videoId: String, scope: String)
}

@Dao
interface LikedVideoDao {
    @Query("SELECT * FROM liked_videos WHERE accountScope = :scope ORDER BY likedAtMs DESC")
    fun observeAll(scope: String): Flow<List<LikedVideoEntity>>

    @Query("SELECT videoId FROM liked_videos WHERE accountScope = :scope")
    fun observeIds(scope: String): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM liked_videos WHERE videoId = :videoId AND accountScope = :scope)")
    suspend fun isLiked(videoId: String, scope: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LikedVideoEntity)

    @Query("DELETE FROM liked_videos WHERE videoId = :videoId AND accountScope = :scope")
    suspend fun delete(videoId: String, scope: String)
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history WHERE accountScope = :scope ORDER BY watchedAtMs DESC LIMIT :limit")
    fun observeRecent(scope: String, limit: Int = 100): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE videoId = :videoId AND accountScope = :scope LIMIT 1")
    suspend fun getEntry(videoId: String, scope: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WatchHistoryEntity)

    @Query("UPDATE watch_history SET positionMs = :positionMs, durationMs = :durationMs, watchedAtMs = :now WHERE videoId = :videoId AND accountScope = :scope")
    suspend fun updatePosition(videoId: String, scope: String, positionMs: Long, durationMs: Long, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM watch_history WHERE videoId = :videoId AND accountScope = :scope")
    suspend fun deleteOne(videoId: String, scope: String)

    @Query("DELETE FROM watch_history WHERE accountScope = :scope")
    suspend fun clearScope(scope: String)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM local_playlists WHERE accountScope = :scope ORDER BY updatedAtMs DESC")
    fun observePlaylists(scope: String): Flow<List<LocalPlaylistEntity>>

    @Query("SELECT * FROM local_playlists WHERE playlistId = :playlistId LIMIT 1")
    fun observePlaylist(playlistId: String): Flow<LocalPlaylistEntity?>

    @Query("SELECT * FROM local_playlist_items WHERE playlistId = :playlistId ORDER BY sortOrder ASC, addedAtMs ASC")
    fun observeItems(playlistId: String): Flow<List<LocalPlaylistItemEntity>>

    @Query("SELECT COUNT(*) FROM local_playlist_items WHERE playlistId = :playlistId")
    fun observeItemCount(playlistId: String): Flow<Int>

    @Query("SELECT playlistId FROM local_playlist_items WHERE videoId = :videoId")
    suspend fun playlistIdsForVideo(videoId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(entity: LocalPlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: LocalPlaylistItemEntity)

    @Query("UPDATE local_playlists SET title = :title, updatedAtMs = :now WHERE playlistId = :playlistId")
    suspend fun renamePlaylist(playlistId: String, title: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE local_playlists SET thumbnailUrl = :thumb, updatedAtMs = :now WHERE playlistId = :playlistId")
    suspend fun updateThumbnail(playlistId: String, thumb: String?, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM local_playlist_items WHERE playlistId = :playlistId AND videoId = :videoId")
    suspend fun removeItem(playlistId: String, videoId: String)

    @Query("DELETE FROM local_playlists WHERE playlistId = :playlistId")
    suspend fun deletePlaylist(playlistId: String)
}

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions WHERE accountScope = :scope ORDER BY subscribedAtMs DESC")
    fun observeAll(scope: String): Flow<List<SubscriptionEntity>>

    @Query("SELECT channelId FROM subscriptions WHERE accountScope = :scope")
    fun observeIds(scope: String): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM subscriptions WHERE channelId = :channelId AND accountScope = :scope)")
    suspend fun isSubscribed(channelId: String, scope: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SubscriptionEntity)

    @Query("DELETE FROM subscriptions WHERE channelId = :channelId AND accountScope = :scope")
    suspend fun delete(channelId: String, scope: String)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAtMs DESC LIMIT 20")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE `query` = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download_tasks ORDER BY createdAtMs DESC")
    fun observeAllTasks(): Flow<List<DownloadTaskEntity>>

    @Query("SELECT * FROM download_tasks WHERE state = 'COMPLETED' ORDER BY updatedAtMs DESC")
    fun observeCompletedTasks(): Flow<List<DownloadTaskEntity>>

    @Query("SELECT * FROM download_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getTask(taskId: String): DownloadTaskEntity?

    @Query("SELECT * FROM download_tasks WHERE videoId = :videoId AND state = 'COMPLETED' LIMIT 1")
    suspend fun getCompletedForVideo(videoId: String): DownloadTaskEntity?

    @Query("SELECT * FROM download_tasks WHERE state IN ('QUEUED', 'RESOLVING', 'DOWNLOADING', 'MERGING')")
    suspend fun getInFlightTasks(): List<DownloadTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: DownloadTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBatch(batch: DownloadBatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(asset: DownloadAssetEntity)

    @Query("SELECT * FROM download_assets WHERE taskId = :taskId")
    suspend fun getAssetsForTask(taskId: String): List<DownloadAssetEntity>

    @Query("DELETE FROM download_tasks WHERE taskId = :taskId")
    suspend fun deleteTask(taskId: String)

    @Query("DELETE FROM download_assets WHERE taskId = :taskId")
    suspend fun deleteAssets(taskId: String)
}
