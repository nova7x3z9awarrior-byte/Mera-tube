package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import com.example.data.media.CaptionOption
import com.example.data.media.ResolvedPlayback
import okhttp3.OkHttpClient

@OptIn(UnstableApi::class)
class MediaSourceResolver(
    context: Context,
    okHttpClient: OkHttpClient
) {
    private val httpFactory = OkHttpDataSource.Factory(okHttpClient)
        .setUserAgent("Mozilla/5.0 (Android 14; Mobile) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36")

    private val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

    fun buildMediaSource(
        resolved: ResolvedPlayback,
        selectedCaption: CaptionOption? = null
    ): MediaSource {
        val metadata = MediaMetadata.Builder()
            .setTitle(resolved.title)
            .setArtist(resolved.author)
            .setArtworkUri(Uri.parse(resolved.thumbnailUrl))
            .build()

        val subtitleConfigs = if (selectedCaption != null) {
            listOf(
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(selectedCaption.url))
                    .setMimeType(guessSubtitleMime(selectedCaption.url))
                    .setLanguage(selectedCaption.language)
                    .setLabel(selectedCaption.name)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
            )
        } else {
            emptyList()
        }

        val primarySource: MediaSource = when {
            !resolved.selectedVideoUrl.isNullOrBlank() && !resolved.selectedAudioUrl.isNullOrBlank() -> {
                val videoItem = MediaItem.Builder()
                    .setMediaId(resolved.videoId)
                    .setUri(resolved.selectedVideoUrl)
                    .setMediaMetadata(metadata)
                    .build()
                val audioItem = MediaItem.Builder()
                    .setMediaId("${resolved.videoId}_audio")
                    .setUri(resolved.selectedAudioUrl)
                    .build()
                val vSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(videoItem)
                val aSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(audioItem)
                MergingMediaSource(true, true, vSource, aSource)
            }
            !resolved.selectedVideoUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setMediaId(resolved.videoId)
                    .setUri(resolved.selectedVideoUrl)
                    .setMediaMetadata(metadata)
                    .build()
                buildUrlSource(resolved.selectedVideoUrl, item)
            }
            !resolved.selectedAudioUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setMediaId(resolved.videoId)
                    .setUri(resolved.selectedAudioUrl)
                    .setMediaMetadata(metadata)
                    .build()
                ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }
            !resolved.hlsUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setMediaId(resolved.videoId)
                    .setUri(resolved.hlsUrl)
                    .setMimeType(MimeTypes.APPLICATION_M3U8)
                    .setMediaMetadata(metadata)
                    .build()
                HlsMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }
            !resolved.dashUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setMediaId(resolved.videoId)
                    .setUri(resolved.dashUrl)
                    .setMimeType(MimeTypes.APPLICATION_MPD)
                    .setMediaMetadata(metadata)
                    .build()
                DashMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }
            else -> throw IllegalStateException("No playable stream URL available for ${resolved.videoId}")
        }

        if (subtitleConfigs.isEmpty()) return primarySource

        val subSources = subtitleConfigs.map { cfg ->
            SingleSampleMediaSource.Factory(dataSourceFactory).createMediaSource(cfg, C.TIME_UNSET)
        }
        return MergingMediaSource(primarySource, *subSources.toTypedArray())
    }

    fun buildLocalSource(
        videoId: String,
        title: String,
        author: String,
        thumbnailUrl: String,
        uriString: String
    ): MediaSource {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(author)
            .setArtworkUri(Uri.parse(thumbnailUrl))
            .build()
        val item = MediaItem.Builder()
            .setMediaId(videoId)
            .setUri(Uri.parse(uriString))
            .setMediaMetadata(metadata)
            .build()
        return ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
    }

    private fun buildUrlSource(url: String, item: MediaItem): MediaSource {
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") || lower.contains("mime=application%2fx-mpegurl") ->
                HlsMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            lower.contains(".mpd") || lower.contains("mime=application%2fdash") ->
                DashMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            else -> ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
        }
    }

    private fun guessSubtitleMime(url: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains("fmt=vtt") || lower.contains(".vtt") -> MimeTypes.TEXT_VTT
            lower.contains("fmt=srv") || lower.contains(".ttml") -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.TEXT_VTT
        }
    }
}
