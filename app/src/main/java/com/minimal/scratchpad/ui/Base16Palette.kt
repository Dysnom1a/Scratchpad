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
    /** Subtle surface for toolbar pills, popup card, and code highlight background. */
    val base01: Color,
    /** Muted Markdown syntax markers, completed tasks, dividers, and inactive icons. */
    val base03: Color,
    /** Primary body text and cursor color. */
    val base05: Color,
    /** Trash button 3-second hold progress arc and danger state. */
    val base08: Color,
    /** Ordered/unordered list markers and accent highlights. */
    val base09: Color,
    /** Bold emphasis foreground for clear contrast on monospace fonts. */
    val base0A: Color,
    /** Checked checkbox [x]. */
    val base0B: Color,
    /** Inline code and fenced code block foreground. */
    val base0C: Color,
    /** Headings (#..######), links, and unchecked checkbox [ ]. */
    val base0D: Color,
    /** Italic emphasis foreground. */
    val base0E: Color
) {
    val base00Int: Int get() = base00.toArgb()
    val base01Int: Int get() = base01.toArgb()
    val base03Int: Int get() = base03.toArgb()
    val base05Int: Int get() = base05.toArgb()
    val base08Int: Int get() = base08.toArgb()
    val base09Int: Int get() = base09.toArgb()
    val base0AInt: Int get() = base0A.toArgb()
    val base0BInt: Int get() = base0B.toArgb()
    val base0CInt: Int get() = base0C.toArgb()
    val base0DInt: Int get() = base0D.toArgb()
    val base0EInt: Int get() = base0E.toArgb()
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
            base09 = Color(0xFFE69875),
            base0A = Color(0xFFDBBC7F),
            base0B = Color(0xFFA7C080),
            base0C = Color(0xFF83C092),
            base0D = Color(0xFF7FBBB3),
            base0E = Color(0xFFD699B6)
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
            base09 = Color(0xFFF57D26),
            base0A = Color(0xFFDFA000),
            base0B = Color(0xFF8DA101),
            base0C = Color(0xFF35A77C),
            base0D = Color(0xFF3A94C5),
            base0E = Color(0xFFDF69BA)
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
            base09 = Color(0xFFE78A4E),
            base0A = Color(0xFFD8A657),
            base0B = Color(0xFFA9B665),
            base0C = Color(0xFF89B482),
            base0D = Color(0xFF7DAEA3),
            base0E = Color(0xFFD3869B)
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
            base09 = Color(0xFFFE640B),
            base0A = Color(0xFFDF8E1D),
            base0B = Color(0xFF40A02B),
            base0C = Color(0xFF179299),
            base0D = Color(0xFF1E66F5),
            base0E = Color(0xFF8839EF)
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
