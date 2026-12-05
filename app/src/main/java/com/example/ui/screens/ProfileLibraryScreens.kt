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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.account.SessionState
import com.example.data.local.LocalPlaylistEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.media.PlaylistDetailModel
import com.example.data.media.VideoCardItem
import com.example.ui.components.ChannelAvatarCircle
import com.example.ui.components.FlowVideoCard
import com.example.ui.components.ShortsGlyphIcon
import com.example.ui.state.SpecialCollectionKind
import com.example.ui.theme.FlowColors
import com.example.ui.theme.LocalAppPalette

@Composable
fun ProfileScreen(
    session: SessionState,
    history: List<WatchHistoryEntity>,
    savedShorts: List<VideoCardItem>,
    savedVideos: List<VideoCardItem>,
    watchLater: List<VideoCardItem>,
    likedVideos: List<VideoCardItem>,
    downloadCount: Int,
    localPlaylists: List<LocalPlaylistEntity>,
    remotePlaylists: List<VideoCardItem>,
    onOpenAccounts: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOwnChannel: (String) -> Unit,
    onOpenCollection: (SpecialCollectionKind) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenPlaylist: (String, Boolean) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onOpenVideo: (VideoCardItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    var filterTab by remember { mutableStateOf(0) } // 0 = All/Recents, 1 = Playlists
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(bottom = 86.dp)
    ) {
        // FLOW Top Action Row: Accounts Pill | Bell | Search | Settings
        item(key = "prof_topbar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenAccounts,
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("profile_accounts_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Accounts", color = palette.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenNotifications) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = palette.textPrimary)
                    }
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search", tint = palette.textPrimary)
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_button")) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = palette.textPrimary)
                    }
                }
            }
        }

        // User Identity Hero Row
        item(key = "prof_identity") {
            val name = session.activeAccount?.name ?: if (session.privateBrowsing) "Incognito Mode" else "Suii Tube Guest"
            val subtitle = when {
                session.privateBrowsing -> "Private browsing is active"
                session.activeAccount != null -> session.activeAccount.email ?: "Signed in"
                else -> "Tap Accounts to sign in with YouTube"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelAvatarCircle(
                    avatarUrl = session.activeAccount?.photoUrl,
                    name = name,
                    sizeDp = 64
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, color = palette.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(subtitle, color = palette.textSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (session.activeAccount != null) {
                            Surface(
                                onClick = { onOpenOwnChannel(session.activeAccount.id) },
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "View channel",
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            Surface(
                                onClick = onOpenAccounts,
                                color = Color.White,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Sign in",
                                    color = Color.Black,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Watch History Horizontal Strip
        item(key = "prof_history_hdr") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("History", color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onOpenCollection(SpecialCollectionKind.WATCH_HISTORY) }) {
                    Text("View all", color = palette.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item(key = "prof_history_strip") {
            if (history.isEmpty()) {
                Text(
                    text = "Videos you watch will appear here",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(history.take(12), key = { it.videoId }) { h ->
                        val card = VideoCardItem(
                            videoId = h.videoId,
                            title = h.title,
                            author = h.author,
                            channelId = h.channelId,
                            thumbnailUrl = h.thumbnailUrl,
                            durationText = h.durationText,
                            isShort = h.isShort
                        )
                        Column(
                            modifier = Modifier
                                .width(146.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenVideo(card) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1E1E22))
                            ) {
                                AsyncImage(
                                    model = h.thumbnailUrl,
                                    contentDescription = h.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (h.durationMs > 0L && h.positionMs > 0L) {
                                    val frac = (h.positionMs.toFloat() / h.durationMs.toFloat()).coerceIn(0.05f, 1f)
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
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = h.title,
                                color = palette.textPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = h.author,
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Library Header + Recents / Playlists Filter Pills
        item(key = "prof_library_hdr") {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Library", color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showCreatePlaylistDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New playlist", color = palette.accentBlue, fontSize = 13.sp)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Recents", "Playlists").forEachIndexed { idx, label ->
                        val active = filterTab == idx
                        Surface(
                            onClick = { filterTab = idx },
                            color = if (active) Color.White else palette.surfaceElevated,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.Black else palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Core Collections
        if (filterTab == 0) {
            item(key = "lib_saved_shorts") {
                LibraryRowItem(
                    icon = Icons.Rounded.PlayArrow,
                    iconTint = FlowColors.ShortsRed,
                    title = "Saved Shorts",
                    subtitle = "${savedShorts.size} Shorts",
                    tag = "library_saved_shorts_row",
                    onClick = { onOpenCollection(SpecialCollectionKind.SAVED_SHORTS) }
                )
            }
            item(key = "lib_saved_videos") {
                LibraryRowItem(
                    icon = Icons.Outlined.BookmarkBorder,
                    iconTint = palette.accentBlue,
                    title = "Saved Videos",
                    subtitle = "${savedVideos.size} saved",
                    tag = "library_saved_videos_row",
                    onClick = { onOpenCollection(SpecialCollectionKind.SAVED_VIDEOS) }
                )
            }
            item(key = "lib_watch_later") {
                LibraryRowItem(
                    icon = Icons.Outlined.WatchLater,
                    iconTint = palette.textPrimary,
                    title = "Watch later",
                    subtitle = "${watchLater.size} videos",
                    tag = "library_watch_later_row",
                    onClick = { onOpenCollection(SpecialCollectionKind.WATCH_LATER) }
                )
            }
            item(key = "lib_liked") {
                LibraryRowItem(
                    icon = Icons.Outlined.ThumbUp,
                    iconTint = palette.textPrimary,
                    title = "Liked videos",
                    subtitle = "${likedVideos.size} videos",
                    tag = "library_liked_videos_row",
                    onClick = { onOpenCollection(SpecialCollectionKind.LIKED_VIDEOS) }
                )
            }
            item(key = "lib_downloads") {
                LibraryRowItem(
                    icon = Icons.Outlined.DownloadForOffline,
                    iconTint = palette.textPrimary,
                    title = "Downloads",
                    subtitle = "$downloadCount offline items",
                    onClick = onOpenDownloads
                )
            }
            item(key = "lib_subs") {
                LibraryRowItem(
                    icon = Icons.Rounded.Subscriptions,
                    iconTint = palette.textPrimary,
                    title = "All subscriptions",
                    subtitle = "Manage channels",
                    onClick = { onOpenCollection(SpecialCollectionKind.ALL_SUBSCRIPTIONS) }
                )
            }
        }

        // User Local Playlists
        if (localPlaylists.isNotEmpty()) {
            item(key = "lib_local_pl_hdr") {
                Text(
                    text = "Your Playlists",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
            items(localPlaylists, key = { it.playlistId }) { pl ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlaylist(pl.playlistId, true) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 72.dp, height = 46.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!pl.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = pl.thumbnailUrl,
                                contentDescription = pl.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = palette.textSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Local playlist", color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textSecondary)
                }
            }
        }

        // Remote YouTube Playlists (when signed in)
        if (remotePlaylists.isNotEmpty()) {
            item(key = "lib_remote_pl_hdr") {
                Text(
                    text = "YouTube Playlists",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
            items(remotePlaylists, key = { "rpl_${it.playlistId ?: it.videoId}" }) { item ->
                val plId = item.playlistId ?: item.videoId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlaylist(plId, false) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 72.dp, height = 46.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceElevated)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.author.ifBlank { "Playlist" }, color = palette.textSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textSecondary)
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        var newTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = FlowColors.SheetBackground,
            title = { Text("New Playlist", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    placeholder = { Text("Enter playlist name", color = FlowColors.TextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = FlowColors.BlueAccent
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            onCreatePlaylist(newTitle.trim())
                            showCreatePlaylistDialog = false
                        }
                    }
                ) {
                    Text("Create", color = FlowColors.BlueAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel", color = FlowColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LibraryRowItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    tag: String = "",
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .let { if (tag.isNotEmpty()) it.testTag(tag) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = palette.textSecondary, fontSize = 12.5.sp)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textSecondary)
    }
}

@Composable
fun SavedShortsGridScreen(
    shorts: List<VideoCardItem>,
    onBack: () -> Unit,
    onOpenShort: (VideoCardItem, List<VideoCardItem>) -> Unit,
    onRemoveSaved: (VideoCardItem) -> Unit
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("saved_shorts_screen")
    ) {
        SubPageTopBar(title = "Saved Shorts (${shorts.size})", onBack = onBack)
        if (shorts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No saved Shorts yet. Tap Save on any Short!", color = palette.textSecondary, fontSize = 14.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(shorts, key = { it.videoId }) { item ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(9f / 14.5f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1A1A1D))
                            .clickable { onOpenShort(item, shorts) }
                    ) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.85f)))
                        )
                        IconButton(
                            onClick = { onRemoveSaved(item) },
                            modifier = Modifier.align(Alignment.TopEnd).size(30.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove saved short", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    detail: PlaylistDetailModel?,
    isLoading: Boolean,
    savedIds: Set<String>,
    likedIds: Set<String>,
    onBack: () -> Unit,
    onPlayAll: (List<VideoCardItem>, Boolean) -> Unit,
    onOpenVideo: (VideoCardItem, List<VideoCardItem>) -> Unit,
    onRemoveFromLocalPlaylist: (String, String) -> Unit,
    onRenameLocalPlaylist: (String, String) -> Unit,
    onDeleteLocalPlaylist: (String) -> Unit,
    onToggleBookmark: (VideoCardItem) -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onOpenMenu: (VideoCardItem) -> Unit
) {
    val palette = LocalAppPalette.current
    var filterMode by remember { mutableStateOf(0) } // 0=All, 1=Videos, 2=Shorts
    var showRenameDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("playlist_detail_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            if (detail?.isLocal == true) {
                Row {
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Rename playlist", tint = palette.textPrimary)
                    }
                    IconButton(onClick = { onDeleteLocalPlaylist(detail.playlistId) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete playlist", tint = Color(0xFFFCA5A5))
                    }
                }
            }
        }

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FlowColors.BlueAccent)
                }
            }
            detail == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Playlist unavailable", color = palette.textSecondary)
                }
            }
            else -> {
                val filtered = remember(detail.items, filterMode) {
                    when (filterMode) {
                        1 -> detail.items.filter { !it.isShort }
                        2 -> detail.items.filter { it.isShort }
                        else -> detail.items
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "pl_hero") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(FlowColors.BrandCrimson.copy(alpha = 0.28f), palette.surface)
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            detail.items.firstOrNull()?.thumbnailUrl?.let { thumb ->
                                AsyncImage(
                                    model = thumb,
                                    contentDescription = detail.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            Text(detail.title, color = palette.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${detail.owner ?: "You"} • ${detail.items.size} videos",
                                color = palette.textSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { if (filtered.isNotEmpty()) onPlayAll(filtered, false) },
                                    enabled = filtered.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Play all", fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { if (filtered.isNotEmpty()) onPlayAll(filtered.shuffled(), true) },
                                    enabled = filtered.isNotEmpty(),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Shuffle", color = palette.textPrimary)
                                }
                            }
                        }
                    }

                    item(key = "pl_filters") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("All", "Videos", "Shorts").forEachIndexed { idx, label ->
                                val active = filterMode == idx
                                Surface(
                                    onClick = { filterMode = idx },
                                    color = if (active) Color.White else palette.surfaceElevated,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) Color.Black else palette.textPrimary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(filtered, key = { it.videoId }) { v ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surface)
                                .clickable { onOpenVideo(v, filtered) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = v.thumbnailUrl,
                                contentDescription = v.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 112.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.title, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(v.author, color = palette.textSecondary, fontSize = 12.sp, maxLines = 1)
                            }
                            if (detail.isLocal) {
                                IconButton(onClick = { onRemoveFromLocalPlaylist(detail.playlistId, v.videoId) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove from playlist", tint = palette.textSecondary)
                                }
                            } else {
                                IconButton(onClick = { onOpenMenu(v) }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = palette.textSecondary)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(74.dp)) }
                }
            }
        }
    }

    if (showRenameDialog && detail != null) {
        var title by remember(detail.title) { mutableStateOf(detail.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = FlowColors.SheetBackground,
            title = { Text("Rename Playlist", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        onRenameLocalPlaylist(detail.playlistId, title.trim())
                        showRenameDialog = false
                    }
                }) { Text("Save", color = FlowColors.BlueAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel", color = FlowColors.TextSecondary) }
            }
        )
    }
}

@Composable
fun CollectionDetailScreen(
    kind: SpecialCollectionKind,
    items: List<VideoCardItem>,
    history: List<WatchHistoryEntity>,
    subscriptions: List<SubscriptionEntity>,
    savedIds: Set<String>,
    likedIds: Set<String>,
    onBack: () -> Unit,
    onOpenVideo: (VideoCardItem, List<VideoCardItem>) -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleBookmark: (VideoCardItem) -> Unit,
    onOpenMenu: (VideoCardItem) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onToggleSubscribe: (SubscriptionEntity) -> Unit
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("collection_detail_screen")
    ) {
        SubPageTopBar(
            title = kind.title,
            onBack = onBack,
            trailing = {
                if (kind == SpecialCollectionKind.WATCH_HISTORY && history.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Text("Clear all", color = FlowColors.ShortsRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )

        when (kind) {
            SpecialCollectionKind.ALL_SUBSCRIPTIONS -> {
                if (subscriptions.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No channel subscriptions saved yet", color = palette.textSecondary)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(subscriptions, key = { it.channelId }) { sub ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surface)
                                    .clickable { onOpenChannel(sub.channelId) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ChannelAvatarCircle(avatarUrl = sub.avatarUrl, name = sub.title, sizeDp = 44)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sub.title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    sub.handle?.let { Text(it, color = palette.textSecondary, fontSize = 12.sp) }
                                }
                                Surface(
                                    onClick = { onToggleSubscribe(sub) },
                                    color = palette.surfaceElevated,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text("Subscribed", color = palette.textPrimary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                }
            }

            SpecialCollectionKind.WATCH_HISTORY -> {
                if (history.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Your watch history is empty", color = palette.textSecondary)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(history, key = { it.videoId }) { h ->
                            val v = VideoCardItem(
                                videoId = h.videoId,
                                title = h.title,
                                author = h.author,
                                channelId = h.channelId,
                                thumbnailUrl = h.thumbnailUrl,
                                durationText = h.durationText,
                                isShort = h.isShort
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surface)
                                    .clickable { onOpenVideo(v, listOf(v)) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = h.thumbnailUrl,
                                    contentDescription = h.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 112.dp, height = 64.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(h.title, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(h.author, color = palette.textSecondary, fontSize = 12.sp)
                                }
                                IconButton(onClick = { onRemoveHistory(h.videoId) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove from history", tint = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No videos in ${kind.title} yet", color = palette.textSecondary)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(items, key = { it.videoId }) { v ->
                            FlowVideoCard(
                                video = v,
                                isSaved = v.videoId in savedIds,
                                isLiked = v.videoId in likedIds,
                                onOpenVideo = { onOpenVideo(v, items) },
                                onOpenChannel = { v.channelId?.let(onOpenChannel) },
                                onToggleLike = { onToggleLike(v) },
                                onOpenComments = { onOpenComments(v) },
                                onToggleBookmark = { onToggleBookmark(v) },
                                onOpenMenu = { onOpenMenu(v) }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(74.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
fun SubPageTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    val palette = LocalAppPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("subpage_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailing()
        }
        HorizontalDivider(color = palette.divider)
    }
}
