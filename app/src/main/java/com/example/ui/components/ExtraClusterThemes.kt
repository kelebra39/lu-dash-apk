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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.model.TelemetrySource
import com.example.model.VehicleTelemetry
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazGreenBright
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min as mathMin
import kotlin.math.roundToInt
import kotlin.math.sin

private val TacticBg = Color(0xFF07080A)
private val TacticCard = Color(0xFF121419)
private val TacticBorder = Color(0xFF4A3B23)
private val TacticGold = Color(0xFFF6C258)
private val TacticGoldSoft = Color(0xFFD1A04B)
private val TacticCrimson = Color(0xFFEF3B2D)

private val RallyBg = Color(0xFF111316)
private val RallyPod = Color(0xFF191C21)
private val RallyWell = Color(0xFF0E1013)
private val RallyBorder = Color(0xFF2D323B)
private val RallyCream = Color(0xFFF1CA7A)
private val RallyCreamSoft = Color(0xFFB59657)
private val RallyOrange = Color(0xFFFF6A1A)
private val RallyLcdBg = Color(0xFFD69F3D)
private val RallyLcdBgDark = Color(0xFFB98229)
private val RallyLcdInk = Color(0xFF181209)

@Composable
internal fun scaledDpSp(dpVal: Float): TextUnit {
    val density = LocalDensity.current
    return with(density) { dpVal.coerceAtLeast(6f).dp.toSp() }
}

/**
 * Horizontal sliding compass tape with degree/cardinal markings and notched badge.
 */
@Composable
fun CompassHorizonTape(
    headingDeg: Float,
    directionRu: String,
    onClick: () -> Unit,
    accentColor: Color = TacticGold,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val normHeading = ((headingDeg % 360f) + 360f) % 360f
    val measurer = rememberTextMeasurer()
    val tapeTextSp = scaledDpSp(10.5f * scale)
    val badgeTextSp = scaledDpSp(14.5f * scale)

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("compass_horizon_tape"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((28f * scale).coerceIn(22f, 40f).dp)
                .clip(RoundedCornerShape((6f * scale).dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF090A0D), Color(0xFF13151B), Color(0xFF090A0D))
                    )
                )
                .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape((6f * scale).dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val pxPerDeg = size.width / 150f

                clipRect {
                    val baseDeg = ((normHeading / 5f).roundToInt() * 5) - 90
                    for (step in baseDeg..(baseDeg + 180) step 5) {
                        var delta = (step - normHeading)
                        while (delta > 180f) delta -= 360f
                        while (delta < -180f) delta += 360f
                        val x = cx + delta * pxPerDeg
                        if (x < -20f || x > size.width + 20f) continue

                        val deg360 = ((step % 360) + 360) % 360
                        val isMajor = deg360 % 30 == 0
                        val isMid = deg360 % 15 == 0
                        val tickH = when {
                            isMajor -> size.height * 0.34f
                            isMid -> size.height * 0.22f
                            else -> size.height * 0.14f
                        }
                        drawLine(
                            color = accentColor.copy(alpha = if (isMajor) 0.85f else 0.45f),
                            start = Offset(x, size.height - tickH),
                            end = Offset(x, size.height - 2f),
                            strokeWidth = if (isMajor) 1.5f else 1f
                        )
                        if (isMajor) {
                            val lbl = when (deg360) {
                                0 -> "С"
                                45 -> "СВ"
                                90 -> "В"
                                135 -> "ЮВ"
                                180 -> "Ю"
                                225 -> "ЮЗ"
                                270 -> "З"
                                315 -> "СЗ"
                                else -> deg360.toString()
                            }
                            val layout = measurer.measure(
                                text = lbl,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = if (deg360 % 90 == 0) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = tapeTextSp,
                                    color = if (deg360 == 0) TacticCrimson else accentColor
                                )
                            )
                            drawText(
                                textLayoutResult = layout,
                                topLeft = Offset(x - layout.size.width / 2f, size.height * 0.1f)
                            )
                        }
                    }
                }

                // Center pointer triangle
                val tri = Path().apply {
                    moveTo(cx, size.height * 0.46f)
                    lineTo(cx - 5f * scale, 1f)
                    lineTo(cx + 5f * scale, 1f)
                    close()
                }
                drawPath(tri, color = RallyOrange)
            }
        }
        Spacer(modifier = Modifier.height((3f * scale).dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape((5f * scale).dp))
                .background(Color(0xFF17191F))
                .border(1.2.dp, accentColor.copy(alpha = 0.72f), RoundedCornerShape((5f * scale).dp))
                .padding(horizontal = (12f * scale).dp, vertical = (2f * scale).dp)
                .testTag("compass_heading_badge")
        ) {
            Text(
                text = "▲ ${normHeading.roundToInt()}° $directionRu",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = badgeTextSp,
                maxLines = 1,
                softWrap = false,
                color = accentColor
            )
        }
    }
}

/* ============================================================================
 *  THEME 2: OFFROAD TACTIC (Fidelity match to User Image 1)
 * ============================================================================ */

