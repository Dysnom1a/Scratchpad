package com.minimal.scratchpad.ui

import androidx.compose.ui.graphics.Color

/**
 * Hardcoded Base16 Tomorrow Night palette (AMOLED-friendly).
 */
object Base16Palette {
    /** Full-screen AMOLED canvas background (#000000). */
    val base00 = Color(0xFF000000)

    /** Subtle background for right-side micro-toolbar pills & inline code highlight (#282A2E). */
    val base01 = Color(0xFF282A2E)

    /** Muted Markdown syntax markers, completed task text, and inactive icons (#969896). */
    val base03 = Color(0xFF969896)

    /** Primary body text & cursor color (#C5C8C6). */
    val base05 = Color(0xFFC5C8C6)

    /** Trash button 3-second hold progress arc & active danger state (#CC6666). */
    val base08 = Color(0xFFCC6666)

    /** Checked checkbox [x] (#B5BD68). */
    val base0B = Color(0xFFB5BD68)

    /** Headings (#, ##, ###) and unchecked checkbox [ ] (#81A2BE). */
    val base0D = Color(0xFF81A2BE)

    // Raw ARGB ints for native RemoteViews (no Compose dependency in widget rendering)
    const val BASE00_INT: Int = 0xFF000000.toInt()
    const val BASE01_INT: Int = 0xFF282A2E.toInt()
    const val BASE03_INT: Int = 0xFF969896.toInt()
    const val BASE05_INT: Int = 0xFFC5C8C6.toInt()
    const val BASE08_INT: Int = 0xFFCC6666.toInt()
    const val BASE0B_INT: Int = 0xFFB5BD68.toInt()
    const val BASE0D_INT: Int = 0xFF81A2BE.toInt()
}
