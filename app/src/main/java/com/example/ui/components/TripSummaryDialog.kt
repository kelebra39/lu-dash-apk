package com.example.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.DashboardSettings
import com.example.model.TripSummaryStats
import com.example.model.VehicleTelemetry
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreen
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun TripSummaryDialog(
    stats: TripSummaryStats,
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    onResetTrip: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ClusterSurface)
                .border(1.5.dp, LuazAmber.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(16.dp)
                .testTag("trip_summary_dialog"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Flag, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(20.dp))
                Text(
                    text = "ИТОГИ ПОЕЗДКИ ЛУАЗ-969М",
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 0.8.sp,
                    color = LuazAmber
                )
            }

            TripSummaryMetricsGrid(stats = stats, telemetry = telemetry, settings = settings)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onResetTrip,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reset_trip_summary_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Сбросить", fontSize = 12.sp, color = TextPrimary)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("close_trip_summary_button")
                ) {
                    Text("Закрыть", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TripSummaryMetricsGrid(
    stats: TripSummaryStats,
    telemetry: VehicleTelemetry,
    settings: DashboardSettings
) {
    val rangeKm = settings.estimatedRangeKm(telemetry.fuelPercent)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TripMetricBox("ВРЕМЯ В ПУТИ", formatDurationSec(stats.elapsedSec), LuazAmber, Modifier.weight(1f))
            TripMetricBox("ПРОБЕГ", "${String.format(Locale.US, "%.2f", stats.distanceKm)} км", TextPrimary, Modifier.weight(1f))
            TripMetricBox("ЗАПАС ХОДА", "~$rangeKm км", LuazGreen, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TripMetricBox("МАКС. СКОРОСТЬ", "${stats.maxSpeedKmh} км/ч", LuazAmber, Modifier.weight(1f))
            TripMetricBox("СР. СКОРОСТЬ", "${stats.avgSpeedKmh()} км/ч", TextPrimary, Modifier.weight(1f))
            TripMetricBox("МАКС. ТЕМП. МАСЛА", stats.maxOilTempC?.let { "$it °C" } ?: "—", if ((stats.maxOilTempC ?: 0) > settings.tempWarningC) LuazRed else TextPrimary, Modifier.weight(1f))
        }
        Text(
            text = "ПИКИ ОФРОУДА И G-СЕНСОРА ЗА ПОЕЗДКУ",
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = TextMuted
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TripMetricBox("МАКС. ТАНГАЖ", "${String.format(Locale.US, "%.1f", stats.maxPitchDeg)}°", LuazAmber, Modifier.weight(1f))
            TripMetricBox("МАКС. КРЕН", "${String.format(Locale.US, "%.1f", stats.maxRollDeg)}°", LuazAmber, Modifier.weight(1f))
            TripMetricBox("МАКС. СУММ. G", "${String.format(Locale.US, "%.2f", stats.maxTotalG)} g", LuazRed, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TripMetricBox("БОКОВОЕ G (ПИК)", "${String.format(Locale.US, "%.2f", stats.maxLateralG)} g", TextPrimary, Modifier.weight(1f))
            TripMetricBox("ПРОДОЛЬНОЕ G (ПИК)", "${String.format(Locale.US, "%.2f", stats.maxLongitudinalG)} g", TextPrimary, Modifier.weight(1f))
            TripMetricBox(
                "МИН. ДАВЛ. / СЕТЬ",
                "${stats.minOilPressureBar?.let { String.format(Locale.US, "%.1f", it) } ?: "—"}б • ${stats.minVoltage?.let { String.format(Locale.US, "%.1f", it) } ?: "—"}В",
                TextSecondary,
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TripMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(ClusterBg)
            .border(1.dp, ClusterBezel, RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Text(label, fontFamily = Exo2FontFamily, fontSize = 8.5.sp, color = TextMuted, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            color = valueColor,
            maxLines = 1
        )
    }
}

private fun formatDurationSec(totalSec: Long): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}
