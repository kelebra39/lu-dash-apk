/*
 * ЛуАЗ-969М Цифровая Приборная Панель — Прошивка ESP32
 * Поддержка: Wi-Fi AP (HTTP JSON /api/telemetry + mDNS) + Bluetooth BLE (Nordic UART)
 * Отладочный Web-портал калибровки: замыкание GPIO 4 на GND (кнопка/джампер)
 *
 * Компиляция в Arduino IDE (ESP32 Arduino Core 2.x / 3.x, доп. библиотеки НЕ требуются):
 *   Плата: ESP32 Dev Module
 *
 * === РАСПИНОВКА ДАТЧИКОВ ===
 *   GPIO 34 (input) : Тахометр (датчик Холла на трамблёре через оптопару PC817, 4 имп/об)
 *   GPIO 35 (input) : Спидометр (датчик скорости, 6 имп/об, подтяжка 10к к 3.3В)
 *   GPIO 36 (VP/ADC): Вольтметр бортсети (делитель R1=47к к +12В, R2=10к к GND -> 0..18.8В)
 *   GPIO 39 (VN/ADC): Уровень топлива (делитель/подтяжка с ДУТ в 0..3.3В)
 *   GPIO 32 (ADC)   : Давление масла (делитель датчика давления в 0..3.3В)
 *   GPIO 33 (ADC)   : Температура масла (делитель NTC/ТМ100 в 0..3.3В)
 *   GPIO 25..18     : Дискретные входы через оптопары/делители (акт. LOW или HIGH в меню):
 *     GPIO 25 - Задний мост (rear)
 *     GPIO 26 - Блокировка дифф. (lock)
 *     GPIO 27 - Понижающая / раздатка (low)
 *     GPIO 14 - Стоп / ручник (brake)
 *     GPIO 13 - Поворот левый (turnL)
 *     GPIO 16 - Поворот правый (turnR)
 *     GPIO 17 - Аварийка (haz)
 *     GPIO 18 - Задний ход (передача "R")
 *   GPIO 4  (BTN)   : Пин отладки (INPUT_PULLUP). Нажатие / перемычка на GND включает
 *                     отладочный Web-сервер калибровки http://192.168.4.1/setup
 *   GPIO 2  (LED)   : Встроенный светодиод (быстро мигает в режиме отладки)
 */

#include <WiFi.h>
#include <WebServer.h>
#include <ESPmDNS.h>
#include <Preferences.h>
#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>

// -------- Пины подключения --------
#define PIN_RPM       34
#define PIN_SPD       35
#define PIN_ADC_VOLT  36
#define PIN_ADC_FUEL  39
#define PIN_ADC_OIL_P 32
#define PIN_ADC_OIL_T 33

#define PIN_REAR      25
#define PIN_LOCK      26
#define PIN_LOW       27
#define PIN_BRAKE     14
#define PIN_TURN_L    13
#define PIN_TURN_R    16
#define PIN_HAZ       17
#define PIN_REVERSE   18

#define PIN_DEBUG_BTN  4
#define PIN_LED        2

// -------- Wi-Fi и BLE параметры --------
static const char* AP_SSID = "LuAZ-969M-Dash";
static const char* AP_PASS = "12345678";

#define BLE_SERVICE_UUID "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"
#define BLE_CHAR_RX_UUID "6E400002-B5A3-F393-E0A9-E50E24DCCA9E"
#define BLE_CHAR_TX_UUID "6E400003-B5A3-F393-E0A9-E50E24DCCA9E"

WebServer server(80);
Preferences prefs;

BLECharacteristic* bleTxChar = nullptr;
bool bleClientConnected = false;

// -------- Счётчики прерываний --------
volatile uint32_t rpmPulses = 0;
volatile uint32_t spdPulses = 0;
volatile uint32_t lastRpmUs = 0;
volatile uint32_t lastSpdUs = 0;
volatile uint32_t totalSpdPulses = 0;

void IRAM_ATTR isrRpm() {
  uint32_t now = micros();
  if (now - lastRpmUs > 1200) { // антидребезг 1.2 мс (до 12000 об/мин при 4 имп/об)
    rpmPulses++;
    lastRpmUs = now;
  }
}

void IRAM_ATTR isrSpd() {
  uint32_t now = micros();
  if (now - lastSpdUs > 800) {
    spdPulses++;
    totalSpdPulses++;
    lastSpdUs = now;
  }
}

