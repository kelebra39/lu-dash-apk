package com.example.model

object TelemetryParser {

    private val jsonEntryRegex = Regex(""""([^"]+)"\s*:\s*("([^"]*)"|true|false|-?\d+(?:\.\d+)?)""")

    /**
     * Parses incoming ESP32 telemetry payload in JSON or key=value format.
     * Example JSON:
     * {"spd":46,"rpm":3100,"gear":"3","odo":12345.6,"volt":14.1,"fuel":58,"oilP":3.4,"oilT":88,"rear":1,"lock":0,"low":1,"brake":0,"turnL":1,"turnR":0,"haz":0,"pitch":7,"roll":-4,"hdg":215,"latG":0.18,"lonG":0.12}
     */
    fun parse(
        raw: String,
        current: VehicleTelemetry,
        source: TelemetrySource,
        ipAddress: String = current.esp32IpAddress
    ): VehicleTelemetry? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val map = if (trimmed.startsWith("{")) {
            parseJsonToMap(trimmed)
        } else {
            parseKeyValueToMap(trimmed)
        }
        if (map.isEmpty()) return null

        fun intVal(vararg keys: String, fallback: Int): Int {
            for (k in keys) {
                val v = map[k.lowercase()] ?: continue
                v.toDoubleOrNull()?.let { return it.toInt() }
            }
            return fallback
        }

        fun doubleVal(vararg keys: String, fallback: Double): Double {
            for (k in keys) {
                val v = map[k.lowercase()] ?: continue
                v.toDoubleOrNull()?.let { return it }
            }
            return fallback
        }

        fun strVal(vararg keys: String, fallback: String): String {
            for (k in keys) {
                val v = map[k.lowercase()] ?: continue
                if (v.isNotEmpty()) return v
            }
            return fallback
        }

        fun boolVal(vararg keys: String, fallback: Boolean): Boolean {
            for (k in keys) {
                val v = map[k.lowercase()] ?: continue
                return v == "1" || v.equals("true", true) || v.equals("on", true)
            }
            return fallback
        }

        return current.copy(
            speedKmh = intVal("spd", "speed", "speedkmh", fallback = current.speedKmh).coerceIn(0, 220),
            rpm = intVal("rpm", "tacho", fallback = current.rpm).coerceIn(0, 8000),
            gear = strVal("gear", "g", fallback = current.gear),
            odometerKm = doubleVal("odo", "odometer", fallback = current.odometerKm),
            voltage = doubleVal("volt", "voltage", "vbat", "v", fallback = current.voltage.toDouble()).toFloat().coerceIn(0f, 20f),
            fuelPercent = intVal("fuel", "fuelpct", "tank", fallback = current.fuelPercent).coerceIn(0, 100),
            oilPressureBar = doubleVal("oilp", "oilpressure", "oil_p", fallback = current.oilPressureBar.toDouble()).toFloat().coerceIn(0f, 10f),
            oilTempC = intVal("oilt", "oiltemp", "oil_t", fallback = current.oilTempC).coerceIn(-20, 160),
            rearAxleEngaged = boolVal("rear", "rearaxle", "4wd", fallback = current.rearAxleEngaged),
            diffLockEngaged = boolVal("lock", "difflock", "blok", fallback = current.diffLockEngaged),
            lowGearEngaged = boolVal("low", "lowgear", "razdatka", fallback = current.lowGearEngaged),
            brakesEngaged = boolVal("brake", "brakes", "tormoz", fallback = current.brakesEngaged),
            leftTurnSignal = boolVal("turnl", "left", "leftturn", fallback = current.leftTurnSignal),
            rightTurnSignal = boolVal("turnr", "right", "rightturn", fallback = current.rightTurnSignal),
            hazardLights = boolVal("haz", "hazard", fallback = current.hazardLights),
            pitchDeg = doubleVal("pitch", "tangazh", fallback = current.pitchDeg.toDouble()).toFloat().coerceIn(-45f, 45f),
            rollDeg = doubleVal("roll", "kren", fallback = current.rollDeg.toDouble()).toFloat().coerceIn(-45f, 45f),
            headingDeg = doubleVal("hdg", "heading", "compass", fallback = current.headingDeg.toDouble()).toFloat(),
            lateralG = doubleVal("latg", "gx", fallback = current.lateralG.toDouble()).toFloat().coerceIn(-2f, 2f),
            longitudinalG = doubleVal("long", "gy", fallback = current.longitudinalG.toDouble()).toFloat().coerceIn(-2f, 2f),
            dataSource = source,
            lastPacketMs = System.currentTimeMillis(),
            esp32IpAddress = ipAddress
        )
    }

    private fun parseJsonToMap(jsonStr: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        jsonEntryRegex.findAll(jsonStr).forEach { match ->
            val key = match.groupValues[1].trim().lowercase()
            val strInner = match.groupValues[3]
            val rawVal = match.groupValues[2]
            val valClean = if (rawVal.startsWith("\"")) strInner else rawVal
            map[key] = valClean
        }
        return map
    }

    private fun parseKeyValueToMap(line: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        line.split(",", ";", "&", " ").forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = pair.substring(0, idx).trim().lowercase()
                val v = pair.substring(idx + 1).trim()
                map[k] = v
            }
        }
        return map
    }
}
