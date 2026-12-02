package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.LuazRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

val luazIconStyleNames = listOf(
    "1. Контур, шины в точку",
    "2. Сплошной силуэт",
    "3. Подъём, грунтозацепы",
    "4. Тент снят, дуги",
    "5. Тонкая линия",
    "6. Кенгурятник, лебёдка",
    "7. Двухтон, стёкла",
    "8. Жирный стикер",
    "9. С грунтом и камнями",
    "10. Детальный ЛуАЗ"
)

@Composable
fun LuazInclinometerCard(
    pitchDeg: Float,
    rollDeg: Float,
    styleId: Int,
    modifier: Modifier = Modifier
) {
    val animPitch by animateFloatAsState(
        targetValue = pitchDeg.coerceIn(-40f, 40f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "pitch"
    )
    val animRoll by animateFloatAsState(
        targetValue = rollDeg.coerceIn(-40f, 40f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "roll"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ClusterSurface.copy(alpha = 0.85f))
            .border(1.dp, ClusterBezel, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Pitch (Тангаж)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 58.dp, height = 38.dp)) {
                // Ground horizon line
                drawLine(
                    color = Color(0xFF2D3340),
                    start = Offset(2f, size.height * 0.86f),
                    end = Offset(size.width - 2f, size.height * 0.86f),
                    strokeWidth = 1.5.dp.toPx()
                )
                rotate(degrees = -animPitch, pivot = Offset(size.width / 2f, size.height * 0.62f)) {
                    drawLuazSideProfile(styleId, if (abs(animPitch) > 25f) LuazRed else LuazAmber)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ТАНГАЖ",
                    fontFamily = Exo2FontFamily,
                    fontSize = 9.sp,
                    color = TextSecondary
                )
                Text(
                    text = formatSignedDeg(pitchDeg),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (abs(pitchDeg) > 25f) LuazRed else TextPrimary
                )
            }
        }

        // Roll (Крен)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "КРЕН",
                    fontFamily = Exo2FontFamily,
                    fontSize = 9.sp,
                    color = TextSecondary
                )
                Text(
                    text = formatSignedDeg(rollDeg),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (abs(rollDeg) > 25f) LuazRed else TextPrimary
                )
            }
            Canvas(modifier = Modifier.size(width = 52.dp, height = 38.dp)) {
                drawLine(
                    color = Color(0xFF2D3340),
                    start = Offset(2f, size.height * 0.86f),
                    end = Offset(size.width - 2f, size.height * 0.86f),
                    strokeWidth = 1.5.dp.toPx()
                )
                rotate(degrees = animRoll, pivot = Offset(size.width / 2f, size.height * 0.62f)) {
                    drawLuazRearProfile(styleId, if (abs(animRoll) > 25f) LuazRed else LuazAmber)
                }
            }
        }
    }
}

@Composable
fun LuazStylePreviewIcon(
    styleId: Int,
    color: Color = LuazAmber,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(width = 54.dp, height = 34.dp)) {
            drawLuazSideProfile(styleId, color)
        }
        Canvas(modifier = Modifier.size(width = 44.dp, height = 34.dp)) {
            drawLuazRearProfile(styleId, color)
        }
    }
}

