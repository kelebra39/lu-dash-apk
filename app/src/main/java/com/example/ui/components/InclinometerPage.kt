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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.VehicleTelemetry
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreen
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
fun InclinometerPage(
    telemetry: VehicleTelemetry,
    styleId: Int,
    hasZeroCalibration: Boolean,
    onCalibrateZero: () -> Unit,
    onResetZero: () -> Unit,
    modifier: Modifier = Modifier
) {
    var maxPitch by remember { mutableFloatStateOf(0f) }
    var maxRoll by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(telemetry.pitchDeg, telemetry.rollDeg) {
        maxPitch = max(maxPitch, abs(telemetry.pitchDeg))
        maxRoll = max(maxRoll, abs(telemetry.rollDeg))
    }

    val animPitch by animateFloatAsState(
        targetValue = telemetry.pitchDeg.coerceIn(-45f, 45f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "page_pitch"
    )
    val animRoll by animateFloatAsState(
        targetValue = telemetry.rollDeg.coerceIn(-45f, 45f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "page_roll"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("page_inclinometer"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ИНКЛИНОМЕТР",
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    letterSpacing = 1.4.sp,
                    color = TextSecondary
                )
                Text(
                    text = if (hasZeroCalibration) "Ноль зафиксирован" else "Уровень земли",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.5.sp,
                    color = if (hasZeroCalibration) LuazGreen else TextMuted
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(LuazAmber.copy(alpha = 0.16f))
                        .border(1.dp, LuazAmber, RoundedCornerShape(8.dp))
                        .clickable {
                            onCalibrateZero()
                            maxPitch = 0f
                            maxRoll = 0f
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                        .testTag("calibrate_inclinometer_button")
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "Обнулить горизонт", tint = LuazAmber, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Обнулить (0°)", fontFamily = Exo2FontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = LuazAmber)
                }

                if (hasZeroCalibration) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClusterSurface)
                            .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                            .clickable {
                                onResetZero()
                                maxPitch = 0f
                                maxRoll = 0f
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("reset_zero_calibration_button")
                    ) {
                        Text("Сброс 0°", fontFamily = Exo2FontFamily, fontSize = 10.sp, color = TextSecondary)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ClusterSurface)
                        .border(1.dp, ClusterBezel, RoundedCornerShape(8.dp))
                        .clickable {
                            maxPitch = abs(telemetry.pitchDeg)
                            maxRoll = abs(telemetry.rollDeg)
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Сброс пиков", tint = TextSecondary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Макс.", fontFamily = Exo2FontFamily, fontSize = 10.sp, color = TextPrimary)
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            val useRow = maxWidth >= 300.dp
            if (useRow) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizonDialCard(
                        title = "ТАНГАЖ",
                        angleDeg = telemetry.pitchDeg,
                        animatedDeg = -animPitch,
                        maxAbsDeg = maxPitch,
                        styleId = styleId,
                        isSideView = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                    HorizonDialCard(
                        title = "КРЕН",
                        angleDeg = telemetry.rollDeg,
                        animatedDeg = animRoll,
                        maxAbsDeg = maxRoll,
                        styleId = styleId,
                        isSideView = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizonDialCard(
                        title = "ТАНГАЖ",
                        angleDeg = telemetry.pitchDeg,
                        animatedDeg = -animPitch,
                        maxAbsDeg = maxPitch,
                        styleId = styleId,
                        isSideView = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    HorizonDialCard(
                        title = "КРЕН",
                        angleDeg = telemetry.rollDeg,
                        animatedDeg = animRoll,
                        maxAbsDeg = maxRoll,
                        styleId = styleId,
                        isSideView = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizonDialCard(
    title: String,
    angleDeg: Float,
    animatedDeg: Float,
    maxAbsDeg: Float,
    styleId: Int,
    isSideView: Boolean,
    modifier: Modifier = Modifier
) {
    val isWarn = abs(angleDeg) > 25f
    val accent = if (isWarn) LuazRed else LuazAmber

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ClusterSurface.copy(alpha = 0.8f))
            .border(1.dp, if (isWarn) LuazRed.copy(alpha = 0.7f) else ClusterBezel, RoundedCornerShape(14.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            color = TextSecondary
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.46f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF171C26), ClusterBg),
                        center = c,
                        radius = r
                    ),
                    radius = r,
                    center = c
                )
                drawCircle(ClusterBezel, radius = r, center = c, style = Stroke(1.6.dp.toPx()))

                for (deg in -40..40 step 10) {
                    val isMajor = deg % 20 == 0 || deg == 0
                    val isDanger = abs(deg) >= 30
                    listOf(deg.toFloat(), (180 - deg).toFloat()).forEach { a ->
                        val rad = a * (PI / 180.0)
                        val outR = r - 3.dp.toPx()
                        val inR = outR - if (isMajor) 9.dp.toPx() else 5.dp.toPx()
                        drawLine(
                            color = when {
                                deg == 0 -> LuazAmber
                                isDanger -> LuazRed
                                else -> TextMuted
                            },
                            start = Offset(c.x + (inR * cos(rad)).toFloat(), c.y + (inR * sin(rad)).toFloat()),
                            end = Offset(c.x + (outR * cos(rad)).toFloat(), c.y + (outR * sin(rad)).toFloat()),
                            strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                drawLine(
                    color = TextMuted.copy(alpha = 0.5f),
                    start = Offset(c.x - r * 0.72f, c.y + r * 0.24f),
                    end = Offset(c.x + r * 0.72f, c.y + r * 0.24f),
                    strokeWidth = 1.4.dp.toPx()
                )

                rotate(degrees = animatedDeg, pivot = Offset(c.x, c.y + r * 0.1f)) {
                    val padH = size.width * 0.20f
                    val padV = size.height * 0.22f
                    inset(left = padH, top = padV, right = padH, bottom = padV) {
                        if (isSideView) {
                            drawLuazSideProfile(styleId, accent)
                        } else {
                            drawLuazRearProfile(styleId, accent)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = formatSignedDeg(angleDeg),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = if (isWarn) LuazRed else TextPrimary
            )
            Text(
                text = "МАКС ${maxAbsDeg.toInt()}°",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = TextMuted
            )
        }
    }
}
