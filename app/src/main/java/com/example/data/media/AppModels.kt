package com.example.data.media

import kotlinx.serialization.Serializable

@Serializable
data class VideoCardItem(
    val videoId: String,
    val title: String,
    val author: String,
    val channelId: String? = null,
    val authorAvatarUrl: String = "",
    val thumbnailUrl: String,
    val durationText: String? = null,
    val viewCountText: String? = null,
    val publishedText: String? = null,
    val isLive: Boolean = false,
    val isShort: Boolean = false,
    val progressPercent: Int? = null,
    val playlistId: String? = null,
    val setVideoId: String? = null,
    val params: String? = null,
    val kind: String = "video"
)

@Serializable
data class ChannelSummary(
    val channelId: String,
    val title: String,
    val avatarUrl: String,
    val handle: String? = null,
    val subscriberCount: String? = null,
    val hasNewContent: Boolean = false,
    val isSubscribed: Boolean = false
)

@Serializable
data class ChapterMark(
    val title: String,
    val startMs: Long,
    val thumbnailUrl: String? = null
)

@Serializable
data class CaptionOption(
    val id: String,
    val language: String,
    val name: String,
    val url: String,
    val isAutomatic: Boolean = false
)

@Serializable
data class AudioOption(
    val id: String,
    val language: String,
    val name: String,
    val isAutoDubbed: Boolean = false
)

@Serializable
data class QualityOption(
    val label: String,
    val height: Int,
    val fps: Int = 30,
    val isHdr: Boolean = false
)

@Serializable
data class StreamCandidate(
    val itag: Int?,
    val url: String,
    val mimeType: String,
    val height: Int?,
    val bitrate: Int?,
    val fps: Int?,
    val contentLength: Long?,
    val qualityLabel: String?,
    val audioLanguage: String?,
    val audioName: String?,
    val isMuxed: Boolean,
    val isAudioOnly: Boolean
)

@Serializable
data class SponsorMark(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val category: String,
    val actionType: String
)

data class ResolvedPlayback(
    val videoId: String,
    val title: String,
    val author: String,
    val channelId: String?,
    val description: String,
    val thumbnailUrl: String,
    val durationMs: Long,
    val isLive: Boolean,
    val clientUsed: String,
    val hlsUrl: String?,
    val dashUrl: String?,
    val selectedVideoUrl: String?,
    val selectedAudioUrl: String?,
    val streamCandidates: List<StreamCandidate>,
    val qualities: List<QualityOption>,
    val captions: List<CaptionOption>,
    val audioTracks: List<AudioOption>,
    val sponsorSegments: List<SponsorMark> = emptyList(),
    val appliedQualityHeight: Int,
    val isFallbackQuality: Boolean = false
)

data class WatchDetail(
    val videoId: String,
    val title: String,
    val author: String,
    val channelId: String?,
    val authorAvatarUrl: String?,
    val description: String,
    val thumbnailUrl: String,
    val viewCountText: String?,
    val publishedText: String?,
    val likeCountText: String?,
    val dislikeCount: Long? = null,
    val commentCountText: String?,
    val commentsKey: String?,
    val commentCreateKey: String?,
    val chatKey: String?,
    val subscribed: Boolean,
    val rating: String?, // LIKE / DISLIKE / INDIFFERENT
    val resumeSeconds: Long?,
    val chapters: List<ChapterMark>,
    val related: List<VideoCardItem>,
    val nextKey: String?,
    val commentsTurnedOff: Boolean = false
)

data class FeedGroup(
    val title: String,
    val items: List<VideoCardItem>,
    val nextKey: String? = null
)

data class FeedPage(
    val items: List<VideoCardItem>,
    val groups: List<FeedGroup> = emptyList(),
    val nextKey: String? = null,
    val channels: List<ChannelSummary> = emptyList()
)

data class ChannelTabPage(
    val title: String,
    val browseId: String?,
    val params: String?,
    val selected: Boolean
)

data class ChannelDetail(
    val channelId: String,
    val title: String,
    val handle: String?,
    val description: String,
    val avatarUrl: String,
    val bannerUrl: String?,
    val subscriberCount: String?,
    val videoCount: String?,
    val subscribed: Boolean,
    val tabs: List<ChannelTabPage>,
    val initialFeed: FeedPage
)

data class CommentItem(
    val id: String,
    val author: String,
    val authorPhoto: String?,
    val authorId: String?,
    val text: String,
    val published: String?,
    val likeCount: String?,
    val liked: Boolean,
    val disliked: Boolean,
    val replyCount: String?,
    val replyKey: String?,
    val replyCreateKey: String?,
    val likeKey: String?,
    val unlikeKey: String?,
    val deleteKey: String?
)

data class CommentListPage(
    val comments: List<CommentItem>,
    val nextKey: String?,
    val total: String?,
    val createKey: String?,
    val turnedOff: Boolean
)

data class PostPollChoiceItem(
    val text: String,
    val selected: Boolean,
    val percentage: String?,
    val selectToken: String? = null
)

data class PostEntry(
    val postId: String,
    val authorId: String?,
    val author: String,
    val authorAvatar: String?,
    val published: String?,
    val text: String,
    val images: List<String>,
    val likes: String?,
    val replies: String?,
    val isLiked: Boolean,
    val pollChoices: List<PostPollChoiceItem> = emptyList()
)

data class NoticeItem(
    val videoId: String?,
    val title: String,
    val message: String,
    val author: String,
    val published: String?,
    val thumbnailUrl: String?,
    val hideKey: String?
)

data class PlaylistDetailModel(
    val playlistId: String,
    val title: String,
    val owner: String?,
    val items: List<VideoCardItem>,
    val nextKey: String?,
    val isLocal: Boolean
)

data class DownloadFormatChoice(
    val label: String,
    val height: Int,
    val isAudioOnly: Boolean,
    val videoUrl: String,
    val audioUrl: String?,
    val mimeType: String,
    val estimatedSizeText: String?
)