@Composable
fun OffroadTacticClusterView(
    telemetry: VehicleTelemetry,
    inclinometerStyle: Int,
    isWide: Boolean,
    currentTime: String = "12:00",
    tempWarningC: Int = 110,
    oilPressureMinBar: Float = 1.0f,
    fuelWarningPercent: Int = 15,
    voltageMinV: Float = 11.5f,
    voltageMaxV: Float = 15.2f,
    onToggleTestFlag: (String) -> Unit,
    onCompassClick: () -> Unit,
    onInclinometerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = telemetry.dataSource != TelemetrySource.DISCONNECTED

    if (isWide) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(TacticBg)
                .testTag("theme_offroad_tactic")
        ) {
            // Scale factor calibrated to 960x540 base landscape frame so Nexus 7 & Galaxy S21 both fit cleanly
            val s = mathMin(maxWidth / 960.dp, maxHeight / 540.dp).coerceIn(0.48f, 1.8f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = (10f * s).dp, vertical = (4f * s).dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // TOP ROW: Turn L | Floating Rear Axle | Hazard + Compass Tape | Floating Diff Lock | Turn R
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = (2f * s).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((18f * s).dp)
                    ) {
                        TacticTurnArrow(
                            pointingLeft = true,
                            lit = rememberBlinkPulse(telemetry.leftTurnSignal || telemetry.hazardLights) &&
                                (telemetry.leftTurnSignal || telemetry.hazardLights),
                            scale = s,
                            onClick = { onToggleTestFlag("turnL") }
                        )
                        TacticFloatingStatus(
                            title = "ЗАДНИЙ МОСТ",
                            engaged = telemetry.rearAxleEngaged,
                            scale = s,
                            isLockVariant = false,
                            onClick = { onToggleTestFlag("rear") }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = (12f * s).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CompassHorizonTape(
                            headingDeg = telemetry.headingDeg,
                            directionRu = telemetry.compassDirectionRu(),
                            onClick = onCompassClick,
                            accentColor = TacticGold,
                            scale = s,
                            modifier = Modifier.fillMaxWidth(0.90f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((18f * s).dp)
                    ) {
                        TacticFloatingStatus(
                            title = "БЛОКИРОВКА",
                            engaged = telemetry.diffLockEngaged,
                            scale = s,
                            isLockVariant = true,
                            onClick = { onToggleTestFlag("lock") }
                        )
                        TacticTurnArrow(
                            pointingLeft = false,
                            lit = rememberBlinkPulse(telemetry.rightTurnSignal || telemetry.hazardLights) &&
                                (telemetry.rightTurnSignal || telemetry.hazardLights),
                            scale = s,
                            onClick = { onToggleTestFlag("turnR") }
                        )
                    }
                }

                // MIDDLE 3-COLUMN TACTICAL CLUSTER (Stretched wings + center dial + 4 corner pockets & bottom band)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val dialSize = min(maxWidth * 0.43f, maxHeight - (42f * s).dp)
                    val centerBoxW = min(maxWidth * 0.45f, dialSize + (48f * s).dp)
                    val extraV = (maxHeight - dialSize - (40f * s).dp).coerceAtLeast(0.dp)
                    val dialTopPad = extraV * 0.44f
                    val hazardActive = telemetry.hazardLights || telemetry.isLowCrawlerActive()
                    val hazardLit = rememberBlinkPulse(hazardActive) && hazardActive

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((4f * s).dp)
                    ) {
                        // Left Contoured Wing (Oil Pressure, Side 4x4 + Pitch in middle pocket, Oil Temp)
                        TacticContouredWingPanel(
                            isLeft = true,
                            scale = s,
                            topLabel = "ДАВЛ. МАСЛА",
                            topValue = "${formatOneDecimal(telemetry.oilPressureBar)} бар",
                            topFrac = telemetry.oilPressureBar / 6f,
                            topWarn = isConnected && telemetry.oilPressureBar < oilPressureMinBar,
                            topTicks = listOf("0", "3", "6"),
                            topRedAtStart = true,
                            topRedAtEnd = false,
                            bottomLabel = "ТЕМП. МАСЛА",
                            bottomValue = "${telemetry.oilTempC} °C",
                            bottomFrac = (telemetry.oilTempC - 20f) / 110f,
                            bottomWarn = telemetry.oilTempC > tempWarningC,
                            bottomTicks = listOf("20", "80", "130"),
                            botRedAtStart = false,
                            botRedAtEnd = true,
                            showFuelPumpIcon = false,
                            tiltTitle = "ТАНГАЖ",
                            tiltDeg = telemetry.pitchDeg,
                            tiltTag = "tactic_bottom_pitch",
                            isSideCarView = true,
                            styleId = inclinometerStyle,
                            onTiltClick = onInclinometerClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(0.99f)
                        )

                        // Center Dial + Top Warning Icons + Centered Clock
                        Box(
                            modifier = Modifier
                                .width(centerBoxW)
                                .fillMaxHeight()
                        ) {
                            TacticCenterDial(
                                telemetry = telemetry,
                                onGearClick = { onToggleTestFlag("gear") },
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = dialTopPad)
                                    .size(dialSize)
                            )

                            BareBrakeLamp(
                                engaged = telemetry.brakesEngaged,
                                scale = s * 1.48f,
                                onClick = { onToggleTestFlag("brake") },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = (2f * s).dp, top = (2f * s).dp)
                                    .alpha(if (telemetry.brakesEngaged) 1f else 0f)
                                    .testTag("tactic_top_brake_lamp")
                            )

                            TacticHazardTriangle(
                                lit = hazardLit,
                                scale = s * 2.0f,
                                onClick = { onToggleTestFlag("haz") },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(end = (2f * s).dp, top = (2f * s).dp)
                                    .alpha(if (hazardLit) 1f else 0f)
                                    .testTag("tactic_top_hazard_lamp")
                            )

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = (2f * s).dp)
                                    .clip(RoundedCornerShape((6f * s).dp))
                                    .background(Color(0xFF13151B))
                                    .border(1.2.dp, TacticGold.copy(alpha = 0.55f), RoundedCornerShape((6f * s).dp))
                                    .padding(horizontal = (12f * s).dp, vertical = (2f * s).dp)
                                    .testTag("tactic_bottom_clock")
                            ) {
                                Text(
                                    text = currentTime,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = scaledDpSp(23.5f * s),
                                    lineHeight = scaledDpSp(25f * s),
                                    maxLines = 1,
                                    softWrap = false,
                                    color = TacticGold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }

                        // Right Contoured Wing (Voltage, Front 4x4 + Roll in middle pocket, Fuel)
                        TacticContouredWingPanel(
                            isLeft = false,
                            scale = s,
                            topLabel = "БОРТСЕТЬ",
                            topValue = "${formatOneDecimal(telemetry.voltage)} В",
                            topFrac = (telemetry.voltage - 10f) / 6f,
                            topWarn = isConnected && (telemetry.voltage < voltageMinV || telemetry.voltage > voltageMaxV),
                            topTicks = listOf("10", "13", "16"),
                            topRedAtStart = true,
                            topRedAtEnd = true,
                            bottomLabel = "БАК",
                            bottomValue = "${telemetry.fuelPercent} %",
                            bottomFrac = telemetry.fuelPercent / 100f,
                            bottomWarn = isConnected && fuelWarningPercent > 0 && telemetry.fuelPercent <= fuelWarningPercent,
                            bottomTicks = listOf("0", "1/2", "1/1"),
                            botRedAtStart = true,
                            botRedAtEnd = false,
                            showFuelPumpIcon = true,
                            tiltTitle = "КРЕН",
                            tiltDeg = telemetry.rollDeg,
                            tiltTag = "tactic_bottom_roll",
                            isSideCarView = false,
                            styleId = inclinometerStyle,
                            onTiltClick = onInclinometerClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(0.99f)
                        )
                    }
                }
            }
        }
    } else {
        // Portrait fallback for Offroad Tactic
        Column(
            modifier = modifier
                .background(TacticBg)
                .verticalScroll(rememberScrollState())
                .padding(10.dp)
                .testTag("theme_offroad_tactic"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TurnAndHazardStrip(
                leftOn = telemetry.leftTurnSignal,
                rightOn = telemetry.rightTurnSignal,
                hazardOn = telemetry.hazardLights,
                hazardTriangleOn = telemetry.hazardLights || telemetry.isLowCrawlerActive(),
                onLeftClick = { onToggleTestFlag("turnL") },
                onHazardClick = { onToggleTestFlag("haz") },
                onRightClick = { onToggleTestFlag("turnR") }
            )
            CompassHorizonTape(
                headingDeg = telemetry.headingDeg,
                directionRu = telemetry.compassDirectionRu(),
                onClick = onCompassClick,
                accentColor = TacticGold,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = currentTime,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = scaledDpSp(15f),
                color = TacticGold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF13151B))
                    .border(1.dp, TacticGold.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 12.dp, vertical = 3.dp)
                    .testTag("tactic_bottom_clock")
            )
            TacticCenterDial(
                telemetry = telemetry,
                onGearClick = { onToggleTestFlag("gear") },
                modifier = Modifier.fillMaxWidth(0.84f)
            )
            CompactFourBarGrid(
                telemetry = telemetry,
                tempWarningC = tempWarningC,
                oilPressureMinBar = oilPressureMinBar,
                fuelWarningPercent = fuelWarningPercent,
                voltageMinV = voltageMinV,
                voltageMaxV = voltageMaxV,
                valueColor = TacticGold
            )
            LuazInclinometerCard(
                pitchDeg = telemetry.pitchDeg,
                rollDeg = telemetry.rollDeg,
                styleId = inclinometerStyle,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onInclinometerClick)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                RearAxleIndicator(engaged = telemetry.rearAxleEngaged, onClick = { onToggleTestFlag("rear") })
                DiffLockIndicator(engaged = telemetry.diffLockEngaged, onClick = { onToggleTestFlag("lock") })
                LowRangeIndicator(engaged = telemetry.lowGearEngaged, onClick = { onToggleTestFlag("low") })
                BrakeIndicator(engaged = telemetry.brakesEngaged, onClick = { onToggleTestFlag("brake") })
            }
        }
    }
}

@Composable
private fun TacticTurnArrow(
    pointingLeft: Boolean,
    lit: Boolean,
    scale: Float,
    onClick: () -> Unit
) {
    val color = if (lit) LuazGreenBright else Color(0xFF1F2723)
    Canvas(
        modifier = Modifier
            .size((36f * scale).dp)
            .clickable(onClick = onClick)
    ) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            if (pointingLeft) {
                moveTo(0f, h * 0.5f)
                lineTo(w * 0.48f, h * 0.12f)
                lineTo(w * 0.48f, h * 0.34f)
                lineTo(w, h * 0.34f)
                lineTo(w, h * 0.66f)
                lineTo(w * 0.48f, h * 0.66f)
                lineTo(w * 0.48f, h * 0.88f)
                close()
            } else {
                moveTo(w, h * 0.5f)
                lineTo(w * 0.52f, h * 0.12f)
                lineTo(w * 0.52f, h * 0.34f)
                lineTo(0f, h * 0.34f)
                lineTo(0f, h * 0.66f)
                lineTo(w * 0.52f, h * 0.66f)
                lineTo(w * 0.52f, h * 0.88f)
                close()
            }
        }
        drawPath(path, color = color)
    }
}

@Composable
private fun TacticHazardTriangle(
    lit: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (lit) TacticCrimson else Color(0xFF7B2520)
    Canvas(
        modifier = modifier
            .size((22f * scale).dp)
            .clickable(onClick = onClick)
    ) {
        val w = size.width
        val h = size.height
        val outer = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.94f, h * 0.88f)
            lineTo(w * 0.06f, h * 0.88f)
            close()
        }
        val strokeW = (size.minDimension * 0.105f).coerceAtLeast(2.2f)
        if (lit) {
            drawPath(
                outer,
                color = TacticCrimson.copy(alpha = 0.24f),
                style = Stroke(width = strokeW * 2.1f, cap = StrokeCap.Round)
            )
        }
        drawPath(outer, color = color, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        drawLine(
            color = color,
            start = Offset(w * 0.5f, h * 0.35f),
            end = Offset(w * 0.5f, h * 0.64f),
            strokeWidth = (size.minDimension * 0.095f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = color,
            radius = (size.minDimension * 0.068f).coerceAtLeast(1.5f),
            center = Offset(w * 0.5f, h * 0.76f)
        )
    }
}

