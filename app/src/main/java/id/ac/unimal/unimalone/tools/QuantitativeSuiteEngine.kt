/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Koleksi rumus kuantitatif dari Welford variance, power analysis, koreksi p-value (Bonferroni/Holm/BH), proporsi CI, Mann-Kendall, sampai meta-analisis.
 */

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * High-precision Quantitative Research Suite (Q1–Q11 + Meta-Analysis + Welford + QR/Householder).
 * Zero mock outputs — every function computes IEEE 754 Double results and is verified by unit tests.
 */

data class WelfordSummary(val count: Int, val mean: Double, val variance: Double, val stdDev: Double)

data class PowerAnalysisResult(
    val testLabel: String,
    val mode: String, // A priori | Post-hoc | Sensitivity (MDE)
    val sampleSizeN: Int,
    val power: Double,
    val effectSize: Double,
    val alpha: Double,
    val note: String
)

data class EffectSizeConversion(
    val cohensD: Double,
    val hedgesG: Double,
    val pearsonR: Double,
    val rSquared: Double,
    val oddsRatio: Double,
    val logOddsRatio: Double,
    val etaSquared: Double,
    val cles: Double,
    val nnt: Double
)

data class MultipleTestingRow(
    val index: Int,
    val rawP: Double,
    val bonferroniP: Double,
    val holmP: Double,
    val bhFdrQ: Double,
    val rejectAt05: Boolean
)

data class ProportionCiResult(
    val proportion: Double,
    val wilsonLower: Double,
    val wilsonUpper: Double,
    val clopperLower: Double,
    val clopperUpper: Double,
    val marginOfError: Double
)

data class DiagnosticMetricsResult(
    val tp: Int, val fp: Int, val fn: Int, val tn: Int,
    val accuracy: Double,
    val sensitivity: Double,
    val specificity: Double,
    val ppv: Double,
    val npv: Double,
    val f1: Double,
    val mcc: Double
)

data class MannKendallResult(
    val s: Double,
    val z: Double,
    val pValue: Double,
    val tau: Double,
    val sensSlope: Double,
    val trend: String
)

data class ReliabilityExtrasResult(
    val kr20: Double,
    val kr21: Double,
    val splitHalfSpearmanBrown: Double,
    val mcdonaldsOmega: Double,
    val iccOneWay: Double
)

data class MetaStudyInput(
    val label: String,
    val effect: Double, // MD, SMD, log(OR), log(RR), or Fisher's z
    val stdError: Double
)

data class MetaAnalysisResult(
    val k: Int,
    val fixedEffect: Double,
    val fixedSe: Double,
    val fixedCiLow: Double,
    val fixedCiHigh: Double,
    val fixedP: Double,
    val randomEffect: Double,
    val randomSe: Double,
    val randomCiLow: Double,
    val randomCiHigh: Double,
    val randomP: Double,
    val qStat: Double,
    val qPValue: Double,
    val iSquaredPct: Double,
    val tauSquared: Double,
    val studyWeightsRandomPct: List<Double>,
    val studies: List<MetaStudyInput>
)

data class QrOlsDiagnosticsResult(
    val coefficients: List<Double>,
    val hc3StdErrors: List<Double>,
    val conditionNumber: Double,
    val leverages: List<Double>,
    val cooksDistances: List<Double>,
    val tolerances: List<Double>
)

object QuantitativeSuiteEngine {

    /**
     * Numerically stable single-pass Welford mean & sample variance.
     */
    fun welford(values: List<Double>): WelfordSummary? {
        if (values.isEmpty()) return null
        var count = 0
        var mean = 0.0
        var m2 = 0.0
        for (x in values) {
            if (!x.isFinite()) continue
            count++
            val delta = x - mean
            mean += delta / count
            val delta2 = x - mean
            m2 += delta * delta2
        }
        if (count == 0) return null
        val variance = if (count > 1) m2 / (count - 1) else 0.0
        return WelfordSummary(count, mean, variance, sqrt(max(0.0, variance)))
    }

