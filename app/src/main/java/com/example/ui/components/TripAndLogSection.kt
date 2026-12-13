package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DashboardSettings
import com.example.model.LogIntervalMode
import com.example.model.TelemetryLogSample
import com.example.model.TripSummaryStats
import com.example.model.VehicleTelemetry
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreen
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class ChartGroup(val label: String) {
    SPEED_RPM("Скорость (км/ч) + Обороты (×100)"),
    OIL_TEMP("Давление (бар) + Темп. масла (°C)"),
    VOLT_FUEL("Напряжение (В) + Топливо (%)"),
    OFFROAD_G("Крен / Тангаж (°) + Ускорение G")
}

@Composable
fun TripAndLogCategoryScreen(
    stats: TripSummaryStats,
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    logSamples: List<TelemetryLogSample>,
    onResetTripSummary: () -> Unit,
    onOpenTripPopup: () -> Unit,
    onSetLogIntervalMode: (LogIntervalMode) -> Unit,
    onExportCsvLog: () -> Unit,
    onClearCsvLog: () -> Unit
) {
    var selectedChart by remember { mutableStateOf(ChartGroup.SPEED_RPM) }

    // 1. Бортовой компьютер и пики поездки (с G-сенсором, креном и тангажем)
    LuazSectionCard(title = "ИТОГИ ПОЕЗДКИ, НАКЛОНЫ И G-СЕНСОР") {
        TripSummaryMetricsGrid(stats = stats, telemetry = telemetry, settings = settings)
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onResetTripSummary,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Сбросить поездку", fontSize = 11.5.sp, color = TextPrimary)
            }
            Button(
                onClick = onOpenTripPopup,
                colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_trip_dialog_button")
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Окно итогов", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // 2. Чёрный ящик (логгер телеметрии) + График + Экспорт CSV
    LuazSectionCard(title = "ЧЁРНЫЙ ЯЩИК И ГРАФИК ТЕЛЕМЕТРИИ (CSV)") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuazDropdownField(
                label = "Интервал записи лога",
                selectedLabel = settings.logIntervalMode.label,
                options = LogIntervalMode.entries.map { it to it.label },
                onSelect = onSetLogIntervalMode,
                modifier = Modifier.weight(1f),
                anchorTestTag = "dropdown_log_interval"
            )
            LuazDropdownField(
                label = "Каналы на графике",
                selectedLabel = selectedChart.label,
                options = ChartGroup.entries.map { it to it.label },
                onSelect = { selectedChart = it },
                modifier = Modifier.weight(1.3f),
                anchorTestTag = "dropdown_chart_group"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Точек в памяти: ${logSamples.size} (макс. 400). Для тестирования можно включить Тест-стенд.",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(6.dp))

        TelemetryChartCanvas(
            samples = logSamples,
            chartGroup = selectedChart,
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ClusterBg)
                .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                .padding(8.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onExportCsvLog,
                colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("export_csv_log_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Экспорт CSV", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onClearCsvLog,
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("clear_csv_log_button")
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = LuazRed, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Очистить", fontSize = 11.5.sp, color = LuazRed)
            }
        }
    }
}

@Composable
private fun TelemetryChartCanvas(
    samples: List<TelemetryLogSample>,
    chartGroup: ChartGroup,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        val (leg1, leg2, leg3) = when (chartGroup) {
            ChartGroup.SPEED_RPM -> Triple("— Скорость (0..140)", "— Обороты (0..6000)", "")
            ChartGroup.OIL_TEMP -> Triple("— Давл. масла (0..6 б)", "— Темп. масла (0..140°C)", "")
            ChartGroup.VOLT_FUEL -> Triple("— Напряжение (10..16В)", "— Топливо (0..100%)", "")
            ChartGroup.OFFROAD_G -> Triple("— Тангаж (-45..+45°)", "— Крен (-45..+45°)", "— Сумм. G (0..1.5g)")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(leg1, fontFamily = Exo2FontFamily, fontSize = 9.5.sp, color = LuazAmber)
            Text(leg2, fontFamily = Exo2FontFamily, fontSize = 9.5.sp, color = Color(0xFF38BDF8))
            if (leg3.isNotEmpty()) {
                Text(leg3, fontFamily = Exo2FontFamily, fontSize = 9.5.sp, color = LuazGreen)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val w = size.width
            val h = size.height
            // Horizontal reference lines
            for (i in 0..4) {
                val y = h * (i / 4f)
                drawLine(ClusterBezel.copy(alpha = 0.45f), Offset(0f, y), Offset(w, y), 1.dp.toPx())
            }
            if (samples.size < 2) return@Canvas

            fun plotSeries(color: Color, normSelector: (TelemetryLogSample) -> Float) {
                val path = Path()
                val denom = (samples.size - 1).coerceAtLeast(1).toFloat()
                samples.forEachIndexed { idx, s ->
                    val x = (idx / denom) * w
                    val norm = normSelector(s).coerceIn(0f, 1f)
                    val y = h - norm * (h - 4f) - 2f
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path = path, color = color, style = Stroke(width = 2.dp.toPx()))
            }

            when (chartGroup) {
                ChartGroup.SPEED_RPM -> {
                    plotSeries(LuazAmber) { it.speedKmh / 140f }
                    plotSeries(Color(0xFF38BDF8)) { it.rpm / 6000f }
                }
                ChartGroup.OIL_TEMP -> {
                    plotSeries(LuazAmber) { it.oilPressureBar / 6f }
                    plotSeries(Color(0xFF38BDF8)) { it.oilTempC / 140f }
                }
                ChartGroup.VOLT_FUEL -> {
                    plotSeries(LuazAmber) { (it.voltage - 10f) / 6f }
                    plotSeries(Color(0xFF38BDF8)) { it.fuelPercent / 100f }
                }
                ChartGroup.OFFROAD_G -> {
                    plotSeries(LuazAmber) { (it.pitchDeg + 45f) / 90f }
                    plotSeries(Color(0xFF38BDF8)) { (it.rollDeg + 45f) / 90f }
                    plotSeries(LuazGreen) { it.totalG / 1.5f }
                }
            }
        }
    }
}
