package com.example.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class TelemetrySource(val label: String) {
    DISCONNECTED("ОЖИДАНИЕ ESP32"),
    ESP32_WIFI("ESP32 • WI-FI"),
    ESP32_BLE("ESP32 • BLE"),
    ESP32_BT_SPP("ESP32 • BT SPP"),
    TEST_BENCH("ТЕСТОВЫЙ СТЕНД")
}

enum class WebLaunchTarget(val label: String) {
    EMBEDDED_WEBVIEW("Встроенный WebView"),
    EXTERNAL_BROWSER("Браузер (Chrome)")
}

enum class DashboardLayoutMode(val label: String) {
    AUTO("Авто"),
    FULL_MAIN("Во весь экран"),
    SPLIT_DUAL("Сплит (2 окна)")
}

enum class MainClusterTheme(val label: String, val subtitle: String) {
    CLASSIC_AMBER("1. ЛуАЗ Классик", "Центральный спидометр с дугами по краям"),
    OFFROAD_TACTIC("2. Офроуд Тактик", "Шкалы-крылья, 3D-уклон и лента компаса"),
    RETRO_RALLY("3. Ретро Ралли", "Стрелочные приборы, ЖК-окно и тактический курс")
}

enum class DoubleTapAction(val label: String, val subtitle: String) {
    MENU_TOGGLE("Меню настроек ↔ Обратно", "Двойной тап открывает Меню и возвращает обратно"),
    WEB_TOGGLE("Web-вариант ↔ Главный", "Двойной тап переключает Web-панель и приложение"),
    MAIN_CLUSTER("Главный вариант (Весь экран ↔ Сплит)", "Двойной тап переключает главный экран и сплит"),
    OFF("Отключено", "Двойной тап отключён")
}

enum class AppOrientationMode(val label: String) {
    AUTO("Авто"),
    LANDSCAPE("Альбом"),
    PORTRAIT("Портрет")
}

enum class BrightnessMode(val label: String) {
    SYSTEM("Системная авто"),
    LIGHT_SENSOR("По датчику света (люкс)"),
    AUTO_TIME("Авто по времени (день/ночь)"),
    DAY_MANUAL("Всегда День"),
    NIGHT_MANUAL("Всегда Ночь (приглушённо)")
}

enum class NightDimmerLevel(val label: String, val overlayAlpha: Float, val redTint: Boolean) {
    OFF("Выкл (без затемнения)", 0f, false),
    SOFT("Мягкое приглушение (18%)", 0.18f, false),
    MEDIUM("Среднее ночное (36%)", 0.36f, false),
    NIGHT_RED("Ночной красный фильтр (26%)", 0.26f, true)
}

enum class PerformanceProfile(val label: String) {
    FULL_60FPS("Полная графика (60 FPS)"),
    BALANCED("Оптимальный (без лишнего свечения)"),
    ECO_LEGACY("Эконом CPU (для Nexus 7 2012)")
}

enum class IgnitionPowerMode(val label: String) {
    OFF("Выкл (экран всегда активен)"),
    CHARGER("По питанию USB / 12В"),
    ESP32("По связи с ESP32"),
    CHARGER_OR_ESP32("Питание 12В + связь ESP32")
}

enum class TripAutoPopupMode(val label: String) {
    OFF("Не показывать автоматически"),
    SEC_8("Показать итоги на 8 сек"),
    SEC_15("Показать итоги на 15 сек"),
    KEEP("Показывать до закрытия")
}

enum class LogIntervalMode(val label: String, val intervalMs: Long) {
    OFF("Выкл", 0L),
    SEC_1("Каждую 1 сек", 1000L),
    SEC_2("Каждые 2 сек", 2000L),
    SEC_5("Каждые 5 сек", 5000L)
}

enum class SpeedCalibrationMethod(val label: String) {
    GPS_AUTO("По GPS планшета (авто)"),
    COMPANION_CAR("По скорости соседнего авто (вручную)"),
    MANUAL_PPK("Ручной ввод имп/км")
}

