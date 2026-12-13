package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.connectivity.MapAppEntry
import com.example.connectivity.MediaPlaybackController
import com.example.connectivity.NavigationState
import com.example.connectivity.PhoneSensorData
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
import com.example.model.TelemetrySource
import com.example.model.TripAutoPopupMode
import com.example.model.TripSummaryStats
import com.example.model.VehicleTelemetry
import com.example.model.WebLaunchTarget
import com.example.ui.components.AccelerationGMeterPage
import com.example.ui.components.BrakeIndicator
import com.example.ui.components.CompactFourBarGrid
import com.example.ui.components.CompassHorizonTape
import com.example.ui.components.CompassPage
import com.example.ui.components.CurvedWingGauge
import com.example.ui.components.DiffLockIndicator
import com.example.ui.components.InclinometerPage
import com.example.ui.components.LocalPerformanceProfile
import com.example.ui.components.LowRangeIndicator
import com.example.ui.components.LuazInclinometerCard
import com.example.ui.components.MediaPlayerPage
import com.example.ui.components.MenuSettingsPage
import com.example.ui.components.NavigationMapPage
import com.example.ui.components.OffroadTacticClusterView
import com.example.ui.components.RearAxleIndicator
import com.example.ui.components.RetroRallyClusterView
import com.example.ui.components.TachometerSpeedometerDial
import com.example.ui.components.TripSummaryDialog
import com.example.ui.components.TurnAndHazardStrip
import com.example.ui.components.formatOneDecimal
import com.example.ui.components.scaledDpSp
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min as mathMin
import kotlin.math.roundToInt

private val rightPaneLabels = listOf(
    "Уклон",
    "Компас",
    "Карта",
    "Плеер",
    "G-метр"
)

