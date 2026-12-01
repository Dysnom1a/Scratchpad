package com.minimal.scratchpad.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Base16 color tokens used across the editor, toolbar, hold-to-clear button, and home widget.
 */
data class Base16Theme(
    val id: String,
    val displayName: String,
    val isDark: Boolean,
    /** Full-screen canvas background. */
    val base00: Color,
    /** Subtle surface for toolbar pills, popup card, and inline code highlight. */
    val base01: Color,
    /** Muted Markdown syntax markers, completed tasks, and inactive icons. */
    val base03: Color,
    /** Primary body text and cursor color. */
    val base05: Color,
    /** Trash button 3-second hold progress arc and danger state. */
    val base08: Color,
    /** Checked checkbox [x]. */
    val base0B: Color,
    /** Headings (#, ##, ###) and unchecked checkbox [ ]. */
    val base0D: Color
) {
    val base00Int: Int get() = base00.toArgb()
    val base01Int: Int get() = base01.toArgb()
    val base03Int: Int get() = base03.toArgb()
    val base05Int: Int get() = base05.toArgb()
    val base08Int: Int get() = base08.toArgb()
    val base0BInt: Int get() = base0B.toArgb()
    val base0DInt: Int get() = base0D.toArgb()
}

/**
 * Built-in Base16 theme presets selectable directly from the top-left theme button.
 */
enum class ThemePreset(val theme: Base16Theme) {
    EVERFOREST_DARK(
        Base16Theme(
            id = "everforest_dark",
            displayName = "Everforest Dark",
            isDark = true,
            base00 = Color(0xFF272E33),
            base01 = Color(0xFF2E383C),
            base03 = Color(0xFF859289),
            base05 = Color(0xFFD3C6AA),
            base08 = Color(0xFFE67E80),
            base0B = Color(0xFFA7C080),
            base0D = Color(0xFF7FBBB3)
        )
    ),
    EVERFOREST_LIGHT(
        Base16Theme(
            id = "everforest_light",
            displayName = "Everforest Light",
            isDark = false,
            base00 = Color(0xFFFFFBEF),
            base01 = Color(0xFFF2EFDF),
            base03 = Color(0xFF829181),
            base05 = Color(0xFF5C6A72),
            base08 = Color(0xFFF85552),
            base0B = Color(0xFF8DA101),
            base0D = Color(0xFF3A94C5)
        )
    ),
    GRUVBOX_MATERIAL_DARK(
        Base16Theme(
            id = "gruvbox_material_dark",
            displayName = "Gruvbox Material Dark",
            isDark = true,
            base00 = Color(0xFF282828),
            base01 = Color(0xFF32302F),
            base03 = Color(0xFF928374),
            base05 = Color(0xFFD4BE98),
            base08 = Color(0xFFEA6962),
            base0B = Color(0xFFA9B665),
            base0D = Color(0xFF7DAEA3)
        )
    ),
    CATPPUCCIN_LIGHT(
        Base16Theme(
            id = "catppuccin_light",
            displayName = "Catppuccin Light",
            isDark = false,
            base00 = Color(0xFFEFF1F5),
            base01 = Color(0xFFDCE0E8),
            base03 = Color(0xFF8C8FA1),
            base05 = Color(0xFF4C4F69),
            base08 = Color(0xFFD20F39),
            base0B = Color(0xFF40A02B),
            base0D = Color(0xFF1E66F5)
        )
    );

    companion object {
        val DEFAULT: ThemePreset = EVERFOREST_DARK

        fun fromId(id: String?): ThemePreset {
            if (id.isNullOrBlank()) return DEFAULT
            return entries.firstOrNull { it.theme.id == id } ?: DEFAULT
        }
    }
}
