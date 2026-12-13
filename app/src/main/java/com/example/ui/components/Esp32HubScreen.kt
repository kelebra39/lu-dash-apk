package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.connectivity.NavigationState
import com.example.model.DashboardSettings
import com.example.model.DiscoveredDevice
import com.example.model.Esp32DeviceInfo
import com.example.model.Esp32PinConfig
import com.example.model.Esp32RawTelemetry
import com.example.model.VehicleTelemetry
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

private val gearModeOptions = listOf(
    0 to "0: Авто (концевики + скорость)",
    1 to "1: Только концевики 1–4 + R + L",
    2 to "2: Только по скорости"
)

@Composable
fun Esp32HubCategoryScreen(
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    navState: NavigationState,
    hostInput: String,
    portInput: String,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    wifiConnected: Boolean,
    wifiStatus: String,
    wifiDevices: List<DiscoveredDevice>,
    btConnected: Boolean,
    btScanning: Boolean,
    btStatus: String,
    btDevices: List<DiscoveredDevice>,
    esp32RawSnapshot: Esp32RawTelemetry?,
    esp32DeviceInfo: Esp32DeviceInfo?,
    esp32CalStatus: String?,
    esp32CalBusy: Boolean,
    esp32OtaProgress: Int?,
    esp32OtaStatus: String?,
    onConnectWifi: () -> Unit,
    onDisconnectAll: () -> Unit,
    onScanBle: () -> Unit,
    onConnectBtDevice: (DiscoveredDevice) -> Unit,
    onSetAutoConnectWifi: (Boolean) -> Unit,
    onReadFromEsp32: () -> Unit,
    onCalibrateSpeedByRef: (Float, Boolean) -> Int?,
    onSaveAndSendCalibration: (DashboardSettings) -> Unit,
    onSaveEsp32Pins: (Esp32PinConfig) -> Unit,
    onPickOtaFirmware: () -> Unit,
    onRebootEsp32: () -> Unit,
    onFactoryResetEsp32: () -> Unit,
    onSetEsp32SimMode: (Boolean) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = tabIndex == 0,
            onClick = { tabIndex = 0 },
            label = { Text("Связь и OTA", fontSize = 11.5.sp) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("esp32_tab_0")
        )
        FilterChip(
            selected = tabIndex == 1,
            onClick = { tabIndex = 1 },
            label = { Text("Датчики", fontSize = 11.5.sp) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("esp32_tab_1")
        )
        FilterChip(
            selected = tabIndex == 2,
            onClick = { tabIndex = 2 },
            label = { Text("Скетч (.ino)", fontSize = 11.5.sp) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("esp32_tab_2")
        )
    }

    when (tabIndex) {
        0 -> Esp32ConnectionOtaTab(
            settings = settings,
            hostInput = hostInput,
            portInput = portInput,
            onHostChange = onHostChange,
            onPortChange = onPortChange,
            wifiConnected = wifiConnected,
            wifiStatus = wifiStatus,
            wifiDevices = wifiDevices,
            btConnected = btConnected,
            btScanning = btScanning,
            btStatus = btStatus,
            btDevices = btDevices,
            esp32DeviceInfo = esp32DeviceInfo,
            esp32CalStatus = esp32CalStatus,
            esp32CalBusy = esp32CalBusy,
            esp32OtaProgress = esp32OtaProgress,
            esp32OtaStatus = esp32OtaStatus,
            onConnectWifi = onConnectWifi,
            onDisconnectAll = onDisconnectAll,
            onScanBle = onScanBle,
            onConnectBtDevice = onConnectBtDevice,
            onSetAutoConnectWifi = onSetAutoConnectWifi,
            onReadFromEsp32 = onReadFromEsp32,
            onSaveRuntimeSettings = onSaveAndSendCalibration,
            onPickOtaFirmware = onPickOtaFirmware,
            onRebootEsp32 = onRebootEsp32,
            onFactoryResetEsp32 = onFactoryResetEsp32,
            onSetEsp32SimMode = onSetEsp32SimMode
        )
        1 -> Esp32SensorsInputsTab(
            telemetry = telemetry,
            settings = settings,
            navState = navState,
            rawSnapshot = esp32RawSnapshot,
            calStatus = esp32CalStatus,
            calBusy = esp32CalBusy,
            onReadFromEsp32 = onReadFromEsp32,
            onCalibrateSpeedByRef = onCalibrateSpeedByRef,
            onSaveAndSendCalibration = onSaveAndSendCalibration
        )
        else -> Esp32SketchTab(
            settings = settings,
            onSaveEsp32Pins = onSaveEsp32Pins
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Esp32ConnectionOtaTab(
    settings: DashboardSettings,
    hostInput: String,
    portInput: String,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    wifiConnected: Boolean,
    wifiStatus: String,
    wifiDevices: List<DiscoveredDevice>,
    btConnected: Boolean,
    btScanning: Boolean,
    btStatus: String,
    btDevices: List<DiscoveredDevice>,
    esp32DeviceInfo: Esp32DeviceInfo?,
    esp32CalStatus: String?,
    esp32CalBusy: Boolean,
    esp32OtaProgress: Int?,
    esp32OtaStatus: String?,
    onConnectWifi: () -> Unit,
    onDisconnectAll: () -> Unit,
    onScanBle: () -> Unit,
    onConnectBtDevice: (DiscoveredDevice) -> Unit,
    onSetAutoConnectWifi: (Boolean) -> Unit,
    onReadFromEsp32: () -> Unit,
    onSaveRuntimeSettings: (DashboardSettings) -> Unit,
    onPickOtaFirmware: () -> Unit,
    onRebootEsp32: () -> Unit,
    onFactoryResetEsp32: () -> Unit,
    onSetEsp32SimMode: (Boolean) -> Unit
) {
    var gearMode by remember(settings.esp32GearMode) { mutableIntStateOf(settings.esp32GearMode.coerceIn(0, 2)) }
    var rpmDebInput by remember(settings.esp32RpmDebUs) { mutableStateOf(settings.esp32RpmDebUs.toString()) }
    var spdDebInput by remember(settings.esp32SpdDebUs) { mutableStateOf(settings.esp32SpdDebUs.toString()) }
    var rpmMinInput by remember(settings.esp32RpmMinCutoff) { mutableStateOf(settings.esp32RpmMinCutoff.toString()) }
    var txMsInput by remember(settings.esp32TxIntervalMs) { mutableStateOf(settings.esp32TxIntervalMs.toString()) }
    var apSsidInput by remember(settings.esp32ApSsid) { mutableStateOf(settings.esp32ApSsid) }
    var apPassInput by remember(settings.esp32ApPass) { mutableStateOf(settings.esp32ApPass) }
    var bleNameInput by remember(settings.esp32BleName) { mutableStateOf(settings.esp32BleName) }
    var showFactoryResetConfirm by remember { mutableStateOf(false) }

    // 1. Живая информация ESP32
    LuazSectionCard(title = "СОСТОЯНИЕ ПЛАТЫ ESP32 И ПАМЯТИ") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (esp32DeviceInfo != null) {
                    Text(
                        text = "${esp32DeviceInfo.chip} • v${esp32DeviceInfo.fw} • IP: ${esp32DeviceInfo.ip.ifEmpty { settings.esp32Host }}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = LuazGreen
                    )
                    Text(
                        text = "RAM: ${esp32DeviceInfo.freeHeap / 1024} КБ • Скетч: ${esp32DeviceInfo.sketchSize / 1024}/${(esp32DeviceInfo.sketchSize + esp32DeviceInfo.freeSketch) / 1024} КБ • Аптайм: ${esp32DeviceInfo.uptimeSec}с • Клиентов: ${esp32DeviceInfo.clients}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        text = "Нажмите «Опросить ESP32», чтобы загрузить прошивку, память и настройки с платы.",
                        fontFamily = Exo2FontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onReadFromEsp32,
                enabled = !esp32CalBusy,
                modifier = Modifier.height(48.dp).testTag("esp32_poll_info_button")
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Опросить", fontSize = 11.5.sp, color = TextPrimary)
            }
        }
        if (esp32CalStatus != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(esp32CalStatus, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = LuazAmber)
        }
    }

    // 2. OTA Firmware Update (.bin)
    LuazSectionCard(title = "OTA ОБНОВЛЕНИЕ ПРОШИВКИ ПО WI-FI (.BIN)") {
        Text(
            text = "Обновление прошивки «по воздуху» без USB-кабеля. В Arduino IDE выберите Скетч → Экспорт бинарного файла (.bin), выберите файл и загрузите на ESP32.",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onPickOtaFirmware,
            enabled = esp32OtaProgress == null,
            colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("esp32_ota_pick_button")
        ) {
            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (esp32OtaProgress != null) "Загрузка OTA ($esp32OtaProgress%)..." else "Выбрать .bin и прошить OTA",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (esp32OtaProgress != null) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (esp32OtaProgress.coerceIn(0, 100)) / 100f },
                color = LuazAmber,
                trackColor = ClusterBg,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
        }
        if (esp32OtaStatus != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = esp32OtaStatus,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                color = if (esp32OtaStatus.contains("Ошибка", true)) LuazRed else LuazGreen
            )
        }
    }

    // 3. Параметры прошивки ESP32 без перепрошивки (NVS Flash)
    LuazSectionCard(title = "НАСТРОЙКИ ПРОШИВКИ ESP32 НА ЛЕТУ (FLASH NVS)") {
        Text(
            text = "Обновляют логику ESP32 сразу без перепрошивки скетча. Смена SSID/пароля Wi-Fi или имени BLE вступает в силу после перезагрузки ESP32.",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        LuazDropdownField(
            label = "Режим определения передач КПП",
            selectedLabel = gearModeOptions.firstOrNull { it.first == gearMode }?.second ?: gearModeOptions[0].second,
            options = gearModeOptions,
            onSelect = { gearMode = it },
            anchorTestTag = "dropdown_esp32_gearmode"
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = rpmDebInput,
                onValueChange = { rpmDebInput = it.filter(Char::isDigit) },
                label = { Text("Антидребезг тахо (мкс)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = luazOutlinedFieldColors(),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = spdDebInput,
                onValueChange = { spdDebInput = it.filter(Char::isDigit) },
                label = { Text("Антидребезг спид. (мкс)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = luazOutlinedFieldColors(),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = rpmMinInput,
                onValueChange = { rpmMinInput = it.filter(Char::isDigit) },
                label = { Text("Отсечка тахо (об/мин)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = luazOutlinedFieldColors(),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = txMsInput,
                onValueChange = { txMsInput = it.filter(Char::isDigit) },
                label = { Text("Частота отправки (мс)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = luazOutlinedFieldColors(),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = apSsidInput,
                onValueChange = { apSsidInput = it.take(31) },
                label = { Text("Точка Wi-Fi AP (SSID)", fontSize = 10.sp) },
                singleLine = true,
                colors = luazOutlinedFieldColors(),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = apPassInput,
                onValueChange = { apPassInput = it.take(31) },
                label = { Text("Пароль AP (≥8 симв.)", fontSize = 10.sp) },
                singleLine = true,
                colors = luazOutlinedFieldColors(),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = bleNameInput,
            onValueChange = { bleNameInput = it.take(24) },
            label = { Text("Имя устройства Bluetooth (BLE)", fontSize = 10.sp) },
            singleLine = true,
            colors = luazOutlinedFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                val updated = settings.copy(
                    esp32GearMode = gearMode.coerceIn(0, 2),
                    esp32RpmDebUs = (rpmDebInput.toIntOrNull() ?: settings.esp32RpmDebUs).coerceIn(200, 10_000),
                    esp32SpdDebUs = (spdDebInput.toIntOrNull() ?: settings.esp32SpdDebUs).coerceIn(150, 10_000),
                    esp32RpmMinCutoff = (rpmMinInput.toIntOrNull() ?: settings.esp32RpmMinCutoff).coerceIn(0, 600),
                    esp32TxIntervalMs = (txMsInput.toIntOrNull() ?: settings.esp32TxIntervalMs).coerceIn(50, 500),
                    esp32ApSsid = apSsidInput.trim().ifEmpty { "LuAZ-969M-Dash" },
                    esp32ApPass = apPassInput.trim(),
                    esp32BleName = bleNameInput.trim().ifEmpty { "LuAZ-969M-ESP32" }
                )
                onSaveRuntimeSettings(updated)
            },
            enabled = !esp32CalBusy,
            colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("esp32_apply_runtime_button")
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Применить настройки на ESP32", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onRebootEsp32,
                enabled = !esp32CalBusy,
                modifier = Modifier.height(48.dp).testTag("esp32_reboot_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Перезагрузить", fontSize = 11.5.sp, color = TextPrimary)
            }
            OutlinedButton(
                onClick = { onSetEsp32SimMode(true) },
                enabled = !esp32CalBusy,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.DeveloperBoard, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Имитация ВКЛ", fontSize = 11.5.sp, color = TextPrimary)
            }
            OutlinedButton(
                onClick = { onSetEsp32SimMode(false) },
                enabled = !esp32CalBusy,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.Memory, contentDescription = null, tint = LuazGreen, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Датчики ВКЛ", fontSize = 11.5.sp, color = TextPrimary)
            }
            OutlinedButton(
                onClick = { showFactoryResetConfirm = true },
                enabled = !esp32CalBusy,
                modifier = Modifier.height(48.dp).testTag("esp32_factory_reset_button")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, tint = LuazRed, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Сброс Flash", fontSize = 11.5.sp, color = LuazRed)
            }
        }
    }

    // 4. WI-FI (ESP32 WEBSOCKET / HTTP)
    LuazSectionCard(title = "WI-FI (ESP32 WEBSOCKET / HTTP)") {
        Text(wifiStatus, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = if (wifiConnected) LuazGreen else TextSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = hostInput,
                onValueChange = onHostChange,
                label = { Text("IP ESP32", fontSize = 11.sp) },
                singleLine = true,
                colors = luazOutlinedFieldColors(),
                modifier = Modifier.weight(2f)
            )
            OutlinedTextField(
                value = portInput,
                onValueChange = { onPortChange(it.filter(Char::isDigit)) },
                label = { Text("Порт", fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = luazOutlinedFieldColors(),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LuazYesNoDropdown(
            label = "Автопоиск ESP32 в Wi-Fi (mDNS / AP)",
            value = settings.autoConnectWifi,
            onValueChange = onSetAutoConnectWifi
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onConnectWifi,
                colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("connect_wifi_button")
            ) {
                Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Подключить", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            if (wifiConnected || btConnected) {
                OutlinedButton(
                    onClick = onDisconnectAll,
                    modifier = Modifier.weight(0.7f).height(48.dp)
                ) {
                    Text("Откл.", fontSize = 12.sp, color = LuazRed)
                }
            }
        }
        wifiDevices.forEach { dev ->
            HubDeviceRow(dev) { onConnectWifi() }
        }
    }

    // 5. BLUETOOTH (ESP32 BLE / SPP)
    LuazSectionCard(title = "BLUETOOTH (ESP32 BLE / SPP)") {
        Text(btStatus, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = if (btConnected) LuazGreen else TextSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = onScanBle,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("scan_ble_button")
        ) {
            Icon(
                if (btScanning) Icons.Default.BluetoothSearching else Icons.Default.Bluetooth,
                contentDescription = null,
                tint = LuazAmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (btScanning) "Идёт поиск BLE..." else "Найти ESP32 по Bluetooth", color = TextPrimary, fontSize = 12.sp)
        }
        btDevices.take(6).forEach { dev ->
            HubDeviceRow(dev) { onConnectBtDevice(dev) }
        }
    }

    if (showFactoryResetConfirm) {
        AlertDialog(
            onDismissRequest = { showFactoryResetConfirm = false },
            containerColor = ClusterSurface,
            title = { Text("Сбросить настройки ESP32?", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, color = LuazRed) },
            text = {
                Text(
                    "Все калибровки, пороги кнопок, SSID и полярность во Flash-памяти ESP32 вернутся к заводским настройкам.",
                    fontFamily = Exo2FontFamily,
                    color = TextPrimary,
                    fontSize = 12.5.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFactoryResetConfirm = false
                        onFactoryResetEsp32()
                    }
                ) {
                    Text("Сбросить", color = LuazRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFactoryResetConfirm = false }) {
                    Text("Отмена", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun Esp32SensorsInputsTab(
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    navState: NavigationState,
    rawSnapshot: Esp32RawTelemetry?,
    calStatus: String?,
    calBusy: Boolean,
    onReadFromEsp32: () -> Unit,
    onCalibrateSpeedByRef: (Float, Boolean) -> Int?,
    onSaveAndSendCalibration: (DashboardSettings) -> Unit
) {
    var invMask by remember(settings.esp32InvMask) { mutableIntStateOf(settings.esp32InvMask.coerceIn(0, 255)) }
    var gearInvMask by remember(settings.esp32GearInvMask) { mutableIntStateOf(settings.esp32GearInvMask.coerceIn(0, 15)) }
    val p = settings.esp32Pins

    val discreteInputRows = remember(p) {
        listOf(
            "Задний мост (GPIO ${p.pinRear})",
            "Блокировка дифф. (GPIO ${p.pinLock})",
            "Пониженная L (GPIO ${p.pinLow})",
            "Тормоз / Ручник (GPIO ${p.pinBrake})",
            "Поворот Лев. (GPIO ${p.pinTurnL})",
            "Поворот Прав. (GPIO ${p.pinTurnR})",
            "Аварийка (GPIO ${p.pinHaz})",
            "Задний ход R (GPIO ${p.pinReverse})"
        )
    }

    val gearSwitchRows = remember(p) {
        listOf(
            "1-я передача (GPIO ${p.pinGear1})",
            "2-я передача (GPIO ${p.pinGear2})",
            "3-я передача (GPIO ${p.pinGear3})",
            "4-я передача (GPIO ${p.pinGear4})"
        )
    }

    // Концевики КПП 1–4 + L + R
    LuazSectionCard(title = "КОНЦЕВИКИ ПЕРЕДАЧ КПП (1–4, L, R)") {
        val gearStatusText = if (rawSnapshot != null) {
            "КПП=${rawSnapshot.gear} • 1:${if (rawSnapshot.digG1) "ВКЛ" else "—"}  2:${if (rawSnapshot.digG2) "ВКЛ" else "—"}  3:${if (rawSnapshot.digG3) "ВКЛ" else "—"}  4:${if (rawSnapshot.digG4) "ВКЛ" else "—"}  L:${if (rawSnapshot.digLow) "ВКЛ" else "—"}  R:${if (rawSnapshot.digRev) "ВКЛ" else "—"}"
        } else {
            "Текущая передача: ${telemetry.effectiveGearText()} (ожидание /api/raw от ESP32)"
        }
        Text(gearStatusText, fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, color = LuazAmber)
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            gearSwitchRows.forEachIndexed { bit, label ->
                val isLow = ((gearInvMask shr bit) and 1) == 1
                val active = rawSnapshot?.let {
                    when (bit) {
                        0 -> it.digG1
                        1 -> it.digG2
                        2 -> it.digG3
                        else -> it.digG4
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ClusterBg)
                        .border(1.dp, ClusterBezel, RoundedCornerShape(9.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when (active) {
                                    true -> LuazGreen
                                    false -> TextMuted.copy(alpha = 0.4f)
                                    null -> TextMuted.copy(alpha = 0.2f)
                                }
                            )
                    )
                    Text(label, fontFamily = Exo2FontFamily, fontSize = 11.5.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                    LuazDropdownField(
                        label = "Сигнал",
                        selectedLabel = if (isLow) "LOW (масса)" else "HIGH (+12В)",
                        options = listOf(true to "LOW (масса)", false to "HIGH (+12В)"),
                        onSelect = { wantLow ->
                            gearInvMask = if (wantLow) (gearInvMask or (1 shl bit)) else (gearInvMask and (1 shl bit).inv())
                        },
                        modifier = Modifier.weight(0.95f)
                    )
                }
            }
        }
    }

    // 8 основных дискретных входов с динамическими GPIO
    LuazSectionCard(title = "ПОЛЯРНОСТЬ 8 ДИСКРЕТНЫХ ВХОДОВ ESP32") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            discreteInputRows.forEachIndexed { bit, label ->
                val isInvertedLow = ((invMask shr bit) and 1) == 1
                val rawState = rawSnapshot?.let { ((it.digRawMask shr bit) and 1) == 1 }
                val logicalActive = rawSnapshot?.let {
                    when (bit) {
                        0 -> it.digRear
                        1 -> it.digLock
                        2 -> it.digLow
                        3 -> it.digBrake
                        4 -> it.digTurnL
                        5 -> it.digTurnR
                        6 -> it.digHaz
                        else -> it.digRev
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ClusterBg)
                        .border(1.dp, ClusterBezel, RoundedCornerShape(9.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when (logicalActive) {
                                    true -> LuazGreen
                                    false -> TextMuted.copy(alpha = 0.4f)
                                    null -> TextMuted.copy(alpha = 0.2f)
                                }
                            )
                    )
                    Column(modifier = Modifier.weight(1.05f)) {
                        Text(label, fontFamily = Exo2FontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text(
                            text = if (rawSnapshot != null) {
                                "Сырой: ${if (rawState == true) "1" else "0"} • Итог: ${if (logicalActive == true) "ВКЛ" else "ВЫКЛ"}"
                            } else {
                                "Ожидание /api/raw..."
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            color = TextMuted
                        )
                    }
                    LuazDropdownField(
                        label = "Уровень",
                        selectedLabel = if (isInvertedLow) "LOW (масса)" else "HIGH (+сигнал)",
                        options = listOf(true to "LOW (масса)", false to "HIGH (+сигнал)"),
                        onSelect = { wantLow ->
                            invMask = if (wantLow) (invMask or (1 shl bit)) else (invMask and (1 shl bit).inv())
                        },
                        modifier = Modifier.weight(0.95f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                onSaveAndSendCalibration(
                    settings.copy(
                        esp32InvMask = invMask,
                        esp32GearInvMask = gearInvMask
                    )
                )
            },
            enabled = !calBusy,
            colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("esp32_save_inputs_button")
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Записать полярность входов и КПП в ESP32", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }

    // Полная 4-точечная калибровка и сглаживание датчиков
    Esp32CalibrationCard(
        telemetry = telemetry,
        settings = settings,
        navState = navState,
        rawSnapshot = rawSnapshot,
        calStatus = calStatus,
        calBusy = calBusy,
        onReadFromEsp32 = onReadFromEsp32,
        onCalibrateSpeedByRef = onCalibrateSpeedByRef,
        onSaveAndSendCalibration = onSaveAndSendCalibration
    )
}

@Composable
private fun HubDeviceRow(device: DiscoveredDevice, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ClusterBg)
            .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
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
