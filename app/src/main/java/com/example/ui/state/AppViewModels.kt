package com.example.ui.state

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.account.MediaSessionManager
import com.example.account.SessionState
import com.example.account.SignInFlowState
import com.example.cast.CastCoordinator
import com.example.cast.CastDeviceItem
import com.example.cast.CastUiState
import com.example.core.AppSettings
import com.example.core.DeepLinkTarget
import com.example.core.PreferenceStore
import com.example.core.UrlPolicy
import com.example.core.YoutubeThumbnail
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.LibraryRepository
import com.example.data.local.LocalPlaylistEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.media.ChannelDetail
import com.example.data.media.ChannelSummary
import com.example.data.media.CommentItem
import com.example.data.media.DownloadFormatChoice
import com.example.data.media.FeedGroup
import com.example.data.media.NoticeItem
import com.example.data.media.PlaylistDetailModel
import com.example.data.media.PostEntry
import com.example.data.media.VideoCardItem
import com.example.data.media.YouTubeEngine
import com.example.downloader.DownloadCoordinator
import com.example.downloader.DownloadState
import com.example.player.PlaybackEngine
import com.example.player.PlayerDisplayMode
import com.example.player.PlayerUiState
import com.liskovsoft.youtubeapi.videoinfo.V2.HomeSection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BottomTab(val label: String) {
    HOME("Home"),
    SHORTS("Shorts"),
    DOWNLOADS("Downloads"),
    PROFILE("Profile")
}

enum class HomeCategoryTab(val label: String) {
    HOME("Home"),
    SUBS("Subs"),
    MUSIC("Music"),
    LIVE("Live")
}

enum class SpecialCollectionKind(val title: String) {
    SAVED_SHORTS("Saved Shorts"),
    SAVED_VIDEOS("Saved Videos"),
    WATCH_LATER("Watch later"),
    LIKED_VIDEOS("Liked videos"),
    WATCH_HISTORY("Watch history"),
    ALL_SUBSCRIPTIONS("All subscriptions")
}

enum class ChannelSortFilter(val label: String) {
    LATEST("Latest"),
    POPULAR("Popular"),
    OLDEST("Oldest")
}

sealed interface AppDestination {
    data object RootTabs : AppDestination
    data object Search : AppDestination
    data object Notifications : AppDestination
    data class Channel(val channelIdOrHandle: String) : AppDestination
    data class Playlist(val playlistId: String, val isLocal: Boolean) : AppDestination
    data class Collection(val kind: SpecialCollectionKind) : AppDestination
    data object Settings : AppDestination
    data object Diagnostics : AppDestination
    data object AccountSignIn : AppDestination
}

data class SectionFeedState(
    val items: List<VideoCardItem> = emptyList(),
    val groups: List<FeedGroup> = emptyList(),
    val channels: List<ChannelSummary> = emptyList(),
    val nextKey: String? = null,
    val isLoading: Boolean = false,
    val isAppending: Boolean = false,
    val error: String? = null
)

data class SearchUiState(
    val query: String = "",
    val suggestions: List<String> = emptyList(),
    val results: List<VideoCardItem> = emptyList(),
    val groups: List<FeedGroup> = emptyList(),
    val nextKey: String? = null,
    val isSearching: Boolean = false,
    val hasSubmitted: Boolean = false,
    val error: String? = null
)

data class ChannelScreenState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val detail: ChannelDetail? = null,
    val selectedTabIndex: Int = 0,
    val tabFeeds: Map<Int, List<VideoCardItem>> = emptyMap(),
    val posts: List<PostEntry> = emptyList(),
    val tabLoading: Set<Int> = emptySet(),
    val sortFilter: ChannelSortFilter = ChannelSortFilter.LATEST,
    val inChannelQuery: String = "",
    val inChannelSearchVisible: Boolean = false
)

data class CommentsSheetState(
    val videoId: String = "",
    val isOpen: Boolean = false,
    val isLoading: Boolean = false,
    val comments: List<CommentItem> = emptyList(),
    val totalCount: String? = null,
    val nextKey: String? = null,
    val createKey: String? = null,
    val turnedOff: Boolean = false,
    val isPosting: Boolean = false,
    val error: String? = null
)

