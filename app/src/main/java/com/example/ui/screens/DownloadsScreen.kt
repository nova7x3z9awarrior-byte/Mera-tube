package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.local.DownloadTaskEntity
import com.example.downloader.DownloadState
import com.example.ui.theme.FlowColors
import com.example.ui.theme.LocalAppPalette

@Composable
fun DownloadsScreen(
    tasks: List<DownloadTaskEntity>,
    onPlayOffline: (DownloadTaskEntity) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (String) -> Unit,
    onCreateShareIntent: (DownloadTaskEntity) -> Intent?,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val context = LocalContext.current
    var filter by remember { mutableStateOf(0) } // 0=All, 1=Video, 2=Audio, 3=In Progress

    val filtered = remember(tasks, filter) {
        when (filter) {
            1 -> tasks.filter { !it.isAudioOnly }
            2 -> tasks.filter { it.isAudioOnly }
            3 -> tasks.filter {
                it.state in setOf(
                    DownloadState.QUEUED,
                    DownloadState.RESOLVING,
                    DownloadState.DOWNLOADING,
                    DownloadState.MERGING,
                    DownloadState.PAUSED,
                    DownloadState.FAILED
                )
            }
            else -> tasks
        }
    }

    val totalBytes = remember(tasks) { tasks.filter { it.state == DownloadState.COMPLETED }.sumOf { it.bytesDownloaded } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("downloads_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Downloads", color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${tasks.count { it.state == DownloadState.COMPLETED }} offline • ${formatMb(totalBytes)}",
                    color = palette.textSecondary,
                    fontSize = 12.5.sp
                )
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Video", "Audio", "Active").forEachIndexed { idx, label ->
                val active = filter == idx
                Surface(
                    onClick = { filter = idx },
                    color = if (active) Color.White else palette.surfaceElevated,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = label,
                        color = if (active) Color.Black else palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DownloadForOffline,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No downloaded videos yet", color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Open any video or Short and choose Download to save it for offline playback",
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.taskId }) { task ->
                    DownloadTaskCard(
                        task = task,
                        onPlay = { onPlayOffline(task) },
                        onPause = { onPause(task.taskId) },
                        onResume = { onResume(task.taskId) },
                        onCancel = { onCancel(task.taskId) },
                        onShare = {
                            onCreateShareIntent(task)?.let { intent ->
                                context.startActivity(Intent.createChooser(intent, "Share offline file"))
                            }
                        },
                        onDelete = { onDelete(task.taskId) }
                    )
                }
                item { Spacer(modifier = Modifier.height(74.dp)) }
            }
        }
    }
}

@Composable
private fun DownloadTaskCard(
    task: DownloadTaskEntity,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalAppPalette.current
    val isCompleted = task.state == DownloadState.COMPLETED
    val isActive = task.state in setOf(DownloadState.QUEUED, DownloadState.RESOLVING, DownloadState.DOWNLOADING, DownloadState.MERGING)

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isCompleted) { onPlay() }
            .testTag("download_item_${task.videoId}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 122.dp, height = 68.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF18181B))
                ) {
                    AsyncImage(
                        model = task.thumbnailUrl,
                        contentDescription = task.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!task.durationText.isNullOrBlank()) {
                        Text(
                            text = task.durationText,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Downloaded",
                            tint = FlowColors.BlueAccent,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp)
                                .size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${task.author} • ${task.qualityLabel}",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val statusLine = when (task.state) {
                        DownloadState.COMPLETED -> "Offline ready • ${formatMb(task.bytesDownloaded)}"
                        DownloadState.DOWNLOADING -> "Downloading ${(task.progress * 100).toInt()}% • ${formatMb(task.bytesDownloaded)}"
                        DownloadState.MERGING -> "Merging video + audio..."
                        DownloadState.RESOLVING -> "Resolving streams..."
                        DownloadState.QUEUED -> "Waiting for network..."
                        DownloadState.PAUSED -> "Paused (${(task.progress * 100).toInt()}%)"
                        DownloadState.FAILED -> task.errorMessage ?: "Download failed"
                        else -> task.state
                    }
                    Text(
                        text = statusLine,
                        color = if (task.state == DownloadState.FAILED) Color(0xFFFCA5A5) else palette.accentBlue,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isActive || task.state == DownloadState.PAUSED) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { task.progress.coerceIn(0f, 1f) },
                    color = FlowColors.BlueAccent,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                if (isActive) {
                    IconButton(onClick = onPause, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause download", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                } else if (task.state == DownloadState.PAUSED || task.state == DownloadState.FAILED || task.state == DownloadState.CANCELLED) {
                    IconButton(onClick = onResume, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (task.state == DownloadState.FAILED) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                            contentDescription = "Resume or retry",
                            tint = FlowColors.BlueAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                } else if (isCompleted) {
                    IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share downloaded file", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete download", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private fun formatMb(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) String.format("%.2f GB", mb / 1024.0)
    else String.format("%.1f MB", mb)
}
