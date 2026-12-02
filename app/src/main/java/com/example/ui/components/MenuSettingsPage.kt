package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.connectivity.MapAppEntry
import com.example.connectivity.MapAppHelper
import com.example.model.DashboardLayoutMode
import com.example.model.DashboardSettings
import com.example.model.DiscoveredDevice
import com.example.model.TelemetrySource
import com.example.model.VehicleTelemetry
import com.example.model.WebLaunchTarget
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.ClusterSurfaceElevated
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreen
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MenuSettingsPage(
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
    testBenchActive: Boolean,
    localWebUrl: String,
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
    onSetHideSystemBars: (Boolean) -> Unit,
    onSetInclinometerStyle: (Int) -> Unit,
    onCalibrateInclinometerZero: () -> Unit,
    onResetInclinometerCalibration: () -> Unit,
    onSelectMapApp: (String) -> Unit,
    onAddCustomMap: (MapAppEntry) -> Unit,
    onRemoveCustomMap: (String) -> Unit,
    onToggleTestBench: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hostInput by remember(settings.esp32Host) { mutableStateOf(settings.esp32Host) }
    var portInput by remember(settings.esp32Port) { mutableStateOf(settings.esp32Port.toString()) }
    var showSketchDialog by remember { mutableStateOf(false) }
    var showAddMapDialog by remember { mutableStateOf(false) }

    val availableMaps = remember(customMaps) {
        val installed = MapAppHelper.discoverInstalledNavApps(context)
        buildList {
            add(MapAppEntry(id = "builtin:gps", label = "GPS-трек (офлайн сетка)", isBuiltInDefault = true))
            addAll(MapAppHelper.defaultWebMaps())
            addAll(installed)
            addAll(customMaps)
        }.distinctBy { it.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
            .testTag("page_menu"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "НАСТРОЙКИ И ПОДКЛЮЧЕНИЕ",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
                color = TextSecondary
            )
            val statusColor = when (telemetry.dataSource) {
                TelemetrySource.DISCONNECTED -> TextMuted
                TelemetrySource.TEST_BENCH -> LuazAmber
                else -> LuazGreen
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(statusColor.copy(alpha = 0.15f))
                    .border(1.dp, statusColor.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = telemetry.dataSource.label,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
        }

        // Instant Web-Interface Auto-Launch & Fullscreen Card
        SectionCard(title = "WEB-ИНТЕРФЕЙС И ЭКРАН") {
            Text(
                text = "При обнаружении ESP32 приложение автоматически открывает приборную панель как Web-интерфейс.",
                fontFamily = Exo2FontFamily,
                fontSize = 11.sp,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            SettingSwitchRow(
                label = "Автозапуск Web при подключении",
                checked = settings.autoLaunchWebOnConnect,
                onCheckedChange = onSetAutoLaunchWeb
            )
            SettingSwitchRow(
                label = "Открывать страницу ESP32 (если есть)",
                checked = settings.preferEsp32HostedWebUi,
                onCheckedChange = onSetPreferEsp32Web
            )
            SettingSwitchRow(
                label = "Скрывать кнопки Назад/Домой (полный экран)",
                checked = settings.hideSystemBars,
                onCheckedChange = onSetHideSystemBars
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = settings.webLaunchTarget == WebLaunchTarget.EMBEDDED_WEBVIEW,
                    onClick = { onSetWebTarget(WebLaunchTarget.EMBEDDED_WEBVIEW) },
                    label = { Text("Встроенный WebView", fontSize = 11.sp) },
                    colors = chipColors(),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = settings.webLaunchTarget == WebLaunchTarget.EXTERNAL_BROWSER,
                    onClick = { onSetWebTarget(WebLaunchTarget.EXTERNAL_BROWSER) },
                    label = { Text("Браузер (Chrome)", fontSize = 11.sp) },
                    colors = chipColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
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
            Text(
                text = "Локальный сервер: $localWebUrl",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = TextMuted
            )
        }

        // Map & Navigation App Selection (moved from Карта tab into Меню)
        SectionCard(title = "НАСТРОЙКА ВКЛАДКИ «КАРТА»") {
            Text(
                text = "Выберите навигатор или веб-карту для вкладки «Карта» (Яндекс, Google, 2ГИС, OsmAnd или любой URL):",
                fontFamily = Exo2FontFamily,
                fontSize = 11.sp,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                availableMaps.forEach { entry ->
                    val selected = settings.selectedMapAppId == entry.id
                    val isCustom = customMaps.any { it.id == entry.id }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) LuazAmber.copy(alpha = 0.14f) else ClusterBg)
                            .border(1.dp, if (selected) LuazAmber else ClusterBezel, RoundedCornerShape(9.dp))
                            .clickable { onSelectMapApp(entry.id) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.label,
                                fontFamily = Exo2FontFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (selected) LuazAmber else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = entry.packageName ?: entry.webUrl ?: "Встроенный трек"
                            Text(
                                text = sub,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isCustom) {
                                IconButton(
                                    onClick = { onRemoveCustomMap(entry.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Удалить", tint = TextMuted, modifier = Modifier.size(15.dp))
                                }
                            }
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Выбрано", tint = LuazAmber, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = { showAddMapDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_map_app_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Добавить приложение или URL карты", color = TextPrimary, fontSize = 12.sp)
            }
        }

        // Wi-Fi ESP32 Connection Card
        SectionCard(title = "WI-FI (ESP32 WEBSOCKET / HTTP)") {
            Text(wifiStatus, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = if (wifiConnected) LuazGreen else TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hostInput,
                    onValueChange = { hostInput = it },
                    label = { Text("IP ESP32", fontSize = 11.sp) },
                    singleLine = true,
                    colors = fieldColors(),
                    modifier = Modifier.weight(2f)
                )
                OutlinedTextField(
                    value = portInput,
                    onValueChange = { portInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Порт", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            SettingSwitchRow(
                label = "Автопоиск ESP32 в Wi-Fi (mDNS / AP)",
                checked = settings.autoConnectWifi,
                onCheckedChange = onSetAutoConnectWifi
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onConnectWifi(hostInput, portInput.toIntOrNull() ?: 80) },
                    colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("connect_wifi_button")
                ) {
                    Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Подключить", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (wifiConnected || btConnected) {
                    OutlinedButton(
                        onClick = onDisconnectAll,
                        modifier = Modifier.weight(0.7f)
                    ) {
                        Text("Откл.", fontSize = 12.sp, color = LuazRed)
                    }
                }
            }
            if (wifiDevices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                wifiDevices.forEach { dev ->
                    DeviceRow(dev) {
                        val parts = dev.address.split(":")
                        onConnectWifi(parts.firstOrNull() ?: "192.168.4.1", parts.getOrNull(1)?.toIntOrNull() ?: 80)
                    }
                }
            }
        }

        // Bluetooth ESP32 Connection Card
        SectionCard(title = "BLUETOOTH (ESP32 BLE / SPP)") {
            Text(btStatus, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = if (btConnected) LuazGreen else TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onScanBle,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scan_ble_button")
            ) {
                Icon(
                    if (btScanning) Icons.Default.BluetoothSearching else Icons.Default.Bluetooth,
                    contentDescription = null,
                    tint = LuazAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (btScanning) "Идёт поиск BLE..." else "Найти ESP32 по Bluetooth",
                    color = TextPrimary,
                    fontSize = 12.sp
                )
            }
            btDevices.take(5).forEach { dev ->
                DeviceRow(dev) { onConnectBtDevice(dev) }
            }
        }

        // Test Bench + Sketch + Layout
        SectionCard(title = "РАСКЛАДКА, ТЕСТ И ПРОШИВКА") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleTestBench,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (testBenchActive) LuazRed else ClusterSurfaceElevated,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_bench_button")
                ) {
                    Icon(
                        if (testBenchActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (testBenchActive) "Стоп тест" else "Тест-стенд", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showSketchDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Код ESP32", color = TextPrimary, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Режим раскладки:", fontSize = 11.sp, color = TextSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DashboardLayoutMode.entries.forEach { mode ->
                    val label = when (mode) {
                        DashboardLayoutMode.AUTO -> "Авто"
                        DashboardLayoutMode.FULL_MAIN -> "Главный"
                        DashboardLayoutMode.SPLIT_DUAL -> "Сплит"
                    }
                    FilterChip(
                        selected = settings.layoutMode == mode,
                        onClick = { onSetLayoutMode(mode) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = chipColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 10 Inclinometer Icon Styles & Horizon Calibration (moved exclusively here)
        SectionCard(title = "ИНКЛИНОМЕТР: КАЛИБРОВКА И ИКОНКА") {
            Text(
                text = "Установите планшет/телефон на панель автомобиля в нужное положение на ровной площадке и нажмите кнопку ниже, чтобы зафиксировать ноль (0° / 0°).",
                fontFamily = Exo2FontFamily,
                fontSize = 11.sp,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCalibrateInclinometerZero,
                    colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("menu_calibrate_zero_button")
                ) {
                    Text(
                        if (settings.hasInclinometerZero) "Обнулить снова (0°)" else "Зафиксировать ноль (0°)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (settings.hasInclinometerZero) {
                    OutlinedButton(
                        onClick = onResetInclinometerCalibration,
                        modifier = Modifier.weight(0.7f)
                    ) {
                        Text("Сброс", fontSize = 11.5.sp, color = TextPrimary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (styleId in 1..10) {
                    val selected = settings.inclinometerStyle == styleId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) LuazAmber.copy(alpha = 0.14f) else ClusterBg)
                            .border(
                                1.dp,
                                if (selected) LuazAmber else ClusterBezel,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSetInclinometerStyle(styleId) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = luazIconStyleNames[styleId - 1],
                            fontFamily = Exo2FontFamily,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) LuazAmber else TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        LuazStylePreviewIcon(styleId = styleId, color = if (selected) LuazAmber else TextSecondary)
                    }
                }
            }
        }
    }

    if (showSketchDialog) {
        Esp32ProtocolDialog(onDismiss = { showSketchDialog = false })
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
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ClusterSurface)
            .border(1.dp, ClusterBezel, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = title,
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            color = LuazAmber
        )
        Spacer(modifier = Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = Exo2FontFamily,
            fontSize = 12.sp,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ClusterBg,
                checkedTrackColor = LuazAmber,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = ClusterBg
            )
        )
    }
}

@Composable
private fun DeviceRow(device: DiscoveredDevice, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ClusterBg)
            .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(device.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text("${device.transport} • ${device.address}", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TextMuted)
        }
        Text("ПОДКЛ.", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LuazAmber)
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = LuazAmber.copy(alpha = 0.2f),
    selectedLabelColor = LuazAmber,
    containerColor = ClusterBg,
    labelColor = TextSecondary
)

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LuazAmber,
    unfocusedBorderColor = ClusterBezel,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = LuazAmber,
    unfocusedLabelColor = TextSecondary
)
