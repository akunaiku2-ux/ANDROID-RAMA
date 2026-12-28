/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Mesin hitung ukuran sampel untuk berbagai rumus klasik (Slovin, Cochran, Lemeshow, dll.) lengkap titik kurva power buat divisualisasikan.
 */

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

enum class SampleMethodCategory(val label: String) {
    GENERAL("Survei Umum"),
    INFERENTIAL("Uji Statistik (G*Power)")
}

enum class SampleMethod(
    val label: String,
    val shortFormula: String,
    val category: SampleMethodCategory,
    val description: String
) {
    SLOVIN(
        label = "Slovin",
        shortFormula = "n = N / (1 + N·e²)",
        category = SampleMethodCategory.GENERAL,
        description = "Estimasi cepat ukuran sampel survei untuk populasi terhingga yang diketahui."
    ),
    COCHRAN(
        label = "Cochran",
        shortFormula = "n₀ = Z²·p(1−p) / e²",
        category = SampleMethodCategory.GENERAL,
        description = "Proporsi sampel untuk populasi besar/tak terhingga dengan koreksi populasi terhingga opsional."
    ),
    KREJCIE_MORGAN(
        label = "Krejcie–Morgan",
        shortFormula = "n = χ²·N·P(1−P) / [e²(N−1)+χ²P(1−P)]",
        category = SampleMethodCategory.GENERAL,
        description = "Rumus baku tabel Krejcie–Morgan berdasarkan distribusi chi-kuadrat (df = 1)."
    ),
    LEMESHOW(
        label = "Lemeshow",
        shortFormula = "n = Z²·p(1−p) / d²",
        category = SampleMethodCategory.GENERAL,
        description = "Umum dipakai di penelitian kesehatan & sosial ketika ukuran populasi tidak diketahui."
    ),
    T_TEST_INDEPENDENT(
        label = "Uji-t Independen",
        shortFormula = "Two-sample Cohen's d",
        category = SampleMethodCategory.INFERENTIAL,
        description = "Bandingkan rata-rata dua kelompok independen (setara G*Power t-tests)."
    ),
    T_TEST_PAIRED(
        label = "Uji-t Berpasangan",
        shortFormula = "Paired Cohen's dz",
        category = SampleMethodCategory.INFERENTIAL,
        description = "Bandingkan skor sebelum–sesudah pada subjek yang sama."
    ),
    T_TEST_ONE_SAMPLE(
        label = "Uji-t Satu Sampel",
        shortFormula = "One-sample Cohen's d",
        category = SampleMethodCategory.INFERENTIAL,
        description = "Uji rata-rata sampel terhadap nilai acuan/hipotesis."
    ),
    ANOVA_ONE_WAY(
        label = "ANOVA Satu Arah",
        shortFormula = "Fixed effects Cohen's f",
        category = SampleMethodCategory.INFERENTIAL,
        description = "Bandingkan rata-rata lebih dari dua kelompok (k ≥ 3)."
    ),
    PEARSON_CORRELATION(
        label = "Korelasi Pearson",
        shortFormula = "Fisher z-transform (r)",
        category = SampleMethodCategory.INFERENTIAL,
        description = "Uji kekuatan hubungan linear antara dua variabel kontinu."
    ),
    MULTIPLE_REGRESSION(
        label = "Regresi Berganda",
        shortFormula = "Cohen's f² = R² / (1−R²)",
        category = SampleMethodCategory.INFERENTIAL,
        description = "Uji signifikansi model regresi linear dengan u prediktor."
    ),
    TWO_PROPORTIONS(
        label = "Uji Proporsi (2 Kel.)",
        shortFormula = "Two-proportion z-test",
        category = SampleMethodCategory.INFERENTIAL,
        description = "Bandingkan proporsi keberhasilan/kejadian antara dua kelompok."
    )
}

data class PowerCurvePoint(
    val sampleSize: Int,
    val power: Double
)