@Composable
fun MainClusterScreen(
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    customMaps: List<MapAppEntry>,
    phoneSensors: PhoneSensorData,
    brightnessOutput: BrightnessOutput,
    tripSummary: TripSummaryStats,
    logSamples: List<TelemetryLogSample>,
    showTripSummaryDialog: Boolean,
    wifiConnected: Boolean,
    wifiStatus: String,
    wifiDevices: List<DiscoveredDevice>,
    btConnected: Boolean,
    btScanning: Boolean,
    btStatus: String,
    btDevices: List<DiscoveredDevice>,
    navState: NavigationState,
    mediaController: MediaPlaybackController,
    testBenchActive: Boolean,
    statusBanner: String?,
    selectedRightTab: Int,
    portraitRightPaneOpen: Boolean,
    settingsMenuOpen: Boolean,
    localWebUrl: String,
    onDismissBanner: () -> Unit,
    onSelectRightTab: (Int) -> Unit,
    onSetPortraitRightPaneOpen: (Boolean) -> Unit,
    onSetSettingsMenuOpen: (Boolean) -> Unit,
    onSetButtonAction: (Int, SteeringAction) -> Unit,
    onTriggerSteeringButton: (Int) -> Unit,
    onSaveButtonsAndInvMask: (List<Int>, List<Int>, Int) -> Unit,
    onConnectWifi: (String, Int) -> Unit,
    onDisconnectAll: () -> Unit,
    onScanBle: () -> Unit,
    onConnectBtDevice: (DiscoveredDevice) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onAddCustomMap: (MapAppEntry) -> Unit,
    onRemoveCustomMap: (String) -> Unit,
    onOpenWebNow: () -> Unit,
    onSetAutoConnectWifi: (Boolean) -> Unit,
    onSetAutoLaunchWeb: (Boolean) -> Unit,
    onSetPreferEsp32Web: (Boolean) -> Unit,
    onSetWebTarget: (WebLaunchTarget) -> Unit,
    onSetLayoutMode: (DashboardLayoutMode) -> Unit,
    onSetMainClusterTheme: (MainClusterTheme) -> Unit,
    onSetDoubleTapAction: (DoubleTapAction) -> Unit,
    onSetOrientationMode: (AppOrientationMode) -> Unit,
    onSetBrightnessMode: (BrightnessMode) -> Unit,
    onSetNightDimmerLevel: (NightDimmerLevel) -> Unit,
    onSetBrightnessBounds: (Int, Int, Int) -> Unit,
    onSetPerformanceProfile: (PerformanceProfile) -> Unit,
    onSetIgnitionPowerMode: (IgnitionPowerMode) -> Unit,
    onSetTripAutoPopupMode: (TripAutoPopupMode) -> Unit,
    onSetLogIntervalMode: (LogIntervalMode) -> Unit,
    onDoubleTap: (Boolean) -> Unit,
    onTripleTap: () -> Unit,
    onSetHideSystemBars: (Boolean) -> Unit,
    onSetInclinometerStyle: (Int) -> Unit,
    onCalibrateInclinometerZero: () -> Unit,
    onResetInclinometerCalibration: () -> Unit,
    onSelectMapApp: (String) -> Unit,
    onToggleTestBench: () -> Unit,
    onToggleTestFlag: (String) -> Unit,
    onSetOdometerBaseKm: (Double) -> Unit,
    onAdjustOdometerKm: (Double) -> Unit,
    onResetTripKm: () -> Unit,
    onSetWheelConfig: (Int, Int, Int) -> Unit,
    onSetServiceNodeInterval: (Int, Int) -> Unit,
    onMarkServiceNodeDoneNow: (Int) -> Unit,
    onSetVehicleSpecsAndAlerts: (Int, Int, Int, Float, Int, Float, Int, Float, Float) -> Unit,
    esp32RawSnapshot: Esp32RawTelemetry? = null,
    esp32DeviceInfo: Esp32DeviceInfo? = null,
    esp32CalStatus: String? = null,
    esp32CalBusy: Boolean = false,
    esp32OtaProgress: Int? = null,
    esp32OtaStatus: String? = null,
    onSetLiveRawPolling: (Boolean) -> Unit = {},
    onReadEsp32Calibration: () -> Unit = {},
    onCalibrateSpeedByRef: (Float, Boolean) -> Int? = { _, _ -> null },
    onSaveAndSendEsp32Calibration: (DashboardSettings) -> Unit = {},
    onSaveEsp32Pins: (Esp32PinConfig) -> Unit = {},
    onPickOtaFirmware: () -> Unit = {},
    onRebootEsp32: () -> Unit = {},
    onFactoryResetEsp32: () -> Unit = {},
    onSetEsp32SimMode: (Boolean) -> Unit = {},
    onResetTripSummary: () -> Unit = {},
    onDismissTripSummary: () -> Unit = {},
    onOpenTripPopup: () -> Unit = {},
    onExportCsvLog: () -> Unit = {},
    onClearCsvLog: () -> Unit = {},
    onExportBackupJson: () -> Unit = {},
    onImportBackupJson: () -> Unit = {},
    onSetSplashDurationSec: (Int) -> Unit = {}
) {
    var currentTime by remember { mutableStateOf(currentClockString()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = currentClockString()
            delay(15_000)
        }
    }

    val safeTab = selectedRightTab.coerceIn(0, rightPaneLabels.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeTab, pageCount = { rightPaneLabels.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(safeTab) {
        if (pagerState.currentPage != safeTab) {
            pagerState.animateScrollToPage(safeTab)
        }
    }
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != safeTab) {
            onSelectRightTab(pagerState.settledPage)
        }
    }

    CompositionLocalProvider(LocalPerformanceProfile provides settings.performanceProfile) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (settings.performanceProfile == PerformanceProfile.ECO_LEGACY) {
                            Brush.verticalGradient(colors = listOf(ClusterBg, ClusterBg))
                        } else {
                            Brush.radialGradient(colors = listOf(Color(0xFF151922), ClusterBg))
                        }
                    )
                    .windowInsetsPadding(
                        if (settings.hideSystemBars) WindowInsets.displayCutout else WindowInsets.safeDrawing
                    )
            ) {
                val isLandscapeOrTablet = maxWidth > maxHeight && maxWidth >= 560.dp
                val showSplit = when (settings.layoutMode) {
                    DashboardLayoutMode.FULL_MAIN -> false
                    DashboardLayoutMode.SPLIT_DUAL -> true
                    DashboardLayoutMode.AUTO -> isLandscapeOrTablet
                }

                if (settingsMenuOpen) {
                    MenuSettingsPage(
                        telemetry = telemetry,
                        settings = settings,
                        customMaps = customMaps,
                        phoneSensors = phoneSensors,
                        brightnessOutput = brightnessOutput,
                        navState = navState,
                        tripSummary = tripSummary,
                        logSamples = logSamples,
                        wifiConnected = wifiConnected,
                        wifiStatus = wifiStatus,
                        wifiDevices = wifiDevices,
                        btConnected = btConnected,
                        btScanning = btScanning,
                        btStatus = btStatus,
                        btDevices = btDevices,
                        testBenchActive = testBenchActive,
                        localWebUrl = localWebUrl,
                        onCloseMenu = { onSetSettingsMenuOpen(false) },
                        onConnectWifi = onConnectWifi,
                        onDisconnectAll = onDisconnectAll,
                        onScanBle = onScanBle,
                        onConnectBtDevice = onConnectBtDevice,
                        onOpenWebNow = onOpenWebNow,
                        onSetAutoConnectWifi = onSetAutoConnectWifi,
                        onSetAutoLaunchWeb = onSetAutoLaunchWeb,
                        onSetPreferEsp32Web = onSetPreferEsp32Web,
                        onSetWebTarget = onSetWebTarget,
                        onSetLayoutMode = onSetLayoutMode,
                        onSetMainClusterTheme = onSetMainClusterTheme,
                        onSetDoubleTapAction = onSetDoubleTapAction,
                        onSetOrientationMode = onSetOrientationMode,
                        onSetBrightnessMode = onSetBrightnessMode,
                        onSetNightDimmerLevel = onSetNightDimmerLevel,
                        onSetBrightnessBounds = onSetBrightnessBounds,
                        onSetPerformanceProfile = onSetPerformanceProfile,
                        onSetIgnitionPowerMode = onSetIgnitionPowerMode,
                        onSetTripAutoPopupMode = onSetTripAutoPopupMode,
                        onSetLogIntervalMode = onSetLogIntervalMode,
                        onDoubleTap = { onDoubleTap(isLandscapeOrTablet) },
                        onTripleTap = onTripleTap,
                        onSetHideSystemBars = onSetHideSystemBars,
                        onSetInclinometerStyle = onSetInclinometerStyle,
                        onCalibrateInclinometerZero = onCalibrateInclinometerZero,
                        onResetInclinometerCalibration = onResetInclinometerCalibration,
                        onSelectMapApp = onSelectMapApp,
                        onAddCustomMap = onAddCustomMap,
                        onRemoveCustomMap = onRemoveCustomMap,
                        onToggleTestBench = onToggleTestBench,
                        onSetButtonAction = onSetButtonAction,
                        onTriggerSteeringButton = onTriggerSteeringButton,
                        onSaveButtonsAndInvMask = onSaveButtonsAndInvMask,
                        onSetOdometerBaseKm = onSetOdometerBaseKm,
                        onAdjustOdometerKm = onAdjustOdometerKm,
                        onResetTripKm = onResetTripKm,
                        onSetWheelConfig = onSetWheelConfig,
                        onSetServiceNodeInterval = onSetServiceNodeInterval,
                        onMarkServiceNodeDoneNow = onMarkServiceNodeDoneNow,
                        onSetVehicleSpecsAndAlerts = onSetVehicleSpecsAndAlerts,
                        esp32RawSnapshot = esp32RawSnapshot,
                        esp32DeviceInfo = esp32DeviceInfo,
                        esp32CalStatus = esp32CalStatus,
                        esp32CalBusy = esp32CalBusy,
                        esp32OtaProgress = esp32OtaProgress,
                        esp32OtaStatus = esp32OtaStatus,
                        onSetLiveRawPolling = onSetLiveRawPolling,
                        onReadEsp32Calibration = onReadEsp32Calibration,
                        onCalibrateSpeedByRef = onCalibrateSpeedByRef,
                        onSaveAndSendEsp32Calibration = onSaveAndSendEsp32Calibration,
                        onSaveEsp32Pins = onSaveEsp32Pins,
                        onPickOtaFirmware = onPickOtaFirmware,
                        onRebootEsp32 = onRebootEsp32,
                        onFactoryResetEsp32 = onFactoryResetEsp32,
                        onSetEsp32SimMode = onSetEsp32SimMode,
                        onResetTripSummary = onResetTripSummary,
                        onOpenTripPopup = onOpenTripPopup,
                        onExportCsvLog = onExportCsvLog,
                        onClearCsvLog = onClearCsvLog,
                        onExportBackupJson = onExportBackupJson,
                        onImportBackupJson = onImportBackupJson,
                        onSetSplashDurationSec = onSetSplashDurationSec,
                        modifier = Modifier.fillMaxSize()
                    )
                    return@BoxWithConstraints
                }

        val isPureFullScreen = !showSplit && !portraitRightPaneOpen

        if (isPureFullScreen) {
            // PURE FULL-SCREEN MODE: Zero permanent labels, zero top chrome, 100% gauges stretched edge-to-edge!
            // Long-pressing anywhere (or tapping Back) brings up the floating quick menu pill or opens Menu.
            var showQuickControls by remember { mutableStateOf(false) }

            LaunchedEffect(showQuickControls) {
                if (showQuickControls) {
                    delay(4000)
                    showQuickControls = false
                }
            }

            BackHandler {
                onSetSettingsMenuOpen(true)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .luazMultiTapGestures(
                        key = isLandscapeOrTablet,
                        onLongPress = { showQuickControls = !showQuickControls },
                        onDoubleTap = { onDoubleTap(isLandscapeOrTablet) },
                        onTripleTap = onTripleTap
                    )
            ) {
                FullMainClusterView(
                    telemetry = telemetry,
                    mainTheme = settings.mainClusterTheme,
                    inclinometerStyle = settings.inclinometerStyle,
                    currentTime = currentTime,
                    isWide = isLandscapeOrTablet,
                    tempWarningC = settings.tempWarningC,
                    oilPressureMinBar = settings.oilPressureMinBar,
                    fuelWarningPercent = settings.fuelWarningPercent,
                    voltageMinV = settings.voltageMinV,
                    voltageMaxV = settings.voltageMaxV,
                    rpmRedline = settings.rpmRedline,
                    onToggleTestFlag = onToggleTestFlag,
                    onCompassClick = {
                        if (isLandscapeOrTablet) {
                            onSetLayoutMode(DashboardLayoutMode.SPLIT_DUAL)
                        } else {
                            onSetPortraitRightPaneOpen(true)
                        }
                        onSelectRightTab(1)
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onInclinometerClick = {
                        if (isLandscapeOrTablet) {
                            onSetLayoutMode(DashboardLayoutMode.SPLIT_DUAL)
                        } else {
                            onSetPortraitRightPaneOpen(true)
                        }
                        onSelectRightTab(0)
                        scope.launch { pagerState.animateScrollToPage(0) }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (settings.speedLimitAlertKmh > 0 && telemetry.speedKmh > settings.speedLimitAlertKmh) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFD32F2F).copy(alpha = 0.92f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "ПРЕВЫШЕНИЕ > ${settings.speedLimitAlertKmh} км/ч",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color.White
                        )
                    }
                }

                // Invisible corner hot-zone (top-right) so a single tap there also reveals Menu/Split/Web without showing persistent labels
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 72.dp, height = 56.dp)
                        .clickable { showQuickControls = !showQuickControls }
                        .testTag("fullscreen_hud_hotzone")
                )

                AnimatedVisibility(
                    visible = showQuickControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ClusterSurface.copy(alpha = 0.94f))
                            .border(1.dp, ClusterBezel, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(LuazAmber)
                                .clickable {
                                    showQuickControls = false
                                    onSetSettingsMenuOpen(true)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("open_menu_button")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Меню", tint = ClusterBg, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Меню", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ClusterBg)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ClusterBg)
                                .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                                .clickable {
                                    showQuickControls = false
                                    if (isLandscapeOrTablet) {
                                        onSetLayoutMode(DashboardLayoutMode.SPLIT_DUAL)
                                    } else {
                                        onSetPortraitRightPaneOpen(true)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("toggle_layout_button")
                        ) {
                            Icon(Icons.Default.ViewSidebar, contentDescription = "Сплит", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Сплит", fontFamily = Exo2FontFamily, fontSize = 12.sp, color = TextPrimary)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ClusterBg)
                                .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                                .clickable {
                                    showQuickControls = false
                                    onOpenWebNow()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = "Web", tint = LuazAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Web", fontFamily = Exo2FontFamily, fontSize = 12.sp, color = LuazAmber)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .luazMultiTapGestures(
                        key = isLandscapeOrTablet,
                        onDoubleTap = { onDoubleTap(isLandscapeOrTablet) },
                        onTripleTap = onTripleTap
                    )
            ) {
                TopStatusControlBar(
                    telemetry = telemetry,
                    showSplit = showSplit,
                    portraitRightPaneOpen = portraitRightPaneOpen,
                    statusBanner = statusBanner,
                    onDismissBanner = onDismissBanner,
                    onToggleSplit = {
                        if (isLandscapeOrTablet) {
                            val next = if (showSplit) DashboardLayoutMode.FULL_MAIN else DashboardLayoutMode.SPLIT_DUAL
                            onSetLayoutMode(next)
                        } else {
                            onSetPortraitRightPaneOpen(!portraitRightPaneOpen)
                        }
                    },
                    onOpenMenu = { onSetSettingsMenuOpen(true) },
                    onOpenWebNow = onOpenWebNow
                )

                if (portraitRightPaneOpen && !isLandscapeOrTablet) {
                    BackHandler { onSetPortraitRightPaneOpen(false) }
                    RightPagerPane(
                        pagerState = pagerState,
                        telemetry = telemetry,
                        settings = settings,
                        customMaps = customMaps,
                        navState = navState,
                        mediaController = mediaController,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onCalibrateInclinometerZero = onCalibrateInclinometerZero,
                        onResetInclinometerCalibration = onResetInclinometerCalibration,
                        onOpenMenu = { onSetSettingsMenuOpen(true) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactLeftPanel(
                            telemetry = telemetry,
                            rpmRedline = settings.rpmRedline,
                            tempWarningC = settings.tempWarningC,
                            oilPressureMinBar = settings.oilPressureMinBar,
                            fuelWarningPercent = settings.fuelWarningPercent,
                            voltageMinV = settings.voltageMinV,
                            voltageMaxV = settings.voltageMaxV,
                            onToggleTestFlag = onToggleTestFlag,
                            onOpenMenuOrNext = {
                                scope.launch {
                                    val next = (pagerState.currentPage + 1) % rightPaneLabels.size
                                    pagerState.animateScrollToPage(next)
                                }
                            },
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxHeight()
                        )

                        RightPagerPane(
                            pagerState = pagerState,
                            telemetry = telemetry,
                            settings = settings,
                            customMaps = customMaps,
                            navState = navState,
                            mediaController = mediaController,
                            onRequestLocationPermission = onRequestLocationPermission,
                            onCalibrateInclinometerZero = onCalibrateInclinometerZero,
                            onResetInclinometerCalibration = onResetInclinometerCalibration,
                            onOpenMenu = { onSetSettingsMenuOpen(true) },
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ClusterSurface.copy(alpha = 0.55f))
                                .border(1.dp, ClusterBezel, RoundedCornerShape(16.dp))
                        )
                    }
                }
            }
        }
            }

            if (brightnessOutput.dimmerAlpha > 0f) {
                val tintColor = if (brightnessOutput.redTint) Color(0xFF450303) else Color.Black
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tintColor.copy(alpha = brightnessOutput.dimmerAlpha))
                )
            }

            if (showTripSummaryDialog) {
                TripSummaryDialog(
                    stats = tripSummary,
                    telemetry = telemetry,
                    settings = settings,
                    onResetTrip = onResetTripSummary,
                    onDismiss = onDismissTripSummary
                )
            }
        }
    }
}

