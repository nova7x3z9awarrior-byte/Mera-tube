package com.example

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.HapticsController
import com.example.core.PipSupport
import com.example.core.UrlPolicy
import com.example.downloader.DownloadState
import com.example.player.PlayerDisplayMode
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.DownloadQualitySheet
import com.example.ui.components.FlowBottomBar
import com.example.ui.components.PlaylistPickerDialog
import com.example.ui.components.SuiiHomeHeader
import com.example.ui.components.VideoContextMenuSheet
import com.example.ui.screens.AccountSignInScreen
import com.example.ui.screens.CastDevicesBottomSheet
import com.example.ui.screens.ChannelScreen
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomePagerScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SavedShortsGridScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.WatchAndMiniPlayerOverlay
import com.example.ui.state.AppDestination
import com.example.ui.state.BottomTab
import com.example.ui.state.HomeCategoryTab
import com.example.ui.state.MainAppViewModel
import com.example.ui.state.SpecialCollectionKind
import com.example.ui.theme.FlowColors
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.SuiiTubeTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    private val appViewModel: MainAppViewModel by viewModel()
    private val inSystemPip = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        (application as? App)?.startMediaRuntime()
        handleIncomingIntent(intent)

        setContent {
            val settings by appViewModel.settings.collectAsStateWithLifecycle()
            val playerState by appViewModel.playerState.collectAsStateWithLifecycle()

            LaunchedEffect(settings.hapticsEnabled) {
                HapticsController.enabled = settings.hapticsEnabled
            }

            LaunchedEffect(
                playerState.displayMode,
                playerState.isPlaying,
                settings.autoPipEnabled,
                playerState.videoWidth,
                playerState.videoHeight
            ) {
                val shouldAutoPip = settings.autoPipEnabled &&
                    playerState.isPlaying &&
                    (playerState.displayMode == PlayerDisplayMode.WATCH_EXPANDED ||
                        playerState.displayMode == PlayerDisplayMode.FULLSCREEN_LANDSCAPE)
                PipSupport.updateAutoEnter(
                    activity = this@MainActivity,
                    shouldAutoEnter = shouldAutoPip,
                    aspectWidth = playerState.videoWidth,
                    aspectHeight = playerState.videoHeight
                )
            }

            SuiiTubeTheme(themeMode = settings.themeMode) {
                SuiiTubeRootApp(
                    vm = appViewModel,
                    isSystemPip = inSystemPip.value
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val ps = appViewModel.playerState.value
        val s = appViewModel.settings.value
        if (s.autoPipEnabled &&
            ps.isPlaying &&
            (ps.displayMode == PlayerDisplayMode.WATCH_EXPANDED ||
                ps.displayMode == PlayerDisplayMode.FULLSCREEN_LANDSCAPE)
        ) {
            PipSupport.enterPip(this, ps.videoWidth, ps.videoHeight)
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !inSystemPip.value) {
            appViewModel.playbackEngine.pauseForAppBackgroundIfNeeded()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inSystemPip.value = isInPictureInPictureMode
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val rawUrl = when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND -> UrlPolicy.extractFirstYouTubeUrl(intent.getStringExtra(Intent.EXTRA_TEXT))
            else -> null
        } ?: return

        UrlPolicy.parseYouTubeTarget(rawUrl)?.let { target ->
            appViewModel.handleDeepLink(target)
        }
    }
}

@Composable
private fun SuiiTubeRootApp(
    vm: MainAppViewModel,
    isSystemPip: Boolean
) {
    val palette = LocalAppPalette.current
    val scope = rememberCoroutineScope()

    val settings by vm.settings.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val signInState by vm.signInState.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val castState by vm.castState.collectAsStateWithLifecycle()

    val bottomTab by vm.bottomTab.collectAsStateWithLifecycle()
    val homeCategory by vm.homeCategory.collectAsStateWithLifecycle()
    val destination by vm.currentDestination.collectAsStateWithLifecycle()
    val canNavigateBack by vm.canNavigateBack.collectAsStateWithLifecycle()

    val homeState by vm.homeState.collectAsStateWithLifecycle()
    val subsState by vm.subsState.collectAsStateWithLifecycle()
    val musicState by vm.musicState.collectAsStateWithLifecycle()
    val liveState by vm.liveState.collectAsStateWithLifecycle()
    val shortsState by vm.shortsState.collectAsStateWithLifecycle()

    val searchState by vm.searchState.collectAsStateWithLifecycle()
    val channelState by vm.channelState.collectAsStateWithLifecycle()
    val playlistDetail by vm.playlistDetail.collectAsStateWithLifecycle()
    val playlistLoading by vm.playlistLoading.collectAsStateWithLifecycle()
    val remotePlaylists by vm.remotePlaylists.collectAsStateWithLifecycle()
    val notices by vm.notices.collectAsStateWithLifecycle()
    val noticesLoading by vm.noticesLoading.collectAsStateWithLifecycle()

    val savedIds by vm.savedIds.collectAsStateWithLifecycle()
    val savedVideos by vm.savedVideos.collectAsStateWithLifecycle()
    val savedShorts by vm.savedShorts.collectAsStateWithLifecycle()
    val watchLaterVideos by vm.watchLaterVideos.collectAsStateWithLifecycle()
    val watchLaterIds by vm.watchLaterIds.collectAsStateWithLifecycle()
    val likedVideos by vm.likedVideos.collectAsStateWithLifecycle()
    val likedIds by vm.likedIds.collectAsStateWithLifecycle()
    val watchHistory by vm.watchHistory.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val subscribedIds by vm.subscribedChannelIds.collectAsStateWithLifecycle()
    val subscriptions by vm.subscriptions.collectAsStateWithLifecycle()
    val searchHistory by vm.searchHistory.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()

    val commentsSheet by vm.commentsSheet.collectAsStateWithLifecycle()
    val contextMenuVideo by vm.contextMenuVideo.collectAsStateWithLifecycle()
    val playlistPickerVideo by vm.playlistPickerVideo.collectAsStateWithLifecycle()
    val downloadSheet by vm.downloadSheet.collectAsStateWithLifecycle()
    val showCastSheet by vm.showCastSheet.collectAsStateWithLifecycle()

    var toastText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        vm.toastMessage.collectLatest { msg ->
            toastText = msg
            delay(2200L)
            if (toastText == msg) toastText = null
        }
    }

    // Request POST_NOTIFICATIONS runtime permission cleanly on Android 13+ when queuing downloads
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* proceeding regardless of permission denial */ }

    val activeDownloadCount = remember(downloads) {
        downloads.count {
            it.state in setOf(
                DownloadState.QUEUED,
                DownloadState.RESOLVING,
                DownloadState.DOWNLOADING,
                DownloadState.MERGING
            )
        }
    }

    BackHandler(enabled = canNavigateBack || bottomTab != BottomTab.HOME) {
        vm.navigateBack()
    }

    val categories = remember { HomeCategoryTab.entries }
    val homePagerState = rememberPagerState(
        initialPage = categories.indexOf(homeCategory).coerceAtLeast(0),
        pageCount = { categories.size }
    )

    LaunchedEffect(homePagerState.settledPage) {
        val cat = categories.getOrNull(homePagerState.settledPage) ?: HomeCategoryTab.HOME
        if (cat != homeCategory) {
            vm.selectHomeCategory(cat)
        }
    }

    val pagerProgress = remember(homePagerState) {
        mutableStateOf(0f)
    }
    LaunchedEffect(homePagerState) {
        snapshotFlow {
            homePagerState.currentPage + homePagerState.currentPageOffsetFraction
        }.collectLatest { p ->
            pagerProgress.value = p
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        when (val dest = destination) {
            AppDestination.RootTabs -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (bottomTab == BottomTab.HOME) {
                        SuiiHomeHeader(
                            categories = categories,
                            pagerProgress = pagerProgress.value,
                            unreadNoticeCount = notices.size,
                            isCasting = castState.connectedDevice != null,
                            onSelectCategory = { idx ->
                                scope.launch { homePagerState.animateScrollToPage(idx) }
                                vm.selectHomeCategory(categories[idx])
                            },
                            onNotificationsClick = { vm.navigateTo(AppDestination.Notifications) },
                            onOpenFullSearch = { query ->
                                vm.navigateTo(AppDestination.Search)
                                if (query.isNotBlank()) vm.submitSearch(query)
                            },
                            onOpenCastSheet = { vm.openCastSheet() }
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (bottomTab) {
                            BottomTab.HOME -> {
                                HomePagerScreen(
                                    pagerState = homePagerState,
                                    categories = categories,
                                    homeState = homeState,
                                    subsState = subsState,
                                    musicState = musicState,
                                    liveState = liveState,
                                    shortsItems = shortsState.items,
                                    localSubscriptions = subscriptions,
                                    savedIds = savedIds,
                                    likedIds = likedIds,
                                    hideShorts = settings.hideShorts,
                                    isSignedIn = session.isSignedIn,
                                    onRefreshHome = { vm.refreshHome(true) },
                                    onLoadMoreHome = { vm.loadMoreHome() },
                                    onRefreshSubs = { vm.refreshSubs() },
                                    onRefreshMusic = { vm.refreshAllSections(true) },
                                    onRefreshLive = { vm.refreshAllSections(true) },
                                    onOpenVideo = { v, q -> vm.openVideo(v, q) },
                                    onOpenChannel = { chId -> vm.navigateTo(AppDestination.Channel(chId)) },
                                    onOpenAllSubscriptions = {
                                        vm.navigateTo(AppDestination.Collection(SpecialCollectionKind.ALL_SUBSCRIPTIONS))
                                    },
                                    onOpenSignIn = { vm.navigateTo(AppDestination.AccountSignIn) },
                                    onToggleLike = { v -> vm.toggleLike(v) },
                                    onOpenComments = { v -> vm.openCommentsSheet(v.videoId) },
                                    onToggleBookmark = { v -> vm.toggleBookmarkSave(v) },
                                    onOpenMenu = { v -> vm.openVideoContextMenu(v) }
                                )
                            }

                            BottomTab.SHORTS -> {
                                ShortsScreen(
                                    shortsState = shortsState,
                                    player = vm.playbackEngine.player,
                                    playerState = playerState,
                                    savedIds = savedIds,
                                    likedIds = likedIds,
                                    subscribedChannelIds = subscribedIds,
                                    onPlayShort = { s, queue -> vm.playbackEngine.playShort(s, queue) },
                                    onTogglePlayPause = { vm.playbackEngine.togglePlayPause() },
                                    onToggleLike = { s -> vm.toggleLike(s) },
                                    onDislike = { s -> vm.dislikeVideo(s) },
                                    onToggleSave = { s -> vm.toggleBookmarkSave(s) },
                                    onOpenComments = { s -> vm.openCommentsSheet(s.videoId) },
                                    onShare = { s -> vm.shareVideo(s) },
                                    onDownloadShort = { s -> vm.openDownloadSheet(s, isShortMode = true) },
                                    onOpenChannel = { chId -> vm.navigateTo(AppDestination.Channel(chId)) },
                                    onToggleSubscribe = { s -> vm.toggleSubscribe(s.channelId, s.author, null, s.authorAvatarUrl) },
                                    onOpenSearch = { vm.navigateTo(AppDestination.Search) },
                                    onRetry = { vm.refreshAllSections(true) }
                                )
                            }

                            BottomTab.DOWNLOADS -> {
                                DownloadsScreen(
                                    tasks = downloads,
                                    onPlayOffline = { task -> vm.openDownloadedVideo(task) },
                                    onPause = { id -> vm.downloadCoordinator.pause(id) },
                                    onResume = { id -> vm.downloadCoordinator.resume(id) },
                                    onCancel = { id -> vm.downloadCoordinator.cancel(id) },
                                    onDelete = { id -> vm.downloadCoordinator.delete(id) },
                                    onCreateShareIntent = { task -> vm.downloadCoordinator.createShareIntent(task) }
                                )
                            }

                            BottomTab.PROFILE -> {
                                ProfileScreen(
                                    session = session,
                                    history = watchHistory,
                                    savedShorts = savedShorts,
                                    savedVideos = savedVideos,
                                    watchLater = watchLaterVideos,
                                    likedVideos = likedVideos,
                                    downloadCount = downloads.count { it.state == DownloadState.COMPLETED },
                                    localPlaylists = playlists,
                                    remotePlaylists = remotePlaylists,
                                    onOpenAccounts = { vm.navigateTo(AppDestination.AccountSignIn) },
                                    onOpenNotifications = { vm.navigateTo(AppDestination.Notifications) },
                                    onOpenSearch = { vm.navigateTo(AppDestination.Search) },
                                    onOpenSettings = { vm.navigateTo(AppDestination.Settings) },
                                    onOpenOwnChannel = { chId -> vm.navigateTo(AppDestination.Channel(chId)) },
                                    onOpenCollection = { kind -> vm.navigateTo(AppDestination.Collection(kind)) },
                                    onOpenDownloads = { vm.selectBottomTab(BottomTab.DOWNLOADS) },
                                    onOpenPlaylist = { id, isLocal -> vm.navigateTo(AppDestination.Playlist(id, isLocal)) },
                                    onCreatePlaylist = { title -> vm.createPlaylistAndAdd(title, null) },
                                    onOpenVideo = { v -> vm.openVideo(v) }
                                )
                            }
                        }
                    }

                    FlowBottomBar(
                        currentTab = bottomTab,
                        activeDownloadCount = activeDownloadCount,
                        activeAccount = session.activeAccount,
                        onSelectTab = { vm.selectBottomTab(it) }
                    )
                }
            }

            AppDestination.Search -> {
                SearchScreen(
                    state = searchState,
                    history = searchHistory,
                    savedIds = savedIds,
                    likedIds = likedIds,
                    onBack = { vm.navigateBack() },
                    onQueryChange = { vm.updateSearchQuery(it) },
                    onSubmitSearch = { vm.submitSearch(it) },
                    onDeleteHistory = { vm.deleteSearchHistoryItem(it) },
                    onClearHistory = { vm.clearSearchHistory() },
                    onOpenVideo = { v, q -> vm.openVideo(v, q) },
                    onOpenChannel = { chId -> vm.navigateTo(AppDestination.Channel(chId)) },
                    onToggleLike = { v -> vm.toggleLike(v) },
                    onOpenComments = { v -> vm.openCommentsSheet(v.videoId) },
                    onToggleBookmark = { v -> vm.toggleBookmarkSave(v) },
                    onOpenMenu = { v -> vm.openVideoContextMenu(v) }
                )
            }

            AppDestination.Notifications -> {
                NotificationsScreen(
                    notices = notices,
                    isLoading = noticesLoading,
                    isSignedIn = session.isSignedIn,
                    onBack = { vm.navigateBack() },
                    onRefresh = { vm.refreshNotices() },
                    onOpenVideo = { v -> vm.openVideo(v) },
                    onDismissNotice = { n -> vm.dismissNotice(n) },
                    onOpenSignIn = { vm.navigateTo(AppDestination.AccountSignIn) }
                )
            }

            is AppDestination.Channel -> {
                ChannelScreen(
                    state = channelState,
                    subscribedChannelIds = subscribedIds,
                    savedIds = savedIds,
                    likedIds = likedIds,
                    onBack = { vm.navigateBack() },
                    onToggleInChannelSearch = { vm.toggleInChannelSearch() },
                    onQueryChange = { vm.updateInChannelQuery(it) },
                    onSelectTab = { idx -> vm.selectChannelTab(idx) },
                    onSelectSortFilter = { f -> vm.setChannelSortFilter(f) },
                    onToggleSubscribe = { chId, title, handle, avatar ->
                        vm.toggleSubscribe(chId, title, handle, avatar)
                    },
                    onOpenVideo = { v, q -> vm.openVideo(v, q) },
                    onToggleLike = { v -> vm.toggleLike(v) },
                    onOpenComments = { v -> vm.openCommentsSheet(v.videoId) },
                    onToggleBookmark = { v -> vm.toggleBookmarkSave(v) },
                    onOpenMenu = { v -> vm.openVideoContextMenu(v) }
                )
            }

            is AppDestination.Playlist -> {
                PlaylistDetailScreen(
                    detail = playlistDetail,
                    isLoading = playlistLoading,
                    savedIds = savedIds,
                    likedIds = likedIds,
                    onBack = { vm.navigateBack() },
                    onPlayAll = { items, _ -> vm.openVideo(items.first(), items) },
                    onOpenVideo = { v, q -> vm.openVideo(v, q) },
                    onRemoveFromLocalPlaylist = { plId, vid -> vm.removeVideoFromPlaylist(plId, vid) },
                    onRenameLocalPlaylist = { plId, title -> vm.renamePlaylist(plId, title) },
                    onDeleteLocalPlaylist = { plId -> vm.deletePlaylist(plId) },
                    onToggleBookmark = { v -> vm.toggleBookmarkSave(v) },
                    onToggleLike = { v -> vm.toggleLike(v) },
                    onOpenMenu = { v -> vm.openVideoContextMenu(v) }
                )
            }

            is AppDestination.Collection -> {
                when (dest.kind) {
                    SpecialCollectionKind.SAVED_SHORTS -> {
                        SavedShortsGridScreen(
                            shorts = savedShorts,
                            onBack = { vm.navigateBack() },
                            onOpenShort = { s, queue -> vm.openVideo(s.copy(isShort = true), queue) },
                            onRemoveSaved = { s -> vm.toggleBookmarkSave(s) }
                        )
                    }
                    else -> {
                        val items = when (dest.kind) {
                            SpecialCollectionKind.SAVED_VIDEOS -> savedVideos
                            SpecialCollectionKind.WATCH_LATER -> watchLaterVideos
                            SpecialCollectionKind.LIKED_VIDEOS -> likedVideos
                            else -> emptyList()
                        }
                        CollectionDetailScreen(
                            kind = dest.kind,
                            items = items,
                            history = watchHistory,
                            subscriptions = subscriptions,
                            savedIds = savedIds,
                            likedIds = likedIds,
                            onBack = { vm.navigateBack() },
                            onOpenVideo = { v, q -> vm.openVideo(v, q) },
                            onOpenChannel = { chId -> vm.navigateTo(AppDestination.Channel(chId)) },
                            onToggleLike = { v -> vm.toggleLike(v) },
                            onOpenComments = { v -> vm.openCommentsSheet(v.videoId) },
                            onToggleBookmark = { v -> vm.toggleBookmarkSave(v) },
                            onOpenMenu = { v -> vm.openVideoContextMenu(v) },
                            onRemoveHistory = { vid -> vm.removeHistoryItem(vid) },
                            onClearHistory = { vm.clearHistory() },
                            onToggleSubscribe = { sub ->
                                vm.toggleSubscribe(sub.channelId, sub.title, sub.handle, sub.avatarUrl)
                            }
                        )
                    }
                }
            }

            AppDestination.Settings -> {
                SettingsScreen(
                    settings = settings,
                    preferenceStore = vm.preferenceStore,
                    onBack = { vm.navigateBack() },
                    onOpenDiagnostics = { vm.navigateTo(AppDestination.Diagnostics) },
                    onMessage = { vm.showMessage(it) }
                )
            }

            AppDestination.Diagnostics -> {
                DiagnosticsScreen(
                    onBack = { vm.navigateBack() },
                    onMessage = { vm.showMessage(it) }
                )
            }

            AppDestination.AccountSignIn -> {
                AccountSignInScreen(
                    session = session,
                    signInState = signInState,
                    onBack = { vm.navigateBack() },
                    onStartSignIn = { vm.sessionManager.startDeviceCodeSignIn() },
                    onCancelSignIn = { vm.sessionManager.cancelSignIn() },
                    onSwitchAccount = { id -> scope.launch { vm.sessionManager.switchAccount(id) } },
                    onSignOutAccount = { id -> scope.launch { vm.sessionManager.signOutAccount(id) } }
                )
            }
        }

        // Watch / Landscape Fullscreen / Floating Draggable+Resizable Mini-Player Overlay
        if (playerState.displayMode != PlayerDisplayMode.HIDDEN &&
            playerState.displayMode != PlayerDisplayMode.SHORTS_EMBEDDED
        ) {
            WatchAndMiniPlayerOverlay(
                player = vm.playbackEngine.player,
                playerState = playerState,
                settings = settings,
                savedIds = savedIds,
                likedIds = likedIds,
                subscribedChannelIds = subscribedIds,
                isSystemPip = isSystemPip,
                onTogglePlayPause = { vm.playbackEngine.togglePlayPause() },
                onSeekTo = { ms -> vm.playbackEngine.seekTo(ms) },
                onSeekBy = { delta -> vm.playbackEngine.seekBy(delta) },
                onPlayNext = { vm.playbackEngine.playNext() },
                onPlayPrevious = { vm.playbackEngine.playPrevious() },
                onMinimizeToMini = { vm.playbackEngine.minimizeToMiniPlayer() },
                onExpandFromMini = { vm.playbackEngine.expandFromMiniPlayer() },
                onClosePlayer = { vm.playbackEngine.setDisplayMode(PlayerDisplayMode.HIDDEN) },
                onEnterFullscreen = { vm.playbackEngine.enterFullscreen() },
                onExitFullscreen = { vm.playbackEngine.exitFullscreen() },
                onSelectQuality = { h -> vm.playbackEngine.selectQuality(h) },
                onSelectSpeed = { spd -> vm.playbackEngine.setPlaybackSpeed(spd) },
                onSelectAudioLang = { lang -> vm.playbackEngine.selectAudioLanguage(lang) },
                onSelectCaption = { id -> vm.playbackEngine.selectCaption(id) },
                onToggleRepeat = { vm.playbackEngine.toggleRepeat() },
                onToggleAutoplay = { enabled ->
                    scope.launch { vm.preferenceStore.update { it.copy(autoplayEnabled = enabled) } }
                },
                onOpenCast = { vm.openCastSheet() },
                onToggleLike = { v -> vm.toggleLike(v) },
                onDislike = { v -> vm.dislikeVideo(v) },
                onToggleSave = { v -> vm.toggleBookmarkSave(v) },
                onSaveToPlaylist = { v -> vm.openPlaylistPicker(v) },
                onDownload = { v -> vm.openDownloadSheet(v) },
                onShare = { v -> vm.shareVideo(v) },
                onOpenComments = { v -> vm.openCommentsSheet(v.videoId) },
                onToggleSubscribe = { chId, title, avatar ->
                    vm.toggleSubscribe(chId, title, null, avatar.orEmpty())
                },
                onOpenChannel = { chId -> vm.navigateTo(AppDestination.Channel(chId)) },
                onOpenRelatedVideo = { v -> vm.openVideo(v) },
                onRetryPlayback = { v -> vm.openVideo(v) }
            )
        }

        // Global Action Sheets & Modals
        contextMenuVideo?.let { menuVideo ->
            VideoContextMenuSheet(
                video = menuVideo,
                isSaved = menuVideo.videoId in savedIds,
                isWatchLater = menuVideo.videoId in watchLaterIds,
                onDismiss = { vm.dismissVideoContextMenu() },
                onPlayNext = { vm.playNextInQueue(menuVideo) },
                onToggleWatchLater = {
                    vm.toggleWatchLater(menuVideo)
                    vm.dismissVideoContextMenu()
                },
                onToggleBookmark = {
                    vm.toggleBookmarkSave(menuVideo)
                    vm.dismissVideoContextMenu()
                },
                onSaveToPlaylist = { vm.openPlaylistPicker(menuVideo) },
                onDownload = { vm.openDownloadSheet(menuVideo, menuVideo.isShort) },
                onShare = { vm.shareVideo(menuVideo) },
                onOpenChannel = {
                    vm.dismissVideoContextMenu()
                    menuVideo.channelId?.let { vm.navigateTo(AppDestination.Channel(it)) }
                }
            )
        }

        playlistPickerVideo?.let { target ->
            PlaylistPickerDialog(
                video = target,
                playlists = playlists,
                onDismiss = { vm.dismissPlaylistPicker() },
                onSelectPlaylist = { plId -> vm.addVideoToPlaylist(plId, target) },
                onCreatePlaylist = { title -> vm.createPlaylistAndAdd(title, target) }
            )
        }

        downloadSheet?.let { dlState ->
            DownloadQualitySheet(
                state = dlState,
                onSelectChoice = { idx -> vm.selectDownloadChoice(idx) },
                onToggleRemember = { rem -> vm.toggleDownloadRemember(rem) },
                onDismiss = { vm.dismissDownloadSheet() },
                onConfirm = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    vm.confirmDownload()
                }
            )
        }

        if (commentsSheet.isOpen) {
            CommentsBottomSheet(
                state = commentsSheet,
                isSignedIn = session.isSignedIn,
                onDismiss = { vm.dismissCommentsSheet() },
                onLoadMore = { vm.loadMoreComments() },
                onPostComment = { text -> vm.postComment(text) },
                onSignInClick = {
                    vm.dismissCommentsSheet()
                    vm.navigateTo(AppDestination.AccountSignIn)
                }
            )
        }

        if (showCastSheet) {
            CastDevicesBottomSheet(
                castState = castState,
                onDismiss = { vm.closeCastSheet() },
                onRescan = { vm.castCoordinator.startDiscovery() },
                onSelectDevice = { dev -> vm.castCurrentVideoTo(dev) },
                onTogglePlayPause = { vm.castCoordinator.togglePlayPause() },
                onSetVolume = { vol -> vm.castCoordinator.setVolume(vol) },
                onDisconnect = { vm.castCoordinator.disconnect() }
            )
        }

        // Subtle FLOW Feedback Toast Capsule
        AnimatedVisibility(
            visible = toastText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 78.dp, start = 24.dp, end = 24.dp)
        ) {
            Surface(
                color = FlowColors.SurfaceElevated,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = toastText.orEmpty(),
                    color = Color.White,
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}
