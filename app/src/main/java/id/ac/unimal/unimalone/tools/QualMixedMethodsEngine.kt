/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Ngurus kurva saturasi tema, reliabilitas multi-koder, codebook, Joint Display Matrix, dan rubrik kualitas MMAT dengan perhitungan asli.
 */

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

/**
 * Pure-Kotlin Qualitative (L1–L8) & Mixed Methods (M1–M7) Engines.
 * Zero mock data, deterministic calculations, SVG/PDF/PNG ExportFigureScene builders.
 */

// --- L1: Guest et al. (2020) Saturation Curve ---
data class SaturationResult(
    val baseSize: Int,
    val runLength: Int,
    val thresholdPct: Double,
    val baseUniqueThemes: Int,
    val newThemesPerRun: List<Double>,
    val saturationReachedAtIndex: Int?, // 0-based interview index where pct <= threshold
    val cumulativeThemes: List<Int>
)

// --- L2: Fleiss' Kappa & Krippendorff's Alpha ---
data class MultiCoderReliabilityResult(
    val percentAgreement: Double,
    val fleissKappa: Double,
    val krippendorffAlpha: Double,
    val interpretation: String
)

// --- L8: Codebook Validator ---
data class CodebookEntry(val code: String, val definition: String, val inclusionRule: String, val example: String)

// --- M1: Mixed Methods Designs (Creswell & Plano Clark) ---
enum class MixedMethodsDesign(
    val label: String,
    val notation: String,
    val description: String,
    val stages: List<String>
) {
    CONVERGENT(
        "Convergent Parallel",
        "QUAN + QUAL → Interpret",
        "Pengumpulan & analisis data kuantitatif dan kualitatif berjalan paralel lalu digabungkan.",
        listOf("QUAN Data", "QUAL Data", "Merge / Joint Display", "Meta-Inference")
    ),
    EXPLANATORY_SEQ(
        "Explanatory Sequential",
        "QUAN → qual → Interpret",
        "Data kuantitatif dikumpulkan lebih dulu, lalu hasil signifikan/ekstrem dijelaskan secara kualitatif.",
        listOf("QUAN Survey", "Select Extreme Cases", "Follow-up Interviews", "Meta-Inference")
    ),
    EXPLORATORY_SEQ(
        "Exploratory Sequential",
        "QUAL → quan → Interpret",
        "Eksplorasi kualitatif membangun instrumen/variabel yang kemudian diuji secara kuantitatif.",
        listOf("QUAL Exploration", "Build Instrument", "QUAN Testing", "Meta-Inference")
    )
}

// --- M2: Joint Display Row ---
data class JointDisplayRow(
    val construct: String,
    val quantFinding: String,
    val qualQuote: String,
    val metaInference: String,
    val status: String // Konvergen | Ekspansi | Divergen
)

// --- M5: MMAT 2018 Item ---
data class MmatCriterion(val id: String, val label: String)

object QualMixedMethodsEngine {

    val trustworthinessChecklist: List<Pair<String, String>> = listOf(
        "Credibility" to "Triangulasi sumber/metode, member checking, & prolonged engagement",
        "Transferability" to "Thick description konteks lokasi, waktu, & karakteristik informan",
        "Dependability" to "Audit trail keputusan koding & catatan perubahan panduan wawancara",
        "Confirmability" to "Catatan refleksivitas peneliti & bukti kutipan verbatim langsung"
    )

    val braunClarkePhases: List<Pair<String, String>> = listOf(
        "Fase 1" to "Familiarisasi data (baca transkrip berulang & memo awal)",
        "Fase 2" to "Pengkodean awal secara sistematis pada seluruh korpus",
        "Fase 3" to "Mencari tema kandidat dari pengelompokan kode",
        "Fase 4" to "Meninjau & memvalidasi tema terhadap kutipan asli",
        "Fase 5" to "Mendefinisikan & memberi nama tema inti",
        "Fase 6" to "Menulis narasi laporan akhir disertai bukti kutipan"
    )

    val mmatMixedCriteria: List<MmatCriterion> = listOf(
        MmatCriterion("5.1", "Alasan penggunaan desain mixed methods dijelaskan secara tegas"),
        MmatCriterion("5.2", "Komponen kuanti & kuali terintegrasi efektif menjawab pertanyaan riset"),
        MmatCriterion("5.3", "Hasil integrasi (meta-inference) diinterpretasikan memadai"),
        MmatCriterion("5.4", "Ketidakcocokan (divergensi) antara hasil kuanti & kuali ditangani"),
        MmatCriterion("5.5", "Setiap komponen memenuhi kriteria kualitas metodologinya masing-masing")
    )

