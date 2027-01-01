/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Utility multifungsi buat ngerakit format sitasi berbagai gaya sekaligus ngitung statistik deskriptif dasar tanpa nambah library berat.
 */

import id.ac.unimal.unimalone.rama.RamaNormalizer
import java.util.Locale
import kotlin.math.pow
import kotlin.math.sqrt

enum class CitationStyle(val label: String) {
    APA7("APA 7"),
    IEEE("IEEE"),
    CHICAGO("Chicago"),
    HARVARD("Harvard"),
    MLA9("MLA 9"),
    VANCOUVER("Vancouver"),
    BIBTEX("BibTeX"),
    RIS("RIS")
}

enum class CitationDocType(val label: String, val risCode: String, val bibType: String) {
    JOURNAL("Jurnal", "JOUR", "article"),
    BOOK("Buku", "BOOK", "book"),
    THESIS("Skripsi/Tesis", "THES", "mastersthesis"),
    PROCEEDINGS("Prosiding", "CONF", "inproceedings"),
    WEBSITE("Website", "ELEC", "misc"),
    REGULATION("Peraturan/UU RI", "STAT", "misc"),
    REPORT("Laporan BPS/Bank Dunia", "RPRT", "techreport"),
    INTERVIEW("Wawancara", "GEN", "misc")
}

enum class CitationOutputMode(val label: String) {
    BIBLIOGRAPHY("Daftar Pustaka"),
    PARAPHRASE("Parafrase"),
    SHORT_QUOTE("Kutipan Pendek (<40 kata)"),
    BLOCK_QUOTE("Kutipan Blok (≥40 kata)")
}

data class DescriptiveStatsResult(
    val count: Int,
    val sum: Double,
    val mean: Double,
    val median: Double,
    val modes: List<Double>,
    val min: Double,
    val max: Double,
    val range: Double,
    val q1: Double,
    val q3: Double,
    val iqr: Double,
    val sampleVariance: Double?,
    val sampleStdDev: Double?,
    val populationStdDev: Double,
    val sortedValues: List<Double>
)

object CitationAndStatsUtils {

    private fun splitAuthors(raw: String): List<String> {
        return raw.split(';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    private fun isCorporateAuthor(name: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        return lower.contains("bps") || lower.contains("badan ") || lower.contains("kementerian") ||
            lower.contains("world bank") || lower.contains("bank dunia") || lower.contains("who") ||
            lower.contains("pemerintah") || lower.contains("universitas") || lower.contains("undang-undang") ||
            lower.contains("peraturan") || lower.contains("lembaga") || lower.contains("unesco")
    }

    private fun surname(name: String): String {
        val clean = name.trim()
        if (isCorporateAuthor(clean)) return clean
        return clean.split(Regex("\\s+")).lastOrNull().orEmpty()
    }

    private fun toLastInitials(name: String, withDots: Boolean = true): String {
        val clean = name.trim()
        if (isCorporateAuthor(clean)) return clean
        val parts = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return ""
        if (parts.size == 1) return parts[0]
        val last = parts.last()
        val initials = parts.dropLast(1).joinToString(if (withDots) " " else "") { p ->
            if (withDots) "${p.first().uppercaseChar()}." else p.first().uppercaseChar().toString()
        }
        return if (withDots) "$last, $initials" else "$last $initials"
    }

    private fun toLastFirst(name: String): String {
        val clean = name.trim()
        if (isCorporateAuthor(clean)) return clean
        val parts = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.size <= 1) return clean
        return "${parts.last()}, ${parts.dropLast(1).joinToString(" ")}"
    }

    private fun toInitialsLast(name: String): String {
        val clean = name.trim()
        if (isCorporateAuthor(clean)) return clean
        val parts = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return ""
        if (parts.size == 1) return parts[0]
        val last = parts.last()
        val initials = parts.dropLast(1).joinToString(" ") { "${it.first().uppercaseChar()}." }
        return "$initials $last"
    }

