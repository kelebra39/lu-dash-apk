/*
 * ЛуАЗ-969М Цифровая Приборная Панель — Прошивка ESP32 (v2.2 OTA)
 * Поддержка: Wi-Fi AP (HTTP JSON /api/telemetry + /api/raw + /api/config + /api/save + /api/info + /api/ota + mDNS)
 *            Bluetooth BLE (Nordic UART, чтение/запись калибровки)
 * Новое в v2.2:
 *   - ОТА-обновление прошивки (.bin) по Wi-Fi прямо с планшета или браузера (/api/ota)
 *   - Настройка имени Wi-Fi / BLE, антидребезга (мкс), порога ХХ, периода (мс) и концевиков 1..4 КПП без перепрошивки
 *   - 4-точечная кривая бака (0%, 33%, 66%, 100%) и температуры масла (4 точки мВ/°C) + сглаживание EMA
 *   - Живые битовые маски дискретных входов (digRaw) и обучение 6 кнопок подрулевого
 */

#include <WiFi.h>
#include <WebServer.h>
#include <ESPmDNS.h>
#include <Preferences.h>
#include <Update.h>
#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>

#define FW_VERSION "2.2"

// -------- Пины подключения --------
#define PIN_KEY1      34  // ADC1_CH6: провод 1 подрулевого (+10к к 3.3В)
#define PIN_KEY2      35  // ADC1_CH7: провод 2 подрулевого (+10к к 3.3В)
#define PIN_RPM       19  // Прерывание тахометра
#define PIN_SPD       21  // Прерывание спидометра
#define PIN_ADC_VOLT  36
#define PIN_ADC_FUEL  39
#define PIN_ADC_OIL_P 32
#define PIN_ADC_OIL_T 33

#define PIN_REAR      25
#define PIN_LOCK      26
#define PIN_LOW       27  // Понижающая передача (L) - отдельный рычаг на массу
#define PIN_BRAKE     14  // Концевик тормозов / ручника
#define PIN_TURN_L    13
#define PIN_TURN_R    16
#define PIN_HAZ       17
#define PIN_REVERSE   18  // Концевик задней передачи (R)

// Концевики 1..4 передач КПП (замыкание на GND через концевик или оптопару)
#define PIN_GEAR_1    22
#define PIN_GEAR_2    23
#define PIN_GEAR_3     5
#define PIN_GEAR_4    15  // Внимание: на GPIO 15 при старте не должно быть сильной подтяжки к +3.3В, концевик на GND безопасен

#define PIN_DEBUG_BTN  4
#define PIN_LED        2

// -------- Wi-Fi и BLE параметры по умолчанию --------
#define DEFAULT_AP_SSID  "LuAZ-969M-Dash"
#define DEFAULT_AP_PASS  "12345678"
#define DEFAULT_BLE_NAME "LuAZ-969M-ESP32"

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
volatile uint32_t rpmDebUsCache = 1200;
volatile uint32_t spdDebUsCache = 800;
uint32_t pendingRebootAtMs = 0;

void IRAM_ATTR isrRpm() {
  uint32_t now = micros();
  if (now - lastRpmUs > rpmDebUsCache) {
    rpmPulses++;
    lastRpmUs = now;
  }
}

void IRAM_ATTR isrSpd() {
  uint32_t now = micros();
  if (now - lastSpdUs > spdDebUsCache) {
    spdPulses++;
    totalSpdPulses++;
    lastSpdUs = now;
  }
}

// -------- Калибровочные настройки (сохраняются в NVS) --------
struct Config {
  float rpmPulsesPerRev = 4.0f;   // 4 импульса на 1 оборот (трамблёр/Холл)
  float spdPulsesPerRev = 6.0f;   // 6 импульсов на 1 оборот датчика скорости
  float spdPulsesPerKm  = 6000.0f;// Итого импульсов на 1 км (тарируется по GPS или авто)
  float voltDivRatio    = 5.70f;  // Делитель R1=47k, R2=10k -> 5.70

  // 4-точечная кривая бака: 0%, 33%, 66%, 100%
  float fuelMv[4]       = {2600.0f, 1880.0f, 1150.0f, 450.0f};

  // Давление масла
  float oilPMvZero      = 400.0f;
  float oilPMvMax       = 2900.0f;
  float oilPMaxBar      = 6.0f;

  // 4-точечная кривая температуры масла (NTC/ТМ100)
  float oilTMv[4]       = {2700.0f, 1850.0f, 1080.0f, 580.0f};
  float oilTDeg[4]      = {20.0f,   50.0f,   85.0f,   110.0f};

  // Сглаживание анти-плеск (секунды, 0 = мгновенно)
  uint8_t fuelSmoothSec = 5;
  uint8_t oilSmoothSec  = 2;

  uint8_t invMask       = 0xFF;   // Битовая маска инверсии 8 основных дискретных входов
  uint8_t gearMode      = 0;      // 0 = Авто (концевики при первом срабатывании 1..4), 1 = Только концевики 1-4+R+L, 2 = По скорости
  uint8_t gearInvMask   = 0x0F;   // Инверсия концевиков 1..4 передач (биты 0..3: 1=LOW к GND, 0=HIGH)
  uint16_t rpmDebUs     = 1200;   // Антидребезг тахометра (мкс)
  uint16_t spdDebUs     = 800;    // Антидребезг спидометра (мкс)
  uint16_t rpmMinCutoff = 150;    // Отсечка ХХ (об/мин, ниже -> 0)
  uint16_t txIntervalMs = 100;    // Период опроса и BLE отправки (мс)
  String apSsid         = DEFAULT_AP_SSID;
  String apPass         = DEFAULT_AP_PASS;
  String bleName        = DEFAULT_BLE_NAME;
  double odometerKm     = 12345.6;

  // Калибровка 6 резистивных кнопок подрулевого (ch: 1=KEY1/GPIO34, 2=KEY2/GPIO35; mv: порог в мВ)
  uint8_t btnCh[6]      = {1, 1, 1, 2, 2, 2};
  int16_t btnMv[6]      = {50, 680, 1420, 50, 680, 1420};
} cfg;

