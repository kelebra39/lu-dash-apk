package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Esp32SketchBuilder
import com.example.model.DashboardSettings
import com.example.model.Esp32PinConfig
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun Esp32SketchTab(
    settings: DashboardSettings,
    onSaveEsp32Pins: (Esp32PinConfig) -> Unit
) {
    val context = LocalContext.current
    var draftPins by remember(settings.esp32Pins) { mutableStateOf(settings.esp32Pins) }
    var previewMode by remember { mutableIntStateOf(0) } // 0 = .ino sketch, 1 = wiring pinout

    val baseTemplate = remember {
        runCatching {
            context.assets.open("esp32/luaz969m_esp32_telemetry.ino").bufferedReader().use { it.readText() }
        }.getOrElse { "// Не удалось загрузить шаблон скетча из assets" }
    }

    val pinWarnings = remember(draftPins) { Esp32SketchBuilder.validatePins(draftPins) }
    val previewSettings = remember(settings, draftPins) { settings.copy(esp32Pins = draftPins) }
    val customizedSketch = remember(baseTemplate, previewSettings) {
        Esp32SketchBuilder.buildCustomizedSketch(baseTemplate, previewSettings)
    }

    LuazSectionCard(title = "ПИНЫ GPIO И НАСТРОЙКА СКЕТЧА (.INO)") {
        Text(
            text = "Измените пины GPIO под вашу плату ESP32 — все изменения сразу подставятся в скетч ниже вместе с калибровкой, точкой доступа Wi-Fi и именем BLE.",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))

        PinGroupTitle("Аналоговые входы (ADC1: 32–36, 39) и подрулевые кнопки")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PinNumberField("KEY1", draftPins.pinKey1, { draftPins = draftPins.copy(pinKey1 = it) }, Modifier.weight(1f))
            PinNumberField("KEY2", draftPins.pinKey2, { draftPins = draftPins.copy(pinKey2 = it) }, Modifier.weight(1f))
            PinNumberField("Вольт", draftPins.pinVolt, { draftPins = draftPins.copy(pinVolt = it) }, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PinNumberField("Бак", draftPins.pinFuel, { draftPins = draftPins.copy(pinFuel = it) }, Modifier.weight(1f))
            PinNumberField("Давл.", draftPins.pinOilP, { draftPins = draftPins.copy(pinOilP = it) }, Modifier.weight(1f))
            PinNumberField("Темп.", draftPins.pinOilT, { draftPins = draftPins.copy(pinOilT = it) }, Modifier.weight(1f))
        }

        PinGroupTitle("Импульсные датчики и сервисные пины")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PinNumberField("Тахо", draftPins.pinRpm, { draftPins = draftPins.copy(pinRpm = it) }, Modifier.weight(1f))
            PinNumberField("Спид.", draftPins.pinSpd, { draftPins = draftPins.copy(pinSpd = it) }, Modifier.weight(1f))
            PinNumberField("Отладка", draftPins.pinDebugBtn, { draftPins = draftPins.copy(pinDebugBtn = it) }, Modifier.weight(1f))
            PinNumberField("LED", draftPins.pinLed, { draftPins = draftPins.copy(pinLed = it) }, Modifier.weight(1f))
        }

        PinGroupTitle("Концевики КПП (1–4, R, L)")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PinNumberField("1-я", draftPins.pinGear1, { draftPins = draftPins.copy(pinGear1 = it) }, Modifier.weight(1f))
            PinNumberField("2-я", draftPins.pinGear2, { draftPins = draftPins.copy(pinGear2 = it) }, Modifier.weight(1f))
            PinNumberField("3-я", draftPins.pinGear3, { draftPins = draftPins.copy(pinGear3 = it) }, Modifier.weight(1f))
            PinNumberField("4-я", draftPins.pinGear4, { draftPins = draftPins.copy(pinGear4 = it) }, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PinNumberField("Пониж. L", draftPins.pinLow, { draftPins = draftPins.copy(pinLow = it) }, Modifier.weight(1f))
            PinNumberField("Задн. R", draftPins.pinReverse, { draftPins = draftPins.copy(pinReverse = it) }, Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(2f))
        }

        PinGroupTitle("Дискретные входы трансмиссии и света")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PinNumberField("Зад.мост", draftPins.pinRear, { draftPins = draftPins.copy(pinRear = it) }, Modifier.weight(1f))
            PinNumberField("Блок.", draftPins.pinLock, { draftPins = draftPins.copy(pinLock = it) }, Modifier.weight(1f))
            PinNumberField("Тормоз", draftPins.pinBrake, { draftPins = draftPins.copy(pinBrake = it) }, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PinNumberField("Пов. Л", draftPins.pinTurnL, { draftPins = draftPins.copy(pinTurnL = it) }, Modifier.weight(1f))
            PinNumberField("Пов. П", draftPins.pinTurnR, { draftPins = draftPins.copy(pinTurnR = it) }, Modifier.weight(1f))
            PinNumberField("Авар.", draftPins.pinHaz, { draftPins = draftPins.copy(pinHaz = it) }, Modifier.weight(1f))
        }

        if (pinWarnings.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(LuazRed.copy(alpha = 0.14f))
                    .border(1.dp, LuazRed.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    .padding(8.dp)
                    .testTag("esp32_pin_warnings_box"),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = LuazRed, modifier = Modifier.size(15.dp))
                    Text("ПРОВЕРКА ПИНОВ", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, color = LuazRed)
                }
                pinWarnings.forEach { warn ->
                    Text("• $warn", fontFamily = Exo2FontFamily, fontSize = 10.5.sp, color = TextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onSaveEsp32Pins(draftPins) },
                colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("esp32_save_pins_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Сохранить пины", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { draftPins = Esp32PinConfig() },
                modifier = Modifier
                    .weight(0.9f)
                    .height(48.dp)
                    .testTag("esp32_reset_pins_button")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Сброс пинов", fontSize = 11.5.sp, color = TextPrimary)
            }
        }
    }

    LuazSectionCard(title = "ГОТОВЫЙ СКЕТЧ ESP32 (ARDUINO IDE) И РАСПИНОВКА") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = previewMode == 0,
                onClick = { previewMode = 0 },
                label = { Text("Код скетча (.ino)", fontSize = 11.5.sp) },
                modifier = Modifier.weight(1f).height(48.dp)
            )
            FilterChip(
                selected = previewMode == 1,
                onClick = { previewMode = 1 },
                label = { Text("Распиновка", fontSize = 11.5.sp) },
                modifier = Modifier.weight(1f).height(48.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("luaz969m_esp32_telemetry.ino", customizedSketch))
                    Toast.makeText(context, "Готовый скетч скопирован в буфер", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("esp32_copy_sketch_button")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Копировать скетч", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Копировать скетч", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "luaz969m_esp32_telemetry.ino")
                        putExtra(Intent.EXTRA_TEXT, customizedSketch)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Отправить скетч ESP32"))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("esp32_share_sketch_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = "Отправить скетч", tint = LuazAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Отправить (.ino)", fontSize = 11.5.sp, color = TextPrimary)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (previewMode == 0) {
            val sketchLines = remember(customizedSketch) { customizedSketch.lines() }
            val horizScroll = rememberScrollState()
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(ClusterBg)
                    .border(1.dp, ClusterBezel, RoundedCornerShape(9.dp))
                    .horizontalScroll(horizScroll)
                    .padding(10.dp)
                    .testTag("esp32_sketch_preview_box")
            ) {
                itemsIndexed(sketchLines) { idx, line ->
                    Text(
                        text = line,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = TextPrimary,
                        softWrap = false,
                        modifier = if (idx == 0) Modifier.testTag("esp32_sketch_preview_text") else Modifier
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(ClusterBg)
                    .border(1.dp, ClusterBezel, RoundedCornerShape(9.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val pinoutText = """
                    • Подрулевой (6 кнопок на GND): KEY1 = GPIO ${draftPins.pinKey1}, KEY2 = GPIO ${draftPins.pinKey2} (подтяжка 10к к +3.3В)
                    • Тахометр (PC817/Холл): GPIO ${draftPins.pinRpm} • Спидометр: GPIO ${draftPins.pinSpd}
                    • Аналоговые (0..3.3В): Вольтметр = GPIO ${draftPins.pinVolt}, Бак = GPIO ${draftPins.pinFuel}, Давл. масла = GPIO ${draftPins.pinOilP}, Темп. масла = GPIO ${draftPins.pinOilT}
                    • КПП концевики: 1 = GPIO ${draftPins.pinGear1}, 2 = GPIO ${draftPins.pinGear2}, 3 = GPIO ${draftPins.pinGear3}, 4 = GPIO ${draftPins.pinGear4}, L = GPIO ${draftPins.pinLow}, R = GPIO ${draftPins.pinReverse}
                    • Сигналы: Задний мост = GPIO ${draftPins.pinRear}, Блокировка = GPIO ${draftPins.pinLock}, Тормоз = GPIO ${draftPins.pinBrake}, Пов.Л = GPIO ${draftPins.pinTurnL}, Пов.П = GPIO ${draftPins.pinTurnR}, Аварийка = GPIO ${draftPins.pinHaz}
                    • Сервис: Кнопка /setup = GPIO ${draftPins.pinDebugBtn}, Индикатор = GPIO ${draftPins.pinLed}
                    • Wi-Fi AP по умолчанию: "${settings.esp32ApSsid}" • BLE: "${settings.esp32BleName}"
                """.trimIndent()
                Text(
                    text = pinoutText,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun PinGroupTitle(text: String) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = text,
        fontFamily = Exo2FontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        color = TextMuted
    )
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun PinNumberField(
    label: String,
    pin: Int,
    onPinChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember(pin) { mutableStateOf(pin.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val filtered = raw.filter(Char::isDigit).take(2)
            text = filtered
            val parsed = filtered.toIntOrNull()
            if (parsed != null && parsed in 0..39) {
                onPinChange(parsed)
            }
        },
        label = { Text(label, fontSize = 9.5.sp, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = luazOutlinedFieldColors(),
        modifier = modifier
    )
}