    fun formatInTextCitation(
        draft: CitationDraft,
        mode: CitationOutputMode,
        quoteText: String = "",
        pageNumber: String = "",
        indonesian: Boolean = true
    ): Pair<String, String> {
        val authors = splitAuthors(draft.authors)
        val yr = draft.year.trim().ifBlank { if (indonesian) "t.t." else "n.d." }
        val etAl = if (indonesian) "dkk." else "et al."
        val andWord = if (indonesian) "dan" else "and"
        val amp = "&"
        val pg = pageNumber.trim()
        val pgLabel = if (pg.isNotEmpty()) (if (indonesian) ", hlm. $pg" else ", p. $pg") else ""

        val narrativeAuthor = when {
            authors.isEmpty() -> draft.title.trim().take(24).ifBlank { "Anonim" }
            authors.size == 1 -> surname(authors[0])
            authors.size == 2 -> "${surname(authors[0])} $andWord ${surname(authors[1])}"
            else -> "${surname(authors[0])} $etAl"
        }
        val parentheticalAuthor = when {
            authors.isEmpty() -> draft.title.trim().take(24).ifBlank { "Anonim" }
            authors.size == 1 -> surname(authors[0])
            authors.size == 2 -> "${surname(authors[0])} $amp ${surname(authors[1])}"
            else -> "${surname(authors[0])} $etAl"
        }
        val cleanQuote = quoteText.trim().ifBlank {
            if (indonesian) "Tulis kutipan asli dari sumber di sini." else "Insert verbatim quote from source here."
        }

        return when (mode) {
            CitationOutputMode.BIBLIOGRAPHY -> formatCitation(draft, CitationStyle.APA7) to ""
            CitationOutputMode.PARAPHRASE -> {
                "$narrativeAuthor ($yr) menyatakan bahwa ..." to "($parentheticalAuthor, $yr)."
            }
            CitationOutputMode.SHORT_QUOTE -> {
                "Menurut $narrativeAuthor ($yr), \"$cleanQuote\" (${if (pg.isNotEmpty()) (if (indonesian) "hlm. $pg" else "p. $pg") else if (indonesian) "hlm. ?" else "p. ?"})." to
                    "\"$cleanQuote\" ($parentheticalAuthor, $yr$pgLabel)."
            }
            CitationOutputMode.BLOCK_QUOTE -> {
                val block = "    $cleanQuote ($parentheticalAuthor, $yr$pgLabel)."
                val note = if (indonesian) "Format blok (≥ 40 kata): indentasi 1,27 cm, tanpa tanda kutip." else "Block quote (≥ 40 words): indent 0.5 in, no quotation marks."
                block to note
            }
        }
    }

