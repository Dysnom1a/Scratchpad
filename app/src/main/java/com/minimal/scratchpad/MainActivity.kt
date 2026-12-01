package com.minimal.scratchpad

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.minimal.scratchpad.data.ScratchpadRepository
import com.minimal.scratchpad.ui.ScratchpadScreen
import com.minimal.scratchpad.ui.ThemePreset
import com.minimal.scratchpad.widget.ScratchpadWidgetProvider

/**
 * Single-screen Edge-to-Edge host activity with synchronous lifecycle flush,
 * dynamic light/dark system bar adaptation, and bidirectional sync with the home screen widget.
 */
class MainActivity : ComponentActivity() {

    private lateinit var repository: ScratchpadRepository
    private var textValue by mutableStateOf(TextFieldValue(""))
    private var themePreset by mutableStateOf(ThemePreset.DEFAULT)
    private var lastPersistedText: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = ScratchpadRepository(applicationContext)
        themePreset = repository.loadThemePreset()
        applyEdgeToEdgeForTheme(themePreset)

        val initialText = repository.loadSync()
        lastPersistedText = initialText
        textValue = TextFieldValue(
            text = initialText,
            selection = TextRange(initialText.length)
        )

        setContent {
            ScratchpadScreen(
                textValue = textValue,
                themePreset = themePreset,
                onSelectTheme = { selected ->
                    themePreset = selected
                    applyEdgeToEdgeForTheme(selected)
                    repository.saveThemePreset(selected)
                    ScratchpadWidgetProvider.requestUpdate(applicationContext)
                },
                onTextValueChange = { updated -> textValue = updated },
                onDebouncedSave = { currentText ->
                    if (currentText != lastPersistedText) {
                        repository.save(currentText)
                        lastPersistedText = currentText
                        ScratchpadWidgetProvider.requestUpdate(applicationContext)
                    }
                },
                onImmediateClear = {
                    repository.saveSync("")
                    lastPersistedText = ""
                    ScratchpadWidgetProvider.requestUpdate(applicationContext)
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        // Sync changes toggled directly from the home screen widget while app was backgrounded
        val diskText = repository.loadSync()
        if (diskText != textValue.text) {
            lastPersistedText = diskText
            val clampedCursor = textValue.selection.end.coerceIn(0, diskText.length)
            textValue = TextFieldValue(
                text = diskText,
                selection = TextRange(clampedCursor)
            )
        }
    }

    override fun onPause() {
        super.onPause()
        flushSync()
    }

    override fun onStop() {
        super.onStop()
        flushSync()
    }

    private fun applyEdgeToEdgeForTheme(preset: ThemePreset) {
        val style = if (preset.theme.isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = style,
            navigationBarStyle = style
        )
    }

    private fun flushSync() {
        val currentText = textValue.text
        if (currentText != lastPersistedText) {
            repository.saveSync(currentText)
            lastPersistedText = currentText
            ScratchpadWidgetProvider.requestUpdate(applicationContext)
        }
    }
}
