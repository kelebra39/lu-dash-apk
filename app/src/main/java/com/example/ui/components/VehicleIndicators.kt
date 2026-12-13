package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazGreenBright
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.delay

@Composable
fun rememberBlinkPulse(active: Boolean): Boolean {
    var pulse by remember { mutableStateOf(true) }
    LaunchedEffect(active) {
        if (!active) {
            pulse = false
            return@LaunchedEffect
        }
        while (true) {
            pulse = true
            delay(420)
            pulse = false
            delay(360)
        }
    }
    return pulse
}

@Composable
fun TurnAndHazardStrip(
    leftOn: Boolean,
    rightOn: Boolean,
    hazardOn: Boolean,
    hazardTriangleOn: Boolean = hazardOn,
    onLeftClick: () -> Unit,
    onHazardClick: () -> Unit,
    onRightClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val anyBlink = leftOn || rightOn || hazardOn || hazardTriangleOn
    val pulse = rememberBlinkPulse(anyBlink)
    val leftLit = pulse && (leftOn || hazardOn)
    val rightLit = pulse && (rightOn || hazardOn)
    val hazLit = pulse && (hazardOn || hazardTriangleOn)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TurnArrowIndicator(
            pointingLeft = true,
            lit = leftLit,
            onClick = onLeftClick,
            modifier = Modifier.testTag("turn_left_indicator")
        )
        HazardTriangleIndicator(
            lit = hazLit,
            onClick = onHazardClick,
            modifier = Modifier.testTag("hazard_indicator")
        )
        TurnArrowIndicator(
            pointingLeft = false,
            lit = rightLit,
            onClick = onRightClick,
            modifier = Modifier.testTag("turn_right_indicator")
        )
    }
}

@Composable
fun TurnArrowIndicator(
    pointingLeft: Boolean,
    lit: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (lit) LuazGreenBright else Color(0xFF28302C)
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                if (pointingLeft) {
                    moveTo(0f, h * 0.5f)
                    lineTo(w * 0.48f, h * 0.1f)
                    lineTo(w * 0.48f, h * 0.34f)
                    lineTo(w, h * 0.34f)
                    lineTo(w, h * 0.66f)
                    lineTo(w * 0.48f, h * 0.66f)
                    lineTo(w * 0.48f, h * 0.9f)
                    close()
                } else {
                    moveTo(w, h * 0.5f)
                    lineTo(w * 0.52f, h * 0.1f)
                    lineTo(w * 0.52f, h * 0.34f)
                    lineTo(0f, h * 0.34f)
                    lineTo(0f, h * 0.66f)
                    lineTo(w * 0.52f, h * 0.66f)
                    lineTo(w * 0.52f, h * 0.9f)
                    close()
                }
            }
            drawPath(path, color = color)
        }
    }
}

@Composable
fun HazardTriangleIndicator(
    lit: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (lit) LuazRed else Color(0xFF342224)
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val outer = Path().apply {
                moveTo(w * 0.5f, h * 0.08f)
                lineTo(w * 0.94f, h * 0.88f)
                lineTo(w * 0.06f, h * 0.88f)
                close()
            }
            drawPath(outer, color = color, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
            drawLine(
                color = color,
                start = Offset(w * 0.5f, h * 0.36f),
                end = Offset(w * 0.5f, h * 0.64f),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = color, radius = 1.6.dp.toPx(), center = Offset(w * 0.5f, h * 0.76f))
        }
    }
}

private fun DrawScope.drawKnobTireBlock(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    color: Color
) {
    val cols = 3
    val rows = 4
    val gapX = width * 0.11f
    val gapY = height * 0.09f
    val lugW = (width - gapX * (cols - 1)) / cols
    val lugH = (height - gapY * (rows - 1)) / rows
    val corner = CornerRadius((lugW * 0.28f).coerceAtLeast(1f), (lugH * 0.28f).coerceAtLeast(1f))
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            // Slightly inset corner lugs for authentic mud-tire shoulder shape
            val isCorner = (r == 0 || r == rows - 1) && (c == 0 || c == cols - 1)
            val x = left + c * (lugW + gapX)
            val y = top + r * (lugH + gapY)
            val wAdj = if (isCorner) lugW * 0.88f else lugW
            val hAdj = if (isCorner) lugH * 0.85f else lugH
            val xAdj = if (isCorner && c == 0) x + lugW * 0.12f else x
            val yAdj = if (isCorner && r == 0) y + lugH * 0.15f else y
            drawRoundRect(
                color = color,
                topLeft = Offset(xAdj, yAdj),
                size = Size(wAdj, hAdj),
                cornerRadius = corner
            )
        }
    }
}

