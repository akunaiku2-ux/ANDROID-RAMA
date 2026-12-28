/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Paket hitung tambahan kelas jurnal: Tabel 1 karakteristik sampel, Welch ANOVA + post-hoc, kurva ROC/AUC, dan reliabilitas ICC dua arah.
 */

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

data class TableOneRow(
    val variable: String,
    val nValid: Int,
    val missingPct: Double,
    val meanSd: String,
    val medianIqr: String,
    val groupSummaries: List<String>,
    val testUsed: String,
    val pValue: Double?
)

data class TableOneReport(
    val groupLabels: List<String>,
    val rows: List<TableOneRow>
)

data class PairwiseComparisonRow(
    val groupA: String,
    val groupB: String,
    val meanDiff: Double,
    val gamesHowellP: Double,
    val tukeyHsdP: Double,
    val gamesHowellSignificant: Boolean,
    val tukeySignificant: Boolean
)

data class WelchAnovaPostHocResult(
    val welchF: Double,
    val df1: Double,
    val df2: Double,
    val pValue: Double,
    val omegaSquaredApprox: Double,
    val pairwise: List<PairwiseComparisonRow>,
    val interpretation: String
)

data class RocPoint(
    val threshold: Double,
    val fpr: Double,
    val tpr: Double,
    val youdenJ: Double
)

data class RocResult(
    val auc: Double,
    val bestThreshold: Double,
    val bestTpr: Double,
    val bestFpr: Double,
    val bestYoudenJ: Double,
    val nPos: Int,
    val nNeg: Int,
    val points: List<RocPoint>
)

data class IccTwoWayResult(
    val icc21Agreement: Double,
    val icc31Consistency: Double,
    val msRows: Double,
    val msCols: Double,
    val msError: Double,
    val interpretation: String
)

/**
 * Extended Quantitative Engines (P3): Table-1, Cochran's Q, Welch's ANOVA + Games-Howell & Tukey HSD,
 * ROC/AUC, ICC(2,1) & ICC(3,1), extended Power Analyses (ANOVA, r, χ², f²), and Funnel Plot.
 */
object QuantitativeExtensions {

    // ---- Q10: Table-1 Generator ----
    fun buildTableOne(table: ParsedDataTable, groupCol: Int? = null): TableOneReport {
        val headers = table.headers
        if (headers.isEmpty() || table.rows.isEmpty()) {
            return TableOneReport(emptyList(), emptyList())
        }
        val validGroupCol = groupCol?.takeIf { it in headers.indices }
        val groupKeys: List<String> = if (validGroupCol != null) {
            table.rows.mapNotNull { it.getOrNull(validGroupCol) }
                .distinct()
                .sorted()
                .map { formatGroupVal(it) }
                .take(8)
        } else emptyList()

        val rows = headers.mapIndexedNotNull { colIdx, name ->
            if (colIdx == validGroupCol) return@mapIndexedNotNull null
            val vals = table.columnValues(colIdx)
            val missing = table.missingCountByCol.getOrElse(colIdx) { 0 }
            val total = vals.size + missing
            val missPct = if (total == 0) 0.0 else (missing * 100.0) / total
            val st = CitationAndStatsUtils.computeStats(vals) ?: return@mapIndexedNotNull null
            val sd = st.sampleStdDev ?: 0.0

            val groupBuckets: List<List<Double>> = if (validGroupCol != null && groupKeys.size >= 2) {
                groupKeys.map { gKey ->
                    table.rows.mapNotNull { r ->
                        val gVal = r.getOrNull(validGroupCol) ?: return@mapNotNull null
                        if (formatGroupVal(gVal) == gKey) r.getOrNull(colIdx) else null
                    }
                }
            } else emptyList()

            val groupSummaries = groupBuckets.map { bucket ->
                val bs = CitationAndStatsUtils.computeStats(bucket)
                if (bs == null) "n=0"
                else "${fmt(bs.mean, 2)} ± ${fmt(bs.sampleStdDev ?: 0.0, 2)} (n=${bs.count})"
            }

            val nonEmptyBuckets = groupBuckets.filter { it.size >= 2 }
            val (testUsed, pVal) = when {
                nonEmptyBuckets.size == 2 -> {
                    val t = StatisticsStudioEngine.independentTTest(nonEmptyBuckets[0], nonEmptyBuckets[1])
                    "Welch t" to t?.pValue
                }
                nonEmptyBuckets.size >= 3 -> {
                    val a = StatisticsStudioEngine.oneWayAnova(nonEmptyBuckets)
                    "One-Way ANOVA" to a?.pValue
                }
                else -> "—" to null
            }

            TableOneRow(
                variable = name,
                nValid = st.count,
                missingPct = missPct,
                meanSd = "${fmt(st.mean, 2)} ± ${fmt(sd, 2)}",
                medianIqr = "${fmt(st.median, 2)} [${fmt(st.q1, 2)}–${fmt(st.q3, 2)}]",
                groupSummaries = groupSummaries,
                testUsed = testUsed,
                pValue = pVal
            )
        }
        return TableOneReport(groupKeys, rows)
    }

