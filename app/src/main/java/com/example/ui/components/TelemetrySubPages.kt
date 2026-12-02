package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.connectivity.MediaPlaybackController
import com.example.model.TelemetrySource
import com.example.model.VehicleTelemetry
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.ClusterSurfaceElevated
import com.example.ui.theme.ClusterTrack
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompassPage(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    val animHeading by animateFloatAsState(
        targetValue = telemetry.headingDeg,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "compass_hdg"
    )
    val measurer = rememberTextMeasurer()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("page_compass"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "КОМПАС",
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            letterSpacing = 1.5.sp,
            color = TextSecondary,
            modifier = Modifier.align(Alignment.Start)
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            val dialDp = min(maxWidth, maxHeight)
            val scale = (dialDp.value / 220f).coerceIn(0.65f, 1.4f)

            Box(
                modifier = Modifier
                    .size(dialDp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.45f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF171B24), ClusterBg),
                            center = c,
                            radius = r
                        ),
                        radius = r,
                        center = c
                    )
                    drawCircle(ClusterBezel, radius = r, center = c, style = Stroke(2.dp.toPx()))

                    val ptr = Path().apply {
                        moveTo(c.x, c.y - r + 10.dp.toPx())
                        lineTo(c.x - 7.dp.toPx(), c.y - r - 6.dp.toPx())
                        lineTo(c.x + 7.dp.toPx(), c.y - r - 6.dp.toPx())
                        close()
                    }
                    drawPath(ptr, color = LuazAmber)

                    rotate(degrees = -animHeading, pivot = c) {
                        for (deg in 0 until 360 step 15) {
                            val isCardinal = deg % 90 == 0
                            val isInter = deg % 45 == 0
                            val rad = (deg - 90) * (PI / 180.0)
                            val tickOut = r - 6.dp.toPx()
                            val tickLen = when {
                                isCardinal -> 12.dp.toPx()
                                isInter -> 9.dp.toPx()
                                else -> 5.dp.toPx()
                            }
                            val tickIn = tickOut - tickLen
                            drawLine(
                                color = when {
                                    deg == 0 -> LuazRed
                                    isCardinal -> TextPrimary
                                    else -> TextMuted
                                },
                                start = Offset(c.x + (tickIn * cos(rad)).toFloat(), c.y + (tickIn * sin(rad)).toFloat()),
                                end = Offset(c.x + (tickOut * cos(rad)).toFloat(), c.y + (tickOut * sin(rad)).toFloat()),
                                strokeWidth = if (isCardinal) 2.2.dp.toPx() else 1.2.dp.toPx()
                            )
                        }

                        val labels = listOf(
                            0 to "С",
                            45 to "СВ",
                            90 to "В",
                            135 to "ЮВ",
                            180 to "Ю",
                            225 to "ЮЗ",
                            270 to "З",
                            315 to "СЗ"
                        )
                        labels.forEach { (deg, txt) ->
                            val rad = (deg - 90) * (PI / 180.0)
                            val lr = r - 26.dp.toPx()
                            val isNorth = deg == 0
                            val layout = measurer.measure(
                                text = txt,
                                style = TextStyle(
                                    fontFamily = Exo2FontFamily,
                                    fontWeight = if (deg % 90 == 0) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = ((if (deg % 90 == 0) 14f else 10f) * scale).sp,
                                    color = if (isNorth) LuazRed else TextSecondary
                                )
                            )
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset(
                                    c.x + (lr * cos(rad)).toFloat() - layout.size.width / 2f,
                                    c.y + (lr * sin(rad)).toFloat() - layout.size.height / 2f
                                )
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${((telemetry.headingDeg % 360 + 360) % 360).roundToInt()}°",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (32f * scale).sp,
                        color = TextPrimary
                    )
                    Text(
                        text = telemetry.compassDirectionRu(),
                        fontFamily = Exo2FontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (16f * scale).sp,
                        color = LuazAmber
                    )
                }
            }
        }

        Text(
            text = if (telemetry.dataSource == TelemetrySource.DISCONNECTED || telemetry.dataSource == TelemetrySource.TEST_BENCH) {
                "КУРС ПО ДАТЧИКУ УСТРОЙСТВА"
            } else {
                "КУРС ПО ТЕЛЕМЕТРИИ ESP32"
            },
            fontFamily = Exo2FontFamily,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = TextMuted
        )
    }
}

