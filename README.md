**«ЛуАЗ Панель»** (`lu-dash-apk`, `com.aistudio.luazdash.xkvmpz`) — это нативное Android-приложение (Kotlin + Jetpack Compose) и сопутствующая прошивка для микроконтроллера **ESP32**, превращающие смартфон или планшет (начиная с Android 7.0 / API 24, включая старые планшеты вроде Nexus 7) в полноценную **цифровую приборную панель и бортовой компьютер для автомобиля ЛуАЗ-969М**.

Приложение получает телеметрию с датчиков автомобиля через **ESP32** (по **Wi-Fi** или **Bluetooth BLE / Classic SPP**), дополняет её данными встроенных датчиков самого устройства (GPS, гироскоп/акселерометр, магнитометр, датчик освещённости), отображает приборы в нескольких темах оформления, ведёт учёт пробега, ТО и логов поездок, а также позволяет калибровать датчики и обновлять прошивку ESP32 «по воздуху» (OTA) прямо с экрана планшета.

---

## Подробное объяснение репозитория

### 1. Общая структура и стек технологий
- **Язык и UI:** Kotlin (`2.4.21`), Jetpack Compose (Material 3), `minSdk = 24`, `targetSdk = 36`, сборка на Android Gradle Plugin `9.1.1` / Gradle `9.3.1` ([app/build.gradle.kts](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/build.gradle.kts), [gradle/libs.versions.toml](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/gradle/libs.versions.toml)).
- **Хранение данных и сеть:** `AndroidX DataStore Preferences` (настройки), `OkHttp 4.10.0` (WebSocket/HTTP-клиент к ESP32), `Kotlin Coroutines`.
- **Дополнительно в репозитории:**
  - В [app/src/main/assets/esp32/luaz969m_esp32_telemetry.ino](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/assets/esp32/luaz969m_esp32_telemetry.ino) лежит готовый скетч прошивки для ESP32 (`v2.2 OTA`).
  - В [app/src/main/assets/web/index.html](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/assets/web/index.html) находится альтернативный веб-интерфейс панели.
  - Папка `public/assets/aistudio/` содержит статические изображения/материалы из исходного шаблона проекта, не участвующие напрямую в Android-сборке.

---

### 2. Как устроено приложение внутри (по слоям)

#### А. Модели данных и калибровка (`model/` и `data/`)
- **[VehicleTelemetry.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/model/VehicleTelemetry.kt)** — описывает состояние автомобиля (`VehicleTelemetry`), настройки (`DashboardSettings`), сырые показания АЦП/частот (`Esp32RawTelemetry`), распиновку (`Esp32PinConfig`), статистику поездки (`TripSummaryStats`) и параметры автояркости:
  - основные величины: скорость, обороты, включённая передача (включая `L` — понижающую и `R` — заднюю), одометр, напряжение бортсети, топливо (%), давление и температура масла;
  - дискретные индикаторы ЛуАЗ: подключение заднего моста, блокировка дифференциала, понижающая передача, тормоз/ручник, левый/правый поворотники, аварийная сигнализация;
  - пространственные данные: тангаж, крен, курс (компас), продольное и боковое ускорение (G-метр);
  - бортовой учёт: журнал ТО по 4 узлам ЛуАЗ (двигатель, КПП, бортовые редукторы/ступицы, шприцевание), расчёт запаса хода по остатку топлива и среднему расходу, 4-точечные калибровочные таблицы датчиков.
- **[TelemetryParser.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/model/TelemetryParser.kt)** — разбирает входящие пакеты от ESP32 как в JSON, так и в формате `key=value` (основная телеметрия, `/api/raw`, `/api/info`, `/api/config`).
- **[SettingsRepository.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/data/SettingsRepository.kt)** и **[BackupSerializer.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/data/BackupSerializer.kt)** — сохраняют все настройки в `DataStore` (`luaz_dash_settings`) и позволяют экспортировать/импортировать конфигурацию в JSON.
- **[Esp32SketchBuilder.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/data/Esp32SketchBuilder.kt)** — встроенный конфигуратор прошивки: проверяет выбранные GPIO-пины ESP32 (конфликты, flash-пины 6–11, требования `ADC1` при включённом Wi-Fi, отсутствие `INPUT_PULLUP` на входах 34–39) и подставляет пользовательские пины и параметры прямо в шаблон `.ino`-скетча.

#### Б. Связь с ESP32, датчики устройства и системные сервисы (`connectivity/`)
- **[Esp32WifiClient.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/connectivity/Esp32WifiClient.kt)**:
  - автоматически отслеживает появление Wi-Fi сети (`ConnectivityManager`) и ищет плату через mDNS (`NsdManager`, `_http._tcp.`);
  - подключается к ESP32 по WebSocket (`/ws`), а если WebSocket недоступен — автоматически переходит на частый HTTP-опрос `/api/telemetry` (каждые ~80 мс);
  - умеет запрашивать сырые значения милливольт/герц (`/api/raw`), системную информацию платы (`/api/info`), сохранять калибровки в NVS (`/api/save`) и заливать `.bin`-прошивку по OTA (`/api/ota`).