// -------- Текущие сырые и расчётные значения --------
uint32_t rawVoltMv = 0, rawFuelMv = 0, rawOilPMv = 0, rawOilTMv = 0;
uint32_t rawKey1Mv = 3300, rawKey2Mv = 3300;
float rpmHz = 0.0f, spdHz = 0.0f;

// Кольцевой буфер 5 x 100 мс (= окно 0.5 с) для плавного тахометра и спидометра
static const uint8_t PULSE_BUCKETS = 5;
uint32_t rpmBuckets[PULSE_BUCKETS] = {0};
uint32_t spdBuckets[PULSE_BUCKETS] = {0};
uint8_t  pulseBucketIdx = 0;
bool     gearSwitchesDetected = false;

float emaFuel = -1.0f;
float emaOilP = -1.0f;
float emaOilT = -100.0f;

int   curSpeedKmh = 0;
int   curRpm = 0;
String curGear = "N";
float curVolt = 0.0f;
int   curFuel = 0;
float curOilP = 0.0f;
int   curOilT = 20;
bool  curRear = false, curLock = false, curLow = false, curBrake = false;
bool  curTurnL = false, curTurnR = false, curHaz = false, curRev = false;
bool  curG1 = false, curG2 = false, curG3 = false, curG4 = false;
uint8_t  rawDigMask = 0;
uint8_t  lastBtnId = 0;
uint32_t btnSeq = 0;
bool     pendingBleBtnPush = false;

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

  float legacyEmpty   = prefs.getFloat("fEmpty", 2600.0f);
  float legacyFull    = prefs.getFloat("fFull",  450.0f);
  cfg.fuelMv[0]       = prefs.getFloat("fMv0", legacyEmpty);
  cfg.fuelMv[1]       = prefs.getFloat("fMv1", legacyEmpty + (legacyFull - legacyEmpty) * 0.33f);
  cfg.fuelMv[2]       = prefs.getFloat("fMv2", legacyEmpty + (legacyFull - legacyEmpty) * 0.66f);
  cfg.fuelMv[3]       = prefs.getFloat("fMv3", legacyFull);

  cfg.oilPMvZero      = prefs.getFloat("opZero", 400.0f);
  cfg.oilPMvMax       = prefs.getFloat("opMaxV", 2900.0f);
  cfg.oilPMaxBar      = prefs.getFloat("opMaxB", 6.0f);

  float legacyOtC     = prefs.getFloat("otColdV", 2700.0f);
  float legacyOtCD    = prefs.getFloat("otColdD", 20.0f);
  float legacyOtH     = prefs.getFloat("otHotV",  750.0f);
  float legacyOtHD    = prefs.getFloat("otHotD",  100.0f);
  cfg.oilTMv[0]       = prefs.getFloat("otMv0", legacyOtC);
  cfg.oilTDeg[0]      = prefs.getFloat("otDeg0", legacyOtCD);
  cfg.oilTMv[1]       = prefs.getFloat("otMv1", legacyOtC + (legacyOtH - legacyOtC) * 0.40f);
  cfg.oilTDeg[1]      = prefs.getFloat("otDeg1", legacyOtCD + (legacyOtHD - legacyOtCD) * 0.38f);
  cfg.oilTMv[2]       = prefs.getFloat("otMv2", legacyOtC + (legacyOtH - legacyOtC) * 0.78f);
  cfg.oilTDeg[2]      = prefs.getFloat("otDeg2", legacyOtCD + (legacyOtHD - legacyOtCD) * 0.81f);
  cfg.oilTMv[3]       = prefs.getFloat("otMv3", legacyOtH);
  cfg.oilTDeg[3]      = prefs.getFloat("otDeg3", legacyOtHD);

  cfg.fuelSmoothSec   = prefs.getUChar("fuelAvg", 5);
  cfg.oilSmoothSec    = prefs.getUChar("oilAvg",  2);
  cfg.invMask         = prefs.getUChar("invMask", 0xFF);
  cfg.gearMode        = prefs.getUChar("gearMode", 0);
  cfg.gearInvMask     = prefs.getUChar("gInvMask", 0x0F);
  cfg.rpmDebUs        = (uint16_t)constrain(prefs.getUShort("rpmDebUs", 1200), 200, 10000);
  cfg.spdDebUs        = (uint16_t)constrain(prefs.getUShort("spdDebUs", 800), 150, 10000);
  cfg.rpmMinCutoff    = (uint16_t)constrain(prefs.getUShort("rpmMin", 150), 0, 600);
  cfg.txIntervalMs    = (uint16_t)constrain(prefs.getUShort("txMs", 100), 50, 500);
  cfg.apSsid          = prefs.getString("apSsid", DEFAULT_AP_SSID);
  cfg.apPass          = prefs.getString("apPass", DEFAULT_AP_PASS);
  cfg.bleName         = prefs.getString("bleName", DEFAULT_BLE_NAME);
  cfg.odometerKm      = prefs.getDouble("odoKm", 12345.6);
  rpmDebUsCache       = cfg.rpmDebUs;
  spdDebUsCache       = cfg.spdDebUs;

  const uint8_t defCh[6] = {1, 1, 1, 2, 2, 2};
  const int16_t defMv[6] = {50, 680, 1420, 50, 680, 1420};
  for (int i = 0; i < 6; i++) {
    char kc[8], km[8];
    snprintf(kc, sizeof(kc), "kCh%d", i);
    snprintf(km, sizeof(km), "kMv%d", i);
    cfg.btnCh[i] = prefs.getUChar(kc, defCh[i]);
    cfg.btnMv[i] = prefs.getShort(km, defMv[i]);
  }
  prefs.end();
}

