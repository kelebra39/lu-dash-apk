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
import com.example.connectivity.TelemetryLogger
import com.example.data.BackupSerializer
import com.example.data.SettingsRepository
import com.example.model.AppOrientationMode
import com.example.model.BrightnessMode
import com.example.model.BrightnessOutput
import com.example.model.DashboardLayoutMode
import com.example.model.DashboardSettings
import com.example.model.DiscoveredDevice
import com.example.model.DoubleTapAction
import com.example.model.Esp32DeviceInfo
import com.example.model.Esp32PinConfig
import com.example.model.Esp32RawTelemetry
import com.example.model.IgnitionPowerMode
import com.example.model.LogIntervalMode
import com.example.model.MainClusterTheme
import com.example.model.NightDimmerLevel
import com.example.model.PerformanceProfile
import com.example.model.SteeringAction
import com.example.model.TelemetryLogSample
import com.example.model.TelemetryParser
import com.example.model.TelemetrySource
import com.example.model.TripAutoPopupMode
import com.example.model.TripSummaryStats
import com.example.model.VehicleTelemetry
import com.example.model.WebLaunchTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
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
    private val telemetryLogger = TelemetryLogger(application)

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

    private val _selectedRightTab = MutableStateFlow(0)
    val selectedRightTab: StateFlow<Int> = _selectedRightTab.asStateFlow()

    private val _portraitRightPaneOpen = MutableStateFlow(false)
    val portraitRightPaneOpen: StateFlow<Boolean> = _portraitRightPaneOpen.asStateFlow()

    private val _settingsMenuOpen = MutableStateFlow(false)
    val settingsMenuOpen: StateFlow<Boolean> = _settingsMenuOpen.asStateFlow()

    private val _esp32RawSnapshot = MutableStateFlow<Esp32RawTelemetry?>(null)
    val esp32RawSnapshot: StateFlow<Esp32RawTelemetry?> = _esp32RawSnapshot.asStateFlow()

    private val _esp32DeviceInfo = MutableStateFlow<Esp32DeviceInfo?>(null)
    val esp32DeviceInfo: StateFlow<Esp32DeviceInfo?> = _esp32DeviceInfo.asStateFlow()

    private val _esp32CalStatus = MutableStateFlow<String?>(null)
    val esp32CalStatus: StateFlow<String?> = _esp32CalStatus.asStateFlow()

    private val _esp32CalBusy = MutableStateFlow(false)
    val esp32CalBusy: StateFlow<Boolean> = _esp32CalBusy.asStateFlow()

    private val _esp32OtaProgress = MutableStateFlow<Int?>(null)
    val esp32OtaProgress: StateFlow<Int?> = _esp32OtaProgress.asStateFlow()

    private val _esp32OtaStatus = MutableStateFlow<String?>(null)
    val esp32OtaStatus: StateFlow<String?> = _esp32OtaStatus.asStateFlow()

    private val _tripSummary = MutableStateFlow(TripSummaryStats())
    val tripSummary: StateFlow<TripSummaryStats> = _tripSummary.asStateFlow()

    private val _showTripSummaryDialog = MutableStateFlow(false)
    val showTripSummaryDialog: StateFlow<Boolean> = _showTripSummaryDialog.asStateFlow()

    private val _externalPowerConnected = MutableStateFlow(true)
    val externalPowerConnected: StateFlow<Boolean> = _externalPowerConnected.asStateFlow()

    private val _showStartupSplash = MutableStateFlow(true)
    val showStartupSplash: StateFlow<Boolean> = _showStartupSplash.asStateFlow()

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    private val _currentHourOfDay = MutableStateFlow(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))

    val logSamples: StateFlow<List<TelemetryLogSample>> = telemetryLogger.samples
    val phoneSensors: StateFlow<PhoneSensorData> = sensorProvider.sensorData
    val navState: StateFlow<NavigationState> = navProvider.state

    val brightnessOutput: StateFlow<BrightnessOutput> = combine(
        _settings,
        phoneSensors,
        _currentHourOfDay
    ) { s, sd, hour ->
        s.computeBrightnessOutput(sd.lux, sd.hasLightSensor, hour)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BrightnessOutput(-1f, -1, false, 0f, false)
    )

    private var testBenchJob: Job? = null
    private var bannerClearJob: Job? = null
    private var rawPollJob: Job? = null
    private var tripPopupDismissJob: Job? = null
    private var splashJob: Job? = null
    private var startupSplashHandled: Boolean = false
    private var lastRawEspPitch: Float = 0f
    private var lastRawEspRoll: Float = 0f
    private var lastHandledBtnSeq: Long = -1L
    private var menuOpenedFromWeb: Boolean = false
    private var lastOdoPacketMs: Long = 0L
    private var lastTripStatMs: Long = 0L
    private var pendingDistanceKm: Double = 0.0
    private var hasReceivedExternalPowerInit: Boolean = false
    private var wasIgnitionActive: Boolean = false
    private var testRearOverride: Boolean? = null
    private var testLockOverride: Boolean? = null
    private var testBrakeOverride: Boolean? = null
    private var testTurnLOverride: Boolean? = null
    private var testTurnROverride: Boolean? = null
    private var testHazardOverride: Boolean? = null
    private var testGearManualOverride: String? = null

    private val localWebServer = LocalWebDashboardServer(
        context = application,
        scope = viewModelScope,
        telemetryJsonProvider = { buildTelemetryJsonForWeb() },
        onSwitchToNativeRequest = { openMenuFromWeb() },
        onToggleSystemBars = { setHideSystemBars(!_settings.value.hideSystemBars) }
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

    init {
        viewModelScope.launch {
            delay(200L)
            localWebServer.start()
            sensorProvider.start()
            navProvider.startIfPermitted()
        }

        viewModelScope.launch {
            settingsRepo.settingsFlow.collectLatest { s ->
                val prev = _settings.value
                _settings.value = s
                _settingsLoaded.value = true
                if (!startupSplashHandled) {
                    startupSplashHandled = true
                    if (s.splashDurationSec <= 0) {
                        _showStartupSplash.value = false
                    } else {
                        splashJob?.cancel()
                        splashJob = viewModelScope.launch {
                            delay(s.splashDurationSec.coerceIn(1, 15) * 1000L)
                            _showStartupSplash.value = false
                        }
                    }
                }
                sensorProvider.restoreZeroReference(s.hasInclinometerZero, s.incZeroX, s.incZeroY, s.incZeroZ)
                if (prev.esp32Host != s.esp32Host || prev.esp32Port != s.esp32Port || prev.autoConnectWifi != s.autoConnectWifi) {
                    wifiClient.startWatching(s.esp32Host, s.esp32Port, s.autoConnectWifi)
                }
                if (!_testBenchActive.value) {
                    _telemetry.value = _telemetry.value.copy(odometerKm = s.odometerBaseKm + pendingDistanceKm)
                }
            }
        }

        // Update hour of day periodically for AUTO_TIME day/night brightness
        viewModelScope.launch {
            while (isActive) {
                _currentHourOfDay.value = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                delay(30_000L)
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
                        val updatedCur = cur.copy(
                            headingDeg = if (sd.hasCompassSensor) sd.headingDeg else cur.headingDeg,
                            pitchDeg = if (sd.hasCompassSensor) sd.pitchDeg else cur.pitchDeg,
                            rollDeg = if (sd.hasCompassSensor) sd.rollDeg else cur.rollDeg,
                            lateralG = if (sd.hasAccelSensor) sd.lateralG else cur.lateralG,
                            longitudinalG = if (sd.hasAccelSensor) sd.longitudinalG else cur.longitudinalG
                        )
                        _telemetry.value = updatedCur
                        // Still record peak Pitch/Roll/G-sensor into TripSummary from phone sensors!
                        val nowMs = System.currentTimeMillis()
                        val dtSec = if (lastTripStatMs > 0L) ((nowMs - lastTripStatMs) / 1000L).coerceIn(0L, 2L) else 0L
                        if (dtSec >= 1L) {
                            lastTripStatMs = nowMs
                            _tripSummary.value = _tripSummary.value.recordedWith(updatedCur, 0.0, dtSec)
                        } else if (lastTripStatMs == 0L) {
                            lastTripStatMs = nowMs
                        }
                    }
                }
            }
        }

        // Black-Box Telemetry Recorder loop (runs off the main thread to avoid flash I/O jank)
        viewModelScope.launch(Dispatchers.IO) {
            _settings.collectLatest { s ->
                val mode = s.logIntervalMode
                if (mode != LogIntervalMode.OFF) {
                    while (isActive) {
                        val t = _telemetry.value
                        if (t.dataSource != TelemetrySource.DISCONNECTED || navProvider.state.value.gpsSpeedKmh > 1) {
                            telemetryLogger.record(t)
                        }
                        delay(mode.intervalMs.coerceAtLeast(1000L))
                    }
                }
            }
        }

        // Watch ESP32 connection drop for ignition trip summary if configured for ESP32 mode
        viewModelScope.launch {
            combine(wifiClient.isConnected, bluetoothClient.isConnected, _settings, _externalPowerConnected) { wifi, bt, s, extPwr ->
                val active = when (s.ignitionPowerMode) {
                    IgnitionPowerMode.OFF -> true
                    IgnitionPowerMode.CHARGER -> extPwr
                    IgnitionPowerMode.ESP32 -> wifi || bt
                    IgnitionPowerMode.CHARGER_OR_ESP32 -> extPwr || wifi || bt
                }
                active to s
            }.collectLatest { (ignitionActive, s) ->
                if (wasIgnitionActive && !ignitionActive && s.ignitionPowerMode != IgnitionPowerMode.OFF) {
                    maybeTriggerAutoTripPopup(s.tripAutoPopupMode)
                }
                wasIgnitionActive = ignitionActive
            }
        }
    }

    fun buildTelemetryJsonForWeb(): String {
        val s = _settings.value
        val b = brightnessOutput.value
        return _telemetry.value.toJsonString(
            mainThemeIndex = s.mainClusterTheme.ordinal,
            rpmRedline = s.rpmRedline,
            tempWarningC = s.tempWarningC,
            oilPressureMinBar = s.oilPressureMinBar,
            fuelWarningPercent = s.fuelWarningPercent,
            voltageMinV = s.voltageMinV,
            voltageMaxV = s.voltageMaxV,
            speedLimitKmh = s.speedLimitAlertKmh,
            inclinometerStyle = s.inclinometerStyle,
            isNight = b.isNightActive,
            ecoMode = s.performanceProfile == PerformanceProfile.ECO_LEGACY
        )
    }

    fun shouldKeepScreenOn(): Boolean {
        val s = _settings.value
        return when (s.ignitionPowerMode) {
            IgnitionPowerMode.OFF -> true
            IgnitionPowerMode.CHARGER -> _externalPowerConnected.value
            IgnitionPowerMode.ESP32 -> wifiClient.isConnected.value || bluetoothClient.isConnected.value
            IgnitionPowerMode.CHARGER_OR_ESP32 ->
                _externalPowerConnected.value || wifiClient.isConnected.value || bluetoothClient.isConnected.value
        }
    }

    fun onExternalPowerChanged(connected: Boolean, fromStartup: Boolean = false) {
        val prev = _externalPowerConnected.value
        _externalPowerConnected.value = connected
        if (fromStartup || !hasReceivedExternalPowerInit) {
            hasReceivedExternalPowerInit = true
            return
        }
        if (prev && !connected) {
            val s = _settings.value
            if (s.ignitionPowerMode == IgnitionPowerMode.CHARGER || s.ignitionPowerMode == IgnitionPowerMode.CHARGER_OR_ESP32) {
                maybeTriggerAutoTripPopup(s.tripAutoPopupMode)
            }
        } else if (!prev && connected) {
            tripPopupDismissJob?.cancel()
            _showTripSummaryDialog.value = false
        }
    }

    private fun maybeTriggerAutoTripPopup(mode: TripAutoPopupMode) {
        if (mode == TripAutoPopupMode.OFF) return
        val stats = _tripSummary.value
        if (stats.elapsedSec < 5L && stats.distanceKm < 0.01 && stats.maxTotalG < 0.05f) return
        _showTripSummaryDialog.value = true
        tripPopupDismissJob?.cancel()
        val autoCloseMs = when (mode) {
            TripAutoPopupMode.SEC_8 -> 8_000L
            TripAutoPopupMode.SEC_15 -> 15_000L
            else -> 0L
        }
        if (autoCloseMs > 0L) {
            tripPopupDismissJob = viewModelScope.launch {
                delay(autoCloseMs)
                _showTripSummaryDialog.value = false
            }
        }
    }

    fun openTripSummaryDialog() {
        tripPopupDismissJob?.cancel()
        _showTripSummaryDialog.value = true
    }

    fun dismissTripSummary() {
        tripPopupDismissJob?.cancel()
        _showTripSummaryDialog.value = false
    }

    fun resetTripSummary() {
        _tripSummary.value = TripSummaryStats()
        viewModelScope.launch { settingsRepo.resetTripKm() }
        showTemporaryBanner("Итоги поездки сброшены")
    }

    fun setLiveRawPolling(enabled: Boolean) {
        if (!enabled) {
            rawPollJob?.cancel()
            rawPollJob = null
            return
        }
        if (rawPollJob?.isActive == true) return
        rawPollJob = viewModelScope.launch {
            while (isActive) {
                val s = _settings.value
                val raw = wifiClient.fetchRawSnapshot(s.esp32Host, s.esp32Port)
                if (raw != null) {
                    _esp32RawSnapshot.value = raw
                }
                delay(400L)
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
        val nowMs = System.currentTimeMillis()
        val correctedSpeedKmh = (parsed.speedKmh * s.effectiveSpeedMultiplier()).roundToInt().coerceIn(0, 220)
        var stepDistanceKm = 0.0
        if (lastOdoPacketMs > 0L && correctedSpeedKmh > 0) {
            val dtMs = (nowMs - lastOdoPacketMs).coerceIn(0L, 5000L)
            stepDistanceKm = correctedSpeedKmh * (dtMs / 3_600_000.0)
            pendingDistanceKm += stepDistanceKm
            if (pendingDistanceKm >= 0.05) {
                val toFlush = pendingDistanceKm
                pendingDistanceKm = 0.0
                viewModelScope.launch { settingsRepo.addDistanceKm(toFlush) }
            }
        }
        lastOdoPacketMs = nowMs

        val effectiveOdo = s.odometerBaseKm + pendingDistanceKm
        val trimmed = s.applyTelemetryCalibration(parsed)
        val calibrated = if (s.hasInclinometerZero) {
            trimmed.copy(
                odometerKm = effectiveOdo,
                pitchDeg = (parsed.pitchDeg - s.pitchZeroOffsetDeg).coerceIn(-45f, 45f),
                rollDeg = (parsed.rollDeg - s.rollZeroOffsetDeg).coerceIn(-45f, 45f)
            )
        } else {
            trimmed.copy(odometerKm = effectiveOdo)
        }
        _telemetry.value = calibrated

        // Update TripSummaryStats (including peak pitch/roll and G-sensor peaks)
        val dtSec = if (lastTripStatMs > 0L) ((nowMs - lastTripStatMs) / 1000L).coerceIn(0L, 5L) else 0L
        if (dtSec >= 1L) {
            lastTripStatMs = nowMs
            _tripSummary.value = _tripSummary.value.recordedWith(calibrated, stepDistanceKm, dtSec)
        } else {
            if (lastTripStatMs == 0L) lastTripStatMs = nowMs
            _tripSummary.value = _tripSummary.value.recordedWith(calibrated, stepDistanceKm, 0L)
        }

        // Detect new button press event from ESP32 stalk switch
        if (lastHandledBtnSeq < 0L) {
            lastHandledBtnSeq = calibrated.buttonEventSeq
        } else if (calibrated.buttonEventSeq > 0L && calibrated.buttonEventSeq != lastHandledBtnSeq) {
            lastHandledBtnSeq = calibrated.buttonEventSeq
            if (calibrated.lastButtonId in 1..6) {
                viewModelScope.launch {
                    triggerSteeringButton(calibrated.lastButtonId)
                }
            }
        }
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
        if (pendingDistanceKm > 0.001) {
            val toFlush = pendingDistanceKm
            pendingDistanceKm = 0.0
            viewModelScope.launch { settingsRepo.addDistanceKm(toFlush) }
        }
        lastOdoPacketMs = 0L
        if (!_testBenchActive.value) {
            _telemetry.value = VehicleTelemetry(
                odometerKm = _settings.value.odometerBaseKm,
                headingDeg = _telemetry.value.headingDeg
            )
        }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun setSelectedRightTab(tabIndex: Int) {
        _selectedRightTab.value = tabIndex.coerceIn(0, 4)
    }

    fun setPortraitRightPaneOpen(open: Boolean) {
        _portraitRightPaneOpen.value = open
    }

    fun setSettingsMenuOpen(open: Boolean) {
        if (!open) {
            menuOpenedFromWeb = false
            setLiveRawPolling(false)
        }
        _settingsMenuOpen.value = open
    }

    fun openMenuFromWeb() {
        menuOpenedFromWeb = true
        closeWebInterface()
        _settingsMenuOpen.value = true
    }

    fun handleDoubleTap(isLandscapeOrTablet: Boolean = true) {
        when (_settings.value.doubleTapAction) {
            DoubleTapAction.OFF -> Unit
            DoubleTapAction.MENU_TOGGLE -> {
                when {
                    _webSession.value.active -> openMenuFromWeb()
                    _settingsMenuOpen.value -> {
                        val returnToWeb = menuOpenedFromWeb
                        menuOpenedFromWeb = false
                        setSettingsMenuOpen(false)
                        if (returnToWeb) {
                            launchWebInterface()
                        }
                    }
                    else -> {
                        menuOpenedFromWeb = false
                        _settingsMenuOpen.value = true
                    }
                }
            }
            DoubleTapAction.WEB_TOGGLE -> {
                menuOpenedFromWeb = false
                if (_webSession.value.active) {
                    closeWebInterface()
                } else {
                    setSettingsMenuOpen(false)
                    launchWebInterface()
                }
            }
            DoubleTapAction.MAIN_CLUSTER -> {
                menuOpenedFromWeb = false
                when {
                    _webSession.value.active -> {
                        closeWebInterface()
                        setSettingsMenuOpen(false)
                        _portraitRightPaneOpen.value = false
                        setLayoutMode(DashboardLayoutMode.FULL_MAIN)
                    }
                    _settingsMenuOpen.value -> setSettingsMenuOpen(false)
                    else -> {
                        val curLayout = _settings.value.layoutMode
                        val inSplit = if (isLandscapeOrTablet) {
                            curLayout != DashboardLayoutMode.FULL_MAIN
                        } else {
                            curLayout == DashboardLayoutMode.SPLIT_DUAL || _portraitRightPaneOpen.value
                        }
                        if (inSplit) {
                            _portraitRightPaneOpen.value = false
                            setLayoutMode(DashboardLayoutMode.FULL_MAIN)
                        } else {
                            if (!isLandscapeOrTablet) {
                                _portraitRightPaneOpen.value = true
                            }
                            setLayoutMode(DashboardLayoutMode.SPLIT_DUAL)
                        }
                    }
                }
            }
        }
    }

    fun setButtonAction(buttonId: Int, action: SteeringAction) = viewModelScope.launch {
        settingsRepo.setButtonAction(buttonId, action)
    }

    fun setEsp32ButtonsAndInvMaskAndPush(chList: List<Int>, mvList: List<Int>, invMask: Int) {
        viewModelScope.launch {
            _esp32CalBusy.value = true
            settingsRepo.setEsp32ButtonsAndInvMask(chList, mvList, invMask)
            val updated = _settings.value.copy(
                esp32BtnCh = chList.take(6),
                esp32BtnMv = mvList.take(6),
                esp32InvMask = invMask.coerceIn(0, 255)
            )
            pushCalibrationToEsp32(updated, "Кнопки и полярность входов")
            _esp32CalBusy.value = false
        }
    }

    fun triggerSteeringButton(buttonId: Int) {
        val action = _settings.value.actionForButton(buttonId)
        showTemporaryBanner("Кнопка $buttonId: ${action.label}")
        when (action) {
            SteeringAction.MODE_SPEEDOMETER -> {
                closeWebInterface()
                setSettingsMenuOpen(false)
                _portraitRightPaneOpen.value = false
                setLayoutMode(DashboardLayoutMode.FULL_MAIN)
            }
            SteeringAction.MODE_INCLINOMETER -> openSubPage(0)
            SteeringAction.MODE_COMPASS -> openSubPage(1)
            SteeringAction.MODE_MAP -> openSubPage(2)
            SteeringAction.MODE_PLAYER -> openSubPage(3)
            SteeringAction.MODE_GMETER -> openSubPage(4)
            SteeringAction.MODE_COMMON_CYCLE -> cycleCommonModes()
            SteeringAction.MODE_WEB_TOGGLE -> {
                if (_webSession.value.active) closeWebInterface() else launchWebInterface()
            }
            SteeringAction.CYCLE_MAIN_THEME -> {
                val themes = MainClusterTheme.entries
                val next = themes[(_settings.value.mainClusterTheme.ordinal + 1) % themes.size]
                setMainClusterTheme(next)
            }
            SteeringAction.MEDIA_NEXT -> mediaController.nextTrack()
            SteeringAction.MEDIA_PREV -> mediaController.previousTrack()
            SteeringAction.MEDIA_PLAY_PAUSE -> mediaController.togglePlayPause()
            SteeringAction.MEDIA_VOL_UP -> mediaController.volumeUp()
            SteeringAction.MEDIA_VOL_DOWN -> mediaController.volumeDown()
            SteeringAction.INCLINOMETER_ZERO -> calibrateInclinometerZero()
        }
    }

    private fun openSubPage(tabIndex: Int) {
        closeWebInterface()
        setSettingsMenuOpen(false)
        _selectedRightTab.value = tabIndex.coerceIn(0, 4)
        _portraitRightPaneOpen.value = true
        if (_settings.value.layoutMode == DashboardLayoutMode.FULL_MAIN) {
            setLayoutMode(DashboardLayoutMode.SPLIT_DUAL)
        }
    }

    private fun cycleCommonModes() {
        if (_webSession.value.active) {
            closeWebInterface()
            setSettingsMenuOpen(false)
            _portraitRightPaneOpen.value = false
            setLayoutMode(DashboardLayoutMode.FULL_MAIN)
            return
        }
        if (_settingsMenuOpen.value) {
            setSettingsMenuOpen(false)
            return
        }
        val curLayout = _settings.value.layoutMode
        val curTab = _selectedRightTab.value
        val splitActive = curLayout == DashboardLayoutMode.SPLIT_DUAL ||
            (curLayout == DashboardLayoutMode.AUTO && _portraitRightPaneOpen.value)
        if (curLayout == DashboardLayoutMode.FULL_MAIN || (!splitActive && curTab == 0)) {
            openSubPage(0)
        } else if (curTab in 0..3) {
            openSubPage(curTab + 1)
        } else {
            _portraitRightPaneOpen.value = false
            setLayoutMode(DashboardLayoutMode.FULL_MAIN)
        }
    }

    private fun showTemporaryBanner(msg: String) {
        _statusBanner.value = msg
        bannerClearJob?.cancel()
        bannerClearJob = viewModelScope.launch {
            delay(2200)
            if (_statusBanner.value == msg) {
                _statusBanner.value = null
            }
        }
    }

    fun setAutoConnectWifi(v: Boolean) = viewModelScope.launch { settingsRepo.setAutoConnectWifi(v) }
    fun setAutoDiscoverBle(v: Boolean) = viewModelScope.launch { settingsRepo.setAutoDiscoverBle(v) }
    fun setAutoLaunchWeb(v: Boolean) = viewModelScope.launch { settingsRepo.setAutoLaunchWebOnConnect(v) }
    fun setPreferEsp32Web(v: Boolean) = viewModelScope.launch { settingsRepo.setPreferEsp32HostedWebUi(v) }
    fun setWebLaunchTarget(t: WebLaunchTarget) = viewModelScope.launch { settingsRepo.setWebLaunchTarget(t) }
    fun setLayoutMode(m: DashboardLayoutMode) = viewModelScope.launch { settingsRepo.setLayoutMode(m) }
    fun setMainClusterTheme(t: MainClusterTheme) = viewModelScope.launch { settingsRepo.setMainClusterTheme(t) }
    fun setDoubleTapAction(a: DoubleTapAction) = viewModelScope.launch { settingsRepo.setDoubleTapAction(a) }
    fun setOrientationMode(mode: AppOrientationMode) = viewModelScope.launch { settingsRepo.setOrientationMode(mode) }
    fun setSplashDurationSec(sec: Int) = viewModelScope.launch { settingsRepo.setSplashDurationSec(sec) }

    fun dismissStartupSplash() {
        splashJob?.cancel()
        _showStartupSplash.value = false
    }

    fun toggleScreenOrientation(isCurrentlyLandscape: Boolean) {
        val next = if (isCurrentlyLandscape) AppOrientationMode.PORTRAIT else AppOrientationMode.LANDSCAPE
        setOrientationMode(next)
    }

    fun setInclinometerStyle(style: Int) = viewModelScope.launch { settingsRepo.setInclinometerStyle(style) }
    fun setUsePhoneSensors(v: Boolean) = viewModelScope.launch { settingsRepo.setUsePhoneSensors(v) }
    fun setSelectedMapAppId(id: String) = viewModelScope.launch { settingsRepo.setSelectedMapAppId(id) }
    fun setHideSystemBars(hide: Boolean) = viewModelScope.launch { settingsRepo.setHideSystemBars(hide) }

    // Display, Brightness, Performance & Power
    fun setBrightnessMode(m: BrightnessMode) = viewModelScope.launch { settingsRepo.setBrightnessMode(m) }
    fun setNightDimmerLevel(l: NightDimmerLevel) = viewModelScope.launch { settingsRepo.setNightDimmerLevel(l) }
    fun setBrightnessBounds(minNightPct: Int, maxDayPct: Int, darkLux: Int) = viewModelScope.launch {
        settingsRepo.setBrightnessBounds(minNightPct, maxDayPct, darkLux)
    }
    fun setPerformanceProfile(p: PerformanceProfile) = viewModelScope.launch { settingsRepo.setPerformanceProfile(p) }
    fun setIgnitionPowerMode(m: IgnitionPowerMode) = viewModelScope.launch { settingsRepo.setIgnitionPowerMode(m) }
    fun setTripAutoPopupMode(m: TripAutoPopupMode) = viewModelScope.launch { settingsRepo.setTripAutoPopupMode(m) }
    fun setLogIntervalMode(m: LogIntervalMode) = viewModelScope.launch { settingsRepo.setLogIntervalMode(m) }

    fun setOdometerBaseKm(km: Double) {
        val clamped = km.coerceIn(0.0, 9_999_999.9)
        pendingDistanceKm = 0.0
        viewModelScope.launch { settingsRepo.setOdometerBaseKm(clamped) }
        _telemetry.value = _telemetry.value.copy(odometerKm = clamped)
        showTemporaryBanner("Одометр установлен: ${String.format(Locale.US, "%.1f", clamped)} км")
    }

    fun adjustOdometerKm(deltaKm: Double) {
        val next = (_settings.value.odometerBaseKm + pendingDistanceKm + deltaKm).coerceIn(0.0, 9_999_999.9)
        pendingDistanceKm = 0.0
        viewModelScope.launch { settingsRepo.setOdometerBaseKm(next) }
        _telemetry.value = _telemetry.value.copy(odometerKm = next)
    }

    fun resetTripKm() = viewModelScope.launch {
        settingsRepo.resetTripKm()
        showTemporaryBanner("Суточный пробег обнулён")
    }

    fun setWheelConfig(currentDiameterMm: Int, referenceDiameterMm: Int, speedCorrectionPct: Int) {
        viewModelScope.launch {
            settingsRepo.setWheelConfig(currentDiameterMm, referenceDiameterMm, speedCorrectionPct)
        }
    }

    fun setServiceConfig(intervalKm: Int, lastServiceOdoKm: Double) {
        viewModelScope.launch { settingsRepo.setServiceConfig(intervalKm, lastServiceOdoKm) }
    }

    fun setServiceNodeInterval(nodeIndex: Int, intervalKm: Int) {
        val s = _settings.value
        val lastKm = when (nodeIndex) {
            0 -> s.serviceEngineLastKm
            1 -> s.serviceGearboxLastKm
            2 -> s.serviceHubsLastKm
            else -> s.serviceGreaseLastKm
        }
        viewModelScope.launch { settingsRepo.setServiceNode(nodeIndex, intervalKm, lastKm) }
    }

    fun markServiceNodeDoneNow(nodeIndex: Int) {
        val s = _settings.value
        val curOdo = s.odometerBaseKm + pendingDistanceKm
        val intervalKm = when (nodeIndex) {
            0 -> s.serviceEngineIntervalKm
            1 -> s.serviceGearboxIntervalKm
            2 -> s.serviceHubsIntervalKm
            else -> s.serviceGreaseIntervalKm
        }
        viewModelScope.launch {
            settingsRepo.setServiceNode(nodeIndex, intervalKm, curOdo)
            if (nodeIndex == 0) {
                settingsRepo.setServiceConfig(intervalKm, curOdo)
            }
        }
        showTemporaryBanner("ТО узла отмечено на ${curOdo.toInt()} км")
    }

    fun markServiceDoneNow() {
        markServiceNodeDoneNow(0)
    }

    fun setVehicleSpecsAndAlerts(
        speedLimitAlertKmh: Int,
        rpmRedline: Int,
        fuelTankLiters: Int,
        fuelConsumptionLPer100Km: Float,
        tempWarningC: Int,
        oilPressureMinBar: Float,
        fuelWarningPercent: Int,
        voltageMinV: Float,
        voltageMaxV: Float
    ) {
        viewModelScope.launch {
            settingsRepo.setVehicleSpecsAndAlerts(
                speedLimitAlertKmh = speedLimitAlertKmh,
                rpmRedline = rpmRedline,
                fuelTankLiters = fuelTankLiters,
                fuelConsumptionLPer100Km = fuelConsumptionLPer100Km,
                tempWarningC = tempWarningC,
                oilPressureMinBar = oilPressureMinBar,
                fuelWarningPercent = fuelWarningPercent,
                voltageMinV = voltageMinV,
                voltageMaxV = voltageMaxV
            )
            showTemporaryBanner("Параметры и пороги ЛуАЗ сохранены")
        }
    }

    fun calibrateSpeedometerByReferenceSpeed(refSpeedKmh: Float, writeToEsp32: Boolean): Int? {
        val s = _settings.value
        val hz = _esp32RawSnapshot.value?.spdHz ?: 0f
        val newPpk = DashboardSettings.calculateSpdPulsesPerKm(
            spdHz = hz,
            referenceSpeedKmh = refSpeedKmh,
            fallbackCurPpk = s.esp32SpdPulsesPerKm,
            displayedSpeedKmh = _telemetry.value.speedKmh
        )
        if (newPpk == null) {
            _esp32CalStatus.value = "Для расчёта нужна скорость >= 3 км/ч (Гц от датчика или текущая скорость)"
            return null
        }
        val updated = s.copy(esp32SpdPulsesPerKm = newPpk)
        viewModelScope.launch {
            settingsRepo.setEsp32CalibrationAndTrims(updated)
            if (writeToEsp32) {
                pushCalibrationToEsp32(updated, "Спидометр ($newPpk имп/км)")
            } else {
                _esp32CalStatus.value = "Рассчитано $newPpk имп/км по эталону ${refSpeedKmh.roundToInt()} км/ч"
            }
        }
        return newPpk
    }

    fun readEsp32Calibration() {
        viewModelScope.launch {
            val s = _settings.value
            _esp32CalBusy.value = true
            _esp32CalStatus.value = "Опрос ESP32 (${s.esp32Host}:${s.esp32Port})..."
            val raw = wifiClient.fetchRawSnapshot(s.esp32Host, s.esp32Port)
            val cfg = wifiClient.fetchEsp32Config(s.esp32Host, s.esp32Port)
            val info = wifiClient.fetchEsp32Info(s.esp32Host, s.esp32Port)
            if (raw != null) {
                _esp32RawSnapshot.value = raw
            }
            if (info != null) {
                _esp32DeviceInfo.value = info
            }
            if (cfg != null) {
                val btnCh = (0 until 6).map { i ->
                    cfg["kch$i"]?.toDoubleOrNull()?.toInt()?.coerceIn(1, 2)
                        ?: s.esp32BtnCh.getOrNull(i) ?: (if (i < 3) 1 else 2)
                }
                val btnMv = (0 until 6).map { i ->
                    cfg["kmv$i"]?.toDoubleOrNull()?.toInt()?.coerceIn(0, 3300)
                        ?: s.esp32BtnMv.getOrNull(i) ?: 500
                }
                val f0 = cfg["fmv0"]?.toDoubleOrNull()?.toInt() ?: cfg["fempty"]?.toDoubleOrNull()?.toInt() ?: s.esp32FuelMvEmpty
                val f3 = cfg["fmv3"]?.toDoubleOrNull()?.toInt() ?: cfg["ffull"]?.toDoubleOrNull()?.toInt() ?: s.esp32FuelMvFull
                val otColdV = cfg["otmv0"]?.toDoubleOrNull()?.toInt() ?: cfg["otcoldv"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilTMvCold
                val otColdD = cfg["otdeg0"]?.toDoubleOrNull()?.toInt() ?: cfg["otcoldd"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilTColdDeg
                val otHotV = cfg["otmv3"]?.toDoubleOrNull()?.toInt() ?: cfg["othotv"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilTMvHot
                val otHotD = cfg["otdeg3"]?.toDoubleOrNull()?.toInt() ?: cfg["othotd"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilTHotDeg

                val updated = s.copy(
                    esp32RpmPulsesPerRev = cfg["rpmppr"]?.toFloatOrNull() ?: s.esp32RpmPulsesPerRev,
                    esp32SpdPulsesPerRev = cfg["spdppr"]?.toFloatOrNull() ?: s.esp32SpdPulsesPerRev,
                    esp32SpdPulsesPerKm = cfg["spdppk"]?.toDoubleOrNull()?.toInt() ?: s.esp32SpdPulsesPerKm,
                    esp32VoltDivRatio = cfg["vratio"]?.toFloatOrNull() ?: s.esp32VoltDivRatio,
                    esp32FuelMvEmpty = f0,
                    esp32FuelMv33 = cfg["fmv1"]?.toDoubleOrNull()?.toInt() ?: s.esp32FuelMv33,
                    esp32FuelMv66 = cfg["fmv2"]?.toDoubleOrNull()?.toInt() ?: s.esp32FuelMv66,
                    esp32FuelMvFull = f3,
                    esp32OilPMvZero = cfg["opzero"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilPMvZero,
                    esp32OilPMvMax = cfg["opmaxv"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilPMvMax,
                    esp32OilPMaxBar = cfg["opmaxb"]?.toFloatOrNull() ?: s.esp32OilPMaxBar,
                    esp32OilTMvCold = otColdV,
                    esp32OilTColdDeg = otColdD,
                    esp32OilTMvMid1 = cfg["otmv1"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilTMvMid1,
                    esp32OilTMid1Deg = cfg["otdeg1"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilTMid1Deg,
                    esp32OilTMvMid2 = cfg["otmv2"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilTMvMid2,
                    esp32OilTMid2Deg = cfg["otdeg2"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilTMid2Deg,
                    esp32OilTMvHot = otHotV,
                    esp32OilTHotDeg = otHotD,
                    esp32FuelSmoothSec = cfg["fuelavg"]?.toDoubleOrNull()?.toInt() ?: s.esp32FuelSmoothSec,
                    esp32OilSmoothSec = cfg["oilavg"]?.toDoubleOrNull()?.toInt() ?: s.esp32OilSmoothSec,
                    esp32InvMask = cfg["invmask"]?.toDoubleOrNull()?.toInt() ?: s.esp32InvMask,
                    esp32GearMode = cfg["gearmode"]?.toDoubleOrNull()?.toInt()?.coerceIn(0, 2) ?: s.esp32GearMode,
                    esp32GearInvMask = cfg["ginvmask"]?.toDoubleOrNull()?.toInt()?.coerceIn(0, 15) ?: s.esp32GearInvMask,
                    esp32RpmDebUs = cfg["rpmdebus"]?.toDoubleOrNull()?.toInt()?.coerceIn(200, 10_000) ?: s.esp32RpmDebUs,
                    esp32SpdDebUs = cfg["spddebus"]?.toDoubleOrNull()?.toInt()?.coerceIn(150, 10_000) ?: s.esp32SpdDebUs,
                    esp32RpmMinCutoff = cfg["rpmmin"]?.toDoubleOrNull()?.toInt()?.coerceIn(0, 600) ?: s.esp32RpmMinCutoff,
                    esp32TxIntervalMs = cfg["txms"]?.toDoubleOrNull()?.toInt()?.coerceIn(50, 500) ?: s.esp32TxIntervalMs,
                    esp32ApSsid = cfg["apssid"]?.takeIf { it.isNotBlank() } ?: s.esp32ApSsid,
                    esp32ApPass = cfg["appass"] ?: s.esp32ApPass,
                    esp32BleName = cfg["blename"]?.takeIf { it.isNotBlank() } ?: s.esp32BleName,
                    esp32BtnCh = btnCh,
                    esp32BtnMv = btnMv
                )
                settingsRepo.setEsp32CalibrationAndTrims(updated)
                val fwTag = info?.fw?.takeIf { it.isNotBlank() } ?: cfg["fw"].orEmpty()
                _esp32CalStatus.value = if (fwTag.isNotEmpty()) {
                    "Настройки считаны с ESP32 (прошивка v$fwTag)"
                } else {
                    "Калибровка, кнопки и входы считаны с ESP32"
                }
            } else if (raw != null) {
                _esp32CalStatus.value = "Считаны живые мВ/Гц (обновите прошивку для /api/config)"
            } else {
                _esp32CalStatus.value = "ESP32 недоступен по Wi-Fi (${s.esp32Host}:${s.esp32Port})"
            }
            _esp32CalBusy.value = false
        }
    }

    fun saveAndSendEsp32Calibration(updated: DashboardSettings) {
        viewModelScope.launch {
            _esp32CalBusy.value = true
            settingsRepo.setEsp32CalibrationAndTrims(updated)
            pushCalibrationToEsp32(updated, "Настройки ESP32")
            _esp32CalBusy.value = false
        }
    }

    fun saveEsp32PinConfig(pins: Esp32PinConfig) {
        viewModelScope.launch {
            settingsRepo.setEsp32PinConfig(pins)
            showTemporaryBanner("Распиновка для скетча ESP32 сохранена")
        }
    }

    fun rebootEsp32() {
        viewModelScope.launch {
            val s = _settings.value
            _esp32CalBusy.value = true
            val res = wifiClient.rebootEsp32(s.esp32Host, s.esp32Port)
            _esp32CalStatus.value = if (res.isSuccess) {
                "ESP32 перезагружается..."
            } else {
                "Не удалось перезагрузить ESP32 (${res.exceptionOrNull()?.message ?: "ошибка"})"
            }
            _esp32CalBusy.value = false
        }
    }

    fun factoryResetEsp32() {
        viewModelScope.launch {
            val s = _settings.value
            _esp32CalBusy.value = true
            val res = wifiClient.factoryResetEsp32(s.esp32Host, s.esp32Port)
            _esp32CalStatus.value = if (res.isSuccess) {
                "Настройки Flash ESP32 сброшены, перезагрузка..."
            } else {
                "Ошибка сброса ESP32 (${res.exceptionOrNull()?.message ?: "ошибка"})"
            }
            _esp32CalBusy.value = false
        }
    }

    fun setEsp32SimMode(enabled: Boolean) {
        viewModelScope.launch {
            val s = _settings.value
            val res = wifiClient.setEsp32SimMode(enabled, s.esp32Host, s.esp32Port)
            _esp32CalStatus.value = if (res.isSuccess) {
                if (enabled) "На ESP32 включена имитация датчиков" else "На ESP32 включены реальные датчики"
            } else {
                "ESP32 не ответила на команду симуляции"
            }
        }
    }

    fun uploadEsp32OtaFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val s = _settings.value
            _esp32OtaProgress.value = 0
            _esp32OtaStatus.value = "Чтение файла прошивки .bin..."
            val bytes = runCatching {
                app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes == null || bytes.isEmpty()) {
                _esp32OtaProgress.value = null
                _esp32OtaStatus.value = "Не удалось прочитать файл прошивки"
                return@launch
            }
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "firmware.bin"
            _esp32OtaStatus.value = "Загрузка OTA ($fileName, ${bytes.size / 1024} КБ)..."
            val res = wifiClient.uploadOtaFirmware(
                firmwareBytes = bytes,
                fileName = fileName,
                onProgress = { pct -> _esp32OtaProgress.value = pct },
                host = s.esp32Host,
                port = s.esp32Port
            )
            _esp32OtaProgress.value = null
            _esp32OtaStatus.value = res.fold(
                onSuccess = { msg ->
                    showTemporaryBanner("OTA прошивка загружена в ESP32!")
                    msg
                },
                onFailure = { err ->
                    "Ошибка OTA: ${err.message ?: "нет связи с ESP32"}"
                }
            )
        }
    }

    private suspend fun pushCalibrationToEsp32(updated: DashboardSettings, titlePrefix: String) {
        val params = updated.toEsp32CalibrationMap(
            includeOdometer = true,
            currentOdoKm = updated.odometerBaseKm + pendingDistanceKm
        )
        val wifiResult = wifiClient.saveCalibrationToEsp32(params, updated.esp32Host, updated.esp32Port)
        if (wifiResult.isSuccess) {
            _esp32CalStatus.value = "$titlePrefix сохранены и записаны во Flash ESP32 (Wi-Fi)"
            showTemporaryBanner("$titlePrefix записаны в ESP32")
        } else if (bluetoothClient.isConnected.value && bluetoothClient.sendCalibrationKeyValues(params)) {
            _esp32CalStatus.value = "$titlePrefix сохранены и отправлены в ESP32 по Bluetooth"
            showTemporaryBanner("$titlePrefix отправлены по Bluetooth")
        } else {
            _esp32CalStatus.value = "$titlePrefix сохранены в приложение (ESP32 офлайн)"
            showTemporaryBanner("Настройки сохранены в приложении")
        }
    }

    fun buildBackupJson(): String = BackupSerializer.exportToJson(_settings.value)

    fun importBackupJson(rawJson: String): Boolean {
        val restored = BackupSerializer.importFromJson(rawJson, _settings.value) ?: run {
            showTemporaryBanner("Ошибка чтения резервной копии JSON")
            return false
        }
        viewModelScope.launch {
            pendingDistanceKm = 0.0
            settingsRepo.restoreAllSettings(restored)
            _telemetry.value = _telemetry.value.copy(odometerKm = restored.odometerBaseKm)
            showTemporaryBanner("Резервная копия настроек и одометра восстановлена")
        }
        return true
    }

    fun buildCsvLogText(): String = telemetryLogger.buildCsvExportText()

    fun clearCsvLog() {
        telemetryLogger.clearLog()
        showTemporaryBanner("Лог телеметрии очищен")
    }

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
        showTemporaryBanner("Инклинометр обнулён (0°)")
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
        showTemporaryBanner("Калибровка инклинометра сброшена")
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

    private fun clearTestBenchOverrides() {
        testRearOverride = null
        testLockOverride = null
        testBrakeOverride = null
        testTurnLOverride = null
        testTurnROverride = null
        testHazardOverride = null
        testGearManualOverride = null
    }

    private fun startTestBench() {
        testBenchJob?.cancel()
        clearTestBenchOverrides()
        _testBenchActive.value = true
        testBenchJob = viewModelScope.launch {
            var tick = 0
            while (isActive) {
                val t = tick * 0.08f
                val s = _settings.value
                val phase = (tick / 35) % 6
                val (autoGear, baseSpd, baseRpm) = when (phase) {
                    0 -> Triple("L", 7, 1650)
                    1 -> Triple("1", 16, 2100)
                    2 -> Triple("2", 32, 2650)
                    3 -> Triple("3", 48, 3150)
                    4 -> Triple("4", 68, 3600)
                    else -> Triple("R", 9, 1500)
                }
                val activeGear = testGearManualOverride ?: autoGear
                val isCrawlerL = activeGear == "L"
                val rawSpd = when (activeGear) {
                    "L" -> (7 + 2 * sin(t * 0.7f)).roundToInt().coerceIn(3, 12)
                    "1" -> (16 + 4 * sin(t * 0.7f)).roundToInt().coerceIn(10, 22)
                    "2" -> (32 + 5 * sin(t * 0.7f)).roundToInt().coerceIn(24, 40)
                    "3" -> (48 + 6 * sin(t * 0.7f)).roundToInt().coerceIn(40, 58)
                    "4" -> (68 + 8 * sin(t * 0.7f)).roundToInt().coerceIn(58, 82)
                    "R" -> (9 + 2 * sin(t * 0.7f)).roundToInt().coerceIn(4, 14)
                    else -> baseSpd
                }
                val spd = (rawSpd * s.effectiveSpeedMultiplier()).roundToInt().coerceIn(0, 220)
                val rpm = (baseRpm + 350 * sin(t * 0.7f) + 180 * cos(t * 1.4f)).roundToInt().coerceIn(850, 5800)
                val sample = VehicleTelemetry(
                    speedKmh = spd,
                    rpm = rpm,
                    gear = activeGear,
                    odometerKm = s.odometerBaseKm + tick * 0.002 * s.effectiveSpeedMultiplier(),
                    voltage = 14.1f + 0.15f * sin(t * 0.5f),
                    fuelPercent = 58,
                    oilPressureBar = (3.4f + 0.6f * sin(t * 0.7f)).coerceIn(1.2f, 5.5f),
                    oilTempC = (88 + 4 * sin(t * 0.2f)).toInt(),
                    rearAxleEngaged = testRearOverride ?: ((tick / 80) % 2 == 0),
                    diffLockEngaged = testLockOverride ?: ((tick / 60) % 2 == 1),
                    lowGearEngaged = isCrawlerL,
                    brakesEngaged = testBrakeOverride ?: ((tick % 80) in 65..76),
                    leftTurnSignal = testTurnLOverride ?: ((tick % 100) in 0..40),
                    rightTurnSignal = testTurnROverride ?: ((tick % 100) in 50..85),
                    hazardLights = testHazardOverride ?: false,
                    pitchDeg = 7f * sin(t * 0.5f),
                    rollDeg = -4f + 6f * cos(t * 0.4f),
                    headingDeg = (215f + 25f * sin(t * 0.2f) + 360f) % 360f,
                    lateralG = 0.28f * cos(t * 0.8f),
                    longitudinalG = 0.22f * sin(t * 0.7f),
                    dataSource = TelemetrySource.TEST_BENCH,
                    lastPacketMs = System.currentTimeMillis()
                )
                _telemetry.value = sample
                if (tick % 12 == 0) {
                    _tripSummary.value = _tripSummary.value.recordedWith(sample, 0.02, 1L)
                }
                tick++
                delay(80)
            }
        }
    }

    private fun stopTestBench() {
        testBenchJob?.cancel()
        testBenchJob = null
        clearTestBenchOverrides()
        _testBenchActive.value = false
        if (!wifiClient.isConnected.value && !bluetoothClient.isConnected.value) {
            _telemetry.value = VehicleTelemetry(odometerKm = _settings.value.odometerBaseKm + pendingDistanceKm)
        }
    }

    fun toggleTestFlag(flag: String) {
        if (!_testBenchActive.value) return
        val cur = _telemetry.value
        val gearOrder = listOf("L", "1", "2", "3", "4", "R")
        _telemetry.value = when (flag) {
            "rear" -> {
                val next = !cur.rearAxleEngaged
                testRearOverride = next
                cur.copy(rearAxleEngaged = next)
            }
            "lock" -> {
                val next = !cur.diffLockEngaged
                testLockOverride = next
                cur.copy(diffLockEngaged = next)
            }
            "low" -> {
                val nextLow = !cur.isLowCrawlerActive()
                val nextGear = if (nextLow) "L" else "1"
                testGearManualOverride = nextGear
                cur.copy(lowGearEngaged = nextLow, gear = nextGear)
            }
            "gear" -> {
                val curGear = cur.effectiveGearText()
                val idx = gearOrder.indexOf(curGear)
                val nextGear = gearOrder[(idx + 1) % gearOrder.size]
                testGearManualOverride = nextGear
                cur.copy(gear = nextGear, lowGearEngaged = (nextGear == "L"))
            }
            "brake" -> {
                val next = !cur.brakesEngaged
                testBrakeOverride = next
                cur.copy(brakesEngaged = next)
            }
            "turnL" -> {
                val next = !cur.leftTurnSignal
                testTurnLOverride = next
                cur.copy(leftTurnSignal = next)
            }
            "turnR" -> {
                val next = !cur.rightTurnSignal
                testTurnROverride = next
                cur.copy(rightTurnSignal = next)
            }
            "haz" -> {
                val next = !cur.hazardLights
                testHazardOverride = next
                cur.copy(hazardLights = next)
            }
            else -> cur
        }
    }

    override fun onCleared() {
        super.onCleared()
        testBenchJob?.cancel()
        rawPollJob?.cancel()
        tripPopupDismissJob?.cancel()
        wifiClient.stopAll()
        bluetoothClient.disconnect()
        sensorProvider.stop()
        navProvider.stop()
        localWebServer.stop()
    }
}
