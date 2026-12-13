package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.model.Esp32RawTelemetry
import com.example.model.SteeringAction
import com.example.model.VehicleTelemetry
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private fun buildDiscreteInputLabels(settings: DashboardSettings): List<String> {
    val p = settings.esp32Pins
    return listOf(
        "Задний мост (GPIO ${p.pinRear})",
        "Блокировка дифф. (GPIO ${p.pinLock})",
        "Пониженная L (GPIO ${p.pinLow})",
        "Тормоз / Ручник (GPIO ${p.pinBrake})",
        "Поворот Лев. (GPIO ${p.pinTurnL})",
        "Поворот Прав. (GPIO ${p.pinTurnR})",
        "Аварийка (GPIO ${p.pinHaz})",
        "Задний ход R (GPIO ${p.pinReverse})"
    )
}

@Composable
fun SteeringButtonsCategoryScreen(
    telemetry: VehicleTelemetry,
    settings: DashboardSettings,
    rawSnapshot: Esp32RawTelemetry?,
    calStatus: String?,
    calBusy: Boolean,
    onReadFromEsp32: () -> Unit,
    onSetButtonAction: (Int, SteeringAction) -> Unit,
    onTriggerSteeringButton: (Int) -> Unit,
    onSaveButtonsAndInvMask: (chList: List<Int>, mvList: List<Int>, invMask: Int) -> Unit
) {
    val chList = remember(settings.esp32BtnCh) {
        mutableStateListOf<Int>().apply {
            for (i in 0 until 6) add((settings.esp32BtnCh.getOrNull(i) ?: (if (i < 3) 1 else 2)).coerceIn(1, 2))
        }
    }
    val mvInputs = remember(settings.esp32BtnMv) {
        mutableStateListOf<String>().apply {
            for (i in 0 until 6) add((settings.esp32BtnMv.getOrNull(i) ?: 500).toString())
        }
    }
    var invMask by remember(settings.esp32InvMask) { mutableIntStateOf(settings.esp32InvMask.coerceIn(0, 255)) }
    val p = settings.esp32Pins
    val discreteInputLabels = remember(p) { buildDiscreteInputLabels(settings) }

    LuazSectionCard(title = "ПОДРУЛЕВЫЕ КНОПКИ (6 КНОПОК + ОБУЧЕНИЕ МВ С ESP32)") {
        Text(
            text = "KEY1 = GPIO ${p.pinKey1}, KEY2 = GPIO ${p.pinKey2}, GND. Нажмите нужную кнопку на руле и тапните «Захват мВ», затем запишите в ESP32.",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(ClusterBg)
                .border(1.dp, LuazAmber.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (rawSnapshot != null) {
                    "KEY1: ${rawSnapshot.k1Mv} мВ  |  KEY2: ${rawSnapshot.k2Mv} мВ"
                } else {
                    "KEY1 / KEY2: ожидание /api/raw от ESP32..."
                },
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (rawSnapshot != null) LuazAmber else TextMuted,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onReadFromEsp32,
                enabled = !calBusy,
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Опрос", fontSize = 10.5.sp, color = TextPrimary)
            }
        }

        if (calStatus != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(calStatus, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = LuazGreen)
        }

        if (telemetry.buttonEventSeq > 0L) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Последнее нажатие ESP32: Кнопка ${telemetry.lastButtonId} (событий: ${telemetry.buttonEventSeq})",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = LuazGreen
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (idx in 0 until 6) {
                val btnId = idx + 1
                val action = settings.actionForButton(btnId)
                val line = chList[idx]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ClusterBg)
                        .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                        .padding(8.dp)
                        .testTag("steering_btn_row_$btnId"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "КНОПКА $btnId",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = LuazAmber
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (rawSnapshot != null) {
                                OutlinedButton(
                                    onClick = {
                                        val k1 = rawSnapshot.k1Mv
                                        val k2 = rawSnapshot.k2Mv
                                        // Automatically pick the pressed line if obvious, else use selected line
                                        val chosenLine = when {
                                            k1 < 3050 && k2 >= 3050 -> 1
                                            k2 < 3050 && k1 >= 3050 -> 2
                                            else -> chList[idx]
                                        }
                                        chList[idx] = chosenLine
                                        mvInputs[idx] = (if (chosenLine == 1) k1 else k2).toString()
                                    },
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Захват мВ", fontSize = 10.sp, color = LuazAmber)
                                }
                            }
                            OutlinedButton(
                                onClick = { onTriggerSteeringButton(btnId) },
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("steering_btn_test_$btnId")
                            ) {
                                Text("Тест", fontSize = 10.sp, color = TextPrimary)
                            }
                        }
                    }

                    LuazDropdownField(
                        label = "Действие кнопки $btnId",
                        selectedLabel = action.label,
                        options = SteeringAction.entries.map { it to it.label },
                        onSelect = { onSetButtonAction(btnId, it) },
                        anchorTestTag = "dropdown_btn_action_$btnId"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LuazDropdownField(
                            label = "Вход ESP32",
                            selectedLabel = if (line == 1) "KEY1 (GPIO${p.pinKey1})" else "KEY2 (GPIO${p.pinKey2})",
                            options = listOf(1 to "KEY1 (GPIO${p.pinKey1})", 2 to "KEY2 (GPIO${p.pinKey2})"),
                            onSelect = { chList[idx] = it },
                            modifier = Modifier.weight(1.1f)
                        )
                        OutlinedTextField(
                            value = mvInputs[idx],
                            onValueChange = { mvInputs[idx] = it.filter(Char::isDigit) },
                            label = { Text("Порог мВ", fontSize = 10.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = luazOutlinedFieldColors(),
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            }
        }
    }

    // 8 Discrete Inputs Polarity Configuration (invMask)
    LuazSectionCard(title = "ПОЛЯРНОСТЬ 8 ДИСКРЕТНЫХ ВХОДОВ ESP32 (INVMASK)") {
        Text(
            text = "Выберите для каждого входа, каким уровнем сигнала он включается: замыканием на массу (LOW) или подачей +12В через оптопару/делитель (HIGH).",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            discreteInputLabels.forEachIndexed { bit, label ->
                val isInvertedLow = ((invMask shr bit) and 1) == 1
                val rawState = rawSnapshot?.let { ((it.digRawMask shr bit) and 1) == 1 }
                val logicalActive = rawSnapshot?.let {
                    when (bit) {
                        0 -> it.digRear
                        1 -> it.digLock
                        2 -> it.digLow
                        3 -> it.digBrake
                        4 -> it.digTurnL
                        5 -> it.digTurnR
                        6 -> it.digHaz
                        else -> it.digRev
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ClusterBg)
                        .border(1.dp, ClusterBezel, RoundedCornerShape(9.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when (logicalActive) {
                                    true -> LuazGreen
                                    false -> TextMuted.copy(alpha = 0.4f)
                                    null -> TextMuted.copy(alpha = 0.2f)
                                }
                            )
                    )
                    Column(modifier = Modifier.weight(1.1f)) {
                        Text(label, fontFamily = Exo2FontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text(
                            text = if (rawSnapshot != null) {
                                "Сырой пин: ${if (rawState == true) "1" else "0"} • Итог: ${if (logicalActive == true) "ВКЛ" else "ВЫКЛ"}"
                            } else {
                                "Ожидание /api/raw..."
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            color = TextMuted
                        )
                    }
                    LuazDropdownField(
                        label = "Активный уровень",
                        selectedLabel = if (isInvertedLow) "LOW (масса)" else "HIGH (+сигнал)",
                        options = listOf(
                            true to "LOW (масса)",
                            false to "HIGH (+сигнал)"
                        ),
                        onSelect = { wantLow ->
                            invMask = if (wantLow) (invMask or (1 shl bit)) else (invMask and (1 shl bit).inv())
                        },
                        modifier = Modifier.weight(0.95f),
                        anchorTestTag = "dropdown_invmask_$bit"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                val parsedMvs = (0 until 6).map { i ->
                    (mvInputs[i].toIntOrNull() ?: (settings.esp32BtnMv.getOrNull(i) ?: 500)).coerceIn(0, 3300)
                }
                onSaveButtonsAndInvMask(chList.toList(), parsedMvs, invMask)
            },
            enabled = !calBusy,
            colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_buttons_invmask_button")
        ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Записать кнопки и входы в ESP32", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