@Composable
private fun TacticFloatingStatus(
    title: String,
    engaged: Boolean,
    scale: Float,
    isLockVariant: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .alpha(if (engaged) 1f else 0f)
            .clickable(onClick = onClick)
            .padding(horizontal = (4f * scale).dp, vertical = (2f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((8f * scale).dp)
    ) {
        if (!isLockVariant) {
            Canvas(modifier = Modifier.size((42f * scale).dp)) {
                drawRearChassisEmblem(
                    color = TacticGold,
                    bgColor = TacticBg,
                    isLock = false
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                fontFamily = Exo2FontFamily,
                fontSize = scaledDpSp(11f * scale),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                color = TacticGoldSoft
            )
            Text(
                text = "ВКЛ",
                fontFamily = Exo2FontFamily,
                fontSize = scaledDpSp(20f * scale),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                color = TacticGold
            )
        }
        if (isLockVariant) {
            Canvas(modifier = Modifier.size((42f * scale).dp)) {
                drawRearChassisEmblem(
                    color = TacticGold,
                    bgColor = TacticBg,
                    isLock = true
                )
            }
        }
    }
}

@Composable
private fun TacticCenterDial(
    telemetry: VehicleTelemetry,
    onGearClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val perf = LocalPerformanceProfile.current
    val animRpm = rememberPerfFloat((telemetry.rpm / 6000f).coerceIn(0f, 1.04f), "tactic_rpm")
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        val dialDp = min(maxWidth, maxHeight)
        val s = (dialDp.value / 280f).coerceIn(0.40f, 1.85f)
        val tickSp = scaledDpSp(17.5f * s)
        val spdSp = scaledDpSp(52f * s)
        val unitSp = scaledDpSp(11.5f * s)
        val gearSp = scaledDpSp(19f * s)
        val odoSp = scaledDpSp(12f * s)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.485f
            val arcR = size.minDimension * 0.435f
            val innerR = size.minDimension * 0.275f

            if (perf == com.example.model.PerformanceProfile.ECO_LEGACY) {
                drawCircle(color = Color(0xFF0F1013), radius = outerR, center = c)
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1F1912), Color(0xFF0A0B0E)),
                        center = c,
                        radius = outerR
                    ),
                    radius = outerR,
                    center = c
                )
            }

            // Soft outer halo + crisp amber/crimson ring
            drawArc(
                color = TacticGold.copy(alpha = 0.22f),
                startAngle = 135f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(c.x - outerR, c.y - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 9f * s)
            )
            drawArc(
                color = TacticCrimson.copy(alpha = 0.26f),
                startAngle = 315f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(c.x - outerR, c.y - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 9f * s)
            )
            drawArc(
                color = TacticGold.copy(alpha = 0.9f),
                startAngle = 135f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(c.x - outerR, c.y - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 3f * s)
            )
            drawArc(
                color = TacticCrimson,
                startAngle = 315f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(c.x - outerR, c.y - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 3f * s)
            )

            // Inner golden ring around speed
            drawCircle(
                color = TacticGold.copy(alpha = 0.55f),
                radius = innerR,
                center = c,
                style = Stroke(width = 2.2f * s)
            )

            // Ticks 0..6 (x1000 rpm)
            val startAng = 135f
            val sweep = 270f
            for (i in 0..30) {
                val ang = startAng + (i / 30f) * sweep
                val rad = ang * (PI / 180.0)
                val isMaj = i % 5 == 0
                val isRed = i >= 22
                val rOut = arcR
                val rIn = arcR - (if (isMaj) size.minDimension * 0.048f else size.minDimension * 0.025f)
                drawLine(
                    color = if (isRed) TacticCrimson else TacticGold,
                    start = Offset(c.x + (rIn * cos(rad)).toFloat(), c.y + (rIn * sin(rad)).toFloat()),
                    end = Offset(c.x + (rOut * cos(rad)).toFloat(), c.y + (rOut * sin(rad)).toFloat()),
                    strokeWidth = if (isMaj) 2.6f * s else 1.3f * s,
                    cap = StrokeCap.Round
                )
                if (isMaj) {
                    val lr = rIn - size.minDimension * 0.072f
                    val layout = measurer.measure(
                        text = (i / 5).toString(),
                        style = TextStyle(
                            fontFamily = Exo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = tickSp,
                            color = if (isRed) TacticCrimson else TacticGold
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

            // Red shift warning dot near 5
            val redDotRad = (startAng + sweep * (4.9f / 6f)) * (PI / 180.0)
            drawCircle(
                color = if (telemetry.rpm >= 4800) TacticCrimson else TacticCrimson.copy(alpha = 0.7f),
                radius = 3.8f * s,
                center = Offset(
                    c.x + ((arcR - size.minDimension * 0.055f) * cos(redDotRad)).toFloat(),
                    c.y + ((arcR - size.minDimension * 0.055f) * sin(redDotRad)).toFloat()
                )
            )

            // Glowing orange-red laser needle
            val nAng = startAng + animRpm.coerceIn(0f, 1f) * sweep
            val nRad = nAng * (PI / 180.0)
            val pRad = nRad + PI / 2.0
            val tipR = arcR - 3f * s
            val baseR = innerR + 4f * s
            val halfW = size.minDimension * 0.015f
            val tip = Offset(c.x + (tipR * cos(nRad)).toFloat(), c.y + (tipR * sin(nRad)).toFloat())
            val bCenter = Offset(c.x + (baseR * cos(nRad)).toFloat(), c.y + (baseR * sin(nRad)).toFloat())
            val path = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(bCenter.x + (halfW * cos(pRad)).toFloat(), bCenter.y + (halfW * sin(pRad)).toFloat())
                lineTo(bCenter.x - (halfW * cos(pRad)).toFloat(), bCenter.y - (halfW * sin(pRad)).toFloat())
                close()
            }
            drawPath(path, color = RallyOrange)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = (4f * s).dp)
        ) {
            Text(
                text = telemetry.speedKmh.toString(),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = spdSp,
                lineHeight = spdSp,
                maxLines = 1,
                softWrap = false,
                color = TacticGold
            )
            Text(
                text = "км/ч",
                fontFamily = Exo2FontFamily,
                fontSize = unitSp,
                color = TacticGoldSoft
            )
            Spacer(modifier = Modifier.height((3f * s).dp))
            val isLowActive = telemetry.isLowCrawlerActive()
            val lowBlinkOn = rememberBlinkPulse(isLowActive)
            val gearText = telemetry.effectiveGearText()
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape((6f * s).dp))
                    .background(
                        when {
                            isLowActive -> if (lowBlinkOn) TacticCrimson else Color(0xFF281010)
                            else -> Color(0xFF1D1A13)
                        }
                    )
                    .border(
                        width = if (isLowActive) 1.5.dp else 1.dp,
                        color = when {
                            isLowActive -> if (lowBlinkOn) TacticGold else TacticCrimson.copy(alpha = 0.45f)
                            else -> TacticGold.copy(alpha = 0.55f)
                        },
                        shape = RoundedCornerShape((6f * s).dp)
                    )
                    .clickable(onClick = onGearClick)
                    .padding(horizontal = (12f * s).dp, vertical = (1.5f * s).dp)
                    .testTag("tactic_gear_badge")
            ) {
                Text(
                    text = gearText,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = gearSp,
                    maxLines = 1,
                    color = when {
                        isLowActive -> if (lowBlinkOn) Color.White else TacticCrimson.copy(alpha = 0.4f)
                        gearText == "R" -> TacticCrimson
                        else -> TacticGold
                    }
                )
            }
        }

        // Odometer placed cleanly below the inner golden ring inside the open bottom wedge
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = dialDp * 0.08f)
                .clip(RoundedCornerShape((5f * s).dp))
                .background(Color(0xFF13151B).copy(alpha = 0.92f))
                .border(1.dp, TacticGold.copy(alpha = 0.35f), RoundedCornerShape((5f * s).dp))
                .padding(horizontal = (8f * s).dp, vertical = (2f * s).dp)
                .testTag("tactic_odometer_text")
        ) {
            Text(
                text = "ОДО ${formatOdo(telemetry.odometerKm)} км",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = odoSp,
                maxLines = 1,
                softWrap = false,
                color = TacticGold
            )
        }
    }
}