internal fun DrawScope.drawLuazSideProfile(styleId: Int, accent: Color) {
    val w = size.width
    val h = size.height
    val strokeW = when (styleId) {
        5 -> 1.2.dp.toPx()
        8 -> 2.8.dp.toPx()
        else -> 1.9.dp.toPx()
    }
    val filled = styleId == 2 || styleId == 7 || styleId == 8
    val openTop = styleId == 4

    // Ground/rocks for style 9
    if (styleId == 9) {
        drawLine(accent.copy(alpha = 0.65f), Offset(0f, h * 0.88f), Offset(w, h * 0.88f), 1.5.dp.toPx())
        drawCircle(accent.copy(alpha = 0.7f), radius = 2.dp.toPx(), center = Offset(w * 0.45f, h * 0.84f))
        drawCircle(accent.copy(alpha = 0.7f), radius = 1.5.dp.toPx(), center = Offset(w * 0.56f, h * 0.85f))
    }

    // LuAZ-969M boxy silhouette path
    val bodyPath = Path().apply {
        moveTo(w * 0.12f, h * 0.68f)
        lineTo(w * 0.12f, h * 0.46f)
        lineTo(w * 0.34f, h * 0.44f) // hood
        if (!openTop) {
            lineTo(w * 0.44f, h * 0.22f) // windshield
            lineTo(w * 0.84f, h * 0.22f) // flat tent roof
            lineTo(w * 0.88f, h * 0.68f)
        } else {
            lineTo(w * 0.43f, h * 0.24f) // windshield
            lineTo(w * 0.46f, h * 0.44f)
            lineTo(w * 0.86f, h * 0.44f) // open bed
            lineTo(w * 0.88f, h * 0.68f)
        }
        close()
    }

    if (filled) {
        drawPath(bodyPath, color = accent, style = Fill)
        if (styleId == 7 && !openTop) {
            // Window cutout for two-tone glass style
            drawRoundRect(
                color = Color(0xFF11141A),
                topLeft = Offset(w * 0.46f, h * 0.26f),
                size = Size(w * 0.34f, h * 0.16f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    } else {
        drawPath(bodyPath, color = accent, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        if (!openTop && (styleId == 1 || styleId == 10)) {
            drawLine(accent, Offset(w * 0.46f, h * 0.44f), Offset(w * 0.86f, h * 0.44f), strokeW * 0.7f)
            drawLine(accent, Offset(w * 0.64f, h * 0.22f), Offset(w * 0.64f, h * 0.44f), strokeW * 0.7f)
        }
    }

    // Roll cage bars for style 4 (open top)
    if (openTop) {
        drawLine(accent, Offset(w * 0.62f, h * 0.44f), Offset(w * 0.62f, h * 0.25f), strokeW)
        drawLine(accent, Offset(w * 0.62f, h * 0.25f), Offset(w * 0.82f, h * 0.44f), strokeW)
    }

    // Bullbar, winch & roof rack for style 6 & 10
    if (styleId == 6 || styleId == 10) {
        // Bullbar & winch
        drawLine(accent, Offset(w * 0.07f, h * 0.48f), Offset(w * 0.12f, h * 0.48f), strokeW)
        drawLine(accent, Offset(w * 0.07f, h * 0.48f), Offset(w * 0.07f, h * 0.66f), strokeW)
        // Roof rack
        if (!openTop) {
            drawRect(accent, Offset(w * 0.46f, h * 0.15f), Size(w * 0.36f, h * 0.06f), style = Stroke(strokeW * 0.7f))
        }
    }

    // Wheels
    val wheelR = if (styleId == 3) h * 0.19f else h * 0.16f
    val wheelY = h * 0.72f
    listOf(w * 0.28f, w * 0.72f).forEach { wx ->
        if (filled && styleId != 7) {
            drawCircle(accent, wheelR, Offset(wx, wheelY))
            drawCircle(Color(0xFF11141A), wheelR * 0.42f, Offset(wx, wheelY))
        } else {
            drawCircle(Color(0xFF11141A), wheelR, Offset(wx, wheelY))
            drawCircle(accent, wheelR, Offset(wx, wheelY), style = Stroke(strokeW))
            drawCircle(accent, wheelR * 0.3f, Offset(wx, wheelY))
        }
        if (styleId == 3) {
            // Aggressive mud-terrain tire lugs
            for (a in 0 until 8) {
                val deg = a * 45f
                rotate(deg, Offset(wx, wheelY)) {
                    drawLine(accent, Offset(wx, wheelY - wheelR), Offset(wx, wheelY - wheelR - 2.dp.toPx()), 1.5.dp.toPx())
                }
            }
        }
    }
}

internal fun DrawScope.drawLuazRearProfile(styleId: Int, accent: Color) {
    val w = size.width
    val h = size.height
    val strokeW = when (styleId) {
        5 -> 1.2.dp.toPx()
        8 -> 2.8.dp.toPx()
        else -> 1.9.dp.toPx()
    }
    val filled = styleId == 2 || styleId == 7 || styleId == 8
    val openTop = styleId == 4

    // Cab / tent body
    val left = w * 0.18f
    val right = w * 0.82f
    val top = if (openTop) h * 0.42f else h * 0.22f
    val bottom = h * 0.68f

    if (filled) {
        drawRoundRect(
            color = accent,
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top),
            cornerRadius = CornerRadius(4f, 4f)
        )
        if (styleId == 7 && !openTop) {
            drawRoundRect(
                color = Color(0xFF11141A),
                topLeft = Offset(w * 0.26f, h * 0.27f),
                size = Size(w * 0.48f, h * 0.16f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    } else {
        drawRoundRect(
            color = accent,
            topLeft = Offset(left, top),
            size = Size(right - left, bottom - top),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(strokeW)
        )
        if (!openTop) {
            drawRoundRect(
                color = accent,
                topLeft = Offset(w * 0.28f, h * 0.27f),
                size = Size(w * 0.44f, h * 0.16f),
                cornerRadius = CornerRadius(2f, 2f),
                style = Stroke(strokeW * 0.75f)
            )
        }
    }

    if (openTop) {
        drawArc(
            color = accent,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.22f),
            size = Size(w * 0.52f, h * 0.4f),
            style = Stroke(strokeW)
        )
    }

    // Rear wheels
    val wheelW = w * 0.14f
    val wheelH = if (styleId == 3) h * 0.34f else h * 0.28f
    drawRoundRect(accent, Offset(w * 0.12f, h * 0.56f), Size(wheelW, wheelH), CornerRadius(3f, 3f))
    drawRoundRect(accent, Offset(w * 0.74f, h * 0.56f), Size(wheelW, wheelH), CornerRadius(3f, 3f))
    // Portal axle differential
    drawLine(accent, Offset(w * 0.26f, h * 0.68f), Offset(w * 0.74f, h * 0.68f), strokeW * 0.9f)
    drawCircle(accent, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.68f))
}

internal fun formatSignedDeg(v: Float): String {
    val r = v.roundToInt()
    return if (r > 0) "+$r°" else "$r°"
}
