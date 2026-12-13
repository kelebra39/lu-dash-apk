package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.connectivity.MapAppEntry
import com.example.connectivity.MapAppHelper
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
import com.example.ui.screens.luazMultiTapGestures
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreen
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

enum class SettingsCategory(
    val title: String,
    val icon: ImageVector
) {
    APPEARANCE("Вид и яркость", Icons.Default.Dashboard),
    VEHICLE("Автомобиль и ТО", Icons.Default.DirectionsCar),
    TRIP_AND_LOG("Поездка и лог", Icons.Default.Timeline),
    MAP("Карта и навигация", Icons.Default.Map),
    ESP32("ESP32: Скетч и OTA", Icons.Default.Memory),
    WEB_UI("Web-интерфейс", Icons.Default.OpenInBrowser),
    BUTTONS("Кнопки руля", Icons.Default.Tune),
    INCLINOMETER("Инклинометр (Уклон)", Icons.Default.Explore)
}

@Composable
fun MenuSettingsPage(
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    customMaps: List<MapAppEntry>,
    phoneSensors: PhoneSensorData,
    brightnessOutput: BrightnessOutput,
    navState: NavigationState,
    tripSummary: TripSummaryStats,
    logSamples: List<TelemetryLogSample>,
    wifiConnected: Boolean,
    wifiStatus: String,
    wifiDevices: List<DiscoveredDevice>,
    btConnected: Boolean,
    btScanning: Boolean,
    btStatus: String,
    btDevices: List<DiscoveredDevice>,
    testBenchActive: Boolean,
    localWebUrl: String,
    onCloseMenu: () -> Unit,
    onConnectWifi: (String, Int) -> Unit,
    onDisconnectAll: () -> Unit,
    onScanBle: () -> Unit,
    onConnectBtDevice: (DiscoveredDevice) -> Unit,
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
    onDoubleTap: () -> Unit,
    onTripleTap: () -> Unit,
    onSetHideSystemBars: (Boolean) -> Unit,
    onSetInclinometerStyle: (Int) -> Unit,
    onCalibrateInclinometerZero: () -> Unit,
    onResetInclinometerCalibration: () -> Unit,
    onSelectMapApp: (String) -> Unit,
    onAddCustomMap: (MapAppEntry) -> Unit,
    onRemoveCustomMap: (String) -> Unit,
    onToggleTestBench: () -> Unit,
    onSetButtonAction: (Int, SteeringAction) -> Unit,
    onTriggerSteeringButton: (Int) -> Unit,
    onSaveButtonsAndInvMask: (List<Int>, List<Int>, Int) -> Unit,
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
    onOpenTripPopup: () -> Unit = {},
    onExportCsvLog: () -> Unit = {},
    onClearCsvLog: () -> Unit = {},
    onExportBackupJson: () -> Unit = {},
    onImportBackupJson: () -> Unit = {},
    onSetSplashDurationSec: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var hostInput by remember(settings.esp32Host) { mutableStateOf(settings.esp32Host) }
    var portInput by remember(settings.esp32Port) { mutableStateOf(settings.esp32Port.toString()) }
    var showAddMapDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedCategory) {
        onSetLiveRawPolling(
            selectedCategory == SettingsCategory.ESP32 || selectedCategory == SettingsCategory.BUTTONS
        )
    }
    DisposableEffect(Unit) {
        onDispose { onSetLiveRawPolling(false) }
    }

    val availableMaps = remember(customMaps) {
        val installed = MapAppHelper.discoverInstalledNavApps(context)
        buildList {
            add(MapAppEntry(id = "builtin:gps", label = "GPS-трек (офлайн сетка)", isBuiltInDefault = true))
            addAll(MapAppHelper.defaultWebMaps())
            addAll(installed)
            addAll(customMaps)
        }.distinctBy { it.id }
    }

    BackHandler {
        if (selectedCategory != null) {
            selectedCategory = null
        } else {
            onCloseMenu()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ClusterBg)
            .luazMultiTapGestures(
                onDoubleTap = onDoubleTap,
                onTripleTap = onTripleTap
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("page_menu")
    ) {
        MenuTopHeader(
            selectedCategory = selectedCategory,
            telemetry = telemetry,
            testBenchActive = testBenchActive,
            onBack = {
                if (selectedCategory != null) selectedCategory = null else onCloseMenu()
            },
            onToggleTestBench = onToggleTestBench,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        )

        if (selectedCategory == null) {
            MenuCategoryHub(
                settings = settings,
                tripSummary = tripSummary,
                logCount = logSamples.size,
                availableMaps = availableMaps,
                wifiConnected = wifiConnected,
                btConnected = btConnected,
                onSelectCategory = { selectedCategory = it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedCategory!!) {
                        SettingsCategory.APPEARANCE -> AppearanceCategoryScreen(
                            settings = settings,
                            phoneSensors = phoneSensors,
                            brightnessOutput = brightnessOutput,
                            onSetMainClusterTheme = onSetMainClusterTheme,
                            onSetDoubleTapAction = onSetDoubleTapAction,
                            onSetOrientationMode = onSetOrientationMode,
                            onSetLayoutMode = onSetLayoutMode,
                            onSetHideSystemBars = onSetHideSystemBars,
                            onSetBrightnessMode = onSetBrightnessMode,
                            onSetNightDimmerLevel = onSetNightDimmerLevel,
                            onSetBrightnessBounds = onSetBrightnessBounds,
                            onSetPerformanceProfile = onSetPerformanceProfile,
                            onSetIgnitionPowerMode = onSetIgnitionPowerMode,
                            onSetTripAutoPopupMode = onSetTripAutoPopupMode,
                            onSetSplashDurationSec = onSetSplashDurationSec
                        )
                        SettingsCategory.VEHICLE -> VehicleCategoryScreen(
                            telemetry = telemetry,
                            settings = settings,
                            onSetOdometerBaseKm = onSetOdometerBaseKm,
                            onAdjustOdometerKm = onAdjustOdometerKm,
                            onResetTripKm = onResetTripKm,
                            onSetWheelConfig = onSetWheelConfig,
                            onSetServiceNodeInterval = onSetServiceNodeInterval,
                            onMarkServiceNodeDoneNow = onMarkServiceNodeDoneNow,
                            onSetVehicleSpecsAndAlerts = onSetVehicleSpecsAndAlerts,
                            onOpenTripSummary = onOpenTripPopup,
                            onExportBackupJson = onExportBackupJson,
                            onImportBackupJson = onImportBackupJson
                        )
                        SettingsCategory.TRIP_AND_LOG -> TripAndLogCategoryScreen(
                            stats = tripSummary,
                            telemetry = telemetry,
                            settings = settings,
                            logSamples = logSamples,
                            onResetTripSummary = onResetTripSummary,
                            onOpenTripPopup = onOpenTripPopup,
                            onSetLogIntervalMode = onSetLogIntervalMode,
                            onExportCsvLog = onExportCsvLog,
                            onClearCsvLog = onClearCsvLog
                        )
                        SettingsCategory.MAP -> MapCategoryScreen(
                            settings = settings,
                            availableMaps = availableMaps,
                            customMaps = customMaps,
                            onSelectMapApp = onSelectMapApp,
                            onRemoveCustomMap = onRemoveCustomMap,
                            onOpenAddMapDialog = { showAddMapDialog = true }
                        )
                        SettingsCategory.ESP32 -> Esp32HubCategoryScreen(
                            telemetry = telemetry,
                            settings = settings,
                            navState = navState,
                            hostInput = hostInput,
                            portInput = portInput,
                            onHostChange = { hostInput = it },
                            onPortChange = { portInput = it },
                            wifiConnected = wifiConnected,
                            wifiStatus = wifiStatus,
                            wifiDevices = wifiDevices,
                            btConnected = btConnected,
                            btScanning = btScanning,
                            btStatus = btStatus,
                            btDevices = btDevices,
                            esp32RawSnapshot = esp32RawSnapshot,
                            esp32DeviceInfo = esp32DeviceInfo,
                            esp32CalStatus = esp32CalStatus,
                            esp32CalBusy = esp32CalBusy,
                            esp32OtaProgress = esp32OtaProgress,
                            esp32OtaStatus = esp32OtaStatus,
                            onConnectWifi = { onConnectWifi(hostInput, portInput.toIntOrNull() ?: 80) },
                            onDisconnectAll = onDisconnectAll,
                            onScanBle = onScanBle,
                            onConnectBtDevice = onConnectBtDevice,
                            onSetAutoConnectWifi = onSetAutoConnectWifi,
                            onReadFromEsp32 = onReadEsp32Calibration,
                            onCalibrateSpeedByRef = onCalibrateSpeedByRef,
                            onSaveAndSendCalibration = onSaveAndSendEsp32Calibration,
                            onSaveEsp32Pins = onSaveEsp32Pins,
                            onPickOtaFirmware = onPickOtaFirmware,
                            onRebootEsp32 = onRebootEsp32,
                            onFactoryResetEsp32 = onFactoryResetEsp32,
                            onSetEsp32SimMode = onSetEsp32SimMode
                        )
                        SettingsCategory.WEB_UI -> WebUiCategoryScreen(
                            settings = settings,
                            localWebUrl = localWebUrl,
                            onSetAutoLaunchWeb = onSetAutoLaunchWeb,
                            onSetPreferEsp32Web = onSetPreferEsp32Web,
                            onSetWebTarget = onSetWebTarget,
                            onOpenWebNow = onOpenWebNow
                        )
                        SettingsCategory.BUTTONS -> SteeringButtonsCategoryScreen(
                            telemetry = telemetry,
                            settings = settings,
                            rawSnapshot = esp32RawSnapshot,
                            calStatus = esp32CalStatus,
                            calBusy = esp32CalBusy,
                            onReadFromEsp32 = onReadEsp32Calibration,
                            onSetButtonAction = onSetButtonAction,
                            onTriggerSteeringButton = onTriggerSteeringButton,
                            onSaveButtonsAndInvMask = onSaveButtonsAndInvMask
                        )
                        SettingsCategory.INCLINOMETER -> InclinometerCategoryScreen(
                            settings = settings,
                            telemetry = telemetry,
                            onCalibrateZero = onCalibrateInclinometerZero,
                            onResetCalibration = onResetInclinometerCalibration,
                            onSetInclinometerStyle = onSetInclinometerStyle
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showAddMapDialog) {
        AddMapOrAppDialog(
            onDismiss = { showAddMapDialog = false },
            onAddEntry = { entry ->
                onAddCustomMap(entry)
                onSelectMapApp(entry.id)
                showAddMapDialog = false
            }
        )
    }
}

@Composable
private fun MenuTopHeader(
    selectedCategory: SettingsCategory?,
    telemetry: VehicleTelemetry,
    testBenchActive: Boolean,
    onBack: () -> Unit,
    onToggleTestBench: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = when (telemetry.dataSource) {
        TelemetrySource.DISCONNECTED -> TextMuted
        TelemetrySource.TEST_BENCH -> LuazAmber
        else -> LuazGreen
    }

    val backPill: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(ClusterSurface)
                .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                .clickable(onClick = onBack)
                .padding(horizontal = 12.dp, vertical = 9.dp)
                .testTag(if (selectedCategory != null) "menu_back_category_button" else "close_settings_menu_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = LuazAmber, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (selectedCategory != null) "Категории" else "На приборы",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                color = TextPrimary
            )
        }
    }

    val statusPill: @Composable (Modifier) -> Unit = { m ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = m
                .clip(RoundedCornerShape(999.dp))
                .background(statusColor.copy(alpha = 0.14f))
                .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                .padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(statusColor))
            Text(
                text = telemetry.dataSource.label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                color = statusColor
            )
        }
    }

    val testBenchPill: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (testBenchActive) LuazRed.copy(alpha = 0.2f) else ClusterSurface)
                .border(1.dp, if (testBenchActive) LuazRed else ClusterBezel, RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleTestBench)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("test_bench_button")
        ) {
            Icon(
                imageVector = if (testBenchActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = null,
                tint = if (testBenchActive) LuazRed else LuazAmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (testBenchActive) "Стоп тест" else "Тест-стенд",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                softWrap = false,
                color = if (testBenchActive) LuazRed else TextPrimary
            )
        }
    }

    BoxWithConstraints(modifier = modifier) {
        if (maxWidth >= 700.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    backPill()
                    Text(
                        text = selectedCategory?.title?.uppercase() ?: "МЕНЮ НАСТРОЕК",
                        fontFamily = Exo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 0.8.sp,
                        color = LuazAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    statusPill(Modifier)
                    testBenchPill()
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    backPill()
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = selectedCategory?.title?.uppercase() ?: "МЕНЮ НАСТРОЕК",
                        fontFamily = Exo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 0.6.sp,
                        color = LuazAmber,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ClusterSurface.copy(alpha = 0.55f))
                        .border(1.dp, ClusterBezel, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    statusPill(Modifier.weight(1f, fill = false))
                    Spacer(modifier = Modifier.width(8.dp))
                    testBenchPill()
                }
            }
        }
    }
}