@Composable
private fun TacticContouredWingPanel(
    isLeft: Boolean,
    scale: Float,
    topLabel: String,
    topValue: String,
    topFrac: Float,
    topWarn: Boolean,
    topTicks: List<String>,
    topRedAtStart: Boolean = false,
    topRedAtEnd: Boolean = false,
    bottomLabel: String,
    bottomValue: String,
    bottomFrac: Float,
    bottomWarn: Boolean,
    bottomTicks: List<String>,
    botRedAtStart: Boolean = false,
    botRedAtEnd: Boolean = false,
    showFuelPumpIcon: Boolean,
    tiltTitle: String,
    tiltDeg: Float,
    tiltTag: String,
    isSideCarView: Boolean,
    styleId: Int,
    onTiltClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animTop = rememberPerfFloat(topFrac.coerceIn(0f, 1f), "t_top")
    val animBot = rememberPerfFloat(bottomFrac.coerceIn(0f, 1f), "t_bot")
    val animTilt = rememberPerfFloat(tiltDeg.coerceIn(-40f, 40f), "t_tilt")
    val topBlinkOn = rememberBlinkPulse(topWarn)
    val botBlinkOn = rememberBlinkPulse(bottomWarn)
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = modifier) {
        val w = maxWidth
        val h = maxHeight
        val ws = mathMin(w / 230.dp, h / 350.dp).coerceIn(0.6f, 1.85f)
        val lblSp = scaledDpSp(11f * ws)
        val valSp = scaledDpSp(23f * ws)
        val tiltValSp = scaledDpSp(21f * ws)
        val tickSp = scaledDpSp(9.5f * ws)

        val topWarnCol = if (topBlinkOn) TacticCrimson else Color(0xFF7D2020)
        val botWarnCol = if (botBlinkOn) TacticCrimson else Color(0xFF7D2020)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val sw = size.width
            val sh = size.height
            val cham = (11f * ws).dp.toPx()
            val notch = (14f * ws).dp.toPx()

            // Contoured chamfered wing card polygon hugging center dial
            val cardPath = Path().apply {
                if (isLeft) {
                    moveTo(cham, 0f)
                    lineTo(sw - cham, 0f)
                    lineTo(sw, sh * 0.20f)
                    lineTo(sw - notch, sh * 0.50f)
                    lineTo(sw, sh * 0.80f)
                    lineTo(sw - cham, sh)
                    lineTo(cham, sh)
                    lineTo(0f, sh - cham)
                    lineTo(0f, cham)
                    close()
                } else {
                    moveTo(cham, 0f)
                    lineTo(sw - cham, 0f)
                    lineTo(sw, cham)
                    lineTo(sw, sh - cham)
                    lineTo(sw - cham, sh)
                    lineTo(cham, sh)
                    lineTo(0f, sh * 0.80f)
                    lineTo(notch, sh * 0.50f)
                    lineTo(0f, sh * 0.20f)
                    close()
                }
            }
            drawPath(cardPath, color = TacticCard, style = Fill)
            drawPath(cardPath, color = TacticBorder, style = Stroke(width = (1.1f * ws).dp.toPx()))

            // Draw wide straight rectangular vertical meters with separated red critical/min zones
            fun drawRectBar(
                isTop: Boolean,
                frac: Float,
                warn: Boolean,
                blinkOn: Boolean,
                labels: List<String>,
                redAtStart: Boolean,
                redAtEnd: Boolean
            ) {
                val y1 = if (isTop) sh * 0.045f else sh * 0.665f
                val y2 = if (isTop) sh * 0.335f else sh * 0.955f
                val barH = (y2 - y1).coerceAtLeast(1f)
                val barW = (20f * ws).dp.toPx()
                val barLeft = if (isLeft) (9f * ws).dp.toPx() else sw - (9f * ws).dp.toPx() - barW
                val critH = barH * 0.17f

                val warnColor = if (blinkOn) TacticCrimson else Color(0xFF7D2020)
                val trackColor = if (warn) {
                    if (blinkOn) Color(0xFF471214) else Color(0xFF1D0E10)
                } else {
                    Color(0xFF1C2029)
                }

                // Base rectangular track
                drawRect(
                    color = trackColor,
                    topLeft = Offset(barLeft, y1),
                    size = Size(barW, barH)
                )

                // Dim red background tints for separated critical zones
                if (redAtStart) {
                    drawRect(
                        color = TacticCrimson.copy(alpha = if (warn && blinkOn) 0.55f else 0.26f),
                        topLeft = Offset(barLeft, y2 - critH),
                        size = Size(barW, critH)
                    )
                }
                if (redAtEnd) {
                    drawRect(
                        color = TacticCrimson.copy(alpha = if (warn && blinkOn) 0.55f else 0.26f),
                        topLeft = Offset(barLeft, y1),
                        size = Size(barW, critH)
                    )
                }

                // Active rectangular fill rising cleanly from bottom (y2) up to fillTop
                val clampedFrac = frac.coerceIn(0f, 1f)
                val minAnchorH = (3.5f * ws).dp.toPx()
                val rawFillH = barH * clampedFrac
                val fillH = if (clampedFrac > 0.001f) rawFillH.coerceAtLeast(minAnchorH) else if (!redAtStart) minAnchorH else 0f
                val fillTop = (y2 - fillH).coerceAtLeast(y1)

                if (fillH > 0f) {
                    clipRect(left = barLeft, top = fillTop, right = barLeft + barW, bottom = y2) {
                        // Normal main amber bar
                        val safeTop = y1 + if (redAtEnd) critH else 0f
                        val safeBottom = y2 - if (redAtStart) critH else 0f
                        if (safeBottom > safeTop) {
                            drawRect(
                                color = if (warn) warnColor else TacticGold,
                                topLeft = Offset(barLeft, safeTop),
                                size = Size(barW, safeBottom - safeTop)
                            )
                        }
                        // Bottom critical fill
                        if (redAtStart) {
                            drawRect(
                                color = if (warn) warnColor else TacticCrimson,
                                topLeft = Offset(barLeft, y2 - critH),
                                size = Size(barW, critH)
                            )
                        }
                        // Top critical fill
                        if (redAtEnd) {
                            drawRect(
                                color = if (warn) warnColor else TacticCrimson,
                                topLeft = Offset(barLeft, y1),
                                size = Size(barW, critH)
                            )
                        }
                    }
                }

                // Crisp dark horizontal separator lines dividing red critical zones from main rectangle
                val divStroke = (1.6f * ws).dp.toPx()
                if (redAtStart) {
                    val divY = y2 - critH
                    drawLine(
                        color = TacticBg,
                        start = Offset(barLeft, divY),
                        end = Offset(barLeft + barW, divY),
                        strokeWidth = divStroke
                    )
                }
                if (redAtEnd) {
                    val divY = y1 + critH
                    drawLine(
                        color = TacticBg,
                        start = Offset(barLeft, divY),
                        end = Offset(barLeft + barW, divY),
                        strokeWidth = divStroke
                    )
                }

                // Sharp outer rectangular frame
                drawRect(
                    color = if (warn) warnColor else TacticBorder,
                    topLeft = Offset(barLeft, y1),
                    size = Size(barW, barH),
                    style = Stroke(width = (1.2f * ws).dp.toPx())
                )

                // Scale ticks & numbers positioned cleanly beside the inner edge of the rectangle
                val dir = if (isLeft) 1f else -1f
                val tickLabels = listOf(labels.first(), labels.last())
                val barInnerEdge = if (isLeft) barLeft + barW else barLeft
                val tickGap = (1.5f * ws).dp.toPx()
                val tickLen = (4.5f * ws).dp.toPx()
                val labelGap = (7.5f * ws).dp.toPx()
                val minEdge = (3f * ws).dp.toPx()
                listOf(0f, 0.5f, 1f).forEachIndexed { idx, f ->
                    val ty = y2 - barH * f
                    val tx = barInnerEdge + dir * tickGap
                    drawLine(
                        color = TacticGoldSoft.copy(alpha = 0.75f),
                        start = Offset(tx, ty),
                        end = Offset(tx + dir * tickLen, ty),
                        strokeWidth = (1.1f * ws).dp.toPx()
                    )
                    if (idx != 1 || labels.size >= 3) {
                        val txt = labels.getOrElse(idx) { tickLabels.last() }
                        val isLblRed = (redAtStart && idx == 0) || (redAtEnd && idx == 2)
                        val layout = measurer.measure(
                            text = txt,
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = tickSp,
                                fontWeight = FontWeight.Bold,
                                color = if (isLblRed) TacticCrimson else TacticGoldSoft
                            )
                        )
                        val lx = if (isLeft) tx + labelGap else tx - labelGap - layout.size.width
                        val ly = (ty - layout.size.height / 2f).coerceIn(minEdge, sh - layout.size.height - minEdge)
                        drawText(layout, topLeft = Offset(lx, ly))
                    }
                }
            }

            drawRectBar(true, animTop, topWarn, topBlinkOn, topTicks, topRedAtStart, topRedAtEnd)
            drawRectBar(false, animBot, bottomWarn, botBlinkOn, bottomTicks, botRedAtStart, botRedAtEnd)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = (5f * ws).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top readout centered vertically opposite the middle of the top rectangular scale
            Box(
                modifier = Modifier
                    .weight(0.305f)
                    .fillMaxWidth()
                    .padding(
                        start = if (isLeft) (60f * ws).dp else (12f * ws).dp,
                        end = if (isLeft) (12f * ws).dp else (60f * ws).dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = topLabel,
                        fontFamily = Exo2FontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = lblSp,
                        maxLines = 1,
                        color = if (topWarn) topWarnCol else TacticGoldSoft
                    )
                    Text(
                        text = topValue,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = valSp,
                        maxLines = 1,
                        softWrap = false,
                        color = if (topWarn) topWarnCol else TacticGold
                    )
                }
            }

            // Middle pocket: Pitch/Roll aligned flush with the outer scale edge beside enlarged (~1.5x) 4x4 dial
            val circleSize = min(w * 0.64f, h * 0.38f)
            Row(
                modifier = Modifier
                    .weight(0.39f)
                    .fillMaxWidth()
                    .padding(
                        start = if (isLeft) (9f * ws).dp else (13f * ws).dp,
                        end = if (isLeft) (13f * ws).dp else (9f * ws).dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((4f * ws).dp)
            ) {
                val tiltReadout: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onTiltClick)
                            .testTag(tiltTag),
                        horizontalAlignment = if (isLeft) Alignment.Start else Alignment.End
                    ) {
                        Text(
                            text = tiltTitle,
                            fontFamily = Exo2FontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = lblSp,
                            maxLines = 1,
                            softWrap = false,
                            color = TacticGoldSoft
                        )
                        Text(
                            text = formatSignedDeg(tiltDeg),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = tiltValSp,
                            maxLines = 1,
                            softWrap = false,
                            color = if (abs(tiltDeg) > 25f) TacticCrimson else TacticGold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
                val tiltDial: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .size(circleSize)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF0A0C10))
                            .border(1.3.dp, TacticBorder, RoundedCornerShape(999.dp))
                            .clickable(onClick = onTiltClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding((4f * ws).dp)) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val r = size.minDimension * 0.46f
                            drawLine(TacticCrimson, Offset(4f, c.y), Offset(size.width - 4f, c.y), (1.5f * ws).dp.toPx())
                            for (a in -50..50 step 10) {
                                for (base in listOf(0, 180)) {
                                    val rad = (a + base) * (PI / 180.0)
                                    val rIn = if (a == 0) r * 0.78f else r * 0.86f
                                    drawLine(
                                        color = TacticGoldSoft.copy(alpha = 0.65f),
                                        start = Offset(c.x + (rIn * cos(rad)).toFloat(), c.y + (rIn * sin(rad)).toFloat()),
                                        end = Offset(c.x + (r * cos(rad)).toFloat(), c.y + (r * sin(rad)).toFloat()),
                                        strokeWidth = (1.0f * ws).dp.toPx()
                                    )
                                }
                            }
                            rotate(degrees = if (isSideCarView) -animTilt else animTilt, pivot = c) {
                                if (isSideCarView) {
                                    drawLuazSideProfile(styleId, TacticGold)
                                } else {
                                    drawLuazFrontProfile(styleId, TacticGold)
                                }
                            }
                        }
                    }
                }
                if (isLeft) {
                    tiltReadout()
                    tiltDial()
                } else {
                    tiltDial()
                    tiltReadout()
                }
            }

            // Bottom readout centered vertically opposite the middle of the bottom rectangular scale
            Box(
                modifier = Modifier
                    .weight(0.305f)
                    .fillMaxWidth()
                    .padding(
                        start = if (isLeft) (60f * ws).dp else (12f * ws).dp,
                        end = if (isLeft) (12f * ws).dp else (60f * ws).dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((4f * ws).dp)
                    ) {
                        if (showFuelPumpIcon) {
                            Canvas(modifier = Modifier.size((10f * ws).dp, (12f * ws).dp)) {
                                val pumpCol = if (bottomWarn) botWarnCol else TacticGoldSoft
                                drawRoundRect(
                                    color = pumpCol,
                                    topLeft = Offset(0f, 0f),
                                    size = Size(size.width * 0.8f, size.height),
                                    cornerRadius = CornerRadius(2f, 2f),
                                    style = Stroke(width = (1.2f * ws).dp.toPx())
                                )
                                drawRect(
                                    color = pumpCol,
                                    topLeft = Offset(size.width * 0.16f, size.height * 0.2f),
                                    size = Size(size.width * 0.48f, size.height * 0.34f)
                                )
                            }
                        }
                        Text(
                            text = bottomLabel,
                            fontFamily = Exo2FontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = lblSp,
                            maxLines = 1,
                            color = if (bottomWarn) botWarnCol else TacticGoldSoft
                        )
                    }
                    Text(
                        text = bottomValue,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = valSp,
                        maxLines = 1,
                        softWrap = false,
                        color = if (bottomWarn) botWarnCol else TacticGold
                    )
                }
            }
        }
    }
}