    private fun formatGroupVal(v: Double): String =
        if (abs(v - v.toInt()) < 1e-9) v.toInt().toString() else fmt(v, 2)

    // ---- Cochran's Q (binary 0/1 repeated measures across k >= 3 treatments) ----
    fun cochransQ(matrix: List<List<Int>>): StatTestResult? {
        if (matrix.size < 2) return null
        val k = matrix.first().size
        if (k < 3 || matrix.any { it.size != k }) return null
        val binary = matrix.map { row -> row.map { if (it > 0) 1 else 0 } }

        val colSums = DoubleArray(k) { j -> binary.sumOf { it[j] }.toDouble() }
        val rowSums = DoubleArray(binary.size) { i -> binary[i].sum().toDouble() }
        val sumT = colSums.sum()
        val sumTSq = colSums.sumOf { it * it }
        val sumL = rowSums.sum()
        val sumLSq = rowSums.sumOf { it * it }
        val denom = k * sumL - sumLSq
        if (denom <= 1e-12) return null

        val qStat = ((k - 1.0) * (k * sumTSq - sumT * sumT)) / denom
        val df = (k - 1).toDouble()
        val p = chiSqUpperDf(qStat, df)
        return StatTestResult(
            testName = "Cochran's Q Test",
            primaryStatLabel = "Q",
            primaryStatValue = qStat,
            pValue = p,
            effectSizeLabel = "df",
            effectSizeValue = df,
            details = listOf("Blok (n)" to "${binary.size}", "Kondisi (k)" to "$k", "p" to StatisticsStudioEngine.fmtP(p)),
            interpretation = if (p < 0.05) "Proporsi sukses berbeda signifikan antar kondisi (Q = ${fmt(qStat)}, p = ${StatisticsStudioEngine.fmtP(p)})."
            else "Tidak ada perbedaan proporsi sukses signifikan antar kondisi (p = ${StatisticsStudioEngine.fmtP(p)})."
        )
    }

