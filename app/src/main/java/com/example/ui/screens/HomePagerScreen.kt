package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.local.SubscriptionEntity
import com.example.data.media.ChannelSummary
import com.example.data.media.VideoCardItem
import com.example.ui.components.ChannelAvatarCircle
import com.example.ui.components.FlowVideoCard
import com.example.ui.components.ShortsShelfSection
import com.example.ui.state.HomeCategoryTab
import com.example.ui.state.SectionFeedState
import com.example.ui.theme.FlowColors
import com.example.ui.theme.LocalAppPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomePagerScreen(
    pagerState: PagerState,
    categories: List<HomeCategoryTab>,
    homeState: SectionFeedState,
    subsState: SectionFeedState,
    musicState: SectionFeedState,
    liveState: SectionFeedState,
    shortsItems: List<VideoCardItem>,
    localSubscriptions: List<SubscriptionEntity>,
    savedIds: Set<String>,
    likedIds: Set<String>,
    hideShorts: Boolean,
    isSignedIn: Boolean,
    onRefreshHome: () -> Unit,
    onLoadMoreHome: () -> Unit,
    onRefreshSubs: () -> Unit,
    onRefreshMusic: () -> Unit,
    onRefreshLive: () -> Unit,
    onOpenVideo: (VideoCardItem, List<VideoCardItem>?) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenAllSubscriptions: () -> Unit,
    onOpenSignIn: () -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleBookmark: (VideoCardItem) -> Unit,
    onOpenMenu: (VideoCardItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    HorizontalPager(
        state = pagerState,
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("home_horizontal_pager")
    ) { pageIdx ->
        when (categories.getOrNull(pageIdx) ?: HomeCategoryTab.HOME) {
            HomeCategoryTab.HOME -> {
                HomeFeedTabContent(
                    feed = homeState,
                    shortsItems = if (hideShorts) emptyList() else shortsItems,
                    savedIds = savedIds,
                    likedIds = likedIds,
                    onRefresh = onRefreshHome,
                    onLoadMore = onLoadMoreHome,
                    onOpenVideo = { v -> onOpenVideo(v, homeState.items) },
                    onOpenShort = { s -> onOpenVideo(s, shortsItems) },
                    onOpenChannel = onOpenChannel,
                    onToggleLike = onToggleLike,
                    onOpenComments = onOpenComments,
                    onToggleBookmark = onToggleBookmark,
                    onOpenMenu = onOpenMenu
                )
            }

            HomeCategoryTab.SUBS -> {
                SubsFeedTabContent(
                    subsState = subsState,
                    localSubscriptions = localSubscriptions,
                    savedIds = savedIds,
                    likedIds = likedIds,
                    isSignedIn = isSignedIn,
                    onRefresh = onRefreshSubs,
                    onOpenVideo = { v -> onOpenVideo(v, subsState.items) },
                    onOpenChannel = onOpenChannel,
                    onOpenAllSubscriptions = onOpenAllSubscriptions,
                    onOpenSignIn = onOpenSignIn,
                    onToggleLike = onToggleLike,
                    onOpenComments = onOpenComments,
                    onToggleBookmark = onToggleBookmark,
                    onOpenMenu = onOpenMenu
                )
            }

            HomeCategoryTab.MUSIC -> {
                MusicFeedTabContent(
                    musicState = musicState,
                    savedIds = savedIds,
                    likedIds = likedIds,
                    onRefresh = onRefreshMusic,
                    onOpenVideo = { v -> onOpenVideo(v, musicState.items) },
                    onOpenChannel = onOpenChannel,
                    onToggleLike = onToggleLike,
                    onOpenComments = onOpenComments,
                    onToggleBookmark = onToggleBookmark,
                    onOpenMenu = onOpenMenu
                )
            }

            HomeCategoryTab.LIVE -> {
                LiveFeedTabContent(
                    liveState = liveState,
                    savedIds = savedIds,
                    likedIds = likedIds,
                    onRefresh = onRefreshLive,
                    onOpenVideo = { v -> onOpenVideo(v, liveState.items) },
                    onOpenChannel = onOpenChannel,
                    onToggleLike = onToggleLike,
                    onOpenComments = onOpenComments,
                    onToggleBookmark = onToggleBookmark,
                    onOpenMenu = onOpenMenu
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeFeedTabContent(
    feed: SectionFeedState,
    shortsItems: List<VideoCardItem>,
    savedIds: Set<String>,
    likedIds: Set<String>,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenVideo: (VideoCardItem) -> Unit,
    onOpenShort: (VideoCardItem) -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleBookmark: (VideoCardItem) -> Unit,
    onOpenMenu: (VideoCardItem) -> Unit
) {
    val palette = LocalAppPalette.current
    val listState = rememberLazyListState()

    val shouldLoadMore by remember(feed.items.size, feed.nextKey, feed.isAppending) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            feed.nextKey != null && !feed.isAppending && feed.items.isNotEmpty() && lastVisible >= feed.items.size - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    PullToRefreshBox(
        isRefreshing = feed.isLoading && feed.items.isNotEmpty(),
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        when {
            feed.isLoading && feed.items.isEmpty() -> {
                FeedLoadingPlaceholder(label = "Loading your home feed...")
            }
            feed.error != null && feed.items.isEmpty() -> {
                FeedErrorState(message = feed.error, onRetry = onRefresh)
            }
            else -> {
                val firstBatch = feed.items.take(2)
                val secondBatch = feed.items.drop(2)
                val firstShorts = shortsItems.take(4)
                val secondShorts = shortsItems.drop(4).take(4)

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize().testTag("home_feed_list")
                ) {
                    items(firstBatch, key = { "h1_${it.videoId}" }) { video ->
                        FlowVideoCard(
                            video = video,
                            isSaved = video.videoId in savedIds,
                            isLiked = video.videoId in likedIds,
                            onOpenVideo = { onOpenVideo(video) },
                            onOpenChannel = { video.channelId?.let(onOpenChannel) },
                            onToggleLike = { onToggleLike(video) },
                            onOpenComments = { onOpenComments(video) },
                            onToggleBookmark = { onToggleBookmark(video) },
                            onOpenMenu = { onOpenMenu(video) }
                        )
                    }

                    if (firstShorts.isNotEmpty()) {
                        item(key = "shorts_shelf_1") {
                            ShortsShelfSection(
                                shorts = firstShorts,
                                onOpenShort = onOpenShort,
                                onOpenShortMenu = onOpenMenu
                            )
                        }
                    }

                    items(secondBatch.take(4), key = { "h2_${it.videoId}" }) { video ->
                        FlowVideoCard(
                            video = video,
                            isSaved = video.videoId in savedIds,
                            isLiked = video.videoId in likedIds,
                            onOpenVideo = { onOpenVideo(video) },
                            onOpenChannel = { video.channelId?.let(onOpenChannel) },
                            onToggleLike = { onToggleLike(video) },
                            onOpenComments = { onOpenComments(video) },
                            onToggleBookmark = { onToggleBookmark(video) },
                            onOpenMenu = { onOpenMenu(video) }
                        )
                    }

                    if (secondShorts.isNotEmpty()) {
                        item(key = "shorts_shelf_2") {
                            ShortsShelfSection(
                                shorts = secondShorts,
                                onOpenShort = onOpenShort,
                                onOpenShortMenu = onOpenMenu
                            )
                        }
                    }

                    items(secondBatch.drop(4), key = { "h3_${it.videoId}" }) { video ->
                        FlowVideoCard(
                            video = video,
                            isSaved = video.videoId in savedIds,
                            isLiked = video.videoId in likedIds,
                            onOpenVideo = { onOpenVideo(video) },
                            onOpenChannel = { video.channelId?.let(onOpenChannel) },
                            onToggleLike = { onToggleLike(video) },
                            onOpenComments = { onOpenComments(video) },
                            onToggleBookmark = { onToggleBookmark(video) },
                            onOpenMenu = { onOpenMenu(video) }
                        )
                    }

                    if (feed.isAppending) {
                        item(key = "home_appending") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = FlowColors.BlueAccent, modifier = Modifier.size(26.dp))
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(74.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubsFeedTabContent(
    subsState: SectionFeedState,
    localSubscriptions: List<SubscriptionEntity>,
    savedIds: Set<String>,
    likedIds: Set<String>,
    isSignedIn: Boolean,
    onRefresh: () -> Unit,
    onOpenVideo: (VideoCardItem) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenAllSubscriptions: () -> Unit,
    onOpenSignIn: () -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleBookmark: (VideoCardItem) -> Unit,
    onOpenMenu: (VideoCardItem) -> Unit
) {
    val palette = LocalAppPalette.current
    val mergedChannels = remember(subsState.channels, localSubscriptions) {
        val byId = LinkedHashMap<String, ChannelSummary>()
        subsState.channels.forEach { byId[it.channelId] = it }
        localSubscriptions.forEach { sub ->
            if (!byId.containsKey(sub.channelId)) {
                byId[sub.channelId] = ChannelSummary(
                    channelId = sub.channelId,
                    title = sub.title,
                    avatarUrl = sub.avatarUrl,
                    handle = sub.handle,
                    hasNewContent = sub.hasNewContent,
                    isSubscribed = true
                )
            }
        }
        byId.values.toList()
    }

    PullToRefreshBox(
        isRefreshing = subsState.isLoading && subsState.items.isNotEmpty(),
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().testTag("subs_feed_list")
        ) {
            if (mergedChannels.isNotEmpty()) {
                item(key = "subs_avatar_strip") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(mergedChannels, key = { it.channelId }) { ch ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(62.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenChannel(ch.channelId) }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Box {
                                        ChannelAvatarCircle(
                                            avatarUrl = ch.avatarUrl,
                                            name = ch.title,
                                            sizeDp = 54
                                        )
                                        if (ch.hasNewContent) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(13.dp)
                                                    .clip(CircleShape)
                                                    .background(FlowColors.BlueAccent)
                                                    .border(2.dp, palette.background, CircleShape)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = ch.title,
                                        color = palette.textSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        TextButton(onClick = onOpenAllSubscriptions) {
                            Text("All", color = palette.accentBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (subsState.isLoading && subsState.items.isEmpty()) {
                item { FeedLoadingPlaceholder("Loading subscriptions...") }
            } else if (subsState.items.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Subscriptions,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isSignedIn) "No recent subscription videos yet"
                            else "Subscribe to creators or sign in to sync your YouTube subscriptions",
                            color = palette.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (!isSignedIn) {
                            Button(
                                onClick = onOpenSignIn,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                items(subsState.items, key = { "sub_${it.videoId}" }) { video ->
                    FlowVideoCard(
                        video = video,
                        isSaved = video.videoId in savedIds,
                        isLiked = video.videoId in likedIds,
                        onOpenVideo = { onOpenVideo(video) },
                        onOpenChannel = { video.channelId?.let(onOpenChannel) },
                        onToggleLike = { onToggleLike(video) },
                        onOpenComments = { onOpenComments(video) },
                        onToggleBookmark = { onToggleBookmark(video) },
                        onOpenMenu = { onOpenMenu(video) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(74.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicFeedTabContent(
    musicState: SectionFeedState,
    savedIds: Set<String>,
    likedIds: Set<String>,
    onRefresh: () -> Unit,
    onOpenVideo: (VideoCardItem) -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleBookmark: (VideoCardItem) -> Unit,
    onOpenMenu: (VideoCardItem) -> Unit
) {
    val palette = LocalAppPalette.current
    PullToRefreshBox(
        isRefreshing = musicState.isLoading && musicState.items.isNotEmpty(),
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        when {
            musicState.isLoading && musicState.items.isEmpty() -> FeedLoadingPlaceholder("Loading Music...")
            musicState.error != null && musicState.items.isEmpty() -> FeedErrorState(musicState.error, onRefresh)
            else -> {
                val heroItems = musicState.items.take(4)
                val rest = musicState.items.drop(4)
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (heroItems.isNotEmpty()) {
                        item(key = "music_header") {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = FlowColors.ShortsRed)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Featured Music", color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        item(key = "music_grid") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                heroItems.chunked(2).forEach { rowItems ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        rowItems.forEach { track ->
                                            Surface(
                                                onClick = { onOpenVideo(track) },
                                                color = palette.cardTop,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column {
                                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
                                                        AsyncImage(
                                                            model = track.thumbnailUrl,
                                                            contentDescription = track.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.BottomEnd)
                                                                .padding(6.dp)
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.Black.copy(alpha = 0.72f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                    Column(modifier = Modifier.padding(10.dp)) {
                                                        Text(track.title, color = palette.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                        Text(track.author, color = palette.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                        if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    items(rest, key = { "mus_${it.videoId}" }) { video ->
                        FlowVideoCard(
                            video = video,
                            isSaved = video.videoId in savedIds,
                            isLiked = video.videoId in likedIds,
                            onOpenVideo = { onOpenVideo(video) },
                            onOpenChannel = { video.channelId?.let(onOpenChannel) },
                            onToggleLike = { onToggleLike(video) },
                            onOpenComments = { onOpenComments(video) },
                            onToggleBookmark = { onToggleBookmark(video) },
                            onOpenMenu = { onOpenMenu(video) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(74.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiveFeedTabContent(
    liveState: SectionFeedState,
    savedIds: Set<String>,
    likedIds: Set<String>,
    onRefresh: () -> Unit,
    onOpenVideo: (VideoCardItem) -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleBookmark: (VideoCardItem) -> Unit,
    onOpenMenu: (VideoCardItem) -> Unit
) {
    val palette = LocalAppPalette.current
    PullToRefreshBox(
        isRefreshing = liveState.isLoading && liveState.items.isNotEmpty(),
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        when {
            liveState.isLoading && liveState.items.isEmpty() -> FeedLoadingPlaceholder("Loading Live streams...")
            liveState.error != null && liveState.items.isEmpty() -> FeedErrorState(liveState.error, onRefresh)
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "live_hdr") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = FlowColors.ShortsRed)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Live Now", color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    items(liveState.items, key = { "live_${it.videoId}" }) { video ->
                        FlowVideoCard(
                            video = video.copy(isLive = true),
                            isSaved = video.videoId in savedIds,
                            isLiked = video.videoId in likedIds,
                            onOpenVideo = { onOpenVideo(video) },
                            onOpenChannel = { video.channelId?.let(onOpenChannel) },
                            onToggleLike = { onToggleLike(video) },
                            onOpenComments = { onOpenComments(video) },
                            onToggleBookmark = { onToggleBookmark(video) },
                            onOpenMenu = { onOpenMenu(video) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(74.dp)) }
                }
            }
        }
    }
}

@Composable
fun FeedLoadingPlaceholder(label: String) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 84.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = FlowColors.BrandCrimson)
            Spacer(modifier = Modifier.height(14.dp))
            Text(text = label, color = palette.textSecondary, fontSize = 14.sp)
        }
    }
}

@Composable
fun FeedErrorState(message: String, onRetry: () -> Unit) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                color = palette.textPrimary,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceElevated, contentColor = palette.textPrimary),
                shape = RoundedCornerShape(999.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry")
            }
        }
    }
}