/* ============================================================================
 *  THEME 3: RETRO RALLY / VEGLIA 4x4 (Fidelity match to User Image 2)
 * ============================================================================ */

@Composable
fun RetroRallyClusterView(
    telemetry: VehicleTelemetry,
    currentTime: String,
    inclinometerStyle: Int,
    isWide: Boolean,
    tempWarningC: Int = 110,
    oilPressureMinBar: Float = 1.0f,
    fuelWarningPercent: Int = 15,
    voltageMinV: Float = 11.5f,
    voltageMaxV: Float = 15.2f,
    onToggleTestFlag: (String) -> Unit,
    onCompassClick: () -> Unit,
    onInclinometerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = telemetry.dataSource != TelemetrySource.DISCONNECTED

    if (isWide) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(RallyBg)
                .testTag("theme_retro_rally")
        ) {
            val s = mathMin(maxWidth / 960.dp, maxHeight / 540.dp).coerceIn(0.48f, 1.8f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = (12f * s).dp, vertical = (6f * s).dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // TOP RECESSED BAR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = (2f * s).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((8f * s).dp)
                ) {
                    // Left Green Turn Arrow Pod
                    Box(
                        modifier = Modifier
                            .size(width = (68f * s).dp, height = (52f * s).dp)
                            .clip(RoundedCornerShape((8f * s).dp))
                            .background(RallyPod)
                            .border(1.dp, RallyBorder, RoundedCornerShape((8f * s).dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        TacticTurnArrow(
                            pointingLeft = true,
                            lit = rememberBlinkPulse(telemetry.leftTurnSignal || telemetry.hazardLights) &&
                                (telemetry.leftTurnSignal || telemetry.hazardLights),
                            scale = s * 0.92f,
                            onClick = { onToggleTestFlag("turnL") }
                        )
                    }

                    // Rear Axle Recessed Pod
                    RallyAxleStatusPod(
                        title = "ЗАДНИЙ МОСТ",
                        engaged = telemetry.rearAxleEngaged,
                        isLockVariant = false,
                        scale = s,
                        onClick = { onToggleTestFlag("rear") },
                        modifier = Modifier.width((186f * s).dp).height((52f * s).dp)
                    )

                    // Center Hazard Lamp + Recessed Compass Tape
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape((6f * s).dp))
                                .background(RallyPod)
                                .border(1.dp, RallyBorder, RoundedCornerShape((6f * s).dp))
                                .padding(horizontal = (28f * s).dp, vertical = (2f * s).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val rallyHazActive = telemetry.hazardLights || telemetry.isLowCrawlerActive()
                            TacticHazardTriangle(
                                lit = rememberBlinkPulse(rallyHazActive) && rallyHazActive,
                                scale = s * 0.85f,
                                onClick = { onToggleTestFlag("haz") }
                            )
                        }
                        Spacer(modifier = Modifier.height((2f * s).dp))
                        CompassHorizonTape(
                            headingDeg = telemetry.headingDeg,
                            directionRu = telemetry.compassDirectionRu(),
                            onClick = onCompassClick,
                            accentColor = RallyCream,
                            scale = s,
                            modifier = Modifier.fillMaxWidth(0.95f)
                        )
                    }

                    // Diff Lock Recessed Pod
                    RallyAxleStatusPod(
                        title = "БЛОКИРОВКА",
                        engaged = telemetry.diffLockEngaged,
                        isLockVariant = true,
                        scale = s,
                        onClick = { onToggleTestFlag("lock") },
                        modifier = Modifier.width((186f * s).dp).height((52f * s).dp)
                    )

                    // Right Green Turn Arrow Pod
                    Box(
                        modifier = Modifier
                            .size(width = (68f * s).dp, height = (52f * s).dp)
                            .clip(RoundedCornerShape((8f * s).dp))
                            .background(RallyPod)
                            .border(1.dp, RallyBorder, RoundedCornerShape((8f * s).dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        TacticTurnArrow(
                            pointingLeft = false,
                            lit = rememberBlinkPulse(telemetry.rightTurnSignal || telemetry.hazardLights) &&
                                (telemetry.rightTurnSignal || telemetry.hazardLights),
                            scale = s * 0.92f,
                            onClick = { onToggleTestFlag("turnR") }
                        )
                    }
                }

                // MIDDLE 3-COLUMN ANALOG BEZEL GRID
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = (3f * s).dp)
                ) {
                    val dialSize = min(maxWidth * 0.40f, maxHeight * 0.99f)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((10f * s).dp)
                    ) {
                        // Left 3 Stacked Analog Pods
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy((6f * s).dp)
                        ) {
                            RetroAnalogSidePod(
                                title = "ДАВЛ. МАСЛА",
                                valueText = "${formatOneDecimal(telemetry.oilPressureBar)} бар",
                                fraction = telemetry.oilPressureBar / 8f,
                                isLeft = true,
                                isWarning = isConnected && telemetry.oilPressureBar < oilPressureMinBar,
                                labels = listOf("0", "2", "4", "6", "8"),
                                redZoneStart = true,
                                redZoneEnd = false,
                                iconType = 0,
                                scale = s,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            RetroSlopeCircularPod(
                                title = "ТАНГАЖ ${formatSignedDeg(telemetry.pitchDeg)}",
                                subtitle = when {
                                    telemetry.pitchDeg > 2f -> "ПОДЪЁМ ↑"
                                    telemetry.pitchDeg < -2f -> "СПУСК ↓"
                                    else -> "ГОРИЗОНТ"
                                },
                                angleDeg = telemetry.pitchDeg,
                                isSideView = true,
                                styleId = inclinometerStyle,
                                scale = s,
                                onClick = onInclinometerClick,
                                modifier = Modifier.weight(1.18f).fillMaxWidth()
                            )
                            RetroAnalogSidePod(
                                title = "ТЕМП. МАСЛА",
                                valueText = "${telemetry.oilTempC} °C",
                                fraction = (telemetry.oilTempC - 40f) / 100f,
                                isLeft = true,
                                isWarning = telemetry.oilTempC > tempWarningC,
                                labels = listOf("40", "60", "100", "140"),
                                redZoneStart = false,
                                redZoneEnd = true,
                                iconType = 1,
                                scale = s,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }

                        // Center Veglia Analog Tachometer + Amber Backlit LCD Window + Drum Odometer
                        Box(
                            modifier = Modifier.size(dialSize),
                            contentAlignment = Alignment.Center
                        ) {
                            RetroCenterAnalogDial(
                                telemetry = telemetry,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Right 3 Stacked Analog Pods (symmetric with left wing)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy((6f * s).dp)
                        ) {
                            RetroAnalogSidePod(
                                title = "БОРТСЕТЬ",
                                valueText = "${formatOneDecimal(telemetry.voltage)} В",
                                fraction = (telemetry.voltage - 10f) / 6f,
                                isLeft = false,
                                isWarning = isConnected && (telemetry.voltage < voltageMinV || telemetry.voltage > voltageMaxV),
                                labels = listOf("10", "12", "14", "16"),
                                redZoneStart = true,
                                redZoneEnd = true,
                                iconType = 2,
                                scale = s,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            RetroSlopeCircularPod(
                                title = "КРЕН ${formatSignedDeg(telemetry.rollDeg)}",
                                subtitle = when {
                                    telemetry.rollDeg < -2f -> "ВЛЕВО ←"
                                    telemetry.rollDeg > 2f -> "ВПРАВО →"
                                    else -> "РОВНО"
                                },
                                angleDeg = telemetry.rollDeg,
                                isSideView = false,
                                styleId = inclinometerStyle,
                                scale = s,
                                onClick = onInclinometerClick,
                                modifier = Modifier.weight(1.18f).fillMaxWidth()
                            )
                            RetroAnalogSidePod(
                                title = "БАК",
                                valueText = "${telemetry.fuelPercent} %",
                                fraction = telemetry.fuelPercent / 100f,
                                isLeft = false,
                                isWarning = isConnected && fuelWarningPercent > 0 && telemetry.fuelPercent <= fuelWarningPercent,
                                labels = listOf("0", "1/2", "1/1"),
                                redZoneStart = true,
                                redZoneEnd = false,
                                iconType = 3,
                                scale = s,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                    }
                }

                // BOTTOM MOLDING: Clock above L + Dual Brake Lamps
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = (2f * s).dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((3f * s).dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape((5f * s).dp))
                                .background(RallyPod)
                                .border(1.dp, RallyCreamSoft.copy(alpha = 0.55f), RoundedCornerShape((5f * s).dp))
                                .padding(horizontal = (10f * s).dp, vertical = (1.5f * s).dp)
                                .testTag("rally_bottom_clock")
                        ) {
                            Text(
                                text = currentTime,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = scaledDpSp(14.5f * s),
                                lineHeight = scaledDpSp(16f * s),
                                maxLines = 1,
                                softWrap = false,
                                color = RallyCream,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((72f * s).dp)
                        ) {
                            BareBrakeLamp(
                                engaged = telemetry.brakesEngaged,
                                scale = s,
                                onClick = { onToggleTestFlag("brake") }
                            )
                            BareLowRangeBadge(
                                engaged = telemetry.lowGearEngaged,
                                scale = s,
                                accent = RallyCream,
                                onClick = { onToggleTestFlag("low") }
                            )
                            BareBrakeLamp(
                                engaged = telemetry.brakesEngaged,
                                scale = s,
                                onClick = { onToggleTestFlag("brake") }
                            )
                        }
                    }
                }
            }
        }
    } else {
        // Portrait fallback for Retro Rally
        Column(
            modifier = modifier
                .background(RallyBg)
                .verticalScroll(rememberScrollState())
                .padding(10.dp)
                .testTag("theme_retro_rally"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TurnAndHazardStrip(
                leftOn = telemetry.leftTurnSignal,
                rightOn = telemetry.rightTurnSignal,
                hazardOn = telemetry.hazardLights,
                hazardTriangleOn = telemetry.hazardLights || telemetry.isLowCrawlerActive(),
                onLeftClick = { onToggleTestFlag("turnL") },
                onHazardClick = { onToggleTestFlag("haz") },
                onRightClick = { onToggleTestFlag("turnR") }
            )
            CompassHorizonTape(
                headingDeg = telemetry.headingDeg,
                directionRu = telemetry.compassDirectionRu(),
                onClick = onCompassClick,
                accentColor = RallyCream,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = currentTime,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = scaledDpSp(15f),
                color = RallyCream,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(RallyPod)
                    .border(1.dp, RallyCreamSoft.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 12.dp, vertical = 3.dp)
                    .testTag("rally_bottom_clock")
            )
            RetroCenterAnalogDial(
                telemetry = telemetry,
                modifier = Modifier.fillMaxWidth(0.84f)
            )
            CompactFourBarGrid(
                telemetry = telemetry,
                tempWarningC = tempWarningC,
                oilPressureMinBar = oilPressureMinBar,
                fuelWarningPercent = fuelWarningPercent,
                voltageMinV = voltageMinV,
                voltageMaxV = voltageMaxV
            )
            LuazInclinometerCard(
                pitchDeg = telemetry.pitchDeg,
                rollDeg = telemetry.rollDeg,
                styleId = inclinometerStyle,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onInclinometerClick)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                RearAxleIndicator(engaged = telemetry.rearAxleEngaged, onClick = { onToggleTestFlag("rear") })
                DiffLockIndicator(engaged = telemetry.diffLockEngaged, onClick = { onToggleTestFlag("lock") })
                LowRangeIndicator(engaged = telemetry.lowGearEngaged, onClick = { onToggleTestFlag("low") })
                BrakeIndicator(engaged = telemetry.brakesEngaged, onClick = { onToggleTestFlag("brake") })
            }
        }
    }
}

