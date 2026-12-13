package com.example.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.example.model.DiscoveredDevice
import com.example.model.Esp32DeviceInfo
import com.example.model.Esp32RawTelemetry
import com.example.model.TelemetryParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.BufferedSink
import java.util.concurrent.TimeUnit

class Esp32WifiClient(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTelemetryPayload: (raw: String, host: String) -> Unit,
    private val onEsp32Detected: (device: DiscoveredDevice, esp32WebUrl: String) -> Unit
) {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(2500, TimeUnit.MILLISECONDS)
            .writeTimeout(2500, TimeUnit.MILLISECONDS)
            .pingInterval(5, TimeUnit.SECONDS)
            .build()
    }

    private val connectivityManager: ConnectivityManager by lazy {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    private val nsdManager: NsdManager? by lazy {
        context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    }

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _statusText = MutableStateFlow("Wi-Fi ожидание")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    private val _esp32HasOwnWebUi = MutableStateFlow(false)
    val esp32HasOwnWebUi: StateFlow<Boolean> = _esp32HasOwnWebUi.asStateFlow()

    private var webSocket: WebSocket? = null
    private var pollingJob: Job? = null
    private var watchJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var currentHost: String = "192.168.4.1"
    private var currentPort: Int = 80
    private var lastAutoNotifiedHost: String = ""

    fun startWatching(host: String, port: Int, autoConnect: Boolean) {
        currentHost = host
        currentPort = port
        watchJob?.cancel()
        watchJob = scope.launch(Dispatchers.IO) {
            delay(250L)
            registerWifiNetworkCallback(autoConnect)
            startNsdDiscovery()
            if (autoConnect) {
                while (isActive) {
                    if (!_isConnected.value) {
                        probeAndConnect(currentHost, currentPort, autoNotify = true)
                    }
                    delay(4000)
                }
            }
        }
    }

    fun connect(host: String, port: Int) {
        currentHost = host
        currentPort = port
        disconnectSocketAndPolling()
        scope.launch(Dispatchers.IO) {
            probeAndConnect(host, port, autoNotify = true)
        }
    }

    fun disconnect() {
        watchJob?.cancel()
        disconnectSocketAndPolling()
        _isConnected.value = false
        _statusText.value = "Wi-Fi отключено"
    }

    fun stopAll() {
        disconnect()
        unregisterWifiNetworkCallback()
        stopNsdDiscovery()
    }

    private fun disconnectSocketAndPolling() {
        pollingJob?.cancel()
        pollingJob = null
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
    }

    private fun probeAndConnect(host: String, port: Int, autoNotify: Boolean) {
        _statusText.value = "Поиск ESP32 ($host:$port)..."
        val baseUrl = "http://$host:$port"
        // 1. Check if ESP32 hosts a web UI or /api/telemetry endpoint
        val webOk = runCatching {
            val req = Request.Builder().url("$baseUrl/").get().build()
            client.newCall(req).execute().use { resp ->
                resp.isSuccessful
            }
        }.getOrDefault(false)
        _esp32HasOwnWebUi.value = webOk

        // 2. Try WebSocket first (/ws)
        val wsUrl = "ws://$host:$port/ws"
        val request = Request.Builder().url(wsUrl).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _isConnected.value = true
                _statusText.value = "Подключено WS ($host:$port)"
                notifyDiscovered(host, port, "ESP32 Wi-Fi ($host)", autoNotify)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                _isConnected.value = true
                onTelemetryPayload(text, host)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!_isConnected.value) {
                    // Fallback to HTTP JSON polling if WebSocket isn't active on ESP32
                    startHttpPolling(host, port, autoNotify)
                } else {
                    _isConnected.value = false
                    _statusText.value = "Разрыв WS: ${t.message ?: "нет связи"}"
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _isConnected.value = false
                _statusText.value = "WS закрыт"
            }
        })
    }

    private fun startHttpPolling(host: String, port: Int, autoNotify: Boolean) {
        pollingJob?.cancel()
        pollingJob = scope.launch(Dispatchers.IO) {
            val url = "http://$host:$port/api/telemetry"
            var consecutiveFailures = 0
            while (isActive) {
                val body = runCatching {
                    val req = Request.Builder().url(url).get().build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.string() else null
                    }
                }.getOrNull()

                if (!body.isNullOrBlank()) {
                    consecutiveFailures = 0
                    if (!_isConnected.value) {
                        _isConnected.value = true
                        _statusText.value = "Подключено HTTP ($host:$port)"
                        notifyDiscovered(host, port, "ESP32 Wi-Fi ($host)", autoNotify)
                    }
                    onTelemetryPayload(body, host)
                    delay(80)
                } else {
                    consecutiveFailures++
                    if (consecutiveFailures >= 3) {
                        _isConnected.value = false
                        _statusText.value = "ESP32 не отвечает ($host:$port)"
                        break
                    }
                    delay(500)
                }
            }
        }
    }

    private fun notifyDiscovered(host: String, port: Int, name: String, autoNotify: Boolean) {
        val device = DiscoveredDevice(
            id = "wifi:$host:$port",
            name = name,
            transport = "Wi-Fi",
            address = "$host:$port"
        )
        upsertDevice(device)
        if (autoNotify && lastAutoNotifiedHost != "$host:$port") {
            lastAutoNotifiedHost = "$host:$port"
            onEsp32Detected(device, "http://$host:$port/")
        }
    }

    private fun upsertDevice(device: DiscoveredDevice) {
        val list = _discoveredDevices.value.toMutableList()
        val idx = list.indexOfFirst { it.id == device.id }
        if (idx >= 0) list[idx] = device else list.add(0, device)
        _discoveredDevices.value = list
    }

    private fun registerWifiNetworkCallback(autoConnect: Boolean) {
        unregisterWifiNetworkCallback()
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (autoConnect) {
                    scope.launch(Dispatchers.IO) {
                        delay(400)
                        probeAndConnect(currentHost, currentPort, autoNotify = true)
                    }
                }
            }

            override fun onLost(network: Network) {
                _isConnected.value = false
                _statusText.value = "Wi-Fi сеть потеряна"
                lastAutoNotifiedHost = ""
            }
        }
        networkCallback = cb
        runCatching { connectivityManager.registerNetworkCallback(request, cb) }
    }

    private fun unregisterWifiNetworkCallback() {
        networkCallback?.let { runCatching { connectivityManager.unregisterNetworkCallback(it) } }
        networkCallback = null
    }

    private fun startNsdDiscovery() {
        val manager = nsdManager ?: return
        stopNsdDiscovery()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                val lower = serviceInfo.serviceName.lowercase()
                if (lower.contains("esp") || lower.contains("luaz") || lower.contains("dash")) {
                    resolveNsdService(serviceInfo)
                }
            }
            override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        discoveryListener = listener
        runCatching { manager.discoverServices("_http._tcp.", NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    @Suppress("DEPRECATION")
    private fun resolveNsdService(serviceInfo: NsdServiceInfo) {
        val manager = nsdManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Standard resolveService still supported across APIs for compatibility
        }
        runCatching {
            manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                override fun onServiceResolved(resolved: NsdServiceInfo) {
                    val host = resolved.host?.hostAddress ?: return
                    val port = resolved.port.takeIf { it > 0 } ?: 80
                    val dev = DiscoveredDevice(
                        id = "nsd:$host:$port",
                        name = resolved.serviceName,
                        transport = "Wi-Fi mDNS",
                        address = "$host:$port"
                    )
                    upsertDevice(dev)
                    if (!_isConnected.value) {
                        connect(host, port)
                    }
                }
            })
        }
    }

    suspend fun fetchRawSnapshot(
        host: String = currentHost,
        port: Int = currentPort
    ): Esp32RawTelemetry? = withContext(Dispatchers.IO) {
        val h = host.trim().ifEmpty { currentHost }
        val p = port.coerceIn(1, 65535)
        runCatching {
            val req = Request.Builder().url("http://$h:$p/api/raw").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    resp.body?.string()?.let { TelemetryParser.parseRawSnapshot(it) }
                } else null
            }
        }.getOrNull()
    }

    suspend fun fetchEsp32Config(
        host: String = currentHost,
        port: Int = currentPort
    ): Map<String, String>? = withContext(Dispatchers.IO) {
        val h = host.trim().ifEmpty { currentHost }
        val p = port.coerceIn(1, 65535)
        runCatching {
            val req = Request.Builder().url("http://$h:$p/api/config").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    resp.body?.string()?.let { TelemetryParser.parseConfigMap(it) }
                        ?.takeIf { it.isNotEmpty() }
                } else null
            }
        }.getOrNull()
    }

    suspend fun saveCalibrationToEsp32(
        params: Map<String, String>,
        host: String = currentHost,
        port: Int = currentPort
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val h = host.trim().ifEmpty { currentHost }
        val p = port.coerceIn(1, 65535)
        runCatching {
            val bodyBuilder = FormBody.Builder().add("ajax", "1")
            params.forEach { (k, v) -> bodyBuilder.add(k, v) }
            val req = Request.Builder()
                .url("http://$h:$p/api/save")
                .post(bodyBuilder.build())
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("HTTP ${resp.code}")
                }
            }
        }
    }

    suspend fun fetchEsp32Info(
        host: String = currentHost,
        port: Int = currentPort
    ): Esp32DeviceInfo? = withContext(Dispatchers.IO) {
        val h = host.trim().ifEmpty { currentHost }
        val p = port.coerceIn(1, 65535)
        runCatching {
            val req = Request.Builder().url("http://$h:$p/api/info").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    resp.body?.string()?.let { TelemetryParser.parseDeviceInfo(it) }
                } else null
            }
        }.getOrNull()
    }

    suspend fun rebootEsp32(
        host: String = currentHost,
        port: Int = currentPort
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val h = host.trim().ifEmpty { currentHost }
        val p = port.coerceIn(1, 65535)
        runCatching {
            val emptyBody = FormBody.Builder().build()
            val req = Request.Builder().url("http://$h:$p/api/reboot").post(emptyBody).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
            }
        }
    }

    suspend fun factoryResetEsp32(
        host: String = currentHost,
        port: Int = currentPort
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val h = host.trim().ifEmpty { currentHost }
        val p = port.coerceIn(1, 65535)
        runCatching {
            val emptyBody = FormBody.Builder().build()
            val req = Request.Builder().url("http://$h:$p/api/factory_reset").post(emptyBody).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
            }
        }
    }

    suspend fun setEsp32SimMode(
        enabled: Boolean,
        host: String = currentHost,
        port: Int = currentPort
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val h = host.trim().ifEmpty { currentHost }
        val p = port.coerceIn(1, 65535)
        runCatching {
            val req = Request.Builder()
                .url("http://$h:$p/api/sim?en=${if (enabled) 1 else 0}")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
            }
        }
    }

    suspend fun uploadOtaFirmware(
        firmwareBytes: ByteArray,
        fileName: String,
        onProgress: (Int) -> Unit,
        host: String = currentHost,
        port: Int = currentPort
    ): Result<String> = withContext(Dispatchers.IO) {
        val h = host.trim().ifEmpty { currentHost }
        val p = port.coerceIn(1, 65535)
        runCatching {
            if (firmwareBytes.isEmpty()) error("Пустой файл прошивки")
            val otaClient = client.newBuilder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build()

            val fileBody = object : RequestBody() {
                override fun contentType() = "application/octet-stream".toMediaTypeOrNull()
                override fun contentLength(): Long = firmwareBytes.size.toLong()
                override fun writeTo(sink: BufferedSink) {
                    val total = firmwareBytes.size
                    val chunkSize = 8192
                    var offset = 0
                    var lastPct = -1
                    while (offset < total) {
                        val count = minOf(chunkSize, total - offset)
                        sink.write(firmwareBytes, offset, count)
                        offset += count
                        val pct = ((offset * 100L) / total).toInt().coerceIn(0, 100)
                        if (pct != lastPct) {
                            lastPct = pct
                            onProgress(pct)
                        }
                    }
                    sink.flush()
                }
            }

            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("firmware", fileName.ifBlank { "firmware.bin" }, fileBody)
                .build()

            val req = Request.Builder()
                .url("http://$h:$p/api/ota")
                .post(multipart)
                .build()

            otaClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("Ошибка OTA HTTP ${resp.code}: $bodyStr")
                }
                "OTA загружена (${firmwareBytes.size / 1024} КБ), ESP32 перезагружается"
            }
        }
    }

    private fun stopNsdDiscovery() {
        discoveryListener?.let { listener ->
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        discoveryListener = null
    }
}
