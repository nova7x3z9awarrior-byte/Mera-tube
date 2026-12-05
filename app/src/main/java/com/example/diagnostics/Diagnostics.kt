package com.example.diagnostics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.ArrayDeque

@Serializable
data class DiagnosticEvent(
    val timestampMs: Long = System.currentTimeMillis(),
    val level: Level,
    val area: String,
    val message: String,
    val detail: String? = null
) {
    @Serializable
    enum class Level { DEBUG, INFO, WARN, ERROR }
}

@Serializable
data class PlaybackFailureReport(
    val videoId: String,
    val client: String?,
    val reason: String,
    val httpStatus: Int? = null,
    val recovered: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

@Serializable
data class ActionFailureReport(
    val action: String,
    val targetId: String,
    val reason: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Serializable
data class PlaybackTelemetry(
    val videoId: String = "",
    val title: String = "",
    val activeClient: String = "",
    val streamType: String = "",
    val videoResolution: String = "",
    val audioCodec: String = "",
    val videoCodec: String = "",
    val bufferedMs: Long = 0L,
    val droppedFrames: Int = 0,
    val bandwidthBps: Long = 0L
)

object DiagnosticRecorder {
    private const val MAX_EVENTS = 250
    private val lock = Any()
    private val buffer = ArrayDeque<DiagnosticEvent>(MAX_EVENTS)

    private val _events = MutableStateFlow<List<DiagnosticEvent>>(emptyList())
    val events: StateFlow<List<DiagnosticEvent>> = _events.asStateFlow()

    private val _playbackTelemetry = MutableStateFlow(PlaybackTelemetry())
    val playbackTelemetry: StateFlow<PlaybackTelemetry> = _playbackTelemetry.asStateFlow()

    private val _failures = MutableStateFlow<List<PlaybackFailureReport>>(emptyList())
    val failures: StateFlow<List<PlaybackFailureReport>> = _failures.asStateFlow()

    fun record(level: DiagnosticEvent.Level, area: String, message: String, detail: String? = null) {
        val event = DiagnosticEvent(level = level, area = area, message = message, detail = detail)
        synchronized(lock) {
            if (buffer.size >= MAX_EVENTS) buffer.removeFirst()
            buffer.addLast(event)
            _events.value = buffer.toList().asReversed()
        }
    }

    fun updateTelemetry(telemetry: PlaybackTelemetry) {
        _playbackTelemetry.value = telemetry
    }

    fun recordPlaybackFailure(report: PlaybackFailureReport) {
        _failures.value = (listOf(report) + _failures.value).take(50)
        record(DiagnosticEvent.Level.ERROR, "Playback", "Failed ${report.videoId}: ${report.reason}")
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            _events.value = emptyList()
            _failures.value = emptyList()
        }
    }

    fun exportArchiveJson(): String {
        val json = Json { prettyPrint = true }
        return json.encodeToString(_events.value)
    }
}