@Composable
fun MediaPlayerPage(
    mediaController: MediaPlaybackController,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember { mutableStateOf(mediaController.isMusicActive()) }
    var volumeFrac by remember { mutableFloatStateOf(mediaController.getVolumeFraction()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
            .testTag("page_media"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "ПЛЕЕР",
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            letterSpacing = 1.5.sp,
            color = TextSecondary,
            modifier = Modifier.align(Alignment.Start)
        )

        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ClusterSurfaceElevated)
                .border(1.dp, ClusterBezel, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = "Медиаплеер",
                tint = if (isPlaying) LuazAmber else TextMuted,
                modifier = Modifier.size(44.dp)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isPlaying) "Воспроизведение аудио" else "Медиа на паузе",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = TextPrimary
            )
            Text(
                text = "Управление системным плеером",
                fontFamily = Exo2FontFamily,
                fontSize = 11.sp,
                color = TextSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = {
                mediaController.volumeDown()
                volumeFrac = mediaController.getVolumeFraction()
            }) {
                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Тише", tint = TextSecondary)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ClusterTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(volumeFrac.coerceIn(0f, 1f))
                        .height(6.dp)
                        .background(LuazAmber)
                )
            }
            IconButton(onClick = {
                mediaController.volumeUp()
                volumeFrac = mediaController.getVolumeFraction()
            }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Громче", tint = TextSecondary)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { }) {
                Icon(Icons.Default.Shuffle, contentDescription = "Перемешать", tint = TextMuted)
            }
            IconButton(
                onClick = { mediaController.previousTrack() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Предыдущий", tint = TextPrimary, modifier = Modifier.size(28.dp))
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(LuazAmber)
                    .clickable {
                        mediaController.togglePlayPause()
                        isPlaying = !isPlaying
                    }
                    .testTag("media_play_pause"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Пауза/Пуск",
                    tint = ClusterBg,
                    modifier = Modifier.size(30.dp)
                )
            }
            IconButton(
                onClick = { mediaController.nextTrack() },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Default.SkipNext, contentDescription = "Следующий", tint = TextPrimary, modifier = Modifier.size(28.dp))
            }
            IconButton(onClick = { }) {
                Icon(Icons.Default.Repeat, contentDescription = "Повтор", tint = TextMuted)
            }
        }
    }
}

@Composable
fun AccelerationGMeterPage(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    val animLat by animateFloatAsState(
        targetValue = telemetry.lateralG.coerceIn(-1f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lat_g"
    )
    val animLon by animateFloatAsState(
        targetValue = telemetry.longitudinalG.coerceIn(-1f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lon_g"
    )
    val measurer = rememberTextMeasurer()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("page_gmeter"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "УСКОРЕНИЯ",
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            letterSpacing = 1.5.sp,
            color = TextSecondary,
            modifier = Modifier.align(Alignment.Start)
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            val circleDp = min(maxWidth * 0.72f, maxHeight * 0.82f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text("РАЗГОН", fontFamily = Exo2FontFamily, fontSize = 10.sp, color = TextSecondary)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("ВЛЕВО", fontFamily = Exo2FontFamily, fontSize = 9.sp, color = TextMuted)
                    Canvas(
                        modifier = Modifier
                            .size(circleDp)
                            .padding(6.dp)
                    ) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val maxR = size.minDimension * 0.46f

                        listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { ring ->
                            drawCircle(
                                color = ClusterBezel,
                                radius = maxR * ring,
                                center = c,
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            val lbl = String.format(java.util.Locale.US, "%.2f", ring).replace('.', ',')
                            val layout = measurer.measure(
                                text = lbl,
                                style = TextStyle(fontFamily = Exo2FontFamily, fontSize = 8.5.sp, color = TextMuted)
                            )
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset(c.x - layout.size.width / 2f, c.y - maxR * ring - layout.size.height)
                            )
                        }

                        drawLine(ClusterBezel, Offset(c.x - maxR, c.y), Offset(c.x + maxR, c.y), 1.dp.toPx())
                        drawLine(ClusterBezel, Offset(c.x, c.y - maxR), Offset(c.x, c.y + maxR), 1.dp.toPx())

                        val dotPos = Offset(
                            x = c.x + animLat * maxR,
                            y = c.y - animLon * maxR
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(LuazAmber.copy(alpha = 0.6f), Color.Transparent),
                                center = dotPos,
                                radius = 14.dp.toPx()
                            ),
                            radius = 14.dp.toPx(),
                            center = dotPos
                        )
                        drawCircle(LuazAmber, radius = 6.dp.toPx(), center = dotPos)
                    }
                    Text("ВПРАВО", fontFamily = Exo2FontFamily, fontSize = 9.sp, color = TextMuted)
                }
                Text("ТОРМОЖЕНИЕ", fontFamily = Exo2FontFamily, fontSize = 10.sp, color = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GMeterMetricBox(
                title = "БОКОВОЕ",
                value = "${formatTwoDecimals(abs(telemetry.lateralG))} g",
                modifier = Modifier.weight(1f)
            )
            GMeterMetricBox(
                title = "ПРОДОЛЬНОЕ",
                value = "${formatTwoDecimals(abs(telemetry.longitudinalG))} g",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GMeterMetricBox(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ClusterSurface)
            .border(1.dp, ClusterBezel, RoundedCornerShape(10.dp))
            .padding(vertical = 6.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontFamily = Exo2FontFamily, fontSize = 9.sp, color = TextSecondary)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = TextPrimary
        )
    }
}

private fun formatTwoDecimals(v: Float): String {
    return String.format(java.util.Locale.US, "%.2f", v).replace('.', ',')
}
