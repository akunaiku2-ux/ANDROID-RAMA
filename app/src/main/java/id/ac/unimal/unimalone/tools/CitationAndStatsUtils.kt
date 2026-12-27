package id.ac.unimal.unimalone.tools

import id.ac.unimal.unimalone.rama.RamaNormalizer
import java.util.Locale
import kotlin.math.pow
import kotlin.math.sqrt

enum class CitationStyle(val label: String) {
    APA7("APA 7"),
    IEEE("IEEE"),
    VANCOUVER("Vancouver"),
    BIBTEX("BibTeX"),
    RIS("RIS")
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

    private fun toLastInitials(name: String, withDots: Boolean = true): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return ""
        if (parts.size == 1) return parts[0]
        val last = parts.last()
        val initials = parts.dropLast(1).joinToString(if (withDots) " " else "") { p ->
            if (withDots) "${p.first().uppercaseChar()}." else p.first().uppercaseChar().toString()
        }
        return if (withDots) "$last, $initials" else "$last $initials"
    }

    private fun toInitialsLast(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return ""
        if (parts.size == 1) return parts[0]
        val last = parts.last()
        val initials = parts.dropLast(1).joinToString(" ") { "${it.first().uppercaseChar()}." }
        return "$initials $last"
    }

    fun formatCitation(draft: CitationDraft, style: CitationStyle): String {
        val authors = splitAuthors(draft.authors)
        val rawTitle = draft.title.trim()
        val cleanTitle = if (rawTitle.isNotEmpty()) RamaNormalizer.toAcademicTitleCase(rawTitle) else "Tanpa Judul"
        val year = draft.year.trim().ifBlank { "n.d." }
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
                val firstLast = authors.firstOrNull()?.trim()?.split(Regex("\\s+"))?.lastOrNull()
                    ?.lowercase(Locale.US)?.replace(Regex("[^a-z0-9]"), "")?.ifBlank { "ref" } ?: "ref"
                val keyYear = year.filter(Char::isDigit).ifBlank { "nd" }
                val key = "${firstLast}$keyYear"
                val entryType = if (container.isNotEmpty()) "article" else "misc"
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
                val typeCode = if (container.isNotEmpty()) "JOUR" else "GEN"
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

    fun formatCompactNumber(value: Double): String {
        val absVal = kotlin.math.abs(value)
        return when {
            absVal >= 1_000_000_000 -> String.format(Locale.US, "%.2fB", value / 1_000_000_000.0)
            absVal >= 1_000_000 -> String.format(Locale.US, "%.2fM", value / 1_000_000.0)
            absVal >= 10_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
            absVal >= 100 -> String.format(Locale.US, "%.1f", value)
            else -> String.format(Locale.US, "%.2f", value)
        }
    }

    fun formatStatNumber(value: Double): String {
        return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1_000_000_000) {
            String.format(Locale.US, "%.0f", value)
        } else {
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }
}
