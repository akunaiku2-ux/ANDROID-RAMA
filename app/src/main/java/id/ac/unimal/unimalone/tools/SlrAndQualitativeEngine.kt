/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Inti logika SLR PRISMA (validasi alur angka, Cohen's kappa, Risk of Bias) sekaligus struktur span koding dokumen kualitatif.
 */

import java.util.Locale
import kotlin.math.abs

enum class ScreeningDecision(val label: String) {
    PENDING("Belum"),
    INCLUDE("Include"),
    MAYBE("Maybe"),
    EXCLUDE("Exclude")
}

data class SlrRecord(
    val id: String,
    val title: String,
    val authors: String,
    val year: String,
    val abstractText: String,
    val doi: String = "",
    val decision: ScreeningDecision = ScreeningDecision.PENDING,
    val exclusionReason: String = ""
)

data class PrismaCounts(
    val identifiedDb: Int,
    val identifiedOther: Int,
    val duplicatesRemoved: Int,
    val screened: Int,
    val excludedScreening: Int,
    val soughtRetrieval: Int,
    val notRetrieved: Int,
    val assessedEligibility: Int,
    val excludedFullText: Int,
    val includedStudies: Int
)

data class PrismaValidation(
    val isBalanced: Boolean,
    val issues: List<String>
)

data class KappaResult(
    val observedAgreement: Double,
    val expectedAgreement: Double,
    val kappa: Double,
    val interpretation: String
)

enum class RobJudgment(val label: String, val shortCode: String, val argb: Int) {
    LOW("Low Risk", "+", 0xFF1B9E77.toInt()),
    SOME_CONCERNS("Some Concerns", "?", 0xFFE69F00.toInt()),
    HIGH("High Risk", "−", 0xFFD55E00.toInt()),
    NO_INFO("No Info", "NI", 0xFF8C929A.toInt())
}

data class RobStudyRow(
    val studyLabel: String,
    val domainJudgments: List<RobJudgment>
)

data class QualitativeDesignGuide(
    val design: String,
    val typicalRange: String,
    val samplingStrategy: String,
    val saturationPrinciple: String,
    val references: String
)

data class CodingSpan(
    val startChar: Int,
    val endChar: Int,
    val codeLabel: String,
    val excerpt: String,
    val memo: String = ""
)

data class CodedDocument(
    val informantId: String,
    val rawText: String,
    val spans: List<CodingSpan>
)

object SlrAndQualitativeEngine {

    val qualitativeGuides: List<QualitativeDesignGuide> = listOf(
        QualitativeDesignGuide(
            design = "Fenomenologi",
            typicalRange = "5–25 informan (sering 6–12 untuk homogen)",
            samplingStrategy = "Purposive / Criterion sampling",
            saturationPrinciple = "Berhenti ketika pengalaman inti dan struktur makna tidak lagi menambah kategori baru.",
            references = "Creswell & Poth; Guest, Bunce & Johnson; Moleong."
        ),
        QualitativeDesignGuide(
            design = "Studi Kasus",
            typicalRange = "1–5 kasus (multi-informan per kasus)",
            samplingStrategy = "Purposive + Triangulasi sumber & dokumen",
            saturationPrinciple = "Data dianggap cukup bila lintas sumber menghasilkan bukti konvergen.",
            references = "Yin; Creswell; Sugiyono."
        ),
        QualitativeDesignGuide(
            design = "Etnografi",
            typicalRange = "10–30 informan (disertai observasi lapangan)",
            samplingStrategy = "Key Informant + Snowball",
            saturationPrinciple = "Pola budaya, norma, dan praktik komunitas sudah terverifikasi berulang.",
            references = "Creswell; Patton; Spradley."
        ),
        QualitativeDesignGuide(
            design = "Grounded Theory",
            typicalRange = "20–30 informan (teoretis bertahap)",
            samplingStrategy = "Theoretical sampling",
            saturationPrinciple = "Theoretical saturation: kategori inti dan relasi antarkategori stabil.",
            references = "Charmaz; Corbin & Strauss; Creswell."
        ),
        QualitativeDesignGuide(
            design = "Naratif",
            typicalRange = "1–3 partisipan (kisah mendalam)",
            samplingStrategy = "Purposive / Maximum Variation",
            saturationPrinciple = "Kronologi dan makna pengalaman hidup partisipan utuh.",
            references = "Creswell; Riessman; Braun & Clarke."
        )
    )

    fun validatePrisma(c: PrismaCounts): PrismaValidation {
        val issues = mutableListOf<String>()
        val totalIdent = c.identifiedDb + c.identifiedOther
        val expectedScreened = totalIdent - c.duplicatesRemoved
        if (expectedScreened != c.screened) {
            issues.add("Screening tidak seimbang: ($totalIdent − ${c.duplicatesRemoved} = $expectedScreened), tercatat ${c.screened}.")
        }
        val expectedSought = c.screened - c.excludedScreening
        if (expectedSought != c.soughtRetrieval) {
            issues.add("Sought for retrieval tidak seimbang: (${c.screened} − ${c.excludedScreening} = $expectedSought), tercatat ${c.soughtRetrieval}.")
        }
        val expectedAssessed = c.soughtRetrieval - c.notRetrieved
        if (expectedAssessed != c.assessedEligibility) {
            issues.add("Assessed eligibility tidak seimbang: (${c.soughtRetrieval} − ${c.notRetrieved} = $expectedAssessed), tercatat ${c.assessedEligibility}.")
        }
        val expectedIncluded = c.assessedEligibility - c.excludedFullText
        if (expectedIncluded != c.includedStudies) {
            issues.add("Studi akhir (Included) tidak seimbang: (${c.assessedEligibility} − ${c.excludedFullText} = $expectedIncluded), tercatat ${c.includedStudies}.")
        }
        return PrismaValidation(isBalanced = issues.isEmpty(), issues = issues)
    }

    /**
     * Generates a publication-grade PRISMA 2020 Flow Diagram ExportFigureScene (SVG/PDF/PNG 300-600 DPI).
     */
    fun buildPrismaScene(c: PrismaCounts): ExportFigureScene {
        val prims = mutableListOf<ExportFigurePrimitive>()
        val boxFill = 0xFFF4F7FB.toInt()
        val boxStroke = 0xFF2B4C7E.toInt()
        val hdrFill = 0xFFD9E6F5.toInt()

        fun box(x: Double, y: Double, w: Double, h: Double, text: List<String>, fill: Int = boxFill) {
            prims.add(ExportFigurePrimitive.Rect(x, y, w, h, customFillArgb = fill, strokeArgb = boxStroke, strokeWidthPt = 0.85, rx = 3.0, layer = "data"))
            val lineH = 9.0
            val startY = y + h / 2.0 - ((text.size - 1) * lineH) / 2.0 + 2.5
            text.forEachIndexed { i, ln ->
                prims.add(ExportFigurePrimitive.Label(x + w / 2.0, startY + i * lineH, ln, fontSizePt = 7.0, anchor = "middle", bold = i == 0, layer = "labels"))
            }
        }
        fun arrowDown(x: Double, y1: Double, y2: Double) {
            prims.add(ExportFigurePrimitive.Line(x, y1, x, y2, customArgb = boxStroke, strokeWidthPt = 0.9, layer = "axes"))
            prims.add(ExportFigurePrimitive.Line(x, y2, x - 3.0, y2 - 4.0, customArgb = boxStroke, strokeWidthPt = 0.9, layer = "axes"))
            prims.add(ExportFigurePrimitive.Line(x, y2, x + 3.0, y2 - 4.0, customArgb = boxStroke, strokeWidthPt = 0.9, layer = "axes"))
        }
        fun arrowRight(x1: Double, x2: Double, y: Double) {
            prims.add(ExportFigurePrimitive.Line(x1, y, x2, y, customArgb = boxStroke, strokeWidthPt = 0.9, layer = "axes"))
            prims.add(ExportFigurePrimitive.Line(x2, y, x2 - 4.0, y - 3.0, customArgb = boxStroke, strokeWidthPt = 0.9, layer = "axes"))
            prims.add(ExportFigurePrimitive.Line(x2, y, x2 - 4.0, y + 3.0, customArgb = boxStroke, strokeWidthPt = 0.9, layer = "axes"))
        }

        // Phase band headers
        box(12.0, 26.0, 396.0, 20.0, listOf("PRISMA 2020 Flow Diagram"), fill = hdrFill)
        prims.add(ExportFigurePrimitive.Label(18.0, 74.0, "Identifikasi", fontSizePt = 7.2, bold = true, layer = "labels"))
        prims.add(ExportFigurePrimitive.Label(18.0, 140.0, "Screening", fontSizePt = 7.2, bold = true, layer = "labels"))
        prims.add(ExportFigurePrimitive.Label(18.0, 240.0, "Included", fontSizePt = 7.2, bold = true, layer = "labels"))

        box(76.0, 54.0, 152.0, 44.0, listOf("Rekaman teridentifikasi:", "Database (n = ${c.identifiedDb})", "Sumber lain (n = ${c.identifiedOther})"))
        box(254.0, 54.0, 150.0, 44.0, listOf("Dihapus sebelum screening:", "Duplikat (n = ${c.duplicatesRemoved})"))
        arrowRight(228.0, 254.0, 76.0)
        arrowDown(152.0, 98.0, 118.0)

        box(76.0, 118.0, 152.0, 36.0, listOf("Rekaman di-screening", "(n = ${c.screened})"))
        box(254.0, 118.0, 150.0, 36.0, listOf("Dieksklusi judul/abstrak", "(n = ${c.excludedScreening})"))
        arrowRight(228.0, 254.0, 136.0)
        arrowDown(152.0, 154.0, 168.0)

        box(76.0, 168.0, 152.0, 30.0, listOf("Diminta teks penuh (n = ${c.soughtRetrieval})"))
        box(254.0, 168.0, 150.0, 30.0, listOf("Tidak terambil (n = ${c.notRetrieved})"))
        arrowRight(228.0, 254.0, 183.0)
        arrowDown(152.0, 198.0, 212.0)

        box(76.0, 212.0, 152.0, 30.0, listOf("Dinilai kelayakan (n = ${c.assessedEligibility})"))
        box(254.0, 212.0, 150.0, 30.0, listOf("Eksklusi teks penuh (n = ${c.excludedFullText})"))
        arrowRight(228.0, 254.0, 227.0)
        arrowDown(152.0, 242.0, 256.0)

        box(76.0, 256.0, 152.0, 30.0, listOf("Studi termasuk sintesis (n = ${c.includedStudies})"), fill = 0xFFE3F3EA.toInt())

        return ExportFigureScene(
            title = "PRISMA 2020 Flow Diagram",
            subtitle = "n = ${c.includedStudies} studi termasuk dari ${c.identifiedDb + c.identifiedOther} rekaman",
            caption = "Diagram Alur PRISMA 2020. Total ${c.identifiedDb + c.identifiedOther} rekaman diidentifikasi, ${c.includedStudies} studi termasuk dalam sintesis.",
            sourceFootnote = "Adapted from Page et al. (2021), PRISMA 2020 statement.",
            designWidthPt = 420.0,
            designHeightPt = 300.0,
            primitives = prims
        )
    }

    /**
     * Computes 2-rater Cohen's Kappa from a 2x2 contingency table:
     * a = both Include, b = rater1 Include / rater2 Exclude, c = rater1 Exclude / rater2 Include, d = both Exclude.
     */
    fun computeCohensKappa(a: Int, b: Int, c: Int, d: Int): KappaResult? {
        val total = (a + b + c + d).toDouble()
        if (total <= 0.0) return null
        val po = (a + d) / total
        val pYes1 = (a + b) / total
        val pYes2 = (a + c) / total
        val pNo1 = (c + d) / total
        val pNo2 = (b + d) / total
        val pe = pYes1 * pYes2 + pNo1 * pNo2
        val kappa = if (abs(1.0 - pe) < 1e-12) 1.0 else (po - pe) / (1.0 - pe)
        val interp = when {
            kappa < 0.0 -> "Kurang dari kebetulan (Poor)"
            kappa <= 0.20 -> "Slight (Sangat rendah)"
            kappa <= 0.40 -> "Fair (Cukup)"
            kappa <= 0.60 -> "Moderate (Sedang)"
            kappa <= 0.80 -> "Substantial (Kuat)"
            else -> "Almost Perfect (Sangat kuat)"
        }
        return KappaResult(po, pe, kappa, interp)
    }

    fun buildRobTrafficLightScene(domains: List<String>, rows: List<RobStudyRow>): ExportFigureScene {
        val w = 420.0
        val h = (70.0 + rows.size * 24.0).coerceAtLeast(160.0)
        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(16.0, 20.0, "Risk of Bias Traffic-Light Plot", fontSizePt = 10.0, bold = true))
        val colStart = 120.0
        val colW = (w - colStart - 16.0) / domains.size.coerceAtLeast(1)

        domains.forEachIndexed { idx, dom ->
            prims.add(
                ExportFigurePrimitive.Label(
                    colStart + colW * idx + colW / 2.0, 40.0, dom.take(10),
                    fontSizePt = 6.8, bold = true, anchor = "middle"
                )
            )
        }
        rows.forEachIndexed { rIdx, row ->
            val cy = 60.0 + rIdx * 24.0
            prims.add(ExportFigurePrimitive.Label(16.0, cy + 3.0, row.studyLabel.take(20), fontSizePt = 7.2))
            row.domainJudgments.forEachIndexed { dIdx, j ->
                val cx = colStart + colW * dIdx + colW / 2.0
                prims.add(ExportFigurePrimitive.Circle(cx, cy, 8.0, customFillArgb = j.argb))
                prims.add(ExportFigurePrimitive.Label(cx, cy + 2.5, j.shortCode, fontSizePt = 7.0, bold = true, anchor = "middle", customArgb = 0xFFFFFFFF.toInt()))
            }
        }
        return ExportFigureScene(
            title = "Risk of Bias Traffic-Light Plot",
            subtitle = "${rows.size} studi × ${domains.size} domain",
            caption = "Traffic-light plot penilaian kualitas studi (${rows.size} studi).",
            sourceFootnote = "Generated by Unimal One · + Low risk, ? Some concerns, − High risk.",
            designWidthPt = w,
            designHeightPt = h,
            primitives = prims
        )
    }

    /**
     * Parses basic RIS text into SLR screening records.
     */
    fun parseRisToSlr(risText: String): List<SlrRecord> {
        val records = mutableListOf<SlrRecord>()
        var title = ""
        val authors = mutableListOf<String>()
        var year = ""
        var abs = ""
        var doi = ""

        fun flush() {
            if (title.isNotBlank()) {
                records.add(
                    SlrRecord(
                        id = doi.ifBlank { "slr-${records.size + 1}-${title.hashCode()}" },
                        title = title.trim(),
                        authors = authors.joinToString("; "),
                        year = year.trim(),
                        abstractText = abs.trim(),
                        doi = doi.trim()
                    )
                )
            }
            title = ""; authors.clear(); year = ""; abs = ""; doi = ""
        }

        risText.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.startsWith("ER  -")) {
                flush()
            } else if (line.length > 6 && line.substring(2, 6) == "  - ") {
                val tag = line.substring(0, 2)
                val valStr = line.substring(6).trim()
                when (tag) {
                    "TI", "T1" -> title = valStr
                    "AU", "A1" -> authors.add(valStr)
                    "PY", "Y1" -> year = valStr.take(4)
                    "AB", "N2" -> abs = valStr
                    "DO" -> doi = valStr
                }
            }
        }
        flush()
        return records
    }

    fun computeCodeFrequency(docs: List<CodedDocument>): Map<String, Int> {
        val freq = linkedMapOf<String, Int>()
        docs.forEach { doc ->
            doc.spans.forEach { sp ->
                freq[sp.codeLabel] = (freq[sp.codeLabel] ?: 0) + 1
            }
        }
        return freq.entries.sortedByDescending { it.value }.associate { it.key to it.value }
    }

    fun computeCodeMatrix(docs: List<CodedDocument>): Pair<List<String>, Map<String, Map<String, Int>>> {
        val codes = docs.flatMap { d -> d.spans.map { it.codeLabel } }.distinct().sorted()
        val matrix = linkedMapOf<String, Map<String, Int>>()
        docs.forEach { doc ->
            val counts = codes.associateWith { c -> doc.spans.count { it.codeLabel == c } }
            matrix[doc.informantId] = counts
        }
        return codes to matrix
    }

    fun formatDouble(v: Double): String = String.format(Locale.US, "%.3f", v)
}
