package com.example.data.media

import android.content.Context
import com.example.account.MediaSessionManager
import com.example.core.AppSettings
import com.example.core.ContentSnapshots
import com.example.core.PreferenceStore
import com.example.core.YoutubeThumbnail
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder
import com.liskovsoft.youtubeapi.videoinfo.V2.BrowsePage
import com.liskovsoft.youtubeapi.videoinfo.V2.HomeSection
import com.liskovsoft.youtubeapi.videoinfo.V2.HttpClient
import com.liskovsoft.youtubeapi.videoinfo.V2.JvmPlayerScripts
import com.liskovsoft.youtubeapi.videoinfo.V2.LibrarySection
import com.liskovsoft.youtubeapi.videoinfo.V2.MediaItem
import com.liskovsoft.youtubeapi.videoinfo.V2.PlaybackPreference
import com.liskovsoft.youtubeapi.videoinfo.V2.PlayerAnswer
import com.liskovsoft.youtubeapi.videoinfo.V2.PlayerClientQueues
import com.liskovsoft.youtubeapi.videoinfo.V2.PlayerFormat
import com.liskovsoft.youtubeapi.videoinfo.V2.PlayerScript
import com.liskovsoft.youtubeapi.videoinfo.V2.PlaylistChange
import com.liskovsoft.youtubeapi.videoinfo.V2.VideoVote
import com.liskovsoft.youtubeapi.videoinfo.V2.clearWatchHistory
import com.liskovsoft.youtubeapi.videoinfo.V2.createPlaylist
import com.liskovsoft.youtubeapi.videoinfo.V2.createVideoComment
import com.liskovsoft.youtubeapi.videoinfo.V2.deletePlaylist
import com.liskovsoft.youtubeapi.videoinfo.V2.editPlaylist
import com.liskovsoft.youtubeapi.videoinfo.V2.hideNotice
import com.liskovsoft.youtubeapi.videoinfo.V2.loadBrowse
import com.liskovsoft.youtubeapi.videoinfo.V2.loadChannel
import com.liskovsoft.youtubeapi.videoinfo.V2.loadChannelPosts
import com.liskovsoft.youtubeapi.videoinfo.V2.loadComments
import com.liskovsoft.youtubeapi.videoinfo.V2.loadDeArrow
import com.liskovsoft.youtubeapi.videoinfo.V2.loadDislikes
import com.liskovsoft.youtubeapi.videoinfo.V2.loadHome
import com.liskovsoft.youtubeapi.videoinfo.V2.loadLibrary
import com.liskovsoft.youtubeapi.videoinfo.V2.loadNotices
import com.liskovsoft.youtubeapi.videoinfo.V2.loadPlayer
import com.liskovsoft.youtubeapi.videoinfo.V2.loadPlaylist
import com.liskovsoft.youtubeapi.videoinfo.V2.loadSearch
import com.liskovsoft.youtubeapi.videoinfo.V2.loadSearchSuggestions
import com.liskovsoft.youtubeapi.videoinfo.V2.loadSponsorSegments
import com.liskovsoft.youtubeapi.videoinfo.V2.loadSubscribedChannels
import com.liskovsoft.youtubeapi.videoinfo.V2.loadSubscriptionsBrowse
import com.liskovsoft.youtubeapi.videoinfo.V2.loadWatch
import com.liskovsoft.youtubeapi.videoinfo.V2.playerScriptUrl
import com.liskovsoft.youtubeapi.videoinfo.V2.removeWatchHistory
import com.liskovsoft.youtubeapi.videoinfo.V2.resolveChannelId
import com.liskovsoft.youtubeapi.videoinfo.V2.selectPlayback
import com.liskovsoft.youtubeapi.videoinfo.V2.subscribeChannel
import com.liskovsoft.youtubeapi.videoinfo.V2.voteVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

