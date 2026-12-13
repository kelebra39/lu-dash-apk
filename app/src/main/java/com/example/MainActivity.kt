package com.example

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppOrientationMode
import com.example.ui.DashboardViewModel
import com.example.ui.components.TripSummaryDialog
import com.example.ui.screens.MainClusterScreen
import com.example.ui.screens.WebDashboardScreen
import com.example.ui.theme.LuazDashboardTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {

    private val viewModel: DashboardViewModel by viewModels()
    private var shouldHideSystemBars: Boolean = true
    private var rehideSystemUiRunnable: Runnable? = null

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED -> viewModel.onExternalPowerChanged(true)
                Intent.ACTION_POWER_DISCONNECTED -> viewModel.onExternalPowerChanged(false)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        viewModel.onExternalPowerChanged(plugged != 0, fromStartup = true)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, powerReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStop() {
        runCatching { unregisterReceiver(powerReceiver) }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        applySystemBarsMode(shouldHideSystemBars)
        scheduleApplySystemBars(shouldHideSystemBars, delayMs = 150L)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && shouldHideSystemBars) {
            applySystemBarsMode(true)
            scheduleApplySystemBars(true, delayMs = 120L)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applySystemBarsMode(shouldHideSystemBars)
        scheduleApplySystemBars(shouldHideSystemBars, delayMs = 150L)
    }

    override fun onDestroy() {
        rehideSystemUiRunnable?.let { window.decorView.removeCallbacks(it) }
        rehideSystemUiRunnable = null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            @Suppress("DEPRECATION")
            window.decorView.setOnSystemUiVisibilityChangeListener(null)
        }
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applySystemBarsMode(shouldHideSystemBars)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            @Suppress("DEPRECATION")
            window.decorView.setOnSystemUiVisibilityChangeListener { visibility ->
                if (shouldHideSystemBars && (visibility and View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) == 0) {
                    scheduleApplySystemBars(hide = true, delayMs = 400L)
                }
            }
        }

        setContent {
            LuazDashboardTheme {
                val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val webSession by viewModel.webSession.collectAsStateWithLifecycle()
                val wifiConnected by viewModel.wifiConnected.collectAsStateWithLifecycle()
                val wifiStatus by viewModel.wifiStatus.collectAsStateWithLifecycle()
                val wifiDevices by viewModel.wifiDevices.collectAsStateWithLifecycle()
                val btConnected by viewModel.btConnected.collectAsStateWithLifecycle()
                val btScanning by viewModel.btScanning.collectAsStateWithLifecycle()
                val btStatus by viewModel.btStatus.collectAsStateWithLifecycle()
                val btDevices by viewModel.btDevices.collectAsStateWithLifecycle()
                val navState by viewModel.navState.collectAsStateWithLifecycle()
                val phoneSensors by viewModel.phoneSensors.collectAsStateWithLifecycle()
                val brightnessOutput by viewModel.brightnessOutput.collectAsStateWithLifecycle()
                val tripSummary by viewModel.tripSummary.collectAsStateWithLifecycle()
                val logSamples by viewModel.logSamples.collectAsStateWithLifecycle()
                val showTripSummaryDialog by viewModel.showTripSummaryDialog.collectAsStateWithLifecycle()
                val externalPowerConnected by viewModel.externalPowerConnected.collectAsStateWithLifecycle()
                val testBenchActive by viewModel.testBenchActive.collectAsStateWithLifecycle()
                val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
                val selectedRightTab by viewModel.selectedRightTab.collectAsStateWithLifecycle()
                val portraitRightPaneOpen by viewModel.portraitRightPaneOpen.collectAsStateWithLifecycle()
                val settingsMenuOpen by viewModel.settingsMenuOpen.collectAsStateWithLifecycle()
                val esp32RawSnapshot by viewModel.esp32RawSnapshot.collectAsStateWithLifecycle()
                val esp32DeviceInfo by viewModel.esp32DeviceInfo.collectAsStateWithLifecycle()
                val esp32CalStatus by viewModel.esp32CalStatus.collectAsStateWithLifecycle()
                val esp32CalBusy by viewModel.esp32CalBusy.collectAsStateWithLifecycle()
                val esp32OtaProgress by viewModel.esp32OtaProgress.collectAsStateWithLifecycle()
                val esp32OtaStatus by viewModel.esp32OtaStatus.collectAsStateWithLifecycle()
                val showStartupSplash by viewModel.showStartupSplash.collectAsStateWithLifecycle()
                val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()

                var firstFrameDrawn by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    withFrameNanos { }
                    firstFrameDrawn = true
                }

                LaunchedEffect(showStartupSplash) {
                    if (!showStartupSplash) {
                        window.setBackgroundDrawable(ColorDrawable(0xFF0A0B0D.toInt()))
                    }
                }

                val configuration = LocalConfiguration.current
                val isCurrentlyLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

                LaunchedEffect(settings.orientationMode) {
                    requestedOrientation = when (settings.orientationMode) {
                        AppOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        AppOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        AppOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    }
                }

                LaunchedEffect(
                    settings.hideSystemBars,
                    settings.layoutMode,
                    webSession.active,
                    showStartupSplash,
                    settingsMenuOpen
                ) {
                    val hide = settings.hideSystemBars || showStartupSplash
                    applySystemBarsMode(hide)
                    scheduleApplySystemBars(hide, delayMs = 80L)
                }

                LaunchedEffect(brightnessOutput.screenBrightnessFloat) {
                    val lp = window.attributes
                    if (lp.screenBrightness != brightnessOutput.screenBrightnessFloat) {
                        lp.screenBrightness = brightnessOutput.screenBrightnessFloat
                        window.attributes = lp
                        if (shouldHideSystemBars) {
                            applySystemBarsMode(true)
                        }
                    }
                }

                LaunchedEffect(settings.ignitionPowerMode, externalPowerConnected, wifiConnected, btConnected) {
                    if (viewModel.shouldKeepScreenOn()) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    if (shouldHideSystemBars) {
                        applySystemBarsMode(true)
                    }
                }

                val customMaps = remember(settings.customMapsSerialized) {
                    viewModel.parseCustomMaps(settings.customMapsSerialized)
                }

                val blePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { grants ->
                    if (grants.values.any { it }) {
                        viewModel.startBleDiscovery()
                    }
                }

                val locationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { grants ->
                    if (grants.values.any { it }) {
                        viewModel.navProvider.startIfPermitted()
                    }
                }

                val exportJsonLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) {
                        val ok = runCatching {
                            contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(viewModel.buildBackupJson().toByteArray(Charsets.UTF_8))
                            }
                        }.isSuccess
                        Toast.makeText(
                            this@MainActivity,
                            if (ok) "Резервная копия JSON сохранена" else "Ошибка сохранения JSON",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                val importJsonLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        val text = runCatching {
                            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        }.getOrNull()
                        if (!text.isNullOrBlank()) {
                            viewModel.importBackupJson(text)
                        } else {
                            Toast.makeText(this@MainActivity, "Не удалось прочитать файл", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                val exportCsvLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("text/csv")
                ) { uri ->
                    if (uri != null) {
                        val ok = runCatching {
                            contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(viewModel.buildCsvLogText().toByteArray(Charsets.UTF_8))
                            }
                        }.isSuccess
                        Toast.makeText(
                            this@MainActivity,
                            if (ok) "Лог CSV экспортирован" else "Ошибка экспорта CSV",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                val openOtaBinLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        viewModel.uploadEsp32OtaFromUri(uri)
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.externalBrowserEvent.collectLatest { url ->
                        viewModel.openUrlInExternalBrowser(url)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    val mountClusterContent = firstFrameDrawn && (settingsLoaded || !showStartupSplash)
                    if (mountClusterContent && webSession.active) {
                        WebDashboardScreen(
                            url = webSession.url,
                            title = webSession.title,
                            hideSystemBars = settings.hideSystemBars,
                            telemetryJsonProvider = { viewModel.buildTelemetryJsonForWeb() },
                            onToggleSystemBars = { viewModel.setHideSystemBars(!settings.hideSystemBars) },
                            onCloseToNative = { viewModel.closeWebInterface() },
                            onOpenMenu = { viewModel.openMenuFromWeb() },
                            onDoubleTap = { viewModel.handleDoubleTap(isLandscapeOrTablet = isCurrentlyLandscape) },
                            onTripleTap = { viewModel.toggleScreenOrientation(isCurrentlyLandscape) },
                            onOpenExternalBrowser = { url -> viewModel.openUrlInExternalBrowser(url) }
                        )
                        if (showTripSummaryDialog) {
                            TripSummaryDialog(
                                stats = tripSummary,
                                telemetry = telemetry,
                                settings = settings,
                                onResetTrip = { viewModel.resetTripSummary() },
                                onDismiss = { viewModel.dismissTripSummary() }
                            )
                        }
                    } else if (mountClusterContent) {
                        MainClusterScreen(
                        telemetry = telemetry,
                        settings = settings,
                        customMaps = customMaps,
                        phoneSensors = phoneSensors,
                        brightnessOutput = brightnessOutput,
                        tripSummary = tripSummary,
                        logSamples = logSamples,
                        showTripSummaryDialog = showTripSummaryDialog,
                        wifiConnected = wifiConnected,
                        wifiStatus = wifiStatus,
                        wifiDevices = wifiDevices,
                        btConnected = btConnected,
                        btScanning = btScanning,
                        btStatus = btStatus,
                        btDevices = btDevices,
                        navState = navState,
                        mediaController = viewModel.mediaController,
                        testBenchActive = testBenchActive,
                        statusBanner = statusBanner,
                        selectedRightTab = selectedRightTab,
                        portraitRightPaneOpen = portraitRightPaneOpen,
                        settingsMenuOpen = settingsMenuOpen,
                        localWebUrl = viewModel.getLocalWebUrl(),
                        onDismissBanner = { viewModel.dismissBanner() },
                        onSelectRightTab = { viewModel.setSelectedRightTab(it) },
                        onSetPortraitRightPaneOpen = { viewModel.setPortraitRightPaneOpen(it) },
                        onSetSettingsMenuOpen = { viewModel.setSettingsMenuOpen(it) },
                        onSetButtonAction = { id, action -> viewModel.setButtonAction(id, action) },
                        onTriggerSteeringButton = { id -> viewModel.triggerSteeringButton(id) },
                        onSaveButtonsAndInvMask = { chList, mvList, invMask ->
                            viewModel.setEsp32ButtonsAndInvMaskAndPush(chList, mvList, invMask)
                        },
                        onConnectWifi = { host, port -> viewModel.connectWifi(host, port) },
                        onDisconnectAll = { viewModel.disconnectAll() },
                        onScanBle = {
                            if (viewModel.bluetoothClient.hasScanPermission()) {
                                viewModel.startBleDiscovery()
                            } else {
                                val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_SCAN,
                                        Manifest.permission.BLUETOOTH_CONNECT
                                    )
                                } else {
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                }
                                blePermissionLauncher.launch(perms)
                            }
                        },
                        onConnectBtDevice = { dev ->
                            if (viewModel.bluetoothClient.hasConnectPermission()) {
                                viewModel.connectBluetoothDevice(dev)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                blePermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_SCAN
                                    )
                                )
                            }
                        },
                        onRequestLocationPermission = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onAddCustomMap = { entry -> viewModel.addCustomMapEntry(entry) },
                        onRemoveCustomMap = { id -> viewModel.removeCustomMapEntry(id) },
                        onOpenWebNow = { viewModel.launchWebInterface() },
                        onSetAutoConnectWifi = { viewModel.setAutoConnectWifi(it) },
                        onSetAutoLaunchWeb = { viewModel.setAutoLaunchWeb(it) },
                        onSetPreferEsp32Web = { viewModel.setPreferEsp32Web(it) },
                        onSetWebTarget = { viewModel.setWebLaunchTarget(it) },
                        onSetLayoutMode = { viewModel.setLayoutMode(it) },
                        onSetMainClusterTheme = { viewModel.setMainClusterTheme(it) },
                        onSetDoubleTapAction = { viewModel.setDoubleTapAction(it) },
                        onSetOrientationMode = { viewModel.setOrientationMode(it) },
                        onSetBrightnessMode = { viewModel.setBrightnessMode(it) },
                        onSetNightDimmerLevel = { viewModel.setNightDimmerLevel(it) },
                        onSetBrightnessBounds = { minPct, maxPct, darkLux ->
                            viewModel.setBrightnessBounds(minPct, maxPct, darkLux)
                        },
                        onSetPerformanceProfile = { viewModel.setPerformanceProfile(it) },
                        onSetIgnitionPowerMode = { viewModel.setIgnitionPowerMode(it) },
                        onSetTripAutoPopupMode = { viewModel.setTripAutoPopupMode(it) },
                        onSetLogIntervalMode = { viewModel.setLogIntervalMode(it) },
                        onDoubleTap = { isLandscape -> viewModel.handleDoubleTap(isLandscape) },
                        onTripleTap = { viewModel.toggleScreenOrientation(isCurrentlyLandscape) },
                        onSetHideSystemBars = { viewModel.setHideSystemBars(it) },
                        onSetInclinometerStyle = { viewModel.setInclinometerStyle(it) },
                        onCalibrateInclinometerZero = { viewModel.calibrateInclinometerZero() },
                        onResetInclinometerCalibration = { viewModel.resetInclinometerCalibration() },
                        onSelectMapApp = { id -> viewModel.setSelectedMapAppId(id) },
                        onToggleTestBench = { viewModel.toggleTestBench() },
                        onToggleTestFlag = { viewModel.toggleTestFlag(it) },
                        onSetOdometerBaseKm = { km -> viewModel.setOdometerBaseKm(km) },
                        onAdjustOdometerKm = { delta -> viewModel.adjustOdometerKm(delta) },
                        onResetTripKm = { viewModel.resetTripKm() },
                        onSetWheelConfig = { cur, ref, pct -> viewModel.setWheelConfig(cur, ref, pct) },
                        onSetServiceNodeInterval = { idx, km -> viewModel.setServiceNodeInterval(idx, km) },
                        onMarkServiceNodeDoneNow = { idx -> viewModel.markServiceNodeDoneNow(idx) },
                        onSetVehicleSpecsAndAlerts = { lim, red, tank, cons, temp, oil, fuelW, vMin, vMax ->
                            viewModel.setVehicleSpecsAndAlerts(lim, red, tank, cons, temp, oil, fuelW, vMin, vMax)
                        },
                        esp32RawSnapshot = esp32RawSnapshot,
                        esp32DeviceInfo = esp32DeviceInfo,
                        esp32CalStatus = esp32CalStatus,
                        esp32CalBusy = esp32CalBusy,
                        esp32OtaProgress = esp32OtaProgress,
                        esp32OtaStatus = esp32OtaStatus,
                        onSetLiveRawPolling = { viewModel.setLiveRawPolling(it) },
                        onReadEsp32Calibration = { viewModel.readEsp32Calibration() },
                        onCalibrateSpeedByRef = { refSpeed, write ->
                            viewModel.calibrateSpeedometerByReferenceSpeed(refSpeed, write)
                        },
                        onSaveAndSendEsp32Calibration = { updatedSettings ->
                            viewModel.saveAndSendEsp32Calibration(updatedSettings)
                        },
                        onSaveEsp32Pins = { pins -> viewModel.saveEsp32PinConfig(pins) },
                        onPickOtaFirmware = {
                            openOtaBinLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        },
                        onRebootEsp32 = { viewModel.rebootEsp32() },
                        onFactoryResetEsp32 = { viewModel.factoryResetEsp32() },
                        onSetEsp32SimMode = { enabled -> viewModel.setEsp32SimMode(enabled) },
                        onResetTripSummary = { viewModel.resetTripSummary() },
                        onDismissTripSummary = { viewModel.dismissTripSummary() },
                        onOpenTripPopup = { viewModel.openTripSummaryDialog() },
                        onExportCsvLog = { exportCsvLauncher.launch("luaz969m_telemetry.csv") },
                        onClearCsvLog = { viewModel.clearCsvLog() },
                        onExportBackupJson = { exportJsonLauncher.launch("luaz969m_backup.json") },
                        onImportBackupJson = {
                            importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onSetSplashDurationSec = { viewModel.setSplashDurationSec(it) }
                    )
                }

                    AnimatedVisibility(
                        visible = showStartupSplash,
                        enter = fadeIn(animationSpec = tween(150)),
                        exit = fadeOut(animationSpec = tween(450))
                    ) {
                        StartupSplashOverlay(
                            onDismiss = { viewModel.dismissStartupSplash() }
                        )
                    }
                }
            }
        }
    }

    private fun applySystemBarsMode(hide: Boolean) {
        shouldHideSystemBars = hide
        val decorView = window.decorView
        val controller = WindowCompat.getInsetsController(window, decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hide) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            window.clearFlags(WindowManager.LayoutParams.FLAG_FORCE_NOT_FULLSCREEN)
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                @Suppress("DEPRECATION")
                decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                    )
            }
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                @Suppress("DEPRECATION")
                decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    )
            }
        }
    }

    private fun scheduleApplySystemBars(hide: Boolean, delayMs: Long = 0L) {
        shouldHideSystemBars = hide
        val decorView = window.decorView
        rehideSystemUiRunnable?.let { decorView.removeCallbacks(it) }
        val runnable = Runnable {
            applySystemBarsMode(shouldHideSystemBars)
        }
        rehideSystemUiRunnable = runnable
        if (delayMs > 0L) {
            decorView.postDelayed(runnable, delayMs)
        } else {
            decorView.post(runnable)
        }
    }
}

@Composable
private fun StartupSplashOverlay(
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF161616))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("startup_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_logo),
            contentDescription = "Логотип ЛуАЗ Панель",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        )
    }
}
