package com.minimal.scratchpad.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

/**
 * Real-time inline Markdown highlighter using OffsetMapping.Identity.
 * Never hides or inserts characters, ensuring zero cursor drift or duplication with CJK/Pinyin IMEs.
 *
 * Supported syntax:
 * - Headings (# .. ######)
 * - Tasks (- [ ] / - [x])
 * - Unordered lists (- / * / +) & ordered lists (1.)
 * - Blockquotes (> / >>)
 * - Horizontal rules (--- / *** / ___)
 * - Fenced code blocks (```)
 * - Inline code (`code`), links ([text](url)), bold-italic (***text*** / ___text___),
 *   bold (**text** / __text__), italic (*text* / _text_), and strikethrough (~~text~~)
 */
class MarkdownVisualTransformation(
    private val theme: Base16Theme
) : VisualTransformation {

    private val mutedStyle = SpanStyle(color = theme.base03)
    private val codeBlockStyle = SpanStyle(color = theme.base0C, background = theme.base01)
    private val boldStyle = SpanStyle(color = theme.base0A, fontWeight = FontWeight.ExtraBold)
    private val italicStyle = SpanStyle(color = theme.base0E, fontStyle = FontStyle.Italic)
    private val boldItalicStyle = SpanStyle(
        color = theme.base0A,
        fontWeight = FontWeight.ExtraBold,
        fontStyle = FontStyle.Italic
    )

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val builder = AnnotatedString.Builder(raw)
        var lineStart = 0
        val length = raw.length
        var inCodeBlock = false

        while (lineStart < length) {
            val newlineIndex = raw.indexOf('\n', lineStart)
            val lineEnd = if (newlineIndex == -1) length else newlineIndex
            if (lineEnd > lineStart) {
                val line = raw.substring(lineStart, lineEnd)
                if (CODE_FENCE_REGEX.matches(line)) {
                    builder.addStyle(mutedStyle, lineStart, lineEnd)
                    inCodeBlock = !inCodeBlock
                } else if (inCodeBlock) {
                    builder.addStyle(codeBlockStyle, lineStart, lineEnd)
                } else {
                    styleLine(builder, line, lineStart)
                }
            }
            if (newlineIndex == -1) break
            lineStart = newlineIndex + 1
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }

    private fun styleLine(builder: AnnotatedString.Builder, line: String, lineStart: Int) {
        // 1. Headings: # .. ######
        HEADING_REGEX.matchEntire(line)?.let { match ->
            val hashes = match.groups[1]!!
            val contentStart = match.groups[3]!!.range.first
            val contentEnd = line.length
            val headingSize = when (hashes.value.length) {
                1 -> 22.sp
                2 -> 19.sp
                3 -> 17.sp
                4 -> 16.sp
                else -> 15.5.sp
            }
            builder.addStyle(
                SpanStyle(
                    color = theme.base03,
                    fontSize = headingSize,
                    fontWeight = FontWeight.Bold
                ),
                lineStart + hashes.range.first,
                lineStart + hashes.range.last + 1
            )
            if (contentStart < contentEnd) {
                builder.addStyle(
                    SpanStyle(
                        color = theme.base0D,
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

        // 2. Horizontal rules: --- , *** , ___
        if (HORIZONTAL_RULE_REGEX.matches(line)) {
            builder.addStyle(mutedStyle, lineStart, lineStart + line.length)
            return
        }

        // 3. Blockquote: > quote (supports nested >>)
        BLOCKQUOTE_REGEX.matchEntire(line)?.let { match ->
            val markers = match.groups[2]!!
            val bodyStart = match.groups[4]!!.range.first
            builder.addStyle(
                mutedStyle,
                lineStart + markers.range.first,
                lineStart + markers.range.last + 1
            )
            if (bodyStart < line.length) {
                builder.addStyle(
                    SpanStyle(color = theme.base03, fontStyle = FontStyle.Italic),
                    lineStart + bodyStart,
                    lineStart + line.length
                )
                applyInlineStyles(builder, line, lineStart, bodyStart)
            }
            return
        }

        // 4. Checked task: - [x] ...
        CHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
            val bullet = match.groups[2]!!
            val checkbox = match.groups[3]!!
            val bodyStart = match.groups[4]!!.range.first

            builder.addStyle(
                mutedStyle,
                lineStart + bullet.range.first,
                lineStart + bullet.range.last + 1
            )
            builder.addStyle(
                SpanStyle(color = theme.base0B, fontWeight = FontWeight.Bold),
                lineStart + checkbox.range.first,
                lineStart + checkbox.range.last + 1
            )
            if (bodyStart < line.length) {
                builder.addStyle(
                    SpanStyle(
                        color = theme.base03,
                        textDecoration = TextDecoration.LineThrough
                    ),
                    lineStart + bodyStart,
                    lineStart + line.length
                )
            }
            return
        }

        // 5. Unchecked task: - [ ] ...
        UNCHECKED_TASK_REGEX.matchEntire(line)?.let { match ->
            val bullet = match.groups[2]!!
            val checkbox = match.groups[3]!!
            val bodyStart = match.groups[4]!!.range.first

            builder.addStyle(
                mutedStyle,
                lineStart + bullet.range.first,
                lineStart + bullet.range.last + 1
            )
            builder.addStyle(
                SpanStyle(color = theme.base0D, fontWeight = FontWeight.Bold),
                lineStart + checkbox.range.first,
                lineStart + checkbox.range.last + 1
            )
            if (bodyStart < line.length) {
                applyInlineStyles(builder, line, lineStart, bodyStart)
            }
            return
        }

        // 6. Unordered list: - item, * item, + item
        BULLET_REGEX.matchEntire(line)?.let { match ->
            val marker = match.groups[2]!!
            val bodyStart = match.groups[4]!!.range.first
            builder.addStyle(
                SpanStyle(color = theme.base09, fontWeight = FontWeight.Bold),
                lineStart + marker.range.first,
                lineStart + marker.range.last + 1
            )
            if (bodyStart < line.length) {
                applyInlineStyles(builder, line, lineStart, bodyStart)
            }
            return
        }

        // 7. Ordered list: 1. item
        ORDERED_LIST_REGEX.matchEntire(line)?.let { match ->
            val marker = match.groups[2]!!
            val bodyStart = match.groups[4]!!.range.first
            builder.addStyle(
                SpanStyle(color = theme.base09, fontWeight = FontWeight.Bold),
                lineStart + marker.range.first,
                lineStart + marker.range.last + 1
            )
            if (bodyStart < line.length) {
                applyInlineStyles(builder, line, lineStart, bodyStart)
            }
            return
        }

        // 8. Plain line with inline formatting
        applyInlineStyles(builder, line, lineStart, 0)
    }

    private fun applyInlineStyles(
        builder: AnnotatedString.Builder,
        line: String,
        lineStart: Int,
        fromIndex: Int
    ) {
        val protectedRanges = mutableListOf<IntRange>()

        // 1. Inline code: `code` (highest priority; protects interior from other inline rules)
        INLINE_CODE_REGEX.findAll(line, fromIndex).forEach { match ->
            val fullRange = match.range
            protectedRanges.add(fullRange)
            val openTick = fullRange.first
            val closeTick = fullRange.last
            builder.addStyle(mutedStyle, lineStart + openTick, lineStart + openTick + 1)
            if (openTick + 1 < closeTick) {
                builder.addStyle(
                    codeBlockStyle,
                    lineStart + openTick + 1,
                    lineStart + closeTick
                )
            }
            builder.addStyle(mutedStyle, lineStart + closeTick, lineStart + closeTick + 1)
        }

        // 2. Markdown links: [label](url)
        LINK_REGEX.findAll(line, fromIndex).forEach { match ->
            if (overlapsAny(match.range, protectedRanges)) return@forEach
            val labelGroup = match.groups[1]!!
            val urlGroup = match.groups[2]!!
            val start = match.range.first
            val endExclusive = match.range.last + 1
            protectedRanges.add(match.range)

            // '['
            builder.addStyle(mutedStyle, lineStart + start, lineStart + start + 1)
            // link text
            builder.addStyle(
                SpanStyle(
                    color = theme.base0D,
                    textDecoration = TextDecoration.Underline
                ),
                lineStart + labelGroup.range.first,
                lineStart + labelGroup.range.last + 1
            )
            // '](url)'
            builder.addStyle(
                mutedStyle,
                lineStart + labelGroup.range.last + 1,
                lineStart + endExclusive
            )
            // Keep urlGroup referenced cleanly (covered by muted span above)
            urlGroup.range
        }

        val emphasisRanges = mutableListOf<IntRange>()

        // 3. Bold + Italic: ***text*** or ___text___
        BOLD_ITALIC_REGEX.findAll(line, fromIndex).forEach { match ->
            if (overlapsAny(match.range, protectedRanges)) return@forEach
            val start = match.range.first
            val endExclusive = match.range.last + 1
            emphasisRanges.add(match.range)
            builder.addStyle(mutedStyle, lineStart + start, lineStart + start + 3)
            builder.addStyle(boldItalicStyle, lineStart + start + 3, lineStart + endExclusive - 3)
            builder.addStyle(mutedStyle, lineStart + endExclusive - 3, lineStart + endExclusive)
        }

        // 4. Bold: **text** or __text__
        BOLD_REGEX.findAll(line, fromIndex).forEach { match ->
            if (overlapsAny(match.range, protectedRanges) || overlapsAny(match.range, emphasisRanges)) {
                return@forEach
            }
            val start = match.range.first
            val endExclusive = match.range.last + 1
            emphasisRanges.add(match.range)
            builder.addStyle(mutedStyle, lineStart + start, lineStart + start + 2)
            builder.addStyle(boldStyle, lineStart + start + 2, lineStart + endExclusive - 2)
            builder.addStyle(mutedStyle, lineStart + endExclusive - 2, lineStart + endExclusive)
        }

        // 5. Italic: *text* or _text_
        ITALIC_REGEX.findAll(line, fromIndex).forEach { match ->
            if (overlapsAny(match.range, protectedRanges) || overlapsAny(match.range, emphasisRanges)) {
                return@forEach
            }
            val start = match.range.first
            val endExclusive = match.range.last + 1
            builder.addStyle(mutedStyle, lineStart + start, lineStart + start + 1)
            builder.addStyle(italicStyle, lineStart + start + 1, lineStart + endExclusive - 1)
            builder.addStyle(mutedStyle, lineStart + endExclusive - 1, lineStart + endExclusive)
        }

        // 6. Strikethrough: ~~text~~
        STRIKE_REGEX.findAll(line, fromIndex).forEach { match ->
            if (overlapsAny(match.range, protectedRanges)) return@forEach
            val start = match.range.first
            val endExclusive = match.range.last + 1
            builder.addStyle(mutedStyle, lineStart + start, lineStart + start + 2)
            builder.addStyle(
                SpanStyle(
                    color = theme.base03,
                    textDecoration = TextDecoration.LineThrough
                ),
                lineStart + start + 2,
                lineStart + endExclusive - 2
            )
            builder.addStyle(mutedStyle, lineStart + endExclusive - 2, lineStart + endExclusive)
        }
    }

    private fun overlapsAny(range: IntRange, existing: List<IntRange>): Boolean {
        for (r in existing) {
            if (range.first <= r.last && r.first <= range.last) return true
        }
        return false
    }

    companion object {
        private val CODE_FENCE_REGEX = Regex("""^\s*```.*$""")
        private val HEADING_REGEX = Regex("""^(#{1,6})(\s+)(.*)$""")
        private val HORIZONTAL_RULE_REGEX = Regex("""^\s*([-*_])(?:\s*\1){2,}\s*$""")
        private val BLOCKQUOTE_REGEX = Regex("""^(\s*)(>+)(\s*)(.*)$""")
        private val UNCHECKED_TASK_REGEX = Regex("""^(\s*)(-\s+)(\[ \])(.*)$""")
        private val CHECKED_TASK_REGEX = Regex("""^(\s*)(-\s+)(\[[xX]\])(.*)$""")
        private val BULLET_REGEX = Regex("""^(\s*)([-*+])(\s+)(.*)$""")
        private val ORDERED_LIST_REGEX = Regex("""^(\s*)(\d+\.)(\s+)(.*)$""")

        private val INLINE_CODE_REGEX = Regex("""`([^`\n]+)`""")
        private val LINK_REGEX = Regex("""\[([^\]\n]+)\]\(([^)\n]+)\)""")
        private val BOLD_ITALIC_REGEX = Regex("""\*\*\*([^*\n]+)\*\*\*|___([^_\n]+)___""")
        private val BOLD_REGEX = Regex("""\*\*([^*\n]+)\*\*|__([^_\n]+)__""")
        private val ITALIC_REGEX = Regex("""(?<!\*)\*([^*\s][^*\n]*?)\*(?!\*)|(?<!\w)_([^_\s][^_\n]*?)_(?!\w)""")
        private val STRIKE_REGEX = Regex("""~~([^~\n]+)~~""")
    }
}
