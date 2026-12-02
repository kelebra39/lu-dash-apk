package com.example.model

enum class TelemetrySource(val label: String) {
    DISCONNECTED("ОЖИДАНИЕ ESP32"),
    ESP32_WIFI("ESP32 • WI-FI"),
    ESP32_BLE("ESP32 • BLE"),
    ESP32_BT_SPP("ESP32 • BT SPP"),
    TEST_BENCH("ТЕСТОВЫЙ СТЕНД")
}

enum class WebLaunchTarget {
    EMBEDDED_WEBVIEW,
    EXTERNAL_BROWSER
}

enum class DashboardLayoutMode {
    AUTO,
    FULL_MAIN,
    SPLIT_DUAL
}

data class DiscoveredDevice(
    val id: String,
    val name: String,
    val transport: String, // "Wi-Fi" | "BLE" | "BT Classic"
    val address: String,   // IP:port or MAC
    val rssi: Int = 0
)

data class VehicleTelemetry(
    val speedKmh: Int = 0,
    val rpm: Int = 0,
    val gear: String = "N",
    val odometerKm: Double = 12345.6,
    val voltage: Float = 0.0f,
    val fuelPercent: Int = 0,
    val oilPressureBar: Float = 0.0f,
    val oilTempC: Int = 20,
    val rearAxleEngaged: Boolean = false,   // Задний мост
    val diffLockEngaged: Boolean = false,   // Блокировка
    val lowGearEngaged: Boolean = false,    // Раздатка / понижающая
    val brakesEngaged: Boolean = false,     // Тормоз
    val leftTurnSignal: Boolean = false,    // Левый поворотник
    val rightTurnSignal: Boolean = false,   // Правый поворотник
    val hazardLights: Boolean = false,      // Аварийка
    val pitchDeg: Float = 0f,               // Тангаж
    val rollDeg: Float = 0f,                // Крен
    val headingDeg: Float = 0f,             // Компас 0..360
    val lateralG: Float = 0f,               // Боковое ускорение (g)
    val longitudinalG: Float = 0f,          // Продольное ускорение (g)
    val dataSource: TelemetrySource = TelemetrySource.DISCONNECTED,
    val lastPacketMs: Long = 0L,
    val esp32IpAddress: String = ""
) {
    fun compassDirectionRu(): String {
        val h = ((headingDeg % 360f) + 360f) % 360f
        return when {
            h < 22.5f || h >= 337.5f -> "С"
            h < 67.5f -> "СВ"
            h < 112.5f -> "В"
            h < 157.5f -> "ЮВ"
            h < 202.5f -> "Ю"
            h < 247.5f -> "ЮЗ"
            h < 292.5f -> "З"
            else -> "СЗ"
        }
    }

    fun toJsonString(): String {
        return """
            {"spd":$speedKmh,"rpm":$rpm,"gear":"$gear","odo":$odometerKm,"volt":$voltage,"fuel":$fuelPercent,"oilP":$oilPressureBar,"oilT":$oilTempC,"rear":${if (rearAxleEngaged) 1 else 0},"lock":${if (diffLockEngaged) 1 else 0},"low":${if (lowGearEngaged) 1 else 0},"brake":${if (brakesEngaged) 1 else 0},"turnL":${if (leftTurnSignal) 1 else 0},"turnR":${if (rightTurnSignal) 1 else 0},"haz":${if (hazardLights) 1 else 0},"pitch":$pitchDeg,"roll":$rollDeg,"hdg":$headingDeg,"latG":$lateralG,"lonG":$longitudinalG,"src":"${dataSource.label}"}
        """.trimIndent()
    }
}

data class DashboardSettings(
    val esp32Host: String = "192.168.4.1",
    val esp32Port: Int = 80,
    val autoConnectWifi: Boolean = true,
    val autoDiscoverBle: Boolean = true,
    val autoLaunchWebOnConnect: Boolean = true,
    val preferEsp32HostedWebUi: Boolean = false,
    val webLaunchTarget: WebLaunchTarget = WebLaunchTarget.EMBEDDED_WEBVIEW,
    val layoutMode: DashboardLayoutMode = DashboardLayoutMode.AUTO,
    val inclinometerStyle: Int = 1, // 1..10
    val usePhoneSensors: Boolean = true,
    val lastBtAddress: String = "",
    val customMapsSerialized: String = "",
    val selectedMapAppId: String = "builtin:gps",
    val hideSystemBars: Boolean = true,
    val hasInclinometerZero: Boolean = false,
    val incZeroX: Float = 0f,
    val incZeroY: Float = 0f,
    val incZeroZ: Float = 1f,
    val pitchZeroOffsetDeg: Float = 0f,
    val rollZeroOffsetDeg: Float = 0f
)
