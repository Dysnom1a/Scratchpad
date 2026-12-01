package com.minimal.scratchpad.widget

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.minimal.scratchpad.R
import com.minimal.scratchpad.data.ScratchpadRepository
import com.minimal.scratchpad.ui.Base16Palette

/**
 * RemoteViewsService providing scrollable, lightweight Markdown-styled lines for the widget.
 */
class ScratchpadWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return ScratchpadRemoteViewsFactory(applicationContext)
    }
}

private data class WidgetLineItem(
    val originalLineIndex: Int,
    val rawText: String,
    val isTask: Boolean
)

private class ScratchpadRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private val repository = ScratchpadRepository(context)
    private var items: List<WidgetLineItem> = emptyList()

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

        views.setTextViewText(R.id.widget_line_text, formatLine(item.rawText))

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
        val raw = repository.loadSync()
        if (raw.isBlank()) {
            items = emptyList()
            return
        }
        items = raw.split("\n")
            .mapIndexedNotNull { index, line ->
                if (line.isBlank()) return@mapIndexedNotNull null
                val isTask = UNCHECKED_TASK_REGEX.matches(line) || CHECKED_TASK_REGEX.matches(line)
                WidgetLineItem(
                    originalLineIndex = index,
                    rawText = line,
                    isTask = isTask
                )
            }
    }

    private fun formatLine(line: String): CharSequence {
        // Heading: # , ## , ###
        HEADING_REGEX.matchEntire(line)?.let { match ->
            val headingText = match.groupValues[2]
            return SpannableString(headingText).apply {
                setSpan(
                    ForegroundColorSpan(Base16Palette.BASE0D_INT),
                    0,
                    length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                setSpan(
                    StyleSpan(Typeface.BOLD),
                    0,
                    length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

        // Unchecked task: - [ ] ... -> ☐ ...
        UNCHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
            val indent = match.groupValues[1]
            val body = match.groupValues[2].trimStart()
            val display = "${indent}☐ $body"
            val boxStart = indent.length
            return SpannableString(display).apply {
                setSpan(
                    ForegroundColorSpan(Base16Palette.BASE0D_INT),
                    boxStart,
                    boxStart + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                if (boxStart + 1 < length) {
                    setSpan(
                        ForegroundColorSpan(Base16Palette.BASE05_INT),
                        boxStart + 1,
                        length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }

        // Checked task: - [x] ... -> ☑ ... (strikethrough + base03)
        CHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
            val indent = match.groupValues[1]
            val body = match.groupValues[2].trimStart()
            val display = "${indent}☑ $body"
            val boxStart = indent.length
            return SpannableString(display).apply {
                setSpan(
                    ForegroundColorSpan(Base16Palette.BASE0B_INT),
                    boxStart,
                    boxStart + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                if (boxStart + 2 < length) {
                    setSpan(
                        ForegroundColorSpan(Base16Palette.BASE03_INT),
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

        // Unordered list: - item or * item
        BULLET_REGEX.matchEntire(line)?.let { match ->
            val indent = match.groupValues[1]
            val body = match.groupValues[2]
            val display = "${indent}• $body"
            val bulletStart = indent.length
            return SpannableString(display).apply {
                setSpan(
                    ForegroundColorSpan(Base16Palette.BASE03_INT),
                    bulletStart,
                    bulletStart + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                if (bulletStart + 1 < length) {
                    setSpan(
                        ForegroundColorSpan(Base16Palette.BASE05_INT),
                        bulletStart + 1,
                        length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }

        // Plain body line
        return SpannableString(line).apply {
            setSpan(
                ForegroundColorSpan(Base16Palette.BASE05_INT),
                0,
                length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    companion object {
        private val HEADING_REGEX = Regex("""^(#{1,3})\s+(.*)$""")
        private val UNCHECKED_TASK_REGEX = Regex("""^(\s*)-\s+\[ \](.*)$""")
        private val CHECKED_TASK_REGEX = Regex("""^(\s*)-\s+\[[xX]\](.*)$""")
        private val BULLET_REGEX = Regex("""^(\s*)[-*]\s+(.*)$""")
    }
}
