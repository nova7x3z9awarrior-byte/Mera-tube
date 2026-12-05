package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_videos",
    primaryKeys = ["videoId", "accountScope"],
    indices = [Index(value = ["accountScope", "savedAtMs"])]
)
data class SavedVideoEntity(
    val videoId: String,
    val accountScope: String,
    val title: String,
    val author: String,
    val channelId: String?,
    val thumbnailUrl: String,
    val durationText: String?,
    val isShort: Boolean,
    val savedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "watch_later",
    primaryKeys = ["videoId", "accountScope"],
    indices = [Index(value = ["accountScope", "addedAtMs"])]
)
data class WatchLaterEntity(
    val videoId: String,
    val accountScope: String,
    val title: String,
    val author: String,
    val channelId: String?,
    val thumbnailUrl: String,
    val durationText: String?,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "liked_videos",
    primaryKeys = ["videoId", "accountScope"],
    indices = [Index(value = ["accountScope", "likedAtMs"])]
)
data class LikedVideoEntity(
    val videoId: String,
    val accountScope: String,
    val title: String,
    val author: String,
    val channelId: String?,
    val thumbnailUrl: String,
    val durationText: String?,
    val likedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "watch_history",
    primaryKeys = ["videoId", "accountScope"],
    indices = [Index(value = ["accountScope", "watchedAtMs"])]
)
data class WatchHistoryEntity(
    val videoId: String,
    val accountScope: String,
    val title: String,
    val author: String,
    val channelId: String?,
    val thumbnailUrl: String,
    val durationText: String?,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShort: Boolean = false,
    val watchedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "local_playlists",
    indices = [Index(value = ["accountScope", "updatedAtMs"])]
)
data class LocalPlaylistEntity(
    @PrimaryKey val playlistId: String,
    val accountScope: String,
    val title: String,
    val description: String = "",
    val thumbnailUrl: String? = null,
    val isRemoteSynced: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "local_playlist_items",
    primaryKeys = ["playlistId", "videoId"],
    foreignKeys = [
        ForeignKey(
            entity = LocalPlaylistEntity::class,
            parentColumns = ["playlistId"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["playlistId", "sortOrder"])]
)
data class LocalPlaylistItemEntity(
    val playlistId: String,
    val videoId: String,
    val title: String,
    val author: String,
    val channelId: String?,
    val thumbnailUrl: String,
    val durationText: String?,
    val setVideoId: String? = null,
    val sortOrder: Int = 0,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "subscriptions",
    primaryKeys = ["channelId", "accountScope"],
    indices = [Index(value = ["accountScope", "subscribedAtMs"])]
)
data class SubscriptionEntity(
    val channelId: String,
    val accountScope: String,
    val title: String,
    val handle: String? = null,
    val avatarUrl: String,
    val hasNewContent: Boolean = false,
    val subscribedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "download_batches")
data class DownloadBatchEntity(
    @PrimaryKey val batchId: String,
    val title: String,
    val totalCount: Int,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "download_tasks",
    indices = [Index(value = ["videoId"]), Index(value = ["state", "updatedAtMs"])]
)
data class DownloadTaskEntity(
    @PrimaryKey val taskId: String,
    val videoId: String,
    val batchId: String? = null,
    val title: String,
    val author: String,
    val channelId: String?,
    val thumbnailUrl: String,
    val durationText: String?,
    val qualityLabel: String,
    val targetHeight: Int,
    val isAudioOnly: Boolean,
    val mimeType: String,
    val state: String, // QUEUED, RESOLVING, DOWNLOADING, MERGING, PAUSED, COMPLETED, FAILED, CANCELLED
    val progress: Float = 0f,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val executionGeneration: Long = 1L,
    val workRequestId: String? = null,
    val localFilePath: String? = null,
    val contentUri: String? = null,
    val errorMessage: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "download_assets",
    foreignKeys = [
        ForeignKey(
            entity = DownloadTaskEntity::class,
            parentColumns = ["taskId"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class DownloadAssetEntity(
    @PrimaryKey val assetId: String,
    val taskId: String,
    val kind: String, // VIDEO, AUDIO, MUXED, SUBTITLE
    val sourceUrl: String,
    val tempFilePath: String,
    val mimeType: String,
    val expectedBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val completed: Boolean = false
)
