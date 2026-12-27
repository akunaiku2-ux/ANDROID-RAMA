package id.ac.unimal.unimalone.rama

import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.AttachmentCategory
import id.ac.unimal.unimalone.domain.AttachmentTier
import id.ac.unimal.unimalone.domain.PersonName
import id.ac.unimal.unimalone.domain.QualificationLevel
import id.ac.unimal.unimalone.domain.RamaAttachment
import id.ac.unimal.unimalone.domain.RamaRecord
import java.util.Locale

object RamaNormalizer {

    private val whitespaceRegex = Regex("\\s+")
    private val spacedLettersRegex = Regex("\\b(?:[A-Za-z]\\s+){4,}[A-Za-z]\\b")
    private val nimSuffixRegex = Regex("(?i)[\\s,(/\\-]*\\bnim\\s*[:.\\-]?\\s*[0-9A-Za-z\\-]+\\)?")
    private val emailRegex = Regex("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}")
    private val yearRegex = Regex("\\b(19\\d{2}|20\\d{2})\\b")
    private val eprintIdRegex = Regex("oai::(\\d+)", RegexOption.IGNORE_CASE)
    private val docSlotRegex = Regex("/(\\d+)/[^/]+$")

    private val stopWords = setOf(
        "dan", "yang", "di", "ke", "dari", "pada", "untuk", "dengan", "dalam", "sebagai",
        "terhadap", "analisis", "pengaruh", "studi", "kasus", "berbasis", "sistem", "menggunakan",
        "penerapan", "implementasi", "the", "and", "of", "in", "to", "for", "with", "on", "at",
        "by", "from", "an", "a", "using", "based", "study", "analysis"
    )

    fun normalizeWhitespace(input: String): String {
        return input
            .replace('\uF0B0', '°')
            .replace('\u00A0', ' ')
            .replace(whitespaceRegex, " ")
            .trim()
    }

    fun normalizeTitle(rawTitle: String): Pair<String, Boolean> {
        val cleaned = normalizeWhitespace(rawTitle)
        val isOcrNoisy = detectOcrNoise(cleaned)
        val fixed = if (isOcrNoisy) {
            spacedLettersRegex.replace(cleaned) { match ->
                match.value.replace(" ", "")
            }
        } else {
            cleaned
        }
        return fixed to isOcrNoisy
    }

    fun detectOcrNoise(title: String): Boolean {
        if (title.isBlank()) return false
        if (spacedLettersRegex.containsMatchIn(title)) return true
        val tokens = title.split(" ").filter { it.isNotEmpty() }
        if (tokens.size >= 8) {
            val singleLetterRatio = tokens.count { it.length == 1 && it[0].isLetter() }.toDouble() / tokens.size
            if (singleLetterRatio >= 0.45) return true
        }
        return false
    }

    fun normalizePersonName(raw: String): PersonName {
        var display = normalizeWhitespace(raw)
        display = nimSuffixRegex.replace(display, "")
        display = emailRegex.replace(display, "")
        display = display.trim().trimEnd(',', ';', '-', '/').trim()
        // If "Last, First" format with single comma, flip cleanly for display
        if (display.count { it == ',' } == 1) {
            val parts = display.split(",").map { it.trim() }
            if (parts[0].isNotEmpty() && parts[1].isNotEmpty() && parts[0].split(" ").size <= 2) {
                // Keep readable format unless it looks like academic title suffix (e.g., "S.T., M.T.")
                val looksLikeTitle = parts[1].contains(".")
                if (!looksLikeTitle) {
                    display = "${parts[1]} ${parts[0]}"
                }
            }
        }
        return PersonName(
            raw = raw.trim(),
            display = display.ifBlank { "Tanpa Nama" }
        )
    }

    fun parseDepartment(rawDepartment: String?): Pair<String?, String?> {
        if (rawDepartment.isNullOrBlank()) return null to null
        val cleaned = normalizeWhitespace(rawDepartment)
        return if (cleaned.contains("#")) {
            val code = cleaned.substringBefore("#").trim().ifBlank { null }
            val name = cleaned.substringAfter("#")
                .replace('_', ' ')
                .replace(whitespaceRegex, " ")
                .trim()
                .ifBlank { null }
            code to name
        } else {
            null to cleaned.replace('_', ' ').trim().ifBlank { null }
        }
    }

    fun parseQualificationLevel(levelRaw: String?, nameRaw: String?): QualificationLevel {
        val combined = "${levelRaw.orEmpty()} ${nameRaw.orEmpty()}".uppercase(Locale.ROOT)
        return when {
            combined.contains("S3") || combined.contains("DOKTOR") || combined.contains("PHD") || combined.contains("PH.D") -> QualificationLevel.S3
            combined.contains("S2") || combined.contains("MAGISTER") || combined.contains("MASTER") -> QualificationLevel.S2
            combined.contains("S1") || combined.contains("SARJANA") || combined.contains("BACHELOR") -> QualificationLevel.S1
            combined.contains("D3") || combined.contains("D-3") || combined.contains("DIII") || combined.contains("DIPLOMA") -> QualificationLevel.D3
            else -> QualificationLevel.UNKNOWN
        }
    }

