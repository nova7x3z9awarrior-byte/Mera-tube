package com.example.data.local

import com.example.account.MediaSessionManager
import com.example.core.PreferenceStore
import com.example.data.media.PlaylistDetailModel
import com.example.data.media.VideoCardItem
import com.example.data.media.YouTubeEngine
import com.liskovsoft.youtubeapi.videoinfo.V2.VideoVote
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRepository(
    private val db: AppDatabase,
    private val sessionManager: MediaSessionManager,
    private val preferenceStore: PreferenceStore,
    private val engine: YouTubeEngine
) {
    private val savedDao = db.savedVideoDao()
    private val watchLaterDao = db.watchLaterDao()
    private val likedDao = db.likedVideoDao()
    private val historyDao = db.watchHistoryDao()
    private val playlistDao = db.playlistDao()
    private val subscriptionDao = db.subscriptionDao()
    private val searchHistoryDao = db.searchHistoryDao()

    private fun scopeFlow(): Flow<String> = sessionManager.session.map { it.accountScope }

    val savedIds: Flow<Set<String>> = scopeFlow().flatMapLatest { scope ->
        savedDao.observeSavedIds(scope).map { it.toSet() }
    }

    val savedVideos: Flow<List<VideoCardItem>> = scopeFlow().flatMapLatest { scope ->
        savedDao.observeAll(scope).map { list ->
            list.map {
                VideoCardItem(
                    videoId = it.videoId,
                    title = it.title,
                    author = it.author,
                    channelId = it.channelId,
                    thumbnailUrl = it.thumbnailUrl,
                    durationText = it.durationText,
                    isShort = it.isShort
                )
            }
        }
    }

    val savedShorts: Flow<List<VideoCardItem>> = scopeFlow().flatMapLatest { scope ->
        savedDao.observeSavedShorts(scope).map { list ->
            list.map {
                VideoCardItem(
                    videoId = it.videoId,
                    title = it.title,
                    author = it.author,
                    channelId = it.channelId,
                    thumbnailUrl = it.thumbnailUrl,
                    durationText = it.durationText,
                    isShort = true
                )
            }
        }
    }

    val watchLaterVideos: Flow<List<VideoCardItem>> = scopeFlow().flatMapLatest { scope ->
        watchLaterDao.observeAll(scope).map { list ->
            list.map {
                VideoCardItem(
                    videoId = it.videoId,
                    title = it.title,
                    author = it.author,
                    channelId = it.channelId,
                    thumbnailUrl = it.thumbnailUrl,
                    durationText = it.durationText
                )
            }
        }
    }

    val watchLaterIds: Flow<Set<String>> = scopeFlow().flatMapLatest { scope ->
        watchLaterDao.observeIds(scope).map { it.toSet() }
    }

    val likedVideos: Flow<List<VideoCardItem>> = scopeFlow().flatMapLatest { scope ->
        likedDao.observeAll(scope).map { list ->
            list.map {
                VideoCardItem(
                    videoId = it.videoId,
                    title = it.title,
                    author = it.author,
                    channelId = it.channelId,
                    thumbnailUrl = it.thumbnailUrl,
                    durationText = it.durationText
                )
            }
        }
    }

    val likedIds: Flow<Set<String>> = scopeFlow().flatMapLatest { scope ->
        likedDao.observeIds(scope).map { it.toSet() }
    }

    val watchHistory: Flow<List<WatchHistoryEntity>> = scopeFlow().flatMapLatest { scope ->
        historyDao.observeRecent(scope)
    }

    val playlists: Flow<List<LocalPlaylistEntity>> = scopeFlow().flatMapLatest { scope ->
        playlistDao.observePlaylists(scope)
    }

    val subscribedChannelIds: Flow<Set<String>> = scopeFlow().flatMapLatest { scope ->
        subscriptionDao.observeIds(scope).map { it.toSet() }
    }

    val subscriptions: Flow<List<SubscriptionEntity>> = scopeFlow().flatMapLatest { scope ->
        subscriptionDao.observeAll(scope)
    }

    val searchHistory: Flow<List<String>> = searchHistoryDao.observeRecent().map { list ->
        list.map { it.query }
    }

    suspend fun toggleSaveBookmark(video: VideoCardItem): Boolean {
        val scope = sessionManager.session.value.accountScope
        val already = savedDao.isSaved(video.videoId, scope)
        if (already) {
            savedDao.delete(video.videoId, scope)
            return false
        } else {
            savedDao.upsert(
                SavedVideoEntity(
                    videoId = video.videoId,
                    accountScope = scope,
                    title = video.title,
                    author = video.author,
                    channelId = video.channelId,
                    thumbnailUrl = video.thumbnailUrl,
                    durationText = video.durationText,
                    isShort = video.isShort
                )
            )
            return true
        }
    }

    suspend fun toggleWatchLater(video: VideoCardItem): Boolean {
        val scope = sessionManager.session.value.accountScope
        val exists = watchLaterDao.exists(video.videoId, scope)
        if (exists) {
            watchLaterDao.delete(video.videoId, scope)
            return false
        } else {
            watchLaterDao.upsert(
                WatchLaterEntity(
                    videoId = video.videoId,
                    accountScope = scope,
                    title = video.title,
                    author = video.author,
                    channelId = video.channelId,
                    thumbnailUrl = video.thumbnailUrl,
                    durationText = video.durationText
                )
            )
            return true
        }
    }

    suspend fun toggleLike(video: VideoCardItem): Boolean {
        val scope = sessionManager.session.value.accountScope
        val liked = likedDao.isLiked(video.videoId, scope)
        if (liked) {
            likedDao.delete(video.videoId, scope)
            engine.voteRemoteVideo(video.videoId, VideoVote.UNLIKE)
            return false
        } else {
            likedDao.upsert(
                LikedVideoEntity(
                    videoId = video.videoId,
                    accountScope = scope,
                    title = video.title,
                    author = video.author,
                    channelId = video.channelId,
                    thumbnailUrl = video.thumbnailUrl,
                    durationText = video.durationText
                )
            )
            engine.voteRemoteVideo(video.videoId, VideoVote.LIKE)
            return true
        }
    }

    suspend fun dislikeVideo(video: VideoCardItem) {
        val scope = sessionManager.session.value.accountScope
        likedDao.delete(video.videoId, scope)
        engine.voteRemoteVideo(video.videoId, VideoVote.DISLIKE)
    }

    suspend fun toggleSubscribe(
        channelId: String,
        title: String,
        handle: String?,
        avatarUrl: String
    ): Boolean {
        val scope = sessionManager.session.value.accountScope
        val sub = subscriptionDao.isSubscribed(channelId, scope)
        if (sub) {
            subscriptionDao.delete(channelId, scope)
            engine.toggleRemoteSubscribe(channelId, subscribe = false)
            return false
        } else {
            subscriptionDao.upsert(
                SubscriptionEntity(
                    channelId = channelId,
                    accountScope = scope,
                    title = title,
                    handle = handle,
                    avatarUrl = avatarUrl
                )
            )
            engine.toggleRemoteSubscribe(channelId, subscribe = true)
            return true
        }
    }

    suspend fun recordWatchStart(video: VideoCardItem, durationMs: Long = 0L) {
        val settings = preferenceStore.settingsFlow.first()
        if (settings.privateBrowsing) return
        val scope = sessionManager.session.value.accountScope
        val existing = historyDao.getEntry(video.videoId, scope)
        historyDao.upsert(
            WatchHistoryEntity(
                videoId = video.videoId,
                accountScope = scope,
                title = video.title,
                author = video.author,
                channelId = video.channelId,
                thumbnailUrl = video.thumbnailUrl,
                durationText = video.durationText,
                positionMs = existing?.positionMs ?: 0L,
                durationMs = if (durationMs > 0L) durationMs else (existing?.durationMs ?: 0L),
                isShort = video.isShort,
                watchedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateWatchPosition(videoId: String, positionMs: Long, durationMs: Long) {
        val settings = preferenceStore.settingsFlow.first()
        if (settings.privateBrowsing || !settings.rememberPlaybackPosition) return
        val scope = sessionManager.session.value.accountScope
        historyDao.updatePosition(videoId, scope, positionMs, durationMs)
    }

    suspend fun getSavedResumeMs(videoId: String): Long {
        val settings = preferenceStore.settingsFlow.first()
        if (!settings.rememberPlaybackPosition) return 0L
        val scope = sessionManager.session.value.accountScope
        val entry = historyDao.getEntry(videoId, scope) ?: return 0L
        if (entry.durationMs > 0L && entry.positionMs >= entry.durationMs - 4_000L) return 0L
        return entry.positionMs
    }

    suspend fun removeHistoryItem(videoId: String) {
        val scope = sessionManager.session.value.accountScope
        historyDao.deleteOne(videoId, scope)
    }

    suspend fun clearHistory() {
        val scope = sessionManager.session.value.accountScope
        historyDao.clearScope(scope)
        engine.clearRemoteHistory()
    }

    suspend fun createPlaylist(title: String, initialVideo: VideoCardItem? = null): String {
        val scope = sessionManager.session.value.accountScope
        val playlistId = "local_pl_${UUID.randomUUID().toString().take(10)}"
        playlistDao.upsertPlaylist(
            LocalPlaylistEntity(
                playlistId = playlistId,
                accountScope = scope,
                title = title.trim(),
                thumbnailUrl = initialVideo?.thumbnailUrl
            )
        )
        if (initialVideo != null) {
            addVideoToPlaylist(playlistId, initialVideo)
        }
        if (sessionManager.session.value.isSignedIn) {
            engine.createRemotePlaylist(title.trim(), initialVideo?.videoId)
        }
        return playlistId
    }

    suspend fun renamePlaylist(playlistId: String, title: String) {
        playlistDao.renamePlaylist(playlistId, title.trim())
    }

    suspend fun deletePlaylist(playlistId: String) {
        playlistDao.deletePlaylist(playlistId)
        if (!playlistId.startsWith("local_pl_")) {
            engine.deleteRemotePlaylist(playlistId)
        }
    }

    suspend fun addVideoToPlaylist(playlistId: String, video: VideoCardItem) {
        val existingCount = playlistDao.observeItems(playlistId).first().size
        playlistDao.upsertItem(
            LocalPlaylistItemEntity(
                playlistId = playlistId,
                videoId = video.videoId,
                title = video.title,
                author = video.author,
                channelId = video.channelId,
                thumbnailUrl = video.thumbnailUrl,
                durationText = video.durationText,
                sortOrder = existingCount
            )
        )
        playlistDao.updateThumbnail(playlistId, video.thumbnailUrl)
        if (!playlistId.startsWith("local_pl_")) {
            engine.addToRemotePlaylist(playlistId, video.videoId)
        }
    }

    suspend fun removeVideoFromPlaylist(playlistId: String, videoId: String) {
        playlistDao.removeItem(playlistId, videoId)
    }

    fun observePlaylistDetail(playlistId: String): Flow<PlaylistDetailModel?> {
        return combine(
            playlistDao.observePlaylist(playlistId),
            playlistDao.observeItems(playlistId)
        ) { pl, items ->
            if (pl == null) null
            else PlaylistDetailModel(
                playlistId = pl.playlistId,
                title = pl.title,
                owner = sessionManager.session.value.activeAccount?.name ?: "You",
                items = items.map {
                    VideoCardItem(
                        videoId = it.videoId,
                        title = it.title,
                        author = it.author,
                        channelId = it.channelId,
                        thumbnailUrl = it.thumbnailUrl,
                        durationText = it.durationText,
                        playlistId = pl.playlistId
                    )
                },
                nextKey = null,
                isLocal = true
            )
        }
    }

    suspend fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        searchHistoryDao.upsert(SearchHistoryEntity(query = clean))
    }

    suspend fun deleteSearchQuery(query: String) {
        searchHistoryDao.delete(query)
    }

    suspend fun clearSearchHistory() {
        searchHistoryDao.clearAll()
    }
}