enum class SteeringAction(val label: String) {
    MODE_COMMON_CYCLE("Общий / Смена режима"),
    MODE_COMPASS("Режим: Компас"),
    MODE_SPEEDOMETER("Режим: Спидометр"),
    MODE_INCLINOMETER("Режим: Уклон"),
    MODE_MAP("Режим: Карта"),
    MODE_PLAYER("Режим: Плеер"),
    MODE_GMETER("Режим: G-метр"),
    MODE_WEB_TOGGLE("Режим: Web-панель"),
    CYCLE_MAIN_THEME("Смена вида приборки"),
    MEDIA_NEXT("Музыка: След. трек"),
    MEDIA_PREV("Музыка: Пред. трек"),
    MEDIA_PLAY_PAUSE("Музыка: Пауза / Пуск"),
    MEDIA_VOL_UP("Музыка: Громче +"),
    MEDIA_VOL_DOWN("Музыка: Тише -"),
    INCLINOMETER_ZERO("Обнулить уклон (0°)")
}

data class DiscoveredDevice(
    val id: String,
    val name: String,
    val transport: String,
    val address: String,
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
    val rearAxleEngaged: Boolean = false,
    val diffLockEngaged: Boolean = false,
    val lowGearEngaged: Boolean = false,
    val brakesEngaged: Boolean = false,
    val leftTurnSignal: Boolean = false,
    val rightTurnSignal: Boolean = false,
    val hazardLights: Boolean = false,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val headingDeg: Float = 0f,
    val lateralG: Float = 0f,
    val longitudinalG: Float = 0f,
    val lastButtonId: Int = 0,
    val buttonEventSeq: Long = 0L,
    val dataSource: TelemetrySource = TelemetrySource.DISCONNECTED,
    val lastPacketMs: Long = 0L,
    val esp32IpAddress: String = ""
) {
    fun isLowCrawlerActive(): Boolean = lowGearEngaged || gear.equals("L", ignoreCase = true)

    fun effectiveGearText(): String = if (isLowCrawlerActive()) "L" else gear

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

    fun toJsonString(
        mainThemeIndex: Int = 0,
        rpmRedline: Int = 5000,
        tempWarningC: Int = 110,
        oilPressureMinBar: Float = 1.0f,
        fuelWarningPercent: Int = 15,
        voltageMinV: Float = 11.5f,
        voltageMaxV: Float = 15.2f,
        speedLimitKmh: Int = 0,
        inclinometerStyle: Int = 1,
        isNight: Boolean = false,
        ecoMode: Boolean = false
    ): String {
        val conn = if (dataSource != TelemetrySource.DISCONNECTED) 1 else 0
        return """
            {"spd":$speedKmh,"rpm":$rpm,"gear":"$gear","odo":$odometerKm,"volt":$voltage,"fuel":$fuelPercent,"oilP":$oilPressureBar,"oilT":$oilTempC,"rear":${if (rearAxleEngaged) 1 else 0},"lock":${if (diffLockEngaged) 1 else 0},"low":${if (lowGearEngaged) 1 else 0},"brake":${if (brakesEngaged) 1 else 0},"turnL":${if (leftTurnSignal) 1 else 0},"turnR":${if (rightTurnSignal) 1 else 0},"haz":${if (hazardLights) 1 else 0},"pitch":$pitchDeg,"roll":$rollDeg,"hdg":$headingDeg,"latG":$lateralG,"lonG":$longitudinalG,"btn":$lastButtonId,"btnSeq":$buttonEventSeq,"theme":$mainThemeIndex,"redline":$rpmRedline,"tempWarn":$tempWarningC,"oilMin":$oilPressureMinBar,"fuelWarn":$fuelWarningPercent,"voltMin":$voltageMinV,"voltMax":$voltageMaxV,"spdLim":$speedLimitKmh,"incStyle":$inclinometerStyle,"conn":$conn,"night":${if (isNight) 1 else 0},"eco":${if (ecoMode) 1 else 0},"src":"${dataSource.label}"}
        """.trimIndent()
    }
}

