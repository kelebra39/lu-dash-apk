package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppOrientationMode
import com.example.model.BrightnessMode
import com.example.model.DashboardLayoutMode
import com.example.model.DashboardSettings
import com.example.model.DoubleTapAction
import com.example.model.IgnitionPowerMode
import com.example.model.LogIntervalMode
import com.example.model.MainClusterTheme
import com.example.model.NightDimmerLevel
import com.example.model.PerformanceProfile
import com.example.model.SteeringAction
import com.example.model.TripAutoPopupMode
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
        val BTN_1_ACTION = stringPreferencesKey("btn_1_action")
        val BTN_2_ACTION = stringPreferencesKey("btn_2_action")
        val BTN_3_ACTION = stringPreferencesKey("btn_3_action")
        val BTN_4_ACTION = stringPreferencesKey("btn_4_action")
        val BTN_5_ACTION = stringPreferencesKey("btn_5_action")
        val BTN_6_ACTION = stringPreferencesKey("btn_6_action")
        val ESP32_BTN_CH = stringPreferencesKey("esp32_btn_ch")
        val ESP32_BTN_MV = stringPreferencesKey("esp32_btn_mv")
        val ESP32_INV_MASK = intPreferencesKey("esp32_inv_mask")
        val MAIN_CLUSTER_THEME = stringPreferencesKey("main_cluster_theme")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val SPLASH_DURATION_SEC = intPreferencesKey("splash_duration_sec")
        val ODOMETER_BASE_KM = doublePreferencesKey("odometer_base_km")
        val TRIP_KM = doublePreferencesKey("trip_km")
        val WHEEL_DIAMETER_MM = intPreferencesKey("wheel_diameter_mm")
        val REF_WHEEL_DIAMETER_MM = intPreferencesKey("ref_wheel_diameter_mm")
        val SPEED_CORRECTION_PCT = intPreferencesKey("speed_correction_pct")
        val SERVICE_INTERVAL_KM = intPreferencesKey("service_interval_km")
        val LAST_SERVICE_ODOMETER_KM = doublePreferencesKey("last_service_odometer_km")
        val SVC_ENG_INT = intPreferencesKey("svc_eng_int")
        val SVC_ENG_LAST = doublePreferencesKey("svc_eng_last")
        val SVC_GBX_INT = intPreferencesKey("svc_gbx_int")
        val SVC_GBX_LAST = doublePreferencesKey("svc_gbx_last")
        val SVC_HUB_INT = intPreferencesKey("svc_hub_int")
        val SVC_HUB_LAST = doublePreferencesKey("svc_hub_last")
        val SVC_GRS_INT = intPreferencesKey("svc_grs_int")
        val SVC_GRS_LAST = doublePreferencesKey("svc_grs_last")

        val SPEED_LIMIT_ALERT_KMH = intPreferencesKey("speed_limit_alert_kmh")
        val RPM_REDLINE = intPreferencesKey("rpm_redline")
        val FUEL_TANK_LITERS = intPreferencesKey("fuel_tank_liters")
        val FUEL_CONS_L100 = floatPreferencesKey("fuel_cons_l100")
        val TEMP_WARNING_C = intPreferencesKey("temp_warning_c")
        val OIL_PRESSURE_MIN_BAR = floatPreferencesKey("oil_pressure_min_bar")
        val FUEL_WARNING_PCT = intPreferencesKey("fuel_warning_pct")
        val VOLTAGE_MIN_V = floatPreferencesKey("voltage_min_v")
        val VOLTAGE_MAX_V = floatPreferencesKey("voltage_max_v")

        val BRIGHTNESS_MODE = stringPreferencesKey("brightness_mode")
        val NIGHT_DIMMER_LEVEL = stringPreferencesKey("night_dimmer_level")
        val MIN_NIGHT_BRIGHT_PCT = intPreferencesKey("min_night_bright_pct")
        val MAX_DAY_BRIGHT_PCT = intPreferencesKey("max_day_bright_pct")
        val DARK_LUX_THRESHOLD = intPreferencesKey("dark_lux_threshold")
        val PERFORMANCE_PROFILE = stringPreferencesKey("performance_profile")
        val IGNITION_POWER_MODE = stringPreferencesKey("ignition_power_mode")
        val TRIP_POPUP_MODE = stringPreferencesKey("trip_popup_mode")
        val LOG_INTERVAL_MODE = stringPreferencesKey("log_interval_mode")

        val ESP32_RPM_PPR = floatPreferencesKey("esp32_rpm_ppr")
        val ESP32_SPD_PPR = floatPreferencesKey("esp32_spd_ppr")
        val ESP32_SPD_PPK = intPreferencesKey("esp32_spd_ppk")
        val ESP32_VOLT_RATIO = floatPreferencesKey("esp32_volt_ratio")
        val ESP32_FUEL_EMPTY = intPreferencesKey("esp32_fuel_empty")
        val ESP32_FUEL_MV33 = intPreferencesKey("esp32_fuel_mv33")
        val ESP32_FUEL_MV66 = intPreferencesKey("esp32_fuel_mv66")
        val ESP32_FUEL_FULL = intPreferencesKey("esp32_fuel_full")
        val ESP32_OILP_ZERO = intPreferencesKey("esp32_oilp_zero")
        val ESP32_OILP_MAXV = intPreferencesKey("esp32_oilp_maxv")
        val ESP32_OILP_MAXB = floatPreferencesKey("esp32_oilp_maxb")
        val ESP32_OILT_COLDV = intPreferencesKey("esp32_oilt_coldv")
        val ESP32_OILT_COLDD = intPreferencesKey("esp32_oilt_coldd")
        val ESP32_OILT_MID1V = intPreferencesKey("esp32_oilt_mid1v")
        val ESP32_OILT_MID1D = intPreferencesKey("esp32_oilt_mid1d")
        val ESP32_OILT_MID2V = intPreferencesKey("esp32_oilt_mid2v")
        val ESP32_OILT_MID2D = intPreferencesKey("esp32_oilt_mid2d")
        val ESP32_OILT_HOTV = intPreferencesKey("esp32_oilt_hotv")
        val ESP32_OILT_HOTD = intPreferencesKey("esp32_oilt_hotd")
        val ESP32_FUEL_SMOOTH = intPreferencesKey("esp32_fuel_smooth")
        val ESP32_OIL_SMOOTH = intPreferencesKey("esp32_oil_smooth")

        val ESP32_GEAR_MODE = intPreferencesKey("esp32_gear_mode")
        val ESP32_GEAR_INV_MASK = intPreferencesKey("esp32_gear_inv_mask")
        val ESP32_RPM_DEB_US = intPreferencesKey("esp32_rpm_deb_us")
        val ESP32_SPD_DEB_US = intPreferencesKey("esp32_spd_deb_us")
        val ESP32_RPM_MIN_CUTOFF = intPreferencesKey("esp32_rpm_min_cutoff")
        val ESP32_TX_INTERVAL_MS = intPreferencesKey("esp32_tx_interval_ms")
        val ESP32_AP_SSID = stringPreferencesKey("esp32_ap_ssid")
        val ESP32_AP_PASS = stringPreferencesKey("esp32_ap_pass")
        val ESP32_BLE_NAME = stringPreferencesKey("esp32_ble_name")
        val ESP32_PINS = stringPreferencesKey("esp32_pins")

        val RPM_CORRECTION_PCT = intPreferencesKey("rpm_correction_pct")
        val OIL_PRESSURE_OFFSET_BAR = floatPreferencesKey("oil_pressure_offset_bar")
        val OIL_TEMP_OFFSET_C = intPreferencesKey("oil_temp_offset_c")
        val VOLTAGE_OFFSET_V = floatPreferencesKey("voltage_offset_v")
        val FUEL_OFFSET_PCT = intPreferencesKey("fuel_offset_pct")
    }

    private fun parseAction(raw: String?, fallback: SteeringAction): SteeringAction {
        return raw?.let { runCatching { SteeringAction.valueOf(it) }.getOrNull() } ?: fallback
    }

    private fun <T : Enum<T>> parseEnum(raw: String?, parser: (String) -> T, fallback: T): T {
        return raw?.let { runCatching { parser(it) }.getOrNull() } ?: fallback
    }

    val settingsFlow: Flow<DashboardSettings> = context.dataStore.data.map { prefs ->
        val btnChList = prefs[Keys.ESP32_BTN_CH]?.split(",")?.mapNotNull { it.trim().toIntOrNull() }
            ?.takeIf { it.size == 6 } ?: listOf(1, 1, 1, 2, 2, 2)
        val btnMvList = prefs[Keys.ESP32_BTN_MV]?.split(",")?.mapNotNull { it.trim().toIntOrNull() }
            ?.takeIf { it.size == 6 } ?: listOf(50, 680, 1420, 50, 680, 1420)

        DashboardSettings(
            esp32Host = prefs[Keys.ESP32_HOST] ?: "192.168.4.1",
            esp32Port = prefs[Keys.ESP32_PORT] ?: 80,
            autoConnectWifi = prefs[Keys.AUTO_CONNECT_WIFI] ?: true,
            autoDiscoverBle = prefs[Keys.AUTO_DISCOVER_BLE] ?: true,
            autoLaunchWebOnConnect = prefs[Keys.AUTO_LAUNCH_WEB] ?: true,
            preferEsp32HostedWebUi = prefs[Keys.PREFER_ESP32_WEB] ?: false,
            webLaunchTarget = parseEnum(prefs[Keys.WEB_LAUNCH_TARGET], WebLaunchTarget::valueOf, WebLaunchTarget.EMBEDDED_WEBVIEW),
            layoutMode = parseEnum(prefs[Keys.LAYOUT_MODE], DashboardLayoutMode::valueOf, DashboardLayoutMode.FULL_MAIN),
            mainClusterTheme = parseEnum(prefs[Keys.MAIN_CLUSTER_THEME], MainClusterTheme::valueOf, MainClusterTheme.CLASSIC_AMBER),
            doubleTapAction = parseEnum(prefs[Keys.DOUBLE_TAP_ACTION], DoubleTapAction::valueOf, DoubleTapAction.MENU_TOGGLE),
            orientationMode = parseEnum(prefs[Keys.ORIENTATION_MODE], AppOrientationMode::valueOf, AppOrientationMode.AUTO),
            splashDurationSec = (prefs[Keys.SPLASH_DURATION_SEC] ?: 5).coerceIn(0, 15),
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
            rollZeroOffsetDeg = prefs[Keys.ROLL_ZERO_OFFSET] ?: 0f,
            btn1Action = parseAction(prefs[Keys.BTN_1_ACTION], SteeringAction.MODE_COMMON_CYCLE),
            btn2Action = parseAction(prefs[Keys.BTN_2_ACTION], SteeringAction.MODE_COMPASS),
            btn3Action = parseAction(prefs[Keys.BTN_3_ACTION], SteeringAction.MODE_SPEEDOMETER),
            btn4Action = parseAction(prefs[Keys.BTN_4_ACTION], SteeringAction.MEDIA_NEXT),
            btn5Action = parseAction(prefs[Keys.BTN_5_ACTION], SteeringAction.MEDIA_PREV),
            btn6Action = parseAction(prefs[Keys.BTN_6_ACTION], SteeringAction.MEDIA_PLAY_PAUSE),
            esp32BtnCh = btnChList,
            esp32BtnMv = btnMvList,
            esp32InvMask = (prefs[Keys.ESP32_INV_MASK] ?: 255).coerceIn(0, 255),
            odometerBaseKm = (prefs[Keys.ODOMETER_BASE_KM] ?: 12345.6).coerceIn(0.0, 9_999_999.9),
            tripKm = (prefs[Keys.TRIP_KM] ?: 0.0).coerceIn(0.0, 999_999.9),
            wheelDiameterMm = (prefs[Keys.WHEEL_DIAMETER_MM] ?: 595).coerceIn(350, 1200),
            referenceWheelDiameterMm = (prefs[Keys.REF_WHEEL_DIAMETER_MM] ?: 595).coerceIn(350, 1200),
            speedCorrectionPercent = (prefs[Keys.SPEED_CORRECTION_PCT] ?: 0).coerceIn(-30, 30),
            serviceIntervalKm = (prefs[Keys.SERVICE_INTERVAL_KM] ?: 5000).coerceIn(500, 100_000),
            lastServiceOdometerKm = (prefs[Keys.LAST_SERVICE_ODOMETER_KM] ?: 10000.0).coerceIn(0.0, 9_999_999.9),
            serviceEngineIntervalKm = (prefs[Keys.SVC_ENG_INT] ?: 5000).coerceIn(500, 100_000),
            serviceEngineLastKm = (prefs[Keys.SVC_ENG_LAST] ?: 10000.0).coerceIn(0.0, 9_999_999.9),
            serviceGearboxIntervalKm = (prefs[Keys.SVC_GBX_INT] ?: 15000).coerceIn(500, 100_000),
            serviceGearboxLastKm = (prefs[Keys.SVC_GBX_LAST] ?: 8000.0).coerceIn(0.0, 9_999_999.9),
            serviceHubsIntervalKm = (prefs[Keys.SVC_HUB_INT] ?: 15000).coerceIn(500, 100_000),
            serviceHubsLastKm = (prefs[Keys.SVC_HUB_LAST] ?: 8000.0).coerceIn(0.0, 9_999_999.9),
            serviceGreaseIntervalKm = (prefs[Keys.SVC_GRS_INT] ?: 3000).coerceIn(500, 100_000),
            serviceGreaseLastKm = (prefs[Keys.SVC_GRS_LAST] ?: 11000.0).coerceIn(0.0, 9_999_999.9),
            speedLimitAlertKmh = (prefs[Keys.SPEED_LIMIT_ALERT_KMH] ?: 0).coerceIn(0, 220),
            rpmRedline = (prefs[Keys.RPM_REDLINE] ?: 5000).coerceIn(2000, 9000),
            fuelTankLiters = (prefs[Keys.FUEL_TANK_LITERS] ?: 34).coerceIn(5, 300),
            fuelConsumptionLPer100Km = (prefs[Keys.FUEL_CONS_L100] ?: 11.0f).coerceIn(3f, 45f),
            tempWarningC = (prefs[Keys.TEMP_WARNING_C] ?: 110).coerceIn(60, 160),
            oilPressureMinBar = (prefs[Keys.OIL_PRESSURE_MIN_BAR] ?: 1.0f).coerceIn(0.1f, 5.0f),
            fuelWarningPercent = (prefs[Keys.FUEL_WARNING_PCT] ?: 15).coerceIn(0, 50),
            voltageMinV = (prefs[Keys.VOLTAGE_MIN_V] ?: 11.5f).coerceIn(7.0f, 14.0f),
            voltageMaxV = (prefs[Keys.VOLTAGE_MAX_V] ?: 15.2f).coerceIn(13.0f, 18.5f),
            brightnessMode = parseEnum(prefs[Keys.BRIGHTNESS_MODE], BrightnessMode::valueOf, BrightnessMode.LIGHT_SENSOR),
            nightDimmerLevel = parseEnum(prefs[Keys.NIGHT_DIMMER_LEVEL], NightDimmerLevel::valueOf, NightDimmerLevel.SOFT),
            minNightBrightnessPct = (prefs[Keys.MIN_NIGHT_BRIGHT_PCT] ?: 18).coerceIn(5, 60),
            maxDayBrightnessPct = (prefs[Keys.MAX_DAY_BRIGHT_PCT] ?: 95).coerceIn(40, 100),
            darkLuxThreshold = (prefs[Keys.DARK_LUX_THRESHOLD] ?: 45).coerceIn(5, 500),
            performanceProfile = parseEnum(prefs[Keys.PERFORMANCE_PROFILE], PerformanceProfile::valueOf, PerformanceProfile.FULL_60FPS),
            ignitionPowerMode = parseEnum(prefs[Keys.IGNITION_POWER_MODE], IgnitionPowerMode::valueOf, IgnitionPowerMode.CHARGER_OR_ESP32),
            tripAutoPopupMode = parseEnum(prefs[Keys.TRIP_POPUP_MODE], TripAutoPopupMode::valueOf, TripAutoPopupMode.SEC_15),
            logIntervalMode = parseEnum(prefs[Keys.LOG_INTERVAL_MODE], LogIntervalMode::valueOf, LogIntervalMode.SEC_2),
            esp32RpmPulsesPerRev = (prefs[Keys.ESP32_RPM_PPR] ?: 4.0f).coerceIn(0.5f, 24f),
            esp32SpdPulsesPerRev = (prefs[Keys.ESP32_SPD_PPR] ?: 6.0f).coerceIn(1f, 64f),
            esp32SpdPulsesPerKm = (prefs[Keys.ESP32_SPD_PPK] ?: 6000).coerceIn(100, 100_000),
            esp32VoltDivRatio = (prefs[Keys.ESP32_VOLT_RATIO] ?: 5.70f).coerceIn(0.5f, 25f),
            esp32FuelMvEmpty = (prefs[Keys.ESP32_FUEL_EMPTY] ?: 2600).coerceIn(0, 3300),
            esp32FuelMv33 = (prefs[Keys.ESP32_FUEL_MV33] ?: 1880).coerceIn(0, 3300),
            esp32FuelMv66 = (prefs[Keys.ESP32_FUEL_MV66] ?: 1150).coerceIn(0, 3300),
            esp32FuelMvFull = (prefs[Keys.ESP32_FUEL_FULL] ?: 450).coerceIn(0, 3300),
            esp32OilPMvZero = (prefs[Keys.ESP32_OILP_ZERO] ?: 400).coerceIn(0, 3300),
            esp32OilPMvMax = (prefs[Keys.ESP32_OILP_MAXV] ?: 2900).coerceIn(0, 3300),
            esp32OilPMaxBar = (prefs[Keys.ESP32_OILP_MAXB] ?: 6.0f).coerceIn(1f, 16f),
            esp32OilTMvCold = (prefs[Keys.ESP32_OILT_COLDV] ?: 2700).coerceIn(0, 3300),
            esp32OilTColdDeg = (prefs[Keys.ESP32_OILT_COLDD] ?: 20).coerceIn(-40, 80),
            esp32OilTMvMid1 = (prefs[Keys.ESP32_OILT_MID1V] ?: 1850).coerceIn(0, 3300),
            esp32OilTMid1Deg = (prefs[Keys.ESP32_OILT_MID1D] ?: 50).coerceIn(0, 120),
            esp32OilTMvMid2 = (prefs[Keys.ESP32_OILT_MID2V] ?: 1080).coerceIn(0, 3300),
            esp32OilTMid2Deg = (prefs[Keys.ESP32_OILT_MID2D] ?: 85).coerceIn(20, 150),
            esp32OilTMvHot = (prefs[Keys.ESP32_OILT_HOTV] ?: 580).coerceIn(0, 3300),
            esp32OilTHotDeg = (prefs[Keys.ESP32_OILT_HOTD] ?: 110).coerceIn(40, 180),
            esp32FuelSmoothSec = (prefs[Keys.ESP32_FUEL_SMOOTH] ?: 5).coerceIn(0, 60),
            esp32OilSmoothSec = (prefs[Keys.ESP32_OIL_SMOOTH] ?: 2).coerceIn(0, 30),
            esp32GearMode = (prefs[Keys.ESP32_GEAR_MODE] ?: 0).coerceIn(0, 2),
            esp32GearInvMask = (prefs[Keys.ESP32_GEAR_INV_MASK] ?: 15).coerceIn(0, 15),
            esp32RpmDebUs = (prefs[Keys.ESP32_RPM_DEB_US] ?: 1200).coerceIn(200, 10_000),
            esp32SpdDebUs = (prefs[Keys.ESP32_SPD_DEB_US] ?: 800).coerceIn(150, 10_000),
            esp32RpmMinCutoff = (prefs[Keys.ESP32_RPM_MIN_CUTOFF] ?: 150).coerceIn(0, 600),
            esp32TxIntervalMs = (prefs[Keys.ESP32_TX_INTERVAL_MS] ?: 100).coerceIn(50, 500),
            esp32ApSsid = prefs[Keys.ESP32_AP_SSID] ?: "LuAZ-969M-Dash",
            esp32ApPass = prefs[Keys.ESP32_AP_PASS] ?: "12345678",
            esp32BleName = prefs[Keys.ESP32_BLE_NAME] ?: "LuAZ-969M-ESP32",
            esp32Pins = com.example.model.Esp32PinConfig.deserialize(prefs[Keys.ESP32_PINS]),
            rpmCorrectionPercent = (prefs[Keys.RPM_CORRECTION_PCT] ?: 0).coerceIn(-50, 50),
            oilPressureOffsetBar = (prefs[Keys.OIL_PRESSURE_OFFSET_BAR] ?: 0.0f).coerceIn(-3f, 3f),
            oilTempOffsetC = (prefs[Keys.OIL_TEMP_OFFSET_C] ?: 0).coerceIn(-40, 40),
            voltageOffsetV = (prefs[Keys.VOLTAGE_OFFSET_V] ?: 0.0f).coerceIn(-3f, 3f),
            fuelOffsetPercent = (prefs[Keys.FUEL_OFFSET_PCT] ?: 0).coerceIn(-40, 40)
        )
    }

    suspend fun updateHostAndPort(host: String, port: Int) {
        context.dataStore.edit {
            it[Keys.ESP32_HOST] = host.trim().ifEmpty { "192.168.4.1" }
            it[Keys.ESP32_PORT] = port.coerceIn(1, 65535)
        }
    }

    suspend fun setAutoConnectWifi(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_CONNECT_WIFI] = enabled }
    suspend fun setAutoDiscoverBle(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_DISCOVER_BLE] = enabled }
    suspend fun setAutoLaunchWebOnConnect(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_LAUNCH_WEB] = enabled }
    suspend fun setPreferEsp32HostedWebUi(prefer: Boolean) = context.dataStore.edit { it[Keys.PREFER_ESP32_WEB] = prefer }
    suspend fun setWebLaunchTarget(target: WebLaunchTarget) = context.dataStore.edit { it[Keys.WEB_LAUNCH_TARGET] = target.name }
    suspend fun setLayoutMode(mode: DashboardLayoutMode) = context.dataStore.edit { it[Keys.LAYOUT_MODE] = mode.name }
    suspend fun setInclinometerStyle(style: Int) = context.dataStore.edit { it[Keys.INCLINOMETER_STYLE] = style.coerceIn(1, 10) }
    suspend fun setUsePhoneSensors(enabled: Boolean) = context.dataStore.edit { it[Keys.USE_PHONE_SENSORS] = enabled }
    suspend fun setLastBtAddress(address: String) = context.dataStore.edit { it[Keys.LAST_BT_ADDRESS] = address }
    suspend fun setCustomMapsSerialized(serialized: String) = context.dataStore.edit { it[Keys.CUSTOM_MAPS] = serialized }
    suspend fun setSelectedMapAppId(id: String) = context.dataStore.edit { it[Keys.SELECTED_MAP_APP_ID] = id }
    suspend fun setHideSystemBars(hide: Boolean) = context.dataStore.edit { it[Keys.HIDE_SYSTEM_BARS] = hide }
    suspend fun setMainClusterTheme(theme: MainClusterTheme) = context.dataStore.edit { it[Keys.MAIN_CLUSTER_THEME] = theme.name }
    suspend fun setDoubleTapAction(action: DoubleTapAction) = context.dataStore.edit { it[Keys.DOUBLE_TAP_ACTION] = action.name }
    suspend fun setOrientationMode(mode: AppOrientationMode) = context.dataStore.edit { it[Keys.ORIENTATION_MODE] = mode.name }
    suspend fun setSplashDurationSec(sec: Int) = context.dataStore.edit { it[Keys.SPLASH_DURATION_SEC] = sec.coerceIn(0, 15) }
    suspend fun setBrightnessMode(mode: BrightnessMode) = context.dataStore.edit { it[Keys.BRIGHTNESS_MODE] = mode.name }
    suspend fun setNightDimmerLevel(level: NightDimmerLevel) = context.dataStore.edit { it[Keys.NIGHT_DIMMER_LEVEL] = level.name }
    suspend fun setBrightnessBounds(minNightPct: Int, maxDayPct: Int, darkLuxThreshold: Int) = context.dataStore.edit {
        it[Keys.MIN_NIGHT_BRIGHT_PCT] = minNightPct.coerceIn(5, 60)
        it[Keys.MAX_DAY_BRIGHT_PCT] = maxDayPct.coerceIn(40, 100)
        it[Keys.DARK_LUX_THRESHOLD] = darkLuxThreshold.coerceIn(5, 500)
    }
    suspend fun setPerformanceProfile(profile: PerformanceProfile) = context.dataStore.edit { it[Keys.PERFORMANCE_PROFILE] = profile.name }
    suspend fun setIgnitionPowerMode(mode: IgnitionPowerMode) = context.dataStore.edit { it[Keys.IGNITION_POWER_MODE] = mode.name }
    suspend fun setTripAutoPopupMode(mode: TripAutoPopupMode) = context.dataStore.edit { it[Keys.TRIP_POPUP_MODE] = mode.name }
    suspend fun setLogIntervalMode(mode: LogIntervalMode) = context.dataStore.edit { it[Keys.LOG_INTERVAL_MODE] = mode.name }

    suspend fun saveInclinometerCalibration(
        hasZero: Boolean, zeroX: Float, zeroY: Float, zeroZ: Float, pitchOffset: Float, rollOffset: Float
    ) = context.dataStore.edit {
        it[Keys.HAS_INC_ZERO] = hasZero
        it[Keys.INC_ZERO_X] = zeroX
        it[Keys.INC_ZERO_Y] = zeroY
        it[Keys.INC_ZERO_Z] = zeroZ
        it[Keys.PITCH_ZERO_OFFSET] = pitchOffset
        it[Keys.ROLL_ZERO_OFFSET] = rollOffset
    }

    suspend fun setButtonAction(buttonId: Int, action: SteeringAction) {
        val key = when (buttonId) {
            1 -> Keys.BTN_1_ACTION
            2 -> Keys.BTN_2_ACTION
            3 -> Keys.BTN_3_ACTION
            4 -> Keys.BTN_4_ACTION
            5 -> Keys.BTN_5_ACTION
            6 -> Keys.BTN_6_ACTION
            else -> return
        }
        context.dataStore.edit { it[key] = action.name }
    }

    suspend fun setEsp32ButtonsAndInvMask(chList: List<Int>, mvList: List<Int>, invMask: Int) {
        context.dataStore.edit {
            it[Keys.ESP32_BTN_CH] = chList.take(6).joinToString(",")
            it[Keys.ESP32_BTN_MV] = mvList.take(6).joinToString(",")
            it[Keys.ESP32_INV_MASK] = invMask.coerceIn(0, 255)
        }
    }

    suspend fun setOdometerBaseKm(km: Double) = context.dataStore.edit {
        it[Keys.ODOMETER_BASE_KM] = km.coerceIn(0.0, 9_999_999.9)
    }

    suspend fun addDistanceKm(deltaKm: Double) {
        if (deltaKm <= 0.0) return
        context.dataStore.edit {
            val curOdo = it[Keys.ODOMETER_BASE_KM] ?: 12345.6
            val curTrip = it[Keys.TRIP_KM] ?: 0.0
            it[Keys.ODOMETER_BASE_KM] = (curOdo + deltaKm).coerceIn(0.0, 9_999_999.9)
            it[Keys.TRIP_KM] = (curTrip + deltaKm).coerceIn(0.0, 999_999.9)
        }
    }

    suspend fun resetTripKm() = context.dataStore.edit { it[Keys.TRIP_KM] = 0.0 }

    suspend fun setWheelConfig(currentDiameterMm: Int, referenceDiameterMm: Int, speedCorrectionPct: Int) =
        context.dataStore.edit {
            it[Keys.WHEEL_DIAMETER_MM] = currentDiameterMm.coerceIn(350, 1200)
            it[Keys.REF_WHEEL_DIAMETER_MM] = referenceDiameterMm.coerceIn(350, 1200)
            it[Keys.SPEED_CORRECTION_PCT] = speedCorrectionPct.coerceIn(-30, 30)
        }

    suspend fun setServiceConfig(intervalKm: Int, lastServiceOdoKm: Double) = context.dataStore.edit {
        it[Keys.SERVICE_INTERVAL_KM] = intervalKm.coerceIn(500, 100_000)
        it[Keys.LAST_SERVICE_ODOMETER_KM] = lastServiceOdoKm.coerceIn(0.0, 9_999_999.9)
    }

    suspend fun setServiceNode(nodeIndex: Int, intervalKm: Int, lastKm: Double) = context.dataStore.edit {
        val iv = intervalKm.coerceIn(500, 100_000)
        val lk = lastKm.coerceIn(0.0, 9_999_999.9)
        when (nodeIndex) {
            0 -> { it[Keys.SVC_ENG_INT] = iv; it[Keys.SVC_ENG_LAST] = lk }
            1 -> { it[Keys.SVC_GBX_INT] = iv; it[Keys.SVC_GBX_LAST] = lk }
            2 -> { it[Keys.SVC_HUB_INT] = iv; it[Keys.SVC_HUB_LAST] = lk }
            3 -> { it[Keys.SVC_GRS_INT] = iv; it[Keys.SVC_GRS_LAST] = lk }
        }
    }

    suspend fun setVehicleSpecsAndAlerts(
        speedLimitAlertKmh: Int,
        rpmRedline: Int,
        fuelTankLiters: Int,
        fuelConsumptionLPer100Km: Float,
        tempWarningC: Int,
        oilPressureMinBar: Float,
        fuelWarningPercent: Int,
        voltageMinV: Float,
        voltageMaxV: Float
    ) = context.dataStore.edit {
        it[Keys.SPEED_LIMIT_ALERT_KMH] = speedLimitAlertKmh.coerceIn(0, 220)
        it[Keys.RPM_REDLINE] = rpmRedline.coerceIn(2000, 9000)
        it[Keys.FUEL_TANK_LITERS] = fuelTankLiters.coerceIn(5, 300)
        it[Keys.FUEL_CONS_L100] = fuelConsumptionLPer100Km.coerceIn(3f, 45f)
        it[Keys.TEMP_WARNING_C] = tempWarningC.coerceIn(60, 160)
        it[Keys.OIL_PRESSURE_MIN_BAR] = oilPressureMinBar.coerceIn(0.1f, 5.0f)
        it[Keys.FUEL_WARNING_PCT] = fuelWarningPercent.coerceIn(0, 50)
        it[Keys.VOLTAGE_MIN_V] = voltageMinV.coerceIn(7.0f, 14.0f)
        it[Keys.VOLTAGE_MAX_V] = voltageMaxV.coerceIn(13.0f, 18.5f)
    }

    suspend fun setEsp32CalibrationAndTrims(updated: DashboardSettings) = context.dataStore.edit {
        it[Keys.ESP32_RPM_PPR] = updated.esp32RpmPulsesPerRev.coerceIn(0.5f, 24f)
        it[Keys.ESP32_SPD_PPR] = updated.esp32SpdPulsesPerRev.coerceIn(1f, 64f)
        it[Keys.ESP32_SPD_PPK] = updated.esp32SpdPulsesPerKm.coerceIn(100, 100_000)
        it[Keys.ESP32_VOLT_RATIO] = updated.esp32VoltDivRatio.coerceIn(0.5f, 25f)
        it[Keys.ESP32_FUEL_EMPTY] = updated.esp32FuelMvEmpty.coerceIn(0, 3300)
        it[Keys.ESP32_FUEL_MV33] = updated.esp32FuelMv33.coerceIn(0, 3300)
        it[Keys.ESP32_FUEL_MV66] = updated.esp32FuelMv66.coerceIn(0, 3300)
        it[Keys.ESP32_FUEL_FULL] = updated.esp32FuelMvFull.coerceIn(0, 3300)
        it[Keys.ESP32_OILP_ZERO] = updated.esp32OilPMvZero.coerceIn(0, 3300)
        it[Keys.ESP32_OILP_MAXV] = updated.esp32OilPMvMax.coerceIn(0, 3300)
        it[Keys.ESP32_OILP_MAXB] = updated.esp32OilPMaxBar.coerceIn(1f, 16f)
        it[Keys.ESP32_OILT_COLDV] = updated.esp32OilTMvCold.coerceIn(0, 3300)
        it[Keys.ESP32_OILT_COLDD] = updated.esp32OilTColdDeg.coerceIn(-40, 80)
        it[Keys.ESP32_OILT_MID1V] = updated.esp32OilTMvMid1.coerceIn(0, 3300)
        it[Keys.ESP32_OILT_MID1D] = updated.esp32OilTMid1Deg.coerceIn(0, 120)
        it[Keys.ESP32_OILT_MID2V] = updated.esp32OilTMvMid2.coerceIn(0, 3300)
        it[Keys.ESP32_OILT_MID2D] = updated.esp32OilTMid2Deg.coerceIn(20, 150)
        it[Keys.ESP32_OILT_HOTV] = updated.esp32OilTMvHot.coerceIn(0, 3300)
        it[Keys.ESP32_OILT_HOTD] = updated.esp32OilTHotDeg.coerceIn(40, 180)
        it[Keys.ESP32_FUEL_SMOOTH] = updated.esp32FuelSmoothSec.coerceIn(0, 60)
        it[Keys.ESP32_OIL_SMOOTH] = updated.esp32OilSmoothSec.coerceIn(0, 30)
        it[Keys.RPM_CORRECTION_PCT] = updated.rpmCorrectionPercent.coerceIn(-50, 50)
        it[Keys.OIL_PRESSURE_OFFSET_BAR] = updated.oilPressureOffsetBar.coerceIn(-3f, 3f)
        it[Keys.OIL_TEMP_OFFSET_C] = updated.oilTempOffsetC.coerceIn(-40, 40)
        it[Keys.VOLTAGE_OFFSET_V] = updated.voltageOffsetV.coerceIn(-3f, 3f)
        it[Keys.FUEL_OFFSET_PCT] = updated.fuelOffsetPercent.coerceIn(-40, 40)
        it[Keys.ESP32_INV_MASK] = updated.esp32InvMask.coerceIn(0, 255)
        it[Keys.ESP32_BTN_CH] = updated.esp32BtnCh.take(6).joinToString(",")
        it[Keys.ESP32_BTN_MV] = updated.esp32BtnMv.take(6).joinToString(",")
        it[Keys.ESP32_GEAR_MODE] = updated.esp32GearMode.coerceIn(0, 2)
        it[Keys.ESP32_GEAR_INV_MASK] = updated.esp32GearInvMask.coerceIn(0, 15)
        it[Keys.ESP32_RPM_DEB_US] = updated.esp32RpmDebUs.coerceIn(200, 10_000)
        it[Keys.ESP32_SPD_DEB_US] = updated.esp32SpdDebUs.coerceIn(150, 10_000)
        it[Keys.ESP32_RPM_MIN_CUTOFF] = updated.esp32RpmMinCutoff.coerceIn(0, 600)
        it[Keys.ESP32_TX_INTERVAL_MS] = updated.esp32TxIntervalMs.coerceIn(50, 500)
        it[Keys.ESP32_AP_SSID] = updated.esp32ApSsid.trim().ifEmpty { "LuAZ-969M-Dash" }
        it[Keys.ESP32_AP_PASS] = updated.esp32ApPass.trim()
        it[Keys.ESP32_BLE_NAME] = updated.esp32BleName.trim().ifEmpty { "LuAZ-969M-ESP32" }
        it[Keys.ESP32_PINS] = updated.esp32Pins.serialize()
    }

    suspend fun setEsp32PinConfig(pins: com.example.model.Esp32PinConfig) = context.dataStore.edit {
        it[Keys.ESP32_PINS] = pins.serialize()
    }

    suspend fun restoreAllSettings(s: DashboardSettings) = context.dataStore.edit {
        it[Keys.ESP32_HOST] = s.esp32Host
        it[Keys.ESP32_PORT] = s.esp32Port
        it[Keys.AUTO_CONNECT_WIFI] = s.autoConnectWifi
        it[Keys.AUTO_DISCOVER_BLE] = s.autoDiscoverBle
        it[Keys.AUTO_LAUNCH_WEB] = s.autoLaunchWebOnConnect
        it[Keys.PREFER_ESP32_WEB] = s.preferEsp32HostedWebUi
        it[Keys.WEB_LAUNCH_TARGET] = s.webLaunchTarget.name
        it[Keys.LAYOUT_MODE] = s.layoutMode.name
        it[Keys.MAIN_CLUSTER_THEME] = s.mainClusterTheme.name
        it[Keys.DOUBLE_TAP_ACTION] = s.doubleTapAction.name
        it[Keys.ORIENTATION_MODE] = s.orientationMode.name
        it[Keys.SPLASH_DURATION_SEC] = s.splashDurationSec.coerceIn(0, 15)
        it[Keys.INCLINOMETER_STYLE] = s.inclinometerStyle
        it[Keys.USE_PHONE_SENSORS] = s.usePhoneSensors
        it[Keys.SELECTED_MAP_APP_ID] = s.selectedMapAppId
        it[Keys.CUSTOM_MAPS] = s.customMapsSerialized
        it[Keys.HIDE_SYSTEM_BARS] = s.hideSystemBars
        it[Keys.ODOMETER_BASE_KM] = s.odometerBaseKm
        it[Keys.TRIP_KM] = s.tripKm
        it[Keys.WHEEL_DIAMETER_MM] = s.wheelDiameterMm
        it[Keys.REF_WHEEL_DIAMETER_MM] = s.referenceWheelDiameterMm
        it[Keys.SPEED_CORRECTION_PCT] = s.speedCorrectionPercent
        it[Keys.SERVICE_INTERVAL_KM] = s.serviceIntervalKm
        it[Keys.LAST_SERVICE_ODOMETER_KM] = s.lastServiceOdometerKm
        it[Keys.SVC_ENG_INT] = s.serviceEngineIntervalKm
        it[Keys.SVC_ENG_LAST] = s.serviceEngineLastKm
        it[Keys.SVC_GBX_INT] = s.serviceGearboxIntervalKm
        it[Keys.SVC_GBX_LAST] = s.serviceGearboxLastKm
        it[Keys.SVC_HUB_INT] = s.serviceHubsIntervalKm
        it[Keys.SVC_HUB_LAST] = s.serviceHubsLastKm
        it[Keys.SVC_GRS_INT] = s.serviceGreaseIntervalKm
        it[Keys.SVC_GRS_LAST] = s.serviceGreaseLastKm
        it[Keys.SPEED_LIMIT_ALERT_KMH] = s.speedLimitAlertKmh
        it[Keys.RPM_REDLINE] = s.rpmRedline
        it[Keys.FUEL_TANK_LITERS] = s.fuelTankLiters
        it[Keys.FUEL_CONS_L100] = s.fuelConsumptionLPer100Km
        it[Keys.TEMP_WARNING_C] = s.tempWarningC
        it[Keys.OIL_PRESSURE_MIN_BAR] = s.oilPressureMinBar
        it[Keys.FUEL_WARNING_PCT] = s.fuelWarningPercent
        it[Keys.VOLTAGE_MIN_V] = s.voltageMinV
        it[Keys.VOLTAGE_MAX_V] = s.voltageMaxV
        it[Keys.BRIGHTNESS_MODE] = s.brightnessMode.name
        it[Keys.NIGHT_DIMMER_LEVEL] = s.nightDimmerLevel.name
        it[Keys.MIN_NIGHT_BRIGHT_PCT] = s.minNightBrightnessPct
        it[Keys.MAX_DAY_BRIGHT_PCT] = s.maxDayBrightnessPct
        it[Keys.DARK_LUX_THRESHOLD] = s.darkLuxThreshold
        it[Keys.PERFORMANCE_PROFILE] = s.performanceProfile.name
        it[Keys.IGNITION_POWER_MODE] = s.ignitionPowerMode.name
        it[Keys.TRIP_POPUP_MODE] = s.tripAutoPopupMode.name
        it[Keys.LOG_INTERVAL_MODE] = s.logIntervalMode.name
        it[Keys.BTN_1_ACTION] = s.btn1Action.name
        it[Keys.BTN_2_ACTION] = s.btn2Action.name
        it[Keys.BTN_3_ACTION] = s.btn3Action.name
        it[Keys.BTN_4_ACTION] = s.btn4Action.name
        it[Keys.BTN_5_ACTION] = s.btn5Action.name
        it[Keys.BTN_6_ACTION] = s.btn6Action.name
        it[Keys.ESP32_BTN_CH] = s.esp32BtnCh.joinToString(",")
        it[Keys.ESP32_BTN_MV] = s.esp32BtnMv.joinToString(",")
        it[Keys.ESP32_INV_MASK] = s.esp32InvMask
        it[Keys.ESP32_RPM_PPR] = s.esp32RpmPulsesPerRev
        it[Keys.ESP32_SPD_PPR] = s.esp32SpdPulsesPerRev
        it[Keys.ESP32_SPD_PPK] = s.esp32SpdPulsesPerKm
        it[Keys.ESP32_VOLT_RATIO] = s.esp32VoltDivRatio
        it[Keys.ESP32_FUEL_EMPTY] = s.esp32FuelMvEmpty
        it[Keys.ESP32_FUEL_MV33] = s.esp32FuelMv33
        it[Keys.ESP32_FUEL_MV66] = s.esp32FuelMv66
        it[Keys.ESP32_FUEL_FULL] = s.esp32FuelMvFull
        it[Keys.ESP32_OILP_ZERO] = s.esp32OilPMvZero
        it[Keys.ESP32_OILP_MAXV] = s.esp32OilPMvMax
        it[Keys.ESP32_OILP_MAXB] = s.esp32OilPMaxBar
        it[Keys.ESP32_OILT_COLDV] = s.esp32OilTMvCold
        it[Keys.ESP32_OILT_COLDD] = s.esp32OilTColdDeg
        it[Keys.ESP32_OILT_MID1V] = s.esp32OilTMvMid1
        it[Keys.ESP32_OILT_MID1D] = s.esp32OilTMid1Deg
        it[Keys.ESP32_OILT_MID2V] = s.esp32OilTMvMid2
        it[Keys.ESP32_OILT_MID2D] = s.esp32OilTMid2Deg
        it[Keys.ESP32_OILT_HOTV] = s.esp32OilTMvHot
        it[Keys.ESP32_OILT_HOTD] = s.esp32OilTHotDeg
        it[Keys.ESP32_FUEL_SMOOTH] = s.esp32FuelSmoothSec
        it[Keys.ESP32_OIL_SMOOTH] = s.esp32OilSmoothSec
        it[Keys.RPM_CORRECTION_PCT] = s.rpmCorrectionPercent
        it[Keys.OIL_PRESSURE_OFFSET_BAR] = s.oilPressureOffsetBar
        it[Keys.OIL_TEMP_OFFSET_C] = s.oilTempOffsetC
        it[Keys.VOLTAGE_OFFSET_V] = s.voltageOffsetV
        it[Keys.FUEL_OFFSET_PCT] = s.fuelOffsetPercent
        it[Keys.ESP32_GEAR_MODE] = s.esp32GearMode.coerceIn(0, 2)
        it[Keys.ESP32_GEAR_INV_MASK] = s.esp32GearInvMask.coerceIn(0, 15)
        it[Keys.ESP32_RPM_DEB_US] = s.esp32RpmDebUs.coerceIn(200, 10_000)
        it[Keys.ESP32_SPD_DEB_US] = s.esp32SpdDebUs.coerceIn(150, 10_000)
        it[Keys.ESP32_RPM_MIN_CUTOFF] = s.esp32RpmMinCutoff.coerceIn(0, 600)
        it[Keys.ESP32_TX_INTERVAL_MS] = s.esp32TxIntervalMs.coerceIn(50, 500)
        it[Keys.ESP32_AP_SSID] = s.esp32ApSsid
        it[Keys.ESP32_AP_PASS] = s.esp32ApPass
        it[Keys.ESP32_BLE_NAME] = s.esp32BleName
        it[Keys.ESP32_PINS] = s.esp32Pins.serialize()
    }
}
