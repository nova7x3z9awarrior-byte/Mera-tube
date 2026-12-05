package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.example.data.local.LocalPlaylistEntity
import com.example.data.media.VideoCardItem
import com.example.ui.state.CommentsSheetState
import com.example.ui.state.DownloadSheetState
import com.example.ui.theme.FlowColors
import com.example.ui.theme.LocalAppPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoContextMenuSheet(
    video: VideoCardItem,
    isSaved: Boolean,
    isWatchLater: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSaveToPlaylist: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onOpenChannel: () -> Unit
) {
    val palette = LocalAppPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FlowColors.MenuBackground,
        contentColor = Color.White,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 10.dp)
                .testTag("video_context_menu_sheet")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 64.dp, height = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        color = FlowColors.TextBright,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = video.author,
                        color = FlowColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            ContextMenuRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                label = "Play next in queue",
                onClick = onPlayNext
            )
            ContextMenuRow(
                icon = if (isWatchLater) Icons.Filled.WatchLater else Icons.Outlined.WatchLater,
                label = if (isWatchLater) "Remove from Watch later" else "Save to Watch later",
                highlight = isWatchLater,
                onClick = onToggleWatchLater
            )
            ContextMenuRow(
                icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
                label = "Save to playlist",
                onClick = onSaveToPlaylist
            )
            ContextMenuRow(
                icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                label = if (isSaved) "Remove bookmark" else "Save to Saved library",
                highlight = isSaved,
                onClick = onToggleBookmark
            )
            ContextMenuRow(
                icon = Icons.Outlined.Download,
                label = "Download",
                onClick = onDownload
            )
            ContextMenuRow(
                icon = Icons.Outlined.Share,
                label = "Share",
                onClick = onShare
            )
            if (!video.channelId.isNullOrBlank()) {
                ContextMenuRow(
                    icon = Icons.Outlined.AccountCircle,
                    label = "Go to channel (${video.author})",
                    onClick = onOpenChannel
                )
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlight) FlowColors.BlueAccent else FlowColors.TextBright,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            color = if (highlight) FlowColors.BlueAccent else FlowColors.TextBright,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
fun DownloadQualitySheet(
    state: DownloadSheetState,
    onSelectChoice: (Int) -> Unit,
    onToggleRemember: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = FlowColors.SheetBackground,
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("download_quality_dialog")
        ) {
            Column(modifier = Modifier.padding(top = 18.dp, bottom = 10.dp)) {
                Text(
                    text = "Download quality",
                    color = FlowColors.TextBright,
                    fontSize = if (state.isShortMode) 17.sp else 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                when {
                    state.isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = FlowColors.BlueAccent, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Inspecting available streams...", color = FlowColors.TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                    state.error != null -> {
                        Text(
                            text = state.error,
                            color = Color(0xFFFCA5A5),
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = if (state.isShortMode) 200.dp else 280.dp)
                                .padding(horizontal = 8.dp)
                        ) {
                            items(state.choices.size) { idx ->
                                val item = state.choices[idx]
                                val selected = idx == state.selectedIndex
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectChoice(idx) }
                                        .padding(horizontal = 12.dp, vertical = if (state.isShortMode) 9.dp else 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .border(
                                                    width = 2.dp,
                                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Text(
                                            text = item.label,
                                            color = FlowColors.TextBright,
                                            fontSize = if (state.isShortMode) 14.5.sp else 15.5.sp
                                        )
                                    }
                                    Text(
                                        text = item.estimatedSizeText ?: "Auto",
                                        color = FlowColors.TextSecondary,
                                        fontSize = if (state.isShortMode) 12.5.sp else 13.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.10f),
                    modifier = Modifier.padding(top = 6.dp)
                )

                // Remember my settings for 30 days checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleRemember(!state.remember30Days) }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (state.remember30Days) Color.White else Color.Transparent)
                            .border(
                                width = if (state.remember30Days) 0.dp else 2.dp,
                                color = Color.White.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(3.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.remember30Days) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color(0xFF121212),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Remember my settings for 30 days",
                        color = FlowColors.TextBright,
                        fontSize = 14.sp
                    )
                }

                // Cancel / Download action row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = FlowColors.TextBright, fontWeight = FontWeight.Medium)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        enabled = !state.isLoading && state.choices.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FlowColors.BlueAccent,
                            contentColor = Color(0xFF0F0F0F)
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("confirm_download_button")
                    ) {
                        Text("Download", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistPickerDialog(
    video: VideoCardItem,
    playlists: List<LocalPlaylistEntity>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit
) {
    var newTitle by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = FlowColors.SheetBackground,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("playlist_picker_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Save video to...",
                        color = FlowColors.TextBright,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = FlowColors.TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                    items(playlists, key = { it.playlistId }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPlaylist(pl.playlistId) }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.PlaylistAdd,
                                contentDescription = null,
                                tint = FlowColors.TextBright
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = pl.title,
                                color = FlowColors.TextBright,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        placeholder = { Text("New playlist title", color = FlowColors.TextSecondary, fontSize = 13.5.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = FlowColors.BlueAccent,
                            unfocusedBorderColor = FlowColors.ChipBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { if (newTitle.isNotBlank()) onCreatePlaylist(newTitle.trim()) },
                        enabled = newTitle.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = FlowColors.BlueAccent, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create playlist", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    state: CommentsSheetState,
    isSignedIn: Boolean,
    onDismiss: () -> Unit,
    onLoadMore: () -> Unit,
    onPostComment: (String) -> Unit,
    onSignInClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FlowColors.SurfaceDark,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp, max = 560.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .testTag("comments_bottom_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Comments", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (!state.totalCount.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(state.totalCount, color = FlowColors.TextSecondary, fontSize = 14.sp)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close comments", tint = Color.White)
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            when {
                state.turnedOff -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Comments are turned off for this video.", color = FlowColors.TextSecondary, fontSize = 14.sp)
                    }
                }
                state.isLoading && state.comments.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = FlowColors.BlueAccent)
                    }
                }
                state.error != null && state.comments.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(state.error, color = FlowColors.TextSecondary, fontSize = 14.sp)
                    }
                }
                state.comments.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No comments yet", color = FlowColors.TextSecondary, fontSize = 14.sp)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(6.dp)) }
                        items(state.comments, key = { it.id.ifBlank { it.text.hashCode().toString() } }) { c ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                ChannelAvatarCircle(avatarUrl = c.authorPhoto, name = c.author, sizeDp = 30)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(c.author)
                                            if (!c.published.isNullOrBlank()) append(" • ${c.published}")
                                        },
                                        color = FlowColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = c.text,
                                        color = FlowColors.TextBright,
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp
                                    )
                                    if (!c.likeCount.isNullOrBlank() || !c.replyCount.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = listOfNotNull(
                                                c.likeCount?.let { "$it likes" },
                                                c.replyCount?.let { "$it replies" }
                                            ).joinToString("  •  "),
                                            color = FlowColors.BlueAccent,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                            }
                        }
                        if (state.nextKey != null) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(onClick = onLoadMore) {
                                        Text("Load more comments", color = FlowColors.BlueAccent)
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)) }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            if (isSignedIn && state.createKey != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Add a comment...", color = FlowColors.TextSecondary, fontSize = 13.5.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = FlowColors.BlueAccent,
                            unfocusedBorderColor = FlowColors.ChipBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = commentText.isNotBlank() && !state.isPosting,
                        onClick = {
                            onPostComment(commentText)
                            commentText = ""
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Post comment",
                            tint = if (commentText.isNotBlank()) FlowColors.BlueAccent else FlowColors.TextSecondary
                        )
                    }
                }
            } else if (!isSignedIn) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sign in to comment on videos", color = FlowColors.TextSecondary, fontSize = 13.sp)
                    TextButton(onClick = onSignInClick) {
                        Text("Sign in", color = FlowColors.BlueAccent)
                    }
                }
            }
        }
    }
}
