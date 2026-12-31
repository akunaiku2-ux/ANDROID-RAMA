/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Inspektur kualitas file RIS/BibTeX yang nangkep tahun ngaco, duplikat judul, field bolong, sampai mojibake aneh, plus auditor checklist format skripsi.
 */

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import id.ac.unimal.unimalone.network.SecurityPolicyInterceptor
import id.ac.unimal.unimalone.network.readBoundedUtf8
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

/**
 * Data Doctor & Mobile Thesis Utilities Engine (100% real deterministic rules + real OpenLibrary ISBN lookup):
 * - Audit `.ris`, `.bib`, `.csv` bibliography files (missing abstract/DOI, weird years, duplicates, mojibake)
 * - Convert between RIS, BibTeX, and CSV
 * - Skripsi formatting checker (word/char/page count, Roman numeral Bab I–V audit, table/figure sequence gaps)
 * - ISBN metadata lookup via Open Library public HTTPS API (no scraping, zero API key)
 */
data class BibAuditRecord(
    val draft: CitationDraft,
    val abstractText: String = "",
    val docType: CitationDocType = CitationDocType.JOURNAL
)

data class DataDoctorIssue(
    val severity: String, // KRITIS | PERINGATAN | INFO
    val category: String,
    val message: String
)

data class DataDoctorReport(
    val formatDetected: String,
    val totalRecords: Int,
    val missingDoiCount: Int,
    val missingAbstractCount: Int,
    val duplicateCount: Int,
    val weirdYearCount: Int,
    val mojibakeCount: Int,
    val healthScore: Int, // 0..100
    val issues: List<DataDoctorIssue>,
    val records: List<BibAuditRecord>
)

data class SkripsiFormatAudit(
    val wordCount: Int,
    val charCountNoSpaces: Int,
    val charCountWithSpaces: Int,
    val estimatedPagesDoubleSpaced: Int,
    val babHeadingsFound: List<String>,
    val babIssues: List<String>,
    val tableNumbers: List<Int>,
    val tableIssues: List<String>,
    val figureNumbers: List<Int>,
    val figureIssues: List<String>
)

data class SkripsiChecklistItem(
    val id: String,
    val chapter: String,
    val label: String
)

object DataDoctorEngine {

    private const val MAX_RESPONSE_BYTES = 4L * 1024L * 1024L

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor(SecurityPolicyInterceptor({ false }, { _, _, _ -> }))
        .build()

    val defaultSkripsiChecklist: List<SkripsiChecklistItem> = listOf(
        SkripsiChecklistItem("b1_latar", "Bab I", "Latar belakang didukung data & fenomena terbaru"),
        SkripsiChecklistItem("b1_rumusan", "Bab I", "Rumusan masalah selaras dengan tujuan & manfaat"),
        SkripsiChecklistItem("b1_batasan", "Bab I", "Batasan masalah dan ruang lingkup sudah tegas"),
        SkripsiChecklistItem("b2_teori", "Bab II", "Landasan teori & penelitian terdahulu relevan (5–10 thn)"),
        SkripsiChecklistItem("b2_kerangka", "Bab II", "Kerangka pemikiran & hipotesis (bila kuantitatif)"),
        SkripsiChecklistItem("b3_desain", "Bab III", "Desain penelitian, lokasi, dan waktu dijelaskan"),
        SkripsiChecklistItem("b3_sampel", "Bab III", "Populasi, rumus sampel & teknik sampling tervalidasi"),
        SkripsiChecklistItem("b3_instrumen", "Bab III", "Uji validitas/reliabilitas atau keabsahan data siap"),
        SkripsiChecklistItem("b4_hasil", "Bab IV", "Seluruh tabel/gambar bernomor urut & dirujuk di teks"),
        SkripsiChecklistItem("b4_bahas", "Bab IV", "Pembahasan dibandingkan dengan teori & studi terdahulu"),
        SkripsiChecklistItem("b5_simpulan", "Bab V", "Kesimpulan menjawab rumusan masalah secara ringkas"),
        SkripsiChecklistItem("b5_saran", "Bab V", "Saran akademis & praktis spesifik, daftar pustaka cocok")
    )

    private val mojibakeRegex = Regex("(Ã©|Ã¨|Ã¡|Ã³|Ã¼|Ã±|â€™|â€œ|â€“|â€”|\uFFFD)")

    fun parseBibRecords(rawText: String): Pair<String, List<BibAuditRecord>> {
        val text = rawText.trim()
        if (text.isEmpty()) return "KOSONG" to emptyList()
        return when {
            text.contains(Regex("^TY\\s+-", RegexOption.MULTILINE)) -> "RIS" to parseRis(text)
            text.contains(Regex("@\\w+\\s*\\{")) -> "BibTeX" to parseBibTeX(text)
            else -> "CSV" to parseCsvToDrafts(text)
        }
    }

