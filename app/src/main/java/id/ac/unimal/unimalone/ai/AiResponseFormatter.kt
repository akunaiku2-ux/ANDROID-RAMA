package id.ac.unimal.unimalone.ai

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

sealed interface FormattedAiBlock {
    data class Heading(val text: String) : FormattedAiBlock
    data class Paragraph(val text: String) : FormattedAiBlock
    data class Bullet(val text: String) : FormattedAiBlock
    data class Numbered(val number: String, val text: String) : FormattedAiBlock
    data object Divider : FormattedAiBlock
}

/**
 * Strips raw Markdown syntax from model outputs and converts them into
 * clean, publication-ready blocks and styled text spans (zero raw '#', '**', '`', etc.).
 */
object AiResponseFormatter {

    private val HEADING_REGEX = Regex("^#{1,6}\\s+(.+?)\\s*#*$")
    private val BULLET_REGEX = Regex("^[-*+•]\\s+(.+)$")
    private val NUMBERED_REGEX = Regex("^(\\d+)[.)]\\s+(.+)$")
    private val DIVIDER_REGEX = Regex("^(?:[-*_]\\s*){3,}$")
    private val BLOCKQUOTE_REGEX = Regex("^>+\\s?(.*)$")
    private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\(([^)]+)\\)")
    private val STANDALONE_BOLD_HEADING_REGEX = Regex("^\\*\\*([^*]{2,72})\\*\\*:?\\s*$")

    // Well-known plain-text Indonesian/English academic section titles when model omits '#'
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

    private val FENCE_REGEX = Regex("^```[a-zA-Z0-9_-]*\\s*$")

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
        for (rawLine in lines) {
            val trimmed = rawLine.trim()

            // Skip raw markdown code fences
            if (FENCE_REGEX.matches(trimmed)) {
                flushParagraph()
                continue
            }

            if (trimmed.isEmpty()) {
                flushParagraph()
                continue
            }

            if (DIVIDER_REGEX.matches(trimmed)) {
                flushParagraph()
                if (result.lastOrNull() != FormattedAiBlock.Divider) {
                    result += FormattedAiBlock.Divider
                }
                continue
            }

            // Strip leading blockquote '>'
            val line = BLOCKQUOTE_REGEX.matchEntire(trimmed)?.groupValues?.get(1)?.trim() ?: trimmed
            if (line.isEmpty()) {
                flushParagraph()
                continue
            }

            // Markdown heading (#, ##, ###)
            HEADING_REGEX.matchEntire(line)?.let { match ->
                flushParagraph()
                val title = stripAllInlineMarkdown(match.groupValues[1]).removeSuffix(":").trim()
                if (title.isNotEmpty()) {
                    result += FormattedAiBlock.Heading(title)
                }
                continue
            }

            // Standalone **Section Title:** line
            STANDALONE_BOLD_HEADING_REGEX.matchEntire(line)?.let { match ->
                flushParagraph()
                val title = stripAllInlineMarkdown(match.groupValues[1]).removeSuffix(":").trim()
                if (title.isNotEmpty()) {
                    result += FormattedAiBlock.Heading(title)
                }
                continue
            }

            // Plain-text short academic heading on its own line
            val cleanLower = stripAllInlineMarkdown(line).removeSuffix(":").trim().lowercase()
            if (cleanLower in PLAIN_SECTION_TITLES && line.length <= 42) {
                flushParagraph()
                result += FormattedAiBlock.Heading(stripAllInlineMarkdown(line).removeSuffix(":").trim())
                continue
            }

            // Bullet list item
            BULLET_REGEX.matchEntire(line)?.let { match ->
                flushParagraph()
                val body = stripStrayMarkers(match.groupValues[1].trim())
                if (body.isNotEmpty()) {
                    result += FormattedAiBlock.Bullet(body)
                }
                continue
            }

            // Numbered list item
            NUMBERED_REGEX.matchEntire(line)?.let { match ->
                flushParagraph()
                val num = match.groupValues[1]
                val body = stripStrayMarkers(match.groupValues[2].trim())
                if (body.isNotEmpty()) {
                    result += FormattedAiBlock.Numbered(num, body)
                }
                continue
            }

            // Handle "Judul Bagian: isi..." when no blank line precedes
            paragraphLines += line
        }

        flushParagraph()

        // Drop leading or trailing standalone dividers
        while (result.firstOrNull() == FormattedAiBlock.Divider) result.removeAt(0)
        while (result.lastOrNull() == FormattedAiBlock.Divider) result.removeAt(result.lastIndex)

        return result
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
                    bold != null -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(cleanTrailingDelimiters(bold))
                    }
                    italic != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(cleanTrailingDelimiters(italic))
                    }
                    code != null -> withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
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
     * Produces clean plain prose with proper spacing for clipboard copy / sharing.
     */
    fun toCleanPlainText(raw: String): String {
        val blocks = parseBlocks(raw)
        if (blocks.isEmpty()) return stripAllInlineMarkdown(raw).trim()
        return buildString {
            blocks.forEachIndexed { index, block ->
                val line = when (block) {
                    is FormattedAiBlock.Heading -> stripAllInlineMarkdown(block.text)
                    is FormattedAiBlock.Paragraph -> stripAllInlineMarkdown(block.text)
                    is FormattedAiBlock.Bullet -> "• ${stripAllInlineMarkdown(block.text)}"
                    is FormattedAiBlock.Numbered -> "${block.number}. ${stripAllInlineMarkdown(block.text)}"
                    FormattedAiBlock.Divider -> ""
                }
                if (line.isNotEmpty()) {
                    if (isNotEmpty()) {
                        val prev = blocks[index - 1]
                        val sameList = (prev is FormattedAiBlock.Bullet && block is FormattedAiBlock.Bullet) ||
                            (prev is FormattedAiBlock.Numbered && block is FormattedAiBlock.Numbered)
                        append(if (sameList) "\n" else "\n\n")
                    }
                    append(line)
                }
            }
        }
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

    /**
     * Removes unclosed streaming markers such as trailing `**` or stray backticks.
     */
    private fun cleanTrailingDelimiters(segment: String): String {
        return segment
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace(Regex("(?<=^|\\s)\\*(?=\\s|$)"), "")
    }
}