data class Esp32PinConfig(
    val pinKey1: Int = 34,
    val pinKey2: Int = 35,
    val pinRpm: Int = 19,
    val pinSpd: Int = 21,
    val pinVolt: Int = 36,
    val pinFuel: Int = 39,
    val pinOilP: Int = 32,
    val pinOilT: Int = 33,
    val pinRear: Int = 25,
    val pinLock: Int = 26,
    val pinLow: Int = 27,
    val pinBrake: Int = 14,
    val pinTurnL: Int = 13,
    val pinTurnR: Int = 16,
    val pinHaz: Int = 17,
    val pinReverse: Int = 18,
    val pinGear1: Int = 22,
    val pinGear2: Int = 23,
    val pinGear3: Int = 5,
    val pinGear4: Int = 15,
    val pinDebugBtn: Int = 4,
    val pinLed: Int = 2
) {
    fun serialize(): String = listOf(
        pinKey1, pinKey2, pinRpm, pinSpd, pinVolt, pinFuel, pinOilP, pinOilT,
        pinRear, pinLock, pinLow, pinBrake, pinTurnL, pinTurnR, pinHaz, pinReverse,
        pinGear1, pinGear2, pinGear3, pinGear4, pinDebugBtn, pinLed
    ).joinToString(",")

    companion object {
        fun deserialize(raw: String?): Esp32PinConfig {
            val parts = raw?.split(",")?.mapNotNull { it.trim().toIntOrNull() } ?: return Esp32PinConfig()
            if (parts.size < 22) return Esp32PinConfig()
            return Esp32PinConfig(
                pinKey1 = parts[0],
                pinKey2 = parts[1],
                pinRpm = parts[2],
                pinSpd = parts[3],
                pinVolt = parts[4],
                pinFuel = parts[5],
                pinOilP = parts[6],
                pinOilT = parts[7],
                pinRear = parts[8],
                pinLock = parts[9],
                pinLow = parts[10],
                pinBrake = parts[11],
                pinTurnL = parts[12],
                pinTurnR = parts[13],
                pinHaz = parts[14],
                pinReverse = parts[15],
                pinGear1 = parts[16],
                pinGear2 = parts[17],
                pinGear3 = parts[18],
                pinGear4 = parts[19],
                pinDebugBtn = parts[20],
                pinLed = parts[21]
            )
        }
    }
}

data class Esp32DeviceInfo(
    val fw: String = "",
    val chip: String = "ESP32",
    val freeHeap: Long = 0L,
    val sketchSize: Long = 0L,
    val freeSketch: Long = 0L,
    val uptimeSec: Long = 0L,
    val ip: String = "",
    val ssid: String = "",
    val bleName: String = "",
    val clients: Int = 0
)

data class Esp32RawTelemetry(
    val vMv: Int = 0,
    val fMv: Int = 0,
    val opMv: Int = 0,
    val otMv: Int = 0,
    val k1Mv: Int = 3300,
    val k2Mv: Int = 3300,
    val rpmHz: Float = 0f,
    val spdHz: Float = 0f,
    val spd: Int = 0,
    val rpm: Int = 0,
    val volt: Float = 0f,
    val fuel: Int = 0,
    val oilP: Float = 0f,
    val oilT: Int = 20,
    val gear: String = "N",
    val digRear: Boolean = false,
    val digLock: Boolean = false,
    val digLow: Boolean = false,
    val digBrake: Boolean = false,
    val digTurnL: Boolean = false,
    val digTurnR: Boolean = false,
    val digHaz: Boolean = false,
    val digRev: Boolean = false,
    val digG1: Boolean = false,
    val digG2: Boolean = false,
    val digG3: Boolean = false,
    val digG4: Boolean = false,
    val digRawMask: Int = 0,
    val invMask: Int = 255,
    val timestampMs: Long = 0L
)