@Composable
private fun MenuCategoryHub(
    settings: DashboardSettings,
    tripSummary: TripSummaryStats,
    logCount: Int,
    availableMaps: List<MapAppEntry>,
    wifiConnected: Boolean,
    btConnected: Boolean,
    onSelectCategory: (SettingsCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedMapLabel = availableMaps.firstOrNull { it.id == settings.selectedMapAppId }?.label ?: "GPS-трек"
    val connSummary = when {
        wifiConnected -> "Wi-Fi (${settings.esp32Host}) • OTA • Скетч .ino"
        btConnected -> "BLE подключён • OTA • Скетч .ino"
        else -> "Wi-Fi/BLE • Скетч .ino • OTA • Датчики"
    }
    val incSummary = (if (settings.hasInclinometerZero) "Ноль задан • " else "Без обнуления • ") +
        luazIconStyleNames[(settings.inclinometerStyle - 1).coerceIn(0, luazIconStyleNames.lastIndex)]
    val minServiceLeft = minOf(
        settings.serviceEngineLastKm + settings.serviceEngineIntervalKm - settings.odometerBaseKm,
        settings.serviceGearboxLastKm + settings.serviceGearboxIntervalKm - settings.odometerBaseKm,
        settings.serviceHubsLastKm + settings.serviceHubsIntervalKm - settings.odometerBaseKm,
        settings.serviceGreaseLastKm + settings.serviceGreaseIntervalKm - settings.odometerBaseKm
    ).roundToInt()
    val serviceShort = if (minServiceLeft < 0) "ТО просрочено!" else "ТО через $minServiceLeft км"
    val vehicleSummary = "${settings.odometerBaseKm.roundToInt()} км • Колесо ${settings.wheelDiameterMm} мм • $serviceShort"
    val tripShort = "Макс G: ${String.format(java.util.Locale.US, "%.2f", tripSummary.maxTotalG)}g • Лог: $logCount точек"

    val items = listOf(
        Triple(SettingsCategory.APPEARANCE, "${settings.mainClusterTheme.label} • ${settings.brightnessMode.label}", LuazAmber),
        Triple(SettingsCategory.VEHICLE, vehicleSummary, if (minServiceLeft < 0) LuazRed else Color(0xFFFB923C)),
        Triple(SettingsCategory.TRIP_AND_LOG, tripShort, Color(0xFF60A5FA)),
        Triple(SettingsCategory.MAP, selectedMapLabel, Color(0xFF38BDF8)),
        Triple(SettingsCategory.ESP32, connSummary, if (wifiConnected || btConnected) LuazGreen else LuazAmber),
        Triple(
            SettingsCategory.WEB_UI,
            (if (settings.autoLaunchWebOnConnect) "Автозапуск: ВКЛ • " else "Автозапуск: ВЫКЛ • ") + settings.webLaunchTarget.label,
            Color(0xFFA78BFA)
        ),
        Triple(SettingsCategory.BUTTONS, "6 кнопок руля + обучение мВ", Color(0xFF34D399)),
        Triple(SettingsCategory.INCLINOMETER, incSummary, Color(0xFFFBBF24))
    )

    BoxWithConstraints(modifier = modifier.verticalScroll(rememberScrollState())) {
        val cols = if (maxWidth >= 520.dp) 2 else 1
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.chunked(cols).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { (cat, summary, accent) ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ClusterSurface)
                                .border(1.dp, ClusterBezel, RoundedCornerShape(14.dp))
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("settings_cat_${cat.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.14f))
                                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(cat.icon, contentDescription = cat.title, tint = accent, modifier = Modifier.size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.title,
                                        fontFamily = Exo2FontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = summary,
                                        fontFamily = Exo2FontFamily,
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Открыть", tint = TextMuted, modifier = Modifier.size(22.dp))
                        }
                    }
                    if (rowItems.size < cols) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MapCategoryScreen(
    settings: DashboardSettings,
    availableMaps: List<MapAppEntry>,
    customMaps: List<MapAppEntry>,
    onSelectMapApp: (String) -> Unit,
    onRemoveCustomMap: (String) -> Unit,
    onOpenAddMapDialog: () -> Unit
) {
    LuazSectionCard(title = "НАВИГАТОР ИЛИ ВЕБ-КАРТА") {
        val currentMap = availableMaps.firstOrNull { it.id == settings.selectedMapAppId }
        LuazDropdownField(
            label = "Карта для вкладки «Карта»",
            selectedLabel = currentMap?.label ?: "GPS-трек (офлайн сетка)",
            options = availableMaps.map { it.id to it.label },
            onSelect = onSelectMapApp,
            anchorTestTag = "dropdown_map_app"
        )

        if (customMaps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text("Добавленные вручную:", fontFamily = Exo2FontFamily, fontSize = 11.sp, color = TextMuted)
            Spacer(modifier = Modifier.height(4.dp))
            customMaps.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ClusterBg)
                        .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(entry.label, fontSize = 12.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onRemoveCustomMap(entry.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Удалить", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onOpenAddMapDialog,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_map_app_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Добавить приложение или URL карты", color = TextPrimary, fontSize = 12.5.sp)
        }
    }
}

@Composable
private fun WebUiCategoryScreen(
    settings: DashboardSettings,
    localWebUrl: String,
    onSetAutoLaunchWeb: (Boolean) -> Unit,
    onSetPreferEsp32Web: (Boolean) -> Unit,
    onSetWebTarget: (WebLaunchTarget) -> Unit,
    onOpenWebNow: () -> Unit
) {
    LuazSectionCard(title = "АВТОЗАПУСК И WEB-ПАНЕЛЬ") {
        Text(
            text = "При обнаружении ESP32 приложение может автоматически открывать приборную панель в виде Web-интерфейса.",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuazYesNoDropdown(
                label = "Автозапуск Web при связи",
                value = settings.autoLaunchWebOnConnect,
                onValueChange = onSetAutoLaunchWeb,
                modifier = Modifier.weight(1f)
            )
            LuazYesNoDropdown(
                label = "Страница самого ESP32",
                value = settings.preferEsp32HostedWebUi,
                onValueChange = onSetPreferEsp32Web,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LuazDropdownField(
            label = "Где открывать Web-панель",
            selectedLabel = settings.webLaunchTarget.label,
            options = WebLaunchTarget.entries.map { it to it.label },
            onSelect = onSetWebTarget,
            anchorTestTag = "dropdown_web_target"
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onOpenWebNow,
            colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_web_ui_button")
        ) {
            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Открыть Web-интерфейс сейчас", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("Локальный сервер: $localWebUrl", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TextMuted)
    }
}

@Composable
private fun InclinometerCategoryScreen(
    settings: DashboardSettings,
    telemetry: VehicleTelemetry,
    onCalibrateZero: () -> Unit,
    onResetCalibration: () -> Unit,
    onSetInclinometerStyle: (Int) -> Unit
) {
    LuazSectionCard(title = "КАЛИБРОВКА ГОРИЗОНТА (0°)") {
        Text(
            text = "Установите планшет в салоне автомобиля на ровной площадке и нажмите «Зафиксировать ноль (0°)».",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onCalibrateZero,
                colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("menu_calibrate_zero_button")
            ) {
                Text(
                    if (settings.hasInclinometerZero) "Обнулить снова (0°)" else "Зафиксировать ноль (0°)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (settings.hasInclinometerZero) {
                OutlinedButton(onClick = onResetCalibration, modifier = Modifier.weight(0.7f)) {
                    Text("Сброс", fontSize = 12.sp, color = TextPrimary)
                }
            }
        }
    }

    LuazSectionCard(title = "СИЛУЭТ ЛУАЗ НА ИНКЛИНОМЕТРЕ (10 ВАРИАНТОВ)") {
        val styleOptions = (1..10).map { id -> id to luazIconStyleNames[id - 1] }
        LuazDropdownField(
            label = "Выберите силуэт кузова ЛуАЗ-969М",
            selectedLabel = luazIconStyleNames[(settings.inclinometerStyle - 1).coerceIn(0, luazIconStyleNames.lastIndex)],
            options = styleOptions,
            onSelect = onSetInclinometerStyle,
            anchorTestTag = "dropdown_inclinometer_style"
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ClusterBg)
                .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Предпросмотр силуэта:", fontFamily = Exo2FontFamily, fontSize = 12.sp, color = TextSecondary)
            LuazStylePreviewIcon(styleId = settings.inclinometerStyle, color = LuazAmber)
        }
        Spacer(modifier = Modifier.height(8.dp))
        LuazInclinometerCard(
            pitchDeg = telemetry.pitchDeg,
            rollDeg = telemetry.rollDeg,
            styleId = settings.inclinometerStyle,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

