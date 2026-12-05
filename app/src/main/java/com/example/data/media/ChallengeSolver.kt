package com.example.data.media

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import androidx.javascriptengine.JavaScriptSandbox
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder
import com.liskovsoft.youtubeapi.videoinfo.V2.PlaybackCache
import com.liskovsoft.youtubeapi.videoinfo.V2.PlayerChallenge
import com.liskovsoft.youtubeapi.videoinfo.V2.PlayerChallengeRequest
import com.liskovsoft.youtubeapi.videoinfo.V2.PlayerSolver
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MemoryPlaybackCache : PlaybackCache {
    private val scripts = ConcurrentHashMap<String, String>()
    private val signatures = ConcurrentHashMap<String, String>()
    private val throttles = ConcurrentHashMap<String, String>()

    override fun script(url: String): String? = scripts[url]

    override fun saveScript(url: String, source: String) {
        scripts[url] = source
    }

    override fun signature(scriptUrl: String, s: String): String? = signatures["$scriptUrl|$s"]

    override fun saveSignature(scriptUrl: String, s: String, result: String) {
        signatures["$scriptUrl|$s"] = result
    }

    override fun throttle(scriptUrl: String, n: String): String? = throttles["$scriptUrl|$n"]

    override fun saveThrottle(scriptUrl: String, n: String, result: String) {
        throttles["$scriptUrl|$n"] = result
    }
}

/**
 * Evaluates YouTube player.js signature & n-throttle challenges cleanly inside an isolated
 * JavaScriptSandbox (Android 8+) with main-thread offscreen WebView JS fallback on API 24-25.
 */