class YouTubeEngine(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val sessionManager: MediaSessionManager,
    private val preferenceStore: PreferenceStore,
    private val snapshots: ContentSnapshots,
    private val challengeSolver: ChallengeSolver
) {
    val http: HttpClient = OkHttpMediaClient(okHttpClient)
    private val clientQueues = PlayerClientQueues()
    private val scriptProvider = JvmPlayerScripts(http = http)
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedScript: PlayerScript? = null

    suspend fun loadFeed(
        section: HomeSection,
        nextKey: String? = null,
        forceRefresh: Boolean = false
    ): Result<FeedPage> = withContext(Dispatchers.IO) {
        val session = sessionManager.session.value
        val cacheKey = "feed_${section.name}"
        if (nextKey == null && !forceRefresh && !session.privateBrowsing) {
            snapshots.load(session.accountScope, cacheKey)?.let { raw ->
                runCatching { json.decodeFromString<List<VideoCardItem>>(raw) }.getOrNull()?.let { items ->
                    if (items.isNotEmpty()) {
                        return@withContext Result.success(FeedPage(items = items))
                    }
                }
            }
        }

        val ctx = sessionManager.currentRequestContext()
        val settings = preferenceStore.settingsFlow.first()

        val res = loadHome(section, ctx, nextKey, http)
        val page = res.value
        if (page == null) {
            val msg = res.error?.detail ?: "Failed to load ${section.name.lowercase()} feed"
            DiagnosticRecorder.record(DiagnosticEvent.Level.ERROR, "Feed", msg)
            return@withContext Result.failure(IllegalStateException(msg))
        }

        val mapped = mapBrowsePage(page, hideShorts = settings.hideShorts && section != HomeSection.SHORTS)
        val enriched = applyDeArrowIfEnabled(mapped.items, settings)
        val finalPage = mapped.copy(items = enriched)

        if (nextKey == null && !session.privateBrowsing && finalPage.items.isNotEmpty()) {
            snapshots.save(session.accountScope, cacheKey, json.encodeToString(finalPage.items))
        }
        Result.success(finalPage)
    }

    suspend fun loadSubscriptionsFeed(nextKey: String? = null): Result<FeedPage> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        val settings = preferenceStore.settingsFlow.first()
        if (!ctx.signedIn) {
            val channelsRes = loadSubscribedChannels(ctx, http)
            val channels = channelsRes.value.orEmpty().map { mapChannelSummary(it, subscribed = true) }
            val browseRes = loadLibrary(LibrarySection.SUBSCRIPTIONS, ctx, nextKey, http)
            val page = browseRes.value
            val items = if (page != null) {
                mapBrowsePage(page, settings.hideShorts).items
            } else {
                emptyList()
            }
            return@withContext Result.success(FeedPage(items = items, nextKey = page?.nextKey, channels = channels))
        }

        val subsRes = loadSubscriptionsBrowse(ctx, http)
        val subsBrowse = subsRes.value
        if (subsBrowse == null) {
            val msg = subsRes.error?.detail ?: "Unable to load subscriptions"
            return@withContext Result.failure(IllegalStateException(msg))
        }
        val channels = subsBrowse.channels.map { mapChannelSummary(it, subscribed = true) }
        val feedPage = subsBrowse.feed.value
        val items = if (feedPage != null) {
            applyDeArrowIfEnabled(mapBrowsePage(feedPage, settings.hideShorts).items, settings)
        } else {
            emptyList()
        }
        Result.success(
            FeedPage(
                items = items,
                nextKey = feedPage?.nextKey,
                channels = channels
            )
        )
    }

    suspend fun search(query: String, params: String? = null, nextKey: String? = null): Result<FeedPage> =
        withContext(Dispatchers.IO) {
            val ctx = sessionManager.currentRequestContext()
            val settings = preferenceStore.settingsFlow.first()
            val res = loadSearch(query, ctx, params, nextKey, http)
            val page = res.value
            if (page == null) {
                val msg = res.error?.detail ?: "Search failed"
                return@withContext Result.failure(IllegalStateException(msg))
            }
            val items = mutableListOf<VideoCardItem>()
            page.items.forEach { item ->
                val mapped = mapMediaItem(item)
                if (!(settings.hideShorts && mapped.isShort)) items += mapped
            }
            val groups = page.groups.map { g ->
                FeedGroup(
                    title = g.title.orEmpty(),
                    items = g.items.map { mapMediaItem(it) }.filter { !(settings.hideShorts && it.isShort) },
                    nextKey = g.nextKey
                )
            }
            val enriched = applyDeArrowIfEnabled(items, settings)
            Result.success(FeedPage(items = enriched, groups = groups, nextKey = page.nextKey))
        }

    suspend fun searchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val ctx = sessionManager.currentRequestContext()
        loadSearchSuggestions(query, ctx, http).value.orEmpty()
    }

    suspend fun loadWatchDetail(videoId: String, playlistId: String? = null): Result<WatchDetail> =
        withContext(Dispatchers.IO) {
            val ctx = sessionManager.currentRequestContext()
            val settings = preferenceStore.settingsFlow.first()
            coroutineScope {
                val watchDeferred = async {
                    loadWatch(videoId = videoId, context = ctx, playlistId = playlistId, http = http)
                }
                val dislikesDeferred = async {
                    runCatching { loadDislikes(videoId = videoId, http = http).value?.dislikes }.getOrNull()
                }
                val deArrowDeferred = async {
                    if (settings.deArrowEnabled) {
                        runCatching { loadDeArrow(videoId = videoId, http = http).value }.getOrNull()
                    } else null
                }

                val watchRes = watchDeferred.await()
                val page = watchRes.value
                if (page == null) {
                    val msg = watchRes.error?.detail ?: "Could not load video metadata"
                    DiagnosticRecorder.record(DiagnosticEvent.Level.ERROR, "Watch", msg)
                    return@coroutineScope Result.failure(IllegalStateException(msg))
                }

                val da = deArrowDeferred.await()
                val customTitle = if (settings.deArrowTitles) {
                    da?.titles?.firstOrNull { !it.original }?.title
                } else null
                val thumb = YoutubeThumbnail.hqDefault(videoId)

                val detail = WatchDetail(
                    videoId = page.videoId ?: videoId,
                    title = customTitle ?: page.title.orEmpty(),
                    author = page.author.orEmpty(),
                    channelId = page.channelId,
                    authorAvatarUrl = page.authorThumbnail,
                    description = page.description.orEmpty(),
                    thumbnailUrl = thumb,
                    viewCountText = page.viewCount,
                    publishedText = page.published,
                    likeCountText = page.likeCount,
                    dislikeCount = dislikesDeferred.await(),
                    commentCountText = page.commentCount,
                    commentsKey = page.commentsKey,
                    commentCreateKey = page.commentCreateKey,
                    chatKey = page.chatKey,
                    subscribed = page.subscribed == true,
                    rating = page.rating,
                    resumeSeconds = page.resumeSeconds,
                    chapters = page.chapters.map {
                        ChapterMark(title = it.title.orEmpty(), startMs = it.startMs, thumbnailUrl = it.thumbnail)
                    },
                    related = page.related.map { mapMediaItem(it) }.filter { !(settings.hideShorts && it.isShort) },
                    nextKey = page.nextKey,
                    commentsTurnedOff = page.commentsTurnedOff
                )
                Result.success(detail)
            }
        }

    suspend fun resolvePlayback(
        videoId: String,
        requestedHeight: Int,
        preferredAudioLanguage: String,
        audioOnly: Boolean = false
    ): Result<ResolvedPlayback> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        val settings = preferenceStore.settingsFlow.first()
        val script = ensurePlayerScript(ctx)
        val pref = PlaybackPreference(
            maxHeight = requestedHeight.coerceAtLeast(144),
            audioLanguage = preferredAudioLanguage.ifBlank { null },
            audioOnly = audioOnly
        )

        val playerRes = loadPlayer(
            videoId = videoId,
            context = ctx,
            http = http,
            script = script,
            solver = challengeSolver,
            queues = clientQueues,
            preference = pref
        )
        val load = playerRes.value
        val answer = load?.answer
        if (load == null || answer == null) {
            val msg = playerRes.error?.detail ?: "Failed to extract playable streams for $videoId"
            DiagnosticRecorder.record(DiagnosticEvent.Level.ERROR, "Extractor", msg)
            return@withContext Result.failure(IllegalStateException(msg))
        }

        val playback = selectPlayback(answer, pref)
        val sponsorMarks = if (settings.sponsorBlockEnabled) {
            runCatching {
                loadSponsorSegments(
                    videoId = videoId,
                    categories = settings.sponsorBlockCategories,
                    http = http
                ).value.orEmpty().map {
                    SponsorMark(
                        id = it.id.orEmpty(),
                        startMs = (it.startSeconds * 1000.0).toLong(),
                        endMs = (it.endSeconds * 1000.0).toLong(),
                        category = it.category.orEmpty(),
                        actionType = it.actionType.orEmpty()
                    )
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val candidates = buildStreamCandidates(answer)
        val qualities = buildQualities(answer)
        val captions = answer.captions.map {
            CaptionOption(
                id = it.id ?: it.language.orEmpty(),
                language = it.language.orEmpty(),
                name = it.name.orEmpty(),
                url = it.url.orEmpty(),
                isAutomatic = it.automatic
            )
        }
        val audios = buildAudioOptions(answer)
        val bestHeight = qualities.firstOrNull { it.height <= requestedHeight }?.height
            ?: qualities.lastOrNull()?.height
            ?: requestedHeight
        val clientLabel = load.client?.name ?: "DEFAULT"

        val resolved = ResolvedPlayback(
            videoId = videoId,
            title = answer.details?.title.orEmpty(),
            author = answer.details?.author.orEmpty(),
            channelId = answer.details?.channelId,
            description = answer.details?.description.orEmpty(),
            thumbnailUrl = answer.details?.thumbnail ?: YoutubeThumbnail.hqDefault(videoId),
            durationMs = (answer.details?.durationSeconds ?: 0L) * 1000L,
            isLive = answer.live || (answer.details?.live == true),
            clientUsed = clientLabel,
            hlsUrl = playback.hlsUrl ?: answer.hlsUrl,
            dashUrl = playback.dashUrl ?: answer.dashUrl,
            selectedVideoUrl = playback.videoUrl,
            selectedAudioUrl = playback.audioUrl,
            streamCandidates = candidates,
            qualities = qualities,
            captions = captions,
            audioTracks = audios,
            sponsorSegments = sponsorMarks,
            appliedQualityHeight = bestHeight,
            isFallbackQuality = bestHeight != requestedHeight && qualities.isNotEmpty()
        )

        if (resolved.hlsUrl == null && resolved.dashUrl == null && resolved.selectedVideoUrl == null && resolved.selectedAudioUrl == null) {
            val reason = answer.reason ?: answer.status ?: "No usable stream URLs returned by $clientLabel"
            return@withContext Result.failure(IllegalStateException(reason))
        }

        DiagnosticRecorder.record(
            DiagnosticEvent.Level.INFO,
            "Extractor",
            "Resolved $videoId via $clientLabel (${qualities.size} qualities, ${candidates.size} streams)"
        )
        Result.success(resolved)
    }

    suspend fun getDownloadChoices(videoId: String): Result<List<DownloadFormatChoice>> =
        withContext(Dispatchers.IO) {
            val resolved = resolvePlayback(
                videoId = videoId,
                requestedHeight = 2160,
                preferredAudioLanguage = ""
            ).getOrElse { return@withContext Result.failure(it) }

            val audioStream = resolved.streamCandidates
                .filter { it.isAudioOnly }
                .sortedByDescending { it.bitrate ?: 0 }
                .firstOrNull()

            val videoStreams = resolved.streamCandidates
                .filter { !it.isAudioOnly && (it.height ?: 0) >= 144 }
                .distinctBy { it.height }
                .sortedByDescending { it.height ?: 0 }

            val choices = mutableListOf<DownloadFormatChoice>()
            videoStreams.forEach { vs ->
                val h = vs.height ?: 360
                val label = when {
                    h >= 2160 -> "4K (2160p)"
                    h >= 1440 -> "2K (1440p)"
                    h >= 1080 -> "Full HD (1080p)"
                    h >= 720 -> "High (720p)"
                    h >= 480 -> "Standard (480p)"
                    h >= 360 -> "Medium (360p)"
                    else -> "Low (${h}p)"
                }
                val totalBytes = (vs.contentLength ?: 0L) + (if (vs.isMuxed) 0L else (audioStream?.contentLength ?: 0L))
                val sizeStr = if (totalBytes > 0L) formatBytes(totalBytes) else null
                choices += DownloadFormatChoice(
                    label = label,
                    height = h,
                    isAudioOnly = false,
                    videoUrl = vs.url,
                    audioUrl = if (vs.isMuxed) null else audioStream?.url,
                    mimeType = vs.mimeType,
                    estimatedSizeText = sizeStr
                )
            }
            if (audioStream != null) {
                choices += DownloadFormatChoice(
                    label = "Audio only (M4A)",
                    height = 0,
                    isAudioOnly = true,
                    videoUrl = audioStream.url,
                    audioUrl = null,
                    mimeType = audioStream.mimeType,
                    estimatedSizeText = audioStream.contentLength?.let { formatBytes(it) }
                )
            }
            if (choices.isEmpty() && resolved.hlsUrl != null) {
                choices += DownloadFormatChoice(
                    label = "Standard stream",
                    height = 720,
                    isAudioOnly = false,
                    videoUrl = resolved.hlsUrl,
                    audioUrl = null,
                    mimeType = "application/x-mpegURL",
                    estimatedSizeText = null
                )
            }
            Result.success(choices)
        }

    suspend fun loadChannelDetail(
        channelIdOrHandle: String,
        params: String? = null
    ): Result<ChannelDetail> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        val settings = preferenceStore.settingsFlow.first()
        val resolvedId = if (channelIdOrHandle.startsWith("@") || channelIdOrHandle.startsWith("http")) {
            resolveChannelId(channelIdOrHandle, ctx, http).value ?: channelIdOrHandle
        } else {
            channelIdOrHandle
        }

        val res = loadChannel(resolvedId, ctx, params, null, null, http)
        val ch = res.value
        if (ch == null) {
            return@withContext Result.failure(IllegalStateException(res.error?.detail ?: "Failed to load channel"))
        }
        val browse = ch.page
        val tabs = browse?.tabs.orEmpty().map {
            ChannelTabPage(title = it.title.orEmpty(), browseId = it.browseId, params = it.params, selected = it.selected)
        }
        val feed = if (browse != null) mapBrowsePage(browse, hideShorts = false) else FeedPage(emptyList())
        val enriched = feed.copy(items = applyDeArrowIfEnabled(feed.items, settings))
        Result.success(
            ChannelDetail(
                channelId = ch.id ?: resolvedId,
                title = ch.title.orEmpty(),
                handle = ch.handle,
                description = ch.description.orEmpty(),
                avatarUrl = ch.thumbnail.orEmpty(),
                bannerUrl = ch.banner,
                subscriberCount = ch.subscriberCount,
                videoCount = ch.videoCount,
                subscribed = ch.subscribed == true,
                tabs = tabs,
                initialFeed = enriched
            )
        )
    }

    suspend fun loadChannelTabFeed(channelId: String, browseId: String?, params: String?): Result<FeedPage> =
        withContext(Dispatchers.IO) {
            val ctx = sessionManager.currentRequestContext()
            val targetId = browseId?.takeIf { it.isNotBlank() } ?: channelId
            val res = if (targetId == channelId && params != null) {
                loadChannel(channelId, ctx, params, null, null, http).let { r ->
                    com.liskovsoft.youtubeapi.videoinfo.V2.ReadResult(r.value?.page, r.error)
                }
            } else {
                loadBrowse(targetId, ctx, params, null, http)
            }
            val page = res.value
                ?: return@withContext Result.failure(IllegalStateException(res.error?.detail ?: "Tab load failed"))
            Result.success(mapBrowsePage(page, hideShorts = false))
        }

    suspend fun loadChannelPostsFeed(channelId: String): Result<List<PostEntry>> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        val res = loadChannelPosts(channelId, ctx, null, null, http)
        val page = res.value
            ?: return@withContext Result.failure(IllegalStateException(res.error?.detail ?: "Posts unavailable"))
        Result.success(page.posts.map { p ->
            PostEntry(
                postId = p.postId.orEmpty(),
                authorId = p.authorId,
                author = p.author.orEmpty(),
                authorAvatar = p.authorAvatar,
                published = p.published,
                text = p.text.orEmpty(),
                images = p.images,
                likes = p.likes,
                replies = p.replies,
                isLiked = p.voteStatus.equals("LIKE", ignoreCase = true),
                pollChoices = p.poll?.choices?.map { c ->
                    PostPollChoiceItem(
                        text = c.text.orEmpty(),
                        selected = c.selected,
                        percentage = c.percentage
                    )
                }.orEmpty()
            )
        })
    }

    suspend fun loadVideoComments(videoId: String, nextKey: String? = null): Result<CommentListPage> =
        withContext(Dispatchers.IO) {
            val ctx = sessionManager.currentRequestContext()
            val res = loadComments(videoId = videoId, context = ctx, continuation = nextKey, http = http)
            val page = res.value
                ?: return@withContext Result.failure(IllegalStateException(res.error?.detail ?: "Comments unavailable"))
            Result.success(
                CommentListPage(
                    comments = page.comments.map {
                        CommentItem(
                            id = it.id.orEmpty(),
                            author = it.author.orEmpty(),
                            authorPhoto = it.authorPhoto,
                            authorId = it.authorId,
                            text = it.text.orEmpty(),
                            published = it.published,
                            likeCount = it.likeCount,
                            liked = it.liked,
                            disliked = it.disliked,
                            replyCount = it.replyCount,
                            replyKey = it.replyKey,
                            replyCreateKey = it.replyCreateKey,
                            likeKey = it.likeKey,
                            unlikeKey = it.unlikeKey,
                            deleteKey = it.deleteKey
                        )
                    },
                    nextKey = page.nextKey,
                    total = page.total,
                    createKey = page.createKey,
                    turnedOff = page.turnedOff
                )
            )
        }

    suspend fun postVideoComment(createKey: String, videoId: String, text: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val ctx = sessionManager.currentRequestContext()
            if (!ctx.signedIn) return@withContext Result.failure(IllegalStateException("Sign in to comment"))
            val res = createVideoComment(createKey, text, videoId, ctx, http)
            if (res.ok) Result.success(Unit)
            else Result.failure(IllegalStateException(res.error?.detail ?: "Failed to post comment"))
        }

    suspend fun voteRemoteVideo(videoId: String, vote: VideoVote): Result<Unit> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        if (!ctx.signedIn) return@withContext Result.success(Unit)
        val res = voteVideo(videoId, vote, ctx, http)
        if (res.ok) Result.success(Unit)
        else Result.failure(IllegalStateException(res.error?.detail ?: "Vote sync failed"))
    }

    suspend fun toggleRemoteSubscribe(channelId: String, subscribe: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            val ctx = sessionManager.currentRequestContext()
            if (!ctx.signedIn) return@withContext Result.success(Unit)
            val res = subscribeChannel(channelId, subscribe, ctx, null, http)
            if (res.ok) Result.success(Unit)
            else Result.failure(IllegalStateException(res.error?.detail ?: "Subscription sync failed"))
        }

    suspend fun loadRemotePlaylist(playlistId: String, nextKey: String? = null): Result<PlaylistDetailModel> =
        withContext(Dispatchers.IO) {
            val ctx = sessionManager.currentRequestContext()
            val res = loadPlaylist(playlistId, ctx, nextKey, http)
            val pl = res.value
                ?: return@withContext Result.failure(IllegalStateException(res.error?.detail ?: "Playlist unavailable"))
            Result.success(
                PlaylistDetailModel(
                    playlistId = playlistId,
                    title = pl.title.orEmpty(),
                    owner = pl.owner,
                    items = pl.videos.map { v ->
                        val vid = v.videoId.orEmpty()
                        VideoCardItem(
                            videoId = vid,
                            title = v.title.orEmpty(),
                            author = v.author.orEmpty(),
                            thumbnailUrl = v.thumbnail ?: YoutubeThumbnail.hqDefault(vid),
                            durationText = v.length,
                            playlistId = playlistId,
                            setVideoId = v.setVideoId
                        )
                    },
                    nextKey = pl.nextKey,
                    isLocal = false
                )
            )
        }

    suspend fun loadRemotePlaylists(): Result<List<VideoCardItem>> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        if (!ctx.signedIn) return@withContext Result.success(emptyList())
        val res = loadLibrary(LibrarySection.PLAYLISTS, ctx, null, http)
        val page = res.value
            ?: return@withContext Result.failure(IllegalStateException(res.error?.detail ?: "Playlists unavailable"))
        Result.success(mapBrowsePage(page, hideShorts = false).items)
    }

    suspend fun loadNotifications(): Result<List<NoticeItem>> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        if (!ctx.signedIn) return@withContext Result.success(emptyList())
        val res = loadNotices(ctx, null, http)
        val page = res.value
            ?: return@withContext Result.failure(IllegalStateException(res.error?.detail ?: "Notifications unavailable"))
        Result.success(page.notices.map { n ->
            NoticeItem(
                videoId = n.videoId,
                title = n.title.orEmpty(),
                message = n.message.orEmpty(),
                author = n.author.orEmpty(),
                published = n.published,
                thumbnailUrl = n.thumbnail,
                hideKey = n.hideKey
            )
        })
    }

    suspend fun dismissNotification(hideKey: String): Result<Unit> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        val res = hideNotice(hideKey, ctx, http)
        if (res.ok) Result.success(Unit)
        else Result.failure(IllegalStateException(res.error?.detail ?: "Dismiss failed"))
    }

    suspend fun clearRemoteHistory(): Result<Unit> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        if (!ctx.signedIn) return@withContext Result.success(Unit)
        val res = clearWatchHistory(ctx, http)
        if (res.ok) Result.success(Unit) else Result.failure(IllegalStateException(res.error?.detail ?: "Failed"))
    }

    suspend fun removeRemoteHistoryItem(feedbackToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        if (!ctx.signedIn) return@withContext Result.success(Unit)
        val res = removeWatchHistory(feedbackToken, ctx, http)
        if (res.ok) Result.success(Unit) else Result.failure(IllegalStateException(res.error?.detail ?: "Failed"))
    }

    suspend fun createRemotePlaylist(title: String, firstVideoId: String? = null): Result<String?> =
        withContext(Dispatchers.IO) {
            val ctx = sessionManager.currentRequestContext()
            if (!ctx.signedIn) return@withContext Result.success(null)
            val res = createPlaylist(title, firstVideoId, ctx, null, http)
            if (res.ok) Result.success(res.value?.toString())
            else Result.failure(IllegalStateException(res.error?.detail ?: "Create playlist failed"))
        }

    suspend fun addToRemotePlaylist(playlistId: String, videoId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val ctx = sessionManager.currentRequestContext()
            if (!ctx.signedIn) return@withContext Result.success(Unit)
            val res = editPlaylist(playlistId, listOf(PlaylistChange.Add(videoId)), ctx, http)
            if (res.ok) Result.success(Unit)
            else Result.failure(IllegalStateException(res.error?.detail ?: "Edit playlist failed"))
        }

    suspend fun deleteRemotePlaylist(playlistId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val ctx = sessionManager.currentRequestContext()
        if (!ctx.signedIn) return@withContext Result.success(Unit)
        val res = deletePlaylist(playlistId, ctx, http)
        if (res.ok) Result.success(Unit)
        else Result.failure(IllegalStateException(res.error?.detail ?: "Delete playlist failed"))
    }

    private fun ensurePlayerScript(ctx: com.liskovsoft.youtubeapi.videoinfo.V2.RequestContext): PlayerScript? {
        cachedScript?.let { return it }
        return runCatching {
            val reply = http.execute(
                com.liskovsoft.youtubeapi.videoinfo.V2.HttpRequest(
                    method = "GET",
                    url = "https://www.youtube.com/embed/dQw4w9WgXcQ",
                    headers = mapOf("User-Agent" to "Mozilla/5.0")
                )
            )
            val scriptPath = playerScriptUrl(reply.body) ?: return@runCatching null
            val fullUrl = if (scriptPath.startsWith("http")) scriptPath else "https://www.youtube.com$scriptPath"
            val loaded = scriptProvider.script(fullUrl, ctx, false).value
            if (loaded != null) cachedScript = loaded
            loaded
        }.getOrNull()
    }

    private suspend fun applyDeArrowIfEnabled(
        items: List<VideoCardItem>,
        settings: AppSettings
    ): List<VideoCardItem> {
        if (!settings.deArrowEnabled || !settings.deArrowTitles || items.isEmpty()) return items
        return coroutineScope {
            val head = items.take(8).map { item ->
                async {
                    val da = runCatching { loadDeArrow(item.videoId, http).value }.getOrNull()
                    val cleanTitle = da?.titles?.firstOrNull { !it.original }?.title
                    if (!cleanTitle.isNullOrBlank()) item.copy(title = cleanTitle) else item
                }
            }.map { it.await() }
            head + items.drop(8)
        }
    }

    private fun mapBrowsePage(page: BrowsePage, hideShorts: Boolean): FeedPage {
        val direct = page.items.map { mapMediaItem(it) }.filter { !(hideShorts && it.isShort) }
        val groups = page.groups.map { g ->
            FeedGroup(
                title = g.title.orEmpty(),
                items = g.items.map { mapMediaItem(it) }.filter { !(hideShorts && it.isShort) },
                nextKey = g.nextKey
            )
        }.filter { it.items.isNotEmpty() }
        val flattened = if (direct.isNotEmpty()) direct else groups.flatMap { it.items }
        return FeedPage(items = flattened, groups = groups, nextKey = page.nextKey)
    }

    private fun mapMediaItem(item: MediaItem): VideoCardItem {
        val vid = item.id.orEmpty()
        val isShort = item.kind.equals("SHORT", ignoreCase = true) ||
            item.kind.equals("REEL", ignoreCase = true)
        return VideoCardItem(
            videoId = vid,
            title = item.title.orEmpty(),
            author = item.author.orEmpty(),
            channelId = item.channelId,
            authorAvatarUrl = item.authorThumbnail.orEmpty(),
            thumbnailUrl = item.thumbnail?.ifBlank { YoutubeThumbnail.hqDefault(vid) } ?: YoutubeThumbnail.hqDefault(vid),
            durationText = item.duration,
            viewCountText = item.viewCount,
            publishedText = item.published,
            isLive = item.live,
            isShort = isShort,
            progressPercent = item.progressPercent,
            playlistId = item.playlistId,
            params = item.params,
            kind = item.kind.orEmpty()
        )
    }

    private fun mapChannelSummary(item: MediaItem, subscribed: Boolean): ChannelSummary {
        val id = item.channelId ?: item.id.orEmpty()
        return ChannelSummary(
            channelId = id,
            title = item.title.orEmpty().ifBlank { item.author.orEmpty() },
            avatarUrl = item.thumbnail.orEmpty().ifBlank { item.authorThumbnail.orEmpty() },
            hasNewContent = item.hasNewContent,
            isSubscribed = subscribed
        )
    }

    private fun buildStreamCandidates(answer: PlayerAnswer): List<StreamCandidate> {
        val list = mutableListOf<StreamCandidate>()
        fun mapFmt(f: PlayerFormat, muxed: Boolean): StreamCandidate? {
            val u = f.url ?: return null
            val mime = f.mimeType ?: "video/mp4"
            return StreamCandidate(
                itag = f.itag,
                url = u,
                mimeType = mime,
                height = f.height,
                bitrate = f.bitrate,
                fps = f.fps,
                contentLength = f.contentLength,
                qualityLabel = f.qualityLabel ?: f.height?.let { "${it}p" },
                audioLanguage = f.audioTrack?.language,
                audioName = f.audioTrack?.name,
                isMuxed = muxed,
                isAudioOnly = mime.startsWith("audio/", ignoreCase = true)
            )
        }
        answer.muxedFormats.forEach { f -> mapFmt(f, muxed = true)?.let(list::add) }
        answer.adaptiveFormats.forEach { f -> mapFmt(f, muxed = false)?.let(list::add) }
        return list
    }

    private fun buildQualities(answer: PlayerAnswer): List<QualityOption> {
        val all = answer.adaptiveFormats + answer.muxedFormats
        return all
            .filter { (it.height ?: 0) >= 144 && it.url != null }
            .groupBy { it.height!! }
            .entries
            .sortedByDescending { it.key }
            .map { (h, fmts) ->
                val maxFps = fmts.maxOfOrNull { it.fps ?: 30 } ?: 30
                val label = buildString {
                    append("${h}p")
                    if (maxFps >= 50) append("60")
                }
                QualityOption(label = label, height = h, fps = maxFps)
            }
    }

    private fun buildAudioOptions(answer: PlayerAnswer): List<AudioOption> {
        return answer.adaptiveFormats
            .mapNotNull { it.audioTrack }
            .distinctBy { it.id ?: "${it.language}:${it.name}" }
            .map { a ->
                AudioOption(
                    id = a.id ?: a.language.orEmpty(),
                    language = a.language.orEmpty(),
                    name = a.name ?: a.language ?: "Default",
                    isAutoDubbed = a.autoDubbed
                )
            }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format("%.1f MB", mb)
        return String.format("%.2f GB", mb / 1024.0)
    }
}