data class TripSummaryStats(
    val startTimestampMs: Long = System.currentTimeMillis(),
    val elapsedSec: Long = 0L,
    val distanceKm: Double = 0.0,
    val maxSpeedKmh: Int = 0,
    val maxPitchDeg: Float = 0f,
    val maxRollDeg: Float = 0f,
    val maxLateralG: Float = 0f,
    val maxLongitudinalG: Float = 0f,
    val maxTotalG: Float = 0f,
    val minOilPressureBar: Float? = null,
    val maxOilTempC: Int? = null,
    val minVoltage: Float? = null,
    val maxVoltage: Float? = null
) {
    fun avgSpeedKmh(): Int {
        if (elapsedSec < 5L || distanceKm <= 0.001) return 0
        return ((distanceKm / (elapsedSec / 3600.0))).roundToInt().coerceIn(0, 220)
    }

    fun recordedWith(t: VehicleTelemetry, deltaDistKm: Double, dtSec: Long): TripSummaryStats {
        val totG = sqrt((t.lateralG * t.lateralG + t.longitudinalG * t.longitudinalG).toDouble()).toFloat()
        val liveSource = t.dataSource != TelemetrySource.DISCONNECTED
        return copy(
            elapsedSec = elapsedSec + dtSec.coerceAtLeast(0L),
            distanceKm = distanceKm + deltaDistKm.coerceAtLeast(0.0),
            maxSpeedKmh = maxOf(maxSpeedKmh, t.speedKmh),
            maxPitchDeg = maxOf(maxPitchDeg, abs(t.pitchDeg)),
            maxRollDeg = maxOf(maxRollDeg, abs(t.rollDeg)),
            maxLateralG = maxOf(maxLateralG, abs(t.lateralG)),
            maxLongitudinalG = maxOf(maxLongitudinalG, abs(t.longitudinalG)),
            maxTotalG = maxOf(maxTotalG, totG),
            minOilPressureBar = if (liveSource && t.oilPressureBar > 0.05f) {
                minOilPressureBar?.let { minOf(it, t.oilPressureBar) } ?: t.oilPressureBar
            } else minOilPressureBar,
            maxOilTempC = if (liveSource) {
                maxOilTempC?.let { maxOf(it, t.oilTempC) } ?: t.oilTempC
            } else maxOilTempC,
            minVoltage = if (liveSource && t.voltage > 1.0f) {
                minVoltage?.let { minOf(it, t.voltage) } ?: t.voltage
            } else minVoltage,
            maxVoltage = if (liveSource && t.voltage > 1.0f) {
                maxVoltage?.let { maxOf(it, t.voltage) } ?: t.voltage
            } else maxVoltage
        )
    }
}

data class TelemetryLogSample(
    val timestampMs: Long,
    val speedKmh: Int,
    val rpm: Int,
    val oilPressureBar: Float,
    val oilTempC: Int,
    val voltage: Float,
    val fuelPercent: Int,
    val pitchDeg: Float,
    val rollDeg: Float,
    val totalG: Float
)

data class BrightnessOutput(
    val screenBrightnessFloat: Float, // -1f = system auto, 0.05f..1.0f = manual/lux
    val percentDisplay: Int,
    val isNightActive: Boolean,
    val dimmerAlpha: Float,
    val redTint: Boolean
)