    fun extractYear(dateRaw: String?, issuedRaw: String?, datestampUtc: String?): Int? {
        for (candidate in listOf(issuedRaw, dateRaw, datestampUtc)) {
            if (!candidate.isNullOrBlank()) {
                val match = yearRegex.find(candidate)
                if (match != null) return match.value.toIntOrNull()
            }
        }
        return null
    }

    fun extractEprintId(oaiIdentifier: String, eprintUrl: String?): Long? {
        eprintIdRegex.find(oaiIdentifier)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { return it }
        if (!eprintUrl.isNullOrBlank()) {
            Regex("/(\\d+)/?$").find(eprintUrl.trim())?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { return it }
        }
        return null
    }

    fun classifyAttachmentCategory(fileName: String): AttachmentCategory {
        val lower = fileName.lowercase(Locale.ROOT)
        return when {
            lower.contains("cover") || lower.contains("sampul") || lower.contains("judul") || lower.contains("hal_") -> AttachmentCategory.COVER
            lower.contains("abstrak") || lower.contains("abstract") -> AttachmentCategory.ABSTRACT
            lower.contains("bab1") || lower.contains("bab_1") || lower.contains("bab-1") || lower.contains("bab i") || lower.contains("chapter1") || lower.contains("pendahuluan") -> AttachmentCategory.CHAPTER_1
            lower.contains("dapus") || lower.contains("pustaka") || lower.contains("reference") || lower.contains("biblio") -> AttachmentCategory.REFERENCES
            lower.contains("full") || lower.contains("lengkap") || lower.contains("skripsi") || lower.contains("tesis") || lower.contains("thesis") || lower.contains("disertasi") -> AttachmentCategory.FULL_TEXT
            lower.contains("panduan") || lower.contains("guide") || lower.contains("lampiran") -> AttachmentCategory.GUIDE
            else -> AttachmentCategory.OTHER
        }
    }

    fun parseAccessRights(raw: String?): AccessRights {
        val lower = raw?.lowercase(Locale.ROOT)?.trim() ?: return AccessRights.UNKNOWN
        return when {
            lower.contains("open") || lower.contains("public") || lower.contains("unrestricted") || lower.contains("publik") -> AccessRights.PUBLIC
            lower.contains("restrict") || lower.contains("closed") || lower.contains("embargo") || lower.contains("private") || lower.contains("terbatas") -> AccessRights.RESTRICTED
            else -> AccessRights.UNKNOWN
        }
    }

    fun extractDocSlot(url: String): Int? {
        return docSlotRegex.find(url)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    fun computeTier(attachments: List<RamaAttachment>): AttachmentTier {
        if (attachments.isEmpty()) return AttachmentTier.METADATA_ONLY
        val hasPublicFullPdf = attachments.any {
            it.extension.equals("pdf", ignoreCase = true) &&
                it.category == AttachmentCategory.FULL_TEXT &&
                it.accessRights == AccessRights.PUBLIC
        }
        if (hasPublicFullPdf) return AttachmentTier.FULL_PDF
        val hasAnyPublicFile = attachments.any {
            it.accessRights == AccessRights.PUBLIC && (it.extension.equals("pdf", true) || it.extension.equals("docx", true))
        }
        return if (hasAnyPublicFile) AttachmentTier.PARTIAL else AttachmentTier.METADATA_ONLY
    }

    fun aggregateAdvisorTopics(records: List<RamaRecord>, maxKeywords: Int = 12): List<Pair<String, Int>> {
        val counts = mutableMapOf<String, Int>()
        for (record in records) {
            record.subjects.forEach { subj ->
                val clean = normalizeWhitespace(subj.label).lowercase(Locale.ROOT)
                if (clean.length >= 3 && clean !in stopWords) {
                    counts[clean] = (counts[clean] ?: 0) + 2
                }
            }
            val words = record.titleClean
                .lowercase(Locale.ROOT)
                .replace(Regex("[^\\p{L}\\s]"), " ")
                .split(whitespaceRegex)
            for (word in words) {
                if (word.length >= 4 && word !in stopWords) {
                    counts[word] = (counts[word] ?: 0) + 1
                }
            }
        }
        return counts.entries
            .sortedByDescending { it.value }
            .take(maxKeywords)
            .map { it.key.replaceFirstChar { c -> c.titlecase(Locale.ROOT) } to it.value }
    }
}