    fun auditBibliography(rawText: String): DataDoctorReport {
        val (format, records) = parseBibRecords(rawText)
        if (records.isEmpty()) {
            return DataDoctorReport(
                formatDetected = format,
                totalRecords = 0,
                missingDoiCount = 0,
                missingAbstractCount = 0,
                duplicateCount = 0,
                weirdYearCount = 0,
                mojibakeCount = 0,
                healthScore = 0,
                issues = listOf(DataDoctorIssue("KRITIS", "Input", "Tidak ditemukan entri RIS, BibTeX, atau CSV yang valid.")),
                records = emptyList()
            )
        }

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        var missingDoi = 0
        var missingAbs = 0
        var weirdYear = 0
        var mojibake = 0
        val seenKeys = mutableSetOf<String>()
        var dupCount = 0
        val issues = mutableListOf<DataDoctorIssue>()

        records.forEachIndexed { idx, rec ->
            val r = rec.draft
            if (r.doi.isBlank()) missingDoi++
            if (rec.abstractText.isBlank()) missingAbs++
            val yr = r.year.trim().toIntOrNull()
            if (yr == null || yr < 1900 || yr > currentYear + 1) {
                weirdYear++
                issues.add(DataDoctorIssue("PERINGATAN", "Tahun", "Entri #${idx + 1} (${r.title.take(36)}): tahun \"${r.year}\" tidak lazim."))
            }
            val joined = "${r.title} ${r.authors} ${r.container}"
            if (mojibakeRegex.containsMatchIn(joined)) {
                mojibake++
                issues.add(DataDoctorIssue("PERINGATAN", "Encoding", "Entri #${idx + 1} mengandung karakter rusak (mojibake)."))
            }
            val dedupKey = r.doi.lowercase(Locale.ROOT).trim().takeIf { it.isNotBlank() }
                ?: r.title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "").take(60)
            if (!seenKeys.add(dedupKey)) {
                dupCount++
                issues.add(DataDoctorIssue("KRITIS", "Duplikat", "Entri #${idx + 1} duplikat dengan entri sebelumnya: ${r.title.take(40)}"))
            }
        }

        if (missingDoi > 0) {
            val pct = (missingDoi * 100) / records.size
            issues.add(DataDoctorIssue(if (pct > 50) "PERINGATAN" else "INFO", "DOI", "$missingDoi dari ${records.size} entri ($pct%) belum memiliki DOI."))
        }
        if (missingAbs > 0) {
            val pct = (missingAbs * 100) / records.size
            issues.add(DataDoctorIssue("INFO", "Abstrak", "$missingAbs dari ${records.size} entri ($pct%) tidak memiliki abstrak."))
        }

        val penalty = (dupCount * 10) + (weirdYear * 6) + (mojibake * 6) +
            ((missingDoi * 20) / records.size) + ((missingAbs * 10) / records.size)
        val score = (100 - penalty).coerceIn(0, 100)

