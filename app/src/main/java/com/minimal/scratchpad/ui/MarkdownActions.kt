package com.minimal.scratchpad.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Pure line-manipulation actions for the right-side micro-toolbar.
 * Preserves accurate cursor and selection offsets after every transformation.
 */
object MarkdownActions {

    internal data class EditResult(
        val text: String,
        val selectionStart: Int,
        val selectionEnd: Int
    )

    fun toggleTask(value: TextFieldValue): TextFieldValue {
        val result = toggleTaskRaw(value.text, value.selection.start, value.selection.end)
        return value.copy(
            text = result.text,
            selection = TextRange(result.selectionStart, result.selectionEnd)
        )
    }

    fun cycleHeading(value: TextFieldValue): TextFieldValue {
        val result = cycleHeadingRaw(value.text, value.selection.start, value.selection.end)
        return value.copy(
            text = result.text,
            selection = TextRange(result.selectionStart, result.selectionEnd)
        )
    }

    fun toggleList(value: TextFieldValue): TextFieldValue {
        val result = toggleListRaw(value.text, value.selection.start, value.selection.end)
        return value.copy(
            text = result.text,
            selection = TextRange(result.selectionStart, result.selectionEnd)
        )
    }

    fun indentLine(value: TextFieldValue): TextFieldValue {
        val result = indentLineRaw(value.text, value.selection.start, value.selection.end)
        return value.copy(
            text = result.text,
            selection = TextRange(result.selectionStart, result.selectionEnd)
        )
    }

    internal fun toggleTaskRaw(text: String, selStart: Int, selEnd: Int): EditResult {
        val (lineStart, lineEnd) = currentLineBounds(text, selStart)
        val line = text.substring(lineStart, lineEnd)
        val indentLen = leadingSpaceCount(line)
        val body = line.substring(indentLen)
        val editPos = lineStart + indentLen

        return when {
            body.startsWith("- [ ] ") -> replaceAt(text, selStart, selEnd, editPos, 6, "- [x] ")
            body.startsWith("- [x] ") || body.startsWith("- [X] ") ->
                replaceAt(text, selStart, selEnd, editPos, 6, "")
            else -> replaceAt(text, selStart, selEnd, editPos, 0, "- [ ] ")
        }
    }

    internal fun cycleHeadingRaw(text: String, selStart: Int, selEnd: Int): EditResult {
        val (lineStart, lineEnd) = currentLineBounds(text, selStart)
        val line = text.substring(lineStart, lineEnd)

        return when {
            line.startsWith("### ") -> replaceAt(text, selStart, selEnd, lineStart, 4, "")
            line.startsWith("## ") -> replaceAt(text, selStart, selEnd, lineStart, 3, "")
            line.startsWith("# ") -> replaceAt(text, selStart, selEnd, lineStart, 2, "## ")
            else -> replaceAt(text, selStart, selEnd, lineStart, 0, "# ")
        }
    }

    internal fun toggleListRaw(text: String, selStart: Int, selEnd: Int): EditResult {
        val (lineStart, lineEnd) = currentLineBounds(text, selStart)
        val line = text.substring(lineStart, lineEnd)
        val indentLen = leadingSpaceCount(line)
        val body = line.substring(indentLen)
        val editPos = lineStart + indentLen

        return if (body.startsWith("- ")) {
            replaceAt(text, selStart, selEnd, editPos, 2, "")
        } else {
            replaceAt(text, selStart, selEnd, editPos, 0, "- ")
        }
    }

    internal fun indentLineRaw(text: String, selStart: Int, selEnd: Int): EditResult {
        val (lineStart, _) = currentLineBounds(text, selStart)
        return replaceAt(text, selStart, selEnd, lineStart, 0, "  ")
    }

    private fun currentLineBounds(text: String, cursor: Int): Pair<Int, Int> {
        val safeCursor = cursor.coerceIn(0, text.length)
        val prevNewline = text.lastIndexOf('\n', (safeCursor - 1).coerceAtLeast(0))
        val lineStart = if (safeCursor == 0 || prevNewline == -1) 0 else prevNewline + 1
        val nextNewline = text.indexOf('\n', safeCursor)
        val lineEnd = if (nextNewline == -1) text.length else nextNewline
        return lineStart to lineEnd
    }

    private fun leadingSpaceCount(line: String): Int {
        var i = 0
        while (i < line.length && line[i] == ' ') i++
        return i
    }

    private fun replaceAt(
        text: String,
        selStart: Int,
        selEnd: Int,
        editPos: Int,
        oldLen: Int,
        replacement: String
    ): EditResult {
        val newText = buildString(text.length - oldLen + replacement.length) {
            append(text, 0, editPos)
            append(replacement)
            append(text, editPos + oldLen, text.length)
        }
        val newStart = adjustOffset(selStart, editPos, oldLen, replacement.length)
            .coerceIn(0, newText.length)
        val newEnd = adjustOffset(selEnd, editPos, oldLen, replacement.length)
            .coerceIn(0, newText.length)
        return EditResult(newText, newStart, newEnd)
    }

    private fun adjustOffset(pos: Int, editPos: Int, oldLen: Int, newLen: Int): Int {
        val delta = newLen - oldLen
        return if (oldLen == 0) {
            if (pos >= editPos) pos + newLen else pos
        } else {
            when {
                pos < editPos -> pos
                pos < editPos + oldLen -> editPos + newLen
                else -> pos + delta
            }
        }
    }
}
