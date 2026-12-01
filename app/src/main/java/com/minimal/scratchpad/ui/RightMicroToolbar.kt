package com.minimal.scratchpad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Right-side 4-button vertical micro-toolbar anchored above the IME.
 * Zero Material dependencies; adapts dynamically to the active [Base16Theme].
 */
@Composable
fun RightMicroToolbar(
    theme: Base16Theme,
    onToggleTask: () -> Unit,
    onCycleHeading: () -> Unit,
    onToggleList: () -> Unit,
    onIndent: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.width(40.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ToolbarPill(
            theme = theme,
            glyph = "[ ]",
            description = "Toggle task checkbox",
            onClick = onToggleTask
        )
        ToolbarPill(
            theme = theme,
            glyph = "#",
            description = "Cycle heading level",
            onClick = onCycleHeading
        )
        ToolbarPill(
            theme = theme,
            glyph = "-",
            description = "Toggle unordered list",
            onClick = onToggleList
        )
        ToolbarPill(
            theme = theme,
            glyph = "→",
            description = "Indent line",
            onClick = onIndent
        )
    }
}

@Composable
private fun ToolbarPill(
    theme: Base16Theme,
    glyph: String,
    description: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(theme.base01, shape)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        BasicText(
            text = glyph,
            style = TextStyle(
                color = theme.base05,
                fontSize = if (glyph.length > 1) 12.sp else 16.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace
            )
        )
    }
}