internal fun DrawScope.drawRearChassisEmblem(
    color: Color,
    bgColor: Color,
    isLock: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f
    val frontY = h * 0.205f
    val rearY = h * 0.79f
    val tireW = w * 0.22f
    val tireH = h * 0.34f
    val leftTireX = w * 0.03f
    val rightTireX = w * 0.75f
    val axleLeftX = w * 0.265f
    val axleRightX = w * 0.735f

    // 4 mud-terrain knobby tires
    drawKnobTireBlock(leftTireX, h * 0.035f, tireW, tireH, color)
    drawKnobTireBlock(rightTireX, h * 0.035f, tireW, tireH, color)
    drawKnobTireBlock(leftTireX, h * 0.625f, tireW, tireH, color)
    drawKnobTireBlock(rightTireX, h * 0.625f, tireW, tireH, color)

    val outerStroke = (w * 0.095f).coerceAtLeast(2.2f)
    val innerCutStroke = (w * 0.038f).coerceAtLeast(1.0f)

    // Front hollow axle + rounded differential bell
    drawLine(color, Offset(axleLeftX, frontY), Offset(axleRightX, frontY), outerStroke)
    drawLine(bgColor, Offset(axleLeftX, frontY), Offset(axleRightX, frontY), innerCutStroke)

    val frontDiffR = w * 0.115f
    drawCircle(color = color, radius = frontDiffR, center = Offset(cx, frontY + h * 0.025f))
    drawCircle(color = bgColor, radius = frontDiffR * 0.56f, center = Offset(cx, frontY + h * 0.025f))

    // Twin-wall vertical driveshaft
    drawLine(color, Offset(cx, frontY + frontDiffR * 0.75f), Offset(cx, rearY), outerStroke)
    drawLine(bgColor, Offset(cx, frontY + frontDiffR * 0.65f), Offset(cx, rearY), innerCutStroke)

    // Rear hollow axle
    drawLine(color, Offset(axleLeftX, rearY), Offset(axleRightX, rearY), outerStroke)
    drawLine(bgColor, Offset(axleLeftX, rearY), Offset(axleRightX, rearY), innerCutStroke)

    // Large circular rear differential housing
    val rearDiffR = w * 0.185f
    val ringStroke = (w * 0.056f).coerceAtLeast(1.8f)
    drawCircle(color = bgColor, radius = rearDiffR, center = Offset(cx, rearY))
    drawCircle(
        color = color,
        radius = rearDiffR,
        center = Offset(cx, rearY),
        style = Stroke(width = ringStroke)
    )

    if (isLock) {
        // Closed padlock inside rear differential (REAR LOCK)
        val shackleW = rearDiffR * 0.56f
        val shackleH = rearDiffR * 0.54f
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - shackleW / 2f, rearY - rearDiffR * 0.50f),
            size = Size(shackleW, shackleH),
            style = Stroke(width = (w * 0.036f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        )
        val bodyW = rearDiffR * 0.86f
        val bodyH = rearDiffR * 0.64f
        drawRoundRect(
            color = color,
            topLeft = Offset(cx - bodyW / 2f, rearY - rearDiffR * 0.14f),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(rearDiffR * 0.15f, rearDiffR * 0.15f)
        )
        // Keyhole inside padlock
        drawCircle(
            color = bgColor,
            radius = rearDiffR * 0.105f,
            center = Offset(cx, rearY + rearDiffR * 0.11f)
        )
        drawLine(
            color = bgColor,
            start = Offset(cx, rearY + rearDiffR * 0.14f),
            end = Offset(cx, rearY + rearDiffR * 0.36f),
            strokeWidth = (w * 0.028f).coerceAtLeast(1.0f),
            cap = StrokeCap.Round
        )
    } else {
        // Solid filled center circle inside rear differential (REAR DRIVE)
        drawCircle(
            color = color,
            radius = rearDiffR * 0.52f,
            center = Offset(cx, rearY)
        )
    }
}

