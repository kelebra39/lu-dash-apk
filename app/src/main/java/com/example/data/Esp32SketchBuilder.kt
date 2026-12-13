package com.example.data

import com.example.model.DashboardSettings
import com.example.model.Esp32PinConfig
import java.util.Locale

object Esp32SketchBuilder {

    private val adc1OnlyPins = setOf(32, 33, 34, 35, 36, 39)
    private val inputOnlyPins = setOf(34, 35, 36, 39)
    private val flashReservedPins = setOf(6, 7, 8, 9, 10, 11)

    fun validatePins(pins: Esp32PinConfig): List<String> {
        val warnings = mutableListOf<String>()
        val namedPins = listOf(
            "KEY1" to pins.pinKey1,
            "KEY2" to pins.pinKey2,
            "Тахометр" to pins.pinRpm,
            "Спидометр" to pins.pinSpd,
            "Вольтметр" to pins.pinVolt,
            "Бак" to pins.pinFuel,
            "Давл. масла" to pins.pinOilP,
            "Темп. масла" to pins.pinOilT,
            "Задний мост" to pins.pinRear,
            "Блокировка" to pins.pinLock,
            "Пониж. L" to pins.pinLow,
            "Тормоз" to pins.pinBrake,
            "Поворот Л" to pins.pinTurnL,
            "Поворот П" to pins.pinTurnR,
            "Аварийка" to pins.pinHaz,
            "Задний ход R" to pins.pinReverse,
            "Передача 1" to pins.pinGear1,
            "Передача 2" to pins.pinGear2,
            "Передача 3" to pins.pinGear3,
            "Передача 4" to pins.pinGear4,
            "Кнопка отл." to pins.pinDebugBtn,
            "Светодиод" to pins.pinLed
        )

        namedPins.groupBy { it.second }.forEach { (gpio, entries) ->
            if (entries.size > 1) {
                warnings += "GPIO $gpio назначен дважды: ${entries.joinToString(", ") { it.first }}"
            }
            if (gpio in flashReservedPins) {
                warnings += "GPIO $gpio занят внутренней Flash-памятью ESP32 (${entries.first().first})!"
            }
        }

        listOf(
            "KEY1" to pins.pinKey1,
            "KEY2" to pins.pinKey2,
            "Вольтметр" to pins.pinVolt,
            "Бак" to pins.pinFuel,
            "Давл. масла" to pins.pinOilP,
            "Темп. масла" to pins.pinOilT
        ).forEach { (label, gpio) ->
            if (gpio !in adc1OnlyPins) {
                warnings += "$label (GPIO $gpio): для аналогового входа при работе Wi-Fi используйте ADC1 (32–36, 39)"
            }
        }

        namedPins.drop(8).filter { it.first != "Светодиод" }.forEach { (label, gpio) ->
            if (gpio in inputOnlyPins) {
                warnings += "$label (GPIO $gpio): на GPIO 34–39 нет внутренней подтяжки INPUT_PULLUP (нужен внешний резистор 10 кОм к 3.3 В)"
            }
        }

        if (pins.pinLed in inputOnlyPins) {
            warnings += "Светодиод (GPIO ${pins.pinLed}): пины 34–39 работают только на вход!"
        }
        return warnings
    }

