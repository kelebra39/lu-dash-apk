package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.connectivity.MapAppEntry
import com.example.connectivity.MediaPlaybackController
import com.example.connectivity.NavigationState
import com.example.model.DashboardLayoutMode
import com.example.model.DashboardSettings
import com.example.model.DiscoveredDevice
import com.example.model.TelemetrySource
import com.example.model.VehicleTelemetry
import com.example.model.WebLaunchTarget
import com.example.ui.components.AccelerationGMeterPage
import com.example.ui.components.BrakeIndicator
import com.example.ui.components.CompactFourBarGrid
import com.example.ui.components.CompassPage
import com.example.ui.components.CurvedWingGauge
import com.example.ui.components.DiffLockIndicator
import com.example.ui.components.InclinometerPage
import com.example.ui.components.LowRangeIndicator
import com.example.ui.components.LuazInclinometerCard
import com.example.ui.components.MediaPlayerPage
import com.example.ui.components.MenuSettingsPage
import com.example.ui.components.NavigationMapPage
import com.example.ui.components.RearAxleIndicator
import com.example.ui.components.TachometerSpeedometerDial
import com.example.ui.components.TurnAndHazardStrip
import com.example.ui.components.formatOneDecimal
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val rightPaneLabels = listOf(
    "Меню",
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
    localWebUrl: String,
    onDismissBanner: () -> Unit,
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
    onSetHideSystemBars: (Boolean) -> Unit,
    onSetInclinometerStyle: (Int) -> Unit,
    onCalibrateInclinometerZero: () -> Unit,
    onResetInclinometerCalibration: () -> Unit,
    onSelectMapApp: (String) -> Unit,
    onToggleTestBench: () -> Unit,
    onToggleTestFlag: (String) -> Unit
) {
    var currentTime by remember { mutableStateOf(currentClockString()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = currentClockString()
            delay(15_000)
        }
    }

    var portraitRightPaneOpen by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { rightPaneLabels.size })
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF151922), ClusterBg)
                )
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

        Column(modifier = Modifier.fillMaxSize()) {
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
                        portraitRightPaneOpen = !portraitRightPaneOpen
                    }
                },
                onOpenMenu = {
                    if (isLandscapeOrTablet) {
                        onSetLayoutMode(DashboardLayoutMode.SPLIT_DUAL)
                    } else {
                        portraitRightPaneOpen = true
                    }
                    scope.launch { pagerState.animateScrollToPage(0) }
                },
                onOpenWebNow = onOpenWebNow
            )

            if (portraitRightPaneOpen && !isLandscapeOrTablet) {
                BackHandler { portraitRightPaneOpen = false }
                RightPagerPane(
                    pagerState = pagerState,
                    telemetry = telemetry,
                    settings = settings,
                    customMaps = customMaps,
                    wifiConnected = wifiConnected,
                    wifiStatus = wifiStatus,
                    wifiDevices = wifiDevices,
                    btConnected = btConnected,
                    btScanning = btScanning,
                    btStatus = btStatus,
                    btDevices = btDevices,
                    navState = navState,
                    mediaController = mediaController,
                    testBenchActive = testBenchActive,
                    localWebUrl = localWebUrl,
                    onConnectWifi = onConnectWifi,
                    onDisconnectAll = onDisconnectAll,
                    onScanBle = onScanBle,
                    onConnectBtDevice = onConnectBtDevice,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onAddCustomMap = onAddCustomMap,
                    onRemoveCustomMap = onRemoveCustomMap,
                    onOpenWebNow = onOpenWebNow,
                    onSetAutoConnectWifi = onSetAutoConnectWifi,
                    onSetAutoLaunchWeb = onSetAutoLaunchWeb,
                    onSetPreferEsp32Web = onSetPreferEsp32Web,
                    onSetWebTarget = onSetWebTarget,
                    onSetLayoutMode = onSetLayoutMode,
                    onSetHideSystemBars = onSetHideSystemBars,
                    onSetInclinometerStyle = onSetInclinometerStyle,
                    onCalibrateInclinometerZero = onCalibrateInclinometerZero,
                    onResetInclinometerCalibration = onResetInclinometerCalibration,
                    onSelectMapApp = onSelectMapApp,
                    onToggleTestBench = onToggleTestBench,
                    modifier = Modifier.weight(1f)
                )
            } else if (showSplit && isLandscapeOrTablet) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactLeftPanel(
                        telemetry = telemetry,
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
                        wifiConnected = wifiConnected,
                        wifiStatus = wifiStatus,
                        wifiDevices = wifiDevices,
                        btConnected = btConnected,
                        btScanning = btScanning,
                        btStatus = btStatus,
                        btDevices = btDevices,
                        navState = navState,
                        mediaController = mediaController,
                        testBenchActive = testBenchActive,
                        localWebUrl = localWebUrl,
                        onConnectWifi = onConnectWifi,
                        onDisconnectAll = onDisconnectAll,
                        onScanBle = onScanBle,
                        onConnectBtDevice = onConnectBtDevice,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onAddCustomMap = onAddCustomMap,
                        onRemoveCustomMap = onRemoveCustomMap,
                        onOpenWebNow = onOpenWebNow,
                        onSetAutoConnectWifi = onSetAutoConnectWifi,
                        onSetAutoLaunchWeb = onSetAutoLaunchWeb,
                        onSetPreferEsp32Web = onSetPreferEsp32Web,
                        onSetWebTarget = onSetWebTarget,
                        onSetLayoutMode = onSetLayoutMode,
                        onSetHideSystemBars = onSetHideSystemBars,
                        onSetInclinometerStyle = onSetInclinometerStyle,
                        onCalibrateInclinometerZero = onCalibrateInclinometerZero,
                        onResetInclinometerCalibration = onResetInclinometerCalibration,
                        onSelectMapApp = onSelectMapApp,
                        onToggleTestBench = onToggleTestBench,
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ClusterSurface.copy(alpha = 0.55f))
                            .border(1.dp, ClusterBezel, RoundedCornerShape(16.dp))
                    )
                }
            } else {
                FullMainClusterView(
                    telemetry = telemetry,
                    inclinometerStyle = settings.inclinometerStyle,
                    currentTime = currentTime,
                    isWide = isLandscapeOrTablet,
                    onToggleTestFlag = onToggleTestFlag,
                    onCompassClick = {
                        if (isLandscapeOrTablet) {
                            onSetLayoutMode(DashboardLayoutMode.SPLIT_DUAL)
                        } else {
                            portraitRightPaneOpen = true
                        }
                        scope.launch { pagerState.animateScrollToPage(2) }
                    },
                    onInclinometerClick = {
                        if (isLandscapeOrTablet) {
                            onSetLayoutMode(DashboardLayoutMode.SPLIT_DUAL)
                        } else {
                            portraitRightPaneOpen = true
                        }
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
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

            IconButton(
                onClick = onToggleSplit,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ClusterSurface)
                    .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                    .testTag("toggle_layout_button")
            ) {
                Icon(
                    imageVector = if (showSplit || portraitRightPaneOpen) Icons.Default.Dashboard else Icons.Default.ViewSidebar,
                    contentDescription = "Переключить вид",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ClusterSurface)
                    .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                    .testTag("open_menu_button")
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Меню ESP32", tint = TextPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun FullMainClusterView(
    telemetry: VehicleTelemetry,
    inclinometerStyle: Int,
    currentTime: String,
    isWide: Boolean,
    onToggleTestFlag: (String) -> Unit,
    onCompassClick: () -> Unit,
    onInclinometerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = telemetry.dataSource != TelemetrySource.DISCONNECTED

    if (isWide) {
        Column(
            modifier = modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RearAxleIndicator(
                    engaged = telemetry.rearAxleEngaged,
                    compact = true,
                    onClick = { onToggleTestFlag("rear") },
                    modifier = Modifier.testTag("rear_axle_indicator")
                )
                TurnAndHazardStrip(
                    leftOn = telemetry.leftTurnSignal,
                    rightOn = telemetry.rightTurnSignal,
                    hazardOn = telemetry.hazardLights,
                    onLeftClick = { onToggleTestFlag("turnL") },
                    onHazardClick = { onToggleTestFlag("haz") },
                    onRightClick = { onToggleTestFlag("turnR") }
                )
                DiffLockIndicator(
                    engaged = telemetry.diffLockEngaged,
                    compact = true,
                    onClick = { onToggleTestFlag("lock") },
                    modifier = Modifier.testTag("diff_lock_indicator")
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                val dialSize = min(maxWidth * 0.45f, maxHeight * 0.98f)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Wings: Oil Temp, Compass heading, Fuel
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        CurvedWingGauge(
                            valueText = "${telemetry.oilTempC} °C",
                            unitText = "МАСЛО",
                            fraction = (telemetry.oilTempC - 60f) / 60f,
                            isLeftSide = true,
                            isWarning = telemetry.oilTempC > 110,
                            redZoneAtEnd = true,
                            tickLabels = listOf("60", "90", "120"),
                            icon = Icons.Default.Thermostat,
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
                                .clickable(onClick = onCompassClick)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("КУРС", fontFamily = Exo2FontFamily, fontSize = 10.sp, color = TextSecondary)
                            Text(
                                text = "${((telemetry.headingDeg % 360 + 360) % 360).roundToInt()}° ${telemetry.compassDirectionRu()}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = LuazAmber
                            )
                        }
                        CurvedWingGauge(
                            valueText = "${telemetry.fuelPercent} %",
                            unitText = "ТОПЛИВО",
                            fraction = telemetry.fuelPercent / 100f,
                            isLeftSide = true,
                            isWarning = isConnected && telemetry.fuelPercent < 15,
                            redZoneAtStart = true,
                            tickLabels = listOf("E", "1/2", "1/1"),
                            icon = Icons.Default.LocalGasStation,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }

                    // Center Dial sized cleanly to available box
                    Box(
                        modifier = Modifier.size(dialSize),
                        contentAlignment = Alignment.Center
                    ) {
                        TachometerSpeedometerDial(
                            telemetry = telemetry,
                            compact = dialSize < 240.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Right Wings: Oil Pressure, Clock, Voltmeter
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.Start
                    ) {
                        CurvedWingGauge(
                            valueText = "${formatOneDecimal(telemetry.oilPressureBar)} б",
                            unitText = "ДАВЛ.",
                            fraction = telemetry.oilPressureBar / 6f,
                            isLeftSide = false,
                            isWarning = isConnected && telemetry.oilPressureBar < 1.0f,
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
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("ВРЕМЯ", fontFamily = Exo2FontFamily, fontSize = 10.sp, color = TextSecondary)
                            Text(
                                text = currentTime,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )
                        }
                        CurvedWingGauge(
                            valueText = "${formatOneDecimal(telemetry.voltage)} В",
                            unitText = "ВОЛЬТ",
                            fraction = (telemetry.voltage - 10f) / 6f,
                            isLeftSide = false,
                            isWarning = isConnected && (telemetry.voltage < 11.8f || telemetry.voltage > 15.2f),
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
                    compact = true,
                    onClick = { onToggleTestFlag("low") },
                    modifier = Modifier.testTag("low_range_indicator")
                )
                LuazInclinometerCard(
                    pitchDeg = telemetry.pitchDeg,
                    rollDeg = telemetry.rollDeg,
                    styleId = inclinometerStyle,
                    modifier = Modifier.clickable(onClick = onInclinometerClick)
                )
                BrakeIndicator(
                    engaged = telemetry.brakesEngaged,
                    compact = true,
                    onClick = { onToggleTestFlag("brake") },
                    modifier = Modifier.testTag("brake_indicator")
                )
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

            TachometerSpeedometerDial(
                telemetry = telemetry,
                compact = false,
                modifier = Modifier.fillMaxWidth(0.84f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ClusterSurface)
                        .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                        .clickable(onClick = onCompassClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("КУРС", fontSize = 10.sp, color = TextSecondary)
                        Text(
                            text = "${((telemetry.headingDeg % 360 + 360) % 360).roundToInt()}° ${telemetry.compassDirectionRu()}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = LuazAmber
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ClusterSurface)
                        .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ВРЕМЯ", fontSize = 10.sp, color = TextSecondary)
                        Text(
                            text = currentTime,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                    }
                }
            }

            CompactFourBarGrid(telemetry = telemetry)

            LuazInclinometerCard(
                pitchDeg = telemetry.pitchDeg,
                rollDeg = telemetry.rollDeg,
                styleId = inclinometerStyle,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onInclinometerClick)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RearAxleIndicator(engaged = telemetry.rearAxleEngaged, onClick = { onToggleTestFlag("rear") })
                DiffLockIndicator(engaged = telemetry.diffLockEngaged, onClick = { onToggleTestFlag("lock") })
                LowRangeIndicator(engaged = telemetry.lowGearEngaged, onClick = { onToggleTestFlag("low") })
                BrakeIndicator(engaged = telemetry.brakesEngaged, onClick = { onToggleTestFlag("brake") })
            }
        }
    }
}

@Composable
private fun CompactLeftPanel(
    telemetry: VehicleTelemetry,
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

            CompactFourBarGrid(telemetry = telemetry)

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
    localWebUrl: String,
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
    onSetHideSystemBars: (Boolean) -> Unit,
    onSetInclinometerStyle: (Int) -> Unit,
    onCalibrateInclinometerZero: () -> Unit,
    onResetInclinometerCalibration: () -> Unit,
    onSelectMapApp: (String) -> Unit,
    onToggleTestBench: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val pageCount = rightPaneLabels.size
    Column(modifier = modifier) {
        // Clear top tab strip so every page is readable and directly tappable in landscape
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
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

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> MenuSettingsPage(
                    telemetry = telemetry,
                    settings = settings,
                    customMaps = customMaps,
                    wifiConnected = wifiConnected,
                    wifiStatus = wifiStatus,
                    wifiDevices = wifiDevices,
                    btConnected = btConnected,
                    btScanning = btScanning,
                    btStatus = btStatus,
                    btDevices = btDevices,
                    testBenchActive = testBenchActive,
                    localWebUrl = localWebUrl,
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
                    onSetHideSystemBars = onSetHideSystemBars,
                    onSetInclinometerStyle = onSetInclinometerStyle,
                    onCalibrateInclinometerZero = onCalibrateInclinometerZero,
                    onResetInclinometerCalibration = onResetInclinometerCalibration,
                    onSelectMapApp = onSelectMapApp,
                    onAddCustomMap = onAddCustomMap,
                    onRemoveCustomMap = onRemoveCustomMap,
                    onToggleTestBench = onToggleTestBench
                )
                1 -> InclinometerPage(
                    telemetry = telemetry,
                    styleId = settings.inclinometerStyle,
                    hasZeroCalibration = settings.hasInclinometerZero,
                    onCalibrateZero = onCalibrateInclinometerZero,
                    onResetZero = onResetInclinometerCalibration
                )
                2 -> CompassPage(telemetry = telemetry)
                3 -> NavigationMapPage(
                    navState = navState,
                    headingDeg = telemetry.headingDeg,
                    speedKmh = telemetry.speedKmh,
                    selectedMapAppId = settings.selectedMapAppId,
                    customMaps = customMaps,
                    onRequestLocationPermission = onRequestLocationPermission
                )
                4 -> MediaPlayerPage(mediaController = mediaController)
                else -> AccelerationGMeterPage(telemetry = telemetry)
            }
        }

        // Bottom quick arrow & dot bar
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
