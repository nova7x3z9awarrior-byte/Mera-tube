package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.media.VideoCardItem
import com.example.ui.components.ChannelAvatarCircle
import com.example.ui.components.FlowVideoCard
import com.example.ui.state.ChannelScreenState
import com.example.ui.state.ChannelSortFilter
import com.example.ui.theme.FlowColors
import com.example.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch

@Composable
fun ChannelScreen(
    state: ChannelScreenState,
    subscribedChannelIds: Set<String>,
    savedIds: Set<String>,
    likedIds: Set<String>,
    onBack: () -> Unit,
    onToggleInChannelSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectTab: (Int) -> Unit,
    onSelectSortFilter: (ChannelSortFilter) -> Unit,
    onToggleSubscribe: (String, String, String?, String) -> Unit,
    onOpenVideo: (VideoCardItem, List<VideoCardItem>) -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleBookmark: (VideoCardItem) -> Unit,
    onOpenMenu: (VideoCardItem) -> Unit
) {
    val palette = LocalAppPalette.current
    val scope = rememberCoroutineScope()
    var expandBio by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("channel_screen")
    ) {
        // Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(
                    text = state.detail?.title ?: "Channel",
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleInChannelSearch) {
                Icon(
                    imageVector = if (state.inChannelSearchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Search channel",
                    tint = palette.textPrimary
                )
            }
        }

        AnimatedVisibility(visible = state.inChannelSearchVisible) {
            OutlinedTextField(
                value = state.inChannelQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search videos in channel...", color = FlowColors.TextSecondary, fontSize = 13.5.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    focusedBorderColor = palette.accentBlue,
                    unfocusedBorderColor = palette.chipBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FlowColors.BrandCrimson)
                }
            }
            state.error != null || state.detail == null -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(state.error ?: "Unable to load channel", color = palette.textSecondary)
                }
            }
            else -> {
                val detail = state.detail
                val isSub = detail.subscribed || (detail.channelId in subscribedChannelIds)
                val tabs = detail.tabs.ifEmpty {
                    listOf(
                        com.example.data.media.ChannelTabPage("Home", detail.channelId, null, true),
                        com.example.data.media.ChannelTabPage("Videos", detail.channelId, null, false),
                        com.example.data.media.ChannelTabPage("Shorts", detail.channelId, null, false),
                        com.example.data.media.ChannelTabPage("Posts", detail.channelId, null, false)
                    )
                }
                val pagerState = rememberPagerState(initialPage = state.selectedTabIndex.coerceIn(0, tabs.lastIndex), pageCount = { tabs.size })

                LaunchedEffect(pagerState.settledPage) {
                    if (pagerState.settledPage != state.selectedTabIndex) {
                        onSelectTab(pagerState.settledPage)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    // Banner + Identity Header
                    item(key = "ch_hero") {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            if (!detail.bannerUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = detail.bannerUrl,
                                    contentDescription = "${detail.title} banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ChannelAvatarCircle(avatarUrl = detail.avatarUrl, name = detail.title, sizeDp = 66)
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(detail.title, color = palette.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                    val subMeta = listOfNotNull(
                                        detail.handle,
                                        detail.subscriberCount,
                                        detail.videoCount
                                    ).joinToString(" • ")
                                    if (subMeta.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(subMeta, color = palette.textSecondary, fontSize = 12.5.sp)
                                    }
                                }
                            }

                            if (detail.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = detail.description,
                                    color = palette.textSecondary,
                                    fontSize = 13.sp,
                                    maxLines = if (expandBio) 12 else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { expandBio = !expandBio }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onToggleSubscribe(detail.channelId, detail.title, detail.handle, detail.avatarUrl)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSub) palette.surfaceElevated else Color.White,
                                    contentColor = if (isSub) palette.textPrimary else Color(0xFF0F0F0F)
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("channel_subscribe_button")
                            ) {
                                Text(
                                    text = if (isSub) "Subscribed" else "Subscribe",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                )
                            }
                        }
                    }

                    // Channel Tabs Bar
                    item(key = "ch_tabs") {
                        TabRow(
                            selectedTabIndex = pagerState.currentPage,
                            containerColor = palette.headerBackground,
                            contentColor = palette.textPrimary,
                            indicator = { positions ->
                                if (pagerState.currentPage < positions.size) {
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(positions[pagerState.currentPage]),
                                        color = Color.White,
                                        height = 2.5.dp
                                    )
                                }
                            },
                            divider = { HorizontalDivider(color = palette.divider) }
                        ) {
                            tabs.forEachIndexed { idx, tab ->
                                Tab(
                                    selected = pagerState.currentPage == idx,
                                    onClick = {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                        onSelectTab(idx)
                                    },
                                    text = {
                                        Text(
                                            text = tab.title,
                                            fontWeight = if (pagerState.currentPage == idx) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (pagerState.currentPage == idx) palette.textPrimary else palette.textSecondary
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Active Tab HorizontalPager Body
                    item(key = "ch_pager_body") {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(620.dp)
                        ) { pageIdx ->
                            val tabTitle = tabs.getOrNull(pageIdx)?.title.orEmpty()
                            val loadingThis = pageIdx in state.tabLoading
                            val rawVideos = state.tabFeeds[pageIdx].orEmpty()
                            val filtered = remember(rawVideos, state.inChannelQuery, state.sortFilter) {
                                val q = state.inChannelQuery.trim().lowercase()
                                val byQ = if (q.isBlank()) rawVideos else rawVideos.filter { it.title.lowercase().contains(q) }
                                when (state.sortFilter) {
                                    ChannelSortFilter.OLDEST -> byQ.reversed()
                                    else -> byQ
                                }
                            }

                            when {
                                loadingThis -> {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = FlowColors.BlueAccent)
                                    }
                                }

                                tabTitle.equals("Posts", ignoreCase = true) || tabTitle.equals("Community", ignoreCase = true) -> {
                                    if (state.posts.isEmpty()) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text("No community posts", color = palette.textSecondary)
                                        }
                                    } else {
                                        LazyColumn(
                                            contentPadding = PaddingValues(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(state.posts, key = { it.postId.ifBlank { it.text.hashCode().toString() } }) { post ->
                                                Surface(color = palette.surface, shape = RoundedCornerShape(14.dp)) {
                                                    Column(modifier = Modifier.padding(14.dp)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            ChannelAvatarCircle(post.authorAvatar, post.author, 32)
                                                            Spacer(modifier = Modifier.width(10.dp))
                                                            Column {
                                                                Text(post.author, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                                post.published?.let { Text(it, color = palette.textSecondary, fontSize = 11.5.sp) }
                                                            }
                                                        }
                                                        if (post.text.isNotBlank()) {
                                                            Spacer(modifier = Modifier.height(8.dp))
                                                            Text(post.text, color = palette.textPrimary, fontSize = 14.sp, lineHeight = 19.sp)
                                                        }
                                                        post.images.firstOrNull()?.let { img ->
                                                            Spacer(modifier = Modifier.height(10.dp))
                                                            AsyncImage(
                                                                model = img,
                                                                contentDescription = null,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))
                                                            )
                                                        }
                                                        if (post.pollChoices.isNotEmpty()) {
                                                            Spacer(modifier = Modifier.height(8.dp))
                                                            post.pollChoices.forEach { choice ->
                                                                Surface(
                                                                    color = palette.surfaceElevated,
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                                    ) {
                                                                        Text(choice.text, color = palette.textPrimary, fontSize = 13.sp)
                                                                        choice.percentage?.let {
                                                                            Text(it, color = palette.accentBlue, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(8.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(Icons.Outlined.ThumbUp, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(post.likes ?: "0", color = palette.textSecondary, fontSize = 12.sp)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                tabTitle.equals("Shorts", ignoreCase = true) -> {
                                    if (filtered.isEmpty()) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text("No Shorts on this channel", color = palette.textSecondary)
                                        }
                                    } else {
                                        LazyColumn(contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            items(filtered.chunked(3)) { rowItems ->
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                                    rowItems.forEach { s ->
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .aspectRatio(9f / 14.5f)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .clickable { onOpenVideo(s.copy(isShort = true), filtered) }
                                                        ) {
                                                            AsyncImage(model = s.thumbnailUrl, contentDescription = s.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .background(Brush.verticalGradient(0.5f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.85f)))
                                                            )
                                                            Text(
                                                                text = s.title,
                                                                color = Color.White,
                                                                fontSize = 11.sp,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                                                            )
                                                        }
                                                    }
                                                    repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    LazyColumn(
                                        contentPadding = PaddingValues(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        if (tabTitle.equals("Videos", ignoreCase = true) || pageIdx == 1) {
                                            item(key = "ch_sort_bar") {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    ChannelSortFilter.entries.forEach { f ->
                                                        val active = state.sortFilter == f
                                                        Surface(
                                                            onClick = { onSelectSortFilter(f) },
                                                            color = if (active) Color.White else palette.surfaceElevated,
                                                            shape = RoundedCornerShape(999.dp)
                                                        ) {
                                                            Text(
                                                                text = f.label,
                                                                color = if (active) Color.Black else palette.textPrimary,
                                                                fontSize = 12.5.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (filtered.isEmpty()) {
                                            item {
                                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                                    Text("No videos found", color = palette.textSecondary)
                                                }
                                            }
                                        } else {
                                            items(filtered, key = { "${pageIdx}_${it.videoId}" }) { v ->
                                                FlowVideoCard(
                                                    video = v,
                                                    isSaved = v.videoId in savedIds,
                                                    isLiked = v.videoId in likedIds,
                                                    onOpenVideo = { onOpenVideo(v, filtered) },
                                                    onOpenChannel = {},
                                                    onToggleLike = { onToggleLike(v) },
                                                    onOpenComments = { onOpenComments(v) },
                                                    onToggleBookmark = { onToggleBookmark(v) },
                                                    onOpenMenu = { onOpenMenu(v) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
