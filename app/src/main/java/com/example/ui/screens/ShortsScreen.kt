package com.example.ui.screens

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.example.data.media.VideoCardItem
import com.example.player.PlayerUiState
import com.example.ui.components.ChannelAvatarCircle
import com.example.ui.state.SectionFeedState
import com.example.ui.theme.FlowColors
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun ShortsScreen(
    shortsState: SectionFeedState,
    player: ExoPlayer,
    playerState: PlayerUiState,
    savedIds: Set<String>,
    likedIds: Set<String>,
    subscribedChannelIds: Set<String>,
    onPlayShort: (VideoCardItem, List<VideoCardItem>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onDislike: (VideoCardItem) -> Unit,
    onToggleSave: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onShare: (VideoCardItem) -> Unit,
    onDownloadShort: (VideoCardItem) -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleSubscribe: (VideoCardItem) -> Unit,
    onOpenSearch: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = shortsState.items
    val currentShortId = playerState.currentVideo?.takeIf { it.isShort }?.videoId
    val initialIdx = remember(items, currentShortId) {
        currentShortId?.let { id -> items.indexOfFirst { it.videoId == id } }?.takeIf { it >= 0 } ?: 0
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030305))
            .testTag("shorts_player_screen")
    ) {
        when {
            shortsState.isLoading && items.isEmpty() -> {
                FeedLoadingPlaceholder("Loading Shorts...")
            }
            shortsState.error != null && items.isEmpty() -> {
                FeedErrorState(shortsState.error, onRetry)
            }
            items.isEmpty() -> {
                FeedErrorState("No Shorts loaded right now", onRetry)
            }
            else -> {
                val pagerState = rememberPagerState(initialPage = initialIdx, pageCount = { items.size })

                LaunchedEffect(pagerState.settledPage, items) {
                    val target = items.getOrNull(pagerState.settledPage) ?: return@LaunchedEffect
                    if (playerState.currentVideo?.videoId != target.videoId) {
                        onPlayShort(target, items)
                    }
                }

                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val short = items[page]
                    val isCurrent = page == pagerState.settledPage
                    val isSaved = short.videoId in savedIds
                    val isLiked = short.videoId in likedIds
                    val isSub = short.channelId != null && short.channelId in subscribedChannelIds
                    var showHeartFlash by remember { mutableStateOf(false) }

                    LaunchedEffect(showHeartFlash) {
                        if (showHeartFlash) {
                            delay(650L)
                            showHeartFlash = false
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF030305))
                            .pointerInput(isCurrent, short.videoId) {
                                detectTapGestures(
                                    onTap = { if (isCurrent) onTogglePlayPause() },
                                    onDoubleTap = {
                                        showHeartFlash = true
                                        if (!isLiked) onToggleLike(short)
                                    }
                                )
                            }
                    ) {
                        if (isCurrent) {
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
                                update = { pv ->
                                    if (pv.player !== player) pv.player = player
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = short.thumbnailUrl,
                                contentDescription = short.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Subtle top & bottom gradient scrims for crisp legibility
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.42f),
                                        0.20f to Color.Transparent,
                                        0.62f to Color.Transparent,
                                        1.0f to Color.Black.copy(alpha = 0.86f)
                                    )
                                )
                        )

                        if (isCurrent && (playerState.isLoading || playerState.isBuffering)) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.align(Alignment.Center).size(36.dp)
                            )
                        } else if (isCurrent && !playerState.isPlaying) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.56f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Paused", tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                        }

                        AnimatedVisibility(
                            visible = showHeartFlash,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = FlowColors.ShortsRed,
                                modifier = Modifier.size(84.dp)
                            )
                        }

                        // Top Shorts overlay controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Shorts",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row {
                                IconButton(onClick = onOpenSearch) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Color.White)
                                }
                                IconButton(onClick = { onDownloadShort(short) }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Download or options", tint = Color.White)
                                }
                            }
                        }

                        // Right-side vertical interaction column (FLOW Shorts UI)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ShortsActionButton(
                                icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                label = if (isLiked) "Liked" else "Like",
                                tint = if (isLiked) FlowColors.BlueAccent else Color.White,
                                onClick = { onToggleLike(short) },
                                tag = "shorts_like_${short.videoId}"
                            )
                            ShortsActionButton(
                                icon = Icons.Outlined.ThumbDown,
                                label = "Dislike",
                                onClick = { onDislike(short) }
                            )
                            ShortsActionButton(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                label = "Comments",
                                onClick = { onOpenComments(short) },
                                tag = "shorts_comments_${short.videoId}"
                            )
                            ShortsActionButton(
                                icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                label = if (isSaved) "Saved" else "Save",
                                tint = if (isSaved) FlowColors.BlueAccent else Color.White,
                                onClick = { onToggleSave(short) },
                                tag = "shorts_save_${short.videoId}"
                            )
                            ShortsActionButton(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                onClick = { onShare(short) }
                            )
                            ShortsActionButton(
                                icon = Icons.Rounded.Download,
                                label = "Save File",
                                onClick = { onDownloadShort(short) }
                            )
                        }

                        // Bottom channel info + title
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(0.78f)
                                .padding(start = 16.dp, bottom = 22.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { short.channelId?.let(onOpenChannel) }
                                        .padding(vertical = 2.dp)
                                ) {
                                    ChannelAvatarCircle(
                                        avatarUrl = short.authorAvatarUrl,
                                        name = short.author,
                                        sizeDp = 34
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = short.author.ifBlank { "Creator" },
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    onClick = { onToggleSubscribe(short) },
                                    color = if (isSub) Color(0xFF272727) else Color.White,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (isSub) "Subscribed" else "Subscribe",
                                        color = if (isSub) Color.White else Color(0xFF0F0F0F),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = short.title,
                                color = Color.White,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Normal,
                                lineHeight = 19.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Thin red bottom progress bar synced to playback
                        val frac = if (isCurrent && playerState.durationMs > 0L) {
                            (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(3.dp)
                                    .background(FlowColors.ShortsRed)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortsActionButton(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    tag: String = "",
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .let { if (tag.isNotEmpty()) it.testTag(tag) else it }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
