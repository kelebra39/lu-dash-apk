package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.TextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class LuazWebBridge(
    private val telemetryJsonProvider: () -> String,
    private val onReturnToNative: () -> Unit,
    private val onOpenMenu: () -> Unit,
    private val onToggleBars: () -> Unit,
    private val onDoubleTapAction: () -> Unit,
    private val onTripleTapAction: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun getTelemetryJson(): String = telemetryJsonProvider()

    @JavascriptInterface
    fun getClockTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    @JavascriptInterface
    fun returnToApp() {
        mainHandler.post { onReturnToNative() }
    }

    @JavascriptInterface
    fun openMenu() {
        mainHandler.post { onOpenMenu() }
    }

    @JavascriptInterface
    fun toggleBars() {
        mainHandler.post { onToggleBars() }
    }

    @JavascriptInterface
    fun onDoubleTap() {
        mainHandler.post { onDoubleTapAction() }
    }

    @JavascriptInterface
    fun onTripleTap() {
        mainHandler.post { onTripleTapAction() }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebDashboardScreen(
    url: String,
    title: String,
    hideSystemBars: Boolean,
    telemetryJsonProvider: () -> String,
    onToggleSystemBars: () -> Unit,
    onCloseToNative: () -> Unit,
    onOpenMenu: () -> Unit,
    onDoubleTap: () -> Unit,
    onTripleTap: () -> Unit,
    onOpenExternalBrowser: (String) -> Unit
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val isLocalDashboard = url.contains("127.0.0.1") || url.contains("localhost")

    val currentTelemetryProvider by rememberUpdatedState(telemetryJsonProvider)
    val currentCloseToNative by rememberUpdatedState(onCloseToNative)
    val currentOpenMenu by rememberUpdatedState(onOpenMenu)
    val currentToggleBars by rememberUpdatedState(onToggleSystemBars)
    val currentDoubleTap by rememberUpdatedState(onDoubleTap)
    val currentTripleTap by rememberUpdatedState(onTripleTap)

    val localHtml = remember(isLocalDashboard) {
        if (isLocalDashboard) {
            runCatching {
                context.assets.open("web/index.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrNull()
        } else {
            null
        }
    }

    BackHandler {
        if (webViewRef?.canGoBack() == true) {
            webViewRef?.goBack()
        } else {
            onCloseToNative()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClusterBg)
            .windowInsetsPadding(
                if (hideSystemBars) WindowInsets.displayCutout else WindowInsets.safeDrawing
            )
            .testTag("web_interface_screen")
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(AndroidColor.parseColor("#090B0F"))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    settings.useWideViewPort = !isLocalDashboard
                    settings.loadWithOverviewMode = !isLocalDashboard
                    addJavascriptInterface(
                        LuazWebBridge(
                            telemetryJsonProvider = { currentTelemetryProvider() },
                            onReturnToNative = { currentCloseToNative() },
                            onOpenMenu = { currentOpenMenu() },
                            onToggleBars = { currentToggleBars() },
                            onDoubleTapAction = { currentDoubleTap() },
                            onTripleTapAction = { currentTripleTap() }
                        ),
                        "LuazBridge"
                    )
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = false
                    }
                    if (isLocalDashboard && localHtml != null) {
                        loadDataWithBaseURL(url, localHtml, "text/html", "UTF-8", null)
                    } else {
                        loadUrl(url)
                    }
                    webViewRef = this
                }
            },
            update = { view ->
                if (!isLocalDashboard && view.url != url && url.isNotBlank()) {
                    view.loadUrl(url)
                }
            }
        )

        if (!isLocalDashboard) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ClusterSurface.copy(alpha = 0.88f))
                    .border(1.dp, ClusterBezel, RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onCloseToNative)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("close_web_ui_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "В приложение", tint = LuazAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Панель", fontFamily = Exo2FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = TextPrimary)
                }

                IconButton(
                    onClick = { webViewRef?.reload() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Обновить", tint = TextPrimary, modifier = Modifier.size(16.dp))
                }

                IconButton(
                    onClick = { onOpenExternalBrowser(url) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = "Открыть в браузере", tint = LuazAmber, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