@Composable
private fun TopStatusControlBar(
    telemetry: VehicleTelemetry,
    showSplit: Boolean,
    portraitRightPaneOpen: Boolean,
    statusBanner: String?,
    onDismissBanner: () -> Unit,
    onToggleSplit: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenWebNow: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val badgeColor = when (telemetry.dataSource) {
            TelemetrySource.DISCONNECTED -> TextMuted
            TelemetrySource.TEST_BENCH -> LuazAmber
            else -> LuazGreen
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(ClusterSurface)
                .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                .clickable(onClick = onOpenMenu)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("connection_status_pill")
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Text(
                text = telemetry.dataSource.label,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = if (telemetry.dataSource == TelemetrySource.DISCONNECTED) TextSecondary else badgeColor
            )
        }

        AnimatedVisibility(visible = statusBanner != null) {
            Text(
                text = statusBanner ?: "",
                fontFamily = Exo2FontFamily,
                fontSize = 11.sp,
                color = LuazAmber,
                modifier = Modifier
                    .clickable(onClick = onDismissBanner)
                    .padding(horizontal = 6.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ClusterSurface)
                    .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenWebNow)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("top_web_ui_button")
            ) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = "Web-интерфейс", tint = LuazAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("WEB", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = LuazAmber)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ClusterSurface)
                    .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleSplit)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("toggle_layout_button")
            ) {
                Icon(
                    imageVector = if (showSplit || portraitRightPaneOpen) Icons.Default.Dashboard else Icons.Default.ViewSidebar,
                    contentDescription = "Во весь экран",
                    tint = TextPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Весь экран", fontFamily = Exo2FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, color = TextPrimary)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(LuazAmber)
                    .clickable(onClick = onOpenMenu)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("open_menu_button")
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Меню настроек", tint = ClusterBg, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Меню", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ClusterBg)
            }
        }
    }
}