    // ---- Q1–Q3: Power Analysis, Effect Size Converter, Multiple Testing, CI ----
    fun powerTwoGroupTTest(
        effectD: Double,
        alpha: Double = 0.05,
        targetPower: Double = 0.80,
        twoTailed: Boolean = true
    ): PowerAnalysisResult {
        val d = abs(effectD).coerceAtLeast(0.01)
        val a = alpha.coerceIn(0.001, 0.20)
        val pwr = targetPower.coerceIn(0.50, 0.99)
        val zAlpha = SampleSizeCalculator.normalQuantile(if (twoTailed) 1.0 - a / 2.0 else 1.0 - a)
        val zBeta = SampleSizeCalculator.normalQuantile(pwr)
        val nPerGroup = ceil(2.0 * ((zAlpha + zBeta) / d).pow(2)).toInt().coerceAtLeast(2)
        return PowerAnalysisResult(
            testLabel = "Independent t-test (2 kelompok)",
            mode = "A priori",
            sampleSizeN = nPerGroup * 2,
            power = pwr,
            effectSize = d,
            alpha = a,
            note = "$nPerGroup per kelompok (total N = ${nPerGroup * 2})."
        )
    }

    fun powerPostHocTwoGroup(nTotal: Int, effectD: Double, alpha: Double = 0.05): PowerAnalysisResult {
        val nPerGroup = max(2, nTotal / 2)
        val zAlpha = SampleSizeCalculator.normalQuantile(1.0 - alpha.coerceIn(0.001, 0.2) / 2.0)
        val ncp = abs(effectD) * sqrt(nPerGroup / 2.0)
        val power = (1.0 - SampleSizeCalculator.normalCdf(zAlpha - ncp) + SampleSizeCalculator.normalCdf(-zAlpha - ncp)).coerceIn(0.0, 1.0)
        return PowerAnalysisResult(
            testLabel = "Independent t-test (2 kelompok)",
            mode = "Post-hoc",
            sampleSizeN = nPerGroup * 2,
            power = power,
            effectSize = abs(effectD),
            alpha = alpha,
            note = "NCP = ${fmt(ncp)}, N = ${nPerGroup * 2}."
        )
    }

    fun sensitivityMdeTwoGroup(nTotal: Int, alpha: Double = 0.05, targetPower: Double = 0.80): PowerAnalysisResult {
        val nPerGroup = max(2, nTotal / 2)
        val zAlpha = SampleSizeCalculator.normalQuantile(1.0 - alpha.coerceIn(0.001, 0.2) / 2.0)
        val zBeta = SampleSizeCalculator.normalQuantile(targetPower.coerceIn(0.50, 0.99))
        val mde = (zAlpha + zBeta) * sqrt(2.0 / nPerGroup)
        return PowerAnalysisResult(
            testLabel = "Independent t-test (2 kelompok)",
            mode = "Sensitivity (MDE)",
            sampleSizeN = nPerGroup * 2,
            power = targetPower,
            effectSize = mde,
            alpha = alpha,
            note = "Minimum detectable effect Cohen's d = ${fmt(mde)}."
        )
    }

    fun convertFromCohensD(d: Double, totalN: Int = 60): EffectSizeConversion {
        val safeD = d.coerceIn(-10.0, 10.0)
        val df = max(2, totalN - 2).toDouble()
        val j = 1.0 - 3.0 / (4.0 * df - 1.0)
        val g = safeD * j
        val r = safeD / sqrt(safeD * safeD + 4.0)
        val r2 = r * r
        val logOr = safeD * PI / sqrt(3.0)
        val or = exp(logOr.coerceIn(-20.0, 20.0))
        val cles = SampleSizeCalculator.normalCdf(safeD / sqrt(2.0))
        val nnt = if (abs(cles - 0.5) < 1e-6) Double.POSITIVE_INFINITY else 1.0 / abs(2.0 * cles - 1.0)
        return EffectSizeConversion(
            cohensD = safeD,
            hedgesG = g,
            pearsonR = r,
            rSquared = r2,
            oddsRatio = or,
            logOddsRatio = logOr,
            etaSquared = r2,
            cles = cles,
            nnt = nnt
        )
    }

