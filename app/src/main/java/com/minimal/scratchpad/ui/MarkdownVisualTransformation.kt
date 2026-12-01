package com.minimal.scratchpad.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

/**
 * Real-time inline Markdown highlighter using OffsetMapping.Identity.
 * Never hides or inserts characters, ensuring zero cursor drift or duplication with CJK/Pinyin IMEs.
 */
class MarkdownVisualTransformation : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val builder = AnnotatedString.Builder(raw)
        var lineStart = 0
        val length = raw.length

        while (lineStart < length) {
            val newlineIndex = raw.indexOf('\n', lineStart)
            val lineEnd = if (newlineIndex == -1) length else newlineIndex
            if (lineEnd > lineStart) {
                styleLine(builder, raw.substring(lineStart, lineEnd), lineStart)
            }
            if (newlineIndex == -1) break
            lineStart = newlineIndex + 1
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }

    private fun styleLine(builder: AnnotatedString.Builder, line: String, lineStart: Int) {
        // 1. Headings: # , ## , ###
        HEADING_REGEX.matchEntire(line)?.let { match ->
            val hashes = match.groups[1]!!
            val contentStart = match.groups[3]!!.range.first
            val contentEnd = line.length
            val headingSize = when (hashes.value.length) {
                1 -> 22.sp
                2 -> 19.sp
                else -> 17.sp
            }
            builder.addStyle(
                SpanStyle(
                    color = Base16Palette.base03,
                    fontSize = headingSize,
                    fontWeight = FontWeight.Bold
                ),
                lineStart + hashes.range.first,
                lineStart + hashes.range.last + 1
            )
            if (contentStart < contentEnd) {
                builder.addStyle(
                    SpanStyle(
                        color = Base16Palette.base0D,
                        fontSize = headingSize,
                        fontWeight = FontWeight.Bold
                    ),
                    lineStart + contentStart,
                    lineStart + contentEnd
                )
                applyInlineStyles(builder, line, lineStart, contentStart)
            }
            return
        }

        // 2. Checked task: - [x] ...
        CHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
            val bullet = match.groups[2]!!
            val checkbox = match.groups[3]!!
            val bodyStart = match.groups[4]!!.range.first

            builder.addStyle(
                MUTED_STYLE,
                lineStart + bullet.range.first,
                lineStart + bullet.range.last + 1
            )
            builder.addStyle(
                SpanStyle(color = Base16Palette.base0B, fontWeight = FontWeight.Bold),
                lineStart + checkbox.range.first,
                lineStart + checkbox.range.last + 1
            )
            if (bodyStart < line.length) {
                builder.addStyle(
                    SpanStyle(
                        color = Base16Palette.base03,
                        textDecoration = TextDecoration.LineThrough
                    ),
                    lineStart + bodyStart,
                    lineStart + line.length
                )
            }
            return
        }

        // 3. Unchecked task: - [ ] ...
        UNCHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
            val bullet = match.groups[2]!!
            val checkbox = match.groups[3]!!
            val bodyStart = match.groups[4]!!.range.first

            builder.addStyle(
                MUTED_STYLE,
                lineStart + bullet.range.first,
                lineStart + bullet.range.last + 1
            )
            builder.addStyle(
                SpanStyle(color = Base16Palette.base0D, fontWeight = FontWeight.Bold),
                lineStart + checkbox.range.first,
                lineStart + checkbox.range.last + 1
            )
            if (bodyStart < line.length) {
                applyInlineStyles(builder, line, lineStart, bodyStart)
            }
            return
        }

        // 4. Unordered list: - item or * item
        BULLET_REGEX.matchEntire(line)?.let { match ->
            val marker = match.groups[2]!!
            val bodyStart = match.groups[4]!!.range.first
            builder.addStyle(
                MUTED_STYLE,
                lineStart + marker.range.first,
                lineStart + marker.range.last + 1
            )
            if (bodyStart < line.length) {
                applyInlineStyles(builder, line, lineStart, bodyStart)
            }
            return
        }

        // 5. Plain line with inline formatting
        applyInlineStyles(builder, line, lineStart, 0)
    }

    private fun applyInlineStyles(
        builder: AnnotatedString.Builder,
        line: String,
        lineStart: Int,
        fromIndex: Int
    ) {
        val codeRanges = mutableListOf<IntRange>()

        // Inline code: `code`
        INLINE_CODE_REGEX.findAll(line, fromIndex).forEach { match ->
            val fullRange = match.range
            codeRanges.add(fullRange)
            val openTick = fullRange.first
            val closeTick = fullRange.last
            builder.addStyle(MUTED_STYLE, lineStart + openTick, lineStart + openTick + 1)
            if (openTick + 1 < closeTick) {
                builder.addStyle(
                    SpanStyle(background = Base16Palette.base01),
                    lineStart + openTick + 1,
                    lineStart + closeTick
                )
            }
            builder.addStyle(MUTED_STYLE, lineStart + closeTick, lineStart + closeTick + 1)
        }

        // Inline bold: **text**
        BOLD_REGEX.findAll(line, fromIndex).forEach { match ->
            if (overlapsAny(match.range, codeRanges)) return@forEach
            val start = match.range.first
            val endExclusive = match.range.last + 1
            builder.addStyle(MUTED_STYLE, lineStart + start, lineStart + start + 2)
            builder.addStyle(
                SpanStyle(fontWeight = FontWeight.Bold),
                lineStart + start + 2,
                lineStart + endExclusive - 2
            )
            builder.addStyle(MUTED_STYLE, lineStart + endExclusive - 2, lineStart + endExclusive)
        }

        // Strikethrough: ~~text~~
        STRIKE_REGEX.findAll(line, fromIndex).forEach { match ->
            if (overlapsAny(match.range, codeRanges)) return@forEach
            val start = match.range.first
            val endExclusive = match.range.last + 1
            builder.addStyle(MUTED_STYLE, lineStart + start, lineStart + start + 2)
            builder.addStyle(
                SpanStyle(
                    color = Base16Palette.base03,
                    textDecoration = TextDecoration.LineThrough
                ),
                lineStart + start + 2,
                lineStart + endExclusive - 2
            )
            builder.addStyle(MUTED_STYLE, lineStart + endExclusive - 2, lineStart + endExclusive)
        }
    }

    private fun overlapsAny(range: IntRange, existing: List<IntRange>): Boolean {
        for (r in existing) {
            if (range.first <= r.last && r.first <= range.last) return true
        }
        return false
    }

    companion object {
        private val MUTED_STYLE = SpanStyle(color = Base16Palette.base03)

        private val HEADING_REGEX = Regex("""^(#{1,3})(\s+)(.*)$""")
        private val UNCHECKED_TASK_REGEX = Regex("""^(\s*)(-\s+)(\[ \])(.*)$""")
        private val CHECKED_TASK_REGEX = Regex("""^(\s*)(-\s+)(\[[xX]\])(.*)$""")
        private val BULLET_REGEX = Regex("""^(\s*)([-*])(\s+)(.*)$""")

        private val INLINE_CODE_REGEX = Regex("""`([^`\n]+)`""")
        private val BOLD_REGEX = Regex("""\*\*([^*\n]+)\*\*""")
        private val STRIKE_REGEX = Regex("""~~([^~\n]+)~~""")
    }
}
