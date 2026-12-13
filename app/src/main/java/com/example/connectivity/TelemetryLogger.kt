package com.example.connectivity

import android.content.Context
import com.example.model.TelemetryLogSample
import com.example.model.VehicleTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

class TelemetryLogger(private val context: Context) {

    private val _samples = MutableStateFlow<List<TelemetryLogSample>>(emptyList())
    val samples: StateFlow<List<TelemetryLogSample>> = _samples.asStateFlow()

    private val maxInMemorySamples = 400
    private val csvDir: File by lazy { File(context.filesDir, "luaz_logs").apply { mkdirs() } }
    private val csvFile: File by lazy { File(csvDir, "telemetry_log.csv") }
    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    @Synchronized
    fun record(t: VehicleTelemetry) {
        val totG = sqrt((t.lateralG * t.lateralG + t.longitudinalG * t.longitudinalG).toDouble()).toFloat()
        val now = System.currentTimeMillis()
        val sample = TelemetryLogSample(
            timestampMs = now,
            speedKmh = t.speedKmh,
            rpm = t.rpm,
            oilPressureBar = t.oilPressureBar,
            oilTempC = t.oilTempC,
            voltage = t.voltage,
            fuelPercent = t.fuelPercent,
            pitchDeg = t.pitchDeg,
            rollDeg = t.rollDeg,
            totalG = totG
        )
        val cur = _samples.value
        val updated = if (cur.size >= maxInMemorySamples) {
            cur.drop(cur.size - maxInMemorySamples + 1) + sample
        } else {
            cur + sample
        }
        _samples.value = updated

        runCatching {
            val needHeader = !csvFile.exists() || csvFile.length() == 0L
            csvFile.appendText(
                buildString {
                    if (needHeader) {
                        appendLine("timestamp,speed_kmh,rpm,oil_pressure_bar,oil_temp_c,voltage_v,fuel_pct,pitch_deg,roll_deg,total_g")
                    }
                    appendLine(
                        "${timeFormat.format(Date(now))},${sample.speedKmh},${sample.rpm}," +
                            "${String.format(Locale.US, "%.2f", sample.oilPressureBar)}," +
                            "${sample.oilTempC},${String.format(Locale.US, "%.2f", sample.voltage)}," +
                            "${sample.fuelPercent},${String.format(Locale.US, "%.1f", sample.pitchDeg)}," +
                            "${String.format(Locale.US, "%.1f", sample.rollDeg)},${String.format(Locale.US, "%.2f", sample.totalG)}"
                    )
                }
            )
            // Cap log file at ~1.5 MB to protect Nexus 7 storage
            if (csvFile.length() > 1_500_000L) {
                val tailLines = csvFile.readLines().takeLast(3000)
                csvFile.writeText("timestamp,speed_kmh,rpm,oil_pressure_bar,oil_temp_c,voltage_v,fuel_pct,pitch_deg,roll_deg,total_g\n" +
                    tailLines.joinToString("\n") + "\n")
            }
        }
    }

    @Synchronized
    fun buildCsvExportText(): String {
        if (csvFile.exists() && csvFile.length() > 0L) {
            return runCatching { csvFile.readText() }.getOrElse { buildFromMemory() }
        }
        return buildFromMemory()
    }

    private fun buildFromMemory(): String = buildString {
        appendLine("timestamp,speed_kmh,rpm,oil_pressure_bar,oil_temp_c,voltage_v,fuel_pct,pitch_deg,roll_deg,total_g")
        _samples.value.forEach { s ->
            appendLine(
                "${timeFormat.format(Date(s.timestampMs))},${s.speedKmh},${s.rpm}," +
                    "${String.format(Locale.US, "%.2f", s.oilPressureBar)},${s.oilTempC}," +
                    "${String.format(Locale.US, "%.2f", s.voltage)},${s.fuelPercent}," +
                    "${String.format(Locale.US, "%.1f", s.pitchDeg)},${String.format(Locale.US, "%.1f", s.rollDeg)}," +
                    String.format(Locale.US, "%.2f", s.totalG)
            )
        }
    }

    @Synchronized
    fun clearLog() {
        _samples.value = emptyList()
        runCatching { if (csvFile.exists()) csvFile.delete() }
    }
}
