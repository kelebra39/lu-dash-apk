package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.connectivity.MapAppEntry
import com.example.connectivity.MapAppHelper
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AddMapOrAppDialog(
    onDismiss: () -> Unit,
    onAddEntry: (MapAppEntry) -> Unit
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var urlName by remember { mutableStateOf("") }
    var urlValue by remember { mutableStateOf("https://") }

    val allApps = remember { MapAppHelper.listAllLaunchableApps(context) }
    val filteredApps = remember(search, allApps) {
        if (search.isBlank()) allApps
        else allApps.filter {
            it.label.contains(search, ignoreCase = true) ||
                (it.packageName?.contains(search, ignoreCase = true) == true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClusterSurface,
        title = {
            Text(
                text = "Добавить карту или приложение",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = LuazAmber
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        label = { Text("Из приложений", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        label = { Text("Веб-карта URL", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (tabIndex == 0) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Поиск (Google, Яндекс, 2ГИС...)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuazAmber,
                            unfocusedBorderColor = ClusterBezel,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredApps, key = { it.id }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ClusterBg)
                                    .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                                    .clickable { onAddEntry(app) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                    Text(app.packageName ?: "", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = TextMuted)
                                }
                                Text("+ ДОБ.", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LuazAmber)
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = urlName,
                        onValueChange = { urlName = it },
                        label = { Text("Название (например, Nakarte.me)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuazAmber,
                            unfocusedBorderColor = ClusterBezel,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = urlValue,
                        onValueChange = { urlValue = it },
                        label = { Text("URL карты (https://...)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuazAmber,
                            unfocusedBorderColor = ClusterBezel,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (tabIndex == 1) {
                TextButton(
                    onClick = {
                        val cleanUrl = urlValue.trim()
                        if (cleanUrl.startsWith("http")) {
                            val title = urlName.trim().ifEmpty { cleanUrl.removePrefix("https://").removePrefix("http://").substringBefore("/") }
                            onAddEntry(
                                MapAppEntry(
                                    id = "web:${cleanUrl.hashCode()}",
                                    label = title,
                                    webUrl = cleanUrl
                                )
                            )
                        }
                    }
                ) {
                    Text("Добавить", color = LuazAmber, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть", color = TextSecondary)
            }
        }
    )
}

@Composable
fun Esp32ProtocolDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    val sketchCode = remember {
        runCatching {
            context.assets.open("esp32/luaz969m_esp32_telemetry.ino").bufferedReader().use { it.readText() }
        }.getOrElse { "// Не удалось загрузить скетч из assets" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClusterSurface,
        title = {
            Text(
                text = "Прошивка ESP32 и распиновка",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = LuazAmber
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        label = { Text("Распиновка", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        label = { Text("Скетч (.ino)", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (tabIndex == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = """
                                • GPIO 34 — Тахометр (датчик Холла через оптопару PC817, по умолчанию 4 имп/об).
                                • GPIO 35 — Спидометр (датчик 6 имп/об, подтяжка 10к к 3.3В; тарируется по GPS).
                                • GPIO 36 (VP) — Вольтметр (делитель R1=47к к +12В, R2=10к к GND).
                                • GPIO 39 (VN) — Топливо (делитель/подтяжка ДУТ в 0..3.3В).
                                • GPIO 32 — Давление масла (делитель 0..3.3В).
                                • GPIO 33 — Температура масла (делитель NTC/ТМ100 в 0..3.3В).
                                • GPIO 25..18 — Вкл/Выкл: 25=Мост, 26=Блок., 27=Пониж., 14=Тормоз, 13=Лев., 16=Прав., 17=Авар., 18=Задн.ход.
                                • GPIO 4 — Кнопка/перемычка ОТЛАДКИ на GND! Включает Web-портал калибровки http://192.168.4.1/setup (живые мВ/Гц, тарировка, симулятор, запись во Flash).
                            """.trimIndent(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            color = TextPrimary
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClusterBg)
                            .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(8.dp)
                    ) {
                        Text(
                            text = sketchCode,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            color = TextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("luaz969m_esp32_telemetry.ino", sketchCode))
                        Toast.makeText(context, "Код ESP32 скопирован в буфер", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Копировать", tint = LuazAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Копировать", color = LuazAmber, fontSize = 12.sp)
                }
                TextButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "luaz969m_esp32_telemetry.ino")
                            putExtra(Intent.EXTRA_TEXT, sketchCode)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Отправить скетч ESP32"))
                        }
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Поделиться", tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Отправить", color = TextPrimary, fontSize = 12.sp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть", color = TextSecondary)
            }
        }
    )
}
