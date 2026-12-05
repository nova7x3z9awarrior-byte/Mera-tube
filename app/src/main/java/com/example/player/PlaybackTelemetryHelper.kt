package com.example.data.media

import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import com.example.diagnostics.DiagnosticRecorder
import com.example.diagnostics.PlaybackTelemetry

@UnstableApi
object PlaybackTelemetryHelper {
    fun update(
        video: VideoCardItem,
        resolved: ResolvedPlayback?,
        bufferedMs: Long,
        videoFormat: Format?,
        audioFormat: Format?
    ) {
        DiagnosticRecorder.updateTelemetry(
            PlaybackTelemetry(
                videoId = video.videoId,
                title = video.title,
                activeClient = resolved?.clientUsed ?: if (videoFormat != null) "LOCAL" else "",
                streamType = when {
                    resolved == null -> "Offline"
                    !resolved.selectedVideoUrl.isNullOrBlank() && !resolved.selectedAudioUrl.isNullOrBlank() -> "Merged Adaptive"
                    !resolved.hlsUrl.isNullOrBlank() -> "HLS"
                    !resolved.dashUrl.isNullOrBlank() -> "DASH"
                    else -> "Progressive"
                },
                videoResolution = videoFormat?.let { "${it.width}x${it.height}@${it.frameRate.toInt()}" } ?: "",
                audioCodec = audioFormat?.codecs ?: audioFormat?.sampleMimeType ?: "",
                videoCodec = videoFormat?.codecs ?: videoFormat?.sampleMimeType ?: "",
                bufferedMs = bufferedMs.coerceAtLeast(0L),
                bandwidthBps = videoFormat?.bitrate?.toLong() ?: 0L
            )
        )
    }
}