    fun buildCustomizedSketch(baseTemplate: String, settings: DashboardSettings): String {
        val p = settings.esp32Pins
        var out = baseTemplate

        fun replaceDefine(name: String, value: String) {
            val regex = Regex("""(?m)^#define\s+$name\s+.*$""")
            out = regex.replace(out) { "#define $name $value" }
        }

        fun escapeCString(s: String): String = s
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")

        replaceDefine("PIN_KEY1", "${p.pinKey1}  // ADC1: провод 1 подрулевого")
        replaceDefine("PIN_KEY2", "${p.pinKey2}  // ADC1: провод 2 подрулевого")
        replaceDefine("PIN_RPM", "${p.pinRpm}  // Прерывание тахометра")
        replaceDefine("PIN_SPD", "${p.pinSpd}  // Прерывание спидометра")
        replaceDefine("PIN_ADC_VOLT", "${p.pinVolt}")
        replaceDefine("PIN_ADC_FUEL", "${p.pinFuel}")
        replaceDefine("PIN_ADC_OIL_P", "${p.pinOilP}")
        replaceDefine("PIN_ADC_OIL_T", "${p.pinOilT}")
        replaceDefine("PIN_REAR", "${p.pinRear}")
        replaceDefine("PIN_LOCK", "${p.pinLock}")
        replaceDefine("PIN_LOW", "${p.pinLow}  // Понижающая (L)")
        replaceDefine("PIN_BRAKE", "${p.pinBrake}  // Тормоз / ручник")
        replaceDefine("PIN_TURN_L", "${p.pinTurnL}")
        replaceDefine("PIN_TURN_R", "${p.pinTurnR}")
        replaceDefine("PIN_HAZ", "${p.pinHaz}")
        replaceDefine("PIN_REVERSE", "${p.pinReverse}  // Задняя передача (R)")
        replaceDefine("PIN_GEAR_1", "${p.pinGear1}")
        replaceDefine("PIN_GEAR_2", "${p.pinGear2}")
        replaceDefine("PIN_GEAR_3", "${p.pinGear3}")
        replaceDefine("PIN_GEAR_4", "${p.pinGear4}")
        replaceDefine("PIN_DEBUG_BTN", "${p.pinDebugBtn}")
        replaceDefine("PIN_LED", "${p.pinLed}")

        replaceDefine("DEFAULT_AP_SSID", "\"${escapeCString(settings.esp32ApSsid.trim().ifEmpty { "LuAZ-969M-Dash" })}\"")
        replaceDefine("DEFAULT_AP_PASS", "\"${escapeCString(settings.esp32ApPass.trim())}\"")
        replaceDefine("DEFAULT_BLE_NAME", "\"${escapeCString(settings.esp32BleName.trim().ifEmpty { "LuAZ-969M-ESP32" })}\"")

        fun replaceConfigLine(field: String, rhs: String) {
            val regex = Regex("""(?m)^\s*([A-Za-z0-9_]+)\s+($field)\s*=\s*[^;]+;(?:.*)$""")
            out = regex.replace(out) { m -> "  ${m.groupValues[1]} ${m.groupValues[2]} = $rhs;" }
        }

        replaceConfigLine("rpmPulsesPerRev", String.format(Locale.US, "%.2ff", settings.esp32RpmPulsesPerRev))
        replaceConfigLine("spdPulsesPerRev", String.format(Locale.US, "%.2ff", settings.esp32SpdPulsesPerRev))
        replaceConfigLine("spdPulsesPerKm", "${settings.esp32SpdPulsesPerKm}.0f")
        replaceConfigLine("voltDivRatio", String.format(Locale.US, "%.2ff", settings.esp32VoltDivRatio))
        replaceConfigLine(
            "fuelMv\\[4\\]",
            "{${settings.esp32FuelMvEmpty}.0f, ${settings.esp32FuelMv33}.0f, ${settings.esp32FuelMv66}.0f, ${settings.esp32FuelMvFull}.0f}"
        )
        replaceConfigLine("oilPMvZero", "${settings.esp32OilPMvZero}.0f")
        replaceConfigLine("oilPMvMax", "${settings.esp32OilPMvMax}.0f")
        replaceConfigLine("oilPMaxBar", String.format(Locale.US, "%.1ff", settings.esp32OilPMaxBar))
        replaceConfigLine(
            "oilTMv\\[4\\]",
            "{${settings.esp32OilTMvCold}.0f, ${settings.esp32OilTMvMid1}.0f, ${settings.esp32OilTMvMid2}.0f, ${settings.esp32OilTMvHot}.0f}"
        )
        replaceConfigLine(
            "oilTDeg\\[4\\]",
            "{${settings.esp32OilTColdDeg}.0f, ${settings.esp32OilTMid1Deg}.0f, ${settings.esp32OilTMid2Deg}.0f, ${settings.esp32OilTHotDeg}.0f}"
        )
        replaceConfigLine("fuelSmoothSec", "${settings.esp32FuelSmoothSec}")
        replaceConfigLine("oilSmoothSec", "${settings.esp32OilSmoothSec}")
        replaceConfigLine("invMask", "0x${settings.esp32InvMask.coerceIn(0, 255).toString(16).uppercase(Locale.US)}")
        replaceConfigLine("gearMode", "${settings.esp32GearMode.coerceIn(0, 2)}")
        replaceConfigLine("gearInvMask", "0x${settings.esp32GearInvMask.coerceIn(0, 15).toString(16).uppercase(Locale.US)}")
        replaceConfigLine("rpmDebUs", "${settings.esp32RpmDebUs.coerceIn(200, 10_000)}")
        replaceConfigLine("spdDebUs", "${settings.esp32SpdDebUs.coerceIn(150, 10_000)}")
        replaceConfigLine("rpmMinCutoff", "${settings.esp32RpmMinCutoff.coerceIn(0, 600)}")
        replaceConfigLine("txIntervalMs", "${settings.esp32TxIntervalMs.coerceIn(50, 500)}")
        replaceConfigLine("odometerKm", String.format(Locale.US, "%.1f", settings.odometerBaseKm))
        replaceConfigLine(
            "btnCh\\[6\\]",
            "{${(0 until 6).joinToString(", ") { (settings.esp32BtnCh.getOrNull(it) ?: (if (it < 3) 1 else 2)).toString() }}}"
        )
        replaceConfigLine(
            "btnMv\\[6\\]",
            "{${(0 until 6).joinToString(", ") { (settings.esp32BtnMv.getOrNull(it) ?: 500).toString() }}}"
        )

        return out
    }
}