data class SampleCalculationResult(
    val method: SampleMethod,
    val primarySampleSize: Int,
    val perGroupLine: String?,
    val adjustedWithDropout: Int,
    val dropoutPercent: Double,
    val achievedPower: Double?,
    val targetPower: Double?,
    val alpha: Double?,
    val criticalValue: Double?,
    val parameterSummary: List<Pair<String, String>>,
    val powerCurve: List<PowerCurvePoint>,
    val apaSummaryParagraph: String
)

object SampleSizeCalculator {

    /**
     * Acklam's rational approximation for the inverse standard normal CDF Φ⁻¹(p).
     * Maximum relative error < 1.15e-9 across (0, 1).
     */
    fun normalQuantile(p: Double): Double {
        val clamped = p.coerceIn(1e-12, 1.0 - 1e-12)
        val a = doubleArrayOf(
            -3.969683028665376e+01,
            2.209460984245205e+02,
            -2.759285104469687e+02,
            1.383577518672690e+02,
            -3.066479806614716e+01,
            2.506628277459239e+00
        )
        val b = doubleArrayOf(
            -5.447609879822406e+01,
            1.615858368580409e+02,
            -1.556989798598866e+02,
            6.680131188771972e+01,
            -1.328068155288572e+01
        )
        val c = doubleArrayOf(
            -7.784894002430293e-03,
            -3.223964580411365e-01,
            -2.400758277161838e+00,
            -2.549732539343734e+00,
            4.374664141464968e+00,
            2.938163982698783e+00
        )
        val d = doubleArrayOf(
            7.784695709041462e-03,
            3.224671290700398e-01,
            2.445134137142996e+00,
            3.754408661907416e+00
        )
        val pLow = 0.02425
        val pHigh = 1.0 - pLow
        return when {
            clamped < pLow -> {
                val q = sqrt(-2.0 * ln(clamped))
                (((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5]) /
                    ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1.0)
            }
            clamped <= pHigh -> {
                val q = clamped - 0.5
                val r = q * q
                (((((a[0] * r + a[1]) * r + a[2]) * r + a[3]) * r + a[4]) * r + a[5]) * q /
                    (((((b[0] * r + b[1]) * r + b[2]) * r + b[3]) * r + b[4]) * r + 1.0)
            }
            else -> {
                val q = sqrt(-2.0 * ln(1.0 - clamped))
                -(((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5]) /
                    ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1.0)
            }
        }
    }