// -------- Калибровочные настройки (сохраняются в NVS) --------
struct Config {
  float rpmPulsesPerRev = 4.0f;   // 4 импульса на 1 оборот (трамблёр/Холл)
  float spdPulsesPerRev = 6.0f;   // 6 импульсов на 1 оборот датчика скорости
  float spdPulsesPerKm  = 6000.0f;// Итого импульсов на 1 км (тарируется по GPS)
  float voltDivRatio    = 5.70f;  // Делитель R1=47k, R2=10k -> 5.70
  float fuelMvEmpty     = 2600.0f;// мВ на пустом баке (0%)
  float fuelMvFull      = 450.0f; // мВ на полном баке (100%)
  float oilPMvZero      = 400.0f; // мВ при 0.0 бар
  float oilPMvMax       = 2900.0f;// мВ при oilPMaxBar
  float oilPMaxBar      = 6.0f;   // Верх шкалы давления
  float oilTMvCold      = 2700.0f;// мВ при oilTColdDeg
  float oilTColdDeg     = 20.0f;
  float oilTMvHot       = 750.0f; // мВ при oilTHotDeg
  float oilTHotDeg      = 100.0f;
  uint8_t invMask       = 0xFF;   // По умолчанию активный LOW (через оптопару на GND)
  double odometerKm     = 12345.6;
} cfg;

// -------- Текущие сырые и расчётные значения --------
uint32_t rawVoltMv = 0, rawFuelMv = 0, rawOilPMv = 0, rawOilTMv = 0;
float rpmHz = 0.0f, spdHz = 0.0f;

int   curSpeedKmh = 0;
int   curRpm = 0;
String curGear = "N";
float curVolt = 0.0f;
int   curFuel = 0;
float curOilP = 0.0f;
int   curOilT = 20;
bool  curRear = false, curLock = false, curLow = false, curBrake = false;
bool  curTurnL = false, curTurnR = false, curHaz = false;

// -------- Режим отладки и симуляции --------
bool debugMode = false;
bool lastDebugBtnState = HIGH;
uint32_t lastBtnDebounceMs = 0;

bool simEnabled = false;
int   simSpd = 52;
int   simRpm = 3100;
String simGear = "3";
float simVolt = 14.1f;
int   simFuel = 64;
float simOilP = 3.5f;
int   simOilT = 89;
bool  simRear = true, simLock = false, simLow = true, simBrake = false;
bool  simTurnL = true, simTurnR = false, simHaz = false;

class BleCallbacks : public BLEServerCallbacks {
  void onConnect(BLEServer* s) override { bleClientConnected = true; }
  void onDisconnect(BLEServer* s) override {
    bleClientConnected = false;
    s->getAdvertising()->start();
  }
};

void loadConfig() {
  prefs.begin("luazdash", true);
  cfg.rpmPulsesPerRev = prefs.getFloat("rpmPpr", 4.0f);
  cfg.spdPulsesPerRev = prefs.getFloat("spdPpr", 6.0f);
  cfg.spdPulsesPerKm  = prefs.getFloat("spdPpk", 6000.0f);
  cfg.voltDivRatio    = prefs.getFloat("vRatio", 5.70f);
  cfg.fuelMvEmpty     = prefs.getFloat("fEmpty", 2600.0f);
  cfg.fuelMvFull      = prefs.getFloat("fFull",  450.0f);
  cfg.oilPMvZero      = prefs.getFloat("opZero", 400.0f);
  cfg.oilPMvMax       = prefs.getFloat("opMaxV", 2900.0f);
  cfg.oilPMaxBar      = prefs.getFloat("opMaxB", 6.0f);
  cfg.oilTMvCold      = prefs.getFloat("otColdV", 2700.0f);
  cfg.oilTColdDeg     = prefs.getFloat("otColdD", 20.0f);
  cfg.oilTMvHot       = prefs.getFloat("otHotV",  750.0f);
  cfg.oilTHotDeg      = prefs.getFloat("otHotD",  100.0f);
  cfg.invMask         = prefs.getUChar("invMask", 0xFF);
  cfg.odometerKm      = prefs.getDouble("odoKm", 12345.6);
  prefs.end();
}

