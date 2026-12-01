package com.minimal.scratchpad.data

import android.content.Context
import com.minimal.scratchpad.ui.ThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Lightweight plain-text persistence for scratchpad.md and selected Base16 theme preset.
 * Synchronized across UI auto-save, lifecycle flush, and home screen widget toggles.
 */
class ScratchpadRepository(context: Context) {

    private val appContext = context.applicationContext
    private val file: File = File(appContext.filesDir, FILE_NAME)
    private val themeFile: File = File(appContext.filesDir, THEME_FILE_NAME)

    suspend fun load(): String = withContext(Dispatchers.IO) {
        loadSync()
    }

    fun loadSync(): String = synchronized(FILE_LOCK) {
        if (!file.exists()) return@synchronized ""
        runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
    }

    suspend fun save(content: String) = withContext(Dispatchers.IO) {
        saveSync(content)
    }

    fun saveSync(content: String) = synchronized(FILE_LOCK) {
        runCatching {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "$FILE_NAME.tmp")
            temp.writeText(content, Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                file.writeText(content, Charsets.UTF_8)
                temp.delete()
            }
        }
    }

    fun loadThemePreset(): ThemePreset = synchronized(THEME_LOCK) {
        if (!themeFile.exists()) return@synchronized ThemePreset.DEFAULT
        val savedId = runCatching { themeFile.readText(Charsets.UTF_8).trim() }.getOrNull()
        ThemePreset.fromId(savedId)
    }

    fun saveThemePreset(preset: ThemePreset) = synchronized(THEME_LOCK) {
        runCatching {
            themeFile.parentFile?.mkdirs()
            themeFile.writeText(preset.theme.id, Charsets.UTF_8)
        }
    }

    /**
     * Toggles a Markdown task checkbox (`- [ ] ` <-> `- [x] `) at [lineIndex] and persists immediately.
     * Returns true if the line was a task and toggled.
     */
    fun toggleTaskAtLine(lineIndex: Int): Boolean = synchronized(FILE_LOCK) {
        val current = loadSync()
        if (current.isEmpty()) return@synchronized false

        val lines = current.split("\n").toMutableList()
        if (lineIndex !in lines.indices) return@synchronized false

        val updated = toggleTaskLineText(lines[lineIndex]) ?: return@synchronized false
        lines[lineIndex] = updated
        saveSync(lines.joinToString("\n"))
        true
    }

    companion object {
        const val FILE_NAME = "scratchpad.md"
        const val THEME_FILE_NAME = "theme_preset.txt"
        private val FILE_LOCK = Any()
        private val THEME_LOCK = Any()

        private val UNCHECKED_TASK_REGEX = Regex("""^(\s*-\s+)\[ \](.*)$""")
        private val CHECKED_TASK_REGEX = Regex("""^(\s*-\s+)\[[xX]\](.*)$""")

        internal fun toggleTaskLineText(line: String): String? {
            UNCHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
                return "${match.groupValues[1]}[x]${match.groupValues[2]}"
            }
            CHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
                return "${match.groupValues[1]}[ ]${match.groupValues[2]}"
            }
            return null
        }
    }
}