data class DownloadSheetState(
    val video: VideoCardItem? = null,
    val isShortMode: Boolean = false,
    val isLoading: Boolean = false,
    val choices: List<DownloadFormatChoice> = emptyList(),
    val selectedIndex: Int = 0,
    val remember30Days: Boolean = true,
    val error: String? = null
)

class MainAppViewModel(
    private val context: Context,
    private val engine: YouTubeEngine,
    private val libraryRepo: LibraryRepository,
    val playbackEngine: PlaybackEngine,
    val downloadCoordinator: DownloadCoordinator,
    val castCoordinator: CastCoordinator,
    val sessionManager: MediaSessionManager,
    val preferenceStore: PreferenceStore
) : ViewModel() {

    val settings: StateFlow<AppSettings> = preferenceStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val session: StateFlow<SessionState> = sessionManager.session
    val signInState: StateFlow<SignInFlowState> = sessionManager.signInState
    val playerState: StateFlow<PlayerUiState> = playbackEngine.state
    val castState: StateFlow<CastUiState> = castCoordinator.state

    val savedIds: StateFlow<Set<String>> = libraryRepo.savedIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val savedVideos: StateFlow<List<VideoCardItem>> = libraryRepo.savedVideos
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val savedShorts: StateFlow<List<VideoCardItem>> = libraryRepo.savedShorts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val watchLaterVideos: StateFlow<List<VideoCardItem>> = libraryRepo.watchLaterVideos
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val watchLaterIds: StateFlow<Set<String>> = libraryRepo.watchLaterIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val likedVideos: StateFlow<List<VideoCardItem>> = libraryRepo.likedVideos
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val likedIds: StateFlow<Set<String>> = libraryRepo.likedIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val watchHistory: StateFlow<List<WatchHistoryEntity>> = libraryRepo.watchHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val playlists: StateFlow<List<LocalPlaylistEntity>> = libraryRepo.playlists
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val subscribedChannelIds: StateFlow<Set<String>> = libraryRepo.subscribedChannelIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val subscriptions: StateFlow<List<SubscriptionEntity>> = libraryRepo.subscriptions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val searchHistory: StateFlow<List<String>> = libraryRepo.searchHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val downloads: StateFlow<List<DownloadTaskEntity>> = downloadCoordinator.allDownloads
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _bottomTab = MutableStateFlow(BottomTab.HOME)
    val bottomTab: StateFlow<BottomTab> = _bottomTab.asStateFlow()

    private val _homeCategory = MutableStateFlow(HomeCategoryTab.HOME)
    val homeCategory: StateFlow<HomeCategoryTab> = _homeCategory.asStateFlow()

    private val _backStack = MutableStateFlow<List<AppDestination>>(listOf(AppDestination.RootTabs))
    val currentDestination: StateFlow<AppDestination> = MutableStateFlow<AppDestination>(AppDestination.RootTabs).also { flow ->
        viewModelScope.launch {
            _backStack.collectLatest { stack ->
                flow.value = stack.lastOrNull() ?: AppDestination.RootTabs
            }
        }
    }
    val canNavigateBack: StateFlow<Boolean> = MutableStateFlow(false).also { flow ->
        viewModelScope.launch {
            _backStack.collectLatest { stack ->
                flow.value = stack.size > 1
            }
        }
    }

    private val _homeState = MutableStateFlow(SectionFeedState(isLoading = true))
    val homeState: StateFlow<SectionFeedState> = _homeState.asStateFlow()

    private val _subsState = MutableStateFlow(SectionFeedState(isLoading = true))
    val subsState: StateFlow<SectionFeedState> = _subsState.asStateFlow()

    private val _musicState = MutableStateFlow(SectionFeedState(isLoading = true))
    val musicState: StateFlow<SectionFeedState> = _musicState.asStateFlow()

    private val _liveState = MutableStateFlow(SectionFeedState(isLoading = true))
    val liveState: StateFlow<SectionFeedState> = _liveState.asStateFlow()

    private val _shortsState = MutableStateFlow(SectionFeedState(isLoading = true))
    val shortsState: StateFlow<SectionFeedState> = _shortsState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _channelState = MutableStateFlow(ChannelScreenState())
    val channelState: StateFlow<ChannelScreenState> = _channelState.asStateFlow()

    private val _playlistDetail = MutableStateFlow<PlaylistDetailModel?>(null)
    val playlistDetail: StateFlow<PlaylistDetailModel?> = _playlistDetail.asStateFlow()
    private val _playlistLoading = MutableStateFlow(false)
    val playlistLoading: StateFlow<Boolean> = _playlistLoading.asStateFlow()

    private val _remotePlaylists = MutableStateFlow<List<VideoCardItem>>(emptyList())
    val remotePlaylists: StateFlow<List<VideoCardItem>> = _remotePlaylists.asStateFlow()

    private val _notices = MutableStateFlow<List<NoticeItem>>(emptyList())
    val notices: StateFlow<List<NoticeItem>> = _notices.asStateFlow()
    private val _noticesLoading = MutableStateFlow(false)
    val noticesLoading: StateFlow<Boolean> = _noticesLoading.asStateFlow()

    private val _commentsSheet = MutableStateFlow(CommentsSheetState())
    val commentsSheet: StateFlow<CommentsSheetState> = _commentsSheet.asStateFlow()

    private val _contextMenuVideo = MutableStateFlow<VideoCardItem?>(null)
    val contextMenuVideo: StateFlow<VideoCardItem?> = _contextMenuVideo.asStateFlow()

    private val _playlistPickerVideo = MutableStateFlow<VideoCardItem?>(null)
    val playlistPickerVideo: StateFlow<VideoCardItem?> = _playlistPickerVideo.asStateFlow()

    private val _downloadSheet = MutableStateFlow<DownloadSheetState?>(null)
    val downloadSheet: StateFlow<DownloadSheetState?> = _downloadSheet.asStateFlow()

    private val _showCastSheet = MutableStateFlow(false)
    val showCastSheet: StateFlow<Boolean> = _showCastSheet.asStateFlow()

    private val _upNextQueue = MutableStateFlow<List<VideoCardItem>>(emptyList())
    val upNextQueue: StateFlow<List<VideoCardItem>> = _upNextQueue.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage = _toastMessage.asSharedFlow()

    private var suggestionJob: Job? = null
    private var playlistObserveJob: Job? = null
    private var lastGeneration: Long = -1L

    init {
        viewModelScope.launch {
            sessionManager.session.collectLatest { sess ->
                if (sess.generation != lastGeneration) {
                    lastGeneration = sess.generation
                    refreshAllSections(force = false)
                    refreshNotices()
                    if (sess.isSignedIn) refreshRemotePlaylists()
                    else _remotePlaylists.value = emptyList()
                }
            }
        }
    }

    fun showMessage(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    fun selectBottomTab(tab: BottomTab) {
        if (tab == BottomTab.SHORTS && _bottomTab.value != BottomTab.SHORTS) {
            ensureShortsLoaded()
        }
        _bottomTab.value = tab
        if (_backStack.value.size > 1) {
            _backStack.value = listOf(AppDestination.RootTabs)
        }
    }

    fun selectHomeCategory(cat: HomeCategoryTab) {
        _homeCategory.value = cat
        when (cat) {
            HomeCategoryTab.HOME -> if (_homeState.value.items.isEmpty()) refreshHome(false)
            HomeCategoryTab.SUBS -> if (_subsState.value.items.isEmpty() && _subsState.value.channels.isEmpty()) refreshSubs()
            HomeCategoryTab.MUSIC -> if (_musicState.value.items.isEmpty()) refreshSection(HomeSection.MUSIC, _musicState)
            HomeCategoryTab.LIVE -> if (_liveState.value.items.isEmpty()) refreshSection(HomeSection.LIVE, _liveState)
        }
    }

    fun navigateTo(dest: AppDestination) {
        if (playbackEngine.state.value.displayMode == PlayerDisplayMode.WATCH_EXPANDED ||
            playbackEngine.state.value.displayMode == PlayerDisplayMode.FULLSCREEN_LANDSCAPE
        ) {
            playbackEngine.minimizeToMiniPlayer()
        }
        when (dest) {
            is AppDestination.Channel -> openChannel(dest.channelIdOrHandle)
            is AppDestination.Playlist -> openPlaylist(dest.playlistId, dest.isLocal)
            is AppDestination.Notifications -> refreshNotices()
            is AppDestination.Search -> Unit
            else -> Unit
        }
        _backStack.update { stack ->
            if (stack.lastOrNull() == dest) stack else stack + dest
        }
    }

    fun navigateBack(): Boolean {
        val currentMode = playbackEngine.state.value.displayMode
        if (currentMode == PlayerDisplayMode.FULLSCREEN_LANDSCAPE) {
            playbackEngine.exitFullscreen()
            return true
        }
        if (currentMode == PlayerDisplayMode.WATCH_EXPANDED) {
            playbackEngine.minimizeToMiniPlayer()
            return true
        }
        val stack = _backStack.value
        if (stack.size > 1) {
            _backStack.value = stack.dropLast(1)
            return true
        }
        if (_bottomTab.value != BottomTab.HOME) {
            _bottomTab.value = BottomTab.HOME
            return true
        }
        return false
    }

    fun handleDeepLink(target: DeepLinkTarget) {
        when (target) {
            is DeepLinkTarget.Video -> {
                val card = VideoCardItem(
                    videoId = target.videoId,
                    title = "Loading video...",
                    author = "",
                    thumbnailUrl = YoutubeThumbnail.hqDefault(target.videoId),
                    playlistId = target.playlistId
                )
                openVideo(card)
                if (target.startSeconds > 0L) {
                    viewModelScope.launch {
                        delay(800L)
                        playbackEngine.seekTo(target.startSeconds * 1000L)
                    }
                }
            }
            is DeepLinkTarget.Shorts -> {
                val card = VideoCardItem(
                    videoId = target.videoId,
                    title = "Short",
                    author = "",
                    thumbnailUrl = YoutubeThumbnail.hqDefault(target.videoId),
                    isShort = true
                )
                _bottomTab.value = BottomTab.SHORTS
                playbackEngine.playShort(card, listOf(card) + _shortsState.value.items)
            }
            is DeepLinkTarget.Channel -> navigateTo(AppDestination.Channel(target.channelIdOrHandle))
            is DeepLinkTarget.Playlist -> navigateTo(AppDestination.Playlist(target.playlistId, isLocal = false))
            is DeepLinkTarget.Search -> {
                navigateTo(AppDestination.Search)
                submitSearch(target.query)
            }
        }
    }

    fun refreshAllSections(force: Boolean = true) {
        refreshHome(force)
        refreshSubs()
        refreshSection(HomeSection.MUSIC, _musicState, force)
        refreshSection(HomeSection.LIVE, _liveState, force)
        refreshSection(HomeSection.SHORTS, _shortsState, force)
    }

    fun refreshHome(forceRefresh: Boolean = true) {
        refreshSection(HomeSection.HOME, _homeState, forceRefresh)
        if (_shortsState.value.items.isEmpty() || forceRefresh) {
            refreshSection(HomeSection.SHORTS, _shortsState, forceRefresh)
        }
    }

    fun ensureShortsLoaded() {
        if (_shortsState.value.items.isEmpty()) {
            refreshSection(HomeSection.SHORTS, _shortsState, forceRefresh = false)
        }
    }

    fun loadMoreHome() {
        val next = _homeState.value.nextKey ?: return
        if (_homeState.value.isAppending || _homeState.value.isLoading) return
        _homeState.update { it.copy(isAppending = true) }
        viewModelScope.launch {
            engine.loadFeed(HomeSection.HOME, nextKey = next, forceRefresh = true)
                .onSuccess { page ->
                    _homeState.update { cur ->
                        cur.copy(
                            items = (cur.items + page.items).distinctBy { it.videoId },
                            nextKey = page.nextKey,
                            isAppending = false
                        )
                    }
                }
                .onFailure { err ->
                    _homeState.update { it.copy(isAppending = false) }
                    showMessage(err.message ?: "Failed to load more videos")
                }
        }
    }

    private fun refreshSection(
        section: HomeSection,
        target: MutableStateFlow<SectionFeedState>,
        forceRefresh: Boolean = true
    ) {
        viewModelScope.launch {
            target.update { it.copy(isLoading = it.items.isEmpty() || forceRefresh, error = null) }
            engine.loadFeed(section, nextKey = null, forceRefresh = forceRefresh)
                .onSuccess { page ->
                    target.update {
                        it.copy(
                            items = page.items,
                            groups = page.groups,
                            nextKey = page.nextKey,
                            isLoading = false,
                            error = null
                        )
                    }
                }
                .onFailure { err ->
                    target.update {
                        it.copy(
                            isLoading = false,
                            error = err.message ?: "Unable to load ${section.name.lowercase()} feed"
                        )
                    }
                }
        }
    }

    fun refreshSubs() {
        viewModelScope.launch {
            _subsState.update { it.copy(isLoading = true, error = null) }
            engine.loadSubscriptionsFeed(null)
                .onSuccess { page ->
                    _subsState.update {
                        it.copy(
                            items = page.items,
                            channels = page.channels,
                            nextKey = page.nextKey,
                            isLoading = false,
                            error = null
                        )
                    }
                }
                .onFailure { err ->
                    _subsState.update {
                        it.copy(
                            isLoading = false,
                            error = err.message ?: "Could not load subscriptions"
                        )
                    }
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchState.update { it.copy(query = query) }
        suggestionJob?.cancel()
        if (query.isBlank()) {
            _searchState.update { it.copy(suggestions = emptyList()) }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(220L)
            val suggestions = engine.searchSuggestions(query)
            _searchState.update { it.copy(suggestions = suggestions) }
        }
    }

    fun submitSearch(query: String = _searchState.value.query) {
        val clean = query.trim()
        if (clean.isBlank()) return
        suggestionJob?.cancel()
        _searchState.update {
            it.copy(
                query = clean,
                isSearching = true,
                hasSubmitted = true,
                suggestions = emptyList(),
                error = null
            )
        }
        viewModelScope.launch {
            if (!settings.value.privateBrowsing) {
                libraryRepo.recordSearch(clean)
            }
            engine.search(clean)
                .onSuccess { page ->
                    _searchState.update {
                        it.copy(
                            results = page.items,
                            groups = page.groups,
                            nextKey = page.nextKey,
                            isSearching = false,
                            error = null
                        )
                    }
                }
                .onFailure { err ->
                    _searchState.update {
                        it.copy(
                            isSearching = false,
                            error = err.message ?: "Search failed"
                        )
                    }
                }
        }
    }

    fun deleteSearchHistoryItem(q: String) {
        viewModelScope.launch { libraryRepo.deleteSearchQuery(q) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { libraryRepo.clearSearchHistory() }
    }

    fun openVideo(video: VideoCardItem, customQueue: List<VideoCardItem>? = null) {
        if (video.isShort) {
            val shortsList = (_shortsState.value.items + listOf(video)).distinctBy { it.videoId }
            _bottomTab.value = BottomTab.SHORTS
            playbackEngine.playShort(video, shortsList)
            return
        }
        val queue = customQueue ?: (_upNextQueue.value + listOf(video) + _homeState.value.items).distinctBy { it.videoId }
        playbackEngine.playVideo(video, queue = queue, displayMode = PlayerDisplayMode.WATCH_EXPANDED)
    }

    fun openDownloadedVideo(task: DownloadTaskEntity) {
        val item = VideoCardItem(
            videoId = task.videoId,
            title = task.title,
            author = task.author,
            channelId = task.channelId,
            thumbnailUrl = task.thumbnailUrl,
            durationText = task.durationText
        )
        val completedQueue = downloads.value
            .filter { it.state == DownloadState.COMPLETED }
            .map {
                VideoCardItem(
                    videoId = it.videoId,
                    title = it.title,
                    author = it.author,
                    channelId = it.channelId,
                    thumbnailUrl = it.thumbnailUrl,
                    durationText = it.durationText
                )
            }
        playbackEngine.playVideo(item, queue = completedQueue.ifEmpty { listOf(item) }, displayMode = PlayerDisplayMode.WATCH_EXPANDED)
    }

    fun toggleBookmarkSave(video: VideoCardItem) {
        viewModelScope.launch {
            val saved = libraryRepo.toggleSaveBookmark(video)
            showMessage(
                when {
                    saved && video.isShort -> "Short saved to Saved Shorts"
                    !saved && video.isShort -> "Removed from Saved Shorts"
                    saved -> "Saved video"
                    else -> "Removed from Saved videos"
                }
            )
        }
    }

    fun toggleWatchLater(video: VideoCardItem) {
        viewModelScope.launch {
            val added = libraryRepo.toggleWatchLater(video)
            showMessage(if (added) "Saved to Watch later" else "Removed from Watch later")
        }
    }

    fun toggleLike(video: VideoCardItem) {
        viewModelScope.launch {
            val liked = libraryRepo.toggleLike(video)
            showMessage(if (liked) "Added to Liked videos" else "Like removed")
        }
    }

    fun dislikeVideo(video: VideoCardItem) {
        viewModelScope.launch {
            libraryRepo.dislikeVideo(video)
            showMessage("Feedback recorded")
        }
    }

    fun toggleSubscribe(channelId: String?, title: String, handle: String? = null, avatarUrl: String = "") {
        val id = channelId?.takeIf { it.isNotBlank() } ?: title.takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            val sub = libraryRepo.toggleSubscribe(id, title.ifBlank { id }, handle, avatarUrl)
            showMessage(if (sub) "Subscribed to $title" else "Unsubscribed")
            _channelState.update { st ->
                val d = st.detail
                if (d != null && d.channelId == id) st.copy(detail = d.copy(subscribed = sub)) else st
            }
        }
    }

    fun openVideoContextMenu(video: VideoCardItem) {
        _contextMenuVideo.value = video
    }

    fun dismissVideoContextMenu() {
        _contextMenuVideo.value = null
    }

    fun openPlaylistPicker(video: VideoCardItem) {
        _contextMenuVideo.value = null
        _playlistPickerVideo.value = video
    }

    fun dismissPlaylistPicker() {
        _playlistPickerVideo.value = null
    }

    fun createPlaylistAndAdd(title: String, initialVideo: VideoCardItem?) {
        if (title.isBlank()) return
        viewModelScope.launch {
            libraryRepo.createPlaylist(title, initialVideo)
            _playlistPickerVideo.value = null
            showMessage(if (initialVideo != null) "Added to \"$title\"" else "Created playlist \"$title\"")
        }
    }

    fun addVideoToPlaylist(playlistId: String, video: VideoCardItem) {
        viewModelScope.launch {
            libraryRepo.addVideoToPlaylist(playlistId, video)
            _playlistPickerVideo.value = null
            showMessage("Saved to playlist")
        }
    }

    fun removeVideoFromPlaylist(playlistId: String, videoId: String) {
        viewModelScope.launch {
            libraryRepo.removeVideoFromPlaylist(playlistId, videoId)
            showMessage("Removed from playlist")
        }
    }

    fun renamePlaylist(playlistId: String, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            libraryRepo.renamePlaylist(playlistId, newTitle)
            showMessage("Playlist renamed")
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            libraryRepo.deletePlaylist(playlistId)
            showMessage("Playlist deleted")
            navigateBack()
        }
    }

    fun playNextInQueue(video: VideoCardItem) {
        _upNextQueue.update { cur -> (listOf(video) + cur.filterNot { it.videoId == video.videoId }) }
        _contextMenuVideo.value = null
        showMessage("Will play next")
    }

    fun shareVideo(video: VideoCardItem) {
        _contextMenuVideo.value = null
        val url = if (video.isShort) {
            "https://www.youtube.com/shorts/${video.videoId}"
        } else {
            "https://youtu.be/${video.videoId}"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, video.title)
            putExtra(Intent.EXTRA_TEXT, "${video.title}\n$url")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share video").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openDownloadSheet(video: VideoCardItem, isShortMode: Boolean = video.isShort) {
        _contextMenuVideo.value = null
        _downloadSheet.value = DownloadSheetState(
            video = video,
            isShortMode = isShortMode,
            isLoading = true,
            remember30Days = settings.value.downloadRemember30Days
        )
        viewModelScope.launch {
            engine.getDownloadChoices(video.videoId)
                .onSuccess { list ->
                    val preferredLabel = settings.value.downloadQuality
                    val defaultIdx = list.indexOfFirst { it.label.contains(preferredLabel, ignoreCase = true) }
                        .takeIf { it >= 0 } ?: 0
                    _downloadSheet.update { cur ->
                        cur?.copy(isLoading = false, choices = list, selectedIndex = defaultIdx, error = null)
                    }
                }
                .onFailure { err ->
                    _downloadSheet.update { cur ->
                        cur?.copy(isLoading = false, error = err.message ?: "Could not inspect downloadable formats")
                    }
                }
        }
    }

    fun selectDownloadChoice(index: Int) {
        _downloadSheet.update { it?.copy(selectedIndex = index) }
    }

    fun toggleDownloadRemember(remember: Boolean) {
        _downloadSheet.update { it?.copy(remember30Days = remember) }
    }

    fun dismissDownloadSheet() {
        _downloadSheet.value = null
    }

    fun confirmDownload() {
        val sheet = _downloadSheet.value ?: return
        val video = sheet.video ?: return
        val choice = sheet.choices.getOrNull(sheet.selectedIndex) ?: return
        _downloadSheet.value = null
        viewModelScope.launch {
            preferenceStore.update {
                it.copy(
                    downloadRemember30Days = sheet.remember30Days,
                    downloadQuality = if (sheet.remember30Days) "${choice.height}p" else it.downloadQuality
                )
            }
            downloadCoordinator.enqueueDownload(video, choice)
            showMessage("Downloading ${choice.label}...")
        }
    }

    fun openCommentsSheet(videoId: String) {
        _commentsSheet.value = CommentsSheetState(videoId = videoId, isOpen = true, isLoading = true)
        viewModelScope.launch {
            engine.loadVideoComments(videoId)
                .onSuccess { page ->
                    _commentsSheet.update {
                        it.copy(
                            isLoading = false,
                            comments = page.comments,
                            totalCount = page.total,
                            nextKey = page.nextKey,
                            createKey = page.createKey,
                            turnedOff = page.turnedOff
                        )
                    }
                }
                .onFailure { err ->
                    _commentsSheet.update { it.copy(isLoading = false, error = err.message ?: "Comments unavailable") }
                }
        }
    }

    fun loadMoreComments() {
        val cur = _commentsSheet.value
        val next = cur.nextKey ?: return
        if (cur.isLoading) return
        _commentsSheet.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            engine.loadVideoComments(cur.videoId, next)
                .onSuccess { page ->
                    _commentsSheet.update {
                        it.copy(
                            isLoading = false,
                            comments = it.comments + page.comments,
                            nextKey = page.nextKey
                        )
                    }
                }
                .onFailure { _commentsSheet.update { it.copy(isLoading = false) } }
        }
    }

    fun postComment(text: String) {
        val cur = _commentsSheet.value
        val createKey = cur.createKey ?: return
        val clean = text.trim()
        if (clean.isBlank()) return
        _commentsSheet.update { it.copy(isPosting = true) }
        viewModelScope.launch {
            engine.postVideoComment(createKey, cur.videoId, clean)
                .onSuccess {
                    showMessage("Comment posted")
                    openCommentsSheet(cur.videoId)
                }
                .onFailure { err ->
                    _commentsSheet.update { it.copy(isPosting = false) }
                    showMessage(err.message ?: "Sign in to post comments")
                }
        }
    }

    fun dismissCommentsSheet() {
        _commentsSheet.update { it.copy(isOpen = false) }
    }

    private fun openChannel(channelIdOrHandle: String) {
        _channelState.value = ChannelScreenState(isLoading = true)
        viewModelScope.launch {
            engine.loadChannelDetail(channelIdOrHandle)
                .onSuccess { detail ->
                    _channelState.update {
                        it.copy(
                            isLoading = false,
                            detail = detail,
                            selectedTabIndex = 0,
                            tabFeeds = mapOf(0 to detail.initialFeed.items),
                            error = null
                        )
                    }
                }
                .onFailure { err ->
                    _channelState.update {
                        it.copy(isLoading = false, error = err.message ?: "Failed to load channel")
                    }
                }
        }
    }

    fun selectChannelTab(index: Int) {
        val detail = _channelState.value.detail ?: return
        _channelState.update { it.copy(selectedTabIndex = index) }
        val tab = detail.tabs.getOrNull(index) ?: return
        if (tab.title.equals("Posts", ignoreCase = true) || tab.title.equals("Community", ignoreCase = true)) {
            if (_channelState.value.posts.isEmpty()) {
                _channelState.update { it.copy(tabLoading = it.tabLoading + index) }
                viewModelScope.launch {
                    engine.loadChannelPostsFeed(detail.channelId)
                        .onSuccess { list ->
                            _channelState.update { it.copy(posts = list, tabLoading = it.tabLoading - index) }
                        }
                        .onFailure { _channelState.update { it.copy(tabLoading = it.tabLoading - index) } }
                }
            }
            return
        }
        if (!_channelState.value.tabFeeds.containsKey(index)) {
            _channelState.update { it.copy(tabLoading = it.tabLoading + index) }
            viewModelScope.launch {
                engine.loadChannelTabFeed(detail.channelId, tab.browseId, tab.params)
                    .onSuccess { feed ->
                        _channelState.update {
                            it.copy(
                                tabFeeds = it.tabFeeds + (index to feed.items),
                                tabLoading = it.tabLoading - index
                            )
                        }
                    }
                    .onFailure { _channelState.update { it.copy(tabLoading = it.tabLoading - index) } }
            }
        }
    }

    fun setChannelSortFilter(filter: ChannelSortFilter) {
        _channelState.update { it.copy(sortFilter = filter) }
    }

    fun toggleInChannelSearch() {
        _channelState.update {
            val next = !it.inChannelSearchVisible
            it.copy(inChannelSearchVisible = next, inChannelQuery = if (!next) "" else it.inChannelQuery)
        }
    }

    fun updateInChannelQuery(q: String) {
        _channelState.update { it.copy(inChannelQuery = q) }
    }

    private fun openPlaylist(playlistId: String, isLocal: Boolean) {
        playlistObserveJob?.cancel()
        if (isLocal || playlistId.startsWith("local_pl_")) {
            _playlistLoading.value = false
            playlistObserveJob = viewModelScope.launch {
                libraryRepo.observePlaylistDetail(playlistId).collectLatest { model ->
                    _playlistDetail.value = model
                }
            }
        } else {
            _playlistLoading.value = true
            _playlistDetail.value = null
            viewModelScope.launch {
                engine.loadRemotePlaylist(playlistId)
                    .onSuccess {
                        _playlistDetail.value = it
                        _playlistLoading.value = false
                    }
                    .onFailure { err ->
                        _playlistLoading.value = false
                        showMessage(err.message ?: "Unable to load playlist")
                    }
            }
        }
    }

    fun refreshRemotePlaylists() {
        viewModelScope.launch {
            engine.loadRemotePlaylists().onSuccess { _remotePlaylists.value = it }
        }
    }

    fun refreshNotices() {
        viewModelScope.launch {
            _noticesLoading.value = true
            engine.loadNotifications()
                .onSuccess { _notices.value = it }
            _noticesLoading.value = false
        }
    }

    fun dismissNotice(notice: NoticeItem) {
        _notices.update { list -> list.filterNot { it == notice } }
        val key = notice.hideKey ?: return
        viewModelScope.launch { engine.dismissNotification(key) }
    }

    fun removeHistoryItem(videoId: String) {
        viewModelScope.launch { libraryRepo.removeHistoryItem(videoId) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            libraryRepo.clearHistory()
            showMessage("Watch history cleared")
        }
    }

    fun openCastSheet() {
        _showCastSheet.value = true
        castCoordinator.startDiscovery()
    }

    fun closeCastSheet() {
        _showCastSheet.value = false
    }

    fun castCurrentVideoTo(device: CastDeviceItem) {
        val current = playbackEngine.state.value.currentVideo ?: return
        val downloaded = downloads.value.firstOrNull {
            it.videoId == current.videoId && it.state == DownloadState.COMPLETED
        }
        castCoordinator.castVideo(device, current.videoId, current.title, downloaded?.localFilePath)
    }

    fun openUrlOrFail(rawUrl: String): Boolean {
        val parsed = UrlPolicy.parseYouTubeTarget(rawUrl)
        if (parsed != null) {
            handleDeepLink(parsed)
            return true
        }
        return false
    }
}
