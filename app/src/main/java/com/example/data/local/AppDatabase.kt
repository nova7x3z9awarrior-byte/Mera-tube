package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedVideoEntity::class,
        WatchLaterEntity::class,
        LikedVideoEntity::class,
        WatchHistoryEntity::class,
        LocalPlaylistEntity::class,
        LocalPlaylistItemEntity::class,
        SubscriptionEntity::class,
        SearchHistoryEntity::class,
        DownloadBatchEntity::class,
        DownloadTaskEntity::class,
        DownloadAssetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedVideoDao(): SavedVideoDao
    abstract fun watchLaterDao(): WatchLaterDao
    abstract fun likedVideoDao(): LikedVideoDao
    abstract fun watchHistoryDao(): WatchHistoryDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        fun build(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "suii_tube.db"
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}