void saveConfig() {
  prefs.begin("luazdash", false);
  prefs.putFloat("rpmPpr", cfg.rpmPulsesPerRev);
  prefs.putFloat("spdPpr", cfg.spdPulsesPerRev);
  prefs.putFloat("spdPpk", cfg.spdPulsesPerKm);
  prefs.putFloat("vRatio", cfg.voltDivRatio);

  prefs.putFloat("fEmpty", cfg.fuelMv[0]);
  prefs.putFloat("fFull",  cfg.fuelMv[3]);
  for (int i = 0; i < 4; i++) {
    char fk[8], otk[8], odk[8];
    snprintf(fk, sizeof(fk), "fMv%d", i);
    snprintf(otk, sizeof(otk), "otMv%d", i);
    snprintf(odk, sizeof(odk), "otDeg%d", i);
    prefs.putFloat(fk, cfg.fuelMv[i]);
    prefs.putFloat(otk, cfg.oilTMv[i]);
    prefs.putFloat(odk, cfg.oilTDeg[i]);
  }

  prefs.putFloat("opZero", cfg.oilPMvZero);
  prefs.putFloat("opMaxV", cfg.oilPMvMax);
  prefs.putFloat("opMaxB", cfg.oilPMaxBar);
  prefs.putFloat("otColdV", cfg.oilTMv[0]);
  prefs.putFloat("otColdD", cfg.oilTDeg[0]);
  prefs.putFloat("otHotV",  cfg.oilTMv[3]);
  prefs.putFloat("otHotD",  cfg.oilTDeg[3]);

  prefs.putUChar("fuelAvg", cfg.fuelSmoothSec);
  prefs.putUChar("oilAvg",  cfg.oilSmoothSec);
  prefs.putUChar("invMask", cfg.invMask);
  prefs.putUChar("gearMode", cfg.gearMode);
  prefs.putUChar("gInvMask", cfg.gearInvMask);
  prefs.putUShort("rpmDebUs", cfg.rpmDebUs);
  prefs.putUShort("spdDebUs", cfg.spdDebUs);
  prefs.putUShort("rpmMin", cfg.rpmMinCutoff);
  prefs.putUShort("txMs", cfg.txIntervalMs);
  prefs.putString("apSsid", cfg.apSsid);
  prefs.putString("apPass", cfg.apPass);
  prefs.putString("bleName", cfg.bleName);
  prefs.putDouble("odoKm", cfg.odometerKm);
  for (int i = 0; i < 6; i++) {
    char kc[8], km[8];
    snprintf(kc, sizeof(kc), "kCh%d", i);
    snprintf(km, sizeof(km), "kMv%d", i);
    prefs.putUChar(kc, cfg.btnCh[i]);
    prefs.putShort(km, cfg.btnMv[i]);
  }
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

// Piecewise-linear 4-point curve interpolation supporting both rising and falling mV sensors
float mapCurve4(float mv, const float xs[4], const float ys[4], float minY, float maxY) {
  bool desc = xs[3] < xs[0];
  if ((!desc && mv <= xs[0]) || (desc && mv >= xs[0])) {
    return constrain(ys[0], minY, maxY);
  }
  if ((!desc && mv >= xs[3]) || (desc && mv <= xs[3])) {
    return constrain(ys[3], minY, maxY);
  }
  for (int i = 0; i < 3; i++) {
    float x1 = xs[i], x2 = xs[i + 1];
    bool inSeg = desc ? (mv <= x1 && mv >= x2) : (mv >= x1 && mv <= x2);
    if (inSeg) {
      if (fabsf(x2 - x1) < 1.0f) return constrain(ys[i], minY, maxY);
      float t = (mv - x1) / (x2 - x1);
      return constrain(ys[i] + t * (ys[i + 1] - ys[i]), minY, maxY);
    }
  }
  return mapLinearClamped(mv, xs[0], xs[3], ys[0], ys[3], minY, maxY);
}

float applyEma(float curVal, float rawSample, uint8_t tauSec, float dtSec) {
  if (tauSec == 0 || curVal < -50.0f) return rawSample;
  float alpha = dtSec / ((float)tauSec + dtSec);
  return curVal + alpha * (rawSample - curVal);
}

bool readDig(uint8_t pin, uint8_t bitIdx) {
  bool raw = digitalRead(pin) == HIGH;
  if (raw) rawDigMask |= (1 << bitIdx); else rawDigMask &= ~(1 << bitIdx);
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
  s += ",\"btn\":" + String(lastBtnId);
  s += ",\"btnSeq\":" + String(btnSeq);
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
  s += ",\"k1Mv\":" + String(rawKey1Mv);
  s += ",\"k2Mv\":" + String(rawKey2Mv);
  s += ",\"btn\":" + String(lastBtnId);
  s += ",\"btnSeq\":" + String(btnSeq);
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
  s += ",\"rev\":" + String(curRev ? 1 : 0);
  s += ",\"gear\":\"" + curGear + "\"";
  s += ",\"g1\":" + String(curG1 ? 1 : 0);
  s += ",\"g2\":" + String(curG2 ? 1 : 0);
  s += ",\"g3\":" + String(curG3 ? 1 : 0);
  s += ",\"g4\":" + String(curG4 ? 1 : 0);
  s += ",\"digRaw\":" + String(rawDigMask);
  s += ",\"invMask\":" + String(cfg.invMask);
  s += ",\"dbg\":" + String(debugMode ? 1 : 0);
  s += "}";
  return s;
}

String buildConfigJson() {
  String s = "{";
  s += "\"rpmPpr\":" + String(cfg.rpmPulsesPerRev, 2);
  s += ",\"spdPpr\":" + String(cfg.spdPulsesPerRev, 2);
  s += ",\"spdPpk\":" + String(cfg.spdPulsesPerKm, 0);
  s += ",\"vRatio\":" + String(cfg.voltDivRatio, 2);
  s += ",\"fEmpty\":" + String(cfg.fuelMv[0], 0);
  s += ",\"fFull\":" + String(cfg.fuelMv[3], 0);
  for (int i = 0; i < 4; i++) {
    s += ",\"fMv" + String(i) + "\":" + String(cfg.fuelMv[i], 0);
  }
  s += ",\"opZero\":" + String(cfg.oilPMvZero, 0);
  s += ",\"opMaxV\":" + String(cfg.oilPMvMax, 0);
  s += ",\"opMaxB\":" + String(cfg.oilPMaxBar, 1);
  s += ",\"otColdV\":" + String(cfg.oilTMv[0], 0);
  s += ",\"otColdD\":" + String(cfg.oilTDeg[0], 0);
  s += ",\"otHotV\":" + String(cfg.oilTMv[3], 0);
  s += ",\"otHotD\":" + String(cfg.oilTDeg[3], 0);
  for (int i = 0; i < 4; i++) {
    s += ",\"otMv" + String(i) + "\":" + String(cfg.oilTMv[i], 0);
    s += ",\"otDeg" + String(i) + "\":" + String(cfg.oilTDeg[i], 0);
  }
  s += ",\"fuelAvg\":" + String(cfg.fuelSmoothSec);
  s += ",\"oilAvg\":" + String(cfg.oilSmoothSec);
  s += ",\"odoKm\":" + String(cfg.odometerKm, 1);
  s += ",\"invMask\":" + String(cfg.invMask);
  s += ",\"gearMode\":" + String(cfg.gearMode);
  s += ",\"gInvMask\":" + String(cfg.gearInvMask);
  s += ",\"rpmDebUs\":" + String(cfg.rpmDebUs);
  s += ",\"spdDebUs\":" + String(cfg.spdDebUs);
  s += ",\"rpmMin\":" + String(cfg.rpmMinCutoff);
  s += ",\"txMs\":" + String(cfg.txIntervalMs);
  s += ",\"apSsid\":\"" + cfg.apSsid + "\"";
  s += ",\"apPass\":\"" + cfg.apPass + "\"";
  s += ",\"bleName\":\"" + cfg.bleName + "\"";
  s += ",\"fw\":\"" FW_VERSION "\"";
  for (int i = 0; i < 6; i++) {
    s += ",\"kCh" + String(i) + "\":" + String(cfg.btnCh[i]);
    s += ",\"kMv" + String(i) + "\":" + String(cfg.btnMv[i]);
  }
  s += "}";
  return s;
}

String buildInfoJson() {
  String s = "{";
  s += "\"fw\":\"" FW_VERSION "\"";
  s += ",\"chip\":\"" + String(ESP.getChipModel()) + "\"";
  s += ",\"heap\":" + String(ESP.getFreeHeap());
  s += ",\"sketchSize\":" + String(ESP.getSketchSize());
  s += ",\"freeSketch\":" + String(ESP.getFreeSketchSpace());
  s += ",\"uptimeSec\":" + String(millis() / 1000UL);
  s += ",\"ip\":\"" + WiFi.softAPIP().toString() + "\"";
  s += ",\"ssid\":\"" + cfg.apSsid + "\"";
  s += ",\"bleName\":\"" + cfg.bleName + "\"";
  s += ",\"clients\":" + String(WiFi.softAPgetStationNum());
  s += ",\"sim\":" + String(simEnabled ? 1 : 0);
  s += "}";
  return s;
}

bool applyConfigParam(const String& key, const String& val) {
  if (key == "rpmPpr") { cfg.rpmPulsesPerRev = max(0.5f, val.toFloat()); return true; }
  if (key == "spdPpr") { cfg.spdPulsesPerRev = max(1.0f, val.toFloat()); return true; }
  if (key == "spdPpk") { cfg.spdPulsesPerKm  = max(100.0f, val.toFloat()); return true; }
  if (key == "vRatio") { cfg.voltDivRatio    = max(0.5f, val.toFloat()); return true; }
  if (key == "fEmpty") { cfg.fuelMv[0]       = val.toFloat(); return true; }
  if (key == "fFull")  { cfg.fuelMv[3]       = val.toFloat(); return true; }
  if (key == "fMv0")   { cfg.fuelMv[0]       = val.toFloat(); return true; }
  if (key == "fMv1")   { cfg.fuelMv[1]       = val.toFloat(); return true; }
  if (key == "fMv2")   { cfg.fuelMv[2]       = val.toFloat(); return true; }
  if (key == "fMv3")   { cfg.fuelMv[3]       = val.toFloat(); return true; }
  if (key == "opZero") { cfg.oilPMvZero      = val.toFloat(); return true; }
  if (key == "opMaxV") { cfg.oilPMvMax       = val.toFloat(); return true; }
  if (key == "opMaxB") { cfg.oilPMaxBar      = max(1.0f, val.toFloat()); return true; }
  if (key == "otColdV"){ cfg.oilTMv[0]       = val.toFloat(); return true; }
  if (key == "otColdD"){ cfg.oilTDeg[0]      = val.toFloat(); return true; }
  if (key == "otHotV") { cfg.oilTMv[3]       = val.toFloat(); return true; }
  if (key == "otHotD") { cfg.oilTDeg[3]      = val.toFloat(); return true; }
  if (key == "otMv0")  { cfg.oilTMv[0]       = val.toFloat(); return true; }
  if (key == "otMv1")  { cfg.oilTMv[1]       = val.toFloat(); return true; }
  if (key == "otMv2")  { cfg.oilTMv[2]       = val.toFloat(); return true; }
  if (key == "otMv3")  { cfg.oilTMv[3]       = val.toFloat(); return true; }
  if (key == "otDeg0") { cfg.oilTDeg[0]      = val.toFloat(); return true; }
  if (key == "otDeg1") { cfg.oilTDeg[1]      = val.toFloat(); return true; }
  if (key == "otDeg2") { cfg.oilTDeg[2]      = val.toFloat(); return true; }
  if (key == "otDeg3") { cfg.oilTDeg[3]      = val.toFloat(); return true; }
  if (key == "fuelAvg"){ cfg.fuelSmoothSec   = (uint8_t)constrain(val.toInt(), 0, 60); return true; }
  if (key == "oilAvg") { cfg.oilSmoothSec    = (uint8_t)constrain(val.toInt(), 0, 30); return true; }
  if (key == "odoKm")  { cfg.odometerKm      = max(0.0, (double)val.toFloat()); return true; }
  if (key == "invMask"){ cfg.invMask         = (uint8_t)constrain(val.toInt(), 0, 255); return true; }
  if (key == "gearMode"){ cfg.gearMode       = (uint8_t)constrain(val.toInt(), 0, 2); return true; }
  if (key == "gInvMask"){ cfg.gearInvMask    = (uint8_t)constrain(val.toInt(), 0, 15); return true; }
  if (key == "rpmDebUs"){ cfg.rpmDebUs       = (uint16_t)constrain(val.toInt(), 200, 10000); rpmDebUsCache = cfg.rpmDebUs; return true; }
  if (key == "spdDebUs"){ cfg.spdDebUs       = (uint16_t)constrain(val.toInt(), 150, 10000); spdDebUsCache = cfg.spdDebUs; return true; }
  if (key == "rpmMin") { cfg.rpmMinCutoff    = (uint16_t)constrain(val.toInt(), 0, 600); return true; }
  if (key == "txMs")   { cfg.txIntervalMs    = (uint16_t)constrain(val.toInt(), 50, 500); return true; }
  if (key == "apSsid") { String s = val; s.trim(); if (s.length() >= 2 && s.length() <= 31) { cfg.apSsid = s; return true; } }
  if (key == "apPass") { String s = val; s.trim(); if (s.length() == 0 || (s.length() >= 8 && s.length() <= 31)) { cfg.apPass = s; return true; } }
  if (key == "bleName"){ String s = val; s.trim(); if (s.length() >= 2 && s.length() <= 24) { cfg.bleName = s; return true; } }
  if (key.startsWith("kCh") && key.length() == 4) {
    int idx = key.charAt(3) - '0';
    if (idx >= 0 && idx < 6) { cfg.btnCh[idx] = (uint8_t)constrain(val.toInt(), 1, 2); return true; }
  }
  if (key.startsWith("kMv") && key.length() == 4) {
    int idx = key.charAt(3) - '0';
    if (idx >= 0 && idx < 6) { cfg.btnMv[idx] = (int16_t)constrain(val.toInt(), 0, 3300); return true; }
  }
  return false;
}

class BleRxCallbacks : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic* pCharacteristic) override {
    String rx = String(pCharacteristic->getValue().c_str());
    rx.trim();
    if (rx.length() == 0) return;
    bool changed = false;
    int start = 0;
    while (start < (int)rx.length()) {
      int sep = rx.indexOf(',', start);
      int nl  = rx.indexOf('\n', start);
      int end = rx.length();
      if (sep >= 0 && sep < end) end = sep;
      if (nl  >= 0 && nl  < end) end = nl;
      String token = rx.substring(start, end);
      token.trim();
      int eq = token.indexOf('=');
      if (eq > 0) {
        String k = token.substring(0, eq); k.trim();
        String v = token.substring(eq + 1); v.trim();
        if (applyConfigParam(k, v)) changed = true;
      }
      start = end + 1;
    }
    if (changed) saveConfig();
  }
};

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
input[type=number],input[type=text]{background:#0a0b0d;color:#f3f4f6;border:1px solid #303848;border-radius:6px;padding:6px;width:85px}
button{background:#f5b82e;color:#0a0b0d;border:0;border-radius:7px;padding:7px 11px;font-weight:700;cursor:pointer}
button.sec{background:#1f2530;color:#f3f4f6;border:1px solid #303848}
.mono{font-family:monospace;color:#f5b82e;font-weight:700}
</style></head><body>
<h2>Отладка и калибровка ESP32 v2 • ЛуАЗ-969М</h2>
<div class="card">
  <div>Режим отладки (GPIO 4): <span class="mono" id="dbgSt">--</span></div>
  <div class="row">Тахометр: <span class="mono" id="rLive">--</span></div>
  <div class="row">Спидометр: <span class="mono" id="sLive">--</span></div>
  <div class="row">Вольтметр: <span class="mono" id="vLive">--</span></div>
  <div class="row">Топливо: <span class="mono" id="fLive">--</span></div>
  <div class="row">Давл. масла: <span class="mono" id="opLive">--</span></div>
  <div class="row">Темп. масла: <span class="mono" id="otLive">--</span></div>
  <div class="row">Входы (0/1): <span class="mono" id="digLive">--</span></div>
  <div class="row">Подрулевой (KEY1/KEY2): <span class="mono" id="keyLive">--</span></div>
</div>

<form class="card" action="/api/save" method="POST">
  <h3>Тарировка импульсов, 4-точ. кривых и сглаживания</h3>
  <div class="row"><span>Тахометр (имп/об):</span><input name="rpmPpr" type="number" step="0.1" value="%RPM_PPR%"></div>
  <div class="row"><span>Спидометр (имп/об / имп/км):</span><input name="spdPpr" type="number" step="0.1" value="%SPD_PPR%"><input id="spdPpk" name="spdPpk" type="number" step="1" value="%SPD_PPK%"></div>
  <div class="row">
    <span>Тарировка скорости (км/ч):</span>
    <input id="gpsSpd" type="number" step="1" value="60">
    <button type="button" class="sec" onclick="calSpd()">Рассчитать имп/км</button>
  </div>
  <div class="row">
    <span>Вольтметр делитель:</span>
    <input id="vRatio" name="vRatio" type="number" step="0.01" value="%V_RATIO%">
    <button type="button" class="sec" onclick="calVolt()">Эталон 12.6В</button>
  </div>
  <div class="row">
    <span>Бак 4 точки (0%/33%/66%/100% мВ):</span>
    <input id="fMv0" name="fMv0" type="number" value="%F_MV0%">
    <input id="fMv1" name="fMv1" type="number" value="%F_MV1%">
    <input id="fMv2" name="fMv2" type="number" value="%F_MV2%">
    <input id="fMv3" name="fMv3" type="number" value="%F_MV3%">
  </div>
  <div class="row">
    <span>Давление 0б / Макс мВ / Макс бар:</span>
    <input id="opZero" name="opZero" type="number" value="%OP_ZERO%">
    <input id="opMaxV" name="opMaxV" type="number" value="%OP_MAXV%">
    <input name="opMaxB" type="number" step="0.5" value="%OP_MAXB%">
  </div>
  <div class="row">
    <span>Темп. масла 4 точки мВ:</span>
    <input name="otMv0" type="number" value="%OT_MV0%">
    <input name="otMv1" type="number" value="%OT_MV1%">
    <input name="otMv2" type="number" value="%OT_MV2%">
    <input name="otMv3" type="number" value="%OT_MV3%">
  </div>
  <div class="row">
    <span>Темп. масла 4 точки °C:</span>
    <input name="otDeg0" type="number" value="%OT_DEG0%">
    <input name="otDeg1" type="number" value="%OT_DEG1%">
    <input name="otDeg2" type="number" value="%OT_DEG2%">
    <input name="otDeg3" type="number" value="%OT_DEG3%">
  </div>
  <div class="row">
    <span>Анти-плеск Бак (с) / Масло (с):</span>
    <input name="fuelAvg" type="number" min="0" max="60" value="%FUEL_AVG%">
    <input name="oilAvg" type="number" min="0" max="30" value="%OIL_AVG%">
  </div>
  <div class="row"><span>КПП (0=Авто, 1=Концевики, 2=По скорости):</span><input name="gearMode" type="number" min="0" max="2" value="%GEAR_MODE%"></div>
  <div class="row"><span>Маска инверсии входов (0..255):</span><input name="invMask" type="number" min="0" max="255" value="%INV_MASK%"></div>

  <h3>Обучение 6 кнопок подрулевого (KEY1=GPIO34, KEY2=GPIO35, GND)</h3>
  %BTN_ROWS%
  <div class="row"><button type="submit">Сохранить всё во Flash ESP32</button></div>
</form>

<form class="card" action="/api/ota" method="POST" enctype="multipart/form-data">
  <h3>OTA-обновление прошивки (.bin)</h3>
  <div class="row">
    <input type="file" name="firmware" accept=".bin" style="width:auto;color:#f3f4f6">
    <button type="submit">Загрузить .bin (OTA)</button>
  </div>
</form>

<script>
var last = {fMv:0,opMv:0,otMv:0,vMv:0,spdHz:0,k1Mv:3300,k2Mv:3300};
function learnBtn(idx){
  if(last.k1Mv < 2900 && last.k1Mv <= last.k2Mv){
    document.getElementById('kCh'+idx).value = '1';
    document.getElementById('kMv'+idx).value = Math.round(last.k1Mv);
  } else if(last.k2Mv < 2900){
    document.getElementById('kCh'+idx).value = '2';
    document.getElementById('kMv'+idx).value = Math.round(last.k2Mv);
  } else {
    alert('Зажмите кнопку на переключателе (напряжение должно упасть ниже 2900 мВ)!');
  }
}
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
  } else { alert('Нужен сигнал скорости > 0 Гц на GPIO 21'); }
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
      document.getElementById('digLive').textContent = 'КПП['+last.gear+'] 1:'+last.g1+' 2:'+last.g2+' 3:'+last.g3+' 4:'+last.g4+' R:'+last.rev+' L:'+last.low+' | Мост:'+last.rear+' Блок:'+last.lock+' Торм:'+last.brake+' Л:'+last.turnL+' П:'+last.turnR+' Авар:'+last.haz;
      document.getElementById('keyLive').textContent = 'KEY1='+last.k1Mv+' мВ | KEY2='+last.k2Mv+' мВ | Посл: К'+last.btn+' (#'+last.btnSeq+')';
    }
  };
  x.send();
}, 250);
</script></body></html>
)rawliteral";

