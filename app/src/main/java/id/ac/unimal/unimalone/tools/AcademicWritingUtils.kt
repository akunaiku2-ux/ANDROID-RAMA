/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Mesin pencarian konkordansi KWIC dan penyelarasan glosarium dwibahasa ID/EN buat ngecek konsistensi istilah di abstrak atau Bab II.
 */

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class KwicMatch(
    val index: Int,
    val leftContext: String,
    val keyword: String,
    val rightContext: String
)

data class GlossaryEntry(
    val idTerm: String,
    val enTerm: String,
    val field: String,
    val note: String
)

/**
 * Deterministic academic writing helpers: KWIC concordance, ID<->EN terminology glossary,
 * academic phrase polish checks (rule-based, zero LLM), and deterministic Auto-Caption/Methods text.
 */
object AcademicWritingUtils {

    val glossaryEntries: List<GlossaryEntry> = listOf(
        GlossaryEntry("tinjauan pustaka", "literature review", "Metodologi", "Sintesis penelitian terdahulu yang relevan."),
        GlossaryEntry("kebaruan penelitian", "research novelty", "Metodologi", "Kontribusi baru dibandingkan studi sebelumnya."),
        GlossaryEntry("celah penelitian", "research gap", "Metodologi", "Pertanyaan/aspek yang belum terjawab literatur."),
        GlossaryEntry("kerangka konseptual", "conceptual framework", "Metodologi", "Bagan hubungan antarvariabel penelitian."),
        GlossaryEntry("variabel terikat", "dependent variable", "Kuantitatif", "Variabel yang dipengaruhi variabel bebas (Y)."),
        GlossaryEntry("variabel bebas", "independent variable", "Kuantitatif", "Variabel prediktor atau penjelas (X)."),
        GlossaryEntry("variabel mediasi", "mediating variable", "Kuantitatif", "Variabel perantara pengaruh tidak langsung."),
        GlossaryEntry("variabel moderasi", "moderating variable", "Kuantitatif", "Variabel yang memperkuat/memperlemah hubungan."),
        GlossaryEntry("simpangan baku", "standard deviation", "Statistik", "Ukuran sebaran data di sekitar nilai rata-rata."),
        GlossaryEntry("selang kepercayaan", "confidence interval", "Statistik", "Rentang estimasi parameter populasi (mis. 95% CI)."),
        GlossaryEntry("ukuran efek", "effect size", "Statistik", "Besarnya pengaruh praktis (d, r, η², f²)."),
        GlossaryEntry("daya statistik", "statistical power", "Statistik", "Peluang menolak H0 ketika H1 benar (1 − β)."),
        GlossaryEntry("multikolinearitas", "multicollinearity", "Statistik", "Korelasi tinggi antarvariabel bebas (cek VIF)."),
        GlossaryEntry("heteroskedastisitas", "heteroscedasticity", "Statistik", "Variansi galat tidak konstan sepanjang prediksi."),
        GlossaryEntry("uji normalitas", "normality test", "Statistik", "Pengujian sebaran normal (Shapiro-Wilk / KS)."),
        GlossaryEntry("kejenuhan data", "data saturation", "Kualitatif", "Kondisi tidak munculnya tema baru dari informan."),
        GlossaryEntry("triangulasi", "triangulation", "Kualitatif", "Verifikasi temuan lewat ragam sumber/metode."),
        GlossaryEntry("kode tematik", "thematic code", "Kualitatif", "Label ringkas bagi segmen makna dalam transkrip."),
        GlossaryEntry("penelaahan sejawat", "peer review", "Publikasi", "Evaluasi naskah oleh pakar sejawat sebelum terbit."),
        GlossaryEntry("akses terbuka", "open access", "Publikasi", "Artikel yang dapat dibaca legal tanpa biaya langganan."),
        GlossaryEntry("pencabutan artikel", "retraction", "Publikasi", "Pencabutan resmi artikel akibat cacat/pelanggaran etik.")
    )

    private val informalChecks: List<Pair<Regex, String>> = listOf(
        Regex("\\bgak\\b|\\bnggak\\b|\\btak\\b", RegexOption.IGNORE_CASE) to "Gunakan \"tidak\" dalam kalimat formal akademik.",
        Regex("\\byg\\b", RegexOption.IGNORE_CASE) to "Tulis lengkap \"yang\" (hindari singkatan).",
        Regex("\\bdgn\\b", RegexOption.IGNORE_CASE) to "Tulis lengkap \"dengan\".",
        Regex("\\bdlm\\b", RegexOption.IGNORE_CASE) to "Tulis lengkap \"dalam\".",
        Regex("\\bsangat\\s+sangat\\b", RegexOption.IGNORE_CASE) to "Hindari pengulangan kata penguat ganda.",
        Regex("\\bdi\\s+mana\\b", RegexOption.IGNORE_CASE) to "Hindari menerjemahkan \"where\" mentah menjadi \"di mana\" di tengah kalimat.",
        Regex("\\bdimana\\b", RegexOption.IGNORE_CASE) to "Gunakan \"yang\", \"saat\", atau \"ketika\" sesuai struktur baku PUEBI/EYD V.",
        Regex("\\bmenurut\\s+saya\\b|\\bsaya\\s+rasa\\b", RegexOption.IGNORE_CASE) to "Gunakan sudut pandang objektif (\"hasil menunjukkan\", \"penulis berpendapat\").",
        Regex("\\bsangat\\s+signifikan\\b", RegexOption.IGNORE_CASE) to "Sebutkan nilai p atau ukuran efek secara konkret daripada \"sangat signifikan\"."
    )

