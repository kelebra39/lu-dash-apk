package com.example.model

object TelemetryParser {

    private val jsonEntryRegex = Regex(""""([^"]+)"\s*:\s*("([^"]*)"|true|false|-?\d+(?:\.\d+)?)""")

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

        fun longVal(vararg keys: String, fallback: Long): Long {
            for (k in keys) {
                val v = map[k.lowercase()] ?: continue
                v.toDoubleOrNull()?.let { return it.toLong() }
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
            lastButtonId = intVal("btn", "button", "key", fallback = current.lastButtonId).coerceIn(0, 6),
            buttonEventSeq = longVal("btnseq", "bseq", "seq", fallback = current.buttonEventSeq).coerceAtLeast(0L),
            dataSource = source,
            lastPacketMs = System.currentTimeMillis(),
            esp32IpAddress = ipAddress
        )
    }

    fun parseRawSnapshot(rawJson: String): Esp32RawTelemetry? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null
        val map = if (trimmed.startsWith("{")) parseJsonToMap(trimmed) else parseKeyValueToMap(trimmed)
        if (map.isEmpty()) return null
        return Esp32RawTelemetry(
            vMv = map["vmv"]?.toDoubleOrNull()?.toInt() ?: 0,
            fMv = map["fmv"]?.toDoubleOrNull()?.toInt() ?: 0,
            opMv = map["opmv"]?.toDoubleOrNull()?.toInt() ?: 0,
            otMv = map["otmv"]?.toDoubleOrNull()?.toInt() ?: 0,
            k1Mv = map["k1mv"]?.toDoubleOrNull()?.toInt() ?: 3300,
            k2Mv = map["k2mv"]?.toDoubleOrNull()?.toInt() ?: 3300,
            rpmHz = map["rpmhz"]?.toFloatOrNull() ?: 0f,
            spdHz = map["spdhz"]?.toFloatOrNull() ?: 0f,
            spd = map["spd"]?.toDoubleOrNull()?.toInt() ?: 0,
            rpm = map["rpm"]?.toDoubleOrNull()?.toInt() ?: 0,
            volt = map["volt"]?.toFloatOrNull() ?: 0f,
            fuel = map["fuel"]?.toDoubleOrNull()?.toInt() ?: 0,
            oilP = map["oilp"]?.toFloatOrNull() ?: 0f,
            oilT = map["oilt"]?.toDoubleOrNull()?.toInt() ?: 20,
            gear = map["gear"]?.takeIf { it.isNotEmpty() } ?: "N",
            digRear = (map["rear"] ?: map["digrear"]).let { it == "1" || it.equals("true", true) },
            digLock = (map["lock"] ?: map["diglock"]).let { it == "1" || it.equals("true", true) },
            digLow = (map["low"] ?: map["diglow"]).let { it == "1" || it.equals("true", true) },
            digBrake = (map["brake"] ?: map["digbrake"]).let { it == "1" || it.equals("true", true) },
            digTurnL = (map["turnl"] ?: map["digturnl"]).let { it == "1" || it.equals("true", true) },
            digTurnR = (map["turnr"] ?: map["digturnr"]).let { it == "1" || it.equals("true", true) },
            digHaz = (map["haz"] ?: map["dighaz"]).let { it == "1" || it.equals("true", true) },
            digRev = (map["rev"] ?: map["digrev"]).let { it == "1" || it.equals("true", true) },
            digG1 = map["g1"].let { it == "1" || it.equals("true", true) },
            digG2 = map["g2"].let { it == "1" || it.equals("true", true) },
            digG3 = map["g3"].let { it == "1" || it.equals("true", true) },
            digG4 = map["g4"].let { it == "1" || it.equals("true", true) },
            digRawMask = (map["digraw"] ?: map["digrawmask"])?.toDoubleOrNull()?.toInt() ?: 0,
            invMask = map["invmask"]?.toDoubleOrNull()?.toInt() ?: 255,
            timestampMs = System.currentTimeMillis()
        )
    }

    fun parseDeviceInfo(rawJson: String): Esp32DeviceInfo? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null
        val map = if (trimmed.startsWith("{")) parseJsonToMap(trimmed) else parseKeyValueToMap(trimmed)
        if (map.isEmpty()) return null
        return Esp32DeviceInfo(
            fw = map["fw"] ?: "",
            chip = map["chip"] ?: "ESP32",
            freeHeap = map["heap"]?.toDoubleOrNull()?.toLong() ?: 0L,
            sketchSize = map["sketchsize"]?.toDoubleOrNull()?.toLong() ?: 0L,
            freeSketch = map["freesketch"]?.toDoubleOrNull()?.toLong() ?: 0L,
            uptimeSec = map["uptimesec"]?.toDoubleOrNull()?.toLong() ?: 0L,
            ip = map["ip"] ?: "",
            ssid = map["ssid"] ?: "",
            bleName = map["blename"] ?: "",
            clients = map["clients"]?.toDoubleOrNull()?.toInt() ?: 0
        )
    }

    fun parseConfigMap(rawJson: String): Map<String, String> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyMap()
        return if (trimmed.startsWith("{")) parseJsonToMap(trimmed) else parseKeyValueToMap(trimmed)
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
