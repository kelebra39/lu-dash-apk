package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DashboardLayoutMode
import com.example.model.DashboardSettings
import com.example.model.WebLaunchTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "luaz_dash_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ESP32_HOST = stringPreferencesKey("esp32_host")
        val ESP32_PORT = intPreferencesKey("esp32_port")
        val AUTO_CONNECT_WIFI = booleanPreferencesKey("auto_connect_wifi")
        val AUTO_DISCOVER_BLE = booleanPreferencesKey("auto_discover_ble")
        val AUTO_LAUNCH_WEB = booleanPreferencesKey("auto_launch_web")
        val PREFER_ESP32_WEB = booleanPreferencesKey("prefer_esp32_web")
        val WEB_LAUNCH_TARGET = stringPreferencesKey("web_launch_target")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val INCLINOMETER_STYLE = intPreferencesKey("inclinometer_style")
        val USE_PHONE_SENSORS = booleanPreferencesKey("use_phone_sensors")
        val LAST_BT_ADDRESS = stringPreferencesKey("last_bt_address")
        val CUSTOM_MAPS = stringPreferencesKey("custom_maps")
        val SELECTED_MAP_APP_ID = stringPreferencesKey("selected_map_app_id")
        val HIDE_SYSTEM_BARS = booleanPreferencesKey("hide_system_bars")
        val HAS_INC_ZERO = booleanPreferencesKey("has_inc_zero")
        val INC_ZERO_X = floatPreferencesKey("inc_zero_x")
        val INC_ZERO_Y = floatPreferencesKey("inc_zero_y")
        val INC_ZERO_Z = floatPreferencesKey("inc_zero_z")
        val PITCH_ZERO_OFFSET = floatPreferencesKey("pitch_zero_offset")
        val ROLL_ZERO_OFFSET = floatPreferencesKey("roll_zero_offset")
    }

    val settingsFlow: Flow<DashboardSettings> = context.dataStore.data.map { prefs ->
        DashboardSettings(
            esp32Host = prefs[Keys.ESP32_HOST] ?: "192.168.4.1",
            esp32Port = prefs[Keys.ESP32_PORT] ?: 80,
            autoConnectWifi = prefs[Keys.AUTO_CONNECT_WIFI] ?: true,
            autoDiscoverBle = prefs[Keys.AUTO_DISCOVER_BLE] ?: true,
            autoLaunchWebOnConnect = prefs[Keys.AUTO_LAUNCH_WEB] ?: true,
            preferEsp32HostedWebUi = prefs[Keys.PREFER_ESP32_WEB] ?: false,
            webLaunchTarget = prefs[Keys.WEB_LAUNCH_TARGET]?.let {
                runCatching { WebLaunchTarget.valueOf(it) }.getOrNull()
            } ?: WebLaunchTarget.EMBEDDED_WEBVIEW,
            layoutMode = prefs[Keys.LAYOUT_MODE]?.let {
                runCatching { DashboardLayoutMode.valueOf(it) }.getOrNull()
            } ?: DashboardLayoutMode.AUTO,
            inclinometerStyle = (prefs[Keys.INCLINOMETER_STYLE] ?: 1).coerceIn(1, 10),
            usePhoneSensors = prefs[Keys.USE_PHONE_SENSORS] ?: true,
            lastBtAddress = prefs[Keys.LAST_BT_ADDRESS] ?: "",
            customMapsSerialized = prefs[Keys.CUSTOM_MAPS] ?: "",
            selectedMapAppId = prefs[Keys.SELECTED_MAP_APP_ID] ?: "builtin:gps",
            hideSystemBars = prefs[Keys.HIDE_SYSTEM_BARS] ?: true,
            hasInclinometerZero = prefs[Keys.HAS_INC_ZERO] ?: false,
            incZeroX = prefs[Keys.INC_ZERO_X] ?: 0f,
            incZeroY = prefs[Keys.INC_ZERO_Y] ?: 0f,
            incZeroZ = prefs[Keys.INC_ZERO_Z] ?: 1f,
            pitchZeroOffsetDeg = prefs[Keys.PITCH_ZERO_OFFSET] ?: 0f,
            rollZeroOffsetDeg = prefs[Keys.ROLL_ZERO_OFFSET] ?: 0f
        )
    }

    suspend fun updateHostAndPort(host: String, port: Int) {
        context.dataStore.edit {
            it[Keys.ESP32_HOST] = host.trim().ifEmpty { "192.168.4.1" }
            it[Keys.ESP32_PORT] = port.coerceIn(1, 65535)
        }
    }

    suspend fun setAutoConnectWifi(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CONNECT_WIFI] = enabled }
    }

    suspend fun setAutoDiscoverBle(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DISCOVER_BLE] = enabled }
    }

    suspend fun setAutoLaunchWebOnConnect(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_LAUNCH_WEB] = enabled }
    }

    suspend fun setPreferEsp32HostedWebUi(prefer: Boolean) {
        context.dataStore.edit { it[Keys.PREFER_ESP32_WEB] = prefer }
    }

    suspend fun setWebLaunchTarget(target: WebLaunchTarget) {
        context.dataStore.edit { it[Keys.WEB_LAUNCH_TARGET] = target.name }
    }

    suspend fun setLayoutMode(mode: DashboardLayoutMode) {
        context.dataStore.edit { it[Keys.LAYOUT_MODE] = mode.name }
    }

    suspend fun setInclinometerStyle(style: Int) {
        context.dataStore.edit { it[Keys.INCLINOMETER_STYLE] = style.coerceIn(1, 10) }
    }

    suspend fun setUsePhoneSensors(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_PHONE_SENSORS] = enabled }
    }

    suspend fun setLastBtAddress(address: String) {
        context.dataStore.edit { it[Keys.LAST_BT_ADDRESS] = address }
    }

    suspend fun setCustomMapsSerialized(serialized: String) {
        context.dataStore.edit { it[Keys.CUSTOM_MAPS] = serialized }
    }

    suspend fun setSelectedMapAppId(id: String) {
        context.dataStore.edit { it[Keys.SELECTED_MAP_APP_ID] = id }
    }

    suspend fun setHideSystemBars(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_SYSTEM_BARS] = hide }
    }

    suspend fun saveInclinometerCalibration(
        hasZero: Boolean,
        zeroX: Float,
        zeroY: Float,
        zeroZ: Float,
        pitchOffset: Float,
        rollOffset: Float
    ) {
        context.dataStore.edit {
            it[Keys.HAS_INC_ZERO] = hasZero
            it[Keys.INC_ZERO_X] = zeroX
            it[Keys.INC_ZERO_Y] = zeroY
            it[Keys.INC_ZERO_Z] = zeroZ
            it[Keys.PITCH_ZERO_OFFSET] = pitchOffset
            it[Keys.ROLL_ZERO_OFFSET] = rollOffset
        }
    }
}
