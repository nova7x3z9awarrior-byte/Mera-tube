package com.example.core

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

sealed interface DeepLinkTarget {
    data class Video(val videoId: String, val startSeconds: Long = 0L, val playlistId: String? = null) : DeepLinkTarget
    data class Shorts(val videoId: String) : DeepLinkTarget
    data class Channel(val channelIdOrHandle: String) : DeepLinkTarget
    data class Playlist(val playlistId: String) : DeepLinkTarget
    data class Search(val query: String) : DeepLinkTarget
}

object UrlPolicy {
    private val ALLOWED_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be"
    )
    private val URL_EXTRACT_REGEX = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
    private val VIDEO_ID_REGEX = Regex("""^[A-Za-z0-9_-]{11}$""")

    fun isSafeHttpUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        return scheme == "https" || scheme == "http"
    }

    fun extractFirstYouTubeUrl(sharedText: String?): String? {
        if (sharedText.isNullOrBlank()) return null
        return URL_EXTRACT_REGEX.findAll(sharedText)
            .map { it.value.trimEnd('.', ',', '!', '?', ')', ']', ';') }
            .firstOrNull { parseYouTubeTarget(it) != null }
    }

    fun parseYouTubeTarget(rawUrl: String?): DeepLinkTarget? {
        if (rawUrl.isNullOrBlank()) return null
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (host !in ALLOWED_HOSTS) return null

        val segments = (uri.rawPath ?: "").split('/').filter { it.isNotEmpty() }.map { decode(it) }
        val query = parseQueryParams(uri.rawQuery)

        if (host == "youtu.be") {
            val id = segments.firstOrNull()?.takeIf { VIDEO_ID_REGEX.matches(it) } ?: return null
            val start = parseTimestampSeconds(query["t"] ?: query["start"])
            val list = query["list"]?.takeIf { it.isNotBlank() }
            return DeepLinkTarget.Video(id, start, list)
        }

        val first = segments.firstOrNull()
        return when {
            first == "watch" -> {
                val id = query["v"]?.takeIf { VIDEO_ID_REGEX.matches(it) } ?: return null
                val start = parseTimestampSeconds(query["t"] ?: query["start"])
                val list = query["list"]?.takeIf { it.isNotBlank() }
                DeepLinkTarget.Video(id, start, list)
            }
            first == "shorts" && segments.size >= 2 -> {
                val id = segments[1].takeIf { VIDEO_ID_REGEX.matches(it) } ?: return null
                DeepLinkTarget.Shorts(id)
            }
            first == "live" && segments.size >= 2 -> {
                val id = segments[1].takeIf { VIDEO_ID_REGEX.matches(it) } ?: return null
                DeepLinkTarget.Video(id)
            }
            first == "playlist" -> {
                val list = query["list"]?.takeIf { it.isNotBlank() } ?: return null
                DeepLinkTarget.Playlist(list)
            }
            first == "channel" && segments.size >= 2 -> {
                DeepLinkTarget.Channel(segments[1])
            }
            first != null && first.startsWith("@") -> {
                DeepLinkTarget.Channel(first)
            }
            first == "results" -> {
                val q = query["search_query"]?.takeIf { it.isNotBlank() } ?: return null
                DeepLinkTarget.Search(q)
            }
            else -> null
        }
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (pair in rawQuery.split('&')) {
            if (pair.isEmpty()) continue
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = decode(pair.substring(0, idx))
                val value = decode(pair.substring(idx + 1))
                result[key] = value
            }
        }
        return result
    }

    private fun decode(part: String): String =
        runCatching { URLDecoder.decode(part, StandardCharsets.UTF_8.name()) }.getOrDefault(part)

    fun parseTimestampSeconds(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        raw.toLongOrNull()?.let { return it.coerceAtLeast(0L) }
        var total = 0L
        Regex("""(\d+)([hms])""").findAll(raw.lowercase()).forEach { m ->
            val v = m.groupValues[1].toLongOrNull() ?: 0L
            when (m.groupValues[2]) {
                "h" -> total += v * 3600
                "m" -> total += v * 60
                "s" -> total += v
            }
        }
        return total
    }
}

object YoutubeThumbnail {
    fun mqDefault(videoId: String): String = "https://i.ytimg.com/vi/$videoId/mqdefault.jpg"
    fun hqDefault(videoId: String): String = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
    fun maxRes(videoId: String): String = "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg"
    fun bestOrFallback(url: String?, videoId: String?): String? {
        if (!url.isNullOrBlank() && UrlPolicy.isSafeHttpUrl(url)) return url
        return videoId?.takeIf { it.isNotBlank() }?.let(::hqDefault)
    }
}