    fun analyzeAcademicStyle(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        val findings = mutableListOf<String>()
        informalChecks.forEach { (regex, tip) ->
            if (regex.containsMatchIn(text)) findings.add(tip)
        }
        val sentences = text.split(Regex("[.!?]+")).map { it.trim() }.filter { it.isNotEmpty() }
        val longCount = sentences.count { it.split(Regex("\\s+")).size > 38 }
        if (longCount > 0) {
            findings.add("Ada $longCount kalimat panjang (> 38 kata). Pertimbangkan memecahnya agar mudah dibaca.")
        }
        val passiveRatio = if (sentences.isEmpty()) 0.0 else {
            sentences.count { Regex("\\bdi[a-z]{3,}\\b").containsMatchIn(it) }.toDouble() / sentences.size
        }
        if (sentences.size >= 3 && passiveRatio > 0.85) {
            findings.add("Proporsi kalimat pasif sangat tinggi; selingi dengan kalimat aktif bila sesuai.")
        }
        return findings
    }

    /**
     * Local Key-Word-In-Context (KWIC) concordance extractor with +/- windowSize words.
     */
    fun buildKwic(text: String, keyword: String, windowSize: Int = 5): List<KwicMatch> {
        val kw = keyword.trim()
        if (text.isBlank() || kw.isEmpty()) return emptyList()
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val kwLower = kw.lowercase(Locale.ROOT)
        val matches = mutableListOf<KwicMatch>()
        words.forEachIndexed { idx, w ->
            val stripped = w.trim('.', ',', ';', ':', '!', '?', '"', '\'', '(', ')', '[', ']').lowercase(Locale.ROOT)
            if (stripped == kwLower || stripped.contains(kwLower)) {
                val leftStart = (idx - windowSize).coerceAtLeast(0)
                val rightEnd = (idx + windowSize + 1).coerceAtMost(words.size)
                val left = words.subList(leftStart, idx).joinToString(" ")
                val right = words.subList((idx + 1).coerceAtMost(words.size), rightEnd).joinToString(" ")
                matches.add(KwicMatch(index = idx + 1, leftContext = left, keyword = w, rightContext = right))
            }
        }
        return matches
    }

    fun generateAutoCaption(
        figureNumber: String,
        title: String,
        sourceName: String,
        testOrMethod: String,
        sampleSizeN: String,
        seed: String = "",
        english: Boolean = false
    ): Triple<String, String, String> {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val num = figureNumber.trim().ifBlank { "1" }
        val cleanTitle = title.trim().ifBlank { if (english) "Untitled figure" else "Gambar tanpa judul" }
        val cleanSrc = sourceName.trim().ifBlank { if (english) "Primary research data" else "Data penelitian primer" }
        val cleanN = sampleSizeN.trim()
        val cleanMethod = testOrMethod.trim()

        val caption = if (english) {
            buildString {
                append("Figure $num. $cleanTitle.")
                if (cleanN.isNotEmpty()) append(" Sample size: n = $cleanN.")
                if (cleanMethod.isNotEmpty()) append(" Method: $cleanMethod.")
                append(" Source: $cleanSrc (accessed $dateStr).")
            }
        } else {
            buildString {
                append("Gambar $num. $cleanTitle.")
                if (cleanN.isNotEmpty()) append(" Jumlah sampel: n = $cleanN.")
                if (cleanMethod.isNotEmpty()) append(" Metode: $cleanMethod.")
                append(" Sumber: $cleanSrc (diakses $dateStr).")
            }
        }

        val altText = if (english) {
            "Chart titled '$cleanTitle' generated using ${cleanMethod.ifBlank { "standard statistical plotting" }}" +
                (if (cleanN.isNotEmpty()) " from n = $cleanN observations" else "") +
                ", sourced from $cleanSrc."
        } else {
            "Grafik berjudul '$cleanTitle' yang disusun dengan ${cleanMethod.ifBlank { "visualisasi statistik standar" }}" +
                (if (cleanN.isNotEmpty()) " dari n = $cleanN observasi" else "") +
                ", bersumber dari $cleanSrc."
        }

        val methodsParagraph = if (english) {
            buildString {
                append("Data were obtained from $cleanSrc (accessed on $dateStr)")
                if (cleanN.isNotEmpty()) append(" comprising n = $cleanN observations")
                append(". Analysis was conducted using ${cleanMethod.ifBlank { "descriptive and inferential statistical procedures" }}")
                if (seed.isNotBlank()) append(" with a reproducible random seed of ${seed.trim()}")
                append(". Visual outputs were exported in publication-grade vector format adhering to standard journal column widths and colorblind-safe palettes.")
            }
        } else {
            buildString {
                append("Data diperoleh dari $cleanSrc (diakses pada $dateStr)")
                if (cleanN.isNotEmpty()) append(" dengan ukuran sampel n = $cleanN observasi")
                append(". Analisis dilakukan menggunakan ${cleanMethod.ifBlank { "prosedur statistik deskriptif dan inferensial" }}")
                if (seed.isNotBlank()) append(" dengan random seed reproduksibel ${seed.trim()}")
                append(". Visualisasi diekspor dalam format vektor standar publikasi ilmiah dengan palet ramah buta warna dan ukuran kolom jurnal.")
            }
        }

        return Triple(caption, altText, methodsParagraph)
    }
}