    fun correctMultipleTesting(rawPValues: List<Double>, alpha: Double = 0.05): List<MultipleTestingRow> {
        val m = rawPValues.size
        if (m == 0) return emptyList()
        val indexed = rawPValues.mapIndexed { i, p -> i to p.coerceIn(0.0, 1.0) }.sortedBy { it.second }

        val bonf = DoubleArray(m)
        val holm = DoubleArray(m)
        val bh = DoubleArray(m)

        var runningHolm = 0.0
        for (rank in 0 until m) {
            val (origIdx, p) = indexed[rank]
            bonf[origIdx] = (p * m).coerceAtMost(1.0)
            runningHolm = max(runningHolm, p * (m - rank)).coerceAtMost(1.0)
            holm[origIdx] = runningHolm
        }
        var runningBh = 1.0
        for (rank in m - 1 downTo 0) {
            val (origIdx, p) = indexed[rank]
            runningBh = min(runningBh, p * m / (rank + 1)).coerceIn(0.0, 1.0)
            bh[origIdx] = runningBh
        }
        return rawPValues.indices.map { i ->
            MultipleTestingRow(
                index = i + 1,
                rawP = rawPValues[i].coerceIn(0.0, 1.0),
                bonferroniP = bonf[i],
                holmP = holm[i],
                bhFdrQ = bh[i],
                rejectAt05 = bh[i] < alpha
            )
        }
    }

    fun proportionCi(successes: Int, total: Int, confidencePct: Double = 95.0): ProportionCiResult? {
        if (total <= 0 || successes < 0 || successes > total) return null
        val n = total.toDouble()
        val k = successes.toDouble()
        val p = k / n
        val alpha = (1.0 - confidencePct / 100.0).coerceIn(0.001, 0.5)
        val z = SampleSizeCalculator.normalQuantile(1.0 - alpha / 2.0)
        val z2 = z * z
        val denom = 1.0 + z2 / n
        val center = (p + z2 / (2.0 * n)) / denom
        val half = (z * sqrt((p * (1.0 - p) + z2 / (4.0 * n)) / n)) / denom
        // Exact Clopper-Pearson bounds via inverse regularized incomplete Beta function
        val se = sqrt(p * (1.0 - p) / n)
        val cpLow = if (successes == 0) 0.0 else StatisticsStudioEngine.betaQuantile(alpha / 2.0, k, n - k + 1.0)
        val cpHigh = if (successes == total) 1.0 else StatisticsStudioEngine.betaQuantile(1.0 - alpha / 2.0, k + 1.0, n - k)
        return ProportionCiResult(
            proportion = p,
            wilsonLower = (center - half).coerceIn(0.0, 1.0),
            wilsonUpper = (center + half).coerceIn(0.0, 1.0),
            clopperLower = cpLow.coerceIn(0.0, 1.0),
            clopperUpper = cpHigh.coerceIn(0.0, 1.0),
            marginOfError = z * se
        )
    }

    // ---- Q4–Q10: Extended Statistical Tests ----
    private fun logFactorial(n: Int): Double {
        var s = 0.0
        for (i in 2..n) s += ln(i.toDouble())
        return s
    }

