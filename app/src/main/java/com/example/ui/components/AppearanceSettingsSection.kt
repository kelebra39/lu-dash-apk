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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.connectivity.PhoneSensorData
import com.example.model.AppOrientationMode
import com.example.model.BrightnessMode
import com.example.model.BrightnessOutput
import com.example.model.DashboardLayoutMode
import com.example.model.DashboardSettings
import com.example.model.DoubleTapAction
import com.example.model.IgnitionPowerMode
import com.example.model.MainClusterTheme
import com.example.model.NightDimmerLevel
import com.example.model.PerformanceProfile
import com.example.model.TripAutoPopupMode
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val minNightPctOptions = listOf(5, 10, 15, 18, 25, 35, 45, 60)
private val maxDayPctOptions = listOf(50, 65, 80, 90, 95, 100)
private val darkLuxThresholdOptions = listOf(5, 15, 30, 45, 75, 120, 200, 350)
private val splashDurationOptions = listOf(
    0 to "Выкл (0 сек)",
    3 to "3 сек",
    5 to "5 сек",
    6 to "6 сек",
    7 to "7 сек",
    8 to "8 сек",
    10 to "10 сек"
)

@Composable
fun AppearanceCategoryScreen(
    settings: DashboardSettings,
    phoneSensors: PhoneSensorData,
    brightnessOutput: BrightnessOutput,
    onSetMainClusterTheme: (MainClusterTheme) -> Unit,
    onSetDoubleTapAction: (DoubleTapAction) -> Unit,
    onSetOrientationMode: (AppOrientationMode) -> Unit,
    onSetLayoutMode: (DashboardLayoutMode) -> Unit,
    onSetHideSystemBars: (Boolean) -> Unit,
    onSetBrightnessMode: (BrightnessMode) -> Unit,
    onSetNightDimmerLevel: (NightDimmerLevel) -> Unit,
    onSetBrightnessBounds: (Int, Int, Int) -> Unit,
    onSetPerformanceProfile: (PerformanceProfile) -> Unit,
    onSetIgnitionPowerMode: (IgnitionPowerMode) -> Unit,
    onSetTripAutoPopupMode: (TripAutoPopupMode) -> Unit,
    onSetSplashDurationSec: (Int) -> Unit = {}
) {
    // 1. Тема и раскладка экранов
    LuazSectionCard(title = "ВИД ПРИБОРКИ И РАСКЛАДКА") {
        LuazDropdownField(
            label = "Стиль главной приборной панели",
            selectedLabel = settings.mainClusterTheme.label,
            options = MainClusterTheme.entries.map { it to it.label },
            onSelect = onSetMainClusterTheme,
            anchorTestTag = "dropdown_main_theme"
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuazDropdownField(
                label = "Режим экрана",
                selectedLabel = settings.layoutMode.label,
                options = DashboardLayoutMode.entries.map { it to it.label },
                onSelect = onSetLayoutMode,
                modifier = Modifier.weight(1f),
                anchorTestTag = "dropdown_layout_mode"
            )
            LuazYesNoDropdown(
                label = "Скрывать системные кнопки",
                value = settings.hideSystemBars,
                yesLabel = "Да (полный экран)",
                noLabel = "Нет (показать)",
                onValueChange = onSetHideSystemBars,
                modifier = Modifier.weight(1f),
                anchorTestTag = "dropdown_hide_bars"
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuazDropdownField(
                label = "Двойной тап по экрану",
                selectedLabel = settings.doubleTapAction.label,
                options = DoubleTapAction.entries.map { it to it.label },
                onSelect = onSetDoubleTapAction,
                modifier = Modifier.weight(1.3f),
                anchorTestTag = "dropdown_double_tap"
            )
            LuazDropdownField(
                label = "Ориентация (3× тап)",
                selectedLabel = settings.orientationMode.label,
                options = AppOrientationMode.entries.map { it to it.label },
                onSelect = onSetOrientationMode,
                modifier = Modifier.weight(0.9f),
                anchorTestTag = "dropdown_orientation"
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuazDropdownField(
                label = "Заставка (логотип) при запуске",
                selectedLabel = splashDurationOptions.firstOrNull { it.first == settings.splashDurationSec }?.second
                    ?: "${settings.splashDurationSec} сек",
                options = splashDurationOptions,
                onSelect = onSetSplashDurationSec,
                modifier = Modifier.weight(1f),
                anchorTestTag = "dropdown_splash_duration"
            )
            LuazDropdownField(
                label = "Профиль графики (Nexus 7 2012)",
                selectedLabel = settings.performanceProfile.label,
                options = PerformanceProfile.entries.map { it to it.label },
                onSelect = onSetPerformanceProfile,
                modifier = Modifier.weight(1.25f),
                anchorTestTag = "dropdown_perf_profile"
            )
        }
    }

    // 2. Датчик освещённости и День/Ночь (без звуков/голосовых оповещений)
    LuazSectionCard(title = "ЯРКОСТЬ, ДАТЧИК СВЕТА И НОЧНОЙ РЕЖИМ") {
        // Live Light Sensor Debug Readout
        val sensorStateColor = if (phoneSensors.hasLightSensor) LuazGreen else TextMuted
        val brightText = if (brightnessOutput.percentDisplay < 0) {
            "Системная авто"
        } else {
            "${brightnessOutput.percentDisplay}%"
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ClusterBg)
                .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("light_sensor_debug_box"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Brightness6, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (phoneSensors.hasLightSensor) {
                        "Отладка датчика света: ${phoneSensors.lux.roundToInt()} люкс • Яркость: $brightText"
                    } else {
                        "Датчик освещённости не обнаружен (авто по часам) • Яркость: $brightText"
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    color = TextPrimary
                )
                Text(
                    text = "Состояние: ${if (brightnessOutput.isNightActive) "НОЧЬ (приглушено)" else "ДЕНЬ (ярко)"} • Порог темноты: ≤ ${settings.darkLuxThreshold} люкс",
                    fontFamily = Exo2FontFamily,
                    fontSize = 10.5.sp,
                    color = sensorStateColor
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuazDropdownField(
                label = "Режим яркости экрана",
                selectedLabel = settings.brightnessMode.label,
                options = BrightnessMode.entries.map { it to it.label },
                onSelect = onSetBrightnessMode,
                modifier = Modifier.weight(1f),
                anchorTestTag = "dropdown_brightness_mode"
            )
            LuazDropdownField(
                label = "Ночное затемнение панели",
                selectedLabel = settings.nightDimmerLevel.label,
                options = NightDimmerLevel.entries.map { it to it.label },
                onSelect = onSetNightDimmerLevel,
                modifier = Modifier.weight(1f),
                anchorTestTag = "dropdown_night_dimmer"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuazDropdownField(
                label = "Мин. яркость ночью",
                selectedLabel = "${settings.minNightBrightnessPct}%",
                options = minNightPctOptions.map { it to "$it%" },
                onSelect = { onSetBrightnessBounds(it, settings.maxDayBrightnessPct, settings.darkLuxThreshold) },
                modifier = Modifier.weight(1f)
            )
            LuazDropdownField(
                label = "Макс. яркость днём",
                selectedLabel = "${settings.maxDayBrightnessPct}%",
                options = maxDayPctOptions.map { it to "$it%" },
                onSelect = { onSetBrightnessBounds(settings.minNightBrightnessPct, it, settings.darkLuxThreshold) },
                modifier = Modifier.weight(1f)
            )
            LuazDropdownField(
                label = "Порог темноты (люкс)",
                selectedLabel = "${settings.darkLuxThreshold} lx",
                options = darkLuxThresholdOptions.map { it to "$it люкс" },
                onSelect = { onSetBrightnessBounds(settings.minNightBrightnessPct, settings.maxDayBrightnessPct, it) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    // 3. Питание / Зажигание и авто-показ итогов поездки
    LuazSectionCard(title = "ЗАЖИГАНИЕ, ПИТАНИЕ И ИТОГИ ПОЕЗДКИ") {
        Text(
            text = "При отключении питания 12В или связи с ESP32 планшет может автоматически гасить экран по таймеру и показывать итоги поездки (без звуковых сигналов).",
            fontFamily = Exo2FontFamily,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LuazDropdownField(
                label = "Удержание экрана по питанию/ESP32",
                selectedLabel = settings.ignitionPowerMode.label,
                options = IgnitionPowerMode.entries.map { it to it.label },
                onSelect = onSetIgnitionPowerMode,
                modifier = Modifier.weight(1f),
                anchorTestTag = "dropdown_ignition_power"
            )
            LuazDropdownField(
                label = "Автопоказ итогов поездки",
                selectedLabel = settings.tripAutoPopupMode.label,
                options = TripAutoPopupMode.entries.map { it to it.label },
                onSelect = onSetTripAutoPopupMode,
                modifier = Modifier.weight(1f),
                anchorTestTag = "dropdown_trip_autopopup"
            )
        }
    }
}