    /**
     * Standard normal CDF Φ(x) using Abramowitz & Stegun 7.1.26 approximation (error < 7.5e-8).
     */
    fun normalCdf(x: Double): Double {
        val sign = if (x < 0) -1.0 else 1.0
        val z = abs(x) / sqrt(2.0)
        val t = 1.0 / (1.0 + 0.3275911 * z)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-z * z)
        return 0.5 * (1.0 + sign * y)
    }

    /**
     * Cornish-Fisher approximation for Student-t upper critical quantile t_{df, 1-p}.
     * Highly accurate for df >= 2 and matches G*Power tightly for practical sample sizes.
     */
    fun tQuantile(p: Double, df: Double): Double {
        val z = normalQuantile(p)
        if (df >= 500.0) return z
        val v = df.coerceAtLeast(1.0)
        val z2 = z * z
        val z3 = z2 * z
        val z5 = z3 * z2
        val z7 = z5 * z2
        val z9 = z7 * z2
        val g1 = (z3 + z) / (4.0 * v)
        val g2 = (5.0 * z5 + 16.0 * z3 + 3.0 * z) / (96.0 * v * v)
        val g3 = (3.0 * z7 + 19.0 * z5 + 17.0 * z3 - 15.0 * z) / (384.0 * v * v * v)
        val g4 = (79.0 * z9 + 776.0 * z7 + 1482.0 * z5 - 1920.0 * z3 - 945.0 * z) / (92160.0 * v.pow(4))
        return z + g1 + g2 + g3 + g4
    }

    private fun applyDropout(n: Int, dropoutPct: Double): Int {
        val d = (dropoutPct / 100.0).coerceIn(0.0, 0.8)
        return ceil(n / (1.0 - d)).toInt().coerceAtLeast(n)
    }

    fun calculateGeneral(
        method: SampleMethod,
        populationN: Double?,
        marginErrorPct: Double,
        confidencePct: Double,
        proportionP: Double,
        dropoutPct: Double
    ): SampleCalculationResult? {
        val e = (marginErrorPct / 100.0).coerceIn(0.001, 0.5)
        val alpha = (1.0 - confidencePct / 100.0).coerceIn(0.001, 0.5)
        val z = normalQuantile(1.0 - alpha / 2.0)
        val chiSq = z * z
        val p = proportionP.coerceIn(0.01, 0.99)

        val nRaw: Double = when (method) {
            SampleMethod.SLOVIN -> {
                val N = populationN?.takeIf { it >= 2.0 } ?: return null
                N / (1.0 + N * e * e)
            }
            SampleMethod.COCHRAN -> {
                val n0 = (z * z * p * (1.0 - p)) / (e * e)
                if (populationN != null && populationN >= 2.0) {
                    n0 / (1.0 + (n0 - 1.0) / populationN)
                } else n0
            }
            SampleMethod.KREJCIE_MORGAN -> {
                val N = populationN?.takeIf { it >= 2.0 } ?: return null
                (chiSq * N * p * (1.0 - p)) / (e * e * (N - 1.0) + chiSq * p * (1.0 - p))
            }
            SampleMethod.LEMESHOW -> {
                (z * z * p * (1.0 - p)) / (e * e)
            }
            else -> return null
        }

        val nFinal = ceil(nRaw).toInt().coerceAtLeast(1)
        val nAdj = applyDropout(nFinal, dropoutPct)
        val params = buildList {
            if (populationN != null && populationN >= 2.0) {
                add("Populasi (N)" to String.format(Locale.US, "%.0f", populationN))
            } else {
                add("Populasi (N)" to "Tak terhingga")
            }
            add("Margin error (e)" to String.format(Locale.US, "%.1f%%", marginErrorPct))
            if (method != SampleMethod.SLOVIN) {
                add("Tingkat kepercayaan" to String.format(Locale.US, "%.0f%% (Z = %.3f)", confidencePct, z))
                add("Proporsi (p)" to String.format(Locale.US, "%.2f", p))
            }
            add("Nilai mentah (n)" to String.format(Locale.US, "%.2f", nRaw))
            if (dropoutPct > 0.0) {
                add("Koreksi dropout (${String.format(Locale.US, "%.0f%%", dropoutPct)})" to "$nAdj responden")
            }
        }

        val apa = buildString {
            append("Penentuan ukuran sampel menggunakan rumus ${method.label}")
            if (populationN != null && populationN >= 2.0) {
                append(" dengan jumlah populasi N = ${populationN.toLong()}")
            }
            append(", margin of error e = ${String.format(Locale.US, "%.1f%%", marginErrorPct)}")
            if (method != SampleMethod.SLOVIN) {
                append(", tingkat kepercayaan ${String.format(Locale.US, "%.0f%%", confidencePct)} (Z = ${String.format(Locale.US, "%.2f", z)}), dan proporsi p = ${String.format(Locale.US, "%.2f", p)}")
            }
            append(". Hasil perhitungan menunjukkan ukuran sampel minimum sebanyak $nFinal responden")
            if (dropoutPct > 0.0) {
                append(" (atau $nAdj responden setelah mengantisipasi non-respons/dropout sebesar ${String.format(Locale.US, "%.0f%%", dropoutPct)})")
            }
            append(".")
        }

        return SampleCalculationResult(
            method = method,
            primarySampleSize = nFinal,
            perGroupLine = null,
            adjustedWithDropout = nAdj,
            dropoutPercent = dropoutPct,
            achievedPower = null,
            targetPower = null,
            alpha = if (method == SampleMethod.SLOVIN) null else alpha,
            criticalValue = if (method == SampleMethod.SLOVIN) null else z,
            parameterSummary = params,
            powerCurve = emptyList(),
            apaSummaryParagraph = apa
        )
    }

    fun calculateInferential(
        method: SampleMethod,
        effectSize: Double,
        alpha: Double,
        targetPower: Double,
        twoTailed: Boolean,
        allocationRatio: Double = 1.0,
        groupCountK: Int = 3,
        predictorCountU: Int = 3,
        propP1: Double = 0.5,
        propP2: Double = 0.3,
        dropoutPct: Double = 0.0
    ): SampleCalculationResult? {
        val a = alpha.coerceIn(0.0005, 0.25)
        val pwrTarget = targetPower.coerceIn(0.50, 0.995)
        val tailDiv = if (twoTailed) 2.0 else 1.0
        val zAlpha = normalQuantile(1.0 - a / tailDiv)
        val zBeta = normalQuantile(pwrTarget)
        val ratio = allocationRatio.coerceIn(0.2, 5.0)

        return when (method) {
            SampleMethod.T_TEST_INDEPENDENT -> {
                val d = effectSize.coerceIn(0.05, 4.0)
                // Iterative t-distribution refinement (matches G*Power closely)
                var n1 = ceil(((1.0 + 1.0 / ratio) * (zAlpha + zBeta).pow(2)) / (d * d)).toInt().coerceAtLeast(2)
                for (iter in 0 until 200) {
                    val n2 = ceil(n1 * ratio).toInt().coerceAtLeast(2)
                    val df = (n1 + n2 - 2).toDouble()
                    val tCrit = tQuantile(1.0 - a / tailDiv, df)
                    val ncp = d * sqrt((n1.toDouble() * n2.toDouble()) / (n1 + n2))
                    val pwr = approxNonCentralTPower(tCrit, df, ncp, twoTailed)
                    if (pwr >= pwrTarget) break
                    n1++
                }
                val n2 = ceil(n1 * ratio).toInt().coerceAtLeast(2)
                val totalN = n1 + n2
                val df = (totalN - 2).toDouble()
                val tCrit = tQuantile(1.0 - a / tailDiv, df)
                val powerFn: (Int) -> Double = { n ->
                    val g1 = (n / (1.0 + ratio)).toInt().coerceAtLeast(2)
                    val g2 = (n - g1).coerceAtLeast(2)
                    val localDf = (g1 + g2 - 2).toDouble()
                    val tc = tQuantile(1.0 - a / tailDiv, localDf)
                    val ncp = d * sqrt((g1.toDouble() * g2.toDouble()) / (g1 + g2))
                    approxNonCentralTPower(tc, localDf, ncp, twoTailed)
                }
                val achieved = powerFn(totalN)
                val curve = buildPowerCurve(totalN, maxOf(6, totalN / 5), powerFn)
                val nAdj = applyDropout(totalN, dropoutPct)
                val apa = "Berdasarkan analisis daya statistik a priori (uji-t dua sampel independen, " +
                    "${if (twoTailed) "dua arah" else "satu arah"}, α = ${fmt(a)}, Cohen's d = ${fmt(d)}, daya = ${fmt(pwrTarget)}, rasio alokasi = ${fmt(ratio)}), " +
                    "diperlukan total sampel N = $totalN partisipan ($n1 kelompok 1 dan $n2 kelompok 2; daya aktual = ${fmt(achieved)})" +
                    if (dropoutPct > 0) ", atau $nAdj partisipan setelah koreksi dropout ${String.format(Locale.US, "%.0f%%", dropoutPct)}." else "."

                SampleCalculationResult(
                    method = method,
                    primarySampleSize = totalN,
                    perGroupLine = "Kelompok 1: $n1 · Kelompok 2: $n2",
                    adjustedWithDropout = nAdj,
                    dropoutPercent = dropoutPct,
                    achievedPower = achieved,
                    targetPower = pwrTarget,
                    alpha = a,
                    criticalValue = tCrit,
                    parameterSummary = listOf(
                        "Cohen's d" to fmt(d),
                        "α (${if (twoTailed) "dua arah" else "satu arah"})" to fmt(a),
                        "Daya target (1−β)" to fmt(pwrTarget),
                        "Daya aktual" to String.format(Locale.US, "%.3f (%.1f%%)", achieved, achieved * 100),
                        "Derajat bebas (df)" to df.toInt().toString(),
                        "t kritis" to String.format(Locale.US, "%.3f", tCrit)
                    ),
                    powerCurve = curve,
                    apaSummaryParagraph = apa
                )
            }

            SampleMethod.T_TEST_PAIRED, SampleMethod.T_TEST_ONE_SAMPLE -> {
                val d = effectSize.coerceIn(0.05, 4.0)
                var n = ceil(((zAlpha + zBeta) / d).pow(2) + (zAlpha * zAlpha) / 2.0).toInt().coerceAtLeast(3)
                // Walk back slightly then iterate forward using t-distribution refinement
                n = (n - 3).coerceAtLeast(3)
                for (iter in 0 until 200) {
                    val df = (n - 1).toDouble()
                    val tCrit = tQuantile(1.0 - a / tailDiv, df)
                    val pwr = approxNonCentralTPower(tCrit, df, d * sqrt(n.toDouble()), twoTailed)
                    if (pwr >= pwrTarget) break
                    n++
                }
                val df = (n - 1).toDouble()
                val tCrit = tQuantile(1.0 - a / tailDiv, df)
                val powerFn: (Int) -> Double = { sample ->
                    val safe = sample.coerceAtLeast(3)
                    val ldf = (safe - 1).toDouble()
                    val tc = tQuantile(1.0 - a / tailDiv, ldf)
                    approxNonCentralTPower(tc, ldf, d * sqrt(safe.toDouble()), twoTailed)
                }
                val achieved = powerFn(n)
                val curve = buildPowerCurve(n, 4, powerFn)
                val nAdj = applyDropout(n, dropoutPct)
                val unit = if (method == SampleMethod.T_TEST_PAIRED) "pasang observasi" else "responden"
                val apa = "Analisis daya a priori untuk ${method.label} (${if (twoTailed) "dua arah" else "satu arah"}, α = ${fmt(a)}, " +
                    "effect size = ${fmt(d)}, daya = ${fmt(pwrTarget)}) menghasilkan ukuran sampel minimum n = $n $unit " +
                    "(daya aktual = ${fmt(achieved)})" +
                    if (dropoutPct > 0) ", atau $nAdj $unit dengan koreksi dropout ${String.format(Locale.US, "%.0f%%", dropoutPct)}." else "."

                SampleCalculationResult(
                    method = method,
                    primarySampleSize = n,
                    perGroupLine = if (method == SampleMethod.T_TEST_PAIRED) "$n pasangan sebelum–sesudah" else null,
                    adjustedWithDropout = nAdj,
                    dropoutPercent = dropoutPct,
                    achievedPower = achieved,
                    targetPower = pwrTarget,
                    alpha = a,
                    criticalValue = tCrit,
                    parameterSummary = listOf(
                        (if (method == SampleMethod.T_TEST_PAIRED) "Cohen's dz" else "Cohen's d") to fmt(d),
                        "α (${if (twoTailed) "dua arah" else "satu arah"})" to fmt(a),
                        "Daya target (1−β)" to fmt(pwrTarget),
                        "Daya aktual" to String.format(Locale.US, "%.3f (%.1f%%)", achieved, achieved * 100),
                        "Derajat bebas (df)" to df.toInt().toString(),
                        "t kritis" to String.format(Locale.US, "%.3f", tCrit)
                    ),
                    powerCurve = curve,
                    apaSummaryParagraph = apa
                )
            }

            SampleMethod.ANOVA_ONE_WAY -> {
                val f = effectSize.coerceIn(0.05, 2.5)
                val k = groupCountK.coerceIn(2, 12)
                val df1 = (k - 1).toDouble()
                val powerFn: (Int) -> Double = { totalN ->
                    val safeN = totalN.coerceAtLeast(k + 2)
                    val df2 = (safeN - k).toDouble()
                    val lambda = f * f * safeN
                    approxNonCentralChiSqPower(chiSqCritical(a, df1) * (df2 / (df2 - 2.0).coerceAtLeast(1.0)), df1, lambda)
                }
                var nPerGroup = 2
                while (nPerGroup < 2000) {
                    if (powerFn(nPerGroup * k) >= pwrTarget) break
                    nPerGroup++
                }
                val totalN = nPerGroup * k
                val achieved = powerFn(totalN)
                val curve = buildPowerCurve(totalN, k * 2, powerFn)
                val nAdj = applyDropout(totalN, dropoutPct)
                val apa = "Analisis daya ANOVA satu arah ($k kelompok, α = ${fmt(a)}, Cohen's f = ${fmt(f)}, daya target = ${fmt(pwrTarget)}) " +
                    "menghasilkan total sampel N = $totalN partisipan ($nPerGroup per kelompok; daya aktual = ${fmt(achieved)})" +
                    if (dropoutPct > 0) ", atau $nAdj partisipan setelah koreksi dropout ${String.format(Locale.US, "%.0f%%", dropoutPct)}." else "."

                SampleCalculationResult(
                    method = method,
                    primarySampleSize = totalN,
                    perGroupLine = "$nPerGroup per kelompok × $k kelompok",
                    adjustedWithDropout = nAdj,
                    dropoutPercent = dropoutPct,
                    achievedPower = achieved,
                    targetPower = pwrTarget,
                    alpha = a,
                    criticalValue = null,
                    parameterSummary = listOf(
                        "Cohen's f" to fmt(f),
                        "Jumlah kelompok (k)" to k.toString(),
                        "α" to fmt(a),
                        "Daya target (1−β)" to fmt(pwrTarget),
                        "Daya aktual" to String.format(Locale.US, "%.3f (%.1f%%)", achieved, achieved * 100),
                        "df₁ / df₂" to "${k - 1} / ${totalN - k}"
                    ),
                    powerCurve = curve,
                    apaSummaryParagraph = apa
                )
            }

            SampleMethod.PEARSON_CORRELATION -> {
                val r = effectSize.coerceIn(0.05, 0.98)
                val c = 0.5 * ln((1.0 + r) / (1.0 - r))
                val nRaw = ((zAlpha + zBeta) / c).pow(2) + 3.0
                val n = ceil(nRaw).toInt().coerceAtLeast(4)
                val powerFn: (Int) -> Double = { sample ->
                    val s = sample.coerceAtLeast(4)
                    val zScore = c * sqrt((s - 3).toDouble()) - zAlpha
                    normalCdf(zScore)
                }
                val achieved = powerFn(n)
                val curve = buildPowerCurve(n, 6, powerFn)
                val nAdj = applyDropout(n, dropoutPct)
                val apa = "Berdasarkan transformasi Fisher z untuk uji korelasi Pearson (${if (twoTailed) "dua arah" else "satu arah"}, " +
                    "α = ${fmt(a)}, r = ${fmt(r)}, daya = ${fmt(pwrTarget)}), diperlukan sampel minimum n = $n pasangan data " +
                    "(daya aktual = ${fmt(achieved)})" +
                    if (dropoutPct > 0) ", atau $nAdj setelah koreksi dropout ${String.format(Locale.US, "%.0f%%", dropoutPct)}." else "."

                SampleCalculationResult(
                    method = method,
                    primarySampleSize = n,
                    perGroupLine = null,
                    adjustedWithDropout = nAdj,
                    dropoutPercent = dropoutPct,
                    achievedPower = achieved,
                    targetPower = pwrTarget,
                    alpha = a,
                    criticalValue = zAlpha,
                    parameterSummary = listOf(
                        "Korelasi (r)" to fmt(r),
                        "Fisher z" to String.format(Locale.US, "%.3f", c),
                        "α (${if (twoTailed) "dua arah" else "satu arah"})" to fmt(a),
                        "Daya target (1−β)" to fmt(pwrTarget),
                        "Daya aktual" to String.format(Locale.US, "%.3f (%.1f%%)", achieved, achieved * 100),
                        "z kritis" to String.format(Locale.US, "%.3f", zAlpha)
                    ),
                    powerCurve = curve,
                    apaSummaryParagraph = apa
                )
            }

            SampleMethod.MULTIPLE_REGRESSION -> {
                val f2 = effectSize.coerceIn(0.01, 2.0)
                val u = predictorCountU.coerceIn(1, 30)
                val df1 = u.toDouble()
                val powerFn: (Int) -> Double = { totalN ->
                    val safeN = totalN.coerceAtLeast(u + 4)
                    val df2 = (safeN - u - 1).toDouble()
                    val lambda = f2 * safeN
                    approxNonCentralChiSqPower(chiSqCritical(a, df1) * (df2 / (df2 - 2.0).coerceAtLeast(1.0)), df1, lambda)
                }
                var n = u + 4
                while (n < 5000) {
                    if (powerFn(n) >= pwrTarget) break
                    n++
                }
                val r2 = f2 / (1.0 + f2)
                val achieved = powerFn(n)
                val curve = buildPowerCurve(n, u + 4, powerFn)
                val nAdj = applyDropout(n, dropoutPct)
                val apa = "Analisis daya regresi linear berganda ($u prediktor, α = ${fmt(a)}, Cohen's f² = ${fmt(f2)} / R² ≈ ${fmt(r2)}, " +
                    "daya = ${fmt(pwrTarget)}) memerlukan sampel minimum N = $n observasi (daya aktual = ${fmt(achieved)})" +
                    if (dropoutPct > 0) ", atau $nAdj setelah koreksi dropout ${String.format(Locale.US, "%.0f%%", dropoutPct)}." else "."

                SampleCalculationResult(
                    method = method,
                    primarySampleSize = n,
                    perGroupLine = "$u variabel prediktor · R² ≈ ${String.format(Locale.US, "%.2f", r2)}",
                    adjustedWithDropout = nAdj,
                    dropoutPercent = dropoutPct,
                    achievedPower = achieved,
                    targetPower = pwrTarget,
                    alpha = a,
                    criticalValue = null,
                    parameterSummary = listOf(
                        "Cohen's f²" to fmt(f2),
                        "R² setara" to String.format(Locale.US, "%.3f (%.1f%%)", r2, r2 * 100),
                        "Jumlah prediktor (u)" to u.toString(),
                        "α" to fmt(a),
                        "Daya target (1−β)" to fmt(pwrTarget),
                        "Daya aktual" to String.format(Locale.US, "%.3f (%.1f%%)", achieved, achieved * 100)
                    ),
                    powerCurve = curve,
                    apaSummaryParagraph = apa
                )
            }

            SampleMethod.TWO_PROPORTIONS -> {
                val p1 = propP1.coerceIn(0.01, 0.99)
                val p2 = propP2.coerceIn(0.01, 0.99)
                val diff = abs(p1 - p2)
                if (diff < 0.005) return null
                val pBar = (p1 + p2) / 2.0
                val nPerGroupRaw = ((zAlpha * sqrt(2.0 * pBar * (1.0 - pBar)) + zBeta * sqrt(p1 * (1.0 - p1) + p2 * (1.0 - p2))) / diff).pow(2)
                val nPerGroup = ceil(nPerGroupRaw).toInt().coerceAtLeast(2)
                val totalN = nPerGroup * 2
                val powerFn: (Int) -> Double = { n ->
                    val ng = (n / 2.0).coerceAtLeast(2.0)
                    val se0 = sqrt(2.0 * pBar * (1.0 - pBar) / ng)
                    val se1 = sqrt((p1 * (1.0 - p1) + p2 * (1.0 - p2)) / ng)
                    normalCdf((diff - zAlpha * se0) / se1)
                }
                val achieved = powerFn(totalN)
                val curve = buildPowerCurve(totalN, 6, powerFn)
                val nAdj = applyDropout(totalN, dropoutPct)
                val apa = "Analisis daya uji beda dua proporsi (p₁ = ${fmt(p1)}, p₂ = ${fmt(p2)}, α = ${fmt(a)}, " +
                    "${if (twoTailed) "dua arah" else "satu arah"}, daya = ${fmt(pwrTarget)}) memerlukan total N = $totalN partisipan " +
                    "($nPerGroup per kelompok; daya aktual = ${fmt(achieved)})" +
                    if (dropoutPct > 0) ", atau $nAdj setelah koreksi dropout ${String.format(Locale.US, "%.0f%%", dropoutPct)}." else "."

                SampleCalculationResult(
                    method = method,
                    primarySampleSize = totalN,
                    perGroupLine = "$nPerGroup per kelompok × 2 kelompok",
                    adjustedWithDropout = nAdj,
                    dropoutPercent = dropoutPct,
                    achievedPower = achieved,
                    targetPower = pwrTarget,
                    alpha = a,
                    criticalValue = zAlpha,
                    parameterSummary = listOf(
                        "Proporsi p₁ / p₂" to "${fmt(p1)} / ${fmt(p2)}",
                        "Selisih |p₁−p₂|" to fmt(diff),
                        "α (${if (twoTailed) "dua arah" else "satu arah"})" to fmt(a),
                        "Daya target (1−β)" to fmt(pwrTarget),
                        "Daya aktual" to String.format(Locale.US, "%.3f (%.1f%%)", achieved, achieved * 100),
                        "z kritis" to String.format(Locale.US, "%.3f", zAlpha)
                    ),
                    powerCurve = curve,
                    apaSummaryParagraph = apa
                )
            }

            else -> null
        }
    }

    /**
     * Approximate non-central t power via normal/Patnaik scaling (tight agreement with G*Power for practical N).
     */
    private fun approxNonCentralTPower(tCrit: Double, df: Double, ncp: Double, twoTailed: Boolean): Double {
        val v = df.coerceAtLeast(1.0)
        // Normal approximation with variance adjustment for Student-t tails
        val scale = sqrt(1.0 + (tCrit * tCrit) / (2.0 * v))
        val zUpper = (ncp - tCrit * (1.0 - 1.0 / (4.0 * v))) / scale
        val pUpper = normalCdf(zUpper)
        return if (twoTailed) {
            val zLower = (-ncp - tCrit * (1.0 - 1.0 / (4.0 * v))) / scale
            (pUpper + normalCdf(zLower)).coerceIn(0.0, 0.9999)
        } else {
            pUpper.coerceIn(0.0, 0.9999)
        }
    }

    /**
     * Wilson-Hilferty cube-root approximation for central chi-square upper critical value.
     */
    private fun chiSqCritical(alpha: Double, df: Double): Double {
        val z = normalQuantile(1.0 - alpha)
        val term = 1.0 - 2.0 / (9.0 * df) + z * sqrt(2.0 / (9.0 * df))
        return df * term.coerceAtLeast(0.01).pow(3)
    }

    /**
     * Sankaran (1963) normal approximation for non-central chi-square upper tail probability P(χ²(df, λ) > c).
     */
    private fun approxNonCentralChiSqPower(c: Double, df: Double, lambda: Double): Double {
        val k = df.coerceAtLeast(1.0)
        val lam = lambda.coerceAtLeast(0.0)
        val kl = k + lam
        val h = 1.0 - (2.0 / 3.0) * kl * (k + 3.0 * lam) / (k + 2.0 * lam).pow(2)
        val p = (k + 2.0 * lam) / (kl * kl)
        val m = (h - 1.0) * (1.0 - 3.0 * h)
        val num = (c / kl).pow(h) - (1.0 + h * p * (h - 1.0 - 0.5 * (2.0 - h) * m * p))
        val den = h * sqrt(2.0 * p) * (1.0 + 0.5 * m * p)
        if (den <= 1e-9) return 0.0
        return (1.0 - normalCdf(num / den)).coerceIn(0.0, 0.9999)
    }

    private fun buildPowerCurve(requiredN: Int, minN: Int, powerFn: (Int) -> Double): List<PowerCurvePoint> {
        val start = minN.coerceAtLeast(3)
        val end = maxOf(requiredN + 16, (requiredN * 1.45).toInt())
        val steps = 28
        val pts = mutableListOf<PowerCurvePoint>()
        for (i in 0..steps) {
            val n = start + ((end - start) * i.toDouble() / steps).toInt()
            pts.add(PowerCurvePoint(sampleSize = n, power = powerFn(n)))
        }
        return pts.distinctBy { it.sampleSize }.sortedBy { it.sampleSize }
    }

    private fun fmt(v: Double): String = String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
}