    /**
     * Formats bibliography with optional *italic* markers so Compose AnnotatedString can render italics cleanly.
     */
    fun formatCitation(
        draft: CitationDraft,
        style: CitationStyle,
        docType: CitationDocType = if (draft.container.isNotBlank()) CitationDocType.JOURNAL else CitationDocType.BOOK,
        indonesian: Boolean = false
    ): String {
        val authors = splitAuthors(draft.authors)
        val rawTitle = draft.title.trim()
        val cleanTitle = if (rawTitle.isNotEmpty()) RamaNormalizer.toAcademicTitleCase(rawTitle) else "Tanpa Judul"
        val year = draft.year.trim().ifBlank { if (indonesian) "t.t." else "n.d." }
        val container = draft.container.trim()
        val volume = draft.volume.trim()
        val issue = draft.issue.trim()
        val pages = draft.pages.trim()
        val publisher = draft.publisher.trim()
        val doiClean = draft.doi.trim()
            .removePrefix("https://doi.org/")
            .removePrefix("http://doi.org/")
            .removePrefix("doi:")
            .trim()
        val link = when {
            doiClean.isNotEmpty() -> "https://doi.org/$doiClean"
            draft.url.isNotBlank() -> draft.url.trim()
            else -> ""
        }

        return when (style) {
            CitationStyle.APA7 -> {
                val authorStr = when {
                    authors.isEmpty() -> ""
                    authors.size == 1 -> "${toLastInitials(authors[0])} "
                    authors.size == 2 -> "${toLastInitials(authors[0])}, & ${toLastInitials(authors[1])} "
                    else -> {
                        val allButLast = authors.dropLast(1).joinToString(", ") { toLastInitials(it) }
                        "$allButLast, & ${toLastInitials(authors.last())} "
                    }
                }
                val venuePart = buildString {
                    if (container.isNotEmpty()) {
                        append(" $container")
                        if (volume.isNotEmpty()) {
                            append(", $volume")
                            if (issue.isNotEmpty()) append("($issue)")
                        }
                        if (pages.isNotEmpty()) append(", $pages")
                        append(".")
                    } else if (publisher.isNotEmpty()) {
                        append(" $publisher.")
                    }
                }
                val linkPart = if (link.isNotEmpty()) " $link" else ""
                "$authorStr($year). $cleanTitle.$venuePart$linkPart".trim()
            }

            CitationStyle.IEEE -> {
                val authorStr = when {
                    authors.isEmpty() -> ""
                    authors.size == 1 -> "${toInitialsLast(authors[0])}, "
                    authors.size == 2 -> "${toInitialsLast(authors[0])} and ${toInitialsLast(authors[1])}, "
                    else -> "${authors.dropLast(1).joinToString(", ") { toInitialsLast(it) }}, and ${toInitialsLast(authors.last())}, "
                }
                val venuePart = buildString {
                    if (container.isNotEmpty()) append(" $container,")
                    if (volume.isNotEmpty()) append(" vol. $volume,")
                    if (issue.isNotEmpty()) append(" no. $issue,")
                    if (pages.isNotEmpty()) append(" pp. $pages,")
                    if (publisher.isNotEmpty() && container.isEmpty()) append(" $publisher,")
                }
                val doiPart = if (doiClean.isNotEmpty()) ", doi: $doiClean." else "."
                "$authorStr\"$cleanTitle,\"$venuePart $year$doiPart".trim()
            }

            CitationStyle.CHICAGO -> {
                val authorStr = when {
                    authors.isEmpty() -> ""
                    authors.size == 1 -> "${toLastFirst(authors[0])}. "
                    authors.size == 2 -> "${toLastFirst(authors[0])}, and ${authors[1]}. "
                    else -> "${toLastFirst(authors[0])}, et al. "
                }
                val venuePart = buildString {
                    if (container.isNotEmpty()) {
                        append(" $container")
                        if (volume.isNotEmpty()) append(" $volume")
                        if (issue.isNotEmpty()) append(", no. $issue")
                        if (pages.isNotEmpty()) append(": $pages")
                        append(".")
                    } else if (publisher.isNotEmpty()) {
                        append(" $publisher.")
                    }
                }
                val linkPart = if (link.isNotEmpty()) " $link." else ""
                "$authorStr$year. \"$cleanTitle.\"$venuePart$linkPart".trim()
            }

            CitationStyle.HARVARD -> {
                val authorStr = when {
                    authors.isEmpty() -> ""
                    authors.size == 1 -> "${toLastInitials(authors[0])} "
                    authors.size == 2 -> "${toLastInitials(authors[0])} and ${toLastInitials(authors[1])} "
                    else -> "${toLastInitials(authors[0])} et al. "
                }
                val venuePart = buildString {
                    if (container.isNotEmpty()) {
                        append(" $container,")
                        if (volume.isNotEmpty()) {
                            append(" $volume")
                            if (issue.isNotEmpty()) append("($issue)")
                            append(",")
                        }
                        if (pages.isNotEmpty()) append(" pp. $pages.")
                    } else if (publisher.isNotEmpty()) {
                        append(" $publisher.")
                    }
                }
                val linkPart = if (link.isNotEmpty()) " Available at: $link." else ""
                "$authorStr($year) '$cleanTitle',$venuePart$linkPart".trim()
            }

            CitationStyle.MLA9 -> {
                val authorStr = when {
                    authors.isEmpty() -> ""
                    authors.size == 1 -> "${toLastFirst(authors[0])}. "
                    authors.size == 2 -> "${toLastFirst(authors[0])}, and ${authors[1]}. "
                    else -> "${toLastFirst(authors[0])}, et al. "
                }
                val venuePart = buildString {
                    if (container.isNotEmpty()) {
                        append(" $container,")
                        if (volume.isNotEmpty()) append(" vol. $volume,")
                        if (issue.isNotEmpty()) append(" no. $issue,")
                    } else if (publisher.isNotEmpty()) {
                        append(" $publisher,")
                    }
                    append(" $year")
                    if (pages.isNotEmpty()) append(", pp. $pages")
                    append(".")
                }
                val linkPart = if (link.isNotEmpty()) " $link." else ""
                "$authorStr\"$cleanTitle.\"$venuePart$linkPart".trim()
            }

            CitationStyle.VANCOUVER -> {
                val authorStr = if (authors.isEmpty()) "" else {
                    val shown = if (authors.size > 6) {
                        authors.take(6).joinToString(", ") { toLastInitials(it, withDots = false) } + ", et al"
                    } else {
                        authors.joinToString(", ") { toLastInitials(it, withDots = false) }
                    }
                    "$shown. "
                }
                val venuePart = buildString {
                    if (container.isNotEmpty()) {
                        append(" $container. $year")
                        if (volume.isNotEmpty()) {
                            append(";$volume")
                            if (issue.isNotEmpty()) append("($issue)")
                        }
                        if (pages.isNotEmpty()) append(":$pages")
                        append(".")
                    } else {
                        append(" $year.")
                    }
                }
                val doiPart = if (doiClean.isNotEmpty()) " doi:$doiClean." else ""
                "$authorStr$cleanTitle.$venuePart$doiPart".trim()
            }

            CitationStyle.BIBTEX -> {
                val firstLast = authors.firstOrNull()?.let(::surname)
                    ?.lowercase(Locale.US)?.replace(Regex("[^a-z0-9]"), "")?.ifBlank { "ref" } ?: "ref"
                val keyYear = year.filter(Char::isDigit).ifBlank { "nd" }
                val key = "${firstLast}$keyYear"
                val entryType = if (container.isNotEmpty()) "article" else docType.bibType
                buildString {
                    appendLine("@$entryType{$key,")
                    if (authors.isNotEmpty()) appendLine("  author = {${authors.joinToString(" and ")}},")
                    appendLine("  title = {{$cleanTitle}},")
                    if (container.isNotEmpty()) appendLine("  journal = {$container},")
                    if (volume.isNotEmpty()) appendLine("  volume = {$volume},")
                    if (issue.isNotEmpty()) appendLine("  number = {$issue},")
                    if (pages.isNotEmpty()) appendLine("  pages = {$pages},")
                    if (publisher.isNotEmpty() && container.isEmpty()) appendLine("  publisher = {$publisher},")
                    if (year.isNotEmpty()) appendLine("  year = {$year},")
                    if (doiClean.isNotEmpty()) appendLine("  doi = {$doiClean},")
                    if (link.isNotEmpty()) appendLine("  url = {$link}")
                    append("}")
                }
            }

            CitationStyle.RIS -> {
                val typeCode = if (container.isNotEmpty()) "JOUR" else docType.risCode
                buildString {
                    appendLine("TY  - $typeCode")
                    authors.forEach { appendLine("AU  - $it") }
                    appendLine("TI  - $cleanTitle")
                    if (container.isNotEmpty()) appendLine("JO  - $container")
                    if (volume.isNotEmpty()) appendLine("VL  - $volume")
                    if (issue.isNotEmpty()) appendLine("IS  - $issue")
                    if (pages.isNotEmpty()) {
                        val range = pages.split("-", "–")
                        appendLine("SP  - ${range[0].trim()}")
                        if (range.size > 1) appendLine("EP  - ${range[1].trim()}")
                    }
                    if (publisher.isNotEmpty()) appendLine("PB  - $publisher")
                    if (year.isNotEmpty()) appendLine("PY  - $year")
                    if (doiClean.isNotEmpty()) appendLine("DO  - $doiClean")
                    if (link.isNotEmpty()) appendLine("UR  - $link")
                    append("ER  -")
                }
            }
        }
    }