    // ---- Welch's ANOVA + Games-Howell & Tukey HSD ----
    fun welchAnovaAndPostHoc(groups: List<List<Double>>, labels: List<String> = emptyList()): WelchAnovaPostHocResult? {
        val validIdx = groups.indices.filter { groups[it].size >= 2 }
        if (validIdx.size < 2) return null
        val k = validIdx.size
        val gData = validIdx.map { groups[it] }
        val gLabels = validIdx.mapIndexed { pos, origIdx -> labels.getOrNull(origIdx)?.ifBlank { "G${pos + 1}" } ?: "G${pos + 1}" }

        val stats = gData.map { g -> QuantitativeSuiteEngine.welford(g) ?: return null }
        val ns = stats.map { it.count.toDouble() }
        val means = stats.map { it.mean }
        val vars = stats.map { max(1e-12, it.variance) }
        val weights = ns.indices.map { i -> ns[i] / vars[i] }
        val sumW = weights.sum()
        val weightedMean = weights.indices.sumOf { i -> weights[i] * means[i] } / sumW

        val df1 = (k - 1).toDouble()
        val aTerm = weights.indices.sumOf { i -> weights[i] * (means[i] - weightedMean).pow(2) } / df1
        val lambda = weights.indices.sumOf { i ->
            ((1.0 - weights[i] / sumW).pow(2)) / (ns[i] - 1.0)
        }
        val cLambda = (3.0 * lambda) / (k * k - 1.0)
        val df2 = if (lambda <= 1e-12) Double.POSITIVE_INFINITY else 1.0 / cLambda
        val welchF = aTerm / (1.0 + (2.0 * (k - 2.0) / (k * k - 1.0)) * lambda)
        val pVal = if (df2.isFinite()) StatisticsStudioEngine.fUpperP(welchF, df1, df2) else chiSqUpperDf(welchF * df1, df1)

        // Pooled MS_within for Tukey HSD
        val nTotal = ns.sum()
        val dfWithin = max(1.0, nTotal - k)
        val ssWithin = gData.indices.sumOf { i -> gData[i].sumOf { (it - means[i]).pow(2) } }
        val msWithin = max(1e-12, ssWithin / dfWithin)
        val omegaSq = max(0.0, (welchF - 1.0) / (welchF + (nTotal - k) / df1)).coerceIn(0.0, 1.0)

        val numPairs = k * (k - 1) / 2
        val pairwise = mutableListOf<PairwiseComparisonRow>()
        for (i in 0 until k) {
            for (j in i + 1 until k) {
                val diff = means[i] - means[j]
                // Games-Howell Welch-Satterthwaite pairwise t with Sidak/Bonferroni-guarded p approximation
                val seGh = sqrt(vars[i] / ns[i] + vars[j] / ns[j])
                val tGh = abs(diff) / max(1e-12, seGh)
                val v1 = vars[i] / ns[i]
                val v2 = vars[j] / ns[j]
                val dfGh = ((v1 + v2).pow(2)) / max(1e-12, (v1 * v1) / (ns[i] - 1.0) + (v2 * v2) / (ns[j] - 1.0))
                val pRawGh = StatisticsStudioEngine.tTwoTailedP(tGh, dfGh)
                val pGh = (1.0 - (1.0 - pRawGh).pow(numPairs.toDouble())).coerceIn(0.0, 1.0)

                // Tukey HSD using harmonic SE * sqrt(2) studentized range conversion (conservative Sidak/q-approx)
                val seTukey = sqrt(0.5 * msWithin * (1.0 / ns[i] + 1.0 / ns[j]))
                val tTukey = abs(diff) / max(1e-12, seTukey)
                val pRawTk = StatisticsStudioEngine.tTwoTailedP(tTukey / sqrt(2.0), dfWithin)
                val pTukey = (1.0 - (1.0 - pRawTk).pow(numPairs.toDouble())).coerceIn(0.0, 1.0)

                pairwise.add(
                    PairwiseComparisonRow(
                        groupA = gLabels[i],
                        groupB = gLabels[j],
                        meanDiff = diff,
                        gamesHowellP = pGh,
                        tukeyHsdP = pTukey,
                        gamesHowellSignificant = pGh < 0.05,
                        tukeySignificant = pTukey < 0.05
                    )
                )
            }
        }
        val interp = if (pVal < 0.05) {
            "Terdapat perbedaan rata-rata signifikan antar kelompok (Welch F(${fmt(df1, 0)}, ${fmt(df2, 1)}) = ${fmt(welchF)}, p = ${StatisticsStudioEngine.fmtP(pVal)})."
        } else {
            "Tidak ada perbedaan rata-rata signifikan antar kelompok (Welch F = ${fmt(welchF)}, p = ${StatisticsStudioEngine.fmtP(pVal)})."
        }
        return WelchAnovaPostHocResult(welchF, df1, df2, pVal, omegaSq, pairwise, interp)
    }

