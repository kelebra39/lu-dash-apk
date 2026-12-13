package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.model.TelemetrySource
import com.example.model.VehicleTelemetry
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.ClusterTrack
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazAmberBright
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TachometerSpeedometerDial(
    telemetry: VehicleTelemetry,
    compact: Boolean = false,
    rpmRedline: Int = 5000,
    modifier: Modifier = Modifier
) {
    val perf = LocalPerformanceProfile.current
    val targetRpmFrac = (telemetry.rpm / 6000f).coerceIn(0f, 1.05f)
    val animatedRpmFrac = rememberPerfFloat(targetRpmFrac, "rpm_anim")
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("tacho_speedo_dial"),
        contentAlignment = Alignment.Center
    ) {
        val dialDp = min(maxWidth, maxHeight)
        val scale = (dialDp.value / 255f).coerceIn(0.60f, 1.85f)
        val speedSp = scaledDpSp((if (compact) 48f else 58f) * scale)
        val unitSp = scaledDpSp(12.5f * scale)
        val gearSp = scaledDpSp((if (compact) 23f else 28f) * scale)
        val odoSp = scaledDpSp(11f * scale)
        val tickSp = scaledDpSp(14.5f * scale)
        val rpmCaptionSp = scaledDpSp(9.5f * scale)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = diameter * 0.475f
            val arcRadius = diameter * 0.435f
            val strokePx = diameter * 0.038f

            if (perf == com.example.model.PerformanceProfile.ECO_LEGACY) {
                drawCircle(color = Color(0xFF101319), radius = outerRadius, center = center)
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF181D27), Color(0xFF0D0F14), Color.Transparent),
                        center = center,
                        radius = outerRadius * 1.08f
                    ),
                    radius = outerRadius * 1.08f,
                    center = center
                )
            }

            drawCircle(
                color = ClusterBezel,
                radius = outerRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            val startAngle = 135f
            val sweepTotal = 270f

            drawArc(
                color = ClusterTrack,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2, arcRadius * 2),
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )

            val redFraction = (rpmRedline.coerceIn(2000, 6000) / 6000f)
            val redlineStart = startAngle + sweepTotal * redFraction
            drawArc(
                color = LuazRed.copy(alpha = 0.30f),
                startAngle = redlineStart,
                sweepAngle = sweepTotal * (1f - redFraction),
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2, arcRadius * 2),
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )

            val activeSweep = (animatedRpmFrac.coerceIn(0f, 1f)) * sweepTotal
            if (activeSweep > 0.5f) {
                val normalSweep = activeSweep.coerceAtMost(sweepTotal * redFraction)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(LuazAmber.copy(alpha = 0.7f), LuazAmberBright, LuazAmber),
                        center = center
                    ),
                    startAngle = startAngle,
                    sweepAngle = normalSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2, arcRadius * 2),
                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                )
                if (activeSweep > sweepTotal * redFraction) {
                    drawArc(
                        color = LuazRed,
                        startAngle = redlineStart,
                        sweepAngle = activeSweep - sweepTotal * redFraction,
                        useCenter = false,
                        topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                        size = Size(arcRadius * 2, arcRadius * 2),
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                }
            }

            val totalSteps = 24
            for (i in 0..totalSteps) {
                val frac = i / totalSteps.toFloat()
                val angleDeg = startAngle + frac * sweepTotal
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 4 == 0
                val isMid = i % 2 == 0
                val isRed = (frac * 6000f) >= (rpmRedline.coerceIn(2000, 6000) - 50f)

                val tickOuter = arcRadius - strokePx * 0.55f
                val tickLen = when {
                    isMajor -> diameter * 0.044f
                    isMid -> diameter * 0.028f
                    else -> diameter * 0.017f
                }
                val tickInner = tickOuter - tickLen

                val p1 = Offset(
                    center.x + (tickInner * cos(rad)).toFloat(),
                    center.y + (tickInner * sin(rad)).toFloat()
                )
                val p2 = Offset(
                    center.x + (tickOuter * cos(rad)).toFloat(),
                    center.y + (tickOuter * sin(rad)).toFloat()
                )
                drawLine(
                    color = when {
                        isRed -> LuazRed
                        isMajor -> TextPrimary
                        else -> TextMuted
                    },
                    start = p1,
                    end = p2,
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )

                if (isMajor) {
                    val label = (i / 4).toString()
                    val labelRadius = tickInner - diameter * 0.068f
                    val lx = center.x + (labelRadius * cos(rad)).toFloat()
                    val ly = center.y + (labelRadius * sin(rad)).toFloat()
                    val layout = textMeasurer.measure(
                        text = label,
                        style = TextStyle(
                            fontFamily = Exo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = tickSp,
                            color = if (isRed) LuazRed else TextPrimary
                        )
                    )
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(lx - layout.size.width / 2f, ly - layout.size.height / 2f)
                    )
                }
            }

            // Tapered glowing orange RPM pointer needle
            val needleAngleDeg = startAngle + animatedRpmFrac.coerceIn(0f, 1f) * sweepTotal
            val needleRad = needleAngleDeg * (PI / 180.0)
            val perpRad = needleRad + PI / 2.0
            val tipR = arcRadius - strokePx * 0.7f
            val baseR = arcRadius * 0.56f
            val halfW = diameter * 0.014f
            val tip = Offset(center.x + (tipR * cos(needleRad)).toFloat(), center.y + (tipR * sin(needleRad)).toFloat())
            val bCenter = Offset(center.x + (baseR * cos(needleRad)).toFloat(), center.y + (baseR * sin(needleRad)).toFloat())
            val b1 = Offset(bCenter.x + (halfW * cos(perpRad)).toFloat(), bCenter.y + (halfW * sin(perpRad)).toFloat())
            val b2 = Offset(bCenter.x - (halfW * cos(perpRad)).toFloat(), bCenter.y - (halfW * sin(perpRad)).toFloat())
            val needlePath = androidx.compose.ui.graphics.Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(b1.x, b1.y)
                lineTo(b2.x, b2.y)
                close()
            }
            drawPath(
                path = needlePath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFF6A1A), LuazAmber),
                    start = tip,
                    end = bCenter
                )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = (8f * scale).dp)
        ) {
            Text(
                text = telemetry.speedKmh.toString(),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = speedSp,
                lineHeight = speedSp,
                color = TextPrimary,
                modifier = Modifier.testTag("speed_value")
            )
            Text(
                text = "км/ч",
                fontFamily = Exo2FontFamily,
                fontSize = unitSp,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height((3f * scale).dp))
            val isLowActive = telemetry.isLowCrawlerActive()
            val lowBlink = rememberBlinkPulse(isLowActive)
            val gearText = telemetry.effectiveGearText()
            Text(
                text = gearText,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = gearSp,
                color = when {
                    isLowActive -> if (lowBlink) LuazRed else LuazRed.copy(alpha = 0.2f)
                    gearText == "R" -> LuazRed
                    else -> LuazAmber
                },
                modifier = Modifier.testTag("gear_value")
            )
            Text(
                text = "ОДО ${formatOdo(telemetry.odometerKm)}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = odoSp,
                color = TextSecondary
            )
        }

        Text(
            text = "×1000 об/мин",
            fontFamily = Exo2FontFamily,
            fontSize = rpmCaptionSp,
            color = TextMuted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (10f * scale).dp)
        )
    }
}

