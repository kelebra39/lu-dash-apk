package com.example.connectivity

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.DiscoveredDevice
import com.example.model.TelemetrySource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID

class Esp32BluetoothClient(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTelemetryPayload: (raw: String, source: TelemetrySource) -> Unit,
    private val onEsp32Detected: (device: DiscoveredDevice) -> Unit
) {
    companion object {
        // Nordic UART Service (standard for ESP32 BLE telemetry)
        val NUS_SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
        val NUS_RX_CHAR_UUID: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
        val NUS_TX_CHAR_UUID: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        // Classic Bluetooth SPP
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _statusText = MutableStateFlow("Bluetooth готов")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _devices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val devices: StateFlow<List<DiscoveredDevice>> = _devices.asStateFlow()

    private var scanCallback: ScanCallback? = null
    private var scanTimeoutJob: Job? = null
    private var activeGatt: BluetoothGatt? = null
    private var sppJob: Job? = null
    private var sppSocket: BluetoothSocket? = null
    private val lineBuffer = StringBuilder()
    private val autoTriggeredAddresses = mutableSetOf<String>()

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun loadBondedDevices() {
        if (!hasConnectPermission() || adapter == null) return
        val bonded = runCatching { adapter?.bondedDevices }.getOrNull().orEmpty()
        val mapped = bonded.map { dev ->
            DiscoveredDevice(
                id = "bt:${dev.address}",
                name = dev.name ?: "ESP32 (${dev.address})",
                transport = "BT Classic / Paired",
                address = dev.address
            )
        }
        val merged = (_devices.value + mapped).distinctBy { it.address }
        _devices.value = merged
    }

    @SuppressLint("MissingPermission")
    fun startBleScan(autoConnectMatches: Boolean = true) {
        val btAdapter = adapter
        if (btAdapter == null || !btAdapter.isEnabled) {
            _statusText.value = "Bluetooth выключен"
            return
        }
        if (!hasScanPermission()) {
            _statusText.value = "Нет разрешений Bluetooth"
            return
        }
        loadBondedDevices()

        val scanner = btAdapter.bluetoothLeScanner ?: return
        stopBleScan()
        _isScanning.value = true
        _statusText.value = "Поиск ESP32 по BLE..."

        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val dev = result.device ?: return
                val name = dev.name ?: result.scanRecord?.deviceName ?: return
                val item = DiscoveredDevice(
                    id = "ble:${dev.address}",
                    name = name,
                    transport = "BLE",
                    address = dev.address,
                    rssi = result.rssi
                )
                val list = _devices.value.toMutableList()
                val idx = list.indexOfFirst { it.address == item.address }
                if (idx >= 0) list[idx] = item else list.add(0, item)
                _devices.value = list

                val lower = name.lowercase()
                if (autoConnectMatches &&
                    (lower.contains("esp") || lower.contains("luaz") || lower.contains("dash")) &&
                    !_isConnected.value &&
                    autoTriggeredAddresses.add(dev.address)
                ) {
                    stopBleScan()
                    connectBle(dev.address)
                    onEsp32Detected(item)
                }
            }

            override fun onScanFailed(errorCode: Int) {
                _isScanning.value = false
                _statusText.value = "Ошибка BLE скана: $errorCode"
            }
        }
        scanCallback = cb
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        runCatching { scanner.startScan(null, settings, cb) }

        scanTimeoutJob?.cancel()
        scanTimeoutJob = scope.launch {
            delay(12_000)
            stopBleScan()
        }
    }

    @SuppressLint("MissingPermission")
    fun stopBleScan() {
        scanTimeoutJob?.cancel()
        scanCallback?.let { cb ->
            if (hasScanPermission()) {
                runCatching { adapter?.bluetoothLeScanner?.stopScan(cb) }
            }
        }
        scanCallback = null
        _isScanning.value = false
    }

    @SuppressLint("MissingPermission")
    fun connectDevice(device: DiscoveredDevice) {
        if (device.transport.contains("BLE")) {
            connectBle(device.address)
        } else {
            connectSpp(device.address)
        }
    }

    @SuppressLint("MissingPermission")
    fun connectBle(address: String) {
        if (!hasConnectPermission()) {
            _statusText.value = "Нет разрешения BLUETOOTH_CONNECT"
            return
        }
        disconnect()
        val device = runCatching { adapter?.getRemoteDevice(address) }.getOrNull() ?: return
        _statusText.value = "Подключение BLE к ${device.name ?: address}..."

        activeGatt = device.connectGatt(context, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    _isConnected.value = true
                    _statusText.value = "BLE подключено: ${device.name ?: address}"
                    runCatching { gatt.requestMtu(247) }
                    gatt.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    _isConnected.value = false
                    _statusText.value = "BLE отключено"
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                val nusService = gatt.getService(NUS_SERVICE_UUID)
                val txChar = nusService?.getCharacteristic(NUS_TX_CHAR_UUID)
                    ?: gatt.services.flatMap { it.characteristics }.firstOrNull { char ->
                        (char.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0
                    }

                if (txChar != null) {
                    gatt.setCharacteristicNotification(txChar, true)
                    txChar.getDescriptor(CCCD_UUID)?.let { desc ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeDescriptor(desc, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                        } else {
                            @Suppress("DEPRECATION")
                            desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            @Suppress("DEPRECATION")
                            gatt.writeDescriptor(desc)
                        }
                    }
                    onEsp32Detected(
                        DiscoveredDevice(
                            id = "ble:$address",
                            name = device.name ?: address,
                            transport = "BLE",
                            address = address
                        )
                    )
                }
            }

            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic
            ) {
                @Suppress("DEPRECATION")
                val bytes = characteristic.value ?: return
                consumeChunk(bytes.decodeToString(), TelemetrySource.ESP32_BLE)
            }

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray
            ) {
                consumeChunk(value.decodeToString(), TelemetrySource.ESP32_BLE)
            }
        }, BluetoothDevice.TRANSPORT_LE)
    }

    @SuppressLint("MissingPermission")
    fun connectSpp(address: String) {
        if (!hasConnectPermission()) {
            _statusText.value = "Нет разрешения BLUETOOTH_CONNECT"
            return
        }
        disconnect()
        val device = runCatching { adapter?.getRemoteDevice(address) }.getOrNull() ?: return
        _statusText.value = "Подключение BT SPP к ${device.name ?: address}..."

        sppJob = scope.launch(Dispatchers.IO) {
            try {
                val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                sppSocket = socket
                if (hasScanPermission()) adapter?.cancelDiscovery()
                socket.connect()
                _isConnected.value = true
                _statusText.value = "BT SPP подключено: ${device.name ?: address}"
                onEsp32Detected(
                    DiscoveredDevice(
                        id = "bt:$address",
                        name = device.name ?: address,
                        transport = "BT Classic",
                        address = address
                    )
                )
                val reader = BufferedReader(InputStreamReader(socket.inputStream))
                while (isActive && socket.isConnected) {
                    val line = reader.readLine() ?: break
                    if (line.isNotBlank()) {
                        onTelemetryPayload(line, TelemetrySource.ESP32_BT_SPP)
                    }
                }
            } catch (e: Exception) {
                _statusText.value = "BT SPP ошибка: ${e.message ?: "нет связи"}"
            } finally {
                _isConnected.value = false
                runCatching { sppSocket?.close() }
                sppSocket = null
            }
        }
    }

    private fun consumeChunk(chunk: String, source: TelemetrySource) {
        synchronized(lineBuffer) {
            lineBuffer.append(chunk)
            while (true) {
                val nl = lineBuffer.indexOf("\n")
                if (nl < 0) break
                val line = lineBuffer.substring(0, nl).trim()
                lineBuffer.delete(0, nl + 1)
                if (line.isNotEmpty()) {
                    onTelemetryPayload(line, source)
                }
            }
            // If ESP32 sends single complete JSON object without newline
            val currentStr = lineBuffer.toString().trim()
            if (currentStr.startsWith("{") && currentStr.endsWith("}")) {
                lineBuffer.clear()
                onTelemetryPayload(currentStr, source)
            }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun sendCalibrationKeyValues(params: Map<String, String>): Boolean {
        if (!_isConnected.value || !hasConnectPermission()) return false
        val sppOut = sppSocket?.takeIf { it.isConnected }?.outputStream
        if (sppOut != null) {
            return runCatching {
                val line = params.entries.joinToString(",") { "${it.key}=${it.value}" } + "\n"
                sppOut.write(line.toByteArray(Charsets.UTF_8))
                sppOut.flush()
                true
            }.getOrDefault(false)
        }
        val gatt = activeGatt ?: return false
        val rxChar = gatt.getService(NUS_SERVICE_UUID)?.getCharacteristic(NUS_RX_CHAR_UUID)
            ?: return false
        var allOk = true
        for ((k, v) in params) {
            val bytes = "$k=$v\n".toByteArray(Charsets.UTF_8)
            val ok = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeCharacteristic(
                        rxChar,
                        bytes,
                        BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                    ) == android.bluetooth.BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    rxChar.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                    @Suppress("DEPRECATION")
                    rxChar.value = bytes
                    @Suppress("DEPRECATION")
                    gatt.writeCharacteristic(rxChar)
                }
            }.getOrDefault(false)
            if (!ok) allOk = false
            delay(35)
        }
        return allOk
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        stopBleScan()
        sppJob?.cancel()
        sppJob = null
        runCatching { sppSocket?.close() }
        sppSocket = null
        if (hasConnectPermission()) {
            runCatching {
                activeGatt?.disconnect()
                activeGatt?.close()
            }
        }
        activeGatt = null
        _isConnected.value = false
    }
}
