package com.example.data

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
import java.util.Locale

object BackupSerializer {

    private val entryRegex = Regex(""""([^"]+)"\s*:\s*("((?:\\"|[^"])*)"|true|false|-?\d+(?:\.\d+)?)""")

    fun exportToJson(s: DashboardSettings): String {
        fun esc(v: String): String = v
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")

        val entries = linkedMapOf<String, String>(
            "version" to "2",
            "esp32Host" to "\"${esc(s.esp32Host)}\"",
            "esp32Port" to "${s.esp32Port}",
            "autoConnectWifi" to "${s.autoConnectWifi}",
            "autoDiscoverBle" to "${s.autoDiscoverBle}",
            "autoLaunchWebOnConnect" to "${s.autoLaunchWebOnConnect}",
            "preferEsp32HostedWebUi" to "${s.preferEsp32HostedWebUi}",
            "webLaunchTarget" to "\"${s.webLaunchTarget.name}\"",
            "layoutMode" to "\"${s.layoutMode.name}\"",
            "mainClusterTheme" to "\"${s.mainClusterTheme.name}\"",
            "doubleTapAction" to "\"${s.doubleTapAction.name}\"",
            "orientationMode" to "\"${s.orientationMode.name}\"",
            "splashDurationSec" to "${s.splashDurationSec}",
            "inclinometerStyle" to "${s.inclinometerStyle}",
            "usePhoneSensors" to "${s.usePhoneSensors}",
            "selectedMapAppId" to "\"${esc(s.selectedMapAppId)}\"",
            "customMapsSerialized" to "\"${esc(s.customMapsSerialized)}\"",
            "hideSystemBars" to "${s.hideSystemBars}",
            "odometerBaseKm" to String.format(Locale.US, "%.1f", s.odometerBaseKm),
            "tripKm" to String.format(Locale.US, "%.1f", s.tripKm),
            "wheelDiameterMm" to "${s.wheelDiameterMm}",
            "referenceWheelDiameterMm" to "${s.referenceWheelDiameterMm}",
            "speedCorrectionPercent" to "${s.speedCorrectionPercent}",
            "serviceIntervalKm" to "${s.serviceIntervalKm}",
            "lastServiceOdometerKm" to String.format(Locale.US, "%.1f", s.lastServiceOdometerKm),
            "serviceEngineIntervalKm" to "${s.serviceEngineIntervalKm}",
            "serviceEngineLastKm" to String.format(Locale.US, "%.1f", s.serviceEngineLastKm),
            "serviceGearboxIntervalKm" to "${s.serviceGearboxIntervalKm}",
            "serviceGearboxLastKm" to String.format(Locale.US, "%.1f", s.serviceGearboxLastKm),
            "serviceHubsIntervalKm" to "${s.serviceHubsIntervalKm}",
            "serviceHubsLastKm" to String.format(Locale.US, "%.1f", s.serviceHubsLastKm),
            "serviceGreaseIntervalKm" to "${s.serviceGreaseIntervalKm}",
            "serviceGreaseLastKm" to String.format(Locale.US, "%.1f", s.serviceGreaseLastKm),
            "speedLimitAlertKmh" to "${s.speedLimitAlertKmh}",
            "rpmRedline" to "${s.rpmRedline}",
            "fuelTankLiters" to "${s.fuelTankLiters}",
            "fuelConsumptionLPer100Km" to String.format(Locale.US, "%.1f", s.fuelConsumptionLPer100Km),
            "tempWarningC" to "${s.tempWarningC}",
            "oilPressureMinBar" to String.format(Locale.US, "%.2f", s.oilPressureMinBar),
            "fuelWarningPercent" to "${s.fuelWarningPercent}",
            "voltageMinV" to String.format(Locale.US, "%.1f", s.voltageMinV),
            "voltageMaxV" to String.format(Locale.US, "%.1f", s.voltageMaxV),
            "brightnessMode" to "\"${s.brightnessMode.name}\"",
            "nightDimmerLevel" to "\"${s.nightDimmerLevel.name}\"",
            "minNightBrightnessPct" to "${s.minNightBrightnessPct}",
            "maxDayBrightnessPct" to "${s.maxDayBrightnessPct}",
            "darkLuxThreshold" to "${s.darkLuxThreshold}",
            "performanceProfile" to "\"${s.performanceProfile.name}\"",
            "ignitionPowerMode" to "\"${s.ignitionPowerMode.name}\"",
            "tripAutoPopupMode" to "\"${s.tripAutoPopupMode.name}\"",
            "logIntervalMode" to "\"${s.logIntervalMode.name}\"",
            "btn1Action" to "\"${s.btn1Action.name}\"",
            "btn2Action" to "\"${s.btn2Action.name}\"",
            "btn3Action" to "\"${s.btn3Action.name}\"",
            "btn4Action" to "\"${s.btn4Action.name}\"",
            "btn5Action" to "\"${s.btn5Action.name}\"",
            "btn6Action" to "\"${s.btn6Action.name}\"",
            "esp32BtnCh" to "\"${s.esp32BtnCh.joinToString(",")}\"",
            "esp32BtnMv" to "\"${s.esp32BtnMv.joinToString(",")}\"",
            "esp32InvMask" to "${s.esp32InvMask}",
            "esp32RpmPulsesPerRev" to String.format(Locale.US, "%.2f", s.esp32RpmPulsesPerRev),
            "esp32SpdPulsesPerRev" to String.format(Locale.US, "%.2f", s.esp32SpdPulsesPerRev),
            "esp32SpdPulsesPerKm" to "${s.esp32SpdPulsesPerKm}",
            "esp32VoltDivRatio" to String.format(Locale.US, "%.2f", s.esp32VoltDivRatio),
            "esp32FuelMvEmpty" to "${s.esp32FuelMvEmpty}",
            "esp32FuelMv33" to "${s.esp32FuelMv33}",
            "esp32FuelMv66" to "${s.esp32FuelMv66}",
            "esp32FuelMvFull" to "${s.esp32FuelMvFull}",
            "esp32OilPMvZero" to "${s.esp32OilPMvZero}",
            "esp32OilPMvMax" to "${s.esp32OilPMvMax}",
            "esp32OilPMaxBar" to String.format(Locale.US, "%.1f", s.esp32OilPMaxBar),
            "esp32OilTMvCold" to "${s.esp32OilTMvCold}",
            "esp32OilTColdDeg" to "${s.esp32OilTColdDeg}",
            "esp32OilTMvMid1" to "${s.esp32OilTMvMid1}",
            "esp32OilTMid1Deg" to "${s.esp32OilTMid1Deg}",
            "esp32OilTMvMid2" to "${s.esp32OilTMvMid2}",
            "esp32OilTMid2Deg" to "${s.esp32OilTMid2Deg}",
            "esp32OilTMvHot" to "${s.esp32OilTMvHot}",
            "esp32OilTHotDeg" to "${s.esp32OilTHotDeg}",
            "esp32FuelSmoothSec" to "${s.esp32FuelSmoothSec}",
            "esp32OilSmoothSec" to "${s.esp32OilSmoothSec}",
            "rpmCorrectionPercent" to "${s.rpmCorrectionPercent}",
            "oilPressureOffsetBar" to String.format(Locale.US, "%.2f", s.oilPressureOffsetBar),
            "oilTempOffsetC" to "${s.oilTempOffsetC}",
            "voltageOffsetV" to String.format(Locale.US, "%.2f", s.voltageOffsetV),
            "fuelOffsetPercent" to "${s.fuelOffsetPercent}",
            "esp32GearMode" to "${s.esp32GearMode}",
            "esp32GearInvMask" to "${s.esp32GearInvMask}",
            "esp32RpmDebUs" to "${s.esp32RpmDebUs}",
            "esp32SpdDebUs" to "${s.esp32SpdDebUs}",
            "esp32RpmMinCutoff" to "${s.esp32RpmMinCutoff}",
            "esp32TxIntervalMs" to "${s.esp32TxIntervalMs}",
            "esp32ApSsid" to "\"${esc(s.esp32ApSsid)}\"",
            "esp32ApPass" to "\"${esc(s.esp32ApPass)}\"",
            "esp32BleName" to "\"${esc(s.esp32BleName)}\"",
            "esp32Pins" to "\"${s.esp32Pins.serialize()}\""
        )
        return entries.entries.joinToString(
            prefix = "{\n",
            postfix = "\n}",
            separator = ",\n"
        ) { (k, v) -> "  \"$k\": $v" }
    }