    /**
     * L1: Guest et al. (2020) saturation calculation from list of new unique themes introduced per interview.
     */
    fun computeSaturation(
        newThemesPerInterview: List<Int>,
        baseSize: Int = 4,
        runLength: Int = 2,
        thresholdPct: Double = 5.0
    ): SaturationResult? {
        if (newThemesPerInterview.size < 2) return null
        val safeBase = baseSize.coerceIn(1, newThemesPerInterview.size)
        val safeRun = runLength.coerceIn(1, 5)
        val baseTotal = max(1, newThemesPerInterview.take(safeBase).sum())
        val cumulative = mutableListOf<Int>()
        var sum = 0
        for (v in newThemesPerInterview) {
            sum += max(0, v)
            cumulative.add(sum)
        }
        val pctPerRun = mutableListOf<Double>()
        var reachedIdx: Int? = null
        for (i in safeBase until newThemesPerInterview.size) {
            val start = max(0, i - safeRun + 1)
            val runSum = newThemesPerInterview.subList(start, i + 1).sum()
            val pct = (runSum.toDouble() / baseTotal.toDouble()) * 100.0
            pctPerRun.add(pct)
            if (reachedIdx == null && pct <= thresholdPct) reachedIdx = i
        }
        return SaturationResult(
            baseSize = safeBase,
            runLength = safeRun,
            thresholdPct = thresholdPct,
            baseUniqueThemes = baseTotal,
            newThemesPerRun = pctPerRun,
            saturationReachedAtIndex = reachedIdx,
            cumulativeThemes = cumulative
        )
    }

    fun buildSaturationScene(res: SaturationResult): ExportFigureScene {
        val w = 400.0; val h = 230.0
        val padL = 44.0; val padR = 20.0; val padT = 40.0; val padB = 34.0
        val pw = w - padL - padR; val ph = h - padT - padB
        val maxY = max(1, res.cumulativeThemes.maxOrNull() ?: 1).toDouble()
        val n = res.cumulativeThemes.size
        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(padL, 20.0, "Kurva Saturasi Tema (Guest et al., 2020)", fontSizePt = 10.0, bold = true))
        prims.add(ExportFigurePrimitive.Label(padL, 31.0, "Base=${res.baseSize} · Run=${res.runLength} · Threshold=${res.thresholdPct}%", fontSizePt = 7.0, isMuted = true))
        prims.add(ExportFigurePrimitive.Line(padL, padT, padL, padT + ph, strokeWidthPt = 1.0))
        prims.add(ExportFigurePrimitive.Line(padL, padT + ph, padL + pw, padT + ph, strokeWidthPt = 1.0))