@Composable
private fun FullMainClusterView(
    telemetry: VehicleTelemetry,
    mainTheme: MainClusterTheme,
    inclinometerStyle: Int,
    currentTime: String,
    isWide: Boolean,
    tempWarningC: Int,
    oilPressureMinBar: Float,
    fuelWarningPercent: Int = 15,
    voltageMinV: Float = 11.5f,
    voltageMaxV: Float = 15.2f,
    rpmRedline: Int = 5000,
    onToggleTestFlag: (String) -> Unit,
    onCompassClick: () -> Unit,
    onInclinometerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (mainTheme) {
        MainClusterTheme.OFFROAD_TACTIC -> {
            OffroadTacticClusterView(
                telemetry = telemetry,
                currentTime = currentTime,
                inclinometerStyle = inclinometerStyle,
                isWide = isWide,
                tempWarningC = tempWarningC,
                oilPressureMinBar = oilPressureMinBar,
                fuelWarningPercent = fuelWarningPercent,
                voltageMinV = voltageMinV,
                voltageMaxV = voltageMaxV,
                onToggleTestFlag = onToggleTestFlag,
                onCompassClick = onCompassClick,
                onInclinometerClick = onInclinometerClick,
                modifier = modifier
            )
            return
        }
        MainClusterTheme.RETRO_RALLY -> {
            RetroRallyClusterView(
                telemetry = telemetry,
                currentTime = currentTime,
                inclinometerStyle = inclinometerStyle,
                isWide = isWide,
                tempWarningC = tempWarningC,
                oilPressureMinBar = oilPressureMinBar,
                fuelWarningPercent = fuelWarningPercent,
                voltageMinV = voltageMinV,
                voltageMaxV = voltageMaxV,
                onToggleTestFlag = onToggleTestFlag,
                onCompassClick = onCompassClick,
                onInclinometerClick = onInclinometerClick,
                modifier = modifier
            )
            return
        }
        MainClusterTheme.CLASSIC_AMBER -> Unit
    }

    val isConnected = telemetry.dataSource != TelemetrySource.DISCONNECTED

    if (isWide) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val s = mathMin(maxWidth / 960.dp, maxHeight / 540.dp).coerceIn(0.48f, 1.8f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = (12f * s).dp, vertical = (4f * s).dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RearAxleIndicator(
                        engaged = telemetry.rearAxleEngaged,
                        compact = false,
                        iconScale = 1.65f * s,
                        onClick = { onToggleTestFlag("rear") },
                        modifier = Modifier.testTag("rear_axle_indicator")
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = (12f * s).dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TurnAndHazardStrip(
                            leftOn = telemetry.leftTurnSignal,
                            rightOn = telemetry.rightTurnSignal,
                            hazardOn = telemetry.hazardLights,
                            hazardTriangleOn = telemetry.hazardLights || telemetry.isLowCrawlerActive(),
                            onLeftClick = { onToggleTestFlag("turnL") },
                            onHazardClick = { onToggleTestFlag("haz") },
                            onRightClick = { onToggleTestFlag("turnR") }
                        )
                        Spacer(modifier = Modifier.height((2f * s).dp))
                        CompassHorizonTape(
                            headingDeg = telemetry.headingDeg,
                            directionRu = telemetry.compassDirectionRu(),
                            onClick = onCompassClick,
                            accentColor = LuazAmber,
                            scale = s,
                            modifier = Modifier.fillMaxWidth(0.90f)
                        )
                    }
                    DiffLockIndicator(
                        engaged = telemetry.diffLockEngaged,
                        compact = false,
                        iconScale = 1.65f * s,
                        onClick = { onToggleTestFlag("lock") },
                        modifier = Modifier.testTag("diff_lock_indicator")
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = (1f * s).dp)
                ) {
                    val dialSize = min(maxWidth * 0.45f, maxHeight * 0.99f)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(end = (6f * s).dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.End
                        ) {
                            CurvedWingGauge(
                                valueText = "${telemetry.oilTempC} °C",
                                unitText = "МАСЛО",
                                fraction = (telemetry.oilTempC - 60f) / 60f,
                                isLeftSide = true,
                                isWarning = telemetry.oilTempC > tempWarningC,
                                redZoneAtEnd = true,
                                tickLabels = listOf("60", "90", "120"),
                                icon = Icons.Default.Thermostat,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            CurvedWingGauge(
                                valueText = "${telemetry.fuelPercent} %",
                                unitText = "ТОПЛИВО",
                                fraction = telemetry.fuelPercent / 100f,
                                isLeftSide = true,
                                isWarning = isConnected && fuelWarningPercent > 0 && telemetry.fuelPercent <= fuelWarningPercent,
                                redZoneAtStart = true,
                                tickLabels = listOf("E", "1/2", "1/1"),
                                icon = Icons.Default.LocalGasStation,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }

                        Box(
                            modifier = Modifier.size(dialSize),
                            contentAlignment = Alignment.Center
                        ) {
                            TachometerSpeedometerDial(
                                telemetry = telemetry,
                                compact = dialSize < 220.dp,
                                rpmRedline = rpmRedline,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = (6f * s).dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.Start
                        ) {
                            CurvedWingGauge(
                                valueText = "${formatOneDecimal(telemetry.oilPressureBar)} б",
                                unitText = "ДАВЛ.",
                                fraction = telemetry.oilPressureBar / 6f,
                                isLeftSide = false,
                                isWarning = isConnected && telemetry.oilPressureBar < oilPressureMinBar,
                                redZoneAtStart = true,
                                tickLabels = listOf("0", "2", "4", "6"),
                                icon = Icons.Default.OilBarrel,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ClusterSurface.copy(alpha = 0.65f))
                                    .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                                    .padding(horizontal = (10f * s).dp, vertical = (4f * s).dp)
                            ) {
                                Text("ВРЕМЯ", fontFamily = Exo2FontFamily, fontSize = scaledDpSp(10.5f * s), color = TextSecondary)
                                Text(
                                    text = currentTime,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = scaledDpSp(15f * s),
                                    color = TextPrimary
                                )
                            }
                            CurvedWingGauge(
                                valueText = "${formatOneDecimal(telemetry.voltage)} В",
                                unitText = "ВОЛЬТ",
                                fraction = (telemetry.voltage - 10f) / 6f,
                                isLeftSide = false,
                                isWarning = isConnected && (telemetry.voltage < voltageMinV || telemetry.voltage > voltageMaxV),
                                redZoneAtStart = true,
                                redZoneAtEnd = true,
                                tickLabels = listOf("10", "12", "14", "16"),
                                icon = Icons.Default.BatteryChargingFull,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LowRangeIndicator(
                        engaged = telemetry.lowGearEngaged,
                        compact = false,
                        iconScale = 1.65f * s,
                        onClick = { onToggleTestFlag("low") },
                        modifier = Modifier.testTag("low_range_indicator")
                    )
                    LuazInclinometerCard(
                        pitchDeg = telemetry.pitchDeg,
                        rollDeg = telemetry.rollDeg,
                        styleId = inclinometerStyle,
                        scale = s,
                        large = true,
                        modifier = Modifier
                            .clickable(onClick = onInclinometerClick)
                            .testTag("classic_inclinometer_card")
                    )
                    BrakeIndicator(
                        engaged = telemetry.brakesEngaged,
                        compact = false,
                        iconScale = 1.65f * s,
                        onClick = { onToggleTestFlag("brake") },
                        modifier = Modifier.testTag("brake_indicator")
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TurnAndHazardStrip(
                leftOn = telemetry.leftTurnSignal,
                rightOn = telemetry.rightTurnSignal,
                hazardOn = telemetry.hazardLights,
                onLeftClick = { onToggleTestFlag("turnL") },
                onHazardClick = { onToggleTestFlag("haz") },
                onRightClick = { onToggleTestFlag("turnR") }
            )

            CompassHorizonTape(
                headingDeg = telemetry.headingDeg,
                directionRu = telemetry.compassDirectionRu(),
                onClick = onCompassClick,
                accentColor = LuazAmber,
                modifier = Modifier.fillMaxWidth()
            )

            TachometerSpeedometerDial(
                telemetry = telemetry,
                compact = false,
                rpmRedline = rpmRedline,
                modifier = Modifier.fillMaxWidth(0.84f)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ClusterSurface)
                    .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ВРЕМЯ", fontSize = 11.sp, color = TextSecondary)
                    Text(
                        text = currentTime,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextPrimary
                    )
                }
            }

            CompactFourBarGrid(
                telemetry = telemetry,
                tempWarningC = tempWarningC,
                oilPressureMinBar = oilPressureMinBar,
                fuelWarningPercent = fuelWarningPercent,
                voltageMinV = voltageMinV,
                voltageMaxV = voltageMaxV
            )

            LuazInclinometerCard(
                pitchDeg = telemetry.pitchDeg,
                rollDeg = telemetry.rollDeg,
                styleId = inclinometerStyle,
                scale = 0.88f,
                large = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onInclinometerClick)
                    .testTag("classic_inclinometer_card")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RearAxleIndicator(engaged = telemetry.rearAxleEngaged, iconScale = 1.25f, onClick = { onToggleTestFlag("rear") })
                DiffLockIndicator(engaged = telemetry.diffLockEngaged, iconScale = 1.25f, onClick = { onToggleTestFlag("lock") })
                LowRangeIndicator(engaged = telemetry.lowGearEngaged, iconScale = 1.25f, onClick = { onToggleTestFlag("low") })
                BrakeIndicator(engaged = telemetry.brakesEngaged, iconScale = 1.25f, onClick = { onToggleTestFlag("brake") })
            }
        }
    }
}

@Composable
private fun CompactLeftPanel(
    telemetry: VehicleTelemetry,
    rpmRedline: Int = 5000,
    tempWarningC: Int = 110,
    oilPressureMinBar: Float = 1.0f,
    fuelWarningPercent: Int = 15,
    voltageMinV: Float = 11.5f,
    voltageMaxV: Float = 15.2f,
    onToggleTestFlag: (String) -> Unit,
    onOpenMenuOrNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ClusterSurface.copy(alpha = 0.50f))
            .border(1.dp, ClusterBezel, RoundedCornerShape(16.dp))
            .padding(8.dp)
    ) {
        val dialSize = min(maxWidth * 0.85f, maxHeight * 0.54f).coerceAtLeast(116.dp)
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            TurnAndHazardStrip(
                leftOn = telemetry.leftTurnSignal,
                rightOn = telemetry.rightTurnSignal,
                hazardOn = telemetry.hazardLights,
                hazardTriangleOn = telemetry.hazardLights || telemetry.isLowCrawlerActive(),
                onLeftClick = { onToggleTestFlag("turnL") },
                onHazardClick = { onToggleTestFlag("haz") },
                onRightClick = { onToggleTestFlag("turnR") }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(modifier = Modifier.size(dialSize), contentAlignment = Alignment.Center) {
                    TachometerSpeedometerDial(
                        telemetry = telemetry,
                        compact = true,
                        rpmRedline = rpmRedline,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                IconButton(
                    onClick = onOpenMenuOrNext,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Следующая страница", tint = LuazAmber)
                }
            }

            CompactFourBarGrid(
                telemetry = telemetry,
                tempWarningC = tempWarningC,
                oilPressureMinBar = oilPressureMinBar,
                fuelWarningPercent = fuelWarningPercent,
                voltageMinV = voltageMinV,
                voltageMaxV = voltageMaxV
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RearAxleIndicator(engaged = telemetry.rearAxleEngaged, compact = true, onClick = { onToggleTestFlag("rear") })
                DiffLockIndicator(engaged = telemetry.diffLockEngaged, compact = true, onClick = { onToggleTestFlag("lock") })
                LowRangeIndicator(engaged = telemetry.lowGearEngaged, compact = true, onClick = { onToggleTestFlag("low") })
                BrakeIndicator(engaged = telemetry.brakesEngaged, compact = true, onClick = { onToggleTestFlag("brake") })
            }
        }
    }
}