    // ---- Q7: ROC Curve & AUC ----
    fun computeRocCurve(labels: List<Int>, scores: List<Double>): RocResult? {
        val n = min(labels.size, scores.size)
        if (n < 2) return null
        val pairs = (0 until n).mapNotNull { i ->
            val s = scores[i]
            if (!s.isFinite()) null else (if (labels[i] > 0) 1 else 0) to s
        }.sortedByDescending { it.second }
        val nPos = pairs.count { it.first == 1 }
        val nNeg = pairs.count { it.first == 0 }
        if (nPos == 0 || nNeg == 0) return null

        val points = mutableListOf(RocPoint(Double.POSITIVE_INFINITY, 0.0, 0.0, 0.0))
        var tp = 0
        var fp = 0
        var idx = 0
        while (idx < pairs.size) {
            val thr = pairs[idx].second
            while (idx < pairs.size && pairs[idx].second == thr) {
                if (pairs[idx].first == 1) tp++ else fp++
                idx++
            }
            val tpr = tp.toDouble() / nPos
            val fpr = fp.toDouble() / nNeg
            points.add(RocPoint(thr, fpr, tpr, tpr - fpr))
        }
        if (points.last().fpr < 1.0 || points.last().tpr < 1.0) {
            points.add(RocPoint(Double.NEGATIVE_INFINITY, 1.0, 1.0, 0.0))
        }

        // Trapezoidal AUC
        var auc = 0.0
        for (i in 1 until points.size) {
            val dx = points[i].fpr - points[i - 1].fpr
            auc += 0.5 * (points[i].tpr + points[i - 1].tpr) * dx
        }
        val best = points.filter { it.threshold.isFinite() }.maxByOrNull { it.youdenJ } ?: points.first()
        return RocResult(
            auc = auc.coerceIn(0.0, 1.0),
            bestThreshold = best.threshold,
            bestTpr = best.tpr,
            bestFpr = best.fpr,
            bestYoudenJ = best.youdenJ,
            nPos = nPos,
            nNeg = nNeg,
            points = points
        )
    }

    fun buildRocPlotScene(res: RocResult, title: String = "Kurva ROC & AUC"): ExportFigureScene {
        val w = 380.0; val h = 290.0
        val padL = 48.0; val padR = 24.0; val padT = 44.0; val padB = 38.0
        val pw = w - padL - padR; val ph = h - padT - padB
        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(padL, 20.0, title, fontSizePt = 10.5, bold = true))
        prims.add(
            ExportFigurePrimitive.Label(
                padL, 32.0,
                "AUC = ${fmt(res.auc)} · Youden J = ${fmt(res.bestYoudenJ)} (cutoff = ${fmt(res.bestThreshold, 2)})",
                fontSizePt = 7.2, isMuted = true
            )
        )
        prims.add(ExportFigurePrimitive.Line(padL, padT, padL, padT + ph, strokeWidthPt = 0.9))
        prims.add(ExportFigurePrimitive.Line(padL, padT + ph, padL + pw, padT + ph, strokeWidthPt = 0.9))
        prims.add(ExportFigurePrimitive.Line(padL, padT + ph, padL + pw, padT, strokeWidthPt = 0.9, dashed = true))

