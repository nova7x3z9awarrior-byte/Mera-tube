package com.example.player

import android.content.Context
import android.media.AudioManager
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import com.example.core.PreferenceStore
import com.example.data.local.DownloadDao
import com.example.data.local.LibraryRepository
import com.example.data.media.AudioOption
import com.example.data.media.CaptionOption
import com.example.data.media.PlaybackTelemetryHelper
import com.example.data.media.QualityOption
import com.example.data.media.ResolvedPlayback
import com.example.data.media.SponsorMark
import com.example.data.media.VideoCardItem
import com.example.data.media.WatchDetail
import com.example.data.media.YouTubeEngine
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder
import com.example.diagnostics.PlaybackFailureReport
import com.example.diagnostics.PlaybackTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

enum class PlayerDisplayMode {
    HIDDEN,
    WATCH_EXPANDED,
    MINI_PLAYER,
    FULLSCREEN_LANDSCAPE,
    SHORTS_EMBEDDED
}

data class PlayerUiState(
    val displayMode: PlayerDisplayMode = PlayerDisplayMode.HIDDEN,
    val currentVideo: VideoCardItem? = null,
    val watchDetail: WatchDetail? = null,
    val resolved: ResolvedPlayback? = null,
    val queue: List<VideoCardItem> = emptyList(),
    val queueIndex: Int = 0,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val videoWidth: Int = 16,
    val videoHeight: Int = 9,
    val playbackSpeed: Float = 1.0f,
    val activeQualityHeight: Int = 1080,
    val availableQualities: List<QualityOption> = emptyList(),
    val availableCaptions: List<CaptionOption> = emptyList(),
    val selectedCaptionId: String? = null,
    val availableAudioTracks: List<AudioOption> = emptyList(),
    val selectedAudioLanguage: String = "",
    val sponsorSegments: List<SponsorMark> = emptyList(),
    val lastSkippedSponsorLabel: String? = null,
    val repeatEnabled: Boolean = false,
    val isPlayingOfflineCopy: Boolean = false,
    val isBackgroundAudioOnly: Boolean = false,
    val isCasting: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class PlaybackEngine(
    private val context: Context,
    private val sourceResolver: MediaSourceResolver,
    private val youtubeEngine: YouTubeEngine,
    private val libraryRepo: LibraryRepository,
    private val downloadDao: DownloadDao,
    private val preferenceStore: PreferenceStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val player: ExoPlayer by lazy { createExoPlayer() }

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var playJob: Job? = null
    private var tickerJob: Job? = null
    private var retryAttempts = 0
    private val skippedSegmentIds = mutableSetOf<String>()

    private fun createExoPlayer(): ExoPlayer {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 50_000, 1_500, 3_000)
            .build()
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setAudioAttributes(attrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(playerListener)
            }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = player.duration.coerceAtLeast(0L)
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                handleTrackEnded()
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                _state.update { it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val current = _state.value.currentVideo ?: return
            DiagnosticRecorder.recordPlaybackFailure(
                PlaybackFailureReport(
                    videoId = current.videoId,
                    client = _state.value.resolved?.clientUsed,
                    reason = error.errorCodeName + ": " + (error.message ?: "unknown"),
                    recovered = retryAttempts < 2
                )
            )
            if (retryAttempts < 2) {
                retryAttempts++
                val resumePos = player.currentPosition.coerceAtLeast(0L)
                val nextHeight = (_state.value.activeQualityHeight).let { if (it > 720) 720 else 480 }
                scope.launch {
                    loadAndPlay(
                        video = current,
                        displayMode = _state.value.displayMode,
                        seekToMs = resumePos,
                        overrideHeight = nextHeight
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isBuffering = false,
                        errorMessage = error.localizedMessage ?: "Playback failed (${error.errorCodeName})"
                    )
                }
            }
        }
    }

    fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            var positionSaveTicks = 0
            while (isActive) {
                val cur = _state.value
                if (cur.displayMode != PlayerDisplayMode.HIDDEN && cur.currentVideo != null) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(cur.resolved?.durationMs ?: 0L)
                    val buf = player.bufferedPosition.coerceAtLeast(0L)
                    _state.update {
                        it.copy(positionMs = pos, durationMs = dur, bufferedMs = buf)
                    }
                    PlaybackTelemetryHelper.update(
                        cur.currentVideo,
                        cur.resolved,
                        buf - pos,
                        player.videoFormat,
                        player.audioFormat
                    )
                    checkSponsorBlockSkip(pos)
                    positionSaveTicks++
                    if (positionSaveTicks >= 10) {
                        positionSaveTicks = 0
                        launch(Dispatchers.IO) {
                            libraryRepo.updateWatchPosition(cur.currentVideo.videoId, pos, dur)
                        }
                    }
                }
                delay(450L)
            }
        }
    }

    private fun checkSponsorBlockSkip(positionMs: Long) {
        val segments = _state.value.sponsorSegments
        if (segments.isEmpty() || !player.isPlaying) return
        val hit = segments.firstOrNull { seg ->
            seg.actionType == "skip" &&
                seg.id !in skippedSegmentIds &&
                positionMs in seg.startMs..(seg.endMs - 500L)
        } ?: return
        skippedSegmentIds += hit.id
        player.seekTo(hit.endMs)
        _state.update {
            it.copy(lastSkippedSponsorLabel = "Skipped ${hit.category.replace('_', ' ')}")
        }
        scope.launch {
            delay(2_800L)
            _state.update { it.copy(lastSkippedSponsorLabel = null) }
        }
    }

    fun playVideo(
        video: VideoCardItem,
        queue: List<VideoCardItem> = listOf(video),
        displayMode: PlayerDisplayMode = PlayerDisplayMode.WATCH_EXPANDED
    ) {
        retryAttempts = 0
        skippedSegmentIds.clear()
        val idx = queue.indexOfFirst { it.videoId == video.videoId }.coerceAtLeast(0)
        _state.update {
            it.copy(
                displayMode = displayMode,
                currentVideo = video,
                queue = queue,
                queueIndex = idx,
                isLoading = true,
                errorMessage = null,
                watchDetail = null,
                resolved = null,
                positionMs = 0L,
                durationMs = 0L
            )
        }
        startTicker()
        playJob?.cancel()
        playJob = scope.launch {
            loadAndPlay(video, displayMode = displayMode)
        }
    }

    fun playShort(shortItem: VideoCardItem, shortsQueue: List<VideoCardItem>) {
        playVideo(shortItem, queue = shortsQueue, displayMode = PlayerDisplayMode.SHORTS_EMBEDDED)
    }

    private suspend fun loadAndPlay(
        video: VideoCardItem,
        displayMode: PlayerDisplayMode,
        seekToMs: Long? = null,
        overrideHeight: Int? = null,
        overrideAudioLang: String? = null,
        overrideCaptionId: String? = null
    ) {
        val settings = preferenceStore.settingsFlow.first()
        val targetHeight = overrideHeight ?: settings.preferredQualityHeight
        val targetAudioLang = overrideAudioLang ?: settings.preferredAudioLanguage
        val savedResume = seekToMs ?: if (displayMode == PlayerDisplayMode.SHORTS_EMBEDDED) 0L else {
            libraryRepo.getSavedResumeMs(video.videoId)
        }

        val completedDownload = downloadDao.getCompletedForVideo(video.videoId)
        val offlineUri = completedDownload?.contentUri
            ?: completedDownload?.localFilePath?.takeIf { File(it).exists() }?.let { "file://$it" }

        if (offlineUri != null && overrideHeight == null) {
            val source = sourceResolver.buildLocalSource(
                videoId = video.videoId,
                title = video.title,
                author = video.author,
                thumbnailUrl = video.thumbnailUrl,
                uriString = offlineUri
            )
            player.setMediaSource(source)
            player.repeatMode = if (displayMode == PlayerDisplayMode.SHORTS_EMBEDDED || _state.value.repeatEnabled) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_OFF
            }
            val speed = if (settings.rememberPlaybackSpeed) settings.preferredPlaybackSpeed else 1.0f
            player.playbackParameters = PlaybackParameters(speed)
            player.prepare()
            if (savedResume > 1_000L) player.seekTo(savedResume)
            player.playWhenReady = true
            libraryRepo.recordWatchStart(video)
            _state.update {
                it.copy(
                    isLoading = false,
                    isPlayingOfflineCopy = true,
                    playbackSpeed = speed,
                    errorMessage = null
                )
            }
            // Fetch watch metadata in background if online
            launchMetadataFetch(video.videoId, video.playlistId)
            return
        }

        val resolvedResult = youtubeEngine.resolvePlayback(
            videoId = video.videoId,
            requestedHeight = targetHeight,
            preferredAudioLanguage = targetAudioLang,
            audioOnly = _state.value.isBackgroundAudioOnly
        )

        val resolved = resolvedResult.getOrElse { err ->
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Unable to extract video streams"
                )
            }
            return
        }

        val chosenCaption = if (overrideCaptionId != null) {
            resolved.captions.firstOrNull { it.id == overrideCaptionId }
        } else null

        val source = runCatching {
            sourceResolver.buildMediaSource(resolved, chosenCaption)
        }.getOrElse { err ->
            _state.update {
                it.copy(isLoading = false, errorMessage = err.message ?: "Failed to build stream source")
            }
            return
        }

        player.setMediaSource(source)
        player.repeatMode = if (displayMode == PlayerDisplayMode.SHORTS_EMBEDDED || _state.value.repeatEnabled) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
        val speed = if (settings.rememberPlaybackSpeed) settings.preferredPlaybackSpeed else _state.value.playbackSpeed
        player.playbackParameters = PlaybackParameters(speed)
        player.prepare()
        if (savedResume > 1_000L && !resolved.isLive) {
            player.seekTo(savedResume)
        }
        player.playWhenReady = true
        libraryRepo.recordWatchStart(video, resolved.durationMs)

        _state.update {
            it.copy(
                isLoading = false,
                resolved = resolved,
                durationMs = resolved.durationMs,
                activeQualityHeight = resolved.appliedQualityHeight,
                availableQualities = resolved.qualities,
                availableCaptions = resolved.captions,
                selectedCaptionId = chosenCaption?.id,
                availableAudioTracks = resolved.audioTracks,
                selectedAudioLanguage = targetAudioLang,
                sponsorSegments = resolved.sponsorSegments,
                playbackSpeed = speed,
                isPlayingOfflineCopy = false,
                errorMessage = null
            )
        }
        launchMetadataFetch(video.videoId, video.playlistId)
    }

    private fun launchMetadataFetch(videoId: String, playlistId: String?) {
        scope.launch {
            youtubeEngine.loadWatchDetail(videoId, playlistId).onSuccess { detail ->
                if (_state.value.currentVideo?.videoId == videoId) {
                    _state.update { st ->
                        st.copy(
                            watchDetail = detail,
                            currentVideo = st.currentVideo?.copy(
                                title = detail.title.ifBlank { st.currentVideo.title },
                                author = detail.author.ifBlank { st.currentVideo.author },
                                channelId = detail.channelId ?: st.currentVideo.channelId,
                                authorAvatarUrl = detail.authorAvatarUrl ?: st.currentVideo.authorAvatarUrl
                            )
                        )
                    }
                }
            }
        }
    }

    fun selectQuality(height: Int) {
        val current = _state.value.currentVideo ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        scope.launch {
            val settings = preferenceStore.settingsFlow.first()
            if (settings.rememberQuality) {
                preferenceStore.update { it.copy(preferredQualityHeight = height) }
            }
            _state.update { it.copy(isLoading = true) }
            loadAndPlay(current, _state.value.displayMode, seekToMs = pos, overrideHeight = height)
        }
    }

    fun selectAudioLanguage(language: String) {
        val current = _state.value.currentVideo ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        scope.launch {
            preferenceStore.update { it.copy(preferredAudioLanguage = language) }
            _state.update { it.copy(isLoading = true) }
            loadAndPlay(current, _state.value.displayMode, seekToMs = pos, overrideAudioLang = language)
        }
    }

    fun selectCaption(captionId: String?) {
        val current = _state.value.currentVideo ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        scope.launch {
            loadAndPlay(current, _state.value.displayMode, seekToMs = pos, overrideCaptionId = captionId)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        player.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
        scope.launch {
            val s = preferenceStore.settingsFlow.first()
            if (s.rememberPlaybackSpeed) {
                preferenceStore.update { it.copy(preferredPlaybackSpeed = clamped) }
            }
        }
    }

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekTo(ms: Long) {
        val dur = _state.value.durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
        player.seekTo(ms.coerceIn(0L, dur))
    }

    fun seekBy(deltaMs: Long) {
        seekTo(player.currentPosition + deltaMs)
    }

    fun playNext() {
        val st = _state.value
        val nextIdx = st.queueIndex + 1
        val next = st.queue.getOrNull(nextIdx)
            ?: st.watchDetail?.related?.firstOrNull()
            ?: return
        val newQueue = if (nextIdx < st.queue.size) st.queue else st.queue + next
        playVideo(next, queue = newQueue, displayMode = st.displayMode)
    }

    fun playPrevious() {
        val st = _state.value
        if (player.currentPosition > 4_000L) {
            player.seekTo(0L)
            return
        }
        val prev = st.queue.getOrNull(st.queueIndex - 1) ?: return
        playVideo(prev, queue = st.queue, displayMode = st.displayMode)
    }

    private fun handleTrackEnded() {
        scope.launch {
            val s = preferenceStore.settingsFlow.first()
            val mode = _state.value.displayMode
            if (s.autoplayEnabled && mode != PlayerDisplayMode.SHORTS_EMBEDDED && !_state.value.repeatEnabled) {
                playNext()
            }
        }
    }

    fun setDisplayMode(mode: PlayerDisplayMode) {
        _state.update { it.copy(displayMode = mode) }
        if (mode == PlayerDisplayMode.HIDDEN) {
            player.stop()
            player.clearMediaItems()
        }
    }

    fun minimizeToMiniPlayer() {
        _state.update { it.copy(displayMode = PlayerDisplayMode.MINI_PLAYER) }
    }

    fun expandFromMiniPlayer() {
        _state.update { it.copy(displayMode = PlayerDisplayMode.WATCH_EXPANDED) }
    }

    fun enterFullscreen() {
        _state.update { it.copy(displayMode = PlayerDisplayMode.FULLSCREEN_LANDSCAPE) }
    }

    fun exitFullscreen() {
        _state.update { it.copy(displayMode = PlayerDisplayMode.WATCH_EXPANDED) }
    }

    fun toggleRepeat() {
        val next = !_state.value.repeatEnabled
        player.repeatMode = if (next) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _state.update { it.copy(repeatEnabled = next) }
    }

    fun pauseForAppBackgroundIfNeeded() {
        scope.launch {
            val s = preferenceStore.settingsFlow.first()
            if (!s.backgroundPlaybackEnabled && _state.value.displayMode != PlayerDisplayMode.HIDDEN) {
                player.pause()
            }
        }
    }

    fun adjustDeviceVolume(deltaFraction: Float) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val step = (deltaFraction * max).toInt().let { if (it == 0) (if (deltaFraction > 0) 1 else -1) else it }
        val next = (cur + step).coerceIn(0, max)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
    }

    fun release() {
        tickerJob?.cancel()
        playJob?.cancel()
        player.removeListener(playerListener)
        player.release()
    }
}
