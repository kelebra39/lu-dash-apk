package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.connectivity.MapAppEntry
import com.example.connectivity.MapAppHelper
import com.example.connectivity.NavigationState
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NavigationMapPage(
    navState: NavigationState,
    headingDeg: Float,
    speedKmh: Int,
    selectedMapAppId: String,
    customMaps: List<MapAppEntry>,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var zoomScale by remember { mutableFloatStateOf(1f) }

    val selectedEntry = remember(selectedMapAppId, customMaps) {
        val installed = MapAppHelper.discoverInstalledNavApps(context)
        val all = buildList {
            add(MapAppEntry(id = "builtin:gps", label = "GPS-трек (офлайн)", isBuiltInDefault = true))
            addAll(MapAppHelper.defaultWebMaps())
            addAll(installed)
            addAll(customMaps)
        }
        all.firstOrNull { it.id == selectedMapAppId }
            ?: all.first()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .testTag("page_navigation"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal telemetry header — zero settings controls on the Map tab
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "КАРТА • ${selectedEntry.label.uppercase()}",
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!navState.hasPermission) {
                    OutlinedButton(
                        onClick = onRequestLocationPermission,
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Включить GPS", tint = LuazAmber, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("GPS", fontSize = 10.sp, color = LuazAmber)
                    }
                } else {
                    Text(
                        text = if (navState.hasFix) {
                            String.format(java.util.Locale.US, "%.4f, %.4f", navState.latitude, navState.longitude)
                        } else {
                            "Поиск GPS..."
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = if (navState.hasFix) LuazAmber else TextMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0E1117))
                .border(1.dp, ClusterBezel, RoundedCornerShape(12.dp))
        ) {
            when {
                !selectedEntry.webUrl.isNullOrBlank() -> {
                    val targetUrl = MapAppHelper.buildCenteredWebUrl(
                        baseUrl = selectedEntry.webUrl,
                        lat = navState.latitude.takeIf { navState.hasFix },
                        lon = navState.longitude.takeIf { navState.hasFix }
                    )
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setBackgroundColor(AndroidColor.parseColor("#0E1117"))
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = false
                                }
                                loadUrl(targetUrl)
                            }
                        },
                        update = { view ->
                            if (view.url != targetUrl) {
                                view.loadUrl(targetUrl)
                            }
                        }
                    )
                }

                !selectedEntry.packageName.isNullOrBlank() -> {
                    // Clean background GPS track + focused launcher / Android Split-Screen card
                    GpsTrackCanvas(
                        navState = navState,
                        headingDeg = headingDeg,
                        zoomScale = zoomScale,
                        modifier = Modifier.fillMaxSize()
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ClusterSurface.copy(alpha = 0.94f))
                            .border(1.dp, ClusterBezel, RoundedCornerShape(14.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = selectedEntry.label,
                            tint = LuazAmber,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = selectedEntry.label,
                            fontFamily = Exo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Скорость $speedKmh км/ч • Курс ${headingDeg.toInt()}°",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )

                        Button(
                            onClick = {
                                MapAppHelper.launchApp(
                                    context = context,
                                    entry = selectedEntry,
                                    lat = navState.latitude.takeIf { navState.hasFix },
                                    lon = navState.longitude.takeIf { navState.hasFix },
                                    splitAdjacent = false
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LuazAmber, contentColor = ClusterBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("launch_selected_map_button")
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Открыть ${selectedEntry.label}", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = {
                                MapAppHelper.launchApp(
                                    context = context,
                                    entry = selectedEntry,
                                    lat = navState.latitude.takeIf { navState.hasFix },
                                    lon = navState.longitude.takeIf { navState.hasFix },
                                    splitAdjacent = true
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("launch_split_map_button")
                        ) {
                            Icon(Icons.Default.Splitscreen, contentDescription = null, tint = LuazAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Открыть рядом (2 окна)", color = TextPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                else -> {
                    GpsTrackCanvas(
                        navState = navState,
                        headingDeg = headingDeg,
                        zoomScale = zoomScale,
                        modifier = Modifier.fillMaxSize()
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ClusterSurface.copy(alpha = 0.9f))
                            .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
                    ) {
                        IconButton(
                            onClick = { zoomScale = (zoomScale * 1.25f).coerceAtMost(3f) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Приблизить", tint = TextPrimary)
                        }
                        IconButton(
                            onClick = { zoomScale = (zoomScale / 1.25f).coerceAtLeast(0.5f) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Отдалить", tint = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GpsTrackCanvas(
    navState: NavigationState,
    headingDeg: Float,
    zoomScale: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val step = 34.dp.toPx() * zoomScale.coerceIn(0.6f, 2f)
        var x = 0f
        while (x < size.width) {
            drawLine(Color(0xFF1A202B), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(Color(0xFF1A202B), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            y += step
        }
        val center = Offset(size.width / 2f, size.height / 2f)

        if (navState.trail.size >= 2) {
            val last = navState.trail.last()
            val metersPerDegLat = 111_111.0
            val metersPerDegLon = 111_111.0 * cos(Math.toRadians(last.lat)).coerceAtLeast(0.1)
            val pxPerMeter = 1.6f * zoomScale

            val path = Path()
            navState.trail.forEachIndexed { idx, pt ->
                val dx = ((pt.lon - last.lon) * metersPerDegLon * pxPerMeter).toFloat()
                val dy = -((pt.lat - last.lat) * metersPerDegLat * pxPerMeter).toFloat()
                val p = Offset(center.x + dx, center.y + dy)
                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, color = LuazAmber, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
        }

        val angle = if (navState.hasFix && navState.bearingDeg > 0f) navState.bearingDeg else headingDeg
        rotate(degrees = angle, pivot = center) {
            val arrow = Path().apply {
                moveTo(center.x, center.y - 14.dp.toPx())
                lineTo(center.x + 10.dp.toPx(), center.y + 11.dp.toPx())
                lineTo(center.x, center.y + 5.dp.toPx())
                lineTo(center.x - 10.dp.toPx(), center.y + 11.dp.toPx())
                close()
            }
            drawPath(arrow, color = Color(0xFF38BDF8))
        }
    }
}
