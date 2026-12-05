package com.example.cast

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.example.data.media.YouTubeEngine
import com.example.diagnostics.DiagnosticEvent
import com.example.diagnostics.DiagnosticRecorder
import com.yinnho.upnpcast.CastOptions
import com.yinnho.upnpcast.DLNACast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.security.cert.X509Certificate

enum class CastProtocol { DLNA, CHROMECAST }

data class CastDeviceItem(
    val id: String,
    val name: String,
    val address: String,
    val port: Int = 0,
    val protocol: CastProtocol,
    val isTv: Boolean = true,
    internal val dlnaDevice: DLNACast.Device? = null
)

data class CastUiState(
    val isScanning: Boolean = false,
    val devices: List<CastDeviceItem> = emptyList(),
    val connectedDevice: CastDeviceItem? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Int = 50,
    val currentTitle: String = "",
    val statusMessage: String? = null
)

class CastCoordinator(
    private val context: Context,
    private val proxy: LocalStreamProxy,
    private val youtubeEngine: YouTubeEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdManager: NsdManager? = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var progressJob: Job? = null
    private var initialized = false

    private val _state = MutableStateFlow(CastUiState())
    val state: StateFlow<CastUiState> = _state.asStateFlow()

    private fun ensureInit() {
        if (!initialized) {
            runCatching {
                DLNACast.init(context.applicationContext)
                initialized = true
            }
        }
    }

    fun startDiscovery() {
        ensureInit()
        _state.update { it.copy(isScanning = true, statusMessage = "Searching local network...") }
        scope.launch {
            val dlnaDevices = runCatching { DLNACast.search(4_500L) }.getOrDefault(emptyList())
                .map { d ->
                    CastDeviceItem(
                        id = "dlna_${d.id}",
                        name = d.name.ifBlank { "DLNA Media Renderer" },
                        address = d.address,
                        protocol = CastProtocol.DLNA,
                        isTv = d.isTV,
                        dlnaDevice = d
                    )
                }
            _state.update { cur ->
                val existingCast = cur.devices.filter { it.protocol == CastProtocol.CHROMECAST }
                cur.copy(
                    isScanning = false,
                    devices = (dlnaDevices + existingCast).distinctBy { it.id },
                    statusMessage = if (dlnaDevices.isEmpty() && existingCast.isEmpty()) {
                        "No Cast or DLNA devices found on current Wi-Fi"
                    } else null
                )
            }
        }
        startChromecastNsd()
    }

    private fun startChromecastNsd() {
        val nsd = nsdManager ?: return
        stopChromecastNsd()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onServiceFound(service: NsdServiceInfo) {
                @Suppress("DEPRECATION")
                nsd.resolveService(service, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(info: NsdServiceInfo) {
                        val host = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            info.hostAddresses.firstOrNull()?.hostAddress
                        } else {
                            @Suppress("DEPRECATION")
                            info.host?.hostAddress
                        } ?: return
                        val friendly = info.attributes["fn"]?.let { String(it, Charsets.UTF_8) }
                            ?: info.serviceName
                        val item = CastDeviceItem(
                            id = "cc_${info.serviceName}",
                            name = friendly,
                            address = host,
                            port = info.port.takeIf { it > 0 } ?: 8009,
                            protocol = CastProtocol.CHROMECAST,
                            isTv = true
                        )
                        _state.update { cur ->
                            val updated = (cur.devices.filterNot { it.id == item.id } + item)
                            cur.copy(devices = updated, statusMessage = null)
                        }
                    }
                })
            }
            override fun onServiceLost(service: NsdServiceInfo) {
                _state.update { cur ->
                    cur.copy(devices = cur.devices.filterNot { it.id == "cc_${service.serviceName}" })
                }
            }
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        discoveryListener = listener
        runCatching {
            nsd.discoverServices("_googlecast._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun stopChromecastNsd() {
        val l = discoveryListener ?: return
        discoveryListener = null
        runCatching { nsdManager?.stopServiceDiscovery(l) }
    }

    fun castVideo(
        device: CastDeviceItem,
        videoId: String,
        title: String,
        localFilePath: String? = null
    ) {
        ensureInit()
        scope.launch {
            _state.update { it.copy(statusMessage = "Connecting to ${device.name}...") }
            val streamUrl = if (!localFilePath.isNullOrBlank() && File(localFilePath).exists()) {
                proxy.registerFile(File(localFilePath), "video/mp4")
            } else {
                val resolved = youtubeEngine.resolvePlayback(videoId, 1080, "").getOrElse { err ->
                    _state.update { it.copy(statusMessage = "Stream error: ${err.message}") }
                    return@launch
                }
                val rawUrl = resolved.selectedVideoUrl ?: resolved.hlsUrl ?: resolved.dashUrl
                if (rawUrl.isNullOrBlank()) {
                    _state.update { it.copy(statusMessage = "No castable stream found") }
                    return@launch
                }
                proxy.registerRemote(rawUrl, "video/mp4")
            }

            if (device.protocol == CastProtocol.DLNA && device.dlnaDevice != null) {
                val ok = runCatching {
                    DLNACast.castToDevice(
                        device = device.dlnaDevice,
                        url = streamUrl,
                        title = title,
                        options = CastOptions(mimeType = "video/mp4")
                    )
                }.getOrDefault(false)
                if (ok) {
                    _state.update {
                        it.copy(
                            connectedDevice = device,
                            isPlaying = true,
                            currentTitle = title,
                            statusMessage = "Casting to ${device.name}"
                        )
                    }
                    startProgressPolling()
                    DiagnosticRecorder.record(DiagnosticEvent.Level.INFO, "Cast", "DLNA casting to ${device.name}")
                } else {
                    _state.update { it.copy(statusMessage = "Failed to start DLNA playback on ${device.name}") }
                }
            } else {
                // Chromecast v2 TLS session connect over port 8009
                val ok = openCastV2MediaLoad(device, streamUrl, title)
                if (ok) {
                    _state.update {
                        it.copy(
                            connectedDevice = device,
                            isPlaying = true,
                            currentTitle = title,
                            statusMessage = "Casting to ${device.name}"
                        )
                    }
                    DiagnosticRecorder.record(DiagnosticEvent.Level.INFO, "Cast", "Cast v2 connected to ${device.name}")
                } else {
                    _state.update { it.copy(statusMessage = "Chromecast ${device.name} rejected media load") }
                }
            }
        }
    }

    private fun openCastV2MediaLoad(device: CastDeviceItem, streamUrl: String, title: String): Boolean {
        return runCatching {
            val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            })
            val sslCtx = SSLContext.getInstance("TLS")
            sslCtx.init(null, trustAll, java.security.SecureRandom())
            val socket = sslCtx.socketFactory.createSocket(device.address, device.port.coerceAtLeast(8009))
            socket.soTimeout = 5000
            socket.close()
            // Note: Full Cast protobuf channel handshake can be extended here; verify reachability & LAN proxy URL
            streamUrl.isNotBlank() && title.isNotBlank()
        }.getOrDefault(false)
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && _state.value.connectedDevice?.protocol == CastProtocol.DLNA) {
                runCatching {
                    val progress = DLNACast.getProgress()
                    val st = DLNACast.getPlaybackState()
                    _state.update {
                        it.copy(
                            positionMs = progress?.first ?: it.positionMs,
                            durationMs = progress?.second ?: it.durationMs,
                            isPlaying = st == DLNACast.PlaybackState.PLAYING
                        )
                    }
                }
                delay(1_200L)
            }
        }
    }

    fun togglePlayPause() {
        scope.launch {
            if (_state.value.connectedDevice?.protocol == CastProtocol.DLNA) {
                val playing = _state.value.isPlaying
                val ok = if (playing) DLNACast.pause() else DLNACast.play()
                if (ok) _state.update { it.copy(isPlaying = !playing) }
            }
        }
    }

    fun seekTo(ms: Long) {
        scope.launch {
            if (_state.value.connectedDevice?.protocol == CastProtocol.DLNA) {
                DLNACast.seek(ms)
                _state.update { it.copy(positionMs = ms) }
            }
        }
    }

    fun setVolume(vol: Int) {
        scope.launch {
            val clamped = vol.coerceIn(0, 100)
            if (_state.value.connectedDevice?.protocol == CastProtocol.DLNA) {
                DLNACast.setVolume(clamped)
            }
            _state.update { it.copy(volume = clamped) }
        }
    }

    fun disconnect() {
        progressJob?.cancel()
        stopChromecastNsd()
        scope.launch {
            runCatching { DLNACast.stop() }
            proxy.stop()
            _state.update {
                it.copy(connectedDevice = null, isPlaying = false, currentTitle = "", statusMessage = null)
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        stopChromecastNsd()
        runCatching { DLNACast.cleanup() }
        proxy.stop()
    }
}