@Composable
fun RearAxleIndicator(
    engaged: Boolean,
    compact: Boolean = false,
    iconScale: Float = 1f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = LuazAmber
    val iconSize = (if (compact) 26f else 34f) * iconScale
    val padScale = iconScale.coerceIn(0.85f, 1.35f)
    Column(
        modifier = modifier
            .alpha(if (engaged) 1f else 0f)
            .clip(RoundedCornerShape((10f * padScale).dp))
            .background(LuazAmber.copy(alpha = 0.12f))
            .border(1.dp, LuazAmber.copy(alpha = 0.55f), RoundedCornerShape((10f * padScale).dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = (if (compact) 8f else 12f * padScale).dp,
                vertical = (if (compact) 6f else 8f * padScale).dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(iconSize.dp)) {
            drawRearChassisEmblem(
                color = activeColor,
                bgColor = Color(0xFF0E121A),
                isLock = false
            )
        }
        if (!compact) {
            Spacer(modifier = Modifier.height((3f * padScale).dp))
            Text(
                text = "ЗАДНИЙ МОСТ",
                fontFamily = Exo2FontFamily,
                fontSize = (9f * iconScale.coerceIn(0.95f, 1.38f)).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                color = activeColor
            )
        }
    }
}

@Composable
fun DiffLockIndicator(
    engaged: Boolean,
    compact: Boolean = false,
    iconScale: Float = 1f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = LuazAmber
    val iconSize = (if (compact) 26f else 34f) * iconScale
    val padScale = iconScale.coerceIn(0.85f, 1.35f)
    Column(
        modifier = modifier
            .alpha(if (engaged) 1f else 0f)
            .clip(RoundedCornerShape((10f * padScale).dp))
            .background(LuazAmber.copy(alpha = 0.12f))
            .border(1.dp, LuazAmber.copy(alpha = 0.55f), RoundedCornerShape((10f * padScale).dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = (if (compact) 8f else 12f * padScale).dp,
                vertical = (if (compact) 6f else 8f * padScale).dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(iconSize.dp)) {
            drawRearChassisEmblem(
                color = activeColor,
                bgColor = Color(0xFF0E121A),
                isLock = true
            )
        }
        if (!compact) {
            Spacer(modifier = Modifier.height((3f * padScale).dp))
            Text(
                text = "БЛОКИРОВКА",
                fontFamily = Exo2FontFamily,
                fontSize = (9f * iconScale.coerceIn(0.95f, 1.38f)).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                color = activeColor
            )
        }
    }
}

@Composable
fun LowRangeIndicator(
    engaged: Boolean,
    compact: Boolean = false,
    iconScale: Float = 1f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (engaged) LuazAmber else TextMuted.copy(alpha = 0.45f)
    val boxSize = (if (compact) 26f else 30f) * iconScale
    val padScale = iconScale.coerceIn(0.85f, 1.35f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape((10f * padScale).dp))
            .background(if (engaged) LuazAmber.copy(alpha = 0.12f) else ClusterSurface.copy(alpha = 0.55f))
            .border(1.dp, if (engaged) LuazAmber.copy(alpha = 0.5f) else ClusterBezel, RoundedCornerShape((10f * padScale).dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = (if (compact) 8f else 12f * padScale).dp,
                vertical = (if (compact) 6f else 8f * padScale).dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(boxSize.dp)
                .border((2f * padScale).dp, activeColor, RoundedCornerShape((6f * padScale).dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "L",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = ((if (compact) 15f else 18f) * iconScale.coerceIn(0.95f, 1.75f)).sp,
                color = activeColor
            )
        }
        if (!compact) {
            Spacer(modifier = Modifier.height((3f * padScale).dp))
            Text(
                text = "РАЗДАТКА",
                fontFamily = Exo2FontFamily,
                fontSize = (9f * iconScale.coerceIn(0.95f, 1.38f)).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                color = activeColor
            )
        }
    }
}

@Composable
fun BrakeIndicator(
    engaged: Boolean,
    compact: Boolean = false,
    iconScale: Float = 1f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (engaged) LuazRed else TextMuted.copy(alpha = 0.45f)
    val iconSize = (if (compact) 26f else 30f) * iconScale
    val padScale = iconScale.coerceIn(0.85f, 1.35f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape((10f * padScale).dp))
            .background(if (engaged) LuazRed.copy(alpha = 0.16f) else ClusterSurface.copy(alpha = 0.55f))
            .border(1.dp, if (engaged) LuazRed.copy(alpha = 0.65f) else ClusterBezel, RoundedCornerShape((10f * padScale).dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = (if (compact) 8f else 12f * padScale).dp,
                vertical = (if (compact) 6f else 8f * padScale).dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(iconSize.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.34f
            drawCircle(color = activeColor, radius = r, center = c, style = Stroke(width = (2f * padScale).dp.toPx()))
            // Outer brake shoes
            val shoeR = size.minDimension * 0.46f
            drawArc(
                color = activeColor,
                startAngle = 135f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(c.x - shoeR, c.y - shoeR),
                size = Size(shoeR * 2, shoeR * 2),
                style = Stroke(width = (2.2f * padScale).dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(c.x - shoeR, c.y - shoeR),
                size = Size(shoeR * 2, shoeR * 2),
                style = Stroke(width = (2.2f * padScale).dp.toPx(), cap = StrokeCap.Round)
            )
            // Exclamation mark
            drawLine(activeColor, Offset(c.x, c.y - r * 0.48f), Offset(c.x, c.y + r * 0.15f), (2.2f * padScale).dp.toPx(), StrokeCap.Round)
            drawCircle(activeColor, radius = (1.5f * padScale).dp.toPx(), center = Offset(c.x, c.y + r * 0.48f))
        }
        if (!compact) {
            Spacer(modifier = Modifier.height((3f * padScale).dp))
            Text(
                text = "ТОРМОЗ",
                fontFamily = Exo2FontFamily,
                fontSize = (9f * iconScale.coerceIn(0.95f, 1.38f)).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                color = activeColor
            )
        }
    }
}
