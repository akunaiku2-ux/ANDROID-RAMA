/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Tukang rapi-rapi metadata RAMA dari format nama penulis, tahun, subjek, sampai klasifikasi akses biar hasil OAI dan web index seragam.
 */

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

    private val lowercaseMinorWords = setOf(
        // Indonesian conjunctions, prepositions, articles
        "dan", "atau", "di", "ke", "dari", "pada", "dengan", "untuk", "yang",
        "terhadap", "oleh", "secara", "dalam", "sebagai", "antara", "tentang",
        "atas", "bagi", "guna", "melalui", "maupun", "serta", "tanpa", "hingga",
        "sampai", "setelah", "sebelum", "karena", "namun", "tetapi", "yakni",
        "yaitu", "agar", "supaya", "jika", "bila", "bahwa", "pun", "per",
        // English conjunctions, prepositions, articles
        "a", "an", "the", "and", "or", "but", "nor", "of", "in", "on", "at",
        "to", "for", "with", "by", "from", "as", "into", "via", "vs", "vs.",
        "over", "under", "between", "through", "about", "after", "before"
    )

    private val knownAcronyms = setOf(
        "AI", "ML", "DL", "IOT", "IIOT", "CNN", "RNN", "LSTM", "GRU", "SVM",
        "KNN", "NLP", "OCR", "API", "REST", "JSON", "XML", "HTML", "CSS", "PHP",
        "SQL", "MYSQL", "NOSQL", "PDF", "DOCX", "CSV", "RIS", "GPS", "GIS",
        "RFID", "NFC", "QR", "UI", "UX", "LED", "LCD", "PCB", "PLTS", "PLTB",
        "PLTA", "PLTMH", "PWM", "PID", "SMS", "HTTP", "HTTPS", "URL", "LAN",
        "WAN", "VPN", "DNS", "SSL", "TLS", "RSA", "AES", "SHA", "RAM", "ROM",
        "CPU", "GPU", "FPS", "USB", "RGB", "HSV", "CNN", "YOLO", "AHP", "SAW",
        "TOPSIS", "MOORA", "WP", "MFEP", "SPK", "DSS", "ERP", "CRM", "POS",
        "MIS", "SIM", "SIA", "KRS", "KHS", "IPK", "IPS", "SKS", "KKN", "PKM",
        "UKM", "UMKM", "BUMN", "BUMD", "BUMG", "BPJS", "RSUD", "RSU", "PUSKESMAS",
        "COVID", "WHO", "PBB", "BMKG", "BPBD", "BPS", "PLN", "PDAM", "PT", "CV",
        "UD", "SD", "SDN", "SMP", "SMA", "SMK", "SMAN", "MAN", "MIN", "MTS",
        "UNIMAL", "NAD", "ROI", "ROE", "ROA", "DER", "NPM", "EPS", "PER", "PBV",
        "GDP", "PDRB", "IHK", "IPM", "CSR", "GCG", "SDM", "SOP", "KPI", "SWOT",
        "DMAIC", "FMEA", "OEE", "EOQ", "MRP", "JIT", "SNI", "ISO", "WHO", "DNA",
        "RNA", "HIV", "TB", "TBC", "DBD", "ISPA", "PCR", "ELISA", "BOD", "COD",
        "TSS", "TDS", "DO", "PH", "NPK", "CBR", "UCS", "SPT", "ABT", "RAB",
        "BIM", "CAD", "GIS", "SAR", "UAV", "2D", "3D", "4G", "5G", "AC", "DC",
        "IT", "ICT", "HR", "PR", "QA", "QC", "K3", "APD", "P3K", "CCTV", "ATM"
    )

    private val properNouns = mapOf(
        "unimal" to "Unimal",
        "malikussaleh" to "Malikussaleh",
        "lhokseumawe" to "Lhokseumawe",
        "aceh" to "Aceh",
        "indonesia" to "Indonesia",
        "sumatera" to "Sumatera",
        "sumatra" to "Sumatra",
        "bireuen" to "Bireuen",
        "pidie" to "Pidie",
        "langsa" to "Langsa",
        "banda" to "Banda",
        "medan" to "Medan",
        "jakarta" to "Jakarta",
        "jawa" to "Jawa",
        "malaysia" to "Malaysia",
        "islam" to "Islam",
        "syariah" to "Syariah",
        "android" to "Android",
        "ios" to "iOS",
        "firebase" to "Firebase",
        "flutter" to "Flutter",
        "kotlin" to "Kotlin",
        "laravel" to "Laravel",
        "python" to "Python",
        "javascript" to "JavaScript",
        "arduino" to "Arduino",
        "esp32" to "ESP32",
        "esp8266" to "ESP8266",
        "stm32" to "STM32",
        "mikrotik" to "MikroTik",
        "whatsapp" to "WhatsApp",
        "youtube" to "YouTube",
        "tiktok" to "TikTok",
        "instagram" to "Instagram",
        "facebook" to "Facebook",
        "google" to "Google",
        "matlab" to "MATLAB",
        "spss" to "SPSS",
        "smartpls" to "SmartPLS",
        "eviews" to "EViews",
        "autocad" to "AutoCAD",
        "arcgis" to "ArcGIS",
        "qgis" to "QGIS",
        "word" to "Word",
        "excel" to "Excel",
        "iot" to "IoT",
        "covid-19" to "COVID-19",
        "ph" to "pH"
    )

    private val romanNumeralRegex = Regex("^(?:I|II|III|IV|V|VI|VII|VIII|IX|X|XI|XII)$", RegexOption.IGNORE_CASE)
    private val dottedAbbrevRegex = Regex("^(?:[A-Za-z]\\.){2,}$")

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

    /**
     * Formats raw RAMA repository titles (frequently ALL CAPS) into natural
     * academic title case: capitalizes principal words, keeps Indonesian and
     * English conjunctions/prepositions lowercase unless at the start of the
     * title or right after a subtitle separator (`:`, `-`, `—`, `(`, `"`),
     * and preserves technical acronyms & proper nouns.
     */
    fun toAcademicTitleCase(raw: String): String {
        val cleaned = normalizeWhitespace(raw)
        if (cleaned.isEmpty()) return ""

        val letters = cleaned.filter { it.isLetter() }
        val upperRatio = if (letters.isEmpty()) 0.0 else letters.count { it.isUpperCase() }.toDouble() / letters.length
        val lowerRatio = if (letters.isEmpty()) 0.0 else letters.count { it.isLowerCase() }.toDouble() / letters.length

        // Re-case aggressively when ALL-CAPS or all-lowercase; for mixed-case titles only fix minor-word casing subtly.
        val shouldRecaseAll = upperRatio >= 0.72 || lowerRatio >= 0.96

        val tokens = cleaned.split(" ")
        val out = ArrayList<String>(tokens.size)
        var capitalizeNext = true

        tokens.forEachIndexed { idx, token ->
            if (token.isEmpty()) return@forEachIndexed
            val formatted = formatAcademicToken(token, forceCapitalize = capitalizeNext, isLast = idx == tokens.lastIndex, recaseAll = shouldRecaseAll)
            out.add(formatted)

            capitalizeNext = token.endsWith(":") ||
                token.endsWith(";") ||
                token.endsWith("?") ||
                token.endsWith("!") ||
                token.endsWith(".") && !dottedAbbrevRegex.matches(token) ||
                token == "-" || token == "–" || token == "—" || token == "/"
        }
        return out.joinToString(" ")
    }

    private fun formatAcademicToken(
        token: String,
        forceCapitalize: Boolean,
        isLast: Boolean,
        recaseAll: Boolean
    ): String {
        val prefix = token.takeWhile { it in "(\"'[“‘" }
        val suffix = token.takeLastWhile { it in ")\"',.;:!?]”’" }
        val coreStart = prefix.length
        val coreEnd = (token.length - suffix.length).coerceAtLeast(coreStart)
        val core = token.substring(coreStart, coreEnd)
        if (core.isEmpty()) return token

        val forceCap = forceCapitalize || prefix.any { it in "(\"[“‘" }

        // Handle hyphenated words (e.g. "ALAT-ALAT", "COVID-19", "E-COMMERCE", "SISTEM-INFORMASI")
        val lowerWhole = core.lowercase(Locale.ROOT)
        properNouns[lowerWhole]?.let { return "$prefix$it$suffix" }

        if (core.contains("-") && !core.equals("covid-19", ignoreCase = true)) {
            val parts = core.split("-")
            val rebuilt = parts.mapIndexed { i, part ->
                if (part.isEmpty()) "" else formatCoreWord(
                    part,
                    forceCap = forceCap || i == 0,
                    allowLowerMinor = i > 0 && !isLast,
                    recaseAll = recaseAll
                )
            }.joinToString("-")
            return "$prefix$rebuilt$suffix"
        }

        val formattedCore = formatCoreWord(
            core,
            forceCap = forceCap,
            allowLowerMinor = !forceCap && !isLast,
            recaseAll = recaseAll
        )
        return "$prefix$formattedCore$suffix"
    }

    private fun formatCoreWord(
        word: String,
        forceCap: Boolean,
        allowLowerMinor: Boolean,
        recaseAll: Boolean
    ): String {
        val lower = word.lowercase(Locale.ROOT)
        val upper = word.uppercase(Locale.ROOT)

        properNouns[lower]?.let { return it }
        if (dottedAbbrevRegex.matches(word)) return word.uppercase(Locale.ROOT)
        if (upper in knownAcronyms) return upper
        if (word.any { it.isDigit() } && word.length <= 6 && word.any { it.isLetter() }) return upper
        if (romanNumeralRegex.matches(word) && (word.length > 1 || forceCap)) return upper

        if (allowLowerMinor && lower in lowercaseMinorWords) {
            return lower
        }

        if (!recaseAll) {
            // Preserve intentional mixed casing like "JavaScript", "iOS", "ePrints"
            val hasMixedCase = word.any { it.isUpperCase() } && word.any { it.isLowerCase() }
            if (hasMixedCase) return word
            // Keep short ALL-CAPS abbreviations likely intentional (2–4 letters)
            if (word.length in 2..4 && word.all { it.isUpperCase() }) return word
            if (forceCap) return word.replaceFirstChar { it.titlecase(Locale.ROOT) }
            return lower.replaceFirstChar { it.titlecase(Locale.ROOT) }
        }

        return lower.replaceFirstChar { it.titlecase(Locale.ROOT) }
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
