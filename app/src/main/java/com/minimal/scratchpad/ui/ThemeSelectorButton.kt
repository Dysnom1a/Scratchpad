package com.minimal.scratchpad.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

/**
 * Top-left minimalist theme button drawn with Compose Canvas.
 * Opens a zero-Material Popup menu with the 4 Base16 theme presets.
 */
@Composable
fun ThemeSelectorButton(
    currentPreset: ThemePreset,
    onSelectPreset: (ThemePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = currentPreset.theme
    var expanded by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val popupOffsetY = with(density) { 48.dp.roundToPx() }

    Box(modifier = modifier) {
        // Trigger button (44dp touch target, mirrors top-right HoldToClearButton)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .semantics {
                    contentDescription = "Switch color theme"
                    role = Role.Button
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    expanded = !expanded
                }
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val strokeWidth = 2.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Outer ring
                drawCircle(
                    color = if (expanded) theme.base0D else theme.base03,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeWidth)
                )
                // Half-filled contrast disc representing light/dark theme switching
                val arcDiameter = (radius - strokeWidth * 0.7f) * 2f
                val topLeft = Offset(center.x - arcDiameter / 2f, center.y - arcDiameter / 2f)
                drawArc(
                    color = if (expanded) theme.base0D else theme.base03,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = Size(arcDiameter, arcDiameter)
                )
            }
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, popupOffsetY),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                val cardShape = RoundedCornerShape(10.dp)
                Column(
                    modifier = Modifier
                        .widthIn(min = 210.dp)
                        .clip(cardShape)
                        .background(theme.base01, cardShape)
                        .border(1.dp, theme.base03.copy(alpha = 0.28f), cardShape)
                        .padding(vertical = 6.dp)
                ) {
                    ThemePreset.entries.forEach { preset ->
                        val isSelected = preset == currentPreset
                        val presetTheme = preset.theme
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .clickable {
                                    onSelectPreset(preset)
                                    expanded = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            // 3-tone miniature swatch (bg + heading accent + checkbox green)
                            Canvas(modifier = Modifier.size(width = 24.dp, height = 14.dp)) {
                                val r = 4.5.dp.toPx()
                                val cy = size.height / 2f
                                drawCircle(
                                    color = presetTheme.base00,
                                    radius = r,
                                    center = Offset(r + 1f, cy)
                                )
                                drawCircle(
                                    color = presetTheme.base03.copy(alpha = 0.5f),
                                    radius = r,
                                    center = Offset(r + 1f, cy),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                drawCircle(
                                    color = presetTheme.base0D,
                                    radius = r * 0.78f,
                                    center = Offset(size.width * 0.56f, cy)
                                )
                                drawCircle(
                                    color = presetTheme.base0B,
                                    radius = r * 0.78f,
                                    center = Offset(size.width - r, cy)
                                )
                            }

                            BasicText(
                                text = presetTheme.displayName,
                                modifier = Modifier.weight(1f),
                                style = TextStyle(
                                    color = if (isSelected) theme.base0D else theme.base05,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = FontFamily.Monospace
                                )
                            )

                            if (isSelected) {
                                BasicText(
                                    text = "●",
                                    style = TextStyle(
                                        color = theme.base0B,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