@Composable
private fun RightPagerPane(
    pagerState: androidx.compose.foundation.pager.PagerState,
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    customMaps: List<MapAppEntry>,
    navState: NavigationState,
    mediaController: MediaPlaybackController,
    onRequestLocationPermission: () -> Unit,
    onCalibrateInclinometerZero: () -> Unit,
    onResetInclinometerCalibration: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val pageCount = rightPaneLabels.size
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rightPaneLabels.forEachIndexed { idx, title ->
                    val selected = pagerState.currentPage == idx
                    Text(
                        text = title,
                        fontFamily = Exo2FontFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        color = if (selected) ClusterBg else TextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) LuazAmber else ClusterBg)
                            .border(1.dp, if (selected) LuazAmber else ClusterBezel, RoundedCornerShape(8.dp))
                            .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("tab_page_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(LuazAmber.copy(alpha = 0.16f))
                    .border(1.dp, LuazAmber.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenMenu)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                    .testTag("pager_open_menu_button")
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Меню", tint = LuazAmber, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Меню", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = LuazAmber)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> InclinometerPage(
                    telemetry = telemetry,
                    styleId = settings.inclinometerStyle,
                    hasZeroCalibration = settings.hasInclinometerZero,
                    onCalibrateZero = onCalibrateInclinometerZero,
                    onResetZero = onResetInclinometerCalibration
                )
                1 -> CompassPage(telemetry = telemetry)
                2 -> NavigationMapPage(
                    navState = navState,
                    headingDeg = telemetry.headingDeg,
                    speedKmh = telemetry.speedKmh,
                    selectedMapAppId = settings.selectedMapAppId,
                    customMaps = customMaps,
                    onRequestLocationPermission = onRequestLocationPermission
                )
                3 -> MediaPlayerPage(mediaController = mediaController)
                else -> AccelerationGMeterPage(telemetry = telemetry)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    scope.launch {
                        val prev = (pagerState.currentPage - 1 + pageCount) % pageCount
                        pagerState.animateScrollToPage(prev)
                    }
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Назад", tint = TextSecondary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(pageCount) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .size(if (selected) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) LuazAmber else TextMuted.copy(alpha = 0.5f))
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                    )
                }
            }

            IconButton(
                onClick = {
                    scope.launch {
                        val next = (pagerState.currentPage + 1) % pageCount
                        pagerState.animateScrollToPage(next)
                    }
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Вперёд", tint = TextSecondary)
            }
        }
    }
}

