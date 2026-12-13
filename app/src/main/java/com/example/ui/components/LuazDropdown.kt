package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PerformanceProfile
import com.example.ui.theme.ClusterBezel
import com.example.ui.theme.ClusterBg
import com.example.ui.theme.ClusterSurface
import com.example.ui.theme.Exo2FontFamily
import com.example.ui.theme.LuazAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

val LocalPerformanceProfile = staticCompositionLocalOf { PerformanceProfile.FULL_60FPS }

@Composable
fun rememberPerfFloat(targetValue: Float, label: String): Float {
    val perf = LocalPerformanceProfile.current
    val anim by animateFloatAsState(
        targetValue = targetValue,
        animationSpec = if (perf == PerformanceProfile.ECO_LEGACY) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = label
    )
    return if (perf == PerformanceProfile.ECO_LEGACY) targetValue else anim
}

@Composable
fun <T> LuazDropdownField(
    label: String,
    selectedLabel: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    anchorTestTag: String? = null,
    accentColor: Color = LuazAmber
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(ClusterBg)
                .border(1.dp, ClusterBezel, RoundedCornerShape(9.dp))
                .clickable { expanded = true }
                .padding(horizontal = 11.dp, vertical = 7.dp)
                .let { base -> if (anchorTestTag != null) base.testTag(anchorTestTag) else base }
        ) {
            Text(
                text = label,
                fontFamily = Exo2FontFamily,
                fontSize = 9.5.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedLabel,
                    fontFamily = Exo2FontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(ClusterSurface)
                .heightIn(max = 320.dp)
        ) {
            options.forEach { (value, text) ->
                val isCurrent = text == selectedLabel
                DropdownMenuItem(
                    text = {
                        Text(
                            text = text,
                            fontFamily = Exo2FontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) accentColor else TextPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
fun LuazYesNoDropdown(
    label: String,
    value: Boolean,
    yesLabel: String = "Да (Вкл)",
    noLabel: String = "Нет (Выкл)",
    onValueChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    anchorTestTag: String? = null
) {
    LuazDropdownField(
        label = label,
        selectedLabel = if (value) yesLabel else noLabel,
        options = listOf(true to yesLabel, false to noLabel),
        onSelect = onValueChange,
        modifier = modifier,
        anchorTestTag = anchorTestTag
    )
}

@Composable
fun LuazSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ClusterSurface)
            .border(1.dp, ClusterBezel, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = title,
            fontFamily = Exo2FontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            color = LuazAmber
        )
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}

@Composable
fun luazOutlinedFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LuazAmber,
    unfocusedBorderColor = ClusterBezel,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = LuazAmber,
    unfocusedLabelColor = TextSecondary
)