    fun exportBatch(drafts: List<CitationDraft>, style: CitationStyle): String {
        val sorted = if (style == CitationStyle.APA7 || style == CitationStyle.HARVARD || style == CitationStyle.CHICAGO || style == CitationStyle.MLA9) {
            drafts.sortedBy { d ->
                splitAuthors(d.authors).firstOrNull()?.let(::surname)?.lowercase(Locale.ROOT)
                    ?: d.title.lowercase(Locale.ROOT)
            }
        } else drafts
        return sorted.joinToString("\n\n") { formatCitation(it, style) }
    }

    fun parseNumericInput(raw: String): List<Double> {
        val tokens = raw.split(Regex("""[\s,;]+"""))
        return tokens.mapNotNull { token ->
            val cleaned = token.trim()
            if (cleaned.isEmpty()) null else cleaned.toDoubleOrNull()
        }
    }

    fun computeStats(values: List<Double>): DescriptiveStatsResult? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val n = sorted.size
        val sum = sorted.sum()
        val mean = sum / n
        val median = percentile(sorted, 0.5)
        val q1 = percentile(sorted, 0.25)
        val q3 = percentile(sorted, 0.75)
        val min = sorted.first()
        val max = sorted.last()

        val freq = linkedMapOf<Double, Int>()
        sorted.forEach { freq[it] = (freq[it] ?: 0) + 1 }
        val maxFreq = freq.values.maxOrNull() ?: 1
        val modes = if (maxFreq <= 1) emptyList() else freq.filterValues { it == maxFreq }.keys.toList()