@Composable
fun CurvedWingGauge(
    valueText: String,
    unitText: String,
    fraction: Float,
    isLeftSide: Boolean,
    isWarning: Boolean,
    redZoneAtStart: Boolean = false,
    redZoneAtEnd: Boolean = false,
    tickLabels: List<String>,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val animFrac = rememberPerfFloat(fraction.coerceIn(0f, 1f), "wing_arc")
    val pulseOn = rememberBlinkPulse(isWarning)
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = modifier) {
        val hScale = (maxHeight.value / 110f).coerceIn(0.75f, 1.65f)
        val valSp = scaledDpSp(18.5f * hScale)
        val unitSp = scaledDpSp(10.5f * hScale)
        val tickSp = scaledDpSp(10f * hScale)
        val warnActiveColor = if (pulseOn) LuazRed else Color(0xFF751D1D)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = (size.height * 0.78f).coerceAtLeast(42.dp.toPx())
            val strokeW = (7.5f * hScale).dp.toPx()

            val arcPeakX = if (isLeftSide) size.width * 0.72f else size.width * 0.28f
            val center = if (isLeftSide) {
                Offset(arcPeakX + r, size.height * 0.5f)
            } else {
                Offset(arcPeakX - r, size.height * 0.5f)
            }

            val startDeg = if (isLeftSide) 144f else 36f
            val sweepDeg = if (isLeftSide) 72f else -72f

            drawArc(
                color = if (isWarning) {
                    if (pulseOn) Color(0xFF5A1616) else Color(0xFF241114)
                } else {
                    ClusterTrack
                },
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            if (redZoneAtStart) {
                drawArc(
                    color = if (isWarning) warnActiveColor.copy(alpha = 0.9f) else LuazRed.copy(alpha = 0.55f),
                    startAngle = startDeg,
                    sweepAngle = sweepDeg * 0.22f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                )
            }
            if (redZoneAtEnd) {
                drawArc(
                    color = if (isWarning) warnActiveColor.copy(alpha = 0.9f) else LuazRed.copy(alpha = 0.55f),
                    startAngle = startDeg + sweepDeg * 0.78f,
                    sweepAngle = sweepDeg * 0.22f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                )
            }

            val activeSweep = sweepDeg * animFrac
            if (abs(activeSweep) > 0.5f) {
                drawArc(
                    color = if (isWarning) warnActiveColor else LuazAmber,
                    startAngle = startDeg,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            val count = (tickLabels.size - 1).coerceAtLeast(1)
            tickLabels.forEachIndexed { idx, lbl ->
                val f = idx / count.toFloat()
                val deg = startDeg + sweepDeg * f
                val rad = deg * (PI / 180.0)
                val outer = r + strokeW * 0.75f
                val inner = r - strokeW * 0.75f
                drawLine(
                    color = TextMuted,
                    start = Offset(center.x + (inner * cos(rad)).toFloat(), center.y + (inner * sin(rad)).toFloat()),
                    end = Offset(center.x + (outer * cos(rad)).toFloat(), center.y + (outer * sin(rad)).toFloat()),
                    strokeWidth = 1.6.dp.toPx()
                )
                val lblR = r - 17.dp.toPx()
                val layout = measurer.measure(
                    text = lbl,
                    style = TextStyle(
                        fontFamily = Exo2FontFamily,
                        fontSize = tickSp,
                        fontWeight = FontWeight.SemiBold,
                        color = if ((redZoneAtStart && idx == 0) || (redZoneAtEnd && idx == count)) LuazRed else TextSecondary
                    )
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        (center.x + (lblR * cos(rad)).toFloat() - layout.size.width / 2f).coerceIn(2f, size.width - layout.size.width - 2f),
                        (center.y + (lblR * sin(rad)).toFloat() - layout.size.height / 2f).coerceIn(0f, size.height - layout.size.height)
                    )
                )
            }
        }

        Column(
            horizontalAlignment = if (isLeftSide) Alignment.End else Alignment.Start,
            modifier = Modifier
                .align(if (isLeftSide) Alignment.CenterStart else Alignment.CenterEnd)
                .widthIn(max = maxWidth * 0.56f)
                .padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = unitText,
                tint = if (isWarning) warnActiveColor else TextSecondary,
                modifier = Modifier.size((16f * hScale).dp)
            )
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = valSp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                color = if (isWarning) warnActiveColor else TextPrimary
            )
            Text(
                text = unitText,
                fontFamily = Exo2FontFamily,
                fontSize = unitSp,
                maxLines = 1,
                color = TextMuted
            )
        }
    }
}