        val coords = res.points.map { pt ->
            (padL + pt.fpr * pw) to (padT + ph - pt.tpr * ph)
        }
        prims.add(ExportFigurePrimitive.Polyline(coords, colorIndex = 0, strokeWidthPt = 2.0))
        val bx = padL + res.bestFpr * pw
        val by = padT + ph - res.bestTpr * ph
        prims.add(ExportFigurePrimitive.Circle(bx, by, 4.0, fillIndex = 1))
        prims.add(ExportFigurePrimitive.Label(padL + pw / 2.0, h - 10.0, "1 − Specificity (FPR)", fontSizePt = 7.2, anchor = "middle"))
        prims.add(ExportFigurePrimitive.Label(padL - 6.0, padT + 4.0, "1.0", fontSizePt = 6.5, anchor = "end", isMuted = true))
        prims.add(ExportFigurePrimitive.Label(padL - 6.0, padT + ph, "0.0", fontSizePt = 6.5, anchor = "end", isMuted = true))
        return ExportFigureScene(
            title = title,
            subtitle = "AUC = ${fmt(res.auc)}",
            caption = "Kurva ROC (n+ = ${res.nPos}, n− = ${res.nNeg}); AUC = ${fmt(res.auc)}, titik potong optimal = ${fmt(res.bestThreshold, 2)}.",
            sourceFootnote = "AUC dihitung dengan aturan trapesium.",
            designWidthPt = w, designHeightPt = h, primitives = prims
        )
    }

    // ---- ICC(2,1) & ICC(3,1) via Two-Way ANOVA Mean Squares ----
    fun computeIccTwoWay(rows: List<List<Double>>): IccTwoWayResult? {
        val n = rows.size
        if (n < 3) return null
        val k = rows.first().size
        if (k < 2 || rows.any { it.size != k }) return null
        val grandMean = rows.flatten().average()
        val rowMeans = rows.map { it.average() }
        val colMeans = (0 until k).map { j -> rows.map { it[j] }.average() }

        val ssRows = k * rowMeans.sumOf { (it - grandMean).pow(2) }
        val ssCols = n * colMeans.sumOf { (it - grandMean).pow(2) }
        var ssTotal = 0.0
        for (i in 0 until n) for (j in 0 until k) ssTotal += (rows[i][j] - grandMean).pow(2)
        val ssError = max(0.0, ssTotal - ssRows - ssCols)

        val msR = ssRows / (n - 1.0)
        val msC = ssCols / (k - 1.0)
        val msE = ssError / ((n - 1.0) * (k - 1.0))

        val denom31 = msR + (k - 1.0) * msE
        val icc31 = if (denom31 <= 1e-12) 0.0 else ((msR - msE) / denom31).coerceIn(-1.0, 1.0)

        val denom21 = msR + (k - 1.0) * msE + (k.toDouble() / n.toDouble()) * (msC - msE)
        val icc21 = if (denom21 <= 1e-12) 0.0 else ((msR - msE) / denom21).coerceIn(-1.0, 1.0)

        val interp = when {
            icc21 >= 0.90 -> "Sangat baik (≥ 0.90)"
            icc21 >= 0.75 -> "Baik (0.75–0.89)"
            icc21 >= 0.50 -> "Sedang (0.50–0.74)"
            else -> "Rendah (< 0.50)"
        }
        return IccTwoWayResult(icc21, icc31, msR, msC, msE, interp)
    }

    // ---- Extended Power Analyses (ANOVA, r, Chi-Square, Regression f²) ----
    fun powerOneWayAnova(effectF: Double, groups: Int = 3, alpha: Double = 0.05, targetPower: Double = 0.80): PowerAnalysisResult {
        val k = groups.coerceIn(2, 12)
        val f = abs(effectF).coerceAtLeast(0.05)
        val a = alpha.coerceIn(0.001, 0.20)
        val pwr = targetPower.coerceIn(0.50, 0.99)
        val df1 = (k - 1).toDouble()
        var nPerGroup = 2
        while (nPerGroup <= 2000) {
            val totalN = nPerGroup * k
            val df2 = (totalN - k).toDouble()
            val lambda = totalN * f * f
            val fCrit = findFCrit(a, df1, df2)
            val achieved = nonCentralFPower(fCrit, df1, df2, lambda)
            if (achieved >= pwr) {
                return PowerAnalysisResult(
                    testLabel = "One-Way ANOVA ($k kelompok)",
                    mode = "A priori",
                    sampleSizeN = totalN,
                    power = achieved,
                    effectSize = f,
                    alpha = a,
                    note = "$nPerGroup per kelompok (total N = $totalN, λ = ${fmt(lambda, 2)})."
                )
            }
            nPerGroup++
        }
        return PowerAnalysisResult("One-Way ANOVA ($k kelompok)", "A priori", 2000 * k, pwr, f, a, "Melebihi batas pencarian 2000/kelompok.")
    }

    fun powerCorrelationR(effectR: Double, alpha: Double = 0.05, targetPower: Double = 0.80): PowerAnalysisResult {
        val r = abs(effectR).coerceIn(0.05, 0.98)
        val a = alpha.coerceIn(0.001, 0.20)
        val pwr = targetPower.coerceIn(0.50, 0.99)
        val zA = SampleSizeCalculator.normalQuantile(1.0 - a / 2.0)
        val zB = SampleSizeCalculator.normalQuantile(pwr)
        val c = 0.5 * kotlin.math.ln((1.0 + r) / (1.0 - r))
        val n = ceil(((zA + zB) / c).pow(2) + 3.0).toInt().coerceAtLeast(4)
        return PowerAnalysisResult(
            testLabel = "Korelasi Pearson (r)",
            mode = "A priori",
            sampleSizeN = n,
            power = pwr,
            effectSize = r,
            alpha = a,
            note = "Fisher z = ${fmt(c, 3)} → N = $n."
        )
    }

    fun powerChiSquare(effectW: Double, df: Int = 1, alpha: Double = 0.05, targetPower: Double = 0.80): PowerAnalysisResult {
        val w = abs(effectW).coerceAtLeast(0.05)
        val safeDf = df.coerceIn(1, 20).toDouble()
        val a = alpha.coerceIn(0.001, 0.20)
        val pwr = targetPower.coerceIn(0.50, 0.99)
        val chiCrit = findChiSqCrit(a, safeDf)
        var n = 4
        while (n <= 10000) {
            val lambda = n * w * w
            val achieved = nonCentralChiSqUpper(chiCrit, safeDf, lambda)
            if (achieved >= pwr) {
                return PowerAnalysisResult(
                    testLabel = "Chi-Square (df = ${safeDf.toInt()})",
                    mode = "A priori",
                    sampleSizeN = n,
                    power = achieved,
                    effectSize = w,
                    alpha = a,
                    note = "Cohen's w = ${fmt(w, 2)}, λ = ${fmt(lambda, 2)}."
                )
            }
            n++
        }
        return PowerAnalysisResult("Chi-Square (df = ${safeDf.toInt()})", "A priori", 10000, pwr, w, a, "Melebihi batas 10.000 sampel.")
    }

    fun powerRegressionF2(effectF2: Double, predictors: Int = 3, alpha: Double = 0.05, targetPower: Double = 0.80): PowerAnalysisResult {
        val f2 = abs(effectF2).coerceAtLeast(0.02)
        val u = predictors.coerceIn(1, 20).toDouble()
        val a = alpha.coerceIn(0.001, 0.20)
        val pwr = targetPower.coerceIn(0.50, 0.99)
        var n = predictors + 4
        while (n <= 10000) {
            val v = (n - predictors - 1).toDouble()
            val lambda = n * f2
            val fCrit = findFCrit(a, u, v)
            val achieved = nonCentralFPower(fCrit, u, v, lambda)
            if (achieved >= pwr) {
                return PowerAnalysisResult(
                    testLabel = "Regresi Berganda ($predictors prediktor)",
                    mode = "A priori",
                    sampleSizeN = n,
                    power = achieved,
                    effectSize = f2,
                    alpha = a,
                    note = "Cohen's f² = ${fmt(f2, 2)}, df=(${predictors}, ${v.toInt()}), λ = ${fmt(lambda, 2)}."
                )
            }
            n++
        }
        return PowerAnalysisResult("Regresi Berganda", "A priori", 10000, pwr, f2, a, "Melebihi batas 10.000 sampel.")
    }

    // ---- Funnel Plot (Meta-Analysis Publication Bias Visual) ----
    fun buildFunnelPlotScene(res: MetaAnalysisResult, title: String = "Funnel Plot (Meta-Analisis)"): ExportFigureScene {
        val w = 400.0; val h = 270.0
        val padL = 50.0; val padR = 24.0; val padT = 44.0; val padB = 38.0
        val pw = w - padL - padR; val ph = h - padT - padB
        val maxSe = max(0.05, res.studies.maxOf { it.stdError } * 1.1)
        val minEff = min(res.studies.minOf { it.effect }, res.fixedEffect - 1.96 * maxSe)
        val maxEff = max(res.studies.maxOf { it.effect }, res.fixedEffect + 1.96 * maxSe)
        val spanEff = max(0.2, maxEff - minEff)

        fun xOf(e: Double) = padL + ((e - minEff) / spanEff) * pw
        fun yOf(se: Double) = padT + (se / maxSe) * ph // 0 SE (highest precision) at top

        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(padL, 20.0, title, fontSizePt = 10.5, bold = true))
        prims.add(ExportFigurePrimitive.Label(padL, 32.0, "k=${res.k} · Pooled (FE)=${fmt(res.fixedEffect, 3)} · Segitiga 95% pseudo-CI", fontSizePt = 7.0, isMuted = true))
        prims.add(ExportFigurePrimitive.Line(padL, padT, padL, padT + ph, strokeWidthPt = 0.85))
        prims.add(ExportFigurePrimitive.Line(padL, padT + ph, padL + pw, padT + ph, strokeWidthPt = 0.85))

        // Pseudo 95% CI funnel lines
        val xCenterTop = xOf(res.fixedEffect)
        prims.add(ExportFigurePrimitive.Line(xCenterTop, yOf(0.0), xCenterTop, yOf(maxSe), strokeWidthPt = 0.9, dashed = true))
        prims.add(ExportFigurePrimitive.Line(xCenterTop, yOf(0.0), xOf(res.fixedEffect - 1.96 * maxSe).coerceIn(padL, padL + pw), yOf(maxSe), colorIndex = 1, strokeWidthPt = 0.9, dashed = true))
        prims.add(ExportFigurePrimitive.Line(xCenterTop, yOf(0.0), xOf(res.fixedEffect + 1.96 * maxSe).coerceIn(padL, padL + pw), yOf(maxSe), colorIndex = 1, strokeWidthPt = 0.9, dashed = true))

        res.studies.forEach { st ->
            prims.add(ExportFigurePrimitive.Circle(xOf(st.effect), yOf(st.stdError), 3.2, fillIndex = 0))
        }
        prims.add(ExportFigurePrimitive.Label(padL + pw / 2.0, h - 10.0, "Ukuran Efek", fontSizePt = 7.2, anchor = "middle"))
        prims.add(ExportFigurePrimitive.Label(padL - 5.0, padT + 4.0, "0.00", fontSizePt = 6.5, anchor = "end", isMuted = true))
        prims.add(ExportFigurePrimitive.Label(padL - 5.0, padT + ph, fmt(maxSe, 2), fontSizePt = 6.5, anchor = "end", isMuted = true))

        return ExportFigureScene(
            title = title,
            subtitle = "SE vs Effect Size",
            caption = "Funnel plot ${res.k} studi; simetri titik terhadap garis pooled mengindikasikan rendahnya bias publikasi.",
            sourceFootnote = "Sumbu vertikal dibalik (presisi tinggi di puncak).",
            designWidthPt = w, designHeightPt = h, primitives = prims
        )
    }

    // ---- Helpers ----
    internal fun chiSqUpperDf(x: Double, df: Double): Double {
        if (x <= 0.0 || df <= 0.0) return 1.0
        val z = ((x / df).pow(1.0 / 3.0) - (1.0 - 2.0 / (9.0 * df))) / sqrt(2.0 / (9.0 * df))
        return (1.0 - SampleSizeCalculator.normalCdf(z)).coerceIn(0.0, 1.0)
    }

    private fun findChiSqCrit(alpha: Double, df: Double): Double {
        val z = SampleSizeCalculator.normalQuantile(1.0 - alpha)
        val term = 1.0 - 2.0 / (9.0 * df) + z * sqrt(2.0 / (9.0 * df))
        return df * term.coerceAtLeast(0.01).pow(3)
    }

    private fun nonCentralChiSqUpper(x: Double, df: Double, lambda: Double): Double {
        // Patnaik two-moment central chi-square approximation
        val c = (df + 2.0 * lambda) / max(1e-9, df + lambda)
        val dfStar = (df + lambda).pow(2) / max(1e-9, df + 2.0 * lambda)
        return chiSqUpperDf(x / c, dfStar)
    }

    private fun findFCrit(alpha: Double, df1: Double, df2: Double): Double {
        var lo = 0.0
        var hi = 50.0
        while (StatisticsStudioEngine.fUpperP(hi, df1, df2) > alpha && hi < 5000.0) hi *= 2.0
        repeat(50) {
            val mid = 0.5 * (lo + hi)
            if (StatisticsStudioEngine.fUpperP(mid, df1, df2) > alpha) lo = mid else hi = mid
        }
        return 0.5 * (lo + hi)
    }

    private fun nonCentralFPower(fCrit: Double, df1: Double, df2: Double, lambda: Double): Double {
        // Patnaik approximation: F(df1, df2, lambda) ≈ c * F(df1*, df2)
        val c = (df1 + lambda) / df1
        val df1Star = (df1 + lambda).pow(2) / max(1e-9, df1 + 2.0 * lambda)
        return StatisticsStudioEngine.fUpperP(fCrit / c, df1Star, df2)
    }

    fun fmt(v: Double, digits: Int = 3): String =
        if (v.isFinite()) String.format(Locale.US, "%.${digits}f", v) else "—"
}