        val sqDiffSum = sorted.sumOf { (it - mean).pow(2) }
        val popVar = sqDiffSum / n
        val popStd = sqrt(popVar)
        val sampleVar = if (n > 1) sqDiffSum / (n - 1) else null
        val sampleStd = sampleVar?.let { sqrt(it) }

        return DescriptiveStatsResult(
            count = n,
            sum = sum,
            mean = mean,
            median = median,
            modes = modes,
            min = min,
            max = max,
            range = max - min,
            q1 = q1,
            q3 = q3,
            iqr = q3 - q1,
            sampleVariance = sampleVar,
            sampleStdDev = sampleStd,
            populationStdDev = popStd,
            sortedValues = sorted
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.size == 1) return sorted[0]
        val pos = p * (sorted.size - 1)
        val lower = pos.toInt()
        val upper = (lower + 1).coerceAtMost(sorted.lastIndex)
        val fraction = pos - lower
        return sorted[lower] + fraction * (sorted[upper] - sorted[lower])
    }

    fun formatCompactNumber(value: Double, locale: Locale = Locale.US): String {
        val absVal = kotlin.math.abs(value)
        return when {
            absVal >= 1_000_000_000 -> String.format(locale, "%.2fB", value / 1_000_000_000.0)
            absVal >= 1_000_000 -> String.format(locale, "%.2fM", value / 1_000_000.0)
            absVal >= 10_000 -> String.format(locale, "%.1fK", value / 1_000.0)
            absVal >= 100 -> String.format(locale, "%.1f", value)
            else -> String.format(locale, "%.2f", value)
        }
    }

    fun formatStatNumber(value: Double, locale: Locale = Locale.US): String {
        return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1_000_000_000) {
            String.format(locale, "%.0f", value)
        } else {
            String.format(locale, "%.4f", value).trimEnd('0').trimEnd('.').trimEnd(',')
        }
    }
}
