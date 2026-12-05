package com.example.data.media

import com.liskovsoft.youtubeapi.videoinfo.V2.HttpClient
import com.liskovsoft.youtubeapi.videoinfo.V2.HttpReply
import com.liskovsoft.youtubeapi.videoinfo.V2.HttpRequest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class OkHttpMediaClient(
    private val okHttp: OkHttpClient
) : HttpClient {

    override fun execute(request: HttpRequest): HttpReply {
        val builder = Request.Builder().url(request.url)
        request.headers.forEach { (k, v) ->
            builder.header(k, v)
        }
        val method = request.method.uppercase()
        val bodyBytes = request.body?.let { bodyStr ->
            val contentType = request.headers.entries
                .firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }
                ?.value
                ?: "application/json; charset=utf-8"
            bodyStr.toRequestBody(contentType.toMediaTypeOrNull())
        }
        when (method) {
            "GET" -> builder.get()
            "HEAD" -> builder.head()
            "DELETE" -> if (bodyBytes != null) builder.delete(bodyBytes) else builder.delete()
            "POST" -> builder.post(bodyBytes ?: "".toRequestBody(null))
            "PUT" -> builder.put(bodyBytes ?: "".toRequestBody(null))
            "PATCH" -> builder.patch(bodyBytes ?: "".toRequestBody(null))
            else -> builder.method(method, bodyBytes)
        }

        return okHttp.newCall(builder.build()).execute().use { resp ->
            val respHeaders = buildMap {
                resp.headers.names().forEach { name ->
                    val joined = resp.headers.values(name).joinToString(", ")
                    put(name, joined)
                }
            }
            val respBody = resp.body?.string().orEmpty()
            HttpReply(
                status = resp.code,
                body = respBody,
                headers = respHeaders
            )
        }
    }
}
