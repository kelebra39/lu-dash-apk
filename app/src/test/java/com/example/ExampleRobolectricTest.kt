package com.example

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.connectivity.NavigationState
import com.example.connectivity.PhoneSensorData
import androidx.compose.ui.test.onNodeWithText
import com.example.model.BrightnessOutput
import com.example.model.DashboardSettings
import com.example.model.TelemetrySource
import com.example.model.TripSummaryStats
import com.example.model.VehicleTelemetry
import com.example.ui.components.MenuSettingsPage
import com.example.ui.components.SettingsCategory
import com.example.ui.theme.LuazDashboardTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ЛуАЗ Панель", appName)
  }

  @Test
  fun `opening all settings categories including vehicle maintenance does not crash`() {
    composeTestRule.setContent {
      LuazDashboardTheme {
        MenuSettingsPage(
          telemetry = VehicleTelemetry(),
          settings = DashboardSettings(),
          customMaps = emptyList(),
          phoneSensors = PhoneSensorData(),
          brightnessOutput = BrightnessOutput(-1f, -1, false, 0f, false),
          navState = NavigationState(),
          tripSummary = TripSummaryStats(),
          logSamples = emptyList(),
          wifiConnected = false,
          wifiStatus = "Офлайн",
          wifiDevices = emptyList(),
          btConnected = false,
          btScanning = false,
          btStatus = "Офлайн",
          btDevices = emptyList(),
          testBenchActive = false,
          localWebUrl = "http://127.0.0.1:8080/",
          onCloseMenu = {},
          onConnectWifi = { _, _ -> },
          onDisconnectAll = {},
          onScanBle = {},
          onConnectBtDevice = {},
          onOpenWebNow = {},
          onSetAutoConnectWifi = {},
          onSetAutoLaunchWeb = {},
          onSetPreferEsp32Web = {},
          onSetWebTarget = {},
          onSetLayoutMode = {},
          onSetMainClusterTheme = {},
          onSetDoubleTapAction = {},
          onSetOrientationMode = {},
          onSetBrightnessMode = {},
          onSetNightDimmerLevel = {},
          onSetBrightnessBounds = { _, _, _ -> },
          onSetPerformanceProfile = {},
          onSetIgnitionPowerMode = {},
          onSetTripAutoPopupMode = {},
          onSetLogIntervalMode = {},
          onDoubleTap = {},
          onTripleTap = {},
          onSetHideSystemBars = {},
          onSetInclinometerStyle = {},
          onCalibrateInclinometerZero = {},
          onResetInclinometerCalibration = {},
          onSelectMapApp = {},
          onAddCustomMap = {},
          onRemoveCustomMap = {},
          onToggleTestBench = {},
          onSetButtonAction = { _, _ -> },
          onTriggerSteeringButton = {},
          onSaveButtonsAndInvMask = { _, _, _ -> },
          onSetOdometerBaseKm = {},
          onAdjustOdometerKm = {},
          onResetTripKm = {},
          onSetWheelConfig = { _, _, _ -> },
          onSetServiceNodeInterval = { _, _ -> },
          onMarkServiceNodeDoneNow = {},
          onSetVehicleSpecsAndAlerts = { _, _, _, _, _, _, _, _, _ -> }
        )
      }
    }

    composeTestRule.waitForIdle()
    SettingsCategory.entries.forEach { cat ->
      val catTag = "settings_cat_${cat.name.lowercase()}"
      composeTestRule.onNodeWithTag(catTag).performScrollTo().performClick()
      composeTestRule.waitForIdle()
      if (cat == SettingsCategory.APPEARANCE) {
        composeTestRule.onNodeWithTag("dropdown_splash_duration").performScrollTo().assertIsDisplayed()
      }
      if (cat == SettingsCategory.VEHICLE) {
        composeTestRule.onNodeWithTag("odometer_input_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fuel_warn_input_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("volt_min_input_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("volt_max_input_field").performScrollTo().assertIsDisplayed()
      }
      if (cat == SettingsCategory.ESP32) {
        composeTestRule.onNodeWithTag("esp32_ota_pick_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("esp32_apply_runtime_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("esp32_tab_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("esp32_calibration_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("esp32_tab_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("esp32_copy_sketch_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("esp32_sketch_preview_box").performScrollTo().assertIsDisplayed()
      }
      composeTestRule.onNodeWithTag("menu_back_category_button").performClick()
      composeTestRule.waitForIdle()
    }
  }

  @Test
  @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
  fun `offroad tactic cluster renders compass badge odometer and bottom pitch roll clearly`() {
    val rollState = androidx.compose.runtime.mutableStateOf(-9f)
    val lowGearState = androidx.compose.runtime.mutableStateOf(true)
    composeTestRule.setContent {
      LuazDashboardTheme {
        androidx.compose.foundation.layout.Box(
          modifier = androidx.compose.ui.Modifier.size(width = 960.dp, height = 540.dp)
        ) {
          com.example.ui.components.OffroadTacticClusterView(
            telemetry = VehicleTelemetry(
              speedKmh = 46,
              rpm = 2400,
              gear = "4",
              lowGearEngaged = lowGearState.value,
              brakesEngaged = true,
              hazardLights = true,
              headingDeg = 215f,
              odometerKm = 12345.6,
              pitchDeg = 7f,
              rollDeg = rollState.value
            ),
            inclinometerStyle = 0,
            isWide = true,
            currentTime = "14:25",
            onToggleTestFlag = {},
            onCompassClick = {},
            onInclinometerClick = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("compass_horizon_tape").assertIsDisplayed()
    composeTestRule.onNodeWithTag("compass_heading_badge", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("tactic_odometer_text").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tactic_top_brake_lamp").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tactic_top_hazard_lamp").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tactic_bottom_pitch").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tactic_bottom_roll").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tactic_gear_badge").assertIsDisplayed()
    composeTestRule.onNodeWithText("L", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("tactic_bottom_clock", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("14:25", useUnmergedTree = true).assertIsDisplayed()

    val brakeBounds = composeTestRule.onNodeWithTag("tactic_top_brake_lamp").fetchSemanticsNode().boundsInRoot
    val hazBounds = composeTestRule.onNodeWithTag("tactic_top_hazard_lamp").fetchSemanticsNode().boundsInRoot
    val pitchBounds = composeTestRule.onNodeWithTag("tactic_bottom_pitch").fetchSemanticsNode().boundsInRoot
    val rollBounds = composeTestRule.onNodeWithTag("tactic_bottom_roll").fetchSemanticsNode().boundsInRoot
    val oilPressBounds = composeTestRule.onNodeWithText("ДАВЛ. МАСЛА", useUnmergedTree = true)
      .fetchSemanticsNode().boundsInRoot
    val oilTempBounds = composeTestRule.onNodeWithText("ТЕМП. МАСЛА", useUnmergedTree = true)
      .fetchSemanticsNode().boundsInRoot
    val voltBounds = composeTestRule.onNodeWithText("БОРТСЕТЬ", useUnmergedTree = true)
      .fetchSemanticsNode().boundsInRoot
    val fuelBounds = composeTestRule.onNodeWithText("БАК", useUnmergedTree = true)
      .fetchSemanticsNode().boundsInRoot
    val initialBounds = composeTestRule.onNodeWithTag("tactic_bottom_clock")
      .fetchSemanticsNode().boundsInRoot

    org.junit.Assert.assertTrue("Brake lamp should be left of hazard lamp", brakeBounds.left < hazBounds.left)
    org.junit.Assert.assertTrue("Pitch should be inside left wing left of center brake lamp", pitchBounds.right < brakeBounds.left)
    org.junit.Assert.assertTrue("Roll should be inside right wing right of center hazard lamp", rollBounds.left > hazBounds.right)
    org.junit.Assert.assertTrue("Pitch should sit vertically between oil pressure and oil temp", pitchBounds.top > oilPressBounds.bottom && pitchBounds.bottom < oilTempBounds.top)
    org.junit.Assert.assertTrue("Roll should sit vertically between voltage and fuel", rollBounds.top > voltBounds.bottom && rollBounds.bottom < fuelBounds.top)
    assertEquals(pitchBounds.bottom, rollBounds.bottom, 2f)

    lowGearState.value = false
    rollState.value = -18f
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("4", useUnmergedTree = true).assertIsDisplayed()
    val updatedBounds = composeTestRule.onNodeWithTag("tactic_bottom_clock")
      .fetchSemanticsNode().boundsInRoot
    assertEquals(initialBounds.left, updatedBounds.left, 0.5f)
    assertEquals(initialBounds.right, updatedBounds.right, 0.5f)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
  fun `retro rally cluster renders zero oil pressure empty fuel and voltage alarm clearly`() {
    composeTestRule.setContent {
      LuazDashboardTheme {
        androidx.compose.foundation.layout.Box(
          modifier = androidx.compose.ui.Modifier.size(width = 960.dp, height = 540.dp)
        ) {
          com.example.ui.components.RetroRallyClusterView(
            telemetry = VehicleTelemetry(
              speedKmh = 52,
              rpm = 2800,
              oilPressureBar = 0.0f,
              oilTempC = 118,
              fuelPercent = 0,
              voltage = 9.8f,
              pitchDeg = 6f,
              rollDeg = -5f,
              dataSource = TelemetrySource.ESP32_WIFI
            ),
            currentTime = "12:30",
            inclinometerStyle = 4,
            isWide = true,
            tempWarningC = 110,
            oilPressureMinBar = 1.0f,
            fuelWarningPercent = 15,
            voltageMinV = 11.5f,
            voltageMaxV = 15.2f,
            onToggleTestFlag = {},
            onCompassClick = {},
            onInclinometerClick = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_retro_rally").assertIsDisplayed()
    composeTestRule.onNodeWithText("ДАВЛ. МАСЛА", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("0,0 бар", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("БАК", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("0 %", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("БОРТСЕТЬ", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("9,8 В", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("rally_bottom_clock", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("12:30", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
  fun `luaz classic cluster renders compass enlarged emblems and large inclinometer clearly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val mediaController = com.example.connectivity.MediaPlaybackController(context)
    composeTestRule.setContent {
      LuazDashboardTheme {
        androidx.compose.foundation.layout.Box(
          modifier = androidx.compose.ui.Modifier.size(width = 960.dp, height = 540.dp)
        ) {
          com.example.ui.screens.MainClusterScreen(
            telemetry = VehicleTelemetry(
              speedKmh = 48,
              rpm = 2500,
              headingDeg = 135f,
              pitchDeg = 8f,
              rollDeg = -6f,
              rearAxleEngaged = true,
              diffLockEngaged = true,
              lowGearEngaged = true,
              brakesEngaged = false,
              dataSource = TelemetrySource.ESP32_WIFI
            ),
            settings = DashboardSettings(
              mainClusterTheme = com.example.model.MainClusterTheme.CLASSIC_AMBER,
              layoutMode = com.example.model.DashboardLayoutMode.FULL_MAIN,
              orientationMode = com.example.model.AppOrientationMode.LANDSCAPE
            ),
            customMaps = emptyList(),
            phoneSensors = PhoneSensorData(),
            brightnessOutput = BrightnessOutput(-1f, -1, false, 0f, false),
            tripSummary = TripSummaryStats(),
            logSamples = emptyList(),
            showTripSummaryDialog = false,
            wifiConnected = false,
            wifiStatus = "Офлайн",
            wifiDevices = emptyList(),
            btConnected = false,
            btScanning = false,
            btStatus = "Офлайн",
            btDevices = emptyList(),
            navState = NavigationState(),
            mediaController = mediaController,
            testBenchActive = false,
            statusBanner = null,
            selectedRightTab = 0,
            portraitRightPaneOpen = false,
            settingsMenuOpen = false,
            localWebUrl = "http://127.0.0.1:8080/",
            onDismissBanner = {},
            onSelectRightTab = {},
            onSetPortraitRightPaneOpen = {},
            onSetSettingsMenuOpen = {},
            onSetButtonAction = { _, _ -> },
            onTriggerSteeringButton = {},
            onSaveButtonsAndInvMask = { _, _, _ -> },
            onConnectWifi = { _, _ -> },
            onDisconnectAll = {},
            onScanBle = {},
            onConnectBtDevice = {},
            onRequestLocationPermission = {},
            onAddCustomMap = {},
            onRemoveCustomMap = {},
            onOpenWebNow = {},
            onSetAutoConnectWifi = {},
            onSetAutoLaunchWeb = {},
            onSetPreferEsp32Web = {},
            onSetWebTarget = {},
            onSetLayoutMode = {},
            onSetMainClusterTheme = {},
            onSetDoubleTapAction = {},
            onSetOrientationMode = {},
            onSetBrightnessMode = {},
            onSetNightDimmerLevel = {},
            onSetBrightnessBounds = { _, _, _ -> },
            onSetPerformanceProfile = {},
            onSetIgnitionPowerMode = {},
            onSetTripAutoPopupMode = {},
            onSetLogIntervalMode = {},
            onDoubleTap = {},
            onTripleTap = {},
            onSetHideSystemBars = {},
            onSetInclinometerStyle = {},
            onCalibrateInclinometerZero = {},
            onResetInclinometerCalibration = {},
            onSelectMapApp = {},
            onToggleTestBench = {},
            onToggleTestFlag = {},
            onSetOdometerBaseKm = {},
            onAdjustOdometerKm = {},
            onResetTripKm = {},
            onSetWheelConfig = { _, _, _ -> },
            onSetServiceNodeInterval = { _, _ -> },
            onMarkServiceNodeDoneNow = {},
            onSetVehicleSpecsAndAlerts = { _, _, _, _, _, _, _, _, _ -> }
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("compass_horizon_tape").assertIsDisplayed()
    composeTestRule.onNodeWithTag("compass_heading_badge", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("classic_inclinometer_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("rear_axle_indicator").assertIsDisplayed()
    composeTestRule.onNodeWithTag("diff_lock_indicator").assertIsDisplayed()
    composeTestRule.onNodeWithTag("low_range_indicator").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brake_indicator").assertIsDisplayed()

    val incBounds = composeTestRule.onNodeWithTag("classic_inclinometer_card").fetchSemanticsNode().boundsInRoot
    val rearBounds = composeTestRule.onNodeWithTag("rear_axle_indicator").fetchSemanticsNode().boundsInRoot
    org.junit.Assert.assertTrue("Enlarged inclinometer should be >= 60px tall", incBounds.height >= 60f)
    org.junit.Assert.assertTrue("Enlarged emblem should be >= 60px tall", rearBounds.height >= 60f)
  }

  @Test
  fun `default settings open full main panel and serialize splash duration cleanly`() {
    val defaults = DashboardSettings()
    assertEquals(com.example.model.DashboardLayoutMode.FULL_MAIN, defaults.layoutMode)
    assertEquals(5, defaults.splashDurationSec)

    val custom = defaults.copy(
      splashDurationSec = 9,
      mainClusterTheme = com.example.model.MainClusterTheme.OFFROAD_TACTIC
    )
    val json = com.example.data.BackupSerializer.exportToJson(custom)
    val restored = com.example.data.BackupSerializer.importFromJson(json)
    assertEquals(9, restored?.splashDurationSec)
    assertEquals(com.example.model.MainClusterTheme.OFFROAD_TACTIC, restored?.mainClusterTheme)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
  fun `disengaged rear drive and diff lock hide cleanly without shifting compass`() {
    val rearState = androidx.compose.runtime.mutableStateOf(false)
    val lockState = androidx.compose.runtime.mutableStateOf(false)
    composeTestRule.setContent {
      LuazDashboardTheme {
        androidx.compose.foundation.layout.Box(
          modifier = androidx.compose.ui.Modifier.size(width = 960.dp, height = 540.dp)
        ) {
          com.example.ui.components.OffroadTacticClusterView(
            telemetry = VehicleTelemetry(
              speedKmh = 40,
              rpm = 2200,
              headingDeg = 90f,
              rearAxleEngaged = rearState.value,
              diffLockEngaged = lockState.value,
              dataSource = TelemetrySource.ESP32_WIFI
            ),
            inclinometerStyle = 1,
            isWide = true,
            onToggleTestFlag = {},
            onCompassClick = {},
            onInclinometerClick = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    val offBounds = composeTestRule.onNodeWithTag("compass_horizon_tape")
      .fetchSemanticsNode().boundsInRoot

    rearState.value = true
    lockState.value = true
    composeTestRule.waitForIdle()
    val onBounds = composeTestRule.onNodeWithTag("compass_horizon_tape")
      .fetchSemanticsNode().boundsInRoot

    assertEquals(offBounds.left, onBounds.left, 1f)
    assertEquals(offBounds.right, onBounds.right, 1f)
  }

  @Test
  fun `esp32 sketch builder injects custom pins network names and validates conflicts`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val template = context.assets.open("esp32/luaz969m_esp32_telemetry.ino").bufferedReader().use { it.readText() }
    val customSettings = DashboardSettings(
      esp32ApSsid = "LuAZ-Trophy-AP",
      esp32BleName = "LuAZ-Trophy-BLE",
      esp32GearMode = 1,
      esp32RpmMinCutoff = 220,
      esp32Pins = com.example.model.Esp32PinConfig(pinRpm = 21, pinSpd = 19, pinGear1 = 23)
    )
    val generated = com.example.data.Esp32SketchBuilder.buildCustomizedSketch(template, customSettings)
    org.junit.Assert.assertTrue(generated.contains("#define PIN_RPM 21"))
    org.junit.Assert.assertTrue(generated.contains("#define PIN_SPD 19"))
    org.junit.Assert.assertTrue(generated.contains("#define DEFAULT_AP_SSID \"LuAZ-Trophy-AP\""))
    org.junit.Assert.assertTrue(generated.contains("#define DEFAULT_BLE_NAME \"LuAZ-Trophy-BLE\""))
    org.junit.Assert.assertTrue(generated.contains("uint8_t gearMode = 1;"))
    org.junit.Assert.assertTrue(generated.contains("uint16_t rpmMinCutoff = 220;"))

    val warnings = com.example.data.Esp32SketchBuilder.validatePins(customSettings.esp32Pins)
    org.junit.Assert.assertTrue("Should detect duplicate GPIO 23", warnings.any { it.contains("GPIO 23") })

    val flashConflict = com.example.data.Esp32SketchBuilder.validatePins(
      com.example.model.Esp32PinConfig(pinRear = 6, pinVolt = 25)
    )
    org.junit.Assert.assertTrue("Should flag SPI flash pin GPIO 6", flashConflict.any { it.contains("GPIO 6") })
    org.junit.Assert.assertTrue("Should flag non-ADC1 analog pin GPIO 25", flashConflict.any { it.contains("ADC1") })
  }
}
