package com.example

import com.example.model.TelemetryParser
import com.example.model.TelemetrySource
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
}