data class DashboardSettings(
    val esp32Host: String = "192.168.4.1",
    val esp32Port: Int = 80,
    val autoConnectWifi: Boolean = true,
    val autoDiscoverBle: Boolean = true,
    val autoLaunchWebOnConnect: Boolean = true,
    val preferEsp32HostedWebUi: Boolean = false,
    val webLaunchTarget: WebLaunchTarget = WebLaunchTarget.EMBEDDED_WEBVIEW,
    val layoutMode: DashboardLayoutMode = DashboardLayoutMode.FULL_MAIN,
    val mainClusterTheme: MainClusterTheme = MainClusterTheme.CLASSIC_AMBER,
    val doubleTapAction: DoubleTapAction = DoubleTapAction.MENU_TOGGLE,
    val orientationMode: AppOrientationMode = AppOrientationMode.AUTO,
    val splashDurationSec: Int = 5,
    val inclinometerStyle: Int = 1,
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
    val rollZeroOffsetDeg: Float = 0f,
    val btn1Action: SteeringAction = SteeringAction.MODE_COMMON_CYCLE,
    val btn2Action: SteeringAction = SteeringAction.MODE_COMPASS,
    val btn3Action: SteeringAction = SteeringAction.MODE_SPEEDOMETER,
    val btn4Action: SteeringAction = SteeringAction.MEDIA_NEXT,
    val btn5Action: SteeringAction = SteeringAction.MEDIA_PREV,
    val btn6Action: SteeringAction = SteeringAction.MEDIA_PLAY_PAUSE,
    // ESP32 6-button wiring (ch=1 KEY1 / ch=2 KEY2, mv=0..3300) & discrete input inversion mask
    val esp32BtnCh: List<Int> = listOf(1, 1, 1, 2, 2, 2),
    val esp32BtnMv: List<Int> = listOf(50, 680, 1420, 50, 680, 1420),
    val esp32InvMask: Int = 255,

    val odometerBaseKm: Double = 12345.6,
    val tripKm: Double = 0.0,
    val wheelDiameterMm: Int = 595,
    val referenceWheelDiameterMm: Int = 595,
    val speedCorrectionPercent: Int = 0,
    val serviceIntervalKm: Int = 5000,
    val lastServiceOdometerKm: Double = 10000.0,
    // 4-assembly LuAZ maintenance journal
    val serviceEngineIntervalKm: Int = 5000,
    val serviceEngineLastKm: Double = 10000.0,
    val serviceGearboxIntervalKm: Int = 15000,
    val serviceGearboxLastKm: Double = 8000.0,
    val serviceHubsIntervalKm: Int = 15000,
    val serviceHubsLastKm: Double = 8000.0,
    val serviceGreaseIntervalKm: Int = 3000,
    val serviceGreaseLastKm: Double = 11000.0,

    val speedLimitAlertKmh: Int = 0,
    val rpmRedline: Int = 5000,
    val fuelTankLiters: Int = 34,
    val fuelConsumptionLPer100Km: Float = 11.0f,
    val tempWarningC: Int = 110,
    val oilPressureMinBar: Float = 1.0f,
    val fuelWarningPercent: Int = 15,
    val voltageMinV: Float = 11.5f,
    val voltageMaxV: Float = 15.2f,

    // Display Day/Night, Light Sensor & Performance
    val brightnessMode: BrightnessMode = BrightnessMode.LIGHT_SENSOR,
    val nightDimmerLevel: NightDimmerLevel = NightDimmerLevel.SOFT,
    val minNightBrightnessPct: Int = 18,
    val maxDayBrightnessPct: Int = 95,
    val darkLuxThreshold: Int = 45,
    val performanceProfile: PerformanceProfile = PerformanceProfile.FULL_60FPS,
    val ignitionPowerMode: IgnitionPowerMode = IgnitionPowerMode.CHARGER_OR_ESP32,
    val tripAutoPopupMode: TripAutoPopupMode = TripAutoPopupMode.SEC_15,
    val logIntervalMode: LogIntervalMode = LogIntervalMode.SEC_2,

    // ESP32 hardware calibration (4-point LUT + smoothing)
    val esp32RpmPulsesPerRev: Float = 4.0f,
    val esp32SpdPulsesPerRev: Float = 6.0f,
    val esp32SpdPulsesPerKm: Int = 6000,
    val esp32VoltDivRatio: Float = 5.70f,
    val esp32FuelMvEmpty: Int = 2600,
    val esp32FuelMv33: Int = 1880,
    val esp32FuelMv66: Int = 1150,
    val esp32FuelMvFull: Int = 450,
    val esp32OilPMvZero: Int = 400,
    val esp32OilPMvMax: Int = 2900,
    val esp32OilPMaxBar: Float = 6.0f,
    val esp32OilTMvCold: Int = 2700,
    val esp32OilTColdDeg: Int = 20,
    val esp32OilTMvMid1: Int = 1850,
    val esp32OilTMid1Deg: Int = 50,
    val esp32OilTMvMid2: Int = 1080,
    val esp32OilTMid2Deg: Int = 85,
    val esp32OilTMvHot: Int = 580,
    val esp32OilTHotDeg: Int = 110,
    val esp32FuelSmoothSec: Int = 5,
    val esp32OilSmoothSec: Int = 2,

    // ESP32 firmware runtime tuning & sketch generator configuration
    val esp32GearMode: Int = 0,
    val esp32GearInvMask: Int = 15,
    val esp32RpmDebUs: Int = 1200,
    val esp32SpdDebUs: Int = 800,
    val esp32RpmMinCutoff: Int = 150,
    val esp32TxIntervalMs: Int = 100,
    val esp32ApSsid: String = "LuAZ-969M-Dash",
    val esp32ApPass: String = "12345678",
    val esp32BleName: String = "LuAZ-969M-ESP32",
    val esp32Pins: Esp32PinConfig = Esp32PinConfig(),

    // App-side sensor trims
    val rpmCorrectionPercent: Int = 0,
    val oilPressureOffsetBar: Float = 0.0f,
    val oilTempOffsetC: Int = 0,
    val voltageOffsetV: Float = 0.0f,
    val fuelOffsetPercent: Int = 0
) {
    fun actionForButton(buttonId: Int): SteeringAction {
        return when (buttonId) {
            1 -> btn1Action
            2 -> btn2Action
            3 -> btn3Action
            4 -> btn4Action
            5 -> btn5Action
            6 -> btn6Action
            else -> SteeringAction.MODE_COMMON_CYCLE
        }
    }

    fun effectiveSpeedMultiplier(): Float {
        val ratio = wheelDiameterMm.coerceIn(350, 1200).toFloat() /
            referenceWheelDiameterMm.coerceIn(350, 1200).toFloat()
        val trim = 1f + (speedCorrectionPercent.coerceIn(-30, 30) / 100f)
        return (ratio * trim).coerceIn(0.4f, 2.2f)
    }

    fun applyTelemetryCalibration(raw: VehicleTelemetry): VehicleTelemetry {
        val correctedSpeed = kotlin.math.round(raw.speedKmh * effectiveSpeedMultiplier()).toInt().coerceIn(0, 220)
        val rpmMult = (1f + rpmCorrectionPercent.coerceIn(-50, 50) / 100f).coerceIn(0.25f, 2.0f)
        val correctedRpm = kotlin.math.round(raw.rpm * rpmMult).toInt().coerceIn(0, 9000)
        val correctedOilP = (raw.oilPressureBar + oilPressureOffsetBar.coerceIn(-3f, 3f)).coerceIn(0f, 10f)
        val correctedOilT = (raw.oilTempC + oilTempOffsetC.coerceIn(-40, 40)).coerceIn(-30, 160)
        val correctedVolt = (raw.voltage + voltageOffsetV.coerceIn(-3f, 3f)).coerceIn(0f, 20f)
        val correctedFuel = (raw.fuelPercent + fuelOffsetPercent.coerceIn(-40, 40)).coerceIn(0, 100)
        return raw.copy(
            speedKmh = correctedSpeed,
            rpm = correctedRpm,
            oilPressureBar = correctedOilP,
            oilTempC = correctedOilT,
            voltage = correctedVolt,
            fuelPercent = correctedFuel
        )
    }

    fun nextServiceOdometerKm(): Double = lastServiceOdometerKm + serviceIntervalKm.coerceAtLeast(500)

    fun kmUntilService(currentOdometerKm: Double = odometerBaseKm): Double =
        nextServiceOdometerKm() - currentOdometerKm

    fun estimatedRangeKm(fuelPct: Int): Int {
        val cons = fuelConsumptionLPer100Km.coerceIn(3f, 45f)
        val litersLeft = fuelTankLiters * (fuelPct.coerceIn(0, 100) / 100f)
        return ((litersLeft / cons) * 100f).roundToInt().coerceIn(0, 2000)
    }

    fun computeBrightnessOutput(lux: Float, hasLightSensor: Boolean, hourOfDay: Int): BrightnessOutput {
        val minF = (minNightBrightnessPct.coerceIn(5, 60) / 100f)
        val maxF = (maxDayBrightnessPct.coerceIn(40, 100) / 100f).coerceAtLeast(minF + 0.05f)
        val nightByTime = hourOfDay < 7 || hourOfDay >= 20

        val (brightF, isNight) = when (brightnessMode) {
            BrightnessMode.SYSTEM -> -1f to nightByTime
            BrightnessMode.DAY_MANUAL -> maxF to false
            BrightnessMode.NIGHT_MANUAL -> minF to true
            BrightnessMode.AUTO_TIME -> (if (nightByTime) minF else maxF) to nightByTime
            BrightnessMode.LIGHT_SENSOR -> {
                if (!hasLightSensor) {
                    (if (nightByTime) minF else maxF) to nightByTime
                } else {
                    val safeLux = lux.coerceIn(1f, 15000f)
                    // Log curve: 2 lux -> 0.0, 2500 lux -> 1.0
                    val norm = ((ln(safeLux) - ln(2f)) / (ln(2500f) - ln(2f))).coerceIn(0f, 1f)
                    val target = (minF + norm * (maxF - minF)).coerceIn(0.05f, 1.0f)
                    target to (safeLux <= darkLuxThreshold.toFloat())
                }
            }
        }
        val pct = if (brightF < 0f) -1 else (brightF * 100f).roundToInt()
        val activeDim = if (isNight || brightnessMode == BrightnessMode.NIGHT_MANUAL) nightDimmerLevel.overlayAlpha else 0f
        val red = (isNight || brightnessMode == BrightnessMode.NIGHT_MANUAL) && nightDimmerLevel.redTint
        return BrightnessOutput(
            screenBrightnessFloat = brightF,
            percentDisplay = pct,
            isNightActive = isNight,
            dimmerAlpha = activeDim,
            redTint = red
        )
    }

    fun toEsp32CalibrationMap(includeOdometer: Boolean = false, currentOdoKm: Double = odometerBaseKm): Map<String, String> {
        val map = linkedMapOf(
            "rpmPpr" to String.format(Locale.US, "%.2f", esp32RpmPulsesPerRev.coerceIn(0.5f, 24f)),
            "spdPpr" to String.format(Locale.US, "%.2f", esp32SpdPulsesPerRev.coerceIn(1f, 64f)),
            "spdPpk" to esp32SpdPulsesPerKm.coerceIn(100, 100_000).toString(),
            "vRatio" to String.format(Locale.US, "%.2f", esp32VoltDivRatio.coerceIn(0.5f, 25f)),
            "fEmpty" to esp32FuelMvEmpty.coerceIn(0, 3300).toString(),
            "fFull" to esp32FuelMvFull.coerceIn(0, 3300).toString(),
            "fMv0" to esp32FuelMvEmpty.coerceIn(0, 3300).toString(),
            "fMv1" to esp32FuelMv33.coerceIn(0, 3300).toString(),
            "fMv2" to esp32FuelMv66.coerceIn(0, 3300).toString(),
            "fMv3" to esp32FuelMvFull.coerceIn(0, 3300).toString(),
            "opZero" to esp32OilPMvZero.coerceIn(0, 3300).toString(),
            "opMaxV" to esp32OilPMvMax.coerceIn(0, 3300).toString(),
            "opMaxB" to String.format(Locale.US, "%.1f", esp32OilPMaxBar.coerceIn(1f, 16f)),
            "otColdV" to esp32OilTMvCold.coerceIn(0, 3300).toString(),
            "otColdD" to esp32OilTColdDeg.coerceIn(-40, 80).toString(),
            "otHotV" to esp32OilTMvHot.coerceIn(0, 3300).toString(),
            "otHotD" to esp32OilTHotDeg.coerceIn(40, 180).toString(),
            "otMv0" to esp32OilTMvCold.coerceIn(0, 3300).toString(),
            "otMv1" to esp32OilTMvMid1.coerceIn(0, 3300).toString(),
            "otMv2" to esp32OilTMvMid2.coerceIn(0, 3300).toString(),
            "otMv3" to esp32OilTMvHot.coerceIn(0, 3300).toString(),
            "otDeg0" to esp32OilTColdDeg.coerceIn(-40, 80).toString(),
            "otDeg1" to esp32OilTMid1Deg.coerceIn(0, 120).toString(),
            "otDeg2" to esp32OilTMid2Deg.coerceIn(20, 150).toString(),
            "otDeg3" to esp32OilTHotDeg.coerceIn(40, 180).toString(),
            "fuelAvg" to esp32FuelSmoothSec.coerceIn(0, 60).toString(),
            "oilAvg" to esp32OilSmoothSec.coerceIn(0, 30).toString(),
            "invMask" to esp32InvMask.coerceIn(0, 255).toString(),
            "gearMode" to esp32GearMode.coerceIn(0, 2).toString(),
            "gInvMask" to esp32GearInvMask.coerceIn(0, 15).toString(),
            "rpmDebUs" to esp32RpmDebUs.coerceIn(200, 10_000).toString(),
            "spdDebUs" to esp32SpdDebUs.coerceIn(150, 10_000).toString(),
            "rpmMin" to esp32RpmMinCutoff.coerceIn(0, 600).toString(),
            "txMs" to esp32TxIntervalMs.coerceIn(50, 500).toString()
        )
        val cleanSsid = esp32ApSsid.trim()
        if (cleanSsid.length in 2..31) map["apSsid"] = cleanSsid
        val cleanPass = esp32ApPass.trim()
        if (cleanPass.isEmpty() || cleanPass.length in 8..31) map["apPass"] = cleanPass
        val cleanBle = esp32BleName.trim()
        if (cleanBle.length in 2..24) map["bleName"] = cleanBle
        for (i in 0 until 6) {
            map["kCh$i"] = (esp32BtnCh.getOrNull(i) ?: (if (i < 3) 1 else 2)).coerceIn(1, 2).toString()
            map["kMv$i"] = (esp32BtnMv.getOrNull(i) ?: 500).coerceIn(0, 3300).toString()
        }
        if (includeOdometer) {
            map["odoKm"] = String.format(Locale.US, "%.1f", currentOdoKm.coerceIn(0.0, 9_999_999.9))
        }
        return map
    }

    companion object {
        fun calculateSpdPulsesPerKm(spdHz: Float, referenceSpeedKmh: Float, fallbackCurPpk: Int, displayedSpeedKmh: Int): Int? {
            if (referenceSpeedKmh < 3f) return null
            if (spdHz > 0.2f) {
                return ((spdHz * 3600f) / referenceSpeedKmh).roundToInt().coerceIn(100, 100_000)
            }
            if (displayedSpeedKmh > 2) {
                return (fallbackCurPpk.toFloat() * (displayedSpeedKmh / referenceSpeedKmh)).roundToInt().coerceIn(100, 100_000)
            }
            return null
        }

        fun interpolateCurve4(mv: Float, mvs: List<Int>, vals: List<Int>, minOut: Int, maxOut: Int): Int {
            if (mvs.size < 4 || vals.size < 4) return vals.firstOrNull() ?: minOut
            val desc = mvs[3] < mvs[0]
            if ((!desc && mv <= mvs[0]) || (desc && mv >= mvs[0])) return vals[0].coerceIn(minOut, maxOut)
            if ((!desc && mv >= mvs[3]) || (desc && mv <= mvs[3])) return vals[3].coerceIn(minOut, maxOut)
            for (i in 0 until 3) {
                val x1 = mvs[i].toFloat()
                val x2 = mvs[i + 1].toFloat()
                val inSeg = if (desc) mv <= x1 && mv >= x2 else mv >= x1 && mv <= x2
                if (inSeg) {
                    if (abs(x2 - x1) < 1f) return vals[i].coerceIn(minOut, maxOut)
                    val t = (mv - x1) / (x2 - x1)
                    return (vals[i] + t * (vals[i + 1] - vals[i])).roundToInt().coerceIn(minOut, maxOut)
                }
            }
            return vals[0].coerceIn(minOut, maxOut)
        }
    }
}
