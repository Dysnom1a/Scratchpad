package com.minimal.scratchpad.ui

import com.minimal.scratchpad.data.ScratchpadRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownActionsTest {

    @Test
    fun toggleTask_insertsTogglesAndRemovesPrefix() {
        val step1 = MarkdownActions.toggleTaskRaw("Buy milk", 8, 8)
        assertEquals("- [ ] Buy milk", step1.text)
        assertEquals(14, step1.selectionStart)
        assertEquals(14, step1.selectionEnd)

        val step2 = MarkdownActions.toggleTaskRaw(step1.text, step1.selectionStart, step1.selectionEnd)
        assertEquals("- [x] Buy milk", step2.text)
        assertEquals(14, step2.selectionStart)

        val step3 = MarkdownActions.toggleTaskRaw(step2.text, step2.selectionStart, step2.selectionEnd)
        assertEquals("Buy milk", step3.text)
        assertEquals(8, step3.selectionStart)
    }

    @Test
    fun toggleTask_emptyLineMovesCursorAfterPrefix() {
        val result = MarkdownActions.toggleTaskRaw("", 0, 0)
        assertEquals("- [ ] ", result.text)
        assertEquals(6, result.selectionStart)
        assertEquals(6, result.selectionEnd)
    }

    @Test
    fun cycleHeading_cyclesEmptyToH1ToH2ToEmpty() {
        val h1 = MarkdownActions.cycleHeadingRaw("Title", 5, 5)
        assertEquals("# Title", h1.text)
        assertEquals(7, h1.selectionStart)

        val h2 = MarkdownActions.cycleHeadingRaw(h1.text, h1.selectionStart, h1.selectionEnd)
        assertEquals("## Title", h2.text)
        assertEquals(8, h2.selectionStart)

        val plain = MarkdownActions.cycleHeadingRaw(h2.text, h2.selectionStart, h2.selectionEnd)
        assertEquals("Title", plain.text)
        assertEquals(5, plain.selectionStart)
    }

    @Test
    fun toggleList_togglesBulletPreservingIndent() {
        val added = MarkdownActions.toggleListRaw("  Item", 6, 6)
        assertEquals("  - Item", added.text)
        assertEquals(8, added.selectionStart)

        val removed = MarkdownActions.toggleListRaw(added.text, added.selectionStart, added.selectionEnd)
        assertEquals("  Item", removed.text)
        assertEquals(6, removed.selectionStart)
    }

    @Test
    fun indentLine_insertsTwoSpacesAtCurrentLineStart() {
        val multiline = "Line 1\nLine 2"
        val indented = MarkdownActions.indentLineRaw(multiline, 10, 10)
        assertEquals("Line 1\n  Line 2", indented.text)
        assertEquals(12, indented.selectionStart)
    }

    @Test
    fun repositoryToggleTaskLineText_switchesState() {
        assertEquals("- [x] Ship app", ScratchpadRepository.toggleTaskLineText("- [ ] Ship app"))
        assertEquals("- [ ] Ship app", ScratchpadRepository.toggleTaskLineText("- [x] Ship app"))
        assertEquals("  - [ ] Nested", ScratchpadRepository.toggleTaskLineText("  - [X] Nested"))
        assertNull(ScratchpadRepository.toggleTaskLineText("Regular line"))
    }

    @Test
    fun themePresets_resolveAllFourPresetsAndFallback() {
        assertEquals(4, ThemePreset.entries.size)
        assertEquals(ThemePreset.EVERFOREST_DARK, ThemePreset.fromId("everforest_dark"))
        assertEquals(ThemePreset.EVERFOREST_LIGHT, ThemePreset.fromId("everforest_light"))
        assertEquals(ThemePreset.GRUVBOX_MATERIAL_DARK, ThemePreset.fromId("gruvbox_material_dark"))
        assertEquals(ThemePreset.CATPPUCCIN_LIGHT, ThemePreset.fromId("catppuccin_light"))
        assertEquals(ThemePreset.DEFAULT, ThemePreset.fromId("unknown"))
        assertTrue(ThemePreset.EVERFOREST_DARK.theme.isDark)
        assertFalse(ThemePreset.EVERFOREST_LIGHT.theme.isDark)
        assertTrue(ThemePreset.GRUVBOX_MATERIAL_DARK.theme.isDark)
        assertFalse(ThemePreset.CATPPUCCIN_LIGHT.theme.isDark)
    }
}