private fun currentClockString(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}

internal fun Modifier.luazMultiTapGestures(
    key: Any? = Unit,
    onLongPress: (() -> Unit)? = null,
    onDoubleTap: () -> Unit,
    onTripleTap: () -> Unit
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val currentLongPress by rememberUpdatedState(onLongPress)
    val currentDoubleTap by rememberUpdatedState(onDoubleTap)
    val currentTripleTap by rememberUpdatedState(onTripleTap)

    pointerInput(key) {
        var tapCount = 0
        var pendingJob: Job? = null
        val multiTapTimeoutMs = 280L

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            val downPos = down.position
            val longTimeout = viewConfiguration.longPressTimeoutMillis
            val slop = viewConfiguration.touchSlop
            var longTriggered = false

            val up = try {
                withTimeout(longTimeout) {
                    waitForUpOrCancellation()
                }
            } catch (_: PointerEventTimeoutCancellationException) {
                val cur = currentEvent.changes.firstOrNull { it.id == down.id }
                if (cur != null && cur.pressed && !cur.isConsumed && (cur.position - downPos).getDistance() <= slop * 1.5f) {
                    if (currentLongPress != null) {
                        longTriggered = true
                        pendingJob?.cancel()
                        tapCount = 0
                        currentLongPress?.invoke()
                    }
                }
                do {
                    val event = awaitPointerEvent()
                } while (event.changes.any { it.pressed })
                null
            }

            if (!longTriggered && up != null && !up.isConsumed && (up.position - downPos).getDistance() <= slop * 1.5f) {
                tapCount++
                pendingJob?.cancel()
                when (tapCount) {
                    1 -> {
                        pendingJob = scope.launch {
                            delay(multiTapTimeoutMs)
                            tapCount = 0
                        }
                    }
                    2 -> {
                        pendingJob = scope.launch {
                            delay(multiTapTimeoutMs)
                            tapCount = 0
                            currentDoubleTap()
                        }
                    }
                    else -> {
                        tapCount = 0
                        currentTripleTap()
                    }
                }
            } else if (!longTriggered && up == null) {
                pendingJob?.cancel()
                tapCount = 0
            }
        }
    }
}
