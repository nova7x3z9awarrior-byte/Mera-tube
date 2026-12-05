package com.example

import com.example.core.DeepLinkTarget
import com.example.core.UrlPolicy
import com.example.data.media.OkHttpMediaClient
import com.liskovsoft.youtubeapi.videoinfo.V2.HttpRequest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
class UrlPolicyAndClientTest {

    @Test
    fun `parses youtube watch short channel playlist and search URLs safely`() {
        val watch = UrlPolicy.parseYouTubeTarget("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=1m30s&list=PL123")
        assertEquals(DeepLinkTarget.Video("dQw4w9WgXcQ", 90L, "PL123"), watch)

        val shortLink = UrlPolicy.parseYouTubeTarget("https://youtu.be/dQw4w9WgXcQ?t=45")
        assertEquals(DeepLinkTarget.Video("dQw4w9WgXcQ", 45L, null), shortLink)

        val shorts = UrlPolicy.parseYouTubeTarget("https://youtube.com/shorts/abcDEF12345")
        assertEquals(DeepLinkTarget.Shorts("abcDEF12345"), shorts)

        val channel = UrlPolicy.parseYouTubeTarget("https://www.youtube.com/@mkbhd")
        assertEquals(DeepLinkTarget.Channel("@mkbhd"), channel)

        val search = UrlPolicy.parseYouTubeTarget("https://m.youtube.com/results?search_query=kotlin")
        assertEquals(DeepLinkTarget.Search("kotlin"), search)

        assertNull(UrlPolicy.parseYouTubeTarget("https://evil.example.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun `extracts first youtube link from shared text`() {
        val extracted = UrlPolicy.extractFirstYouTubeUrl("Check out this video https://youtu.be/dQw4w9WgXcQ! Amazing")
        assertEquals("https://youtu.be/dQw4w9WgXcQ", extracted)
    }

    @Test
    fun `okhttp media client executes request and preserves headers and status`() {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("X-Custom", "ok")
                .setBody("""{"status":"ok"}""")
        )
        server.start()
        try {
            val client = OkHttpMediaClient(OkHttpClient())
            val reply = client.execute(
                HttpRequest(
                    method = "POST",
                    url = server.url("/test").toString(),
                    headers = mapOf("User-Agent" to "SuiiTubeTest"),
                    body = """{"ping":1}"""
                )
            )
            assertEquals(200, reply.status)
            assertTrue(reply.body.contains("ok"))
            val recorded = server.takeRequest()
            assertEquals("SuiiTubeTest", recorded.getHeader("User-Agent"))
        } finally {
            server.shutdown()
        }
    }
}
