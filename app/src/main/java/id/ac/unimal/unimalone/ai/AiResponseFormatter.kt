/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.ai

/**
 * Ngepecah output markdown AI jadi blok heading, tabel, kode, dan inline segment rapi supaya baca jawaban panjang gak bikin mata sepet.
 */

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

sealed interface FormattedAiBlock {
    data class Heading(val text: String) : FormattedAiBlock
    data class Subheading(val text: String) : FormattedAiBlock
    data class Paragraph(val text: String) : FormattedAiBlock
    data class Bullet(val text: String) : FormattedAiBlock
    data class Numbered(val number: String, val text: String) : FormattedAiBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : FormattedAiBlock
    data class MathBlock(val latex: String) : FormattedAiBlock
    data object Divider : FormattedAiBlock
}

sealed interface InlineSegment {
    data class Text(val raw: String) : InlineSegment
    data class Math(val latex: String) : InlineSegment
}

/**
 * Converts model Markdown + LaTeX outputs into structured native Compose blocks:
 * headings, subheadings, paragraphs, lists, native tables, display math, and inline math.
 */
object AiResponseFormatter {

    private val HEADING_REGEX = Regex("^(#{1,6})\\s+(.+?)\\s*#*$")
    private val BULLET_REGEX = Regex("^[-*+•]\\s+(.+)$")
    private val NUMBERED_REGEX = Regex("^(\\d+)[.)]\\s+(.+)$")
    private val DIVIDER_REGEX = Regex("^(?:[-*_]\\s*){3,}$")
    private val BLOCKQUOTE_REGEX = Regex("^>+\\s?(.*)$")
    private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)\\]\\(([^)]+)\\)")
    private val STANDALONE_BOLD_HEADING_REGEX = Regex("^\\*\\*([^*]{2,72})\\*\\*:?\\s*$")
    private val TABLE_SEPARATOR_REGEX = Regex("^\\|?\\s*:?-{2,}:?\\s*(?:\\|\\s*:?-{2,}:?\\s*)+\\|?\\s*$")
    private val SINGLE_COL_SEPARATOR_REGEX = Regex("^\\|\\s*:?-{2,}:?\\s*\\|\\s*$")
    private val FENCE_REGEX = Regex("^```[a-zA-Z0-9_-]*\\s*$")
    private val BEGIN_MATH_ENV_REGEX = Regex("^\\\\begin\\{(equation\\*?|align\\*?|gather\\*?|pmatrix|bmatrix|vmatrix|matrix|cases)\\}")
    private val END_MATH_ENV_REGEX = Regex("\\\\end\\{(equation\\*?|align\\*?|gather\\*?|pmatrix|bmatrix|vmatrix|matrix|cases)\\}\\s*$")

    private val PLAIN_SECTION_TITLES = setOf(
        "inti penelitian",
        "ringkasan utama",
        "ringkasan",
        "tujuan penelitian",
        "latar belakang",
        "metode penelitian",
        "metode dan pendekatan",
        "metode",
        "metodologi",
        "temuan utama",
        "temuan dan kontribusi",
        "hasil dan temuan",
        "hasil utama",
        "hasil",
        "kesimpulan",
        "potensi pengembangan",
        "saran pengembangan",
        "keterbatasan",
        "keterbatasan & saran",
        "catatan",
        "rekomendasi",
        "summary",
        "key points",
        "key findings",
        "methodology",
        "methods",
        "findings",
        "conclusion",
        "future work"
    )

    private val INLINE_TOKEN_REGEX = Regex(
        "\\*\\*(.+?)\\*\\*|(?<![A-Za-z0-9])__(.+?)__(?![A-Za-z0-9])|\\*(?!\\s)([^*]+?)(?<!\\s)\\*|(?<![A-Za-z0-9])_(?!\\s)([^_]+?)(?<!\\s)_(?![A-Za-z0-9])|`([^`]+)`"
    )

    fun parseBlocks(raw: String): List<FormattedAiBlock> {
        val normalized = raw
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()
        if (normalized.isEmpty()) return emptyList()

        val result = mutableListOf<FormattedAiBlock>()
        val paragraphLines = mutableListOf<String>()

        fun flushParagraph() {
            if (paragraphLines.isNotEmpty()) {
                val joined = paragraphLines.joinToString(" ") { it.trim() }.trim()
                if (joined.isNotEmpty()) {
                    result += FormattedAiBlock.Paragraph(stripStrayMarkers(joined))
                }
                paragraphLines.clear()
            }
        }

        val lines = normalized.split('\n')
        var i = 0
        while (i < lines.size) {
            val trimmed = lines[i].trim()

            // Skip raw markdown code fences (treat ```latex / ```math content as MathBlock)
            if (FENCE_REGEX.matches(trimmed)) {
                flushParagraph()
                val lang = trimmed.removePrefix("```").trim().lowercase()
                if (lang == "latex" || lang == "math" || lang == "tex") {
                    val mathLines = mutableListOf<String>()
                    i++
                    while (i < lines.size && !lines[i].trim().startsWith("```")) {
                        mathLines += lines[i].trim()
                        i++
                    }
                    val latex = mathLines.joinToString(" ").trim()
                    if (latex.isNotEmpty()) result += FormattedAiBlock.MathBlock(latex)
                }
                i++
                continue
            }

            if (trimmed.isEmpty()) {
                flushParagraph()
                i++
                continue
            }

            // Display math: $$ ... $$ (single or multi-line)
            if (trimmed.startsWith("$$")) {
                flushParagraph()
                val afterOpen = trimmed.removePrefix("$$")
                val closeIdx = afterOpen.indexOf("$$")
                if (closeIdx >= 0) {
                    val latex = afterOpen.substring(0, closeIdx).trim()
                    if (latex.isNotEmpty()) result += FormattedAiBlock.MathBlock(latex)
                    val trailing = afterOpen.substring(closeIdx + 2).trim()
                    if (trailing.isNotEmpty()) paragraphLines += trailing
                    i++
                    continue
                } else {
                    val mathLines = mutableListOf<String>()
                    if (afterOpen.isNotBlank()) mathLines += afterOpen.trim()
                    i++
                    while (i < lines.size) {
                        val cur = lines[i].trim()
                        val endPos = cur.indexOf("$$")
                        if (endPos >= 0) {
                            val beforeEnd = cur.substring(0, endPos).trim()
                            if (beforeEnd.isNotEmpty()) mathLines += beforeEnd
                            val trailing = cur.substring(endPos + 2).trim()
                            if (trailing.isNotEmpty()) paragraphLines += trailing
                            i++
                            break
                        }
                        if (cur.isNotEmpty()) mathLines += cur
                        i++
                    }
                    val latex = mathLines.joinToString(" ").trim()
                    if (latex.isNotEmpty()) result += FormattedAiBlock.MathBlock(latex)
                    continue
                }
            }

            // Display math: \[ ... \] (single or multi-line)
            if (trimmed.startsWith("\\[")) {
                flushParagraph()
                val afterOpen = trimmed.removePrefix("\\[")
                val closeIdx = afterOpen.indexOf("\\]")
                if (closeIdx >= 0) {
                    val latex = afterOpen.substring(0, closeIdx).trim()
                    if (latex.isNotEmpty()) result += FormattedAiBlock.MathBlock(latex)
                    val trailing = afterOpen.substring(closeIdx + 2).trim()
                    if (trailing.isNotEmpty()) paragraphLines += trailing
                    i++
                    continue
                } else {
                    val mathLines = mutableListOf<String>()
                    if (afterOpen.isNotBlank()) mathLines += afterOpen.trim()
                    i++
                    while (i < lines.size) {
                        val cur = lines[i].trim()
                        val endPos = cur.indexOf("\\]")
                        if (endPos >= 0) {
                            val beforeEnd = cur.substring(0, endPos).trim()
                            if (beforeEnd.isNotEmpty()) mathLines += beforeEnd
                            val trailing = cur.substring(endPos + 2).trim()
                            if (trailing.isNotEmpty()) paragraphLines += trailing
                            i++
                            break
                        }
                        if (cur.isNotEmpty()) mathLines += cur
                        i++
                    }
                    val latex = mathLines.joinToString(" ").trim()
                    if (latex.isNotEmpty()) result += FormattedAiBlock.MathBlock(latex)
                    continue
                }
            }

            // Raw LaTeX display environment (\begin{equation}...\end{equation}, matrix, cases)
            if (BEGIN_MATH_ENV_REGEX.containsMatchIn(trimmed)) {
                flushParagraph()
                val envLines = mutableListOf(trimmed)
                if (!END_MATH_ENV_REGEX.containsMatchIn(trimmed)) {
                    i++
                    while (i < lines.size) {
                        val cur = lines[i].trim()
                        envLines += cur
                        if (END_MATH_ENV_REGEX.containsMatchIn(cur)) break
                        i++
                    }
                }
                result += FormattedAiBlock.MathBlock(envLines.joinToString(" ").trim())
                i++
                continue
            }

            // Markdown Table: header line + separator row + 0..N data rows
            if (i + 1 < lines.size && isPotentialTableHeader(trimmed) && isTableSeparator(lines[i + 1].trim())) {
                flushParagraph()
                val headers = splitTableRow(trimmed)
                val rows = mutableListOf<List<String>>()
                i += 2
                while (i < lines.size) {
                    val rowLine = lines[i].trim()
                    if (rowLine.isEmpty() || !rowLine.contains('|')) break
                    val parsedRow = splitTableRow(rowLine)
                    if (parsedRow.isEmpty()) break
                    val normalizedRow = List(headers.size) { col -> parsedRow.getOrNull(col).orEmpty() }
                    rows += normalizedRow
                    i++
                }
                if (headers.isNotEmpty()) {
                    result += FormattedAiBlock.Table(headers, rows)
                }
                continue
            }

            if (DIVIDER_REGEX.matches(trimmed)) {
                flushParagraph()
                if (result.lastOrNull() != FormattedAiBlock.Divider) {
                    result += FormattedAiBlock.Divider
                }
                i++
                continue
            }

            val line = BLOCKQUOTE_REGEX.matchEntire(trimmed)?.groupValues?.get(1)?.trim() ?: trimmed
            if (line.isEmpty()) {
                flushParagraph()
                i++
                continue
            }

            HEADING_REGEX.matchEntire(line)?.let { match ->
                flushParagraph()
                val level = match.groupValues[1].length
                val title = stripAllInlineMarkdown(match.groupValues[2]).removeSuffix(":").trim()
                if (title.isNotEmpty()) {
                    result += if (level <= 2) {
                        FormattedAiBlock.Heading(title)
                    } else {
                        FormattedAiBlock.Subheading(title)
                    }
                }
                i++
                continue
            }

            STANDALONE_BOLD_HEADING_REGEX.matchEntire(line)?.let { match ->
                flushParagraph()
                val title = stripAllInlineMarkdown(match.groupValues[1]).removeSuffix(":").trim()
                if (title.isNotEmpty()) {
                    result += FormattedAiBlock.Heading(title)
                }
                i++
                continue
            }

            val cleanLower = stripAllInlineMarkdown(line).removeSuffix(":").trim().lowercase()
            if (cleanLower in PLAIN_SECTION_TITLES && line.length <= 42) {
                flushParagraph()
                result += FormattedAiBlock.Heading(stripAllInlineMarkdown(line).removeSuffix(":").trim())
                i++
                continue
            }

            BULLET_REGEX.matchEntire(line)?.let { match ->
                flushParagraph()
                val body = stripStrayMarkers(match.groupValues[1].trim())
                if (body.isNotEmpty()) {
                    result += FormattedAiBlock.Bullet(body)
                }
                i++
                continue
            }

            NUMBERED_REGEX.matchEntire(line)?.let { match ->
                flushParagraph()
                val num = match.groupValues[1]
                val body = stripStrayMarkers(match.groupValues[2].trim())
                if (body.isNotEmpty()) {
                    result += FormattedAiBlock.Numbered(num, body)
                }
                i++
                continue
            }

            paragraphLines += line
            i++
        }

        flushParagraph()

        while (result.firstOrNull() == FormattedAiBlock.Divider) result.removeAt(0)
        while (result.lastOrNull() == FormattedAiBlock.Divider) result.removeAt(result.lastIndex)

        return result
    }

    /**
     * Splits an inline text string into plain/markdown text segments and inline LaTeX math segments
     * ($...$ or \(...\)), skipping ordinary currency amounts like "$10".
     */
    fun parseInlineSegments(raw: String): List<InlineSegment> {
        val segments = mutableListOf<InlineSegment>()
        val textBuf = StringBuilder()
        var i = 0

        fun flushText() {
            if (textBuf.isNotEmpty()) {
                segments += InlineSegment.Text(textBuf.toString())
                textBuf.clear()
            }
        }

        while (i < raw.length) {
            // \( ... \) inline math
            if (raw.startsWith("\\(", i)) {
                val close = raw.indexOf("\\)", i + 2)
                if (close > i + 2) {
                    val expr = raw.substring(i + 2, close).trim()
                    if (expr.isNotEmpty()) {
                        flushText()
                        segments += InlineSegment.Math(expr)
                        i = close + 2
                        continue
                    }
                }
            }

            // $ ... $ inline math (ignore escaped \$ and $$ display markers)
            if (raw[i] == '$' && (i == 0 || raw[i - 1] != '\\')) {
                if (i + 1 < raw.length && raw[i + 1] == '$') {
                    val close = raw.indexOf("$$", i + 2)
                    if (close > i + 2) {
                        val expr = raw.substring(i + 2, close).trim()
                        if (expr.isNotEmpty()) {
                            flushText()
                            segments += InlineSegment.Math(expr)
                            i = close + 2
                            continue
                        }
                    }
                } else if (i + 1 < raw.length && !raw[i + 1].isWhitespace()) {
                    val close = findClosingDollar(raw, i + 1)
                    if (close > i + 1) {
                        val expr = raw.substring(i + 1, close)
                        if (looksLikeInlineMath(expr)) {
                            flushText()
                            segments += InlineSegment.Math(expr.trim())
                            i = close + 1
                            continue
                        }
                    }
                }
            }

            textBuf.append(raw[i])
            i++
        }
        flushText()
        return segments
    }

    private fun findClosingDollar(s: String, start: Int): Int {
        var j = start
        while (j < s.length) {
            if (s[j] == '$' && s[j - 1] != '\\') {
                return if (!s[j - 1].isWhitespace()) j else -1
            }
            if (s[j] == '\n') return -1
            j++
        }
        return -1
    }

    private fun looksLikeInlineMath(expr: String): Boolean {
        val trimmed = expr.trim()
        if (trimmed.isEmpty() || trimmed.length > 160) return false
        // Avoid matching ordinary prices like "$10 sampai $20"
        if (trimmed.first().isDigit() && trimmed.contains(" ") && !trimmed.any { it in "\\^_=+-*/<>≈≤≥" }) {
            return false
        }
        return true
    }

    private fun isPotentialTableHeader(line: String): Boolean =
        line.contains('|') && splitTableRow(line).any { it.isNotEmpty() }

    private fun isTableSeparator(line: String): Boolean =
        TABLE_SEPARATOR_REGEX.matches(line) || SINGLE_COL_SEPARATOR_REGEX.matches(line)

    private fun splitTableRow(line: String): List<String> {
        var trimmed = line.trim()
        if (trimmed.startsWith("|")) trimmed = trimmed.substring(1)
        if (trimmed.endsWith("|") && !trimmed.endsWith("\\|")) {
            trimmed = trimmed.substring(0, trimmed.length - 1)
        }
        val cells = mutableListOf<String>()
        val buf = StringBuilder()
        var idx = 0
        while (idx < trimmed.length) {
            val ch = trimmed[idx]
            if (ch == '\\' && idx + 1 < trimmed.length && trimmed[idx + 1] == '|') {
                buf.append('|')
                idx += 2
            } else if (ch == '|') {
                cells += normalizeTableCell(buf.toString())
                buf.setLength(0)
                idx++
            } else {
                buf.append(ch)
                idx++
            }
        }
        cells += normalizeTableCell(buf.toString())
        return cells
    }

    private fun normalizeTableCell(raw: String): String {
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .trim()
    }

    /**
     * Converts inline Markdown (**bold**, *italic*, `code`, [label](url)) into clean
     * Compose AnnotatedString with zero visible raw Markdown symbols.
     */
    fun toStyledText(raw: String): AnnotatedString {
        val text = MARKDOWN_LINK_REGEX.replace(raw) { it.groupValues[1] }
        return buildAnnotatedString {
            var lastIndex = 0
            for (match in INLINE_TOKEN_REGEX.findAll(text)) {
                if (match.range.first > lastIndex) {
                    append(cleanTrailingDelimiters(text.substring(lastIndex, match.range.first)))
                }
                val bold = match.groups[1]?.value ?: match.groups[2]?.value
                val italic = match.groups[3]?.value ?: match.groups[4]?.value
                val code = match.groups[5]?.value
                when {
                    bold != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(cleanTrailingDelimiters(bold))
                    }
                    italic != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(cleanTrailingDelimiters(italic))
                    }
                    code != null -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(code)
                    }
                }
                lastIndex = match.range.last + 1
            }
            if (lastIndex < text.length) {
                append(cleanTrailingDelimiters(text.substring(lastIndex)))
            }
        }
    }

    /**
     * Produces clean plain prose with readable Unicode math and structured table rows
     * for clipboard copy / sharing.
     */
    fun toCleanPlainText(raw: String): String {
        val blocks = parseBlocks(raw)
        if (blocks.isEmpty()) return inlineSegmentsToPlain(raw).trim()
        return buildString {
            blocks.forEachIndexed { index, block ->
                val text = when (block) {
                    is FormattedAiBlock.Heading -> inlineSegmentsToPlain(block.text)
                    is FormattedAiBlock.Subheading -> inlineSegmentsToPlain(block.text)
                    is FormattedAiBlock.Paragraph -> inlineSegmentsToPlain(block.text)
                    is FormattedAiBlock.Bullet -> "• ${inlineSegmentsToPlain(block.text)}"
                    is FormattedAiBlock.Numbered -> "${block.number}. ${inlineSegmentsToPlain(block.text)}"
                    is FormattedAiBlock.MathBlock -> MathLatexParser.toUnicodeFallback(block.latex)
                    is FormattedAiBlock.Table -> {
                        val headerLine = block.headers.joinToString("\t") { inlineSegmentsToPlain(it) }
                        val rowLines = block.rows.joinToString("\n") { row ->
                            row.joinToString("\t") { inlineSegmentsToPlain(it) }
                        }
                        if (rowLines.isEmpty()) headerLine else "$headerLine\n$rowLines"
                    }
                    FormattedAiBlock.Divider -> ""
                }
                if (text.isNotEmpty()) {
                    if (isNotEmpty()) {
                        val prev = blocks[index - 1]
                        val sameList = (prev is FormattedAiBlock.Bullet && block is FormattedAiBlock.Bullet) ||
                            (prev is FormattedAiBlock.Numbered && block is FormattedAiBlock.Numbered)
                        append(if (sameList) "\n" else "\n\n")
                    }
                    append(text)
                }
            }
        }
    }

    private fun inlineSegmentsToPlain(input: String): String {
        return parseInlineSegments(input).joinToString("") { seg ->
            when (seg) {
                is InlineSegment.Text -> stripAllInlineMarkdown(seg.raw)
                is InlineSegment.Math -> MathLatexParser.toUnicodeFallback(seg.latex)
            }
        }.replace(Regex("\\s{2,}"), " ").trim()
    }

    private fun stripAllInlineMarkdown(input: String): String {
        var out = MARKDOWN_LINK_REGEX.replace(input) { it.groupValues[1] }
        out = out
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
        out = Regex("(^|\\s)\\*(?=\\S)").replace(out, "$1")
        out = Regex("(?<=\\S)\\*(\\s|$|[.,;:!?])").replace(out, "$1")
        return out.replace(Regex("\\s{2,}"), " ").trim()
    }

    private fun stripStrayMarkers(input: String): String {
        return MARKDOWN_LINK_REGEX.replace(input) { it.groupValues[1] }
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun cleanTrailingDelimiters(segment: String): String {
        return segment
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace(Regex("(^|\\s)\\*(?=\\s|$)"), "$1")
    }
}