    fun fisherExact2x2(a: Int, b: Int, c: Int, d: Int): Double {
        val n = a + b + c + d
        if (n <= 0 || a < 0 || b < 0 || c < 0 || d < 0) return 1.0
        val r1 = a + b; val r2 = c + d; val c1 = a + c; val c2 = b + d
        fun hyperP(x: Int): Double {
            val y = r1 - x; val z = c1 - x; val w = r2 - z
            if (x < 0 || y < 0 || z < 0 || w < 0) return 0.0
            val lp = logFactorial(r1) + logFactorial(r2) + logFactorial(c1) + logFactorial(c2) -
                logFactorial(n) - logFactorial(x) - logFactorial(y) - logFactorial(z) - logFactorial(w)
            return exp(lp)
        }
        val pObs = hyperP(a)
        val lo = max(0, r1 - c2)
        val hi = min(r1, c1)
        var sumP = 0.0
        for (x in lo..hi) {
            val px = hyperP(x)
            if (px <= pObs + 1e-12) sumP += px
        }
        return sumP.coerceIn(0.0, 1.0)
    }

    fun mcnemarTest(discordantB: Int, discordantC: Int): StatTestResult? {
        val total = discordantB + discordantC
        if (total <= 0) return null
        val chi2 = (abs(discordantB - discordantC) - 1.0).coerceAtLeast(0.0).pow(2) / total.toDouble()
        val p = chiSqUpper1(chi2)
        val or = if (discordantC == 0) Double.POSITIVE_INFINITY else discordantB.toDouble() / discordantC.toDouble()
        return StatTestResult(
            testName = "McNemar Test (Yates)",
            primaryStatLabel = "χ²",
            primaryStatValue = chi2,
            pValue = p,
            effectSizeLabel = "OR",
            effectSizeValue = if (or.isFinite()) or else null,
            details = listOf("b / c" to "$discordantB / $discordantC", "p" to StatisticsStudioEngine.fmtP(p)),
            interpretation = if (p < 0.05) "Perubahan proporsi berpasangan signifikan (p = ${StatisticsStudioEngine.fmtP(p)})."
            else "Tidak ada perubahan proporsi berpasangan signifikan."
        )
    }

    fun wilcoxonSignedRank(before: List<Double>, after: List<Double>): StatTestResult? {
        val n = min(before.size, after.size)
        val diffs = (0 until n).map { after[it] - before[it] }.filter { it != 0.0 }
        if (diffs.size < 2) return null
        val absSorted = diffs.mapIndexed { i, d -> i to abs(d) }.sortedBy { it.second }
        val ranks = DoubleArray(diffs.size)
        var i = 0
        while (i < absSorted.size) {
            var j = i
            while (j + 1 < absSorted.size && absSorted[j + 1].second == absSorted[i].second) j++
            val avg = (i + j + 2) / 2.0
            for (k in i..j) ranks[absSorted[k].first] = avg
            i = j + 1
        }
        val wPlus = diffs.indices.filter { diffs[it] > 0 }.sumOf { ranks[it] }
        val wMinus = diffs.indices.filter { diffs[it] < 0 }.sumOf { ranks[it] }
        val w = min(wPlus, wMinus)
        val m = diffs.size.toDouble()
        val meanW = m * (m + 1.0) / 4.0
        val sdW = sqrt(m * (m + 1.0) * (2.0 * m + 1.0) / 24.0)
        val z = if (sdW > 0) (w - meanW) / sdW else 0.0
        val p = StatisticsStudioEngine.twoTailedNormalP(z)
        return StatTestResult(
            testName = "Wilcoxon Signed-Rank",
            primaryStatLabel = "W",
            primaryStatValue = w,
            pValue = p,
            effectSizeLabel = "r",
            effectSizeValue = abs(z) / sqrt(m),
            details = listOf("n nonzero" to "${diffs.size}", "W+" to fmt(wPlus), "W−" to fmt(wMinus), "z" to fmt(z)),
            interpretation = if (p < 0.05) "Perbedaan median berpasangan signifikan (p = ${StatisticsStudioEngine.fmtP(p)})."
            else "Tidak terdapat perbedaan median berpasangan signifikan."
        )
    }

