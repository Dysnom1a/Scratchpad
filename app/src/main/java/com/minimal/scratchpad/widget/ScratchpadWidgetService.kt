package com.minimal.scratchpad.widget

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.minimal.scratchpad.R
import com.minimal.scratchpad.data.ScratchpadRepository
import com.minimal.scratchpad.ui.Base16Theme
import com.minimal.scratchpad.ui.ThemePreset

/**
 * RemoteViewsService providing scrollable Markdown-styled lines
 * colored with the currently selected Base16 theme preset.
 */
class ScratchpadWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return ScratchpadRemoteViewsFactory(applicationContext)
    }
}

private data class WidgetLineItem(
    val originalLineIndex: Int,
    val rawText: String,
    val isTask: Boolean,
    val inCodeBlock: Boolean
)

private class ScratchpadRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private val repository = ScratchpadRepository(context)
    private var items: List<WidgetLineItem> = emptyList()
    private var activeTheme: Base16Theme = ThemePreset.DEFAULT.theme

    override fun onCreate() {
        reloadItems()
    }

    override fun onDataSetChanged() {
        reloadItems()
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_line_item)
        val item = items.getOrNull(position) ?: return views

        views.setTextViewText(R.id.widget_line_text, formatLine(item, activeTheme))

        val fillInIntent = Intent().apply {
            putExtra(ScratchpadWidgetProvider.EXTRA_IS_TASK, item.isTask)
            putExtra(ScratchpadWidgetProvider.EXTRA_LINE_INDEX, item.originalLineIndex)
        }
        views.setOnClickFillInIntent(R.id.widget_line_text, fillInIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long =
        items.getOrNull(position)?.originalLineIndex?.toLong() ?: position.toLong()

    override fun hasStableIds(): Boolean = true

    private fun reloadItems() {
        activeTheme = repository.loadThemePreset().theme
        val raw = repository.loadSync()
        if (raw.isBlank()) {
            items = emptyList()
            return
        }
        var insideCodeBlock = false
        val parsed = mutableListOf<WidgetLineItem>()
        raw.split("\n").forEachIndexed { index, line ->
            if (CODE_FENCE_REGEX.matches(line)) {
                insideCodeBlock = !insideCodeBlock
                return@forEachIndexed
            }
            if (line.isBlank()) return@forEachIndexed
            val isTask = !insideCodeBlock &&
                (UNCHECKED_TASK_REGEX.matches(line) || CHECKED_TASK_REGEX.matches(line))
            parsed.add(
                WidgetLineItem(
                    originalLineIndex = index,
                    rawText = line,
                    isTask = isTask,
                    inCodeBlock = insideCodeBlock
                )
            )
        }
        items = parsed
    }

    private fun formatLine(item: WidgetLineItem, theme: Base16Theme): CharSequence {
        val line = item.rawText

        if (item.inCodeBlock) {
            return SpannableString(line).apply {
                setSpan(ForegroundColorSpan(theme.base0CInt), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(BackgroundColorSpan(theme.base01Int), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        // Heading: # .. ######
        HEADING_REGEX.matchEntire(line)?.let { match ->
            val styledBody = formatInline(match.groupValues[2], theme, theme.base0DInt)
            styledBody.setSpan(StyleSpan(Typeface.BOLD), 0, styledBody.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            return styledBody
        }

        // Horizontal rule
        if (HORIZONTAL_RULE_REGEX.matches(line)) {
            return SpannableString("──────────").apply {
                setSpan(ForegroundColorSpan(theme.base03Int), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        // Blockquote
        BLOCKQUOTE_REGEX.matchEntire(line)?.let { match ->
            val body = match.groupValues[3]
            val result = SpannableStringBuilder("│ ")
            result.setSpan(ForegroundColorSpan(theme.base03Int), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            val styledBody = formatInline(body, theme, theme.base03Int)
            styledBody.setSpan(StyleSpan(Typeface.ITALIC), 0, styledBody.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            result.append(styledBody)
            return result
        }

        // Unchecked task: - [ ] ... -> ☐ ...
        UNCHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
            val indent = match.groupValues[1]
            val body = match.groupValues[2].trimStart()
            val result = SpannableStringBuilder("${indent}☐ ")
            result.setSpan(
                ForegroundColorSpan(theme.base0DInt),
                indent.length,
                indent.length + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            result.append(formatInline(body, theme, theme.base05Int))
            return result
        }

        // Checked task: - [x] ... -> ☑ ... (strikethrough + base03)
        CHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
            val indent = match.groupValues[1]
            val body = match.groupValues[2].trimStart()
            val display = "${indent}☑ $body"
            val boxStart = indent.length
            return SpannableString(display).apply {
                setSpan(
                    ForegroundColorSpan(theme.base0BInt),
                    boxStart,
                    boxStart + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                if (boxStart + 2 < length) {
                    setSpan(
                        ForegroundColorSpan(theme.base03Int),
                        boxStart + 2,
                        length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    setSpan(
                        StrikethroughSpan(),
                        boxStart + 2,
                        length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }

        // Unordered list: - / * / +
        BULLET_REGEX.matchEntire(line)?.let { match ->
            val indent = match.groupValues[1]
            val body = match.groupValues[2]
            val result = SpannableStringBuilder("${indent}• ")
            result.setSpan(
                ForegroundColorSpan(theme.base09Int),
                indent.length,
                indent.length + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            result.append(formatInline(body, theme, theme.base05Int))
            return result
        }

        // Ordered list: 1. item
        ORDERED_LIST_REGEX.matchEntire(line)?.let { match ->
            val indent = match.groupValues[1]
            val number = match.groupValues[2]
            val body = match.groupValues[3]
            val result = SpannableStringBuilder("${indent}${number} ")
            result.setSpan(
                ForegroundColorSpan(theme.base09Int),
                indent.length,
                indent.length + number.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            result.append(formatInline(body, theme, theme.base05Int))
            return result
        }

        // Plain body line with inline Markdown rendering
        return formatInline(line, theme, theme.base05Int)
    }

    private fun formatInline(
        text: String,
        theme: Base16Theme,
        defaultColor: Int
    ): SpannableStringBuilder {
        val builder = SpannableStringBuilder()
        var cursor = 0

        INLINE_TOKEN_REGEX.findAll(text).forEach { match ->
            if (match.range.first > cursor) {
                val plain = text.substring(cursor, match.range.first)
                val start = builder.length
                builder.append(plain)
                builder.setSpan(
                    ForegroundColorSpan(defaultColor),
                    start,
                    builder.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }

            val start = builder.length
            when {
                // `code`
                match.groups[1] != null -> {
                    builder.append(match.groups[1]!!.value)
                    builder.setSpan(ForegroundColorSpan(theme.base0CInt), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(BackgroundColorSpan(theme.base01Int), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                // [label](url)
                match.groups[2] != null -> {
                    builder.append(match.groups[2]!!.value)
                    builder.setSpan(ForegroundColorSpan(theme.base0DInt), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(UnderlineSpan(), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                // ***bold-italic*** or ___bold-italic___
                match.groups[4] != null || match.groups[5] != null -> {
                    builder.append(match.groups[4]?.value ?: match.groups[5]!!.value)
                    builder.setSpan(ForegroundColorSpan(theme.base0AInt), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(StyleSpan(Typeface.BOLD_ITALIC), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                // **bold** or __bold__
                match.groups[6] != null || match.groups[7] != null -> {
                    builder.append(match.groups[6]?.value ?: match.groups[7]!!.value)
                    builder.setSpan(ForegroundColorSpan(theme.base0AInt), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                // ~~strike~~
                match.groups[8] != null -> {
                    builder.append(match.groups[8]!!.value)
                    builder.setSpan(ForegroundColorSpan(theme.base03Int), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(StrikethroughSpan(), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                // *italic* or _italic_
                match.groups[9] != null || match.groups[10] != null -> {
                    builder.append(match.groups[9]?.value ?: match.groups[10]!!.value)
                    builder.setSpan(ForegroundColorSpan(theme.base0EInt), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    builder.setSpan(StyleSpan(Typeface.ITALIC), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            cursor = match.range.last + 1
        }

        if (cursor < text.length) {
            val tail = text.substring(cursor)
            val start = builder.length
            builder.append(tail)
            builder.setSpan(
                ForegroundColorSpan(defaultColor),
                start,
                builder.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        return builder
    }

    companion object {
        private val CODE_FENCE_REGEX = Regex("""^\s*```.*$""")
        private val HEADING_REGEX = Regex("""^(#{1,6})\s+(.*)$""")
        private val HORIZONTAL_RULE_REGEX = Regex("""^\s*([-*_])(?:\s*\1){2,}\s*$""")
        private val BLOCKQUOTE_REGEX = Regex("""^(\s*)(>+)\s*(.*)$""")
        private val UNCHECKED_TASK_REGEX = Regex("""^(\s*)-\s+\[ \](.*)$""")
        private val CHECKED_TASK_REGEX = Regex("""^(\s*)-\s+\[[xX]\](.*)$""")
        private val BULLET_REGEX = Regex("""^(\s*)[-*+]\s+(.*)$""")
        private val ORDERED_LIST_REGEX = Regex("""^(\s*)(\d+\.)\s+(.*)$""")

        private val INLINE_TOKEN_REGEX = Regex(
            """`([^`\n]+)`|\[([^\]\n]+)\]\(([^)\n]+)\)|\*\*\*([^*\n]+)\*\*\*|___([^_\n]+)___|\*\*([^*\n]+)\*\*|__([^_\n]+)__|~~([^~\n]+)~~|(?<!\*)\*([^*\s][^*\n]*?)\*(?!\*)|(?<!\w)_([^_\s][^_\n]*?)_(?!\w)"""
        )
    }
}