@Composable
private fun RallyAxleStatusPod(
    title: String,
    engaged: Boolean,
    isLockVariant: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isLockVariant) TacticCrimson else RallyCream
    Row(
        modifier = modifier
            .alpha(if (engaged) 1f else 0f)
            .clip(RoundedCornerShape((8f * scale).dp))
            .background(RallyPod)
            .border(1.dp, activeColor.copy(alpha = 0.55f), RoundedCornerShape((8f * scale).dp))
            .clickable(onClick = onClick)
            .padding(horizontal = (12f * scale).dp, vertical = (4f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = title,
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = scaledDpSp(10f * scale),
                maxLines = 1,
                color = RallyCreamSoft
            )
            Text(
                text = "ВКЛ",
                fontFamily = Exo2FontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = scaledDpSp(16f * scale),
                maxLines = 1,
                color = activeColor
            )
        }
        Canvas(modifier = Modifier.size((38f * scale).dp)) {
            drawRearChassisEmblem(
                color = activeColor,
                bgColor = RallyPod,
                isLock = isLockVariant
            )
        }
    }
}

@Composable
private fun RetroCenterAnalogDial(
    telemetry: VehicleTelemetry,
    modifier: Modifier = Modifier
) {
    val animRpm = rememberPerfFloat((telemetry.rpm / 6000f).coerceIn(0f, 1.04f), "rally_rpm")
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        val dialDp = min(maxWidth, maxHeight)
        val s = (dialDp.value / 280f).coerceIn(0.40f, 1.85f)
        val tickSp = scaledDpSp(16.5f * s)
        val spdSp = scaledDpSp(32f * s)
        val unitSp = scaledDpSp(10f * s)
        val gearSp = scaledDpSp(16f * s)
        val odoSp = scaledDpSp(9.5f * s)
        val capSp = scaledDpSp(8.5f * s)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.488f
            val bezelR = size.minDimension * 0.460f
            val tickR = size.minDimension * 0.436f
            val innerR = size.minDimension * 0.252f

            // Matte molded bezel rim
            drawCircle(color = Color(0xFF1E2229), radius = outerR, center = c)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF20242B), Color(0xFF101215)),
                    center = c,
                    radius = bezelR
                ),
                radius = bezelR,
                center = c
            )
            drawCircle(color = Color(0xFF353B45), radius = outerR, center = c, style = Stroke(2.2f * s))
            drawCircle(color = Color(0xFF0A0B0D), radius = bezelR, center = c, style = Stroke(3f * s))

            // Ticks 0..6
            val startAng = 135f
            val sweep = 270f
            for (i in 0..30) {
                val ang = startAng + (i / 30f) * sweep
                val rad = ang * (PI / 180.0)
                val isMaj = i % 5 == 0
                val isRed = i >= 22
                val rIn = tickR - (if (isMaj) size.minDimension * 0.044f else size.minDimension * 0.022f)
                drawLine(
                    color = if (isRed) TacticCrimson else RallyCream,
                    start = Offset(c.x + (rIn * cos(rad)).toFloat(), c.y + (rIn * sin(rad)).toFloat()),
                    end = Offset(c.x + (tickR * cos(rad)).toFloat(), c.y + (tickR * sin(rad)).toFloat()),
                    strokeWidth = if (isMaj) 2.5f * s else 1.2f * s
                )
                if (isMaj) {
                    val lr = rIn - size.minDimension * 0.062f
                    val layout = measurer.measure(
                        text = (i / 5).toString(),
                        style = TextStyle(
                            fontFamily = Exo2FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = tickSp,
                            color = if (isRed) TacticCrimson else RallyCream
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

            // Bottom tachometer unit caption in open arc between 0 and 6
            val unitLayout = measurer.measure(
                text = "×1000 ОБ/МИН",
                style = TextStyle(
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = capSp,
                    color = RallyCreamSoft
                )
            )
            drawText(
                textLayoutResult = unitLayout,
                topLeft = Offset(
                    c.x - unitLayout.size.width / 2f,
                    c.y + size.minDimension * 0.345f - unitLayout.size.height / 2f
                )
            )

            // Recessed inner ring isolating center speedometer from tachometer needle & numbers
            drawCircle(color = Color(0xFF121418), radius = innerR, center = c)
            drawCircle(
                color = RallyCreamSoft.copy(alpha = 0.42f),
                radius = innerR,
                center = c,
                style = Stroke(1.6f * s)
            )

            // Solid orange physical needle strictly between inner ring and outer ticks
            val nAng = startAng + animRpm.coerceIn(0f, 1f) * sweep
            val nRad = nAng * (PI / 180.0)
            val pRad = nRad + PI / 2.0
            val tipR = tickR - 2f * s
            val tailR = innerR + 2f * s
            val halfW = size.minDimension * 0.015f
            val tip = Offset(c.x + (tipR * cos(nRad)).toFloat(), c.y + (tipR * sin(nRad)).toFloat())
            val tail = Offset(c.x + (tailR * cos(nRad)).toFloat(), c.y + (tailR * sin(nRad)).toFloat())
            val p = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(tail.x + (halfW * cos(pRad)).toFloat(), tail.y + (halfW * sin(pRad)).toFloat())
                lineTo(tail.x - (halfW * cos(pRad)).toFloat(), tail.y - (halfW * sin(pRad)).toFloat())
                close()
            }
            drawPath(p, color = RallyOrange)
        }

        // Amber backlit LCD windows + mechanical rolling drum odometer centered strictly inside innerR
        val odoWhole = telemetry.odometerKm.toInt()
        val odoDec = ((telemetry.odometerKm - odoWhole) * 10).toInt().coerceIn(0, 9)
        val odoWholeStr = odoWhole.toString().let { raw ->
            buildString {
                raw.forEachIndexed { idx, ch ->
                    if (idx > 0 && (raw.length - idx) % 3 == 0) append(' ')
                    append(ch)
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Backlit LCD Speed Box
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .clip(RoundedCornerShape((5f * s).dp))
                    .background(Brush.verticalGradient(listOf(RallyLcdBg, RallyLcdBgDark)))
                    .border((1.4f * s).coerceAtLeast(1f).dp, Color(0xFF473A1E), RoundedCornerShape((5f * s).dp))
                    .padding(horizontal = (9f * s).dp, vertical = (2f * s).dp)
            ) {
                Text(
                    text = telemetry.speedKmh.toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = spdSp,
                    lineHeight = spdSp,
                    maxLines = 1,
                    softWrap = false,
                    color = RallyLcdInk
                )
                Spacer(modifier = Modifier.width((3f * s).dp))
                Text(
                    text = "км/ч",
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = unitSp,
                    color = RallyLcdInk,
                    modifier = Modifier.padding(bottom = (3f * s).dp)
                )
            }
            Spacer(modifier = Modifier.height((3.5f * s).dp))
            // Backlit LCD Gear Box
            val isLowActive = telemetry.isLowCrawlerActive()
            val lowBlinkOn = rememberBlinkPulse(isLowActive)
            val gearText = telemetry.effectiveGearText()
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape((4f * s).dp))
                    .background(
                        if (isLowActive && lowBlinkOn) {
                            Brush.verticalGradient(listOf(TacticCrimson, Color(0xFFA82018)))
                        } else {
                            Brush.verticalGradient(listOf(RallyLcdBg, RallyLcdBgDark))
                        }
                    )
                    .border(
                        (1.1f * s).coerceAtLeast(0.8f).dp,
                        if (isLowActive && lowBlinkOn) TacticGold else Color(0xFF473A1E),
                        RoundedCornerShape((4f * s).dp)
                    )
                    .padding(horizontal = (8f * s).dp, vertical = (1f * s).dp)
            ) {
                Text(
                    text = gearText,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = gearSp,
                    lineHeight = gearSp,
                    maxLines = 1,
                    color = when {
                        isLowActive -> if (lowBlinkOn) Color.White else TacticCrimson.copy(alpha = 0.55f)
                        gearText == "R" -> TacticCrimson
                        else -> RallyLcdInk
                    }
                )
            }
            Spacer(modifier = Modifier.height((4f * s).dp))
            // Mechanical Rolling Drum Odometer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((2f * s).dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape((3.5f * s).dp))
                        .background(Color(0xFF0E1014))
                        .border(1.dp, RallyBorder, RoundedCornerShape((3.5f * s).dp))
                        .padding(horizontal = (4f * s).dp, vertical = (1f * s).dp)
                ) {
                    Text(
                        text = odoWholeStr,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = odoSp,
                        maxLines = 1,
                        softWrap = false,
                        color = RallyCream
                    )
                    Spacer(modifier = Modifier.width((2f * s).dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF5A4520))
                            .padding(horizontal = (2.5f * s).dp)
                    ) {
                        Text(
                            text = ",$odoDec",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = odoSp,
                            color = RallyCream
                        )
                    }
                }
                Text("км", fontFamily = Exo2FontFamily, fontSize = capSp, color = RallyCreamSoft)
            }
        }
    }
}