void saveConfig() {
  prefs.begin("luazdash", false);
  prefs.putFloat("rpmPpr", cfg.rpmPulsesPerRev);
  prefs.putFloat("spdPpr", cfg.spdPulsesPerRev);
  prefs.putFloat("spdPpk", cfg.spdPulsesPerKm);
  prefs.putFloat("vRatio", cfg.voltDivRatio);
  prefs.putFloat("fEmpty", cfg.fuelMvEmpty);
  prefs.putFloat("fFull",  cfg.fuelMvFull);
  prefs.putFloat("opZero", cfg.oilPMvZero);
  prefs.putFloat("opMaxV", cfg.oilPMvMax);
  prefs.putFloat("opMaxB", cfg.oilPMaxBar);
  prefs.putFloat("otColdV", cfg.oilTMvCold);
  prefs.putFloat("otColdD", cfg.oilTColdDeg);
  prefs.putFloat("otHotV",  cfg.oilTMvHot);
  prefs.putFloat("otHotD",  cfg.oilTHotDeg);
  prefs.putUChar("invMask", cfg.invMask);
  prefs.putDouble("odoKm", cfg.odometerKm);
  prefs.end();
}

uint32_t readAdcMvAvg(uint8_t pin) {
  uint32_t sum = 0;
  for (int i = 0; i < 16; i++) {
    sum += analogReadMilliVolts(pin);
  }
  return sum / 16;
}

float mapLinearClamped(float x, float x1, float x2, float y1, float y2, float minY, float maxY) {
  if (fabsf(x2 - x1) < 1.0f) return y1;
  float y = y1 + (x - x1) * (y2 - y1) / (x2 - x1);
  if (y < minY) y = minY;
  if (y > maxY) y = maxY;
  return y;
}

bool readDig(uint8_t pin, uint8_t bitIdx) {
  bool raw = digitalRead(pin) == HIGH;
  bool invert = (cfg.invMask >> bitIdx) & 0x01;
  return invert ? !raw : raw;
}

String buildTelemetryJson() {
  String s = "{";
  s += "\"spd\":" + String(simEnabled ? simSpd : curSpeedKmh);
  s += ",\"rpm\":" + String(simEnabled ? simRpm : curRpm);
  s += ",\"gear\":\"" + (simEnabled ? simGear : curGear) + "\"";
  s += ",\"odo\":" + String(cfg.odometerKm, 1);
  s += ",\"volt\":" + String(simEnabled ? simVolt : curVolt, 2);
  s += ",\"fuel\":" + String(simEnabled ? simFuel : curFuel);
  s += ",\"oilP\":" + String(simEnabled ? simOilP : curOilP, 2);
  s += ",\"oilT\":" + String(simEnabled ? simOilT : curOilT);
  s += ",\"rear\":" + String((simEnabled ? simRear : curRear) ? 1 : 0);
  s += ",\"lock\":" + String((simEnabled ? simLock : curLock) ? 1 : 0);
  s += ",\"low\":" + String((simEnabled ? simLow : curLow) ? 1 : 0);
  s += ",\"brake\":" + String((simEnabled ? simBrake : curBrake) ? 1 : 0);
  s += ",\"turnL\":" + String((simEnabled ? simTurnL : curTurnL) ? 1 : 0);
  s += ",\"turnR\":" + String((simEnabled ? simTurnR : curTurnR) ? 1 : 0);
  s += ",\"haz\":" + String((simEnabled ? simHaz : curHaz) ? 1 : 0);
  s += ",\"dbg\":" + String(debugMode ? 1 : 0);
  s += "}";
  return s;
}

String buildRawJson() {
  String s = "{";
  s += "\"vMv\":" + String(rawVoltMv);
  s += ",\"fMv\":" + String(rawFuelMv);
  s += ",\"opMv\":" + String(rawOilPMv);
  s += ",\"otMv\":" + String(rawOilTMv);
  s += ",\"rpmHz\":" + String(rpmHz, 1);
  s += ",\"spdHz\":" + String(spdHz, 1);
  s += ",\"spd\":" + String(curSpeedKmh);
  s += ",\"rpm\":" + String(curRpm);
  s += ",\"volt\":" + String(curVolt, 2);
  s += ",\"fuel\":" + String(curFuel);
  s += ",\"oilP\":" + String(curOilP, 2);
  s += ",\"oilT\":" + String(curOilT);
  s += ",\"rear\":" + String(curRear ? 1 : 0);
  s += ",\"lock\":" + String(curLock ? 1 : 0);
  s += ",\"low\":" + String(curLow ? 1 : 0);
  s += ",\"brake\":" + String(curBrake ? 1 : 0);
  s += ",\"turnL\":" + String(curTurnL ? 1 : 0);
  s += ",\"turnR\":" + String(curTurnR ? 1 : 0);
  s += ",\"haz\":" + String(curHaz ? 1 : 0);
  s += ",\"dbg\":" + String(debugMode ? 1 : 0);
  s += "}";
  return s;
}

