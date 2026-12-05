package com.example.core

import android.util.Log
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder

object AppLog {
    private const val TAG = "SuiiTube"
    private val REDACT_REGEX = Regex(
        pattern = "(access_token|refresh_token|client_secret|authorization|bearer\\s+)[=:\\s\"]*[^\\s,&\"\\}]+",
        option = RegexOption.IGNORE_CASE
    )

    fun redact(message: String): String =
        REDACT_REGEX.replace(message) { mr -> "${mr.groupValues[1]}=[REDACTED]" }

    fun d(area: String, message: String) {
        val safe = redact(message)
        Log.d("$TAG/$area", safe)
        DiagnosticRecorder.record(DiagnosticEvent.Level.DEBUG, area, safe)
    }

    fun i(area: String, message: String) {
        val safe = redact(message)
        Log.i("$TAG/$area", safe)
        DiagnosticRecorder.record(DiagnosticEvent.Level.INFO, area, safe)
    }

    fun w(area: String, message: String, throwable: Throwable? = null) {
        val safe = redact(message)
        Log.w("$TAG/$area", safe, throwable)
        DiagnosticRecorder.record(DiagnosticEvent.Level.WARN, area, safe, throwable?.message)
    }

    fun e(area: String, message: String, throwable: Throwable? = null) {
        val safe = redact(message)
        Log.e("$TAG/$area", safe, throwable)
        DiagnosticRecorder.record(DiagnosticEvent.Level.ERROR, area, safe, throwable?.stackTraceToString()?.take(600))
    }
}
