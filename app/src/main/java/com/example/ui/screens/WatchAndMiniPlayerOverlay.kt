package com.example.ui.screens

import android.content.pm.ActivityInfo
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.example.core.AppSettings
import com.example.core.PipSupport
import com.example.data.media.ChapterMark
import com.example.data.media.VideoCardItem
import com.example.player.PlayerDisplayMode
import com.example.player.PlayerGestureOverlay
import com.example.player.PlayerUiState
import com.example.player.formatDuration
import com.example.ui.components.ChannelAvatarCircle
import com.example.ui.components.FlowVideoCard
import com.example.ui.theme.FlowColors
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun WatchAndMiniPlayerOverlay(
    player: ExoPlayer,
    playerState: PlayerUiState,
    settings: AppSettings,
    savedIds: Set<String>,
    likedIds: Set<String>,
    subscribedChannelIds: Set<String>,
    isSystemPip: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onMinimizeToMini: () -> Unit,
    onExpandFromMini: () -> Unit,
    onClosePlayer: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onExitFullscreen: () -> Unit,
    onSelectQuality: (Int) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAudioLang: (String) -> Unit,
    onSelectCaption: (String?) -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onOpenCast: () -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onDislike: (VideoCardItem) -> Unit,
    onToggleSave: (VideoCardItem) -> Unit,
    onSaveToPlaylist: (VideoCardItem) -> Unit,
    onDownload: (VideoCardItem) -> Unit,
    onShare: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleSubscribe: (String?, String, String?) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenRelatedVideo: (VideoCardItem) -> Unit,
    onRetryPlayback: (VideoCardItem) -> Unit
) {
    val video = playerState.currentVideo ?: return

    // System OS PiP mode: render pure edge-to-edge PlayerView cleanly
    if (isSystemPip) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        this.player = player
                    }
                },
                update = { pv -> if (pv.player !== player) pv.player = player },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    when (playerState.displayMode) {
        PlayerDisplayMode.FULLSCREEN_LANDSCAPE -> {
            BackHandler { onExitFullscreen() }
            FullscreenLandscapeOverlay(
                player = player,
                playerState = playerState,
                settings = settings,
                onTogglePlayPause = onTogglePlayPause,
                onSeekTo = onSeekTo,
                onSeekBy = onSeekBy,
                onPlayNext = onPlayNext,
                onPlayPrevious = onPlayPrevious,
                onExitFullscreen = onExitFullscreen,
                onSelectQuality = onSelectQuality,
                onSelectSpeed = onSelectSpeed,
                onSelectAudioLang = onSelectAudioLang,
                onSelectCaption = onSelectCaption,
                onToggleRepeat = onToggleRepeat,
                onOpenCast = onOpenCast
            )
        }

        PlayerDisplayMode.WATCH_EXPANDED -> {
            BackHandler { onMinimizeToMini() }
            ExpandedWatchSheet(
                player = player,
                playerState = playerState,
                video = video,
                settings = settings,
                savedIds = savedIds,
                likedIds = likedIds,
                subscribedChannelIds = subscribedChannelIds,
                onTogglePlayPause = onTogglePlayPause,
                onSeekTo = onSeekTo,
                onSeekBy = onSeekBy,
                onPlayNext = onPlayNext,
                onPlayPrevious = onPlayPrevious,
                onMinimizeToMini = onMinimizeToMini,
                onEnterFullscreen = onEnterFullscreen,
                onSelectQuality = onSelectQuality,
                onSelectSpeed = onSelectSpeed,
                onSelectAudioLang = onSelectAudioLang,
                onSelectCaption = onSelectCaption,
                onToggleRepeat = onToggleRepeat,
                onToggleAutoplay = onToggleAutoplay,
                onOpenCast = onOpenCast,
                onToggleLike = onToggleLike,
                onDislike = onDislike,
                onToggleSave = onToggleSave,
                onSaveToPlaylist = onSaveToPlaylist,
                onDownload = onDownload,
                onShare = onShare,
                onOpenComments = onOpenComments,
                onToggleSubscribe = onToggleSubscribe,
                onOpenChannel = onOpenChannel,
                onOpenRelatedVideo = onOpenRelatedVideo,
                onRetryPlayback = onRetryPlayback
            )
        }

        PlayerDisplayMode.MINI_PLAYER -> {
            FloatingMiniPlayerOverlay(
                player = player,
                playerState = playerState,
                video = video,
                onExpand = onExpandFromMini,
                onTogglePlayPause = onTogglePlayPause,
                onClose = onClosePlayer
            )
        }

        PlayerDisplayMode.HIDDEN, PlayerDisplayMode.SHORTS_EMBEDDED -> Unit
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ExpandedWatchSheet(
    player: ExoPlayer,
    playerState: PlayerUiState,
    video: VideoCardItem,
    settings: AppSettings,
    savedIds: Set<String>,
    likedIds: Set<String>,
    subscribedChannelIds: Set<String>,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onMinimizeToMini: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onSelectQuality: (Int) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAudioLang: (String) -> Unit,
    onSelectCaption: (String?) -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleAutoplay: (Boolean) -> Unit,
    onOpenCast: () -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onDislike: (VideoCardItem) -> Unit,
    onToggleSave: (VideoCardItem) -> Unit,
    onSaveToPlaylist: (VideoCardItem) -> Unit,
    onDownload: (VideoCardItem) -> Unit,
    onShare: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleSubscribe: (String?, String, String?) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenRelatedVideo: (VideoCardItem) -> Unit,
    onRetryPlayback: (VideoCardItem) -> Unit
) {
    val activity = LocalActivity.current
    var showControls by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var expandDescription by remember { mutableStateOf(false) }
    var swipeDy by remember { mutableFloatStateOf(0f) }
    var swipeDx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(showControls, playerState.isPlaying) {
        if (showControls && playerState.isPlaying) {
            delay(3_600L)
            showControls = false
        }
    }

    val swipeProgress = (swipeDy / 260f).coerceIn(0f, 1f)
    val detail = playerState.watchDetail
    val isSaved = video.videoId in savedIds
    val isLiked = video.videoId in likedIds || detail?.rating.equals("LIKE", ignoreCase = true)
    val channelId = detail?.channelId ?: video.channelId
    val isSubscribed = (detail?.subscribed == true) || (channelId != null && channelId in subscribedChannelIds)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F).copy(alpha = 1f - swipeProgress * 0.72f))
            .statusBarsPadding()
            .testTag("watch_expanded_view")
    ) {
        // 16:9 Video Stage with Swipe-Down-to-MiniPlayer gesture
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .graphicsLayer {
                    translationY = swipeDy.coerceAtLeast(0f) * 0.7f
                    translationX = swipeDx * 0.35f
                    val sc = (1f - swipeProgress * 0.28f).coerceAtLeast(0.72f)
                    scaleX = sc
                    scaleY = sc
                }
                .clip(RoundedCornerShape((swipeProgress * 16).dp))
                .background(Color.Black)
                .pointerInput(video.videoId) {
                    detectDragGestures(
                        onDrag = { change, drag ->
                            if (abs(drag.y) > abs(drag.x) || swipeDy > 12f) {
                                change.consume()
                                swipeDy = (swipeDy + drag.y).coerceAtLeast(0f)
                                swipeDx += drag.x
                            }
                        },
                        onDragEnd = {
                            if (swipeDy > 120f) {
                                swipeDy = 0f
                                swipeDx = 0f
                                onMinimizeToMini()
                            } else {
                                swipeDy = 0f
                                swipeDx = 0f
                            }
                        },
                        onDragCancel = {
                            swipeDy = 0f
                            swipeDx = 0f
                        }
                    )
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        this.player = player
                    }
                },
                update = { pv -> if (pv.player !== player) pv.player = player },
                modifier = Modifier.fillMaxSize()
            )

            PlayerGestureOverlay(
                isFullscreen = false,
                doubleTapSeekSec = settings.gesturesDoubleTapSeekSec,
                seekEnabled = settings.gesturesSeekEnabled,
                brightnessVolumeEnabled = false,
                pinchZoomEnabled = false,
                currentPositionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
                onSingleTap = { showControls = !showControls },
                onTogglePlayPause = onTogglePlayPause,
                onSeekBy = onSeekBy,
                onSeekTo = onSeekTo,
                onSetTempSpeed = onSelectSpeed,
                onRestoreSpeed = { onSelectSpeed(settings.preferredPlaybackSpeed) },
                onTransformChange = { _, _, _ -> }
            )

            // SponsorBlock Skip Pill
            if (!playerState.lastSkippedSponsorLabel.isNullOrBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = playerState.lastSkippedSponsorLabel,
                        color = FlowColors.BlueAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            if (playerState.isLoading || playerState.isBuffering) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center).size(36.dp)
                )
            } else if (playerState.errorMessage != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(playerState.errorMessage, color = Color.White, fontSize = 12.5.sp, maxLines = 2)
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { onRetryPlayback(video) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retry", fontSize = 12.sp)
                    }
                }
            }

            // FLOW Watch Controls HUD Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = showControls && swipeDy < 18f,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.36f))
                ) {
                    // Top Row: Minimize, Autoplay, Cast, Captions, System PiP, Settings
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onMinimizeToMini,
                            modifier = Modifier.testTag("watch_minimize_button")
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize player", tint = Color.White, modifier = Modifier.size(28.dp))
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = settings.autoplayEnabled,
                                onCheckedChange = onToggleAutoplay,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color.White.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.height(26.dp)
                            )
                            IconButton(onClick = onOpenCast) {
                                Icon(Icons.Rounded.Cast, contentDescription = "Cast", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                            if (playerState.availableCaptions.isNotEmpty()) {
                                IconButton(onClick = { showSettingsSheet = true }) {
                                    Icon(
                                        Icons.Outlined.ClosedCaption,
                                        contentDescription = "Captions",
                                        tint = if (playerState.selectedCaptionId != null) FlowColors.BlueAccent else Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            if (activity != null && PipSupport.isSupported(activity)) {
                                IconButton(onClick = {
                                    PipSupport.enterPip(activity, playerState.videoWidth, playerState.videoHeight)
                                }) {
                                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in picture", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            IconButton(onClick = { showSettingsSheet = true }) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Player settings", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                        }
                    }

                    // Center Row: Previous, Play/Pause, Next
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPlayPrevious) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.50f))
                                .clickable { onTogglePlayPause() }
                                .testTag("watch_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        IconButton(onClick = onPlayNext) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }

                    // Bottom Bar: Timestamp + Chapters + Fullscreen + Red Seekbar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${formatDuration(playerState.positionMs)} / ${formatDuration(playerState.durationMs)}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                val chapters = detail?.chapters.orEmpty()
                                if (chapters.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Surface(
                                        onClick = { showChaptersSheet = true },
                                        color = Color.Black.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.List, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Chapters", color = Color.White, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = onEnterFullscreen,
                                modifier = Modifier.size(34.dp).testTag("watch_fullscreen_button")
                            ) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = "Fullscreen", tint = Color.White)
                            }
                        }

                        PlayerSeekBar(
                            positionMs = playerState.positionMs,
                            durationMs = playerState.durationMs,
                            chapters = detail?.chapters.orEmpty(),
                            onSeekTo = onSeekTo
                        )
                    }
                }
            }
        }

        // Scrollable Watch Metadata, Channel, Actions, Comments & Up Next
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .alpha(1f - swipeProgress * 1.4f),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item(key = "watch_meta") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = detail?.title?.ifBlank { video.title } ?: video.title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val metaText = buildList {
                        detail?.viewCountText?.let(::add)
                        detail?.publishedText?.let(::add)
                        if (playerState.isPlayingOfflineCopy) add("Offline copy")
                        else if (playerState.resolved?.isFallbackQuality == true) add("${playerState.activeQualityHeight}p")
                    }.joinToString("  •  ")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { expandDescription = !expandDescription }
                    ) {
                        Text(
                            text = if (metaText.isNotBlank()) "$metaText   " else "",
                            color = FlowColors.TextSecondary,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = if (expandDescription) "...less" else "...more",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (expandDescription && !detail?.description.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = FlowColors.SurfaceDark,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = detail!!.description,
                                color = FlowColors.TextBright,
                                fontSize = 13.sp,
                                lineHeight = 18.5.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Channel Bar + Subscribe Pill
            item(key = "watch_channel") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { channelId?.let(onOpenChannel) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelAvatarCircle(
                            avatarUrl = detail?.authorAvatarUrl ?: video.authorAvatarUrl,
                            name = detail?.author ?: video.author,
                            sizeDp = 38
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = detail?.author?.ifBlank { video.author } ?: video.author,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (playerState.resolved != null) "${playerState.resolved.clientUsed} • ${playerState.activeQualityHeight}p" else "Creator",
                                color = FlowColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            onToggleSubscribe(
                                channelId,
                                detail?.author?.ifBlank { video.author } ?: video.author,
                                detail?.authorAvatarUrl ?: video.authorAvatarUrl
                            )
                        },
                        color = if (isSubscribed) Color(0xFF272727) else Color.White,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("watch_subscribe_button")
                    ) {
                        Text(
                            text = if (isSubscribed) "Subscribed" else "Subscribe",
                            color = if (isSubscribed) Color.White else Color(0xFF0F0F0F),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Horizontal Action Pills Row (Like | Dislike | Save | Playlist | Download | Share | Cast)
            item(key = "watch_actions") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        WatchActionPill(
                            icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            label = detail?.likeCountText ?: if (isLiked) "Liked" else "Like",
                            highlighted = isLiked,
                            onClick = { onToggleLike(video) },
                            tag = "watch_like_pill"
                        )
                    }
                    item {
                        val dislikeLabel = detail?.dislikeCount?.let { count ->
                            when {
                                count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
                                count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
                                else -> count.toString()
                            }
                        } ?: "Dislike"
                        WatchActionPill(
                            icon = Icons.Outlined.ThumbDown,
                            label = dislikeLabel,
                            onClick = { onDislike(video) }
                        )
                    }
                    item {
                        WatchActionPill(
                            icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            label = if (isSaved) "Saved" else "Save",
                            highlighted = isSaved,
                            onClick = { onToggleSave(video) },
                            tag = "watch_save_pill"
                        )
                    }
                    item {
                        WatchActionPill(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = "Playlist",
                            onClick = { onSaveToPlaylist(video) }
                        )
                    }
                    item {
                        WatchActionPill(
                            icon = Icons.Outlined.Download,
                            label = if (playerState.isPlayingOfflineCopy) "Downloaded" else "Download",
                            highlighted = playerState.isPlayingOfflineCopy,
                            onClick = { onDownload(video) },
                            tag = "watch_download_pill"
                        )
                    }
                    item {
                        WatchActionPill(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            onClick = { onShare(video) }
                        )
                    }
                    item {
                        WatchActionPill(
                            icon = Icons.Rounded.Cast,
                            label = "Cast",
                            onClick = onOpenCast
                        )
                    }
                }
            }

            // FLOW Comments Preview Card
            item(key = "watch_comments_card") {
                Surface(
                    onClick = { onOpenComments(video) },
                    color = FlowColors.SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("watch_comments_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Comments", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            if (!detail?.commentCountText.isNullOrBlank()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(detail!!.commentCountText!!, color = FlowColors.TextSecondary, fontSize = 13.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = FlowColors.TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (detail?.commentsTurnedOff == true) "Comments are turned off"
                                else "Tap to view and post comments...",
                                color = FlowColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Up Next / Related Videos
            val related = detail?.related.orEmpty().ifEmpty {
                playerState.queue.filterNot { it.videoId == video.videoId }
            }
            if (related.isNotEmpty()) {
                item(key = "watch_upnext_hdr") {
                    Text(
                        text = "Up Next",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
                items(related, key = { "rel_${it.videoId}" }) { item ->
                    FlowVideoCard(
                        video = item,
                        isSaved = item.videoId in savedIds,
                        isLiked = item.videoId in likedIds,
                        onOpenVideo = { onOpenRelatedVideo(item) },
                        onOpenChannel = { item.channelId?.let(onOpenChannel) },
                        onToggleLike = { onToggleLike(item) },
                        onOpenComments = { onOpenComments(item) },
                        onToggleBookmark = { onToggleSave(item) },
                        onOpenMenu = { onSaveToPlaylist(item) },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    if (showSettingsSheet) {
        PlayerOptionsBottomSheet(
            playerState = playerState,
            onDismiss = { showSettingsSheet = false },
            onSelectQuality = onSelectQuality,
            onSelectSpeed = onSelectSpeed,
            onSelectAudioLang = onSelectAudioLang,
            onSelectCaption = onSelectCaption,
            onToggleRepeat = onToggleRepeat
        )
    }

    if (showChaptersSheet && !detail?.chapters.isNullOrEmpty()) {
        ChaptersBottomSheet(
            chapters = detail!!.chapters,
            currentPositionMs = playerState.positionMs,
            onSelectChapter = { ms ->
                onSeekTo(ms)
                showChaptersSheet = false
            },
            onDismiss = { showChaptersSheet = false }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun FullscreenLandscapeOverlay(
    player: ExoPlayer,
    playerState: PlayerUiState,
    settings: AppSettings,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onExitFullscreen: () -> Unit,
    onSelectQuality: (Int) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAudioLang: (String) -> Unit,
    onSelectCaption: (String?) -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenCast: () -> Unit
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var showHud by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var zoomFill by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(activity) {
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity?.requestedOrientation = prevOrientation
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(showHud, playerState.isPlaying) {
        if (showHud && playerState.isPlaying) {
            delay(3_800L)
            showHud = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("landscape_fullscreen_player")
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    this.player = player
                }
            },
            update = { pv ->
                if (pv.player !== player) pv.player = player
                pv.resizeMode = if (zoomFill) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panX
                    translationY = panY
                }
        )

        PlayerGestureOverlay(
            isFullscreen = true,
            doubleTapSeekSec = settings.gesturesDoubleTapSeekSec,
            seekEnabled = settings.gesturesSeekEnabled,
            brightnessVolumeEnabled = settings.gesturesBrightnessVolumeEnabled,
            pinchZoomEnabled = settings.gesturesPinchZoomEnabled,
            currentPositionMs = playerState.positionMs,
            durationMs = playerState.durationMs,
            onSingleTap = { showHud = !showHud },
            onTogglePlayPause = onTogglePlayPause,
            onSeekBy = onSeekBy,
            onSeekTo = onSeekTo,
            onSetTempSpeed = onSelectSpeed,
            onRestoreSpeed = { onSelectSpeed(settings.preferredPlaybackSpeed) },
            onTransformChange = { s, x, y ->
                zoomScale = s
                panX = x
                panY = y
            }
        )

        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Top Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onExitFullscreen) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Exit fullscreen", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = playerState.currentVideo?.title.orEmpty(),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = playerState.currentVideo?.author.orEmpty(),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Row {
                        IconButton(onClick = { zoomFill = !zoomFill }) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = "Toggle fit/fill", tint = Color.White)
                        }
                        IconButton(onClick = onOpenCast) {
                            Icon(Icons.Rounded.Cast, contentDescription = "Cast", tint = Color.White)
                        }
                        IconButton(onClick = { showSettingsSheet = true }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    }
                }

                // Center Playback Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(36.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPlayPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(38.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f))
                            .clickable { onTogglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    IconButton(onClick = onPlayNext) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(38.dp))
                    }
                }

                // Bottom Timeline
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatDuration(playerState.positionMs)} / ${formatDuration(playerState.durationMs)}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(onClick = onExitFullscreen) {
                            Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit fullscreen", tint = Color.White)
                        }
                    }
                    PlayerSeekBar(
                        positionMs = playerState.positionMs,
                        durationMs = playerState.durationMs,
                        chapters = playerState.watchDetail?.chapters.orEmpty(),
                        onSeekTo = onSeekTo
                    )
                }
            }
        }
    }

    if (showSettingsSheet) {
        PlayerOptionsBottomSheet(
            playerState = playerState,
            onDismiss = { showSettingsSheet = false },
            onSelectQuality = onSelectQuality,
            onSelectSpeed = onSelectSpeed,
            onSelectAudioLang = onSelectAudioLang,
            onSelectCaption = onSelectCaption,
            onToggleRepeat = onToggleRepeat
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun FloatingMiniPlayerOverlay(
    player: ExoPlayer,
    playerState: PlayerUiState,
    video: VideoCardItem,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 72.dp, start = 10.dp, end = 10.dp, top = 40.dp)
    ) {
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()
        var widthDp by remember { mutableFloatStateOf(216f) }
        val miniW = with(density) { widthDp.dp.toPx() }
        val miniH = miniW * (9f / 16f) + with(density) { 26.dp.toPx() }

        var offsetX by remember(maxW) { mutableFloatStateOf((maxW - miniW).coerceAtLeast(0f)) }
        var offsetY by remember(maxH) { mutableFloatStateOf((maxH - miniH).coerceAtLeast(0f)) }

        Surface(
            color = Color(0xFF1A1A1A),
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 14.dp,
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .width(widthDp.dp)
                .pointerInput(maxW, maxH) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val curW = with(density) { widthDp.dp.toPx() }
                        val curH = curW * (9f / 16f) + with(density) { 26.dp.toPx() }
                        offsetX = (offsetX + drag.x).coerceIn(0f, (maxW - curW).coerceAtLeast(0f))
                        offsetY = (offsetY + drag.y).coerceIn(0f, (maxH - curH).coerceAtLeast(0f))
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (abs(zoom - 1f) > 0.02f) {
                            widthDp = (widthDp * zoom).coerceIn(160f, 300f)
                        }
                    }
                }
                .testTag("floating_mini_player")
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black)
                        .clickable { onExpand() }
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                this.player = player
                            }
                        },
                        update = { pv -> if (pv.player !== player) pv.player = player },
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.62f))
                                .clickable { onExpand() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.OpenInFull, contentDescription = "Expand", tint = Color.White, modifier = Modifier.size(14.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .clickable { onTogglePlayPause() }
                                    .testTag("mini_player_play_pause"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play or pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .clickable { onClose() }
                                    .testTag("mini_player_close"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close mini player", tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                // Title strip + thin #FF0033 progress bar
                Text(
                    text = video.title,
                    color = Color.White,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
                val frac = if (playerState.durationMs > 0L) {
                    (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(2.5.dp)
                            .background(FlowColors.ShortsRed)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerSeekBar(
    positionMs: Long,
    durationMs: Long,
    chapters: List<ChapterMark>,
    onSeekTo: (Long) -> Unit
) {
    val dur = durationMs.coerceAtLeast(1L).toFloat()
    val progress = (positionMs.toFloat() / dur).coerceIn(0f, 1f)
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Slider(
            value = progress,
            onValueChange = { frac -> onSeekTo((frac * dur).toLong()) },
            colors = SliderDefaults.colors(
                thumbColor = FlowColors.ShortsRed,
                activeTrackColor = FlowColors.ShortsRed,
                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
            ),
            modifier = Modifier.fillMaxWidth().height(28.dp)
        )
        if (chapters.isNotEmpty() && durationMs > 0L) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 10.dp)
            ) {
                chapters.forEach { ch ->
                    val xFrac = (ch.startMs.toFloat() / dur).coerceIn(0f, 1f)
                    if (xFrac > 0.01f && xFrac < 0.99f) {
                        drawCircle(
                            color = Color.White,
                            radius = 3f,
                            center = Offset(size.width * xFrac, size.height / 2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    tag: String = "",
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (highlighted) FlowColors.BlueAccent.copy(alpha = 0.22f) else FlowColors.SurfaceElevated,
        shape = RoundedCornerShape(999.dp),
        modifier = if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) FlowColors.BlueAccent else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = if (highlighted) FlowColors.BlueAccent else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerOptionsBottomSheet(
    playerState: PlayerUiState,
    onDismiss: () -> Unit,
    onSelectQuality: (Int) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAudioLang: (String) -> Unit,
    onSelectCaption: (String?) -> Unit,
    onToggleRepeat: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FlowColors.SheetBackground,
        contentColor = Color.White
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Playback Options", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleRepeat() }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Repeat, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Loop video", color = Color.White, fontSize = 15.sp)
                    }
                    Text(if (playerState.repeatEnabled) "On" else "Off", color = FlowColors.BlueAccent, fontWeight = FontWeight.SemiBold)
                }
            }
            item {
                Text("Speed", color = FlowColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                        val active = abs(playerState.playbackSpeed - spd) < 0.05f
                        Surface(
                            onClick = { onSelectSpeed(spd); onDismiss() },
                            color = if (active) Color.White else FlowColors.SurfaceElevated,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${spd}x",
                                color = if (active) Color.Black else Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
            if (playerState.availableQualities.isNotEmpty()) {
                item {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Text("Quality", color = FlowColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                items(playerState.availableQualities) { q ->
                    val active = q.height == playerState.activeQualityHeight
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectQuality(q.height); onDismiss() }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(q.label, color = Color.White, fontSize = 15.sp)
                        if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = FlowColors.BlueAccent)
                    }
                }
            }
            if (playerState.availableAudioTracks.size > 1) {
                item {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Text("Audio Track", color = FlowColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                items(playerState.availableAudioTracks) { a ->
                    val active = a.language == playerState.selectedAudioLanguage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectAudioLang(a.language); onDismiss() }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(a.name, color = Color.White, fontSize = 15.sp)
                        if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = FlowColors.BlueAccent)
                    }
                }
            }
            if (playerState.availableCaptions.isNotEmpty()) {
                item {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Text("Captions", color = FlowColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectCaption(null); onDismiss() }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Off", color = Color.White, fontSize = 15.sp)
                        if (playerState.selectedCaptionId == null) Icon(Icons.Rounded.Check, contentDescription = null, tint = FlowColors.BlueAccent)
                    }
                }
                items(playerState.availableCaptions) { cap ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectCaption(cap.id); onDismiss() }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(cap.name.ifBlank { cap.language }, color = Color.White, fontSize = 15.sp)
                        if (playerState.selectedCaptionId == cap.id) Icon(Icons.Rounded.Check, contentDescription = null, tint = FlowColors.BlueAccent)
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChaptersBottomSheet(
    chapters: List<ChapterMark>,
    currentPositionMs: Long,
    onSelectChapter: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FlowColors.SheetBackground,
        contentColor = Color.White
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text("Chapters", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(chapters.size) { idx ->
                    val ch = chapters[idx]
                    val nextStart = chapters.getOrNull(idx + 1)?.startMs ?: Long.MAX_VALUE
                    val active = currentPositionMs in ch.startMs until nextStart
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) FlowColors.BlueAccent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onSelectChapter(ch.startMs) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!ch.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = ch.thumbnailUrl,
                                contentDescription = ch.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 72.dp, height = 42.dp).clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(formatDuration(ch.startMs), color = FlowColors.BlueAccent, fontSize = 12.sp)
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}