@Composable
private fun RetroAnalogSidePod(
    title: String,
    valueText: String,
    fraction: Float,
    isLeft: Boolean,
    isWarning: Boolean,
    labels: List<String>,
    redZoneStart: Boolean,
    redZoneEnd: Boolean,
    iconType: Int, // 0=oilP, 1=oilT, 2=volt, 3=fuel
    scale: Float,
    modifier: Modifier = Modifier
) {
    val animFrac = rememberPerfFloat(fraction.coerceIn(0f, 1f), "rally_side")
    val pulseOn = rememberBlinkPulse(isWarning)
    val measurer = rememberTextMeasurer()
    val titleSp = scaledDpSp(12.5f * scale)
    val valSp = scaledDpSp(25.5f * scale)
    val tickLblSp = scaledDpSp(9.5f * scale)
    val warnColor = if (pulseOn) TacticCrimson else Color(0xFF7D2020)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape((10f * scale).dp))
            .background(if (isWarning && pulseOn) Color(0xFF2B1214) else RallyPod)
            .border(
                width = if (isWarning) 1.5.dp else 1.dp,
                color = if (isWarning) warnColor else RallyBorder,
                shape = RoundedCornerShape((10f * scale).dp)
            )
            .padding(horizontal = (10f * scale).dp, vertical = (5f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((6f * scale).dp)
    ) {
        if (!isLeft) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = titleSp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isWarning) warnColor else RallyCreamSoft
                )
                Spacer(modifier = Modifier.height((2f * scale).dp))
                Text(
                    text = valueText,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = valSp,
                    maxLines = 1,
                    softWrap = false,
                    color = if (isWarning) warnColor else RallyCream,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        // Bottom-to-top vertical rectangular column gauge with scale ticks & danger zones
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width((64f * scale).dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barW = (size.width * 0.34f).coerceAtLeast(10f * scale)
                val barLeft = if (isLeft) 2f * scale else size.width - barW - 2f * scale
                val barTop = size.height * 0.08f
                val barBot = size.height * 0.92f
                val barH = (barBot - barTop).coerceAtLeast(8f)

                // Recessed rectangular track background
                drawRoundRect(
                    color = if (isWarning) {
                        if (pulseOn) Color(0xFF561515) else Color(0xFF241114)
                    } else {
                        RallyWell
                    },
                    topLeft = Offset(barLeft, barTop),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(2.5f * scale, 2.5f * scale)
                )

                // Subtle danger zones inside the rectangular column
                val zoneH = barH * 0.22f
                if (redZoneStart) {
                    drawRect(
                        color = if (isWarning) warnColor.copy(alpha = 0.72f) else TacticCrimson.copy(alpha = 0.32f),
                        topLeft = Offset(barLeft, barBot - zoneH),
                        size = Size(barW, zoneH)
                    )
                }
                if (redZoneEnd) {
                    drawRect(
                        color = if (isWarning) warnColor.copy(alpha = 0.72f) else TacticCrimson.copy(alpha = 0.32f),
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barW, zoneH)
                    )
                }

                // Active bottom-to-top rectangular fill column
                val fillH = barH * animFrac
                if (fillH > 1.5f) {
                    val fillColor = when {
                        isWarning -> warnColor
                        (redZoneStart && animFrac <= 0.22f) || (redZoneEnd && animFrac >= 0.78f) -> TacticCrimson
                        else -> RallyCream
                    }
                    drawRect(
                        color = fillColor,
                        topLeft = Offset(barLeft + 1.2f * scale, barBot - fillH),
                        size = Size((barW - 2.4f * scale).coerceAtLeast(2f), fillH)
                    )
                }

                // Segmented horizontal dividers across the column for crisp bar-graph feel
                val segCount = 8
                for (sIdx in 1 until segCount) {
                    val sy = barBot - barH * (sIdx / segCount.toFloat())
                    drawLine(
                        color = RallyPod.copy(alpha = 0.85f),
                        start = Offset(barLeft, sy),
                        end = Offset(barLeft + barW, sy),
                        strokeWidth = (1.3f * scale).coerceAtLeast(1f)
                    )
                }

                // Outer crisp rectangular frame border
                val rimCol = if (isWarning) warnColor else RallyCreamSoft.copy(alpha = 0.65f)
                drawRoundRect(
                    color = rimCol,
                    topLeft = Offset(barLeft, barTop),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(2.5f * scale, 2.5f * scale),
                    style = Stroke(width = 1.4f * scale)
                )

                // Scale ticks & bottom-to-top numbers on the inner side of the rectangle
                val cnt = (labels.size - 1).coerceAtLeast(1)
                labels.forEachIndexed { idx, txt ->
                    val f = idx / cnt.toFloat()
                    val ty = barBot - barH * f
                    val tickStart = if (isLeft) barLeft + barW else barLeft
                    val tickEnd = if (isLeft) barLeft + barW + 5f * scale else barLeft - 5f * scale
                    val isRedLbl = (redZoneStart && idx == 0) || (redZoneEnd && idx == cnt)
                    drawLine(
                        color = if (isRedLbl) TacticCrimson else RallyCreamSoft,
                        start = Offset(tickStart, ty),
                        end = Offset(tickEnd, ty),
                        strokeWidth = 1.4f * scale
                    )
                    val layout = measurer.measure(
                        text = txt,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = tickLblSp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRedLbl) TacticCrimson else RallyCream
                        )
                    )
                    val lx = if (isLeft) {
                        tickEnd + 3f * scale
                    } else {
                        (tickEnd - 3f * scale - layout.size.width).coerceAtLeast(0f)
                    }
                    val ly = (ty - layout.size.height / 2f).coerceIn(0f, size.height - layout.size.height)
                    drawText(layout, topLeft = Offset(lx, ly))
                }
            }
        }

        if (isLeft) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = titleSp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isWarning) warnColor else RallyCreamSoft
                )
                Spacer(modifier = Modifier.height((2f * scale).dp))
                Text(
                    text = valueText,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = valSp,
                    maxLines = 1,
                    softWrap = false,
                    color = if (isWarning) warnColor else RallyCream,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
private fun RetroSlopeCircularPod(
    title: String,
    subtitle: String,
    angleDeg: Float,
    isSideView: Boolean,
    styleId: Int,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animAngle = rememberPerfFloat(angleDeg.coerceIn(-40f, 40f), "rally_slope")
    Column(
        modifier = modifier
            .clip(RoundedCornerShape((10f * scale).dp))
            .background(RallyPod)
            .border(1.dp, RallyBorder, RoundedCornerShape((10f * scale).dp))
            .clickable(onClick = onClick)
            .padding(horizontal = (6f * scale).dp, vertical = (4f * scale).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaledDpSp(10.5f * scale),
            maxLines = 1,
            color = if (abs(angleDeg) > 25f) TacticCrimson else RallyCream
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(999.dp))
                .background(RallyWell)
                .border(1.dp, RallyBorder, RoundedCornerShape(999.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding((3f * scale).dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.47f
                // Perspective 3D ground grid & horizon slope
                drawLine(RallyCream.copy(alpha = 0.45f), Offset(4f, size.height * 0.78f), Offset(size.width - 4f, size.height * 0.78f), 1.2f * scale)
                drawLine(RallyCream.copy(alpha = 0.22f), Offset(size.width * 0.16f, size.height * 0.88f), Offset(size.width * 0.84f, size.height * 0.88f), 1f * scale)
                drawLine(RallyCream.copy(alpha = 0.2f), Offset(size.width * 0.25f, size.height * 0.78f), Offset(size.width * 0.12f, size.height * 0.92f), 1f * scale)
                drawLine(RallyCream.copy(alpha = 0.2f), Offset(size.width * 0.75f, size.height * 0.78f), Offset(size.width * 0.88f, size.height * 0.92f), 1f * scale)

                // Degree tick marks left & right
                for (a in -45..45 step 15) {
                    for (base in listOf(0, 180)) {
                        val rad = (a + base) * (PI / 180.0)
                        drawLine(
                            color = RallyCreamSoft.copy(alpha = 0.6f),
                            start = Offset(c.x + (r * 0.86f * cos(rad)).toFloat(), c.y + (r * 0.86f * sin(rad)).toFloat()),
                            end = Offset(c.x + (r * cos(rad)).toFloat(), c.y + (r * sin(rad)).toFloat()),
                            strokeWidth = 1.2f * scale
                        )
                    }
                }
                rotate(degrees = if (isSideView) -animAngle else animAngle, pivot = c) {
                    if (isSideView) {
                        drawLuazSideProfile(styleId, RallyCream)
                    } else {
                        drawLuazFrontProfile(styleId, RallyCream)
                    }
                }
            }
        }
        Text(
            text = subtitle,
            fontFamily = Exo2FontFamily,
            fontSize = scaledDpSp(9.5f * scale),
            maxLines = 1,
            color = RallyCreamSoft
        )
    }
}

/* ============================================================================
 *  SHARED BARE INDICATORS
 * ============================================================================ */

@Composable
private fun BareBrakeLamp(
    engaged: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (engaged) TacticCrimson else Color(0xFF5A2220)
    Canvas(
        modifier = modifier
            .size((32f * scale).dp)
            .clickable(onClick = onClick)
    ) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.34f
        val shoeR = size.minDimension * 0.46f
        val sw = (size.minDimension * 0.085f).coerceAtLeast(2f)
        if (engaged) {
            drawCircle(color = TacticCrimson.copy(alpha = 0.22f), radius = shoeR, center = c)
        }
        drawCircle(color = activeColor, radius = r, center = c, style = Stroke(width = sw))
        drawArc(
            color = activeColor,
            startAngle = 135f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(c.x - shoeR, c.y - shoeR),
            size = Size(shoeR * 2f, shoeR * 2f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        drawArc(
            color = activeColor,
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(c.x - shoeR, c.y - shoeR),
            size = Size(shoeR * 2f, shoeR * 2f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        drawLine(activeColor, Offset(c.x, c.y - r * 0.48f), Offset(c.x, c.y + r * 0.15f), sw, StrokeCap.Round)
        drawCircle(
            activeColor,
            radius = (size.minDimension * 0.062f).coerceAtLeast(1.5f),
            center = Offset(c.x, c.y + r * 0.48f)
        )
    }
}

@Composable
private fun BareLowRangeBadge(
    engaged: Boolean,
    scale: Float,
    accent: Color,
    onClick: () -> Unit
) {
    val c = if (engaged) accent else Color(0xFF434954)
    Box(
        modifier = Modifier
            .size((32f * scale).dp)
            .clip(RoundedCornerShape((6f * scale).dp))
            .background(if (engaged) c.copy(alpha = 0.16f) else Color.Transparent)
            .border(1.8.dp, c, RoundedCornerShape((6f * scale).dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "L",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = scaledDpSp(18f * scale),
            color = c
        )
    }
}