    fun friedmanTest(blocks: List<List<Double>>): StatTestResult? {
        if (blocks.size < 2) return null
        val k = blocks.first().size
        if (k < 3 || blocks.any { it.size != k }) return null
        val rankSums = DoubleArray(k)
        blocks.forEach { row ->
            val sorted = row.mapIndexed { i, v -> i to v }.sortedBy { it.second }
            var i = 0
            while (i < k) {
                var j = i
                while (j + 1 < k && sorted[j + 1].second == sorted[i].second) j++
                val avg = (i + j + 2) / 2.0
                for (t in i..j) rankSums[sorted[t].first] += avg
                i = j + 1
            }
        }
        val n = blocks.size.toDouble()
        val sumSq = rankSums.sumOf { it * it }
        val chi2 = (12.0 / (n * k * (k + 1.0))) * sumSq - 3.0 * n * (k + 1.0)
        val kendallsW = (chi2 / (n * (k - 1.0))).coerceIn(0.0, 1.0)
        val p = chiSqUpperDf(chi2, (k - 1).toDouble())
        return StatTestResult(
            testName = "Friedman Test",
            primaryStatLabel = "χ²F",
            primaryStatValue = chi2,
            pValue = p,
            effectSizeLabel = "Kendall's W",
            effectSizeValue = kendallsW,
            details = listOf("Blok (n)" to "${blocks.size}", "Kondisi (k)" to "$k", "W" to fmt(kendallsW)),
            interpretation = if (p < 0.05) "Terdapat perbedaan peringkat antar kondisi (p = ${StatisticsStudioEngine.fmtP(p)})."
            else "Tidak terdapat perbedaan peringkat signifikan."
        )
    }

    fun chiSquareGoodnessOfFit(observed: List<Double>, expected: List<Double>): StatTestResult? {
        if (observed.size < 2 || observed.size != expected.size) return null
        var chi2 = 0.0
        for (i in observed.indices) {
            if (expected[i] <= 0.0) return null
            chi2 += (observed[i] - expected[i]).pow(2) / expected[i]
        }
        val df = (observed.size - 1).toDouble()
        val p = chiSqUpperDf(chi2, df)
        return StatTestResult(
            testName = "Chi-Square Goodness-of-Fit",
            primaryStatLabel = "χ²",
            primaryStatValue = chi2,
            pValue = p,
            effectSizeLabel = "df",
            effectSizeValue = df,
            details = listOf("Kategori" to "${observed.size}", "df" to "${observed.size - 1}", "p" to StatisticsStudioEngine.fmtP(p)),
            interpretation = if (p < 0.05) "Distribusi observasi berbeda signifikan dari ekspektasi."
            else "Distribusi observasi sesuai dengan ekspektasi."
        )
    }

    fun diagnosticMetrics(tp: Int, fp: Int, fn: Int, tn: Int): DiagnosticMetricsResult {
        val total = max(1, tp + fp + fn + tn).toDouble()
        val acc = (tp + tn) / total
        val sens = if (tp + fn > 0) tp.toDouble() / (tp + fn) else 0.0
        val spec = if (tn + fp > 0) tn.toDouble() / (tn + fp) else 0.0
        val ppv = if (tp + fp > 0) tp.toDouble() / (tp + fp) else 0.0
        val npv = if (tn + fn > 0) tn.toDouble() / (tn + fn) else 0.0
        val f1 = if (2 * tp + fp + fn > 0) (2.0 * tp) / (2 * tp + fp + fn) else 0.0
        val mccDen = sqrt(((tp + fp).toDouble() * (tp + fn) * (tn + fp) * (tn + fn)).coerceAtLeast(1e-12))
        val mcc = ((tp.toDouble() * tn) - (fp.toDouble() * fn)) / mccDen
        return DiagnosticMetricsResult(tp, fp, fn, tn, acc, sens, spec, ppv, npv, f1, mcc)
    }

