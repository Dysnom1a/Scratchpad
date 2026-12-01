package com.minimal.scratchpad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private const val AUTOSAVE_DEBOUNCE_MS = 300L

/**
 * Single-screen bottom-up Markdown scratchpad with top-left theme selector
 * and top-right 3-second hold-to-clear button.
 */
@Composable
fun ScratchpadScreen(
    textValue: TextFieldValue,
    themePreset: ThemePreset,
    onSelectTheme: (ThemePreset) -> Unit,
    onTextValueChange: (TextFieldValue) -> Unit,
    onDebouncedSave: suspend (String) -> Unit,
    onImmediateClear: () -> Unit
) {
    val theme = themePreset.theme
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val visualTransformation = remember(theme) { MarkdownVisualTransformation(theme) }
    val emptySpaceInteraction = remember { MutableInteractionSource() }

    // Auto-focus editor and show soft keyboard on launch
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    // Debounced auto-save (300ms) + widget refresh
    LaunchedEffect(textValue.text) {
        delay(AUTOSAVE_DEBOUNCE_MS)
        onDebouncedSave(textValue.text)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.base00)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .clickable(
                interactionSource = emptySpaceInteraction,
                indication = null
            ) {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
    ) {
        // Bottom-up editor container: wraps content height so text starts near IME and pushes upward
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 56.dp, top = 56.dp, bottom = 16.dp)
                .verticalScroll(scrollState)
        ) {
            BasicTextField(
                value = textValue,
                onValueChange = onTextValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                textStyle = TextStyle(
                    color = theme.base05,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    fontFamily = FontFamily.Monospace
                ),
                cursorBrush = SolidColor(theme.base05),
                visualTransformation = visualTransformation
            )
        }

        // Top-left Base16 theme preset button (4 presets popup)
        ThemeSelectorButton(
            currentPreset = themePreset,
            onSelectPreset = onSelectTheme,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp)
        )

        // Top-right 3-second hold-to-clear trash button
        HoldToClearButton(
            theme = theme,
            onClear = {
                onTextValueChange(TextFieldValue(""))
                onImmediateClear()
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
        )

        // Right-side 4-button micro-toolbar floating above the keyboard
        RightMicroToolbar(
            theme = theme,
            onToggleTask = {
                onTextValueChange(MarkdownActions.toggleTask(textValue))
                focusRequester.requestFocus()
            },
            onCycleHeading = {
                onTextValueChange(MarkdownActions.cycleHeading(textValue))
                focusRequester.requestFocus()
            },
            onToggleList = {
                onTextValueChange(MarkdownActions.toggleList(textValue))
                focusRequester.requestFocus()
            },
            onIndent = {
                onTextValueChange(MarkdownActions.indentLine(textValue))
                focusRequester.requestFocus()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 12.dp)
        )
    }
}
