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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
    onLeftClick: () -> Unit,
    onHazardClick: () -> Unit,
    onRightClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val anyBlink = leftOn || rightOn || hazardOn
    val pulse = rememberBlinkPulse(anyBlink)
    val leftLit = pulse && (leftOn || hazardOn)
    val rightLit = pulse && (rightOn || hazardOn)
    val hazLit = pulse && hazardOn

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

@Composable
fun RearAxleIndicator(
    engaged: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (engaged) LuazAmber else TextMuted.copy(alpha = 0.45f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (engaged) LuazAmber.copy(alpha = 0.12f) else ClusterSurface.copy(alpha = 0.55f))
            .border(1.dp, if (engaged) LuazAmber.copy(alpha = 0.5f) else ClusterBezel, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 6.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(if (compact) 26.dp else 34.dp)) {
            val w = size.width
            val h = size.height
            val frontColor = TextMuted.copy(alpha = 0.6f)
            val rearColor = activeColor
            // Front axle & wheels
            drawLine(frontColor, Offset(w * 0.2f, h * 0.22f), Offset(w * 0.8f, h * 0.22f), 2.dp.toPx())
            drawRoundRect(frontColor, Offset(w * 0.08f, h * 0.1f), Size(w * 0.14f, h * 0.24f), CornerRadius(3f, 3f))
            drawRoundRect(frontColor, Offset(w * 0.78f, h * 0.1f), Size(w * 0.14f, h * 0.24f), CornerRadius(3f, 3f))
            // Center shaft
            drawLine(rearColor, Offset(w * 0.5f, h * 0.22f), Offset(w * 0.5f, h * 0.78f), 2.4.dp.toPx())
            // Rear axle & wheels
            drawLine(rearColor, Offset(w * 0.2f, h * 0.78f), Offset(w * 0.8f, h * 0.78f), 2.4.dp.toPx())
            drawRoundRect(rearColor, Offset(w * 0.08f, h * 0.66f), Size(w * 0.14f, h * 0.24f), CornerRadius(3f, 3f))
            drawRoundRect(rearColor, Offset(w * 0.78f, h * 0.66f), Size(w * 0.14f, h * 0.24f), CornerRadius(3f, 3f))
            // Rear diff pumpkin
            drawCircle(rearColor, radius = w * 0.1f, center = Offset(w * 0.5f, h * 0.78f))
        }
        if (!compact) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "ЗАДНИЙ МОСТ",
                fontFamily = Exo2FontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = activeColor
            )
        }
    }
}

@Composable
fun DiffLockIndicator(
    engaged: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (engaged) LuazAmber else TextMuted.copy(alpha = 0.45f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (engaged) LuazAmber.copy(alpha = 0.12f) else ClusterSurface.copy(alpha = 0.55f))
            .border(1.dp, if (engaged) LuazAmber.copy(alpha = 0.5f) else ClusterBezel, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 6.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(if (compact) 26.dp else 34.dp)) {
            val w = size.width
            val h = size.height
            drawLine(activeColor, Offset(w * 0.18f, h * 0.5f), Offset(w * 0.82f, h * 0.5f), 2.2.dp.toPx())
            drawRoundRect(activeColor, Offset(w * 0.06f, h * 0.28f), Size(w * 0.14f, h * 0.44f), CornerRadius(3f, 3f))
            drawRoundRect(activeColor, Offset(w * 0.8f, h * 0.28f), Size(w * 0.14f, h * 0.44f), CornerRadius(3f, 3f))
            drawCircle(
                color = activeColor,
                radius = w * 0.16f,
                center = Offset(w * 0.5f, h * 0.5f),
                style = Stroke(width = 2.dp.toPx())
            )
            // Lock X inside differential
            drawLine(activeColor, Offset(w * 0.41f, h * 0.41f), Offset(w * 0.59f, h * 0.59f), 2.dp.toPx())
            drawLine(activeColor, Offset(w * 0.59f, h * 0.41f), Offset(w * 0.41f, h * 0.59f), 2.dp.toPx())
        }
        if (!compact) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "БЛОКИРОВКА",
                fontFamily = Exo2FontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = activeColor
            )
        }
    }
}

@Composable
fun LowRangeIndicator(
    engaged: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (engaged) LuazAmber else TextMuted.copy(alpha = 0.45f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (engaged) LuazAmber.copy(alpha = 0.12f) else ClusterSurface.copy(alpha = 0.55f))
            .border(1.dp, if (engaged) LuazAmber.copy(alpha = 0.5f) else ClusterBezel, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 6.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 26.dp else 30.dp)
                .border(2.dp, activeColor, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "L",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 15.sp else 18.sp,
                color = activeColor
            )
        }
        if (!compact) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "РАЗДАТКА",
                fontFamily = Exo2FontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = activeColor
            )
        }
    }
}

@Composable
fun BrakeIndicator(
    engaged: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (engaged) LuazRed else TextMuted.copy(alpha = 0.45f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (engaged) LuazRed.copy(alpha = 0.16f) else ClusterSurface.copy(alpha = 0.55f))
            .border(1.dp, if (engaged) LuazRed.copy(alpha = 0.65f) else ClusterBezel, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 6.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(if (compact) 26.dp else 30.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.34f
            drawCircle(color = activeColor, radius = r, center = c, style = Stroke(width = 2.dp.toPx()))
            // Outer brake shoes
            val shoeR = size.minDimension * 0.46f
            drawArc(
                color = activeColor,
                startAngle = 135f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(c.x - shoeR, c.y - shoeR),
                size = Size(shoeR * 2, shoeR * 2),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(c.x - shoeR, c.y - shoeR),
                size = Size(shoeR * 2, shoeR * 2),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
            // Exclamation mark
            drawLine(activeColor, Offset(c.x, c.y - r * 0.48f), Offset(c.x, c.y + r * 0.15f), 2.2.dp.toPx(), StrokeCap.Round)
            drawCircle(activeColor, radius = 1.5.dp.toPx(), center = Offset(c.x, c.y + r * 0.48f))
        }
        if (!compact) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "ТОРМОЗ",
                fontFamily = Exo2FontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = activeColor
            )
        }
    }
}