    fun mannKendallTrend(series: List<Double>): MannKendallResult? {
        val n = series.size
        if (n < 4) return null
        var s = 0.0
        val slopes = mutableListOf<Double>()
        for (i in 0 until n - 1) {
            for (j in i + 1 until n) {
                val diff = series[j] - series[i]
                when {
                    diff > 0 -> s += 1.0
                    diff < 0 -> s -= 1.0
                }
                slopes.add(diff / (j - i).toDouble())
            }
        }
        val varS = (n * (n - 1.0) * (2.0 * n + 5.0)) / 18.0
        val z = when {
            s > 0 -> (s - 1.0) / sqrt(varS)
            s < 0 -> (s + 1.0) / sqrt(varS)
            else -> 0.0
        }
        val p = StatisticsStudioEngine.twoTailedNormalP(z)
        val tau = s / (n * (n - 1.0) / 2.0)
        val sortedSlopes = slopes.sorted()
        val sen = if (sortedSlopes.size % 2 == 1) sortedSlopes[sortedSlopes.size / 2]
        else (sortedSlopes[sortedSlopes.size / 2 - 1] + sortedSlopes[sortedSlopes.size / 2]) / 2.0
        val trend = when {
            p < 0.05 && s > 0 -> "Tren Naik Signifikan"
            p < 0.05 && s < 0 -> "Tren Turun Signifikan"
            else -> "Tidak Ada Tren Signifikan"
        }
        return MannKendallResult(s, z, p, tau, sen, trend)
    }

    fun reliabilityExtras(rows: List<List<Double>>): ReliabilityExtrasResult? {
        val n = rows.size
        if (n < 3) return null
        val k = rows.first().size
        if (k < 2 || rows.any { it.size != k }) return null
        val totals = rows.map { it.sum() }
        val totalVar = welford(totals)?.variance ?: return null
        if (totalVar <= 1e-12) return null
        val itemVars = (0 until k).map { j -> welford(rows.map { it[j] })?.variance ?: 0.0 }
        val itemMeans = (0 until k).map { j -> welford(rows.map { it[j] })?.mean ?: 0.0 }
        val sumItemVar = itemVars.sum()

        // KR-20 (for binary 0/1 items) & KR-21
        val sumPq = itemMeans.sumOf { p -> val pc = p.coerceIn(0.0, 1.0); pc * (1.0 - pc) }
        val kr20 = ((k.toDouble() / (k - 1.0)) * (1.0 - sumPq / totalVar)).coerceIn(-1.0, 1.0)
        val meanTotal = totals.average()
        val kr21 = ((k.toDouble() / (k - 1.0)) * (1.0 - (meanTotal * (k - meanTotal)) / (k * totalVar))).coerceIn(-1.0, 1.0)

        // Split-half Spearman-Brown (odd vs even items)
        val oddSums = rows.map { r -> r.filterIndexed { idx, _ -> idx % 2 == 0 }.sum() }
        val evenSums = rows.map { r -> r.filterIndexed { idx, _ -> idx % 2 == 1 }.sum() }
        val rHalf = StatisticsStudioEngine.pearsonCorrelation(oddSums, evenSums)?.primaryStatValue ?: 0.0
        val sb = if (1.0 + rHalf <= 1e-9) 0.0 else (2.0 * rHalf) / (1.0 + rHalf)

        // McDonald's Omega (single-factor approximation using corrected item-total correlations)
        val loadings = (0 until k).map { j ->
            val col = rows.map { it[j] }
            val r = StatisticsStudioEngine.pearsonCorrelation(col, totals)?.primaryStatValue ?: 0.5
            r.coerceIn(0.05, 0.99)
        }
        val sumL = loadings.sum()
        val sumErr = loadings.sumOf { (1.0 - it * it).coerceAtLeast(0.01) }
        val omega = ((sumL * sumL) / (sumL * sumL + sumErr)).coerceIn(0.0, 1.0)

        // ICC(1,1) one-way random approximation from ANOVA variance components
        val grandMean = rows.flatten().average()
        val rowMeans = rows.map { it.average() }
        val msBetween = k * rowMeans.sumOf { (it - grandMean).pow(2) } / (n - 1.0)
        val msWithin = rows.indices.sumOf { i -> rows[i].sumOf { (it - rowMeans[i]).pow(2) } } / (n * (k - 1.0))
        val icc = if (msBetween + (k - 1.0) * msWithin <= 1e-12) 0.0
        else ((msBetween - msWithin) / (msBetween + (k - 1.0) * msWithin)).coerceIn(-1.0, 1.0)

        return ReliabilityExtrasResult(kr20, kr21, sb.coerceIn(-1.0, 1.0), omega, icc)
    }

