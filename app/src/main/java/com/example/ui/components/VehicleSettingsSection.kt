package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DashboardSettings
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
import java.util.Locale
import kotlin.math.roundToInt

private val wheelDropdownOptions = listOf(
    595 to "595 мм — Штатная 5.90-13",
    640 to "640 мм — ВЛИ-5 / 175/80 R14",
    686 to "686 мм — 27\" грязевая",
    737 to "737 мм — 29\" офроуд",
    787 to "787 мм — 31\" экстрим"
)

private val gpsCorrectionOptions = listOf(-15, -10, -5, -3, -2, 0, 2, 3, 5, 10, 15)
private val serviceNodeIntervals = listOf(1500, 3000, 5000, 7500, 10000, 15000, 20000)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleCategoryScreen(
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    onSetOdometerBaseKm: (Double) -> Unit,
    onAdjustOdometerKm: (Double) -> Unit,
    onResetTripKm: () -> Unit,
    onSetWheelConfig: (Int, Int, Int) -> Unit,
    onSetServiceNodeInterval: (Int, Int) -> Unit,
    onMarkServiceNodeDoneNow: (Int) -> Unit,
    onSetVehicleSpecsAndAlerts: (Int, Int, Int, Float, Int, Float, Int, Float, Float) -> Unit,
    onOpenTripSummary: () -> Unit,
    onExportBackupJson: () -> Unit,
    onImportBackupJson: () -> Unit
) {
    var odoInput by remember(settings.odometerBaseKm) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.odometerBaseKm))
    }
    var wheelMmInput by remember(settings.wheelDiameterMm) {
        mutableStateOf(settings.wheelDiameterMm.toString())
    }
    var refWheelMmInput by remember(settings.referenceWheelDiameterMm) {
        mutableStateOf(settings.referenceWheelDiameterMm.toString())
    }
    var gpsPctInput by remember(settings.speedCorrectionPercent) {
        mutableStateOf(settings.speedCorrectionPercent.toString())
    }
    var tireWidthInput by remember { mutableStateOf("175") }
    var tireProfileInput by remember { mutableStateOf("80") }
    var tireRimInput by remember { mutableStateOf("14") }

    var speedLimitInput by remember(settings.speedLimitAlertKmh) {
        mutableStateOf(settings.speedLimitAlertKmh.toString())
    }
    var rpmRedlineInput by remember(settings.rpmRedline) {
        mutableStateOf(settings.rpmRedline.toString())
    }
    var fuelTankInput by remember(settings.fuelTankLiters) {
        mutableStateOf(settings.fuelTankLiters.toString())
    }
    var fuelConsInput by remember(settings.fuelConsumptionLPer100Km) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.fuelConsumptionLPer100Km))
    }
    var tempWarnInput by remember(settings.tempWarningC) {
        mutableStateOf(settings.tempWarningC.toString())
    }
    var oilMinBarInput by remember(settings.oilPressureMinBar) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.oilPressureMinBar))
    }
    var fuelWarnPctInput by remember(settings.fuelWarningPercent) {
        mutableStateOf(settings.fuelWarningPercent.toString())
    }
    var voltMinInput by remember(settings.voltageMinV) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.voltageMinV))
    }
    var voltMaxInput by remember(settings.voltageMaxV) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.voltageMaxV))
    }
    var specsSavedNote by remember { mutableStateOf(false) }

    val fieldCols = luazOutlinedFieldColors()

    // 1. ОДОМЕТР И СУТОЧНЫЙ ПРОБЕГ
    LuazSectionCard(title = "ОДОМЕТР И СУТОЧНЫЙ ПРОБЕГ (TRIP)") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ClusterBg)
                .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ТЕКУЩИЙ ОДОМЕТР", fontFamily = Exo2FontFamily, fontSize = 10.sp, color = TextMuted)
                Text(
                    text = "${formatOdo(telemetry.odometerKm)} км",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = LuazAmber
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("СУТОЧНЫЙ (TRIP)", fontFamily = Exo2FontFamily, fontSize = 10.sp, color = TextMuted)
                Text(
                    text = "${String.format(Locale.US, "%.1f", settings.tripKm).replace('.', ',')} км",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = odoInput,
                onValueChange = { raw ->
                    odoInput = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                },
                label = { Text("Пробег (км)", fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("odometer_input_field")
            )
            Button(
                onClick = {
                    val parsed = odoInput.replace(',', '.').toDoubleOrNull()
                    if (parsed != null) onSetOdometerBaseKm(parsed)
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("save_odometer_button")
            ) {
                Text("Записать", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(-10.0 to "-10 км", -1.0 to "-1 км", 1.0 to "+1 км", 10.0 to "+10 км").forEach { (delta, lbl) ->
                OutlinedButton(
                    onClick = { onAdjustOdometerKm(delta) },
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(lbl, fontSize = 11.sp, fontFamily = JetBrainsMonoFamily, color = TextPrimary)
                }
            }
            OutlinedButton(
                onClick = onResetTripKm,
                modifier = Modifier
                    .height(34.dp)
                    .testTag("reset_trip_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Сброс Trip", fontSize = 11.sp, color = LuazAmber)
            }
        }
    }

    // 2. ДИАМЕТР КОЛЕСА И КОРРЕКЦИЯ СКОРОСТИ
    val speedMult = settings.effectiveSpeedMultiplier()
    val pctDiff = ((speedMult - 1f) * 100f).roundToInt()
    val preview60 = (60f * speedMult).roundToInt()

    LuazSectionCard(title = "ДИАМЕТР КОЛЕСА И КОРРЕКЦИЯ СКОРОСТИ") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(LuazAmber.copy(alpha = 0.12f))
                .border(1.dp, LuazAmber.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Speed, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(20.dp))
            Text(
                text = "Множитель: ×${String.format(Locale.US, "%.2f", speedMult)} (${if (pctDiff >= 0) "+$pctDiff" else "$pctDiff"}%) • при 60 км/ч → $preview60 км/ч",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = LuazAmber
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val curWheelLabel = wheelDropdownOptions.firstOrNull { it.first == settings.wheelDiameterMm }?.second
                ?: "${settings.wheelDiameterMm} мм (Свой размер)"
            LuazDropdownField(
                label = "Размер колеса",
                selectedLabel = curWheelLabel,
                options = wheelDropdownOptions,
                onSelect = { mm ->
                    wheelMmInput = mm.toString()
                    onSetWheelConfig(mm, settings.referenceWheelDiameterMm, settings.speedCorrectionPercent)
                },
                modifier = Modifier.weight(1.3f),
                anchorTestTag = "wheel_dropdown_anchor"
            )
            val pctStr = if (settings.speedCorrectionPercent > 0) "+${settings.speedCorrectionPercent}%" else "${settings.speedCorrectionPercent}%"
            LuazDropdownField(
                label = "Попр. GPS",
                selectedLabel = pctStr,
                options = gpsCorrectionOptions.map { it to (if (it > 0) "+$it%" else "$it%") },
                onSelect = { pct ->
                    gpsPctInput = pct.toString()
                    onSetWheelConfig(settings.wheelDiameterMm, settings.referenceWheelDiameterMm, pct)
                },
                modifier = Modifier.weight(0.9f),
                anchorTestTag = "gps_corr_dropdown_anchor"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = wheelMmInput,
                onValueChange = { wheelMmInput = it.filter(Char::isDigit) },
                label = { Text("Колесо мм", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = refWheelMmInput,
                onValueChange = { refWheelMmInput = it.filter(Char::isDigit) },
                label = { Text("Эталон мм", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = gpsPctInput,
                onValueChange = { raw ->
                    gpsPctInput = raw.filterIndexed { i, ch -> ch.isDigit() || (ch == '-' && i == 0) }
                },
                label = { Text("GPS %", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(0.75f)
            )
            Button(
                onClick = {
                    val cur = wheelMmInput.toIntOrNull() ?: settings.wheelDiameterMm
                    val ref = refWheelMmInput.toIntOrNull() ?: settings.referenceWheelDiameterMm
                    val pct = gpsPctInput.toIntOrNull() ?: settings.speedCorrectionPercent
                    onSetWheelConfig(cur, ref, pct)
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                modifier = Modifier.height(50.dp)
            ) {
                Text("ОК", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text("Калькулятор шины (Ширина / Профиль / Диск R):", fontFamily = Exo2FontFamily, fontSize = 11.sp, color = TextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = tireWidthInput,
                onValueChange = { tireWidthInput = it.filter(Char::isDigit) },
                label = { Text("Шир.", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = tireProfileInput,
                onValueChange = { tireProfileInput = it.filter(Char::isDigit) },
                label = { Text("Проф%", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = tireRimInput,
                onValueChange = { tireRimInput = it.filter(Char::isDigit) },
                label = { Text("Диск R", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    val w = tireWidthInput.toIntOrNull() ?: 175
                    val p = tireProfileInput.toIntOrNull() ?: 80
                    val r = tireRimInput.toIntOrNull() ?: 14
                    val calcMm = (2f * w * (p / 100f) + r * 25.4f).roundToInt().coerceIn(350, 1200)
                    wheelMmInput = calcMm.toString()
                    onSetWheelConfig(calcMm, settings.referenceWheelDiameterMm, settings.speedCorrectionPercent)
                },
                modifier = Modifier.height(50.dp)
            ) {
                Text("Расчёт", fontSize = 11.5.sp, color = LuazAmber)
            }
        }
    }

    // 3. ЖУРНАЛ ТО ПО 4 УЗЛАМ ЛУАЗ
    LuazSectionCard(title = "ЖУРНАЛ ТО (4 УЗЛА ЛУАЗ-969М)") {
        val nodes = listOf(
            Triple(0, "Масло ДВС (МеМЗ-969А)", settings.serviceEngineIntervalKm to settings.serviceEngineLastKm),
            Triple(1, "КПП и задний редуктор", settings.serviceGearboxIntervalKm to settings.serviceGearboxLastKm),
            Triple(2, "Колёсные редукторы (4 шт.)", settings.serviceHubsIntervalKm to settings.serviceHubsLastKm),
            Triple(3, "Шприцевание шкворней и крестовин", settings.serviceGreaseIntervalKm to settings.serviceGreaseLastKm)
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            nodes.forEach { (nodeIdx, title, pair) ->
                val (intervalKm, lastKm) = pair
                val leftKm = (lastKm + intervalKm) - telemetry.odometerKm
                val col = when {
                    leftKm < 0.0 -> LuazRed
                    leftKm <= 500.0 -> LuazAmber
                    else -> LuazGreen
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ClusterBg)
                        .border(1.dp, col.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                        Text(
                            text = if (leftKm < 0.0) "Просрочено ${(-leftKm).roundToInt()} км" else "Осталось ${leftKm.roundToInt()} км",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = col
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LuazDropdownField(
                            label = "Интервал (посл. ${lastKm.roundToInt()} км)",
                            selectedLabel = "$intervalKm км",
                            options = serviceNodeIntervals.map { it to "$it км" },
                            onSelect = { onSetServiceNodeInterval(nodeIdx, it) },
                            modifier = Modifier.weight(1f),
                            anchorTestTag = "dropdown_service_node_$nodeIdx"
                        )
                        OutlinedButton(
                            onClick = { onMarkServiceNodeDoneNow(nodeIdx) },
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("mark_service_node_$nodeIdx")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ТО выполнено", fontSize = 11.sp, color = LuazAmber)
                        }
                    }
                }
            }
        }
    }

    // 4. ДОПОЛНИТЕЛЬНЫЕ ПАРАМЕТРЫ И ПОРОГИ ЛУАЗ
    val litersLeft = settings.fuelTankLiters * (telemetry.fuelPercent / 100f)
    val estRange = settings.estimatedRangeKm(telemetry.fuelPercent)
    LuazSectionCard(title = "ДОПОЛНИТЕЛЬНЫЕ ПАРАМЕТРЫ И ПОРОГИ ЛУАЗ") {
        Text(
            text = "В баке ~${String.format(Locale.US, "%.1f", litersLeft)} л из ${settings.fuelTankLiters} л • Запас хода ~$estRange км.",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = speedLimitInput,
                onValueChange = { specsSavedNote = false; speedLimitInput = it.filter(Char::isDigit) },
                label = { Text("Ограничитель (км/ч, 0=выкл)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("speed_limit_input_field")
            )
            OutlinedTextField(
                value = rpmRedlineInput,
                onValueChange = { specsSavedNote = false; rpmRedlineInput = it.filter(Char::isDigit) },
                label = { Text("Красная зона (об/мин)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("rpm_redline_input_field")
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = fuelTankInput,
                onValueChange = { specsSavedNote = false; fuelTankInput = it.filter(Char::isDigit) },
                label = { Text("Бак (л)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("fuel_tank_input_field")
            )
            OutlinedTextField(
                value = fuelConsInput,
                onValueChange = { raw ->
                    specsSavedNote = false
                    fuelConsInput = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                },
                label = { Text("Расход л/100км", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = tempWarnInput,
                onValueChange = { specsSavedNote = false; tempWarnInput = it.filter(Char::isDigit) },
                label = { Text("Порог темп. масла (°C)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("temp_warn_input_field")
            )
            OutlinedTextField(
                value = oilMinBarInput,
                onValueChange = { raw ->
                    specsSavedNote = false
                    oilMinBarInput = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                },
                label = { Text("Мин. давл. (бар)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("oil_min_bar_input_field")
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = fuelWarnPctInput,
                onValueChange = { specsSavedNote = false; fuelWarnPctInput = it.filter(Char::isDigit) },
                label = { Text("Мин. бак (%, 0=выкл)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("fuel_warn_input_field")
            )
            OutlinedTextField(
                value = voltMinInput,
                onValueChange = { raw ->
                    specsSavedNote = false
                    voltMinInput = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                },
                label = { Text("Мин. сеть (В)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("volt_min_input_field")
            )
            OutlinedTextField(
                value = voltMaxInput,
                onValueChange = { raw ->
                    specsSavedNote = false
                    voltMaxInput = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                },
                label = { Text("Макс. сеть (В)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("volt_max_input_field")
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                val lim = (speedLimitInput.toIntOrNull() ?: settings.speedLimitAlertKmh).coerceIn(0, 220)
                val red = (rpmRedlineInput.toIntOrNull() ?: settings.rpmRedline).coerceIn(2000, 9000)
                val tank = (fuelTankInput.toIntOrNull() ?: settings.fuelTankLiters).coerceIn(5, 300)
                val cons = (fuelConsInput.replace(',', '.').toFloatOrNull() ?: settings.fuelConsumptionLPer100Km).coerceIn(3f, 45f)
                val temp = (tempWarnInput.toIntOrNull() ?: settings.tempWarningC).coerceIn(60, 160)
                val oilMin = (oilMinBarInput.replace(',', '.').toFloatOrNull() ?: settings.oilPressureMinBar).coerceIn(0.1f, 5.0f)
                val fuelWarn = (fuelWarnPctInput.toIntOrNull() ?: settings.fuelWarningPercent).coerceIn(0, 50)
                val vMin = (voltMinInput.replace(',', '.').toFloatOrNull() ?: settings.voltageMinV).coerceIn(7.0f, 14.0f)
                val vMax = (voltMaxInput.replace(',', '.').toFloatOrNull() ?: settings.voltageMaxV).coerceIn(13.0f, 18.5f)
                speedLimitInput = lim.toString()
                rpmRedlineInput = red.toString()
                fuelTankInput = tank.toString()
                fuelConsInput = String.format(Locale.US, "%.1f", cons)
                tempWarnInput = temp.toString()
                oilMinBarInput = String.format(Locale.US, "%.1f", oilMin)
                fuelWarnPctInput = fuelWarn.toString()
                voltMinInput = String.format(Locale.US, "%.1f", vMin)
                voltMaxInput = String.format(Locale.US, "%.1f", vMax)
                onSetVehicleSpecsAndAlerts(lim, red, tank, cons, temp, oilMin, fuelWarn, vMin, vMax)
                specsSavedNote = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_vehicle_specs_button")
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (specsSavedNote) "Параметры записаны ✓" else "Записать параметры",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // 5. РЕЗЕРВНОЕ КОПИРОВАНИЕ И ИТОГИ ПОЕЗДКИ
    LuazSectionCard(title = "РЕЗЕРВНАЯ КОПИЯ НАСТРОЕК И ОДОМЕТРА (.JSON)") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onExportBackupJson,
                modifier = Modifier.weight(1f).testTag("export_backup_button")
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Экспорт JSON", fontSize = 11.5.sp, color = TextPrimary)
            }
            OutlinedButton(
                onClick = onImportBackupJson,
                modifier = Modifier.weight(1f).testTag("import_backup_button")
            ) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Импорт JSON", fontSize = 11.5.sp, color = TextPrimary)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = onOpenTripSummary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Открыть итоги текущей поездки (крен / тангаж / G-сенсор)", fontSize = 11.5.sp, color = LuazAmber)
        }
    }
}