        val coords = res.cumulativeThemes.mapIndexed { i, v ->
            val x = padL + if (n > 1) (i.toDouble() / (n - 1)) * pw else pw / 2.0
            val y = padT + ph - (v / maxY) * ph
            x to y
        }
        prims.add(ExportFigurePrimitive.Polyline(coords, colorIndex = 0, strokeWidthPt = 2.0))
        coords.forEach { (x, y) -> prims.add(ExportFigurePrimitive.Circle(x, y, 2.8, fillIndex = 0)) }
        res.saturationReachedAtIndex?.let { idx ->
            val (sx, sy) = coords[idx]
            prims.add(ExportFigurePrimitive.Line(sx, padT, sx, padT + ph, colorIndex = 2, strokeWidthPt = 1.0, dashed = true))
            prims.add(ExportFigurePrimitive.Label(sx, padT + 10.0, "Saturasi #${idx + 1}", fontSizePt = 6.5, anchor = "middle"))
            prims.add(ExportFigurePrimitive.Circle(sx, sy, 4.0, fillIndex = 2))
        }
        return ExportFigureScene(
            title = "Kurva Saturasi Tema",
            subtitle = "Guest et al. (2020)",
            caption = "Kumulatif tema unik dari $n wawancara (base=${res.baseSize}, run=${res.runLength}).",
            sourceFootnote = "Metode: Guest, G., Namey, E., & Chen, M. (2020).",
            designWidthPt = w, designHeightPt = h, primitives = prims
        )
    }

    /**
     * L2: Fleiss' Kappa & Krippendorff's Alpha (nominal) from matrix: rows = units/items, cols = coder ratings (blank/null = missing).
     */
    fun computeMultiCoderReliability(ratings: List<List<String?>>): MultiCoderReliabilityResult? {
        if (ratings.isEmpty()) return null
        val categories = ratings.flatten().filterNotNull().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (categories.size < 2) return null

        // Pairwise nominal agreement & Krippendorff's alpha (handles missing values natively!)
        var totalPairs = 0.0
        var disagreePairs = 0.0
        val catTotals = mutableMapOf<String, Double>()
        var grandTotal = 0.0

        // Fleiss counts (only rows with >= 2 valid ratings)
        val fleissPi = mutableListOf<Double>()
        var validUnits = 0

        ratings.forEach { row ->
            val clean = row.filterNotNull().map { it.trim() }.filter { it.isNotEmpty() }
            if (clean.size >= 2) {
                validUnits++
                val m = clean.size.toDouble()
                val counts = clean.groupingBy { it }.eachCount()
                var agreeUnit = 0.0
                for ((cat, cnt) in counts) {
                    agreeUnit += cnt * (cnt - 1).toDouble()
                    catTotals[cat] = (catTotals[cat] ?: 0.0) + cnt
                    grandTotal += cnt
                }
                val denom = m * (m - 1.0)
                fleissPi.add(agreeUnit / denom)
                // Krippendorff expected disagreement contribution
                totalPairs += 1.0
                disagreePairs += (denom - agreeUnit) / (m - 1.0)
            }
        }
        if (validUnits == 0 || grandTotal <= 1.0) return null

        val pBar = fleissPi.average()
        val peFleiss = categories.sumOf { ((catTotals[it] ?: 0.0) / grandTotal).pow(2) }
        val fleissK = if (1.0 - peFleiss <= 1e-12) 1.0 else (pBar - peFleiss) / (1.0 - peFleiss)

        // Krippendorff nominal alpha: 1 - Do / De
        val dObs = disagreePairs / grandTotal
        var dExpSum = 0.0
        for (i in categories.indices) {
            for (j in i + 1 until categories.size) {
                dExpSum += (catTotals[categories[i]] ?: 0.0) * (catTotals[categories[j]] ?: 0.0)
            }
        }
        val dExp = (2.0 * dExpSum) / (grandTotal * (grandTotal - 1.0))
        val krippAlpha = if (dExp <= 1e-12) 1.0 else 1.0 - (dObs / dExp)

        val interp = when {
            krippAlpha >= 0.80 -> "Reliabel tinggi (≥ 0.80)"
            krippAlpha >= 0.667 -> "Tentatif dapat diterima (0.67–0.79)"
            else -> "Perlu kalibrasi ulang codebook (< 0.67)"
        }
        return MultiCoderReliabilityResult(
            percentAgreement = pBar * 100.0,
            fleissKappa = fleissK.coerceIn(-1.0, 1.0),
            krippendorffAlpha = krippAlpha.coerceIn(-1.0, 1.0),
            interpretation = interp
        )
    }

    /**
     * L8: Validate codebook completeness (missing definitions, duplicate names).
     */
    fun validateCodebook(entries: List<CodebookEntry>): List<String> {
        val issues = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        entries.forEach { e ->
            val key = e.code.trim().lowercase(Locale.ROOT)
            if (key.isBlank()) issues.add("Ada kode tanpa nama.")
            else if (!seen.add(key)) issues.add("Kode duplikat terdeteksi: \"${e.code}\".")
            if (e.definition.isBlank()) issues.add("Kode \"${e.code}\" belum memiliki definisi.")
            if (e.inclusionRule.isBlank()) issues.add("Kode \"${e.code}\" belum memiliki aturan inklusi/eksklusi.")
        }
        return issues
    }

    /**
     * M1: Procedural SVG diagram for Creswell & Plano Clark mixed methods designs.
     */
    fun buildMixedDesignScene(design: MixedMethodsDesign): ExportFigureScene {
        val w = 420.0; val h = 150.0
        val count = design.stages.size
        val boxW = 82.0; val boxH = 44.0
        val gap = (w - 32.0 - count * boxW) / max(1, count - 1)
        val y = 66.0
        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(16.0, 22.0, design.label, fontSizePt = 11.0, bold = true))
        prims.add(ExportFigurePrimitive.Label(16.0, 35.0, "Notasi: ${design.notation}", fontSizePt = 8.0, isMuted = true))
        design.stages.forEachIndexed { i, stage ->
            val x = 16.0 + i * (boxW + gap)
            prims.add(ExportFigurePrimitive.Rect(x, y, boxW, boxH, fillIndex = i % 4, rx = 6.0))
            prims.add(ExportFigurePrimitive.Label(x + boxW / 2.0, y + boxH / 2.0 + 3.0, stage, fontSizePt = 6.8, bold = true, anchor = "middle", customArgb = 0xFFFFFFFF.toInt()))
            if (i < count - 1) {
                prims.add(ExportFigurePrimitive.Line(x + boxW + 2.0, y + boxH / 2.0, x + boxW + gap - 2.0, y + boxH / 2.0, strokeWidthPt = 1.4))
            }
        }
        return ExportFigureScene(
            title = "Diagram Prosedural: ${design.label}",
            subtitle = design.notation,
            caption = design.description,
            sourceFootnote = "Adaptasi kerangka Creswell & Plano Clark.",
            designWidthPt = w, designHeightPt = h, primitives = prims
        )
    }

    /**
     * M3: Quantitizing counts theme occurrence frequency across cases.
     */
    fun quantitizeThemes(caseLines: List<String>): Map<String, Int> {
        val freq = linkedMapOf<String, Int>()
        caseLines.forEach { line ->
            line.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
                freq[tag] = (freq[tag] ?: 0) + 1
            }
        }
        return freq
    }

    /**
     * M4: Extreme / Deviant Case Selector from numeric column (returns top |z| indices).
     */
    fun selectExtremeCases(values: List<Double>, topK: Int = 5): List<Pair<Int, Double>> {
        val wf = QuantitativeSuiteEngine.welford(values) ?: return emptyList()
        if (wf.stdDev <= 1e-12) return emptyList()
        return values.mapIndexed { idx, v -> idx to (v - wf.mean) / wf.stdDev }
            .sortedByDescending { abs(it.second) }
            .take(topK.coerceIn(1, values.size))
    }

    fun fmt(v: Double): String = String.format(Locale.US, "%.3f", v)
}
