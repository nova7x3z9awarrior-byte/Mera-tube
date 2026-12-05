package com.example.downloader

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.core.PreferenceStore
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadTaskEntity
import com.example.data.media.DownloadFormatChoice
import com.example.data.media.VideoCardItem
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

object DownloadState {
    const val QUEUED = "QUEUED"
    const val RESOLVING = "RESOLVING"
    const val DOWNLOADING = "DOWNLOADING"
    const val MERGING = "MERGING"
    const val PAUSED = "PAUSED"
    const val COMPLETED = "COMPLETED"
    const val FAILED = "FAILED"
    const val CANCELLED = "CANCELLED"
}

class DownloadCoordinator(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val preferenceStore: PreferenceStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    val allDownloads: Flow<List<DownloadTaskEntity>> = downloadDao.observeAllTasks()
    val completedDownloads: Flow<List<DownloadTaskEntity>> = downloadDao.observeCompletedTasks()

    fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Video Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows progress for offline video and audio downloads"
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun reconcileOnStartup() {
        ensureNotificationChannel()
        scope.launch {
            val inflight = downloadDao.getInFlightTasks()
            inflight.forEach { task ->
                if (task.state == DownloadState.MERGING || task.state == DownloadState.DOWNLOADING) {
                    enqueueWorker(task)
                }
            }
        }
    }

    suspend fun enqueueDownload(
        video: VideoCardItem,
        choice: DownloadFormatChoice
    ): String {
        ensureNotificationChannel()
        val existing = downloadDao.getTask("dl_${video.videoId}")
        val gen = (existing?.executionGeneration ?: 0L) + 1L
        val taskId = "dl_${video.videoId}"
        val task = DownloadTaskEntity(
            taskId = taskId,
            videoId = video.videoId,
            title = video.title,
            author = video.author,
            channelId = video.channelId,
            thumbnailUrl = video.thumbnailUrl,
            durationText = video.durationText,
            qualityLabel = choice.label,
            targetHeight = choice.height,
            isAudioOnly = choice.isAudioOnly,
            mimeType = choice.mimeType,
            state = DownloadState.QUEUED,
            progress = 0f,
            bytesDownloaded = 0L,
            totalBytes = 0L,
            executionGeneration = gen,
            errorMessage = null
        )
        downloadDao.upsertTask(task)
        enqueueWorker(task, choice.videoUrl, choice.audioUrl)
        DiagnosticRecorder.record(DiagnosticEvent.Level.INFO, "Downloads", "Queued ${video.title} (${choice.label})")
        return taskId
    }

    private suspend fun enqueueWorker(
        task: DownloadTaskEntity,
        videoUrl: String? = null,
        audioUrl: String? = null
    ) {
        val settings = preferenceStore.settingsFlow.first()
        val networkType = if (settings.downloadWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .build()

        val input = Data.Builder()
            .putString(DownloadWorker.KEY_TASK_ID, task.taskId)
            .putLong(DownloadWorker.KEY_GENERATION, task.executionGeneration)
            .apply {
                if (!videoUrl.isNullOrBlank()) putString(DownloadWorker.KEY_VIDEO_URL, videoUrl)
                if (!audioUrl.isNullOrBlank()) putString(DownloadWorker.KEY_AUDIO_URL, audioUrl)
            }
            .build()

        val req = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setConstraints(constraints)
            .setInputData(input)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .addTag(task.taskId)
            .build()

        downloadDao.upsertTask(task.copy(workRequestId = req.id.toString(), updatedAtMs = System.currentTimeMillis()))
        workManager.enqueueUniqueWork(task.taskId, ExistingWorkPolicy.REPLACE, req)
    }

    fun pause(taskId: String) {
        scope.launch {
            val task = downloadDao.getTask(taskId) ?: return@launch
            workManager.cancelUniqueWork(taskId)
            downloadDao.upsertTask(
                task.copy(
                    state = DownloadState.PAUSED,
                    executionGeneration = task.executionGeneration + 1L,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun resume(taskId: String) {
        scope.launch {
            val task = downloadDao.getTask(taskId) ?: return@launch
            val next = task.copy(
                state = DownloadState.QUEUED,
                executionGeneration = task.executionGeneration + 1L,
                errorMessage = null,
                updatedAtMs = System.currentTimeMillis()
            )
            downloadDao.upsertTask(next)
            enqueueWorker(next)
        }
    }

    fun cancel(taskId: String) {
        scope.launch {
            workManager.cancelUniqueWork(taskId)
            val task = downloadDao.getTask(taskId) ?: return@launch
            downloadDao.upsertTask(
                task.copy(
                    state = DownloadState.CANCELLED,
                    executionGeneration = task.executionGeneration + 1L,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            cleanupTempFiles(taskId)
        }
    }

    fun delete(taskId: String) {
        scope.launch {
            workManager.cancelUniqueWork(taskId)
            val task = downloadDao.getTask(taskId)
            if (task?.localFilePath != null) {
                runCatching { File(task.localFilePath).delete() }
            }
            cleanupTempFiles(taskId)
            downloadDao.deleteAssets(taskId)
            downloadDao.deleteTask(taskId)
        }
    }

    fun createShareIntent(task: DownloadTaskEntity): Intent? {
        val path = task.localFilePath ?: return null
        val file = File(path)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = if (task.isAudioOnly) "audio/*" else "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, task.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun cleanupTempFiles(taskId: String) {
        val dir = File(context.filesDir, "dl_temp/$taskId")
        if (dir.exists()) dir.deleteRecursively()
    }

    companion object {
        const val CHANNEL_ID = "suii_downloads_channel"
    }
}
