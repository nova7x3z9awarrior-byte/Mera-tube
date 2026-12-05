package com.example.downloader

import android.content.ContentValues
import android.content.Context
import android.content.pm.ServiceInfo
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadTaskEntity
import com.example.data.media.YouTubeEngine
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer

class DownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params), KoinComponent {

    private val downloadDao: DownloadDao by inject()
    private val youtubeEngine: YouTubeEngine by inject()
    private val okHttpClient: OkHttpClient by inject()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return@withContext Result.failure()
        val generation = inputData.getLong(KEY_GENERATION, -1L)

        var task = downloadDao.getTask(taskId) ?: return@withContext Result.failure()
        if (task.executionGeneration != generation) {
            return@withContext Result.success() // Stale worker superseded by pause/resume/retry
        }

        runCatching {
            setForeground(createForegroundInfo(task.title, 0))
        }

        try {
            var videoUrl = inputData.getString(KEY_VIDEO_URL)
            var audioUrl = inputData.getString(KEY_AUDIO_URL)

            if (videoUrl.isNullOrBlank()) {
                task = updateState(task, DownloadState.RESOLVING, progress = 0.02f)
                val choices = youtubeEngine.getDownloadChoices(task.videoId).getOrThrow()
                val match = choices.firstOrNull {
                    it.isAudioOnly == task.isAudioOnly && it.height == task.targetHeight
                } ?: choices.firstOrNull { it.isAudioOnly == task.isAudioOnly }
                    ?: choices.firstOrNull()
                    ?: throw IllegalStateException("No downloadable streams available")
                videoUrl = match.videoUrl
                audioUrl = match.audioUrl
            }

            if (isStopped || !isCurrentGeneration(taskId, generation)) return@withContext Result.success()

            val tempDir = File(applicationContext.filesDir, "dl_temp/$taskId").apply { mkdirs() }
            val primaryPart = File(tempDir, if (task.isAudioOnly) "audio.part" else "video.part")
            val audioPart = if (!audioUrl.isNullOrBlank()) File(tempDir, "audio_merge.part") else null

            task = updateState(task, DownloadState.DOWNLOADING, progress = 0.05f)

            val primaryTotal = downloadWithResume(
                url = videoUrl,
                dest = primaryPart,
                taskId = taskId,
                generation = generation,
                baseProgress = 0.05f,
                progressSpan = if (audioPart != null) 0.65f else 0.90f,
                title = task.title
            )
            if (isStopped || !isCurrentGeneration(taskId, generation)) return@withContext Result.success()

            if (audioPart != null && !audioUrl.isNullOrBlank()) {
                downloadWithResume(
                    url = audioUrl,
                    dest = audioPart,
                    taskId = taskId,
                    generation = generation,
                    baseProgress = 0.70f,
                    progressSpan = 0.22f,
                    title = task.title
                )
            }
            if (isStopped || !isCurrentGeneration(taskId, generation)) return@withContext Result.success()

            val outputDir = File(applicationContext.filesDir, "downloads").apply { mkdirs() }
            val safeFileTitle = task.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(42).ifBlank { task.videoId }
            val ext = if (task.isAudioOnly) "m4a" else "mp4"
            val finalFile = File(outputDir, "${safeFileTitle}_${task.videoId}.$ext")

            if (audioPart != null) {
                task = updateState(task, DownloadState.MERGING, progress = 0.93f)
                muxVideoAndAudio(primaryPart, audioPart, finalFile)
            } else {
                if (finalFile.exists()) finalFile.delete()
                primaryPart.copyTo(finalFile, overwrite = true)
            }

            val publishedUri = publishToMediaStore(finalFile, task)
            tempDir.deleteRecursively()

            val latest = downloadDao.getTask(taskId) ?: return@withContext Result.success()
            if (latest.executionGeneration == generation) {
                downloadDao.upsertTask(
                    latest.copy(
                        state = DownloadState.COMPLETED,
                        progress = 1f,
                        bytesDownloaded = finalFile.length(),
                        totalBytes = finalFile.length().coerceAtLeast(primaryTotal),
                        localFilePath = finalFile.absolutePath,
                        contentUri = publishedUri,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            DiagnosticRecorder.record(DiagnosticEvent.Level.INFO, "Downloads", "Completed ${task.title}")
            Result.success()
        } catch (t: Throwable) {
            val latest = downloadDao.getTask(taskId)
            if (latest != null && latest.executionGeneration == generation && !isStopped) {
                downloadDao.upsertTask(
                    latest.copy(
                        state = DownloadState.FAILED,
                        errorMessage = t.message ?: "Download failed",
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            DiagnosticRecorder.record(DiagnosticEvent.Level.ERROR, "Downloads", "Failed $taskId: ${t.message}")
            Result.failure()
        }
    }

    private suspend fun isCurrentGeneration(taskId: String, generation: Long): Boolean {
        val current = downloadDao.getTask(taskId) ?: return false
        return current.executionGeneration == generation
    }

    private suspend fun updateState(task: DownloadTaskEntity, state: String, progress: Float): DownloadTaskEntity {
        val next = task.copy(state = state, progress = progress, updatedAtMs = System.currentTimeMillis())
        downloadDao.upsertTask(next)
        return next
    }

    private suspend fun downloadWithResume(
        url: String,
        dest: File,
        taskId: String,
        generation: Long,
        baseProgress: Float,
        progressSpan: Float,
        title: String
    ): Long {
        var existingBytes = if (dest.exists()) dest.length() else 0L
        val reqBuilder = Request.Builder().url(url)
            .header("User-Agent", "Mozilla/5.0 (Android 14; Mobile) Chrome/126.0.0.0 Mobile Safari/537.36")
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }
        val response = okHttpClient.newCall(reqBuilder.build()).execute()
        response.use { resp ->
            if (resp.code == 416 && existingBytes > 0L) {
                return existingBytes
            }
            if (!resp.isSuccessful && resp.code != 206) {
                throw IllegalStateException("HTTP ${resp.code} while downloading stream")
            }
            val append = resp.code == 206 && existingBytes > 0L
            if (!append) existingBytes = 0L

            val body = resp.body ?: throw IllegalStateException("Empty download body")
            val contentLen = body.contentLength().coerceAtLeast(0L)
            val totalExpected = existingBytes + contentLen

            val buffer = ByteArray(32 * 1024)
            var downloaded = existingBytes
            var lastNotifyMs = 0L

            body.byteStream().use { input ->
                FileOutputStream(dest, append).use { out ->
                    while (true) {
                        if (isStopped || !isCurrentGeneration(taskId, generation)) {
                            return downloaded
                        }
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        if (now - lastNotifyMs >= 450L) {
                            lastNotifyMs = now
                            val frac = if (totalExpected > 0L) {
                                (downloaded.toFloat() / totalExpected.toFloat()).coerceIn(0f, 1f)
                            } else 0.5f
                            val p = (baseProgress + frac * progressSpan).coerceIn(0f, 0.99f)
                            downloadDao.getTask(taskId)?.let { cur ->
                                if (cur.executionGeneration == generation) {
                                    downloadDao.upsertTask(
                                        cur.copy(
                                            progress = p,
                                            bytesDownloaded = downloaded,
                                            totalBytes = totalExpected,
                                            updatedAtMs = now
                                        )
                                    )
                                }
                            }
                            runCatching {
                                setForegroundAsync(createForegroundInfo(title, (p * 100).toInt()))
                            }
                        }
                    }
                }
            }
            return downloaded
        }
    }

    private fun muxVideoAndAudio(videoFile: File, audioFile: File, outputFile: File) {
        if (outputFile.exists()) outputFile.delete()
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            var videoTrackSrc = -1
            for (i in 0 until videoExtractor.trackCount) {
                val fmt = videoExtractor.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) {
                    videoTrackSrc = i
                    break
                }
            }
            var audioTrackSrc = -1
            for (i in 0 until audioExtractor.trackCount) {
                val fmt = audioExtractor.getTrackFormat(i)
                if (fmt.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                    audioTrackSrc = i
                    break
                }
            }

            if (videoTrackSrc < 0) throw IllegalStateException("No video track to mux")
            videoExtractor.selectTrack(videoTrackSrc)
            val videoOutTrack = muxer.addTrack(videoExtractor.getTrackFormat(videoTrackSrc))

            val audioOutTrack = if (audioTrackSrc >= 0) {
                audioExtractor.selectTrack(audioTrackSrc)
                muxer.addTrack(audioExtractor.getTrackFormat(audioTrackSrc))
            } else -1

            muxer.start()
            val buf = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            while (true) {
                val size = videoExtractor.readSampleData(buf, 0)
                if (size < 0) break
                info.offset = 0
                info.size = size
                info.presentationTimeUs = videoExtractor.sampleTime
                info.flags = muxerFlagsFromSampleFlags(videoExtractor.sampleFlags)
                muxer.writeSampleData(videoOutTrack, buf, info)
                videoExtractor.advance()
            }

            if (audioOutTrack >= 0) {
                while (true) {
                    val size = audioExtractor.readSampleData(buf, 0)
                    if (size < 0) break
                    info.offset = 0
                    info.size = size
                    info.presentationTimeUs = audioExtractor.sampleTime
                    info.flags = muxerFlagsFromSampleFlags(audioExtractor.sampleFlags)
                    muxer.writeSampleData(audioOutTrack, buf, info)
                    audioExtractor.advance()
                }
            }
            muxer.stop()
        } catch (err: Throwable) {
            // If container codecs are WebM/Opus incompatible with MP4 MediaMuxer, fallback cleanly to primary video stream
            DiagnosticRecorder.record(DiagnosticEvent.Level.WARN, "Downloads", "MP4 mux fallback: ${err.message}")
            videoFile.copyTo(outputFile, overwrite = true)
        } finally {
            runCatching { muxer.release() }
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    private fun publishToMediaStore(file: File, task: DownloadTaskEntity): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "file://${file.absolutePath}"
        return runCatching {
            val resolver = applicationContext.contentResolver
            val collection = if (task.isAudioOnly) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, if (task.isAudioOnly) "audio/mp4" else "video/mp4")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    if (task.isAudioOnly) "${Environment.DIRECTORY_MUSIC}/SuiiTube"
                    else "${Environment.DIRECTORY_MOVIES}/SuiiTube"
                )
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values) ?: return@runCatching null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(file).use { input ->
                    input.copyTo(out)
                }
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri.toString()
        }.getOrNull()
    }

    private fun createForegroundInfo(title: String, progressPct: Int): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, DownloadCoordinator.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(if (progressPct > 0) "Downloading ($progressPct%)" else "Preparing download...")
            .setProgress(100, progressPct, progressPct == 0)
            .setOngoing(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                title.hashCode(),
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(title.hashCode(), notification)
        }
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        const val KEY_GENERATION = "generation"
        const val KEY_VIDEO_URL = "video_url"
        const val KEY_AUDIO_URL = "audio_url"
    }
}

/**
 * Converts MediaExtractor sample flags to the distinct MediaCodec flags
 * expected by MediaMuxer.BufferInfo. Encrypted samples cannot be copied
 * through MediaMuxer without their CryptoInfo, so let the caller use its
 * existing safe fallback instead.
 */
private fun muxerFlagsFromSampleFlags(sampleFlags: Int): Int {
    check(sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED == 0) {
        "Encrypted samples cannot be remuxed without decryption"
    }

    var muxerFlags = if (sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
        MediaCodec.BUFFER_FLAG_KEY_FRAME
    } else {
        0
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME != 0
    ) {
        muxerFlags = muxerFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
    }

    return muxerFlags
}
