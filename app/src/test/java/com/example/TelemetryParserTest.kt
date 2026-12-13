package com.example

import com.example.data.BackupSerializer
import com.example.model.BrightnessMode
import com.example.model.DashboardSettings
import com.example.model.NightDimmerLevel
import com.example.model.TelemetryParser
import com.example.model.TelemetrySource
import com.example.model.TripSummaryStats
import com.example.model.VehicleTelemetry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryParserTest {

    @Test
    fun parsesEsp32JsonTelemetryCorrectly() {
        val json = """
            {"spd":46,"rpm":3100,"gear":"3","odo":12345.6,"volt":14.1,"fuel":58,"oilP":3.4,"oilT":88,"rear":1,"lock":0,"low":1,"brake":0,"turnL":1,"turnR":0,"haz":0,"pitch":7,"roll":-4,"hdg":215}
        """.trimIndent()
        val parsed = TelemetryParser.parse(json, VehicleTelemetry(), TelemetrySource.ESP32_WIFI, "192.168.4.1")
        assertNotNull(parsed)
        parsed!!
        assertEquals(46, parsed.speedKmh)
        assertEquals(3100, parsed.rpm)
        assertEquals("3", parsed.gear)
        assertEquals(14.1f, parsed.voltage, 0.05f)
        assertEquals(58, parsed.fuelPercent)
        assertEquals(3.4f, parsed.oilPressureBar, 0.05f)
        assertEquals(88, parsed.oilTempC)
        assertTrue(parsed.rearAxleEngaged)
        assertFalse(parsed.diffLockEngaged)
        assertTrue(parsed.lowGearEngaged)
        assertFalse(parsed.brakesEngaged)
        assertTrue(parsed.leftTurnSignal)
        assertFalse(parsed.rightTurnSignal)
        assertEquals("ЮЗ", parsed.compassDirectionRu())
    }

    @Test
    fun parsesKeyValueTelemetryLine() {
        val line = "spd=62,rpm=4200,volt=13.8,fuel=42,oilP=2.9,oilT=95,lock=1,brake=1,turnR=1"
        val parsed = TelemetryParser.parse(line, VehicleTelemetry(), TelemetrySource.ESP32_BLE)
        assertNotNull(parsed)
        parsed!!
        assertEquals(62, parsed.speedKmh)
        assertEquals(4200, parsed.rpm)
        assertTrue(parsed.diffLockEngaged)
        assertTrue(parsed.brakesEngaged)
        assertTrue(parsed.rightTurnSignal)
        assertEquals(TelemetrySource.ESP32_BLE, parsed.dataSource)
    }

    @Test
    fun parsesSteeringButtonEvents() {
        val json = """{"spd":35,"rpm":2200,"btn":4,"btnSeq":17}"""
        val parsed = TelemetryParser.parse(json, VehicleTelemetry(), TelemetrySource.ESP32_WIFI)
        assertNotNull(parsed)
        parsed!!
        assertEquals(4, parsed.lastButtonId)
        assertEquals(17L, parsed.buttonEventSeq)
        assertTrue(parsed.toJsonString().contains("\"btn\":4,\"btnSeq\":17"))
        assertTrue(parsed.toJsonString(1).contains("\"theme\":1"))
        assertTrue(parsed.toJsonString(2).contains("\"theme\":2"))
    }

    @Test
    fun calculatesWheelDiameterSpeedMultiplierAndServiceInterval() {
        val stock = DashboardSettings(wheelDiameterMm = 595, referenceWheelDiameterMm = 595, speedCorrectionPercent = 0)
        assertEquals(1.0f, stock.effectiveSpeedMultiplier(), 0.001f)

        val bigWheels = DashboardSettings(wheelDiameterMm = 686, referenceWheelDiameterMm = 595, speedCorrectionPercent = 0)
        assertEquals(686f / 595f, bigWheels.effectiveSpeedMultiplier(), 0.001f)
        assertTrue(bigWheels.effectiveSpeedMultiplier() > 1.15f)

        val withTrim = DashboardSettings(wheelDiameterMm = 595, referenceWheelDiameterMm = 595, speedCorrectionPercent = -10)
        assertEquals(0.90f, withTrim.effectiveSpeedMultiplier(), 0.001f)

        val serviceSettings = DashboardSettings(
            odometerBaseKm = 14800.0,
            lastServiceOdometerKm = 10000.0,
            serviceIntervalKm = 5000
        )
        assertEquals(15000.0, serviceSettings.nextServiceOdometerKm(), 0.01)
        assertEquals(200.0, serviceSettings.kmUntilService(), 0.01)
        assertTrue(serviceSettings.kmUntilService(15300.0) < 0.0)
    }

    @Test
    fun parsesEsp32RawSnapshotAndConfigAndAppliesSensorTrims() {
        val rawJson = """
            {"vMv":2450,"fMv":1520,"opMv":1400,"otMv":1100,"k1Mv":3290,"k2Mv":3300,"rpmHz":100.0,"spdHz":50.0,"spd":60,"rpm":3000,"volt":13.97,"fuel":50,"oilP":3.0,"oilT":85,"digRear":1,"digLock":0,"digLow":1,"digBrake":0,"digTurnL":1,"digTurnR":0,"digHaz":0,"digRev":1,"digRaw":133,"invMask":255}
        """.trimIndent()
        val raw = TelemetryParser.parseRawSnapshot(rawJson)
        assertNotNull(raw)
        raw!!
        assertEquals(2450, raw.vMv)
        assertEquals(1520, raw.fMv)
        assertEquals(1400, raw.opMv)
        assertEquals(1100, raw.otMv)
        assertEquals(100.0f, raw.rpmHz, 0.1f)
        assertEquals(50.0f, raw.spdHz, 0.1f)
        assertTrue(raw.digRear)
        assertTrue(raw.digLow)
        assertTrue(raw.digRev)
        assertEquals(133, raw.digRawMask)
        assertEquals(255, raw.invMask)

        val cfgJson = """{"rpmPpr":2.00,"spdPpr":6.00,"spdPpk":6150,"vRatio":5.75,"opMaxB":6.0}"""
        val cfg = TelemetryParser.parseConfigMap(cfgJson)
        assertEquals("2.00", cfg["rpmppr"])
        assertEquals("6150", cfg["spdppk"])
        assertEquals("5.75", cfg["vratio"])

        val trimmedSettings = DashboardSettings(
            wheelDiameterMm = 640,
            referenceWheelDiameterMm = 595,
            speedCorrectionPercent = 0,
            rpmCorrectionPercent = 10,
            oilPressureOffsetBar = -0.3f,
            oilTempOffsetC = 5,
            voltageOffsetV = 0.2f,
            fuelOffsetPercent = -5,
            esp32RpmPulsesPerRev = 2.0f,
            esp32SpdPulsesPerKm = 6150
        )
        val input = VehicleTelemetry(
            speedKmh = 60,
            rpm = 3000,
            oilPressureBar = 3.0f,
            oilTempC = 85,
            voltage = 13.8f,
            fuelPercent = 50
        )
        val out = trimmedSettings.applyTelemetryCalibration(input)
        assertEquals(65, out.speedKmh)
        assertEquals(3300, out.rpm)
        assertEquals(2.7f, out.oilPressureBar, 0.05f)
        assertEquals(90, out.oilTempC)
        assertEquals(14.0f, out.voltage, 0.05f)
        assertEquals(45, out.fuelPercent)

        val exportMap = trimmedSettings.toEsp32CalibrationMap(includeOdometer = true, currentOdoKm = 12450.5)
        assertEquals("2.00", exportMap["rpmPpr"])
        assertEquals("6150", exportMap["spdPpk"])
        assertEquals("12450.5", exportMap["odoKm"])
    }

    @Test
    fun interpolatesFourPointCurvesForFuelAndOilTemp() {
        val fuelPct = DashboardSettings.interpolateCurve4(
            mv = 1515f,
            mvs = listOf(2600, 1880, 1150, 450),
            vals = listOf(0, 33, 66, 100),
            minOut = 0,
            maxOut = 100
        )
        assertEquals(50, fuelPct)

        val coldOil = DashboardSettings.interpolateCurve4(
            mv = 2900f,
            mvs = listOf(2700, 1850, 1080, 580),
            vals = listOf(20, 50, 85, 110),
            minOut = -20,
            maxOut = 160
        )
        assertEquals(20, coldOil)

        val warmOil = DashboardSettings.interpolateCurve4(
            mv = 830f,
            mvs = listOf(2700, 1850, 1080, 580),
            vals = listOf(20, 50, 85, 110),
            minOut = -20,
            maxOut = 160
        )
        assertEquals(98, warmOil)
    }

    @Test
    fun calculatesSpeedCalibrationFromGpsOrCompanionCar() {
        // With live sensor frequency: 50 Hz at 60 km/h => 3000 pulses/km
        val byHz = DashboardSettings.calculateSpdPulsesPerKm(
            spdHz = 50f,
            referenceSpeedKmh = 60f,
            fallbackCurPpk = 6000,
            displayedSpeedKmh = 70
        )
        assertEquals(3000, byHz)

        // Companion-car ratio when ESP32 /api/raw Hz is offline (spdHz = 0):
        // Displayed 50, companion car drives 60 => current 6000 * (50/60) = 5000 imp/km
        val byCompanion = DashboardSettings.calculateSpdPulsesPerKm(
            spdHz = 0f,
            referenceSpeedKmh = 60f,
            fallbackCurPpk = 6000,
            displayedSpeedKmh = 50
        )
        assertEquals(5000, byCompanion)
    }

    @Test
    fun recordsTripSummaryPeaksIncludingGSensorPitchAndRoll() {
        var stats = TripSummaryStats()
        stats = stats.recordedWith(
            VehicleTelemetry(
                speedKmh = 64,
                oilPressureBar = 2.4f,
                oilTempC = 92,
                voltage = 13.8f,
                pitchDeg = -14.5f,
                rollDeg = 18.0f,
                lateralG = -0.30f,
                longitudinalG = 0.40f,
                dataSource = TelemetrySource.ESP32_WIFI
            ),
            deltaDistKm = 1.25,
            dtSec = 60L
        )
        stats = stats.recordedWith(
            VehicleTelemetry(
                speedKmh = 52,
                oilPressureBar = 1.7f,
                oilTempC = 101,
                voltage = 14.2f,
                pitchDeg = 9.0f,
                rollDeg = -11.0f,
                lateralG = 0.15f,
                longitudinalG = -0.10f,
                dataSource = TelemetrySource.ESP32_WIFI
            ),
            deltaDistKm = 0.75,
            dtSec = 60L
        )
        assertEquals(64, stats.maxSpeedKmh)
        assertEquals(2.00, stats.distanceKm, 0.01)
        assertEquals(14.5f, stats.maxPitchDeg, 0.05f)
        assertEquals(18.0f, stats.maxRollDeg, 0.05f)
        assertEquals(0.30f, stats.maxLateralG, 0.01f)
        assertEquals(0.40f, stats.maxLongitudinalG, 0.01f)
        assertEquals(0.50f, stats.maxTotalG, 0.02f)
        assertEquals(1.7f, stats.minOilPressureBar ?: 0f, 0.05f)
        assertEquals(101, stats.maxOilTempC)
    }

    @Test
    fun computesLightSensorBrightnessAndNightDimmer() {
        val settings = DashboardSettings(
            brightnessMode = BrightnessMode.LIGHT_SENSOR,
            nightDimmerLevel = NightDimmerLevel.NIGHT_RED,
            minNightBrightnessPct = 15,
            maxDayBrightnessPct = 95,
            darkLuxThreshold = 50
        )
        val darkOut = settings.computeBrightnessOutput(lux = 5f, hasLightSensor = true, hourOfDay = 13)
        assertTrue(darkOut.isNightActive)
        assertTrue(darkOut.redTint)
        assertTrue(darkOut.dimmerAlpha > 0.2f)
        assertTrue(darkOut.percentDisplay in 15..35)

        val brightOut = settings.computeBrightnessOutput(lux = 2000f, hasLightSensor = true, hourOfDay = 23)
        assertFalse(brightOut.isNightActive)
        assertFalse(brightOut.redTint)
        assertEquals(0f, brightOut.dimmerAlpha, 0.001f)
        assertTrue(brightOut.percentDisplay >= 85)
    }

    @Test
    fun roundTripsJsonBackupWithAllSettingsAndCalibration() {
        val orig = DashboardSettings(
            odometerBaseKm = 54321.7,
            serviceEngineIntervalKm = 4000,
            serviceEngineLastKm = 51000.0,
            serviceGreaseIntervalKm = 2500,
            esp32FuelMv33 = 1950,
            esp32OilTMid1Deg = 55,
            esp32InvMask = 173,
            brightnessMode = BrightnessMode.LIGHT_SENSOR,
            nightDimmerLevel = NightDimmerLevel.NIGHT_RED,
            darkLuxThreshold = 65
        )
        val json = BackupSerializer.exportToJson(orig)
        val restored = BackupSerializer.importFromJson(json, DashboardSettings())
        assertNotNull(restored)
        restored!!
        assertEquals(54321.7, restored.odometerBaseKm, 0.01)
        assertEquals(4000, restored.serviceEngineIntervalKm)
        assertEquals(51000.0, restored.serviceEngineLastKm, 0.01)
        assertEquals(2500, restored.serviceGreaseIntervalKm)
        assertEquals(1950, restored.esp32FuelMv33)
        assertEquals(55, restored.esp32OilTMid1Deg)
        assertEquals(173, restored.esp32InvMask)
        assertEquals(NightDimmerLevel.NIGHT_RED, restored.nightDimmerLevel)
        assertEquals(65, restored.darkLuxThreshold)
    }
}

