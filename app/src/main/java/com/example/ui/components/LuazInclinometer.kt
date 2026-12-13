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
import androidx.compose.ui.text.TextStyle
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
    scale: Float = 1f,
    large: Boolean = false,
    modifier: Modifier = Modifier
) {
    val animPitch = rememberPerfFloat(pitchDeg.coerceIn(-40f, 40f), "pitch")
    val animRoll = rememberPerfFloat(rollDeg.coerceIn(-40f, 40f), "roll")
    val k = if (large) scale else 1f
    val pitchW = if (large) (104f * k) else 58f
    val rollW = if (large) (92f * k) else 52f
    val carH = if (large) (68f * k) else 38f
    val lblSp = if (large) scaledDpSp(12f * k) else 9.sp
    val valSp = if (large) scaledDpSp(25f * k) else 14.sp

    Row(
        modifier = modifier
            .clip(RoundedCornerShape((if (large) 14f * k else 12f).dp))
            .background(ClusterSurface.copy(alpha = 0.85f))
            .border(1.dp, ClusterBezel, RoundedCornerShape((if (large) 14f * k else 12f).dp))
            .padding(
                horizontal = (if (large) 18f * k else 12f).dp,
                vertical = (if (large) 6f * k else 6f).dp
            ),
        horizontalArrangement = Arrangement.spacedBy((if (large) 22f * k else 18f).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Pitch (Тангаж)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((if (large) 10f * k else 8f).dp)
        ) {
            Canvas(modifier = Modifier.size(width = pitchW.dp, height = carH.dp)) {
                // Ground horizon line
                drawLine(
                    color = Color(0xFF2D3340),
                    start = Offset(2f, size.height * 0.86f),
                    end = Offset(size.width - 2f, size.height * 0.86f),
                    strokeWidth = (if (large) 2f * k else 1.5f).dp.toPx()
                )
                rotate(degrees = -animPitch, pivot = Offset(size.width / 2f, size.height * 0.62f)) {
                    drawLuazSideProfile(styleId, if (abs(animPitch) > 25f) LuazRed else LuazAmber)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ТАНГАЖ",
                    fontFamily = Exo2FontFamily,
                    fontWeight = if (large) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = lblSp,
                    color = TextSecondary
                )
                Text(
                    text = formatSignedDeg(pitchDeg),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = valSp,
                    color = if (abs(pitchDeg) > 25f) LuazRed else TextPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        // Roll (Крен)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((if (large) 10f * k else 8f).dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "КРЕН",
                    fontFamily = Exo2FontFamily,
                    fontWeight = if (large) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = lblSp,
                    color = TextSecondary
                )
                Text(
                    text = formatSignedDeg(rollDeg),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = valSp,
                    color = if (abs(rollDeg) > 25f) LuazRed else TextPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            Canvas(modifier = Modifier.size(width = rollW.dp, height = carH.dp)) {
                drawLine(
                    color = Color(0xFF2D3340),
                    start = Offset(2f, size.height * 0.86f),
                    end = Offset(size.width - 2f, size.height * 0.86f),
                    strokeWidth = (if (large) 2f * k else 1.5f).dp.toPx()
                )
                rotate(degrees = animRoll, pivot = Offset(size.width / 2f, size.height * 0.62f)) {
                    drawLuazFrontProfile(styleId, if (abs(animRoll) > 25f) LuazRed else LuazAmber)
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
            drawLuazFrontProfile(styleId, color)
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

internal fun DrawScope.drawLuazFrontProfile(styleId: Int, accent: Color) {
    val w = size.width
    val h = size.height
    val strokeW = when (styleId) {
        5 -> 1.2.dp.toPx()
        8 -> 2.8.dp.toPx()
        else -> 1.9.dp.toPx()
    }
    val filled = styleId == 2 || styleId == 7 || styleId == 8
    val openTop = styleId == 4
    val cutoutBg = Color(0xFF11141A)

    // Ground/rocks for style 9
    if (styleId == 9) {
        drawLine(accent.copy(alpha = 0.65f), Offset(0f, h * 0.88f), Offset(w, h * 0.88f), 1.5.dp.toPx())
        drawCircle(accent.copy(alpha = 0.7f), radius = 2.dp.toPx(), center = Offset(w * 0.42f, h * 0.84f))
        drawCircle(accent.copy(alpha = 0.7f), radius = 1.5.dp.toPx(), center = Offset(w * 0.58f, h * 0.85f))
    }

    // Upper windshield / cab frame
    if (!openTop) {
        if (filled) {
            drawRoundRect(
                color = accent,
                topLeft = Offset(w * 0.23f, h * 0.22f),
                size = Size(w * 0.54f, h * 0.25f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            if (styleId == 7) {
                drawRoundRect(
                    color = cutoutBg,
                    topLeft = Offset(w * 0.28f, h * 0.26f),
                    size = Size(w * 0.44f, h * 0.16f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        } else {
            drawRoundRect(
                color = accent,
                topLeft = Offset(w * 0.23f, h * 0.22f),
                size = Size(w * 0.54f, h * 0.25f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(strokeW)
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.8f),
                topLeft = Offset(w * 0.28f, h * 0.26f),
                size = Size(w * 0.44f, h * 0.16f),
                cornerRadius = CornerRadius(2f, 2f),
                style = Stroke(strokeW * 0.7f)
            )
            if (styleId == 1 || styleId == 10) {
                drawLine(accent, Offset(w * 0.50f, h * 0.26f), Offset(w * 0.50f, h * 0.42f), strokeW * 0.65f)
            }
        }
    } else {
        // Open-top rollbar hoop
        drawArc(
            color = accent,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.25f, h * 0.22f),
            size = Size(w * 0.50f, h * 0.40f),
            style = Stroke(strokeW)
        )
        drawLine(accent, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.44f), strokeW * 0.7f)
    }

    // Roof rack for styles 6 & 10
    if (!openTop && (styleId == 6 || styleId == 10)) {
        drawRect(accent, Offset(w * 0.27f, h * 0.15f), Size(w * 0.46f, h * 0.06f), style = Stroke(strokeW * 0.7f))
    }

    // Lower front hood & fenders
    if (filled) {
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.17f, h * 0.45f),
            size = Size(w * 0.66f, h * 0.24f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Contrasting round headlights & radiator grille cutouts
        val featColor = if (styleId == 7) cutoutBg else cutoutBg.copy(alpha = 0.85f)
        drawCircle(featColor, radius = w * 0.055f, center = Offset(w * 0.27f, h * 0.56f))
        drawCircle(featColor, radius = w * 0.055f, center = Offset(w * 0.73f, h * 0.56f))
        drawRoundRect(featColor, Offset(w * 0.39f, h * 0.52f), Size(w * 0.22f, h * 0.09f), CornerRadius(2f, 2f))
    } else {
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.17f, h * 0.45f),
            size = Size(w * 0.66f, h * 0.24f),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(strokeW)
        )
        // Round headlights & front radiator grille
        drawCircle(accent, radius = w * 0.055f, center = Offset(w * 0.27f, h * 0.56f), style = Stroke(strokeW * 0.85f))
        drawCircle(accent, radius = w * 0.055f, center = Offset(w * 0.73f, h * 0.56f), style = Stroke(strokeW * 0.85f))
        drawRoundRect(
            color = accent.copy(alpha = 0.8f),
            topLeft = Offset(w * 0.39f, h * 0.52f),
            size = Size(w * 0.22f, h * 0.09f),
            cornerRadius = CornerRadius(2f, 2f),
            style = Stroke(strokeW * 0.65f)
        )
        if (styleId == 10) {
            drawLine(accent.copy(alpha = 0.7f), Offset(w * 0.46f, h * 0.52f), Offset(w * 0.46f, h * 0.61f), strokeW * 0.5f)
            drawLine(accent.copy(alpha = 0.7f), Offset(w * 0.54f, h * 0.52f), Offset(w * 0.54f, h * 0.61f), strokeW * 0.5f)
        }
    }

    // Bullbar & winch for styles 6 & 10
    if (styleId == 6 || styleId == 10) {
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.33f, h * 0.58f),
            size = Size(w * 0.34f, h * 0.14f),
            cornerRadius = CornerRadius(3f, 3f),
            style = Stroke(strokeW * 0.8f)
        )
    }

    // Front off-road tires
    val wheelW = w * 0.14f
    val wheelH = if (styleId == 3) h * 0.32f else h * 0.26f
    val wheelY = h * 0.58f
    drawRoundRect(accent, Offset(w * 0.12f, wheelY), Size(wheelW, wheelH), CornerRadius(3f, 3f))
    drawRoundRect(accent, Offset(w * 0.74f, wheelY), Size(wheelW, wheelH), CornerRadius(3f, 3f))
    if (styleId == 3) {
        // Mud-terrain outer tread lugs
        for (idx in 0..2) {
            val ly = wheelY + wheelH * (0.22f + idx * 0.28f)
            drawLine(accent, Offset(w * 0.08f, ly), Offset(w * 0.12f, ly), strokeW * 0.8f)
            drawLine(accent, Offset(w * 0.88f, ly), Offset(w * 0.92f, ly), strokeW * 0.8f)
        }
    }

    // Portal axle differential housing
    drawLine(accent, Offset(w * 0.26f, h * 0.70f), Offset(w * 0.74f, h * 0.70f), strokeW * 0.85f)
    drawCircle(accent, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.70f))
}

internal fun formatSignedDeg(v: Float): String {
    val r = v.roundToInt()
    return if (r > 0) "+$r°" else "$r°"
}
