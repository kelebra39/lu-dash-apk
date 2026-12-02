package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.connectivity.Esp32BluetoothClient
import com.example.connectivity.Esp32WifiClient
import com.example.connectivity.LocalWebDashboardServer
import com.example.connectivity.MediaPlaybackController
import com.example.connectivity.NavigationLocationProvider
import com.example.connectivity.NavigationState
import com.example.connectivity.PhoneSensorData
import com.example.connectivity.PhoneSensorProvider
import com.example.data.SettingsRepository
import com.example.model.DashboardLayoutMode
import com.example.model.DashboardSettings
import com.example.model.DiscoveredDevice
import com.example.model.TelemetryParser
import com.example.model.TelemetrySource
import com.example.model.VehicleTelemetry
import com.example.model.WebLaunchTarget
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class WebInterfaceSession(
    val active: Boolean = false,
    val url: String = "",
    val title: String = "Web-панель ЛуАЗ-969М"
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val sensorProvider = PhoneSensorProvider(application)
    val navProvider = NavigationLocationProvider(application)
    val mediaController = MediaPlaybackController(application)

    private val _settings = MutableStateFlow(DashboardSettings())
    val settings: StateFlow<DashboardSettings> = _settings.asStateFlow()

    private val _telemetry = MutableStateFlow(VehicleTelemetry())
    val telemetry: StateFlow<VehicleTelemetry> = _telemetry.asStateFlow()

    private val _webSession = MutableStateFlow(WebInterfaceSession())
    val webSession: StateFlow<WebInterfaceSession> = _webSession.asStateFlow()

    private val _testBenchActive = MutableStateFlow(false)
    val testBenchActive: StateFlow<Boolean> = _testBenchActive.asStateFlow()

    private val _externalBrowserEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val externalBrowserEvent: SharedFlow<String> = _externalBrowserEvent.asSharedFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var testBenchJob: Job? = null
    private var lastRawEspPitch: Float = 0f
    private var lastRawEspRoll: Float = 0f

    private val localWebServer = LocalWebDashboardServer(
        context = application,
        scope = viewModelScope,
        telemetryJsonProvider = { _telemetry.value.toJsonString() },
        onSwitchToNativeRequest = {
            _webSession.value = _webSession.value.copy(active = false)
        },
        onToggleSystemBars = {
            setHideSystemBars(!_settings.value.hideSystemBars)
        }
    )

    val wifiClient = Esp32WifiClient(
        context = application,
        scope = viewModelScope,
        onTelemetryPayload = { raw, host ->
            handleIncomingTelemetry(raw, TelemetrySource.ESP32_WIFI, host)
        },
        onEsp32Detected = { device, esp32Url ->
            handleDeviceDetected(device, esp32Url)
        }
    )

    val bluetoothClient = Esp32BluetoothClient(
        context = application,
        scope = viewModelScope,
        onTelemetryPayload = { raw, source ->
            handleIncomingTelemetry(raw, source, "")
        },
        onEsp32Detected = { device ->
            handleDeviceDetected(device, null)
        }
    )

    val wifiConnected: StateFlow<Boolean> = wifiClient.isConnected
    val wifiStatus: StateFlow<String> = wifiClient.statusText
    val wifiDevices: StateFlow<List<DiscoveredDevice>> = wifiClient.discoveredDevices
    val btConnected: StateFlow<Boolean> = bluetoothClient.isConnected
    val btScanning: StateFlow<Boolean> = bluetoothClient.isScanning
    val btStatus: StateFlow<String> = bluetoothClient.statusText
    val btDevices: StateFlow<List<DiscoveredDevice>> = bluetoothClient.devices
    val phoneSensors: StateFlow<PhoneSensorData> = sensorProvider.sensorData
    val navState: StateFlow<NavigationState> = navProvider.state

    init {
        localWebServer.start()
        sensorProvider.start()
        navProvider.startIfPermitted()

        viewModelScope.launch {
            settingsRepo.settingsFlow.collectLatest { s ->
                val prev = _settings.value
                _settings.value = s
                sensorProvider.restoreZeroReference(s.hasInclinometerZero, s.incZeroX, s.incZeroY, s.incZeroZ)
                if (prev.esp32Host != s.esp32Host || prev.esp32Port != s.esp32Port || prev.autoConnectWifi != s.autoConnectWifi) {
                    wifiClient.startWatching(s.esp32Host, s.esp32Port, s.autoConnectWifi)
                }
            }
        }

        // Merge phone compass/accel when ESP32 hasn't provided live values and user enabled phone sensors
        viewModelScope.launch {
            sensorProvider.sensorData.collectLatest { sd ->
                if (_settings.value.usePhoneSensors && !_testBenchActive.value) {
                    val cur = _telemetry.value
                    val hasRecentEsp = cur.dataSource != TelemetrySource.DISCONNECTED &&
                        (System.currentTimeMillis() - cur.lastPacketMs) < 3000
                    if (!hasRecentEsp) {
                        _telemetry.value = cur.copy(
                            headingDeg = if (sd.hasCompassSensor) sd.headingDeg else cur.headingDeg,
                            pitchDeg = if (sd.hasCompassSensor) sd.pitchDeg else cur.pitchDeg,
                            rollDeg = if (sd.hasCompassSensor) sd.rollDeg else cur.rollDeg,
                            lateralG = if (sd.hasAccelSensor) sd.lateralG else cur.lateralG,
                            longitudinalG = if (sd.hasAccelSensor) sd.longitudinalG else cur.longitudinalG
                        )
                    }
                }
            }
        }
    }

    private fun handleIncomingTelemetry(raw: String, source: TelemetrySource, host: String) {
        if (_testBenchActive.value) {
            stopTestBench()
        }
        val parsed = TelemetryParser.parse(raw, _telemetry.value, source, host) ?: return
        lastRawEspPitch = parsed.pitchDeg
        lastRawEspRoll = parsed.rollDeg
        val s = _settings.value
        val calibrated = if (s.hasInclinometerZero) {
            parsed.copy(
                pitchDeg = (parsed.pitchDeg - s.pitchZeroOffsetDeg).coerceIn(-45f, 45f),
                rollDeg = (parsed.rollDeg - s.rollZeroOffsetDeg).coerceIn(-45f, 45f)
            )
        } else {
            parsed
        }
        _telemetry.value = calibrated
    }

    private fun handleDeviceDetected(device: DiscoveredDevice, esp32OwnUrl: String?) {
        _statusBanner.value = "Обнаружен ${device.name} (${device.transport})"
        val s = _settings.value
        if (s.autoLaunchWebOnConnect) {
            val targetUrl = if (s.preferEsp32HostedWebUi && !esp32OwnUrl.isNullOrBlank() && wifiClient.esp32HasOwnWebUi.value) {
                esp32OwnUrl
            } else {
                localWebServer.getUrl()
            }
            launchWebInterface(targetUrl, device.name)
        }
    }

    fun launchWebInterface(customUrl: String? = null, title: String = "Web-панель ЛуАЗ-969М") {
        val s = _settings.value
        val url = customUrl ?: if (s.preferEsp32HostedWebUi && wifiClient.esp32HasOwnWebUi.value) {
            "http://${s.esp32Host}:${s.esp32Port}/"
        } else {
            localWebServer.getUrl()
        }
        if (s.webLaunchTarget == WebLaunchTarget.EXTERNAL_BROWSER) {
            _externalBrowserEvent.tryEmit(url)
        } else {
            _webSession.value = WebInterfaceSession(active = true, url = url, title = title)
        }
    }

    fun closeWebInterface() {
        _webSession.value = _webSession.value.copy(active = false)
    }

    fun openUrlInExternalBrowser(url: String) {
        val ctx = getApplication<Application>()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }
    }

    fun getLocalWebUrl(): String = localWebServer.getUrl()

    fun connectWifi(host: String, port: Int) {
        viewModelScope.launch {
            settingsRepo.updateHostAndPort(host, port)
            wifiClient.connect(host.trim(), port)
        }
    }

    fun startBleDiscovery() {
        bluetoothClient.startBleScan(autoConnectMatches = _settings.value.autoDiscoverBle)
    }

    fun connectBluetoothDevice(device: DiscoveredDevice) {
        viewModelScope.launch { settingsRepo.setLastBtAddress(device.address) }
        bluetoothClient.connectDevice(device)
    }

    fun disconnectAll() {
        wifiClient.disconnect()
        bluetoothClient.disconnect()
        if (!_testBenchActive.value) {
            _telemetry.value = VehicleTelemetry(
                headingDeg = _telemetry.value.headingDeg
            )
        }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    // Settings updates
    fun setAutoConnectWifi(v: Boolean) = viewModelScope.launch { settingsRepo.setAutoConnectWifi(v) }
    fun setAutoDiscoverBle(v: Boolean) = viewModelScope.launch { settingsRepo.setAutoDiscoverBle(v) }
    fun setAutoLaunchWeb(v: Boolean) = viewModelScope.launch { settingsRepo.setAutoLaunchWebOnConnect(v) }
    fun setPreferEsp32Web(v: Boolean) = viewModelScope.launch { settingsRepo.setPreferEsp32HostedWebUi(v) }
    fun setWebLaunchTarget(t: WebLaunchTarget) = viewModelScope.launch { settingsRepo.setWebLaunchTarget(t) }
    fun setLayoutMode(m: DashboardLayoutMode) = viewModelScope.launch { settingsRepo.setLayoutMode(m) }
    fun setInclinometerStyle(style: Int) = viewModelScope.launch { settingsRepo.setInclinometerStyle(style) }
    fun setUsePhoneSensors(v: Boolean) = viewModelScope.launch { settingsRepo.setUsePhoneSensors(v) }
    fun setSelectedMapAppId(id: String) = viewModelScope.launch { settingsRepo.setSelectedMapAppId(id) }
    fun setHideSystemBars(hide: Boolean) = viewModelScope.launch { settingsRepo.setHideSystemBars(hide) }

    fun calibrateInclinometerZero() {
        val vec = sensorProvider.captureZeroReference()
        val pOff = lastRawEspPitch
        val rOff = lastRawEspRoll
        viewModelScope.launch {
            settingsRepo.saveInclinometerCalibration(
                hasZero = true,
                zeroX = vec[0],
                zeroY = vec[1],
                zeroZ = vec[2],
                pitchOffset = pOff,
                rollOffset = rOff
            )
        }
        _telemetry.value = _telemetry.value.copy(pitchDeg = 0f, rollDeg = 0f)
        _statusBanner.value = "Инклинометр обнулён (текущее положение = 0°)"
    }

    fun resetInclinometerCalibration() {
        sensorProvider.clearZeroReference()
        viewModelScope.launch {
            settingsRepo.saveInclinometerCalibration(
                hasZero = false,
                zeroX = 0f,
                zeroY = 0f,
                zeroZ = 1f,
                pitchOffset = 0f,
                rollOffset = 0f
            )
        }
        _statusBanner.value = "Калибровка инклинометра сброшена"
    }

    fun parseCustomMaps(serialized: String): List<com.example.connectivity.MapAppEntry> {
        if (serialized.isBlank()) return emptyList()
        return serialized.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 4) return@mapNotNull null
            com.example.connectivity.MapAppEntry(
                id = parts[0],
                label = parts[1],
                packageName = parts[2].ifBlank { null },
                webUrl = parts[3].ifBlank { null }
            )
        }
    }

    fun addCustomMapEntry(entry: com.example.connectivity.MapAppEntry) {
        viewModelScope.launch {
            val current = parseCustomMaps(_settings.value.customMapsSerialized).toMutableList()
            if (current.none { it.id == entry.id }) {
                current.add(entry)
                settingsRepo.setCustomMapsSerialized(serializeCustomMaps(current))
            }
        }
    }

    fun removeCustomMapEntry(id: String) {
        viewModelScope.launch {
            val current = parseCustomMaps(_settings.value.customMapsSerialized).filterNot { it.id == id }
            settingsRepo.setCustomMapsSerialized(serializeCustomMaps(current))
        }
    }

    private fun serializeCustomMaps(list: List<com.example.connectivity.MapAppEntry>): String {
        return list.joinToString("\n") { e ->
            listOf(
                e.id.replace("|", ""),
                e.label.replace("|", ""),
                (e.packageName ?: "").replace("|", ""),
                (e.webUrl ?: "").replace("|", "")
            ).joinToString("|")
        }
    }

    // Interactive Test Bench (explicitly badged as TEST BENCH) so users can test every gauge without ESP32
    fun toggleTestBench() {
        if (_testBenchActive.value) stopTestBench() else startTestBench()
    }

    private fun startTestBench() {
        testBenchJob?.cancel()
        _testBenchActive.value = true
        testBenchJob = viewModelScope.launch {
            var tick = 0
            while (isActive) {
                val t = tick * 0.08f
                val spd = (46 + 22 * sin(t * 0.7f)).toInt().coerceIn(0, 110)
                val rpm = (2600 + 1800 * sin(t * 0.7f) + 600 * cos(t * 1.4f)).toInt().coerceIn(850, 5800)
                val gear = when {
                    spd < 15 -> "1"
                    spd < 35 -> "2"
                    spd < 60 -> "3"
                    else -> "4"
                }
                _telemetry.value = VehicleTelemetry(
                    speedKmh = spd,
                    rpm = rpm,
                    gear = gear,
                    odometerKm = 12345.6 + tick * 0.002,
                    voltage = 14.1f + 0.15f * sin(t * 0.5f),
                    fuelPercent = 58,
                    oilPressureBar = (3.4f + 0.6f * sin(t * 0.7f)).coerceIn(1.2f, 5.5f),
                    oilTempC = (88 + 4 * sin(t * 0.2f)).toInt(),
                    rearAxleEngaged = true,
                    diffLockEngaged = (tick / 60) % 2 == 1,
                    lowGearEngaged = true,
                    brakesEngaged = (tick % 80) in 65..76,
                    leftTurnSignal = (tick % 100) in 0..40,
                    rightTurnSignal = (tick % 100) in 50..85,
                    hazardLights = false,
                    pitchDeg = 7f * sin(t * 0.5f),
                    rollDeg = -4f + 6f * cos(t * 0.4f),
                    headingDeg = (215f + 25f * sin(t * 0.2f) + 360f) % 360f,
                    lateralG = 0.28f * cos(t * 0.8f),
                    longitudinalG = 0.22f * sin(t * 0.7f),
                    dataSource = TelemetrySource.TEST_BENCH,
                    lastPacketMs = System.currentTimeMillis()
                )
                tick++
                delay(80)
            }
        }
    }

    private fun stopTestBench() {
        testBenchJob?.cancel()
        testBenchJob = null
        _testBenchActive.value = false
        if (!wifiClient.isConnected.value && !bluetoothClient.isConnected.value) {
            _telemetry.value = VehicleTelemetry()
        }
    }

    fun toggleTestFlag(flag: String) {
        if (!_testBenchActive.value) return
        val cur = _telemetry.value
        _telemetry.value = when (flag) {
            "rear" -> cur.copy(rearAxleEngaged = !cur.rearAxleEngaged)
            "lock" -> cur.copy(diffLockEngaged = !cur.diffLockEngaged)
            "low" -> cur.copy(lowGearEngaged = !cur.lowGearEngaged)
            "brake" -> cur.copy(brakesEngaged = !cur.brakesEngaged)
            "turnL" -> cur.copy(leftTurnSignal = !cur.leftTurnSignal)
            "turnR" -> cur.copy(rightTurnSignal = !cur.rightTurnSignal)
            "haz" -> cur.copy(hazardLights = !cur.hazardLights)
            else -> cur
        }
    }

    override fun onCleared() {
        super.onCleared()
        testBenchJob?.cancel()
        wifiClient.stopAll()
        bluetoothClient.disconnect()
        sensorProvider.stop()
        navProvider.stop()
        localWebServer.stop()
    }
}
