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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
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
import com.example.connectivity.NavigationState
import com.example.model.DashboardSettings
import com.example.model.Esp32RawTelemetry
import com.example.model.SpeedCalibrationMethod
import com.example.model.VehicleTelemetry
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

private val rpmPprPresets = listOf(
    1.0f to "1.0 имп/об (1 цил. / 1 сигнал за оборот)",
    2.0f to "2.0 имп/об (2-искровая / 2 цил.)",
    4.0f to "4.0 имп/об (МеМЗ / ВАЗ коммутатор / Холл)",
    6.0f to "6.0 имп/об (6-цилиндр.)"
)

private val smoothSecOptions = listOf(
    0 to "0 сек (без сглаживания)",
    2 to "2 сек (быстро)",
    5 to "5 сек (средне)",
    10 to "10 сек (плавно)",
    20 to "20 сек (анти-плеск в баке)"
)

private val companionSpeedPresets = listOf(30, 40, 50, 60, 70, 80, 90)

@Composable
fun Esp32CalibrationCard(
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    navState: NavigationState,
    rawSnapshot: Esp32RawTelemetry?,
    calStatus: String?,
    calBusy: Boolean,
    onReadFromEsp32: () -> Unit,
    onCalibrateSpeedByRef: (Float, Boolean) -> Int?,
    onSaveAndSendCalibration: (DashboardSettings) -> Unit
) {
    var rpmPprInput by remember(settings.esp32RpmPulsesPerRev) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.esp32RpmPulsesPerRev))
    }
    var rpmTrimInput by remember(settings.rpmCorrectionPercent) {
        mutableStateOf(settings.rpmCorrectionPercent.toString())
    }
    var spdPprInput by remember(settings.esp32SpdPulsesPerRev) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.esp32SpdPulsesPerRev))
    }
    var spdPpkInput by remember(settings.esp32SpdPulsesPerKm) {
        mutableStateOf(settings.esp32SpdPulsesPerKm.toString())
    }
    var speedCalMethod by remember { mutableStateOf(SpeedCalibrationMethod.GPS_AUTO) }
    var companionCarSpeedInput by remember { mutableStateOf("60") }

    var oilPZeroInput by remember(settings.esp32OilPMvZero) { mutableStateOf(settings.esp32OilPMvZero.toString()) }
    var oilPMaxVInput by remember(settings.esp32OilPMvMax) { mutableStateOf(settings.esp32OilPMvMax.toString()) }
    var oilPMaxBarInput by remember(settings.esp32OilPMaxBar) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.esp32OilPMaxBar))
    }
    var oilPTrimInput by remember(settings.oilPressureOffsetBar) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.oilPressureOffsetBar))
    }

    // 4-point Oil Temp LUT
    var oilTMv0Input by remember(settings.esp32OilTMvCold) { mutableStateOf(settings.esp32OilTMvCold.toString()) }
    var oilTDeg0Input by remember(settings.esp32OilTColdDeg) { mutableStateOf(settings.esp32OilTColdDeg.toString()) }
    var oilTMv1Input by remember(settings.esp32OilTMvMid1) { mutableStateOf(settings.esp32OilTMvMid1.toString()) }
    var oilTDeg1Input by remember(settings.esp32OilTMid1Deg) { mutableStateOf(settings.esp32OilTMid1Deg.toString()) }
    var oilTMv2Input by remember(settings.esp32OilTMvMid2) { mutableStateOf(settings.esp32OilTMvMid2.toString()) }
    var oilTDeg2Input by remember(settings.esp32OilTMid2Deg) { mutableStateOf(settings.esp32OilTMid2Deg.toString()) }
    var oilTMv3Input by remember(settings.esp32OilTMvHot) { mutableStateOf(settings.esp32OilTMvHot.toString()) }
    var oilTDeg3Input by remember(settings.esp32OilTHotDeg) { mutableStateOf(settings.esp32OilTHotDeg.toString()) }
    var oilTTrimInput by remember(settings.oilTempOffsetC) { mutableStateOf(settings.oilTempOffsetC.toString()) }

    // 4-point Fuel LUT
    var vRatioInput by remember(settings.esp32VoltDivRatio) {
        mutableStateOf(String.format(Locale.US, "%.2f", settings.esp32VoltDivRatio))
    }
    var voltTrimInput by remember(settings.voltageOffsetV) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.voltageOffsetV))
    }
    var fuelMv0Input by remember(settings.esp32FuelMvEmpty) { mutableStateOf(settings.esp32FuelMvEmpty.toString()) }
    var fuelMv1Input by remember(settings.esp32FuelMv33) { mutableStateOf(settings.esp32FuelMv33.toString()) }
    var fuelMv2Input by remember(settings.esp32FuelMv66) { mutableStateOf(settings.esp32FuelMv66.toString()) }
    var fuelMv3Input by remember(settings.esp32FuelMvFull) { mutableStateOf(settings.esp32FuelMvFull.toString()) }
    var fuelTrimInput by remember(settings.fuelOffsetPercent) { mutableStateOf(settings.fuelOffsetPercent.toString()) }

    var fuelSmoothSec by remember(settings.esp32FuelSmoothSec) { mutableStateOf(settings.esp32FuelSmoothSec) }
    var oilSmoothSec by remember(settings.esp32OilSmoothSec) { mutableStateOf(settings.esp32OilSmoothSec) }

    val fieldCols = luazOutlinedFieldColors()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ClusterSurface)
            .border(1.dp, ClusterBezel, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("esp32_calibration_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Tune, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(16.dp))
            Text(
                text = "КАЛИБРОВКА ДАТЧИКОВ ESP32 (4 ТОЧКИ + СГЛАЖИВАНИЕ)",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.7.sp,
                color = LuazAmber
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Живые мВ/Гц датчиков, 4-точечные кривые (ТМ-100, нелинейный бак), фильтр плеска и двойная калибровка спидометра (GPS / соседнее авто).",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onReadFromEsp32,
                enabled = !calBusy,
                modifier = Modifier
                    .weight(1f)
                    .testTag("esp32_read_raw_button")
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Считать с ESP32", fontSize = 11.5.sp, color = TextPrimary, maxLines = 1)
            }
            Button(
                onClick = {
                    val updated = settings.copy(
                        esp32RpmPulsesPerRev = parseFloatInput(rpmPprInput, settings.esp32RpmPulsesPerRev),
                        esp32SpdPulsesPerRev = parseFloatInput(spdPprInput, settings.esp32SpdPulsesPerRev),
                        esp32SpdPulsesPerKm = spdPpkInput.toIntOrNull() ?: settings.esp32SpdPulsesPerKm,
                        esp32VoltDivRatio = parseFloatInput(vRatioInput, settings.esp32VoltDivRatio),
                        esp32FuelMvEmpty = fuelMv0Input.toIntOrNull() ?: settings.esp32FuelMvEmpty,
                        esp32FuelMv33 = fuelMv1Input.toIntOrNull() ?: settings.esp32FuelMv33,
                        esp32FuelMv66 = fuelMv2Input.toIntOrNull() ?: settings.esp32FuelMv66,
                        esp32FuelMvFull = fuelMv3Input.toIntOrNull() ?: settings.esp32FuelMvFull,
                        esp32OilPMvZero = oilPZeroInput.toIntOrNull() ?: settings.esp32OilPMvZero,
                        esp32OilPMvMax = oilPMaxVInput.toIntOrNull() ?: settings.esp32OilPMvMax,
                        esp32OilPMaxBar = parseFloatInput(oilPMaxBarInput, settings.esp32OilPMaxBar),
                        esp32OilTMvCold = oilTMv0Input.toIntOrNull() ?: settings.esp32OilTMvCold,
                        esp32OilTColdDeg = parseSignedIntInput(oilTDeg0Input, settings.esp32OilTColdDeg),
                        esp32OilTMvMid1 = oilTMv1Input.toIntOrNull() ?: settings.esp32OilTMvMid1,
                        esp32OilTMid1Deg = parseSignedIntInput(oilTDeg1Input, settings.esp32OilTMid1Deg),
                        esp32OilTMvMid2 = oilTMv2Input.toIntOrNull() ?: settings.esp32OilTMvMid2,
                        esp32OilTMid2Deg = parseSignedIntInput(oilTDeg2Input, settings.esp32OilTMid2Deg),
                        esp32OilTMvHot = oilTMv3Input.toIntOrNull() ?: settings.esp32OilTMvHot,
                        esp32OilTHotDeg = parseSignedIntInput(oilTDeg3Input, settings.esp32OilTHotDeg),
                        esp32FuelSmoothSec = fuelSmoothSec,
                        esp32OilSmoothSec = oilSmoothSec,
                        rpmCorrectionPercent = parseSignedIntInput(rpmTrimInput, settings.rpmCorrectionPercent),
                        oilPressureOffsetBar = parseSignedFloatInput(oilPTrimInput, settings.oilPressureOffsetBar),
                        oilTempOffsetC = parseSignedIntInput(oilTTrimInput, settings.oilTempOffsetC),
                        voltageOffsetV = parseSignedFloatInput(voltTrimInput, settings.voltageOffsetV),
                        fuelOffsetPercent = parseSignedIntInput(fuelTrimInput, settings.fuelOffsetPercent)
                    )
                    onSaveAndSendCalibration(updated)
                },
                enabled = !calBusy,
                colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                modifier = Modifier
                    .weight(1.25f)
                    .testTag("esp32_save_cal_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Записать в ESP32", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        if (calStatus != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = calStatus,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                color = if (calStatus.contains("недоступен", true)) TextSecondary else LuazGreen
            )
        }

        if (rawSnapshot != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(ClusterBg)
                    .border(1.dp, LuazAmber.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "ЖИВЫЕ СИГНАЛЫ ESP32 (обновляется автоматически)",
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = LuazAmber
                )
                Text(
                    text = "Тахо: ${String.format(Locale.US, "%.1f", rawSnapshot.rpmHz)} Гц (${rawSnapshot.rpm} об) • Спид: ${String.format(Locale.US, "%.1f", rawSnapshot.spdHz)} Гц (${rawSnapshot.spd} км/ч)",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextPrimary
                )
                Text(
                    text = "Давл: ${rawSnapshot.opMv} мВ (${String.format(Locale.US, "%.1f", rawSnapshot.oilP)} б) • Темп: ${rawSnapshot.otMv} мВ (${rawSnapshot.oilT}°C)",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextPrimary
                )
                Text(
                    text = "Вольт: ${rawSnapshot.vMv} мВ (${String.format(Locale.US, "%.1f", rawSnapshot.volt)} В) • Бак: ${rawSnapshot.fMv} мВ (${rawSnapshot.fuel}%)",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
        }

        // 1. Тахометр
        SubBlockHeader("1. Тахометр (коммутатор / датчик Холла) • тек. ${telemetry.rpm} об/мин")
        val selectedPresetLabel = rpmPprPresets.firstOrNull {
            kotlin.math.abs(it.first - parseFloatInput(rpmPprInput, -1f)) < 0.05f
        }?.second ?: "Своё значение (${rpmPprInput} имп/об)"
        LuazDropdownField(
            label = "Схема зажигания (имп/об)",
            selectedLabel = selectedPresetLabel,
            options = rpmPprPresets,
            onSelect = { ppr -> rpmPprInput = String.format(Locale.US, "%.1f", ppr) },
            anchorTestTag = "dropdown_rpm_ppr"
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = rpmPprInput,
                onValueChange = { rpmPprInput = filterUnsignedDecimal(it) },
                label = { Text("Имп/об (ESP32)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("esp32_rpm_ppr_input")
            )
            OutlinedTextField(
                value = rpmTrimInput,
                onValueChange = { rpmTrimInput = filterSignedInt(it) },
                label = { Text("Поправка (±%)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("app_rpm_trim_input")
            )
        }

        // 2. Спидометр (GPS планшета ИЛИ скорость соседнего авто ИЛИ ручной имп/км)
        SubBlockHeader("2. Спидометр (калибровка по GPS или по соседнему авто) • тек. ${telemetry.speedKmh} км/ч")
        LuazDropdownField(
            label = "Способ калибровки спидометра",
            selectedLabel = speedCalMethod.label,
            options = SpeedCalibrationMethod.entries.map { it to it.label },
            onSelect = { speedCalMethod = it },
            anchorTestTag = "dropdown_speed_cal_method"
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = spdPprInput,
                onValueChange = { spdPprInput = filterUnsignedDecimal(it) },
                label = { Text("Имп/об датчика", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = spdPpkInput,
                onValueChange = { spdPpkInput = it.filter(Char::isDigit) },
                label = { Text("Имп на 1 км (ESP32)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1.2f).testTag("esp32_spd_ppk_input")
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        when (speedCalMethod) {
            SpeedCalibrationMethod.GPS_AUTO -> {
                val gpsSpd = navState.gpsSpeedKmh
                val hz = rawSnapshot?.spdHz ?: 0f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ClusterBg)
                        .border(1.dp, ClusterBezel, RoundedCornerShape(9.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GPS планшета: $gpsSpd км/ч",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = if (gpsSpd >= 3) LuazGreen else TextSecondary
                        )
                        Text(
                            text = "Датчик ESP32: ${String.format(Locale.US, "%.1f", hz)} Гц",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                    Button(
                        onClick = {
                            onCalibrateSpeedByRef(gpsSpd.toFloat(), true)?.let { newPpk ->
                                spdPpkInput = newPpk.toString()
                            }
                        },
                        enabled = gpsSpd >= 3f && (hz > 0.2f || telemetry.speedKmh > 2),
                        colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                        modifier = Modifier.testTag("calibrate_gps_speed_button")
                    ) {
                        Text("Зафиксировать GPS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            SpeedCalibrationMethod.COMPANION_CAR -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LuazDropdownField(
                        label = "Быстрая скорость",
                        selectedLabel = "${companionCarSpeedInput} км/ч",
                        options = companionSpeedPresets.map { it to "$it км/ч" },
                        onSelect = { companionCarSpeedInput = it.toString() },
                        modifier = Modifier.weight(1f),
                        anchorTestTag = "dropdown_companion_speed"
                    )
                    OutlinedTextField(
                        value = companionCarSpeedInput,
                        onValueChange = { companionCarSpeedInput = it.filter(Char::isDigit) },
                        label = { Text("Скорость авто (км/ч)", fontSize = 10.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldCols,
                        modifier = Modifier.weight(1f).testTag("companion_speed_input")
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        val targetSpd = companionCarSpeedInput.toFloatOrNull() ?: 0f
                        onCalibrateSpeedByRef(targetSpd, true)?.let { newPpk ->
                            spdPpkInput = newPpk.toString()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calibrate_companion_speed_button")
                ) {
                    Text("Рассчитать имп/км по соседнему авто и записать", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            SpeedCalibrationMethod.MANUAL_PPK -> {
                Text(
                    text = "Укажите точное число импульсов на 1 км выше и нажмите «Записать в ESP32».",
                    fontFamily = Exo2FontFamily,
                    fontSize = 10.5.sp,
                    color = TextMuted
                )
            }
        }

        // 3. Датчик давления масла
        SubBlockHeader("3. Датчик давления масла • тек. ${formatOneDecimal(telemetry.oilPressureBar)} бар")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = oilPZeroInput,
                onValueChange = { oilPZeroInput = it.filter(Char::isDigit) },
                label = { Text("0 бар (мВ)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = oilPMaxVInput,
                onValueChange = { oilPMaxVInput = it.filter(Char::isDigit) },
                label = { Text("Макс (мВ)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = oilPMaxBarInput,
                onValueChange = { oilPMaxBarInput = filterUnsignedDecimal(it) },
                label = { Text("Шкала (бар)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(0.9f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = oilPTrimInput,
                onValueChange = { oilPTrimInput = filterSignedDecimal(it) },
                label = { Text("Поправка (±бар)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("app_oilp_trim_input")
            )
            if (rawSnapshot != null && rawSnapshot.opMv > 0) {
                OutlinedButton(
                    onClick = { oilPZeroInput = rawSnapshot.opMv.toString() },
                    modifier = Modifier.height(50.dp)
                ) {
                    Text("Тек.=0б", fontSize = 11.sp, color = LuazAmber)
                }
            }
        }

        // 4. Датчик температуры масла (4-точечная кривая ТМ-100 / NTC)
        SubBlockHeader("4. Температура масла (4 точки ТМ-100 / NTC) • тек. ${telemetry.oilTempC} °C")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(oilTMv0Input, { oilTMv0Input = it.filter(Char::isDigit) }, label = { Text("Т1 мВ", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(1f))
            OutlinedTextField(oilTDeg0Input, { oilTDeg0Input = filterSignedInt(it) }, label = { Text("Т1 °C", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(0.8f))
            OutlinedTextField(oilTMv1Input, { oilTMv1Input = it.filter(Char::isDigit) }, label = { Text("Т2 мВ", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(1f))
            OutlinedTextField(oilTDeg1Input, { oilTDeg1Input = filterSignedInt(it) }, label = { Text("Т2 °C", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(0.8f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(oilTMv2Input, { oilTMv2Input = it.filter(Char::isDigit) }, label = { Text("Т3 мВ", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(1f))
            OutlinedTextField(oilTDeg2Input, { oilTDeg2Input = filterSignedInt(it) }, label = { Text("Т3 °C", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(0.8f))
            OutlinedTextField(oilTMv3Input, { oilTMv3Input = it.filter(Char::isDigit) }, label = { Text("Т4 мВ", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(1f))
            OutlinedTextField(oilTDeg3Input, { oilTDeg3Input = filterSignedInt(it) }, label = { Text("Т4 °C", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(0.8f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = oilTTrimInput,
                onValueChange = { oilTTrimInput = filterSignedInt(it) },
                label = { Text("Поправка (°C)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f).testTag("app_oilt_trim_input")
            )
            LuazDropdownField(
                label = "Сглаживание масла",
                selectedLabel = "$oilSmoothSec с",
                options = smoothSecOptions,
                onSelect = { oilSmoothSec = it },
                modifier = Modifier.weight(1.2f)
            )
        }
        if (rawSnapshot != null && rawSnapshot.otMv > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { oilTMv0Input = rawSnapshot.otMv.toString() }, modifier = Modifier.weight(1f)) { Text("Тек.=Т1", fontSize = 10.5.sp, color = TextPrimary) }
                OutlinedButton(onClick = { oilTMv1Input = rawSnapshot.otMv.toString() }, modifier = Modifier.weight(1f)) { Text("Тек.=Т2", fontSize = 10.5.sp, color = TextPrimary) }
                OutlinedButton(onClick = { oilTMv2Input = rawSnapshot.otMv.toString() }, modifier = Modifier.weight(1f)) { Text("Тек.=Т3", fontSize = 10.5.sp, color = TextPrimary) }
                OutlinedButton(onClick = { oilTMv3Input = rawSnapshot.otMv.toString() }, modifier = Modifier.weight(1f)) { Text("Тек.=Т4", fontSize = 10.5.sp, color = LuazAmber) }
            }
        }

        // 5. Вольтметр и Топливный бак (4 точки 0 / 33 / 66 / 100% + сглаживание плеска)
        SubBlockHeader("5. Вольтметр и Бак (4 точки: 0%, 33%, 66%, 100%) • ${formatOneDecimal(telemetry.voltage)} В / ${telemetry.fuelPercent}%")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = vRatioInput,
                onValueChange = { vRatioInput = filterUnsignedDecimal(it) },
                label = { Text("Делитель В (ESP32)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = voltTrimInput,
                onValueChange = { voltTrimInput = filterSignedDecimal(it) },
                label = { Text("Поправка (±В)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(fuelMv0Input, { fuelMv0Input = it.filter(Char::isDigit) }, label = { Text("0% мВ", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(1f))
            OutlinedTextField(fuelMv1Input, { fuelMv1Input = it.filter(Char::isDigit) }, label = { Text("33% мВ", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(1f))
            OutlinedTextField(fuelMv2Input, { fuelMv2Input = it.filter(Char::isDigit) }, label = { Text("66% мВ", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(1f))
            OutlinedTextField(fuelMv3Input, { fuelMv3Input = it.filter(Char::isDigit) }, label = { Text("100% мВ", fontSize = 9.5.sp) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = fieldCols, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = fuelTrimInput,
                onValueChange = { fuelTrimInput = filterSignedInt(it) },
                label = { Text("Поправка бака (±%)", fontSize = 10.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldCols,
                modifier = Modifier.weight(1f)
            )
            LuazDropdownField(
                label = "Анти-плеск бака",
                selectedLabel = "$fuelSmoothSec с",
                options = smoothSecOptions,
                onSelect = { fuelSmoothSec = it },
                modifier = Modifier.weight(1.2f),
                anchorTestTag = "dropdown_fuel_smooth"
            )
        }
        if (rawSnapshot != null && rawSnapshot.fMv > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { fuelMv0Input = rawSnapshot.fMv.toString() }, modifier = Modifier.weight(1f)) { Text("Тек.=0%", fontSize = 10.sp, color = TextPrimary) }
                OutlinedButton(onClick = { fuelMv1Input = rawSnapshot.fMv.toString() }, modifier = Modifier.weight(1f)) { Text("Тек.=33%", fontSize = 10.sp, color = TextPrimary) }
                OutlinedButton(onClick = { fuelMv2Input = rawSnapshot.fMv.toString() }, modifier = Modifier.weight(1f)) { Text("Тек.=66%", fontSize = 10.sp, color = TextPrimary) }
                OutlinedButton(onClick = { fuelMv3Input = rawSnapshot.fMv.toString() }, modifier = Modifier.weight(1f)) { Text("Тек.=100%", fontSize = 10.sp, color = LuazAmber) }
            }
        }
    }
}

@Composable
private fun SubBlockHeader(title: String) {
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = title,
        fontFamily = Exo2FontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        color = TextMuted
    )
    Spacer(modifier = Modifier.height(4.dp))
}

private fun filterUnsignedDecimal(raw: String): String =
    raw.replace(',', '.').filter { it.isDigit() || it == '.' }

private fun filterSignedDecimal(raw: String): String =
    raw.replace(',', '.').filterIndexed { idx, ch -> ch.isDigit() || ch == '.' || (ch == '-' && idx == 0) }

private fun filterSignedInt(raw: String): String =
    raw.filterIndexed { idx, ch -> ch.isDigit() || (ch == '-' && idx == 0) }

private fun parseFloatInput(raw: String, fallback: Float): Float =
    raw.replace(',', '.').toFloatOrNull() ?: fallback

private fun parseSignedFloatInput(raw: String, fallback: Float): Float =
    raw.replace(',', '.').toFloatOrNull() ?: fallback

private fun parseSignedIntInput(raw: String, fallback: Int): Int =
    raw.toIntOrNull() ?: fallback