String renderSetupHtml() {
  String page = FPSTR(SETUP_HTML);
  page.replace("%RPM_PPR%", String(cfg.rpmPulsesPerRev, 1));
  page.replace("%SPD_PPR%", String(cfg.spdPulsesPerRev, 1));
  page.replace("%SPD_PPK%", String(cfg.spdPulsesPerKm, 0));
  page.replace("%V_RATIO%", String(cfg.voltDivRatio, 2));
  for (int i = 0; i < 4; i++) {
    page.replace("%F_MV" + String(i) + "%", String(cfg.fuelMv[i], 0));
    page.replace("%OT_MV" + String(i) + "%", String(cfg.oilTMv[i], 0));
    page.replace("%OT_DEG" + String(i) + "%", String(cfg.oilTDeg[i], 0));
  }
  page.replace("%OP_ZERO%", String(cfg.oilPMvZero, 0));
  page.replace("%OP_MAXV%", String(cfg.oilPMvMax, 0));
  page.replace("%OP_MAXB%", String(cfg.oilPMaxBar, 1));
  page.replace("%FUEL_AVG%", String(cfg.fuelSmoothSec));
  page.replace("%OIL_AVG%", String(cfg.oilSmoothSec));
  page.replace("%GEAR_MODE%", String(cfg.gearMode));
  page.replace("%INV_MASK%", String(cfg.invMask));
  String rows = "";
  for (int i = 0; i < 6; i++) {
    rows += "<div class='row'><span>Кнопка " + String(i + 1) + ":</span>";
    rows += "<input id='kCh" + String(i) + "' name='kCh" + String(i) + "' type='number' min='1' max='2' style='width:52px' value='" + String(cfg.btnCh[i]) + "'>";
    rows += "<input id='kMv" + String(i) + "' name='kMv" + String(i) + "' type='number' min='0' max='3300' style='width:80px' value='" + String(cfg.btnMv[i]) + "'>";
    rows += "<button type='button' class='sec' onclick='learnBtn(" + String(i) + ")'>Запомнить</button></div>";
  }
  page.replace("%BTN_ROWS%", rows);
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

  server.on("/api/config", HTTP_GET, []() {
    server.send(200, "application/json", buildConfigJson());
  });

  server.on("/api/info", HTTP_GET, []() {
    server.send(200, "application/json", buildInfoJson());
  });

  server.on("/api/reboot", HTTP_POST, []() {
    server.send(200, "application/json", "{\"ok\":true}");
    pendingRebootAtMs = millis() + 400;
  });

  server.on("/api/factory_reset", HTTP_POST, []() {
    prefs.begin("luazdash", false);
    prefs.clear();
    prefs.end();
    server.send(200, "application/json", "{\"ok\":true}");
    pendingRebootAtMs = millis() + 450;
  });

  server.on("/api/ota", HTTP_POST,
    []() {
      bool ok = !Update.hasError();
      server.sendHeader("Connection", "close");
      server.send(ok ? 200 : 500, "application/json",
        ok ? "{\"ok\":true,\"msg\":\"OTA OK, rebooting\"}" : "{\"ok\":false,\"msg\":\"OTA failed\"}");
      if (ok) {
        pendingRebootAtMs = millis() + 450;
      }
    },
    []() {
      HTTPUpload& upload = server.upload();
      if (upload.status == UPLOAD_FILE_START) {
        Serial.printf("OTA Start: %s\n", upload.filename.c_str());
        if (!Update.begin(UPDATE_SIZE_UNKNOWN)) {
          Update.printError(Serial);
        }
      } else if (upload.status == UPLOAD_FILE_WRITE) {
        if (Update.write(upload.buf, upload.currentSize) != upload.currentSize) {
          Update.printError(Serial);
        }
      } else if (upload.status == UPLOAD_FILE_END) {
        if (Update.end(true)) {
          Serial.printf("OTA Success: %u bytes\n", upload.totalSize);
        } else {
          Update.printError(Serial);
        }
      } else if (upload.status == UPLOAD_FILE_ABORTED) {
        Update.abort();
      }
    }
  );

  server.on("/api/save", HTTP_POST, []() {
    for (int i = 0; i < server.args(); i++) {
      applyConfigParam(server.argName(i), server.arg(i));
    }
    saveConfig();
    if (server.hasArg("ajax")) {
      server.send(200, "application/json", "{\"ok\":true}");
    } else {
      server.sendHeader("Location", "/setup");
      server.send(303, "text/plain", "Saved");
    }
  });

  server.on("/api/simbtn", HTTP_GET, []() {
    if (server.hasArg("id")) {
      int id = constrain(server.arg("id").toInt(), 1, 6);
      lastBtnId = (uint8_t)id;
      btnSeq++;
      pendingBleBtnPush = true;
    }
    server.send(200, "text/plain", "OK");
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

  pinMode(PIN_KEY1, INPUT);
  pinMode(PIN_KEY2, INPUT);
  pinMode(PIN_RPM, INPUT_PULLUP);
  pinMode(PIN_SPD, INPUT_PULLUP);
  pinMode(PIN_REAR, INPUT_PULLUP);
  pinMode(PIN_LOCK, INPUT_PULLUP);
  pinMode(PIN_LOW, INPUT_PULLUP);
  pinMode(PIN_BRAKE, INPUT_PULLUP);
  pinMode(PIN_TURN_L, INPUT_PULLUP);
  pinMode(PIN_TURN_R, INPUT_PULLUP);
  pinMode(PIN_HAZ, INPUT_PULLUP);
  pinMode(PIN_REVERSE, INPUT_PULLUP);
  pinMode(PIN_GEAR_1, INPUT_PULLUP);
  pinMode(PIN_GEAR_2, INPUT_PULLUP);
  pinMode(PIN_GEAR_3, INPUT_PULLUP);
  pinMode(PIN_GEAR_4, INPUT_PULLUP);
  pinMode(PIN_DEBUG_BTN, INPUT_PULLUP);
  pinMode(PIN_LED, OUTPUT);

  analogReadResolution(12);
  analogSetAttenuation(ADC_11db);

  if (digitalRead(PIN_DEBUG_BTN) == LOW) {
    debugMode = true;
  }

  attachInterrupt(digitalPinToInterrupt(PIN_RPM), isrRpm, FALLING);
  attachInterrupt(digitalPinToInterrupt(PIN_SPD), isrSpd, FALLING);

  WiFi.mode(WIFI_AP);
  WiFi.softAP(
    cfg.apSsid.c_str(),
    cfg.apPass.length() >= 8 ? cfg.apPass.c_str() : nullptr
  );
  MDNS.begin("luazdash");
  MDNS.addService("http", "tcp", 80);

  setupWebRoutes();
  server.begin();

  BLEDevice::init(cfg.bleName.c_str());
  BLEServer* bleServer = BLEDevice::createServer();
  bleServer->setCallbacks(new BleCallbacks());
  BLEService* service = bleServer->createService(BLE_SERVICE_UUID);
  bleTxChar = service->createCharacteristic(BLE_CHAR_TX_UUID, BLECharacteristic::PROPERTY_NOTIFY);
  bleTxChar->addDescriptor(new BLE2902());
  BLECharacteristic* bleRxChar = service->createCharacteristic(
    BLE_CHAR_RX_UUID,
    BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_WRITE_NR
  );
  bleRxChar->setCallbacks(new BleRxCallbacks());
  service->start();
  bleServer->getAdvertising()->addServiceUUID(BLE_SERVICE_UUID);
  bleServer->getAdvertising()->start();
}

uint32_t lastSampleMs = 0;
uint32_t lastKeyScanMs = 0;
uint32_t lastBleMs = 0;
uint32_t lastLedMs = 0;
uint32_t lastOdoSaveMs = 0;

uint8_t  candBtn = 0;
uint8_t  candHits = 0;
uint8_t  activeHeldBtn = 0;
uint32_t lastKeyTriggerMs = 0;

uint8_t matchSteeringButton() {
  uint8_t bestBtn = 0;
  int32_t bestDiff = 260;
  if (rawKey1Mv < 2900) {
    for (int i = 0; i < 6; i++) {
      if (cfg.btnCh[i] == 1) {
        int32_t d = abs((int32_t)rawKey1Mv - (int32_t)cfg.btnMv[i]);
        if (d < bestDiff) { bestDiff = d; bestBtn = (uint8_t)(i + 1); }
      }
    }
  }
  if (rawKey2Mv < 2900) {
    for (int i = 0; i < 6; i++) {
      if (cfg.btnCh[i] == 2) {
        int32_t d = abs((int32_t)rawKey2Mv - (int32_t)cfg.btnMv[i]);
        if (d < bestDiff) { bestDiff = d; bestBtn = (uint8_t)(i + 1); }
      }
    }
  }
  return bestBtn;
}

void loop() {
  server.handleClient();
  uint32_t now = millis();

  if (pendingRebootAtMs > 0 && now >= pendingRebootAtMs) {
    delay(30);
    ESP.restart();
  }

  if (now - lastKeyScanMs >= 20) {
    lastKeyScanMs = now;
    rawKey1Mv = readAdcMvAvg(PIN_KEY1);
    rawKey2Mv = readAdcMvAvg(PIN_KEY2);
    uint8_t detected = matchSteeringButton();
    if (detected == 0) {
      candBtn = 0;
      candHits = 0;
      activeHeldBtn = 0;
    } else {
      if (detected == candBtn) {
        if (candHits < 10) candHits++;
      } else {
        candBtn = detected;
        candHits = 1;
      }
      if (candHits >= 2 && activeHeldBtn != detected && (now - lastKeyTriggerMs > 180)) {
        activeHeldBtn = detected;
        lastKeyTriggerMs = now;
        lastBtnId = detected;
        btnSeq++;
        pendingBleBtnPush = true;
      }
    }
  }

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

  if (now - lastSampleMs >= cfg.txIntervalMs) {
    uint32_t dt = now - lastSampleMs;
    lastSampleMs = now;
    float dtSec = dt / 1000.0f;

    noInterrupts();
    uint32_t pRpm = rpmPulses; rpmPulses = 0;
    uint32_t pSpd = spdPulses; spdPulses = 0;
    uint32_t odoPulses = totalSpdPulses; totalSpdPulses = 0;
    uint32_t ageRpmUs = micros() - lastRpmUs;
    uint32_t ageSpdUs = micros() - lastSpdUs;
    interrupts();

    rpmBuckets[pulseBucketIdx] = pRpm;
    spdBuckets[pulseBucketIdx] = pSpd;
    pulseBucketIdx = (pulseBucketIdx + 1) % PULSE_BUCKETS;

    uint32_t sumRpm = 0, sumSpd = 0;
    for (uint8_t i = 0; i < PULSE_BUCKETS; i++) {
      sumRpm += rpmBuckets[i];
      sumSpd += spdBuckets[i];
    }

    float windowSec = (PULSE_BUCKETS * (float)cfg.txIntervalMs) / 1000.0f;
    rpmHz = (ageRpmUs > 800000UL || windowSec <= 0.01f) ? 0.0f : ((float)sumRpm / windowSec);
    spdHz = (ageSpdUs > 1200000UL || windowSec <= 0.01f) ? 0.0f : ((float)sumSpd / windowSec);

    curRpm = (int)((rpmHz * 60.0f) / cfg.rpmPulsesPerRev);
    if (curRpm < cfg.rpmMinCutoff) curRpm = 0;

    curSpeedKmh = (int)((spdHz * 3600.0f) / cfg.spdPulsesPerKm);
    if (odoPulses > 0) {
      cfg.odometerKm += (double)odoPulses / (double)cfg.spdPulsesPerKm;
    }

    rawVoltMv = readAdcMvAvg(PIN_ADC_VOLT);
    rawFuelMv = readAdcMvAvg(PIN_ADC_FUEL);
    rawOilPMv = readAdcMvAvg(PIN_ADC_OIL_P);
    rawOilTMv = readAdcMvAvg(PIN_ADC_OIL_T);

    curVolt = (rawVoltMv / 1000.0f) * cfg.voltDivRatio;

    const float fuelPcts[4] = {0.0f, 33.0f, 66.0f, 100.0f};
    float rawFuel = mapCurve4(rawFuelMv, cfg.fuelMv, fuelPcts, 0.0f, 100.0f);
    emaFuel = applyEma(emaFuel, rawFuel, cfg.fuelSmoothSec, dtSec);
    curFuel = (int)roundf(emaFuel);

    float rawOilP = mapLinearClamped(rawOilPMv, cfg.oilPMvZero, cfg.oilPMvMax, 0.0f, cfg.oilPMaxBar, 0.0f, 10.0f);
    emaOilP = applyEma(emaOilP, rawOilP, cfg.oilSmoothSec, dtSec);
    curOilP = emaOilP;

    float rawOilT = mapCurve4(rawOilTMv, cfg.oilTMv, cfg.oilTDeg, -20.0f, 160.0f);
    emaOilT = applyEma(emaOilT, rawOilT, cfg.oilSmoothSec, dtSec);
    curOilT = (int)roundf(emaOilT);

    curRear  = readDig(PIN_REAR, 0);
    curLock  = readDig(PIN_LOCK, 1);
    curLow   = readDig(PIN_LOW, 2);
    curBrake = readDig(PIN_BRAKE, 3);
    curTurnL = readDig(PIN_TURN_L, 4);
    curTurnR = readDig(PIN_TURN_R, 5);
    curHaz   = readDig(PIN_HAZ, 6);
    curRev   = readDig(PIN_REVERSE, 7);

    // Концевики 1..4 передач (по умолчанию активен LOW к GND, настраивается через gInvMask)
    bool g1High = digitalRead(PIN_GEAR_1) == HIGH;
    bool g2High = digitalRead(PIN_GEAR_2) == HIGH;
    bool g3High = digitalRead(PIN_GEAR_3) == HIGH;
    bool g4High = digitalRead(PIN_GEAR_4) == HIGH;
    curG1 = ((cfg.gearInvMask >> 0) & 1) ? !g1High : g1High;
    curG2 = ((cfg.gearInvMask >> 1) & 1) ? !g2High : g2High;
    curG3 = ((cfg.gearInvMask >> 2) & 1) ? !g3High : g3High;
    curG4 = ((cfg.gearInvMask >> 3) & 1) ? !g4High : g4High;
    if (curG1 || curG2 || curG3 || curG4) {
      gearSwitchesDetected = true;
    }

    if (curLow) {
      curGear = "L";
    } else if (curRev) {
      curGear = "R";
    } else if (curG1) {
      curGear = "1";
    } else if (curG2) {
      curGear = "2";
    } else if (curG3) {
      curGear = "3";
    } else if (curG4) {
      curGear = "4";
    } else if (cfg.gearMode == 1 || (cfg.gearMode == 0 && gearSwitchesDetected)) {
      curGear = "N";
    } else {
      if (curSpeedKmh < 3) curGear = "N";
      else if (curSpeedKmh < 18) curGear = "1";
      else if (curSpeedKmh < 38) curGear = "2";
      else if (curSpeedKmh < 62) curGear = "3";
      else curGear = "4";
    }
  }

  if (bleClientConnected && (pendingBleBtnPush || (now - lastBleMs >= cfg.txIntervalMs))) {
    lastBleMs = now;
    pendingBleBtnPush = false;
    String json = buildTelemetryJson() + "\n";
    bleTxChar->setValue(json.c_str());
    bleTxChar->notify();
  }

  if (now - lastOdoSaveMs > 60000) {
    lastOdoSaveMs = now;
    prefs.begin("luazdash", false);
    prefs.putDouble("odoKm", cfg.odometerKm);
    prefs.end();
  }
}