@Composable
fun CompactLinearGaugeBar(
    label: String,
    valueText: String,
    fraction: Float,
    isWarning: Boolean,
    icon: ImageVector,
    valueColor: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    val animFrac = rememberPerfFloat(fraction.coerceIn(0f, 1f), "linear_bar")
    val pulseOn = rememberBlinkPulse(isWarning)
    val warnColor = if (pulseOn) LuazRed else Color(0xFF7D2020)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isWarning && pulseOn) Color(0xFF241115) else ClusterSurface)
            .border(
                width = if (isWarning) 1.4.dp else 1.dp,
                color = if (isWarning) warnColor else ClusterBezel,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isWarning) warnColor else TextSecondary,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = " $label",
                    fontFamily = Exo2FontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                color = if (isWarning) warnColor else valueColor
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    if (isWarning) {
                        if (pulseOn) Color(0xFF5A1616) else Color(0xFF241114)
                    } else {
                        ClusterTrack
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animFrac)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(if (isWarning) warnColor else LuazAmber)
            )
        }
    }
}

@Composable
fun CompactFourBarGrid(
    telemetry: VehicleTelemetry,
    tempWarningC: Int = 110,
    oilPressureMinBar: Float = 1.0f,
    fuelWarningPercent: Int = 15,
    voltageMinV: Float = 11.5f,
    voltageMaxV: Float = 15.2f,
    valueColor: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    val isConnected = telemetry.dataSource != TelemetrySource.DISCONNECTED
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactLinearGaugeBar(
                label = "МАСЛО °C",
                valueText = "${telemetry.oilTempC}°",
                fraction = (telemetry.oilTempC - 40f) / 90f,
                isWarning = telemetry.oilTempC > tempWarningC,
                icon = Icons.Default.Thermostat,
                valueColor = valueColor,
                modifier = Modifier.weight(1f)
            )
            CompactLinearGaugeBar(
                label = "ДАВЛ.",
                valueText = "${formatOneDecimal(telemetry.oilPressureBar)}б",
                fraction = telemetry.oilPressureBar / 6f,
                isWarning = isConnected && telemetry.oilPressureBar < oilPressureMinBar,
                icon = Icons.Default.OilBarrel,
                valueColor = valueColor,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactLinearGaugeBar(
                label = "БАК",
                valueText = "${telemetry.fuelPercent}%",
                fraction = telemetry.fuelPercent / 100f,
                isWarning = isConnected && fuelWarningPercent > 0 && telemetry.fuelPercent <= fuelWarningPercent,
                icon = Icons.Default.LocalGasStation,
                valueColor = valueColor,
                modifier = Modifier.weight(1f)
            )
            CompactLinearGaugeBar(
                label = "СЕТЬ",
                valueText = "${formatOneDecimal(telemetry.voltage)}В",
                fraction = (telemetry.voltage - 10f) / 6f,
                isWarning = isConnected && (telemetry.voltage < voltageMinV || telemetry.voltage > voltageMaxV),
                icon = Icons.Default.BatteryChargingFull,
                valueColor = valueColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

fun formatOneDecimal(v: Float): String {
    return String.format(java.util.Locale.US, "%.1f", v).replace('.', ',')
}

fun formatOdo(km: Double): String {
    val intPart = km.toInt()
    val dec = ((km - intPart) * 10).toInt().coerceIn(0, 9)
    val s = intPart.toString()
    val spaced = buildString {
        s.forEachIndexed { idx, ch ->
            if (idx > 0 && (s.length - idx) % 3 == 0) append(' ')
            append(ch)
        }
    }
    return "$spaced,$dec"
}