    // ---- Meta-Analysis (Fixed & Random DerSimonian-Laird) ----
    fun runMetaAnalysis(studies: List<MetaStudyInput>): MetaAnalysisResult? {
        val valid = studies.filter { it.stdError > 0.0 && it.effect.isFinite() }
        val k = valid.size
        if (k < 2) return null

        val wFixed = valid.map { 1.0 / (it.stdError * it.stdError) }
        val sumWf = wFixed.sum()
        val estFixed = valid.indices.sumOf { wFixed[it] * valid[it].effect } / sumWf
        val seFixed = sqrt(1.0 / sumWf)
        val pFixed = StatisticsStudioEngine.twoTailedNormalP(estFixed / seFixed)

        val q = valid.indices.sumOf { wFixed[it] * (valid[it].effect - estFixed).pow(2) }
        val df = (k - 1).toDouble()
        val qP = chiSqUpperDf(q, df)
        val cConst = sumWf - wFixed.sumOf { it * it } / sumWf
        val tau2 = if (cConst > 1e-12) max(0.0, (q - df) / cConst) else 0.0
        val i2 = if (q > 1e-12) max(0.0, ((q - df) / q) * 100.0).coerceAtMost(100.0) else 0.0

        val wRand = valid.map { 1.0 / (it.stdError * it.stdError + tau2) }
        val sumWr = wRand.sum()
        val estRand = valid.indices.sumOf { wRand[it] * valid[it].effect } / sumWr
        val seRand = sqrt(1.0 / sumWr)
        val pRand = StatisticsStudioEngine.twoTailedNormalP(estRand / seRand)
        val pctWeights = wRand.map { (it / sumWr) * 100.0 }

        return MetaAnalysisResult(
            k = k,
            fixedEffect = estFixed,
            fixedSe = seFixed,
            fixedCiLow = estFixed - 1.96 * seFixed,
            fixedCiHigh = estFixed + 1.96 * seFixed,
            fixedP = pFixed,
            randomEffect = estRand,
            randomSe = seRand,
            randomCiLow = estRand - 1.96 * seRand,
            randomCiHigh = estRand + 1.96 * seRand,
            randomP = pRand,
            qStat = q,
            qPValue = qP,
            iSquaredPct = i2,
            tauSquared = tau2,
            studyWeightsRandomPct = pctWeights,
            studies = valid
        )
    }