class ChallengeSolver(
    private val context: Context,
    private val cache: PlaybackCache = MemoryPlaybackCache()
) : PlayerSolver {

    private val json = Json { ignoreUnknownKeys = true }

    override fun solve(request: PlayerChallengeRequest): PlayerChallenge {
        val scriptUrl = request.script.url
        val source = request.script.source
        if (source.isBlank() || (request.signatures.isEmpty() && request.throttles.isEmpty())) {
            return PlayerChallenge(emptyMap(), emptyMap())
        }

        val cachedSigs = mutableMapOf<String, String>()
        val missingSigs = mutableListOf<String>()
        for (sig in request.signatures) {
            val hit = cache.signature(scriptUrl, sig)
            if (hit != null) cachedSigs[sig] = hit else missingSigs += sig
        }

        val cachedThrottles = mutableMapOf<String, String>()
        val missingThrottles = mutableListOf<String>()
        for (n in request.throttles) {
            val hit = cache.throttle(scriptUrl, n)
            if (hit != null) cachedThrottles[n] = hit else missingThrottles += n
        }

        if (missingSigs.isEmpty() && missingThrottles.isEmpty()) {
            return PlayerChallenge(cachedSigs, cachedThrottles)
        }

        val evalJs = buildChallengeHarness(source, missingSigs, missingThrottles)
        val rawResult = evaluateJs(evalJs)
        if (rawResult.isNullOrBlank()) {
            DiagnosticRecorder.record(
                DiagnosticEvent.Level.WARN,
                "ChallengeSolver",
                "Empty JS evaluation response for player script"
            )
            return PlayerChallenge(cachedSigs, cachedThrottles)
        }

        runCatching {
            val root = json.parseToJsonElement(rawResult).jsonObject
            root["sigs"]?.jsonObject?.forEach { (k, v) ->
                val solved = v.jsonPrimitive.content
                if (solved.isNotBlank()) {
                    cachedSigs[k] = solved
                    cache.saveSignature(scriptUrl, k, solved)
                }
            }
            root["ns"]?.jsonObject?.forEach { (k, v) ->
                val solved = v.jsonPrimitive.content
                if (solved.isNotBlank()) {
                    cachedThrottles[k] = solved
                    cache.saveThrottle(scriptUrl, k, solved)
                }
            }
        }.onFailure { err ->
            DiagnosticRecorder.record(
                DiagnosticEvent.Level.WARN,
                "ChallengeSolver",
                "Failed to parse JS challenge output: ${err.message}"
            )
        }

        return PlayerChallenge(cachedSigs, cachedThrottles)
    }

    private fun evaluateJs(script: String): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && JavaScriptSandbox.isSupported()) {
            val sandboxRes = runCatching {
                val sandbox = JavaScriptSandbox.createConnectedInstanceAsync(context)
                    .get(5, TimeUnit.SECONDS)
                try {
                    val isolate = sandbox.createIsolate()
                    try {
                        isolate.evaluateJavaScriptAsync(script).get(5, TimeUnit.SECONDS)
                    } finally {
                        isolate.close()
                    }
                } finally {
                    sandbox.close()
                }
            }.getOrNull()
            if (!sandboxRes.isNullOrBlank()) return sandboxRes
        }
        return evaluateViaWebView(script)
    }

    private fun evaluateViaWebView(script: String): String? {
        val latch = CountDownLatch(1)
        var result: String? = null
        Handler(Looper.getMainLooper()).post {
            runCatching {
                val wv = WebView(context)
                wv.settings.javaScriptEnabled = true
                wv.evaluateJavascript(script) { value ->
                    result = unquoteWebViewJson(value)
                    wv.destroy()
                    latch.countDown()
                }
            }.onFailure {
                latch.countDown()
            }
        }
        latch.await(5, TimeUnit.SECONDS)
        return result
    }

    private fun unquoteWebViewJson(raw: String?): String? {
        if (raw == null || raw == "null") return null
        return runCatching {
            if (raw.startsWith("\"") && raw.endsWith("\"")) {
                json.parseToJsonElement(raw).jsonPrimitive.content
            } else {
                raw
            }
        }.getOrNull()
    }

    private fun buildChallengeHarness(
        playerSource: String,
        sigs: List<String>,
        throttles: List<String>
    ): String {
        val sigsJson = sigs.joinToString(",", "[", "]") { escapeJsString(it) }
        val nsJson = throttles.joinToString(",", "[", "]") { escapeJsString(it) }
        return """
            (function() {
                var window = globalThis;
                var self = globalThis;
                var document = {
                    createElement: function() { return { style: {} }; },
                    getElementById: function() { return null; },
                    querySelector: function() { return null; },
                    addEventListener: function() {},
                    location: { hostname: 'www.youtube.com', protocol: 'https:' }
                };
                var navigator = { userAgent: 'Mozilla/5.0' };
                var location = document.location;
                var XMLHttpRequest = function() {};
                try {
                    $playerSource
                } catch (e) {}

                var sigResult = {};
                var sigInputs = $sigsJson;
                var sigFnName = null;
                var src = ${escapeJsString(playerSource)};
                var sigPatterns = [
                    /\b[cs]\s*&&\s*[adf]\.set\([^,]+\s*,\s*encodeURIComponent\(([a-zA-Z0-9$]+)\(/,
                    /\b[a-zA-Z0-9]+\s*&&\s*[a-zA-Z0-9]+\.set\([^,]+\s*,\s*encodeURIComponent\(([a-zA-Z0-9$]+)\(/,
                    /(?:\b|[^a-zA-Z0-9$])([a-zA-Z0-9$]{2,4})\s*=\s*function\(\s*a\s*\)\s*\{\s*a\s*=\s*a\.split\(\s*""\s*\)/
                ];
                for (var i = 0; i < sigPatterns.length && !sigFnName; i++) {
                    var m = src.match(sigPatterns[i]);
                    if (m && m[1]) sigFnName = m[1];
                }
                if (sigFnName && typeof globalThis[sigFnName] === 'function') {
                    for (var i = 0; i < sigInputs.length; i++) {
                        try { sigResult[sigInputs[i]] = String(globalThis[sigFnName](sigInputs[i])); } catch (e) {}
                    }
                }

                var nResult = {};
                var nInputs = $nsJson;
                var nFnName = null;
                var nPatterns = [
                    /\.get\("n"\)\)&&\(b=([a-zA-Z0-9$]+)(?:\[(\d+)\])?\(b\)/,
                    /\b([a-zA-Z0-9$]+)\s*=\s*function\(\s*a\s*\)\s*\{\s*var\s+b\s*=\s*a\.split\(\s*""\s*\)/
                ];
                for (var i = 0; i < nPatterns.length && !nFnName; i++) {
                    var nm = src.match(nPatterns[i]);
                    if (nm && nm[1]) {
                        nFnName = nm[1];
                    }
                }
                if (nFnName && typeof globalThis[nFnName] === 'function') {
                    for (var i = 0; i < nInputs.length; i++) {
                        try { nResult[nInputs[i]] = String(globalThis[nFnName](nInputs[i])); } catch (e) {}
                    }
                }
                return JSON.stringify({ sigs: sigResult, ns: nResult });
            })();
        """.trimIndent()
    }

    private fun escapeJsString(value: String): String {
        val sb = StringBuilder("\"")
        for (c in value) {
            when (c) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(c)
            }
        }
        sb.append('"')
        return sb.toString()
    }
}