    fun importFromJson(json: String, current: DashboardSettings = DashboardSettings()): DashboardSettings? {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{")) return null
        val map = mutableMapOf<String, String>()
        entryRegex.findAll(trimmed).forEach { m ->
            val k = m.groupValues[1]
            val raw = m.groupValues[2]
            val unesc = if (raw.startsWith("\"")) {
                m.groupValues[3]
                    .replace("\\n", "\n")
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
            } else raw
            map[k] = unesc
        }
        if (!map.containsKey("odometerBaseKm") && !map.containsKey("esp32Host") && !map.containsKey("mainClusterTheme")) {
            return null
        }

        fun str(k: String, fb: String): String = map[k] ?: fb
        fun bool(k: String, fb: Boolean): Boolean = map[k]?.let { it == "true" || it == "1" } ?: fb
        fun int(k: String, fb: Int): Int = map[k]?.toDoubleOrNull()?.toInt() ?: fb
        fun dbl(k: String, fb: Double): Double = map[k]?.toDoubleOrNull() ?: fb
        fun flt(k: String, fb: Float): Float = map[k]?.toFloatOrNull() ?: fb
        fun <T : Enum<T>> enumVal(k: String, parser: (String) -> T, fb: T): T =
            map[k]?.let { runCatching { parser(it) }.getOrNull() } ?: fb

        val chList = map["esp32BtnCh"]?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.takeIf { it.size == 6 }
            ?: current.esp32BtnCh
        val mvList = map["esp32BtnMv"]?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.takeIf { it.size == 6 }
            ?: current.esp32BtnMv

        return current.copy(
            esp32Host = str("esp32Host", current.esp32Host),
            esp32Port = int("esp32Port", current.esp32Port).coerceIn(1, 65535),
            autoConnectWifi = bool("autoConnectWifi", current.autoConnectWifi),
            autoDiscoverBle = bool("autoDiscoverBle", current.autoDiscoverBle),
            autoLaunchWebOnConnect = bool("autoLaunchWebOnConnect", current.autoLaunchWebOnConnect),
            preferEsp32HostedWebUi = bool("preferEsp32HostedWebUi", current.preferEsp32HostedWebUi),
            webLaunchTarget = enumVal("webLaunchTarget", WebLaunchTarget::valueOf, current.webLaunchTarget),
            layoutMode = enumVal("layoutMode", DashboardLayoutMode::valueOf, current.layoutMode),
            mainClusterTheme = enumVal("mainClusterTheme", MainClusterTheme::valueOf, current.mainClusterTheme),
            doubleTapAction = enumVal("doubleTapAction", DoubleTapAction::valueOf, current.doubleTapAction),
            orientationMode = enumVal("orientationMode", AppOrientationMode::valueOf, current.orientationMode),
            splashDurationSec = int("splashDurationSec", current.splashDurationSec).coerceIn(0, 15),
            inclinometerStyle = int("inclinometerStyle", current.inclinometerStyle).coerceIn(1, 10),
            usePhoneSensors = bool("usePhoneSensors", current.usePhoneSensors),
            selectedMapAppId = str("selectedMapAppId", current.selectedMapAppId),
            customMapsSerialized = str("customMapsSerialized", current.customMapsSerialized),
            hideSystemBars = bool("hideSystemBars", current.hideSystemBars),
            odometerBaseKm = dbl("odometerBaseKm", current.odometerBaseKm).coerceIn(0.0, 9_999_999.9),
            tripKm = dbl("tripKm", current.tripKm).coerceIn(0.0, 999_999.9),
            wheelDiameterMm = int("wheelDiameterMm", current.wheelDiameterMm).coerceIn(350, 1200),
            referenceWheelDiameterMm = int("referenceWheelDiameterMm", current.referenceWheelDiameterMm).coerceIn(350, 1200),
            speedCorrectionPercent = int("speedCorrectionPercent", current.speedCorrectionPercent).coerceIn(-30, 30),
            serviceIntervalKm = int("serviceIntervalKm", current.serviceIntervalKm).coerceIn(500, 100_000),
            lastServiceOdometerKm = dbl("lastServiceOdometerKm", current.lastServiceOdometerKm).coerceIn(0.0, 9_999_999.9),
            serviceEngineIntervalKm = int("serviceEngineIntervalKm", current.serviceEngineIntervalKm).coerceIn(500, 100_000),
            serviceEngineLastKm = dbl("serviceEngineLastKm", current.serviceEngineLastKm).coerceIn(0.0, 9_999_999.9),
            serviceGearboxIntervalKm = int("serviceGearboxIntervalKm", current.serviceGearboxIntervalKm).coerceIn(500, 100_000),
            serviceGearboxLastKm = dbl("serviceGearboxLastKm", current.serviceGearboxLastKm).coerceIn(0.0, 9_999_999.9),
            serviceHubsIntervalKm = int("serviceHubsIntervalKm", current.serviceHubsIntervalKm).coerceIn(500, 100_000),
            serviceHubsLastKm = dbl("serviceHubsLastKm", current.serviceHubsLastKm).coerceIn(0.0, 9_999_999.9),
            serviceGreaseIntervalKm = int("serviceGreaseIntervalKm", current.serviceGreaseIntervalKm).coerceIn(500, 100_000),
            serviceGreaseLastKm = dbl("serviceGreaseLastKm", current.serviceGreaseLastKm).coerceIn(0.0, 9_999_999.9),
            speedLimitAlertKmh = int("speedLimitAlertKmh", current.speedLimitAlertKmh).coerceIn(0, 220),
            rpmRedline = int("rpmRedline", current.rpmRedline).coerceIn(2000, 9000),
            fuelTankLiters = int("fuelTankLiters", current.fuelTankLiters).coerceIn(5, 300),
            fuelConsumptionLPer100Km = flt("fuelConsumptionLPer100Km", current.fuelConsumptionLPer100Km).coerceIn(3f, 45f),
            tempWarningC = int("tempWarningC", current.tempWarningC).coerceIn(60, 160),
            oilPressureMinBar = flt("oilPressureMinBar", current.oilPressureMinBar).coerceIn(0.1f, 5.0f),
            fuelWarningPercent = int("fuelWarningPercent", current.fuelWarningPercent).coerceIn(0, 50),
            voltageMinV = flt("voltageMinV", current.voltageMinV).coerceIn(7.0f, 14.0f),
            voltageMaxV = flt("voltageMaxV", current.voltageMaxV).coerceIn(13.0f, 18.5f),
            brightnessMode = enumVal("brightnessMode", BrightnessMode::valueOf, current.brightnessMode),
            nightDimmerLevel = enumVal("nightDimmerLevel", NightDimmerLevel::valueOf, current.nightDimmerLevel),
            minNightBrightnessPct = int("minNightBrightnessPct", current.minNightBrightnessPct).coerceIn(5, 60),
            maxDayBrightnessPct = int("maxDayBrightnessPct", current.maxDayBrightnessPct).coerceIn(40, 100),
            darkLuxThreshold = int("darkLuxThreshold", current.darkLuxThreshold).coerceIn(5, 500),
            performanceProfile = enumVal("performanceProfile", PerformanceProfile::valueOf, current.performanceProfile),
            ignitionPowerMode = enumVal("ignitionPowerMode", IgnitionPowerMode::valueOf, current.ignitionPowerMode),
            tripAutoPopupMode = enumVal("tripAutoPopupMode", TripAutoPopupMode::valueOf, current.tripAutoPopupMode),
            logIntervalMode = enumVal("logIntervalMode", LogIntervalMode::valueOf, current.logIntervalMode),
            btn1Action = enumVal("btn1Action", SteeringAction::valueOf, current.btn1Action),
            btn2Action = enumVal("btn2Action", SteeringAction::valueOf, current.btn2Action),
            btn3Action = enumVal("btn3Action", SteeringAction::valueOf, current.btn3Action),
            btn4Action = enumVal("btn4Action", SteeringAction::valueOf, current.btn4Action),
            btn5Action = enumVal("btn5Action", SteeringAction::valueOf, current.btn5Action),
            btn6Action = enumVal("btn6Action", SteeringAction::valueOf, current.btn6Action),
            esp32BtnCh = chList,
            esp32BtnMv = mvList,
            esp32InvMask = int("esp32InvMask", current.esp32InvMask).coerceIn(0, 255),
            esp32RpmPulsesPerRev = flt("esp32RpmPulsesPerRev", current.esp32RpmPulsesPerRev).coerceIn(0.5f, 24f),
            esp32SpdPulsesPerRev = flt("esp32SpdPulsesPerRev", current.esp32SpdPulsesPerRev).coerceIn(1f, 64f),
            esp32SpdPulsesPerKm = int("esp32SpdPulsesPerKm", current.esp32SpdPulsesPerKm).coerceIn(100, 100_000),
            esp32VoltDivRatio = flt("esp32VoltDivRatio", current.esp32VoltDivRatio).coerceIn(0.5f, 25f),
            esp32FuelMvEmpty = int("esp32FuelMvEmpty", current.esp32FuelMvEmpty).coerceIn(0, 3300),
            esp32FuelMv33 = int("esp32FuelMv33", current.esp32FuelMv33).coerceIn(0, 3300),
            esp32FuelMv66 = int("esp32FuelMv66", current.esp32FuelMv66).coerceIn(0, 3300),
            esp32FuelMvFull = int("esp32FuelMvFull", current.esp32FuelMvFull).coerceIn(0, 3300),
            esp32OilPMvZero = int("esp32OilPMvZero", current.esp32OilPMvZero).coerceIn(0, 3300),
            esp32OilPMvMax = int("esp32OilPMvMax", current.esp32OilPMvMax).coerceIn(0, 3300),
            esp32OilPMaxBar = flt("esp32OilPMaxBar", current.esp32OilPMaxBar).coerceIn(1f, 16f),
            esp32OilTMvCold = int("esp32OilTMvCold", current.esp32OilTMvCold).coerceIn(0, 3300),
            esp32OilTColdDeg = int("esp32OilTColdDeg", current.esp32OilTColdDeg).coerceIn(-40, 80),
            esp32OilTMvMid1 = int("esp32OilTMvMid1", current.esp32OilTMvMid1).coerceIn(0, 3300),
            esp32OilTMid1Deg = int("esp32OilTMid1Deg", current.esp32OilTMid1Deg).coerceIn(0, 120),
            esp32OilTMvMid2 = int("esp32OilTMvMid2", current.esp32OilTMvMid2).coerceIn(0, 3300),
            esp32OilTMid2Deg = int("esp32OilTMid2Deg", current.esp32OilTMid2Deg).coerceIn(20, 150),
            esp32OilTMvHot = int("esp32OilTMvHot", current.esp32OilTMvHot).coerceIn(0, 3300),
            esp32OilTHotDeg = int("esp32OilTHotDeg", current.esp32OilTHotDeg).coerceIn(40, 180),
            esp32FuelSmoothSec = int("esp32FuelSmoothSec", current.esp32FuelSmoothSec).coerceIn(0, 60),
            esp32OilSmoothSec = int("esp32OilSmoothSec", current.esp32OilSmoothSec).coerceIn(0, 30),
            rpmCorrectionPercent = int("rpmCorrectionPercent", current.rpmCorrectionPercent).coerceIn(-50, 50),
            oilPressureOffsetBar = flt("oilPressureOffsetBar", current.oilPressureOffsetBar).coerceIn(-3f, 3f),
            oilTempOffsetC = int("oilTempOffsetC", current.oilTempOffsetC).coerceIn(-40, 40),
            voltageOffsetV = flt("voltageOffsetV", current.voltageOffsetV).coerceIn(-3f, 3f),
            fuelOffsetPercent = int("fuelOffsetPercent", current.fuelOffsetPercent).coerceIn(-40, 40),
            esp32GearMode = int("esp32GearMode", current.esp32GearMode).coerceIn(0, 2),
            esp32GearInvMask = int("esp32GearInvMask", current.esp32GearInvMask).coerceIn(0, 15),
            esp32RpmDebUs = int("esp32RpmDebUs", current.esp32RpmDebUs).coerceIn(200, 10_000),
            esp32SpdDebUs = int("esp32SpdDebUs", current.esp32SpdDebUs).coerceIn(150, 10_000),
            esp32RpmMinCutoff = int("esp32RpmMinCutoff", current.esp32RpmMinCutoff).coerceIn(0, 600),
            esp32TxIntervalMs = int("esp32TxIntervalMs", current.esp32TxIntervalMs).coerceIn(50, 500),
            esp32ApSsid = str("esp32ApSsid", current.esp32ApSsid),
            esp32ApPass = str("esp32ApPass", current.esp32ApPass),
            esp32BleName = str("esp32BleName", current.esp32BleName),
            esp32Pins = map["esp32Pins"]?.let { com.example.model.Esp32PinConfig.deserialize(it) } ?: current.esp32Pins
        )
    }
}