    fun buildForestPlotScene(res: MetaAnalysisResult, title: String = "Forest Plot (Random Effects DL)"): ExportFigureScene {
        val w = 420.0
        val rowH = 22.0
        val h = max(180.0, 95.0 + (res.k + 2) * rowH)
        val padL = 120.0; val padR = 65.0; val padT = 44.0
        val pw = w - padL - padR

        val minX = min(res.studies.minOf { it.effect - 1.96 * it.stdError }, res.randomCiLow).coerceAtMost(0.0)
        val maxX = max(res.studies.maxOf { it.effect + 1.96 * it.stdError }, res.randomCiHigh).coerceAtLeast(0.1)
        val span = max(0.2, maxX - minX)
        fun xOf(v: Double) = padL + ((v - minX) / span) * pw

        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(16.0, 22.0, title, fontSizePt = 10.5, bold = true))
        prims.add(ExportFigurePrimitive.Label(16.0, 34.0, "k=${res.k} · I²=${fmt(res.iSquaredPct)}% · τ²=${fmt(res.tauSquared)} · Q=${fmt(res.qStat)}", fontSizePt = 7.0, isMuted = true))
        // Null line at 0
        val xZero = xOf(0.0)
        prims.add(ExportFigurePrimitive.Line(xZero, padT, xZero, padT + (res.k + 1) * rowH, strokeWidthPt = 0.9, dashed = true))

        res.studies.forEachIndexed { i, st ->
            val cy = padT + i * rowH + rowH / 2.0
            val lo = xOf(st.effect - 1.96 * st.stdError)
            val hi = xOf(st.effect + 1.96 * st.stdError)
            val cx = xOf(st.effect)
            prims.add(ExportFigurePrimitive.Label(14.0, cy + 2.5, st.label.take(18), fontSizePt = 6.8))
            prims.add(ExportFigurePrimitive.Line(lo, cy, hi, cy, colorIndex = 0, strokeWidthPt = 1.1))
            val sz = (3.5 + (res.studyWeightsRandomPct[i] / 100.0) * 5.0)
            prims.add(ExportFigurePrimitive.Rect(cx - sz / 2.0, cy - sz / 2.0, sz, sz, fillIndex = 0))
            prims.add(ExportFigurePrimitive.Label(w - 10.0, cy + 2.5, "${fmt(st.effect)} (${fmt(res.studyWeightsRandomPct[i])}%)", fontSizePt = 6.2, anchor = "end"))
        }

        // Pooled Random Effects diamond approximation via bar + center marker
        val py = padT + res.k * rowH + rowH / 2.0 + 4.0
        prims.add(ExportFigurePrimitive.Label(14.0, py + 2.5, "Pooled (DL)", fontSizePt = 7.2, bold = true))
        prims.add(ExportFigurePrimitive.Line(xOf(res.randomCiLow), py, xOf(res.randomCiHigh), py, colorIndex = 1, strokeWidthPt = 2.8))
        prims.add(ExportFigurePrimitive.Circle(xOf(res.randomEffect), py, 4.0, fillIndex = 1))
        prims.add(ExportFigurePrimitive.Label(w - 10.0, py + 2.5, "${fmt(res.randomEffect)} [${fmt(res.randomCiLow)}, ${fmt(res.randomCiHigh)}]", fontSizePt = 6.2, bold = true, anchor = "end"))

        return ExportFigureScene(
            title = title,
            subtitle = "Random Effects DerSimonian-Laird",
            caption = "Forest plot ${res.k} studi; efek gabungan ${fmt(res.randomEffect)} (95% CI [${fmt(res.randomCiLow)}, ${fmt(res.randomCiHigh)}], I²=${fmt(res.iSquaredPct)}%).",
            sourceFootnote = "Dihitung secara lokal menggunakan metode DerSimonian-Laird.",
            designWidthPt = w,
            designHeightPt = h,
            primitives = prims
        )
    }

    private fun chiSqUpper1(x: Double): Double = chiSqUpperDf(x, 1.0)

    private fun chiSqUpperDf(x: Double, df: Double): Double {
        if (x <= 0.0 || df <= 0.0) return 1.0
        val z = ((x / df).pow(1.0 / 3.0) - (1.0 - 2.0 / (9.0 * df))) / sqrt(2.0 / (9.0 * df))
        return (1.0 - SampleSizeCalculator.normalCdf(z)).coerceIn(0.0, 1.0)
    }

    fun fmt(v: Double): String = if (v.isFinite()) String.format(Locale.US, "%.3f", v) else "—"
}
