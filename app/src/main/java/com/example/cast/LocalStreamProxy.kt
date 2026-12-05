package com.example.cast

import fi.iki.elonen.NanoHTTPD
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Local bounded HTTP proxy using NanoHTTPD so TV/DLNA/Cast devices can stream protected or local media
 * over LAN with Range support.
 */
class LocalStreamProxy(
    private val okHttpClient: OkHttpClient
) {
    data class RouteTarget(
        val remoteUrl: String? = null,
        val localFile: File? = null,
        val mimeType: String = "video/mp4",
        val headers: Map<String, String> = emptyMap()
    )

    private val routes = ConcurrentHashMap<String, RouteTarget>()
    private var server: ProxyServer? = null
    private var port: Int = 0

    @Synchronized
    fun ensureStarted(): Int {
        server?.let { if (it.isAlive) return port }
        val srv = ProxyServer(0)
        srv.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
        server = srv
        port = srv.listeningPort
        return port
    }

    fun registerRemote(url: String, mimeType: String = "video/mp4", headers: Map<String, String> = emptyMap()): String {
        val listenPort = ensureStarted()
        val token = UUID.randomUUID().toString().replace("-", "").take(12)
        routes[token] = RouteTarget(remoteUrl = url, mimeType = mimeType, headers = headers)
        val ip = findLocalIpv4() ?: "127.0.0.1"
        return "http://$ip:$listenPort/stream/$token"
    }

    fun registerFile(file: File, mimeType: String = "video/mp4"): String {
        val listenPort = ensureStarted()
        val token = UUID.randomUUID().toString().replace("-", "").take(12)
        routes[token] = RouteTarget(localFile = file, mimeType = mimeType)
        val ip = findLocalIpv4() ?: "127.0.0.1"
        return "http://$ip:$listenPort/stream/$token"
    }

    fun stop() {
        routes.clear()
        runCatching { server?.stop() }
        server = null
        port = 0
    }

    private fun findLocalIpv4(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val ip = addr.hostAddress
                        if (!ip.isNullOrBlank()) return@runCatching ip
                    }
                }
            }
            null
        }.getOrNull()
    }

    private inner class ProxyServer(port: Int) : NanoHTTPD(port) {
        override fun serve(session: IHTTPSession): Response {
            val path = session.uri.removePrefix("/stream/").trim('/')
            val target = routes[path]
                ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")

            target.localFile?.let { file ->
                if (!file.exists()) {
                    return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Missing file")
                }
                val total = file.length()
                val rangeHeader = session.headers["range"]
                if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                    val range = rangeHeader.removePrefix("bytes=").split("-")
                    val start = range.getOrNull(0)?.toLongOrNull() ?: 0L
                    val end = range.getOrNull(1)?.toLongOrNull() ?: (total - 1)
                    val len = (end - start + 1).coerceAtLeast(0L)
                    val fis = FileInputStream(file)
                    fis.skip(start)
                    val resp = newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, target.mimeType, fis, len)
                    resp.addHeader("Accept-Ranges", "bytes")
                    resp.addHeader("Content-Range", "bytes $start-$end/$total")
                    return resp
                }
                val resp = newFixedLengthResponse(Response.Status.OK, target.mimeType, FileInputStream(file), total)
                resp.addHeader("Accept-Ranges", "bytes")
                return resp
            }

            val remoteUrl = target.remoteUrl
                ?: return newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_PLAINTEXT, "Invalid route")
            val reqBuilder = Request.Builder().url(remoteUrl)
            target.headers.forEach { (k, v) -> reqBuilder.header(k, v) }
            session.headers["range"]?.let { reqBuilder.header("Range", it) }

            val upstream = okHttpClient.newCall(reqBuilder.build()).execute()
            val body = upstream.body ?: return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Empty")
            val status = if (upstream.code == 206) Response.Status.PARTIAL_CONTENT else Response.Status.OK
            val len = body.contentLength()
            val resp = if (len >= 0L) {
                newFixedLengthResponse(status, target.mimeType, body.byteStream(), len)
            } else {
                newChunkedResponse(status, target.mimeType, body.byteStream())
            }
            upstream.header("Content-Range")?.let { resp.addHeader("Content-Range", it) }
            resp.addHeader("Accept-Ranges", "bytes")
            return resp
        }
    }
}
