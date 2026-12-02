package com.example

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.DashboardViewModel
import com.example.ui.screens.MainClusterScreen
import com.example.ui.screens.WebDashboardScreen
import com.example.ui.theme.LuazDashboardTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {

    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LuazDashboardTheme {
                val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val webSession by viewModel.webSession.collectAsStateWithLifecycle()
                val wifiConnected by viewModel.wifiConnected.collectAsStateWithLifecycle()
                val wifiStatus by viewModel.wifiStatus.collectAsStateWithLifecycle()
                val wifiDevices by viewModel.wifiDevices.collectAsStateWithLifecycle()
                val btConnected by viewModel.btConnected.collectAsStateWithLifecycle()
                val btScanning by viewModel.btScanning.collectAsStateWithLifecycle()
                val btStatus by viewModel.btStatus.collectAsStateWithLifecycle()
                val btDevices by viewModel.btDevices.collectAsStateWithLifecycle()
                val navState by viewModel.navState.collectAsStateWithLifecycle()
                val testBenchActive by viewModel.testBenchActive.collectAsStateWithLifecycle()
                val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

                val view = LocalView.current
                LaunchedEffect(settings.hideSystemBars, webSession.active) {
                    val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    if (settings.hideSystemBars) {
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }
                }

                val customMaps = remember(settings.customMapsSerialized) {
                    viewModel.parseCustomMaps(settings.customMapsSerialized)
                }

                val blePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { grants ->
                    if (grants.values.any { it }) {
                        viewModel.startBleDiscovery()
                    }
                }

                val locationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { grants ->
                    if (grants.values.any { it }) {
                        viewModel.navProvider.startIfPermitted()
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.externalBrowserEvent.collectLatest { url ->
                        viewModel.openUrlInExternalBrowser(url)
                    }
                }

                if (webSession.active) {
                    WebDashboardScreen(
                        url = webSession.url,
                        title = webSession.title,
                        hideSystemBars = settings.hideSystemBars,
                        telemetryJsonProvider = { viewModel.telemetry.value.toJsonString() },
                        onToggleSystemBars = { viewModel.setHideSystemBars(!settings.hideSystemBars) },
                        onCloseToNative = { viewModel.closeWebInterface() },
                        onOpenExternalBrowser = { url -> viewModel.openUrlInExternalBrowser(url) }
                    )
                } else {
                    MainClusterScreen(
                        telemetry = telemetry,
                        settings = settings,
                        customMaps = customMaps,
                        wifiConnected = wifiConnected,
                        wifiStatus = wifiStatus,
                        wifiDevices = wifiDevices,
                        btConnected = btConnected,
                        btScanning = btScanning,
                        btStatus = btStatus,
                        btDevices = btDevices,
                        navState = navState,
                        mediaController = viewModel.mediaController,
                        testBenchActive = testBenchActive,
                        statusBanner = statusBanner,
                        localWebUrl = viewModel.getLocalWebUrl(),
                        onDismissBanner = { viewModel.dismissBanner() },
                        onConnectWifi = { host, port -> viewModel.connectWifi(host, port) },
                        onDisconnectAll = { viewModel.disconnectAll() },
                        onScanBle = {
                            if (viewModel.bluetoothClient.hasScanPermission()) {
                                viewModel.startBleDiscovery()
                            } else {
                                val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_SCAN,
                                        Manifest.permission.BLUETOOTH_CONNECT
                                    )
                                } else {
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                }
                                blePermissionLauncher.launch(perms)
                            }
                        },
                        onConnectBtDevice = { dev ->
                            if (viewModel.bluetoothClient.hasConnectPermission()) {
                                viewModel.connectBluetoothDevice(dev)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                blePermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_SCAN
                                    )
                                )
                            }
                        },
                        onRequestLocationPermission = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onAddCustomMap = { entry -> viewModel.addCustomMapEntry(entry) },
                        onRemoveCustomMap = { id -> viewModel.removeCustomMapEntry(id) },
                        onOpenWebNow = { viewModel.launchWebInterface() },
                        onSetAutoConnectWifi = { viewModel.setAutoConnectWifi(it) },
                        onSetAutoLaunchWeb = { viewModel.setAutoLaunchWeb(it) },
                        onSetPreferEsp32Web = { viewModel.setPreferEsp32Web(it) },
                        onSetWebTarget = { viewModel.setWebLaunchTarget(it) },
                        onSetLayoutMode = { viewModel.setLayoutMode(it) },
                        onSetHideSystemBars = { viewModel.setHideSystemBars(it) },
                        onSetInclinometerStyle = { viewModel.setInclinometerStyle(it) },
                        onCalibrateInclinometerZero = { viewModel.calibrateInclinometerZero() },
                        onResetInclinometerCalibration = { viewModel.resetInclinometerCalibration() },
                        onSelectMapApp = { id -> viewModel.setSelectedMapAppId(id) },
                        onToggleTestBench = { viewModel.toggleTestBench() },
                        onToggleTestFlag = { viewModel.toggleTestFlag(it) }
                    )
                }
            }
        }
    }
}