- **[Esp32BluetoothClient.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/connectivity/Esp32BluetoothClient.kt)** — поддерживает как **BLE** через стандартный сервис Nordic UART (`6E400001-...`), так и классический **Bluetooth SPP** (`00001101-...`), с корректной обработкой разрешений для старых версий Android и Android 12+.
- **[LocalWebDashboardServer.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/connectivity/LocalWebDashboardServer.kt)** — поднимает локальный HTTP-сервер на `127.0.0.1:8765`, раздавая `assets/web/index.html` и живой поток `/api/telemetry` как для встроенного `WebView`, так и для внешнего браузера (Chrome).
- **[PhoneSensorProvider.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/connectivity/PhoneSensorProvider.kt)** — считывает с самого планшета/телефона углы наклона (крен/тангаж с функцией калибровки нуля «0°»), компас, линейные перегрузки (G-метр) и освещённость (`TYPE_LIGHT`) для логарифмической автояркости и ночного фильтра.
- **[NavigationLocationProvider.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/connectivity/NavigationLocationProvider.kt)** и **[MapAppHelper.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/connectivity/MapAppHelper.kt)** — дают GPS-координаты, трек и GPS-скорость (в том числе для автоматической тарировки импульсов спидометра), а также быстрый запуск установленных навигаторов (Яндекс Карты/Навигатор, 2ГИС, OsmAnd, Organic Maps, Google Maps, Waze, Navitel).
- **[MediaPlaybackController.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/connectivity/MediaPlaybackController.kt)** — управление музыкой (след./пред. трек, пауза/пуск, громкость), которое можно привязать к резистивным подрулевым кнопкам автомобиля через ESP32 (`SteeringAction`).
- **[TelemetryLogger.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/connectivity/TelemetryLogger.kt)** — записывает до 400 точек в память и сохраняет журнал поездок в CSV (`luaz_logs/telemetry_log.csv`, с автоограничением объёма до ~1.5 МБ для экономии памяти старых устройств).
- **[ApkShareHelper.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/connectivity/ApkShareHelper.kt)** — позволяет прямо из интерфейса приложения передать установленный APK на другое устройство через `FileProvider`.

#### В. Интерфейс, логика и экраны (`MainActivity.kt`, `ui/`)
- **[MainActivity.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/MainActivity.kt)** — управляет полноэкранным режимом (`hideSystemBars`), принудительной или автоматической ориентацией экрана, яркостью, ночным диммером (включая красный ночной фильтр), а также отслеживает подключение/отключение внешнего питания USB/12В (`ACTION_POWER_CONNECTED` / `DISCONNECTED`) для логики «зажигания» и показа итогов поездки (`TripSummaryDialog`).
- **[DashboardViewModel.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/ui/DashboardViewModel.kt)** — связывает воедино данные от ESP32, датчики телефона, встроенный режим «Тестового стенда» (симуляция без железа), одометр, логирование, обработку 6 подрулевых кнопок и переключение между нативным UI и Web-панелью.
- **[MainClusterScreen.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/ui/screens/MainClusterScreen.kt)** и `ui/components/` — реализуют:
  - **3 темы приборной панели:** *1. ЛуАЗ Классик*, *2. Офроуд Тактик*, *3. Ретро Ралли*;
  - **режимы экрана:** полноэкранный (`FULL_MAIN`) и сплит (`SPLIT_DUAL`) с правой панелью вкладок (инклинометр, G-метр, карта/навигация, плеер, хаб ESP32, журнал поездок);
  - **профили производительности** (включая `ECO_LEGACY` для Nexus 7 2012);
  - **хаб настройки ESP32:** просмотр живых АЦП (мВ) и битовых масок концевиков, обучение 6 резистивных кнопок (KEY1/KEY2), калибровка скорости по GPS или соседнему авто, сохранение параметров в энергонезависимую память ESP32, генератор скетча и OTA-прошивка.
- **[WebDashboardScreen.kt](file:///C:/Users/Tony/.gemini/antigravity/scratch/lu-dash-apk/app/src/main/java/com/example/ui/screens/WebDashboardScreen.kt)** — встраивает веб-панель через `WebView` с JS-интерфейсом `LuazWebBridge` (получение телеметрии, возврат в нативный интерфейс, открытие меню и жесты тапов).

---

### 3. Аппаратная часть: прошивка ESP32 (`luaz969m_esp32_telemetry.ino`)
Прошивка для ESP32 рассчитана на прямое подключение к проводке ЛуАЗ-969М (через делители/оптроны):
- **Импульсные входы с прерываниями и антидребезгом:** тахометр (`PIN_RPM`) и спидометр (`PIN_SPD`);
- **Аналоговые входы (ADC1):** напряжение бортсети, датчик уровня топлива, давление масла, температура масла (с 4-точечной калибровкой и EMA-сглаживанием), а также 2 линии резистивных подрулевых кнопок (`KEY1`, `KEY2`, до 6 кнопок);
- **Дискретные входы:** задний мост, блокировка дифференциала, понижающая передача `L`, тормоз/ручник, левый/правый поворотники, аварийка, задний ход `R`, а также 4 концевика передач КПП (`1..4`);
- **Коммуникация:** поднимает точку доступа Wi-Fi (`LuAZ-969M-Dash` по умолчанию), HTTP-сервер с API + mDNS + OTA и BLE Nordic UART (`LuAZ-969M-ESP32`), а все калибровки хранит в энергонезависимой памяти (`Preferences` / NVS).

---

### 4. Итог
Это не заготовка «с нуля», а **почти полностью собранный программно-аппаратный комплекс**: мобильная приборная панель с нативным Compose-UI и дублирующим Web-интерфейсом, поддержкой двух беспроводных транспортов (Wi-Fi и Bluetooth), встроенным тестовым стендом, GPS/датчиками телефона и собственной настраиваемой прошивкой для ESP32. Для полного цикла работы на автомобиле достаточно собрать и залить на плату ESP32 скетч из `app/src/main/assets/esp32/luaz969m_esp32_telemetry.ino` (при необходимости изменив распиновку прямо через генератор внутри приложения) и установить собранный APK на планшет или смартфон.