        return DataDoctorReport(
            formatDetected = format,
            totalRecords = records.size,
            missingDoiCount = missingDoi,
            missingAbstractCount = missingAbs,
            duplicateCount = dupCount,
            weirdYearCount = weirdYear,
            mojibakeCount = mojibake,
            healthScore = score,
            issues = issues.take(40),
            records = records
        )
    }

    /**
     * Convert parsed bibliography records to RIS, BibTeX, or CSV.
     */
    fun convertRecords(records: List<BibAuditRecord>, target: String): String {
        return when (target.uppercase(Locale.ROOT)) {
            "RIS" -> records.joinToString("\n\n") { CitationAndStatsUtils.formatCitation(it.draft, CitationStyle.RIS) }
            "BIBTEX", "BIB" -> records.joinToString("\n\n") { CitationAndStatsUtils.formatCitation(it.draft, CitationStyle.BIBTEX) }
            "CSV" -> buildString {
                appendLine("title,authors,year,journal,volume,issue,pages,doi,publisher,abstract")
                records.forEach { rec ->
                    val r = rec.draft
                    val cols = listOf(r.title, r.authors, r.year, r.container, r.volume, r.issue, r.pages, r.doi, r.publisher, rec.abstractText)
                        .map { "\"${it.replace("\"", "\"\"")}\"" }
                    appendLine(cols.joinToString(","))
                }
            }.trimEnd()
            else -> records.joinToString("\n\n") { CitationAndStatsUtils.formatCitation(it.draft, CitationStyle.APA7) }
        }
    }

    /**
     * Audit Indonesian Skripsi formatting (word/page counts, Roman numeral Bab I-V, Table & Figure numbering).
     */
    fun auditSkripsiText(rawText: String): SkripsiFormatAudit {
        val text = rawText.trim()
        val words = if (text.isBlank()) 0 else text.split(Regex("\\s+")).count { it.isNotBlank() }
        val charsWith = text.length
        val charsNo = text.count { !it.isWhitespace() }
        val pages = if (words == 0) 0 else ceil(words / 260.0).toInt()

        val babRegex = Regex("(?i)\\bBAB\\s+([IVX0-9]+)\\b")
        val babMatches = babRegex.findAll(text).map { "BAB " + it.groupValues[1].uppercase(Locale.ROOT) }.distinct().toList()
        val babIssues = mutableListOf<String>()
        babMatches.forEach { b ->
            val token = b.removePrefix("BAB ").trim()
            if (token.all { it.isDigit() }) {
                babIssues.add("Gunakan angka Romawi pada \"$b\" (mis. BAB I, BAB II, BAB III).")
            }
        }

        val tabelRegex = Regex("(?i)\\bTabel\\s+(\\d+(?:\\.\\d+)?)")
        val tableNums = tabelRegex.findAll(text)
            .mapNotNull { it.groupValues[1].substringAfter('.').toIntOrNull() }
            .distinct()
            .sorted()
            .toList()
        val tableIssues = detectSequenceGaps("Tabel", tableNums)

        val gambarRegex = Regex("(?i)\\bGambar\\s+(\\d+(?:\\.\\d+)?)")
        val figNums = gambarRegex.findAll(text)
            .mapNotNull { it.groupValues[1].substringAfter('.').toIntOrNull() }
            .distinct()
            .sorted()
            .toList()
        val figIssues = detectSequenceGaps("Gambar", figNums)

        return SkripsiFormatAudit(
            wordCount = words,
            charCountNoSpaces = charsNo,
            charCountWithSpaces = charsWith,
            estimatedPagesDoubleSpaced = pages,
            babHeadingsFound = babMatches,
            babIssues = babIssues,
            tableNumbers = tableNums,
            tableIssues = tableIssues,
            figureNumbers = figNums,
            figureIssues = figIssues
        )
    }

    /**
     * Real Open Library ISBN lookup (public HTTPS API, zero API key, zero scraping).
     */
    suspend fun lookupIsbn(rawIsbn: String): Result<CitationDraft> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = rawIsbn.replace(Regex("[^0-9Xx]"), "").uppercase(Locale.ROOT)
            require(clean.length == 10 || clean.length == 13) { "ISBN harus 10 atau 13 digit." }
            val url = "https://openlibrary.org/api/books?bibkeys=ISBN:$clean&format=json&jscmd=data"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "UnimalOne-AcademicApp/1.1")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Open Library HTTP ${resp.code}.")
                val body = resp.body?.readBoundedUtf8(MAX_RESPONSE_BYTES).orEmpty()
                val root = JSONObject(body)
                val entry = root.optJSONObject("ISBN:$clean")
                    ?: error("Buku dengan ISBN $clean tidak ditemukan di Open Library.")
                val title = entry.optString("title").ifBlank { error("Judul buku kosong.") }
                val authArr = entry.optJSONArray("authors")
                val authors = buildList {
                    if (authArr != null) {
                        for (i in 0 until authArr.length()) {
                            authArr.getJSONObject(i).optString("name").takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                    }
                }.joinToString("; ").ifBlank { "Anonim" }
                val pubArr = entry.optJSONArray("publishers")
                val publisher = if (pubArr != null && pubArr.length() > 0) {
                    pubArr.getJSONObject(0).optString("name")
                } else ""
                val publishDate = entry.optString("publish_date")
                val year = Regex("(19|20)\\d{2}").find(publishDate)?.value.orEmpty()
                CitationDraft(
                    title = title,
                    authors = authors,
                    year = year,
                    publisher = publisher,
                    url = entry.optString("url")
                )
            }
        }
    }

    private fun detectSequenceGaps(label: String, nums: List<Int>): List<String> {
        if (nums.size < 2) return emptyList()
        val issues = mutableListOf<String>()
        for (i in 1 until nums.size) {
            if (nums[i] > nums[i - 1] + 1) {
                issues.add("Urutan $label melompat dari ${nums[i - 1]} ke ${nums[i]}.")
            }
        }
        return issues
    }

    private fun parseRis(text: String): List<BibAuditRecord> {
        val out = mutableListOf<BibAuditRecord>()
        val blocks = text.split(Regex("ER\\s+-.*"))
        blocks.forEach { block ->
            if (!block.contains(Regex("TY\\s+-"))) return@forEach
            val authors = mutableListOf<String>()
            var title = ""; var year = ""; var journal = ""; var doi = ""; var abs = ""
            var vol = ""; var iss = ""; var pages = ""; var pub = ""
            block.lineSequence().forEach { line ->
                if (line.length >= 6 && line[2] == ' ' && line[3] == ' ' && line[4] == '-') {
                    val tag = line.substring(0, 2)
                    val v = line.substring(5).trim()
                    when (tag) {
                        "TI", "T1" -> if (title.isBlank()) title = v
                        "AU", "A1" -> if (v.isNotBlank()) authors.add(v)
                        "PY", "Y1" -> if (year.isBlank()) year = v.take(4)
                        "JO", "JF", "T2" -> if (journal.isBlank()) journal = v
                        "DO" -> doi = v
                        "AB", "N2" -> abs = v
                        "VL" -> vol = v
                        "IS" -> iss = v
                        "SP" -> pages = v
                        "EP" -> if (pages.isNotBlank() && v.isNotBlank()) pages = "$pages-$v"
                        "PB" -> pub = v
                    }
                }
            }
            if (title.isNotBlank()) {
                out.add(
                    BibAuditRecord(
                        draft = CitationDraft(
                            title = title,
                            authors = authors.joinToString("; "),
                            year = year,
                            container = journal,
                            volume = vol,
                            issue = iss,
                            pages = pages,
                            publisher = pub,
                            doi = doi
                        ),
                        abstractText = abs
                    )
                )
            }
        }
        return out
    }

    private fun parseBibTeX(text: String): List<BibAuditRecord> {
        val out = mutableListOf<BibAuditRecord>()
        val entries = text.split(Regex("(?=@\\w+\\s*\\{)"))
        val fieldRegex = Regex("(\\w+)\\s*=\\s*[{\"]([^}\"]*)[}\"]", RegexOption.DOT_MATCHES_ALL)
        entries.forEach { raw ->
            if (!raw.trimStart().startsWith("@")) return@forEach
            val map = mutableMapOf<String, String>()
            fieldRegex.findAll(raw).forEach { m ->
                map[m.groupValues[1].lowercase(Locale.ROOT)] = m.groupValues[2].trim().replace(Regex("\\s+"), " ")
            }
            val title = map["title"].orEmpty()
            if (title.isNotBlank()) {
                out.add(
                    BibAuditRecord(
                        draft = CitationDraft(
                            title = title,
                            authors = map["author"].orEmpty().replace(" and ", "; "),
                            year = map["year"].orEmpty().take(4),
                            container = map["journal"] ?: map["booktitle"].orEmpty(),
                            volume = map["volume"].orEmpty(),
                            issue = map["number"].orEmpty(),
                            pages = map["pages"].orEmpty(),
                            publisher = map["publisher"].orEmpty(),
                            doi = map["doi"].orEmpty()
                        ),
                        abstractText = map["abstract"].orEmpty()
                    )
                )
            }
        }
        return out
    }

    private fun parseCsvToDrafts(text: String): List<BibAuditRecord> {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
        if (lines.size < 2) return emptyList()
        val delim = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        val headers = splitCsvLine(lines.first(), delim).map { it.lowercase(Locale.ROOT).trim() }
        val idxTitle = headers.indexOfFirst { it.contains("title") || it.contains("judul") }
        if (idxTitle < 0) return emptyList()
        val idxAuth = headers.indexOfFirst { it.contains("author") || it.contains("penulis") }
        val idxYear = headers.indexOfFirst { it.contains("year") || it.contains("tahun") }
        val idxJournal = headers.indexOfFirst { it.contains("journal") || it.contains("source") || it.contains("venue") }
        val idxDoi = headers.indexOfFirst { it.contains("doi") }
        val idxAbs = headers.indexOfFirst { it.contains("abstract") || it.contains("abstrak") }
        return lines.drop(1).mapNotNull { line ->
            val cols = splitCsvLine(line, delim)
            val title = cols.getOrNull(idxTitle)?.trim().orEmpty()
            if (title.isBlank()) null else BibAuditRecord(
                draft = CitationDraft(
                    title = title,
                    authors = cols.getOrNull(idxAuth)?.trim().orEmpty(),
                    year = cols.getOrNull(idxYear)?.trim()?.take(4).orEmpty(),
                    container = cols.getOrNull(idxJournal)?.trim().orEmpty(),
                    doi = cols.getOrNull(idxDoi)?.trim().orEmpty()
                ),
                abstractText = cols.getOrNull(idxAbs)?.trim().orEmpty()
            )
        }
    }

    private fun splitCsvLine(line: String, delim: Char): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuote = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuote && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                ch == '"' -> inQuote = !inQuote
                ch == delim && !inQuote -> { out.add(sb.toString()); sb.clear() }
                else -> sb.append(ch)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }
}