// -------- HTML Отладочного Web-сервера калибровки --------
const char SETUP_HTML[] PROGMEM = R"rawliteral(
<!DOCTYPE html><html lang="ru"><head><meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>ЛуАЗ-969М ESP32 Отладка</title>
<style>
body{margin:0;padding:12px;background:#0a0b0d;color:#f3f4f6;font-family:sans-serif}
h2{color:#f5b82e;margin:0 0 10px;font-size:18px}
.card{background:#141820;border:1px solid #262c38;border-radius:10px;padding:12px;margin-bottom:10px}
.row{display:flex;justify-content:space-between;align-items:center;gap:8px;margin:6px 0;flex-wrap:wrap}
input[type=number],input[type=text]{background:#0a0b0d;color:#f3f4f6;border:1px solid #303848;border-radius:6px;padding:6px;width:95px}
button{background:#f5b82e;color:#0a0b0d;border:0;border-radius:7px;padding:7px 11px;font-weight:700;cursor:pointer}
button.sec{background:#1f2530;color:#f3f4f6;border:1px solid #303848}
.mono{font-family:monospace;color:#f5b82e;font-weight:700}
</style></head><body>
<h2>Отладка и калибровка ESP32 • ЛуАЗ-969М</h2>
<div class="card">
  <div>Режим отладки (GPIO 4): <span class="mono" id="dbgSt">--</span></div>
  <div class="row">Тахометр: <span class="mono" id="rLive">--</span></div>
  <div class="row">Спидометр: <span class="mono" id="sLive">--</span></div>
  <div class="row">Вольтметр: <span class="mono" id="vLive">--</span></div>
  <div class="row">Топливо: <span class="mono" id="fLive">--</span></div>
  <div class="row">Давл. масла: <span class="mono" id="opLive">--</span></div>
  <div class="row">Темп. масла: <span class="mono" id="otLive">--</span></div>
  <div class="row">Входы (0/1): <span class="mono" id="digLive">--</span></div>
</div>

<form class="card" action="/api/save" method="POST">
  <h3>Тарировка импульсов и делителей</h3>
  <div class="row"><span>Тахометр (имп/об):</span><input name="rpmPpr" type="number" step="0.1" value="%RPM_PPR%"></div>
  <div class="row"><span>Спидометр (имп/об):</span><input name="spdPpr" type="number" step="0.1" value="%SPD_PPR%"></div>
  <div class="row"><span>Спидометр (имп/км):</span><input id="spdPpk" name="spdPpk" type="number" step="1" value="%SPD_PPK%"></div>
  <div class="row">
    <span>Авто-тарировка по GPS (км/ч):</span>
    <input id="gpsSpd" type="number" step="1" value="60">
    <button type="button" class="sec" onclick="calSpd()">Рассчитать имп/км</button>
  </div>
  <div class="row">
    <span>Коэфф. делителя Вольтметра:</span>
    <input id="vRatio" name="vRatio" type="number" step="0.01" value="%V_RATIO%">
    <button type="button" class="sec" onclick="calVolt()">Эталон 12.6В</button>
  </div>
  <div class="row">
    <span>Бак 0% (мВ) / 100% (мВ):</span>
    <input id="fEmpty" name="fEmpty" type="number" value="%F_EMPTY%">
    <input id="fFull" name="fFull" type="number" value="%F_FULL%">
    <button type="button" class="sec" onclick="setEl('fEmpty', last.fMv)">Тек.=0%</button>
    <button type="button" class="sec" onclick="setEl('fFull', last.fMv)">Тек.=100%</button>
  </div>
  <div class="row">
    <span>Давл. 0 бар (мВ) / 6 бар (мВ):</span>
    <input id="opZero" name="opZero" type="number" value="%OP_ZERO%">
    <input id="opMaxV" name="opMaxV" type="number" value="%OP_MAXV%">
    <button type="button" class="sec" onclick="setEl('opZero', last.opMv)">Тек.=0б</button>
  </div>
  <div class="row">
    <span>Темп. 20°C (мВ) / 100°C (мВ):</span>
    <input id="otColdV" name="otColdV" type="number" value="%OT_COLD%">
    <input id="otHotV" name="otHotV" type="number" value="%OT_HOT%">
    <button type="button" class="sec" onclick="setEl('otColdV', last.otMv)">Тек.=20°</button>
  </div>
  <div class="row"><span>Маска инверсии входов (0..255):</span><input name="invMask" type="number" min="0" max="255" value="%INV_MASK%"></div>
  <div class="row"><button type="submit">Сохранить калибровку во Flash ESP32</button></div>
</form>

<div class="card">
  <h3>Тест-симулятор сигналов (для проверки панели)</h3>
  <div class="row"><label><input type="checkbox" id="simOn" onchange="sendSim()"> Включить ручной симулятор</label></div>
  <div class="row"><span>Скорость (км/ч):</span><input type="range" id="sSpd" min="0" max="120" value="52" oninput="sendSim()"></div>
  <div class="row"><span>Обороты (об/мин):</span><input type="range" id="sRpm" min="0" max="6000" step="100" value="3100" oninput="sendSim()"></div>
  <div class="row"><span>Напряжение (В):</span><input type="range" id="sVolt" min="10" max="16" step="0.1" value="14.1" oninput="sendSim()"></div>
  <div class="row"><span>Топливо (%):</span><input type="range" id="sFuel" min="0" max="100" value="64" oninput="sendSim()"></div>
  <div class="row"><span>Давление (бар):</span><input type="range" id="sOilP" min="0" max="6" step="0.1" value="3.5" oninput="sendSim()"></div>
  <div class="row"><span>Темп. масла (°C):</span><input type="range" id="sOilT" min="20" max="130" value="89" oninput="sendSim()"></div>
  <div class="row">
    <label><input type="checkbox" id="sRear" checked onchange="sendSim()">Зад.мост</label>
    <label><input type="checkbox" id="sLock" onchange="sendSim()">Блок.</label>
    <label><input type="checkbox" id="sLow" checked onchange="sendSim()">Пониж.</label>
    <label><input type="checkbox" id="sBrake" onchange="sendSim()">Тормоз</label>
    <label><input type="checkbox" id="sTL" checked onchange="sendSim()">Лев.</label>
    <label><input type="checkbox" id="sTR" onchange="sendSim()">Прав.</label>
    <label><input type="checkbox" id="sHaz" onchange="sendSim()">Авар.</label>
  </div>
</div>

<script>
var last = {fMv:0,opMv:0,otMv:0,vMv:0,spdHz:0};
function setEl(id, v){ document.getElementById(id).value = Math.round(v); }
function calVolt(){
  var ref = parseFloat(prompt('Введите реальное напряжение по мультиметру (В):', '12.6'));
  if(ref > 0 && last.vMv > 100){
    document.getElementById('vRatio').value = (ref / (last.vMv / 1000.0)).toFixed(2);
  }
}
function calSpd(){
  var gps = parseFloat(document.getElementById('gpsSpd').value);
  if(gps > 1 && last.spdHz > 0.2){
    document.getElementById('spdPpk').value = Math.round((last.spdHz * 3600.0) / gps);
  } else { alert('Нужен сигнал скорости > 0 Гц на GPIO 35'); }
}
function sendSim(){
  var q = 'en='+(document.getElementById('simOn').checked?1:0)
    +'&spd='+document.getElementById('sSpd').value
    +'&rpm='+document.getElementById('sRpm').value
    +'&volt='+document.getElementById('sVolt').value
    +'&fuel='+document.getElementById('sFuel').value
    +'&oilP='+document.getElementById('sOilP').value
    +'&oilT='+document.getElementById('sOilT').value
    +'&rear='+(document.getElementById('sRear').checked?1:0)
    +'&lock='+(document.getElementById('sLock').checked?1:0)
    +'&low='+(document.getElementById('sLow').checked?1:0)
    +'&brake='+(document.getElementById('sBrake').checked?1:0)
    +'&turnL='+(document.getElementById('sTL').checked?1:0)
    +'&turnR='+(document.getElementById('sTR').checked?1:0)
    +'&haz='+(document.getElementById('sHaz').checked?1:0);
  var x = new XMLHttpRequest(); x.open('GET', '/api/sim?'+q, true); x.send();
}
setInterval(function(){
  var x = new XMLHttpRequest();
  x.open('GET', '/api/raw', true);
  x.onreadystatechange = function(){
    if(x.readyState===4 && x.status===200){
      last = JSON.parse(x.responseText);
      document.getElementById('dbgSt').textContent = last.dbg ? 'АКТИВЕН' : 'РАБОЧИЙ';
      document.getElementById('rLive').textContent = last.rpmHz + ' Гц -> ' + last.rpm + ' об/мин';
      document.getElementById('sLive').textContent = last.spdHz + ' Гц -> ' + last.spd + ' км/ч';
      document.getElementById('vLive').textContent = last.vMv + ' мВ -> ' + last.volt + ' В';
      document.getElementById('fLive').textContent = last.fMv + ' мВ -> ' + last.fuel + ' %';
      document.getElementById('opLive').textContent = last.opMv + ' мВ -> ' + last.oilP + ' бар';
      document.getElementById('otLive').textContent = last.otMv + ' мВ -> ' + last.oilT + ' °C';
      document.getElementById('digLive').textContent = 'Мост:'+last.rear+' Блок:'+last.lock+' Пониж:'+last.low+' Торм:'+last.brake+' Л:'+last.turnL+' П:'+last.turnR+' Авар:'+last.haz;
    }
  };
  x.send();
}, 300);
</script></body></html>
)rawliteral";

String renderSetupHtml() {
  String page = FPSTR(SETUP_HTML);
  page.replace("%RPM_PPR%", String(cfg.rpmPulsesPerRev, 1));
  page.replace("%SPD_PPR%", String(cfg.spdPulsesPerRev, 1));
  page.replace("%SPD_PPK%", String(cfg.spdPulsesPerKm, 0));
  page.replace("%V_RATIO%", String(cfg.voltDivRatio, 2));
  page.replace("%F_EMPTY%", String(cfg.fuelMvEmpty, 0));
  page.replace("%F_FULL%",  String(cfg.fuelMvFull, 0));
  page.replace("%OP_ZERO%", String(cfg.oilPMvZero, 0));
  page.replace("%OP_MAXV%", String(cfg.oilPMvMax, 0));
  page.replace("%OT_COLD%", String(cfg.oilTMvCold, 0));
  page.replace("%OT_HOT%",  String(cfg.oilTMvHot, 0));
  page.replace("%INV_MASK%", String(cfg.invMask));
  return page;
}

void setupWebRoutes() {
  server.on("/", HTTP_GET, []() {
    if (debugMode) {
      server.send(200, "text/html; charset=utf-8", renderSetupHtml());
    } else {
      server.send(200, "text/html; charset=utf-8",
        "<html><body style='background:#0a0b0d;color:#f3f4f6;font-family:sans-serif;padding:20px'>"
        "<h2 style='color:#f5b82e'>ESP32 ЛуАЗ-969М Телеметрия активна</h2>"
        "<p>Для калибровки датчиков нажмите кнопку на <b>GPIO 4</b> или перейдите: "
        "<a href='/setup' style='color:#f5b82e'>/setup</a></p></body></html>");
    }
  });

  server.on("/setup", HTTP_GET, []() {
    server.send(200, "text/html; charset=utf-8", renderSetupHtml());
  });

  server.on("/api/telemetry", HTTP_GET, []() {
    server.send(200, "application/json", buildTelemetryJson());
  });

  server.on("/api/raw", HTTP_GET, []() {
    server.send(200, "application/json", buildRawJson());
  });

  server.on("/api/save", HTTP_POST, []() {
    if (server.hasArg("rpmPpr")) cfg.rpmPulsesPerRev = max(0.5f, server.arg("rpmPpr").toFloat());
    if (server.hasArg("spdPpr")) cfg.spdPulsesPerRev = max(1.0f, server.arg("spdPpr").toFloat());
    if (server.hasArg("spdPpk")) cfg.spdPulsesPerKm  = max(100.0f, server.arg("spdPpk").toFloat());
    if (server.hasArg("vRatio")) cfg.voltDivRatio    = max(0.5f, server.arg("vRatio").toFloat());
    if (server.hasArg("fEmpty")) cfg.fuelMvEmpty     = server.arg("fEmpty").toFloat();
    if (server.hasArg("fFull"))  cfg.fuelMvFull      = server.arg("fFull").toFloat();
    if (server.hasArg("opZero")) cfg.oilPMvZero      = server.arg("opZero").toFloat();
    if (server.hasArg("opMaxV")) cfg.oilPMvMax       = server.arg("opMaxV").toFloat();
    if (server.hasArg("otColdV"))cfg.oilTMvCold      = server.arg("otColdV").toFloat();
    if (server.hasArg("otHotV")) cfg.oilTMvHot       = server.arg("otHotV").toFloat();
    if (server.hasArg("invMask"))cfg.invMask         = (uint8_t)server.arg("invMask").toInt();
    saveConfig();
    server.sendHeader("Location", "/setup");
    server.send(303, "text/plain", "Saved");
  });

  server.on("/api/sim", HTTP_GET, []() {
    if (server.hasArg("en"))    simEnabled = server.arg("en").toInt() == 1;
    if (server.hasArg("spd"))   simSpd   = server.arg("spd").toInt();
    if (server.hasArg("rpm"))   simRpm   = server.arg("rpm").toInt();
    if (server.hasArg("volt"))  simVolt  = server.arg("volt").toFloat();
    if (server.hasArg("fuel"))  simFuel  = server.arg("fuel").toInt();
    if (server.hasArg("oilP"))  simOilP  = server.arg("oilP").toFloat();
    if (server.hasArg("oilT"))  simOilT  = server.arg("oilT").toInt();
    if (server.hasArg("rear"))  simRear  = server.arg("rear").toInt() == 1;
    if (server.hasArg("lock"))  simLock  = server.arg("lock").toInt() == 1;
    if (server.hasArg("low"))   simLow   = server.arg("low").toInt() == 1;
    if (server.hasArg("brake")) simBrake = server.arg("brake").toInt() == 1;
    if (server.hasArg("turnL")) simTurnL = server.arg("turnL").toInt() == 1;
    if (server.hasArg("turnR")) simTurnR = server.arg("turnR").toInt() == 1;
    if (server.hasArg("haz"))   simHaz   = server.arg("haz").toInt() == 1;
    server.send(200, "text/plain", "OK");
  });
}

void setup() {
  Serial.begin(115200);
  loadConfig();

  pinMode(PIN_RPM, INPUT);
  pinMode(PIN_SPD, INPUT);
  pinMode(PIN_REAR, INPUT_PULLUP);
  pinMode(PIN_LOCK, INPUT_PULLUP);
  pinMode(PIN_LOW, INPUT_PULLUP);
  pinMode(PIN_BRAKE, INPUT_PULLUP);
  pinMode(PIN_TURN_L, INPUT_PULLUP);
  pinMode(PIN_TURN_R, INPUT_PULLUP);
  pinMode(PIN_HAZ, INPUT_PULLUP);
  pinMode(PIN_REVERSE, INPUT_PULLUP);
  pinMode(PIN_DEBUG_BTN, INPUT_PULLUP);
  pinMode(PIN_LED, OUTPUT);

  analogReadResolution(12);
  analogSetAttenuation(ADC_11db);

  // Если перемычка отладки GPIO 4 замкнута на GND при старте — сразу включаем режим отладки
  if (digitalRead(PIN_DEBUG_BTN) == LOW) {
    debugMode = true;
  }

  attachInterrupt(digitalPinToInterrupt(PIN_RPM), isrRpm, FALLING);
  attachInterrupt(digitalPinToInterrupt(PIN_SPD), isrSpd, FALLING);

  // Wi-Fi AP + HTTP
  WiFi.mode(WIFI_AP);
  WiFi.softAP(AP_SSID, AP_PASS);
  MDNS.begin("luazdash");
  MDNS.addService("http", "tcp", 80);

  setupWebRoutes();
  server.begin();

  // Bluetooth BLE Nordic UART
  BLEDevice::init("LuAZ-969M-ESP32");
  BLEServer* bleServer = BLEDevice::createServer();
  bleServer->setCallbacks(new BleCallbacks());
  BLEService* service = bleServer->createService(BLE_SERVICE_UUID);
  bleTxChar = service->createCharacteristic(BLE_CHAR_TX_UUID, BLECharacteristic::PROPERTY_NOTIFY);
  bleTxChar->addDescriptor(new BLE2902());
  service->createCharacteristic(BLE_CHAR_RX_UUID, BLECharacteristic::PROPERTY_WRITE);
  service->start();
  bleServer->getAdvertising()->addServiceUUID(BLE_SERVICE_UUID);
  bleServer->getAdvertising()->start();
}

uint32_t lastSampleMs = 0;
uint32_t lastBleMs = 0;
uint32_t lastLedMs = 0;
uint32_t lastOdoSaveMs = 0;

void loop() {
  server.handleClient();
  uint32_t now = millis();

  // Обработка кнопки отладки на GPIO 4 (короткое нажатие переключает Web-режим отладки)
  bool btn = digitalRead(PIN_DEBUG_BTN);
  if (btn == LOW && lastDebugBtnState == HIGH && (now - lastBtnDebounceMs > 250)) {
    debugMode = !debugMode;
    lastBtnDebounceMs = now;
  }
  lastDebugBtnState = btn;

  if (now - lastLedMs > (debugMode ? 180 : 1000)) {
    lastLedMs = now;
    digitalWrite(PIN_LED, !digitalRead(PIN_LED));
  }

  // Пересчёт датчиков каждые 200 мс (5 Гц для стабильного тахо/спидометра)
  if (now - lastSampleMs >= 200) {
    uint32_t dt = now - lastSampleMs;
    lastSampleMs = now;

    noInterrupts();
    uint32_t pRpm = rpmPulses; rpmPulses = 0;
    uint32_t pSpd = spdPulses; spdPulses = 0;
    uint32_t odoPulses = totalSpdPulses; totalSpdPulses = 0;
    interrupts();

    rpmHz = (pRpm * 1000.0f) / dt;
    spdHz = (pSpd * 1000.0f) / dt;

    curRpm = (int)((rpmHz * 60.0f) / cfg.rpmPulsesPerRev);
    if (curRpm < 150) curRpm = 0;

    curSpeedKmh = (int)((spdHz * 3600.0f) / cfg.spdPulsesPerKm);
    if (odoPulses > 0) {
      cfg.odometerKm += (double)odoPulses / (double)cfg.spdPulsesPerKm;
    }

    rawVoltMv = readAdcMvAvg(PIN_ADC_VOLT);
    rawFuelMv = readAdcMvAvg(PIN_ADC_FUEL);
    rawOilPMv = readAdcMvAvg(PIN_ADC_OIL_P);
    rawOilTMv = readAdcMvAvg(PIN_ADC_OIL_T);

    curVolt = (rawVoltMv / 1000.0f) * cfg.voltDivRatio;
    curFuel = (int)mapLinearClamped(rawFuelMv, cfg.fuelMvEmpty, cfg.fuelMvFull, 0.0f, 100.0f, 0.0f, 100.0f);
    curOilP = mapLinearClamped(rawOilPMv, cfg.oilPMvZero, cfg.oilPMvMax, 0.0f, cfg.oilPMaxBar, 0.0f, 8.0f);
    curOilT = (int)mapLinearClamped(rawOilTMv, cfg.oilTMvCold, cfg.oilTMvHot, cfg.oilTColdDeg, cfg.oilTHotDeg, -20.0f, 150.0f);

    curRear  = readDig(PIN_REAR, 0);
    curLock  = readDig(PIN_LOCK, 1);
    curLow   = readDig(PIN_LOW, 2);
    curBrake = readDig(PIN_BRAKE, 3);
    curTurnL = readDig(PIN_TURN_L, 4);
    curTurnR = readDig(PIN_TURN_R, 5);
    curHaz   = readDig(PIN_HAZ, 6);
    bool isRev = readDig(PIN_REVERSE, 7);

    if (isRev) curGear = "R";
    else if (curSpeedKmh < 3) curGear = "N";
    else if (curSpeedKmh < 18) curGear = "1";
    else if (curSpeedKmh < 38) curGear = "2";
    else if (curSpeedKmh < 62) curGear = "3";
    else curGear = "4";
  }

  // Отправка по BLE каждые 100 мс
  if (bleClientConnected && (now - lastBleMs >= 100)) {
    lastBleMs = now;
    String json = buildTelemetryJson() + "\n";
    bleTxChar->setValue(json.c_str());
    bleTxChar->notify();
  }

  // Сохранение одометра раз в 60 секунд
  if (now - lastOdoSaveMs > 60000) {
    lastOdoSaveMs = now;
    prefs.begin("luazdash", false);
    prefs.putDouble("odoKm", cfg.odometerKm);
    prefs.end();
  }
}
