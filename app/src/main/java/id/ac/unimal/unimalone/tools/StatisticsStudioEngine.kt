package id.ac.unimal.unimalone.tools

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

data class ParsedDataTable(
    val headers: List<String>,
    val rows: List<List<Double?>>,
    val missingCountByCol: List<Int>
) {
    fun columnValues(colIndex: Int): List<Double> =
        rows.mapNotNull { it.getOrNull(colIndex) }
}

data class AssumptionCheckReport(
    val columnName: String,
    val nValid: Int,
    val missingPct: Double,
    val mean: Double,
    val median: Double,
    val sd: Double,
    val skewness: Double,
    val excessKurtosis: Double,
    val iqrOutliers: Int,
    val zOutliers: Int,
    val normalityStat: Double,
    val normalityPValue: Double,
    val recommendation: String
)

data class StatTestResult(
    val testName: String,
    val primaryStatLabel: String,
    val primaryStatValue: Double,
    val pValue: Double?,
    val effectSizeLabel: String?,
    val effectSizeValue: Double?,
    val details: List<Pair<String, String>>,
    val interpretation: String
)

data class OlsRegressionResult(
    val coefficients: List<Double>, // index 0 = intercept
    val stdErrors: List<Double>,
    val tStats: List<Double>,
    val pValues: List<Double>,
    val vifs: List<Double>, // for predictors 1..p
    val rSquared: Double,
    val adjustedRSquared: Double,
    val fStat: Double,
    val fPValue: Double,
    val durbinWatson: Double,
    val glejserMaxAbsCorr: Double,
    val residualNormalityP: Double,
    val residuals: List<Double>
)

data class LikertReliabilityResult(
    val nRespondents: Int,
    val nItems: Int,
    val cronbachAlpha: Double,
    val interpretation: String,
    val correctedItemTotalR: List<Double>,
    val alphaIfDeleted: List<Double>
)

/**
 * Pure-Kotlin Phase 1 statistical engine (zero mocks, numerically verifiable via unit tests).
 */
object StatisticsStudioEngine {

    fun parseTableText(raw: String): ParsedDataTable {
        val lines = raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty()) return ParsedDataTable(emptyList(), emptyList(), emptyList())

        val sep = when {
            lines.first().contains('\t') -> '\t'
            lines.first().contains(';') -> ';'
            else -> ','
        }

        val firstCells = lines.first().split(sep).map { it.trim() }
        val firstIsHeader = firstCells.any { it.toDoubleOrNull() == null && it.isNotBlank() }
        val headers = if (firstIsHeader) {
            firstCells.mapIndexed { idx, h -> h.ifBlank { "V${idx + 1}" } }
        } else {
            firstCells.indices.map { "V${it + 1}" }
        }
        val dataLines = if (firstIsHeader) lines.drop(1) else lines
        val missing = MutableList(headers.size) { 0 }

        val rows = dataLines.map { line ->
            val cells = line.split(sep).map { it.trim() }
            headers.indices.map { c ->
                val v = cells.getOrNull(c)?.replace(',', '.')?.toDoubleOrNull()
                if (v == null || v.isNaN() || v.isInfinite()) {
                    missing[c]++
                    null
                } else v
            }
        }
        return ParsedDataTable(headers, rows, missing)
    }

    /**
     * Lightweight .xlsx reader using ZipInputStream + XmlPullParser (no heavy Apache POI dependency).
     */
    fun parseXlsxStream(input: InputStream): ParsedDataTable {
        val sharedStrings = mutableListOf<String>()
        var sheetXml = ""
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "xl/sharedStrings.xml" -> {
                        val txt = zis.bufferedReader(Charsets.UTF_8).readText()
                        sharedStrings.addAll(parseSharedStringsXml(txt))
                    }
                    "xl/worksheets/sheet1.xml" -> {
                        sheetXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    }
                }
                entry = zis.nextEntry
            }
        }
        if (sheetXml.isBlank()) return ParsedDataTable(emptyList(), emptyList(), emptyList())
        val rawRows = parseSheetXml(sheetXml, sharedStrings)
        if (rawRows.isEmpty()) return ParsedDataTable(emptyList(), emptyList(), emptyList())
        val csv = rawRows.joinToString("\n") { it.joinToString("\t") }
        return parseTableText(csv)
    }

    private fun parseSharedStringsXml(xml: String): List<String> {
        val out = mutableListOf<String>()
        val parser: XmlPullParser = try {
            Xml.newPullParser()
        } catch (_: Throwable) {
            org.xmlpull.v1.XmlPullParserFactory.newInstance().newPullParser()
        }
        parser.setInput(xml.reader())
        var event = parser.eventType
        var inT = false
        var buf = StringBuilder()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") buf = StringBuilder()
                    if (parser.name == "t") inT = true
                }
                XmlPullParser.TEXT -> if (inT) buf.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> {
                    if (parser.name == "t") inT = false
                    if (parser.name == "si") out.add(buf.toString())
                }
            }
            event = parser.next()
        }
        return out
    }

    private fun parseSheetXml(xml: String, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser: XmlPullParser = try {
            Xml.newPullParser()
        } catch (_: Throwable) {
            org.xmlpull.v1.XmlPullParserFactory.newInstance().newPullParser()
        }
        parser.setInput(xml.reader())
        var event = parser.eventType
        var currentRow = mutableListOf<String>()
        var cellType = ""
        var inV = false
        var vBuf = ""
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> { cellType = parser.getAttributeValue(null, "t").orEmpty(); vBuf = "" }
                    "v" -> inV = true
                }
                XmlPullParser.TEXT -> if (inV) vBuf += parser.text.orEmpty()
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inV = false
                    "c" -> {
                        val value = if (cellType == "s") {
                            sharedStrings.getOrNull(vBuf.toIntOrNull() ?: -1).orEmpty()
                        } else vBuf
                        currentRow.add(value)
                    }
                    "row" -> if (currentRow.isNotEmpty()) rows.add(currentRow)
                }
            }
            event = parser.next()
        }
        return rows
    }

    // ---- Special probability helpers ----
    private fun normalCdf(z: Double): Double = SampleSizeCalculator.normalCdf(z)

    fun twoTailedNormalP(z: Double): Double = (2.0 * (1.0 - normalCdf(abs(z)))).coerceIn(0.0, 1.0)

    private fun chiSqUpperP(x: Double, df: Double): Double {
        if (x <= 0.0 || df <= 0.0) return 1.0
        // Wilson-Hilferty cube-root approximation
        val z = ((x / df).pow(1.0 / 3.0) - (1.0 - 2.0 / (9.0 * df))) / sqrt(2.0 / (9.0 * df))
        return (1.0 - normalCdf(z)).coerceIn(0.0, 1.0)
    }

    private fun logGamma(x: Double): Double {
        val cof = doubleArrayOf(
            76.18009172947146, -86.50532032941677, 24.01409824083091,
            -1.231739572450155, 0.001208650973866179, -0.000005395239384953
        )
        var y = x
        var tmp = x + 5.5
        tmp -= (x + 0.5) * ln(tmp)
        var ser = 1.000000000190015
        for (j in cof.indices) {
            y += 1.0
            ser += cof[j] / y
        }
        return -tmp + ln(2.5066282746310005 * ser / x)
    }

    private fun betaCf(a: Double, b: Double, x: Double): Double {
        val maxIt = 200
        val eps = 1e-12
        val fpMin = 1e-30
        val qab = a + b
        val qap = a + 1.0
        val qam = a - 1.0
        var c = 1.0
        var d = 1.0 - qab * x / qap
        if (abs(d) < fpMin) d = fpMin
        d = 1.0 / d
        var h = d
        for (m in 1..maxIt) {
            val m2 = 2 * m
            var aa = m * (b - m) * x / ((qam + m2) * (a + m2))
            d = 1.0 + aa * d
            if (abs(d) < fpMin) d = fpMin
            c = 1.0 + aa / c
            if (abs(c) < fpMin) c = fpMin
            d = 1.0 / d
            h *= d * c
            aa = -(a + m) * (qab + m) * x / ((a + m2) * (qap + m2))
            d = 1.0 + aa * d
            if (abs(d) < fpMin) d = fpMin
            c = 1.0 + aa / c
            if (abs(c) < fpMin) c = fpMin
            d = 1.0 / d
            val del = d * c
            h *= del
            if (abs(del - 1.0) <= eps) break
        }
        return h
    }

    private fun regIncompleteBeta(a: Double, b: Double, x: Double): Double {
        if (x <= 0.0) return 0.0
        if (x >= 1.0) return 1.0
        val bt = exp(logGamma(a + b) - logGamma(a) - logGamma(b) + a * ln(x) + b * ln(1.0 - x))
        return if (x < (a + 1.0) / (a + b + 2.0)) {
            bt * betaCf(a, b, x) / a
        } else {
            1.0 - bt * betaCf(b, a, 1.0 - x) / b
        }
    }

    private fun tTwoTailedP(t: Double, df: Double): Double {
        if (df <= 0.0) return 1.0
        val x = df / (df + t * t)
        return regIncompleteBeta(df / 2.0, 0.5, x).coerceIn(0.0, 1.0)
    }

    private fun fUpperP(f: Double, df1: Double, df2: Double): Double {
        if (f <= 0.0 || df1 <= 0.0 || df2 <= 0.0) return 1.0
        val x = df2 / (df2 + df1 * f)
        return regIncompleteBeta(df2 / 2.0, df1 / 2.0, x).coerceIn(0.0, 1.0)
    }

    // ---- Assumptions Checker ----
    fun checkAssumptions(columnName: String, values: List<Double>, missingCount: Int = 0): AssumptionCheckReport? {
        if (values.size < 3) return null
        val stats = CitationAndStatsUtils.computeStats(values) ?: return null
        val n = stats.count
        val mean = stats.mean
        val sd = stats.sampleStdDev ?: return null
        val m3 = if (sd == 0.0) 0.0 else values.sumOf { ((it - mean) / sd).pow(3) } / n
        val m4 = if (sd == 0.0) 0.0 else values.sumOf { ((it - mean) / sd).pow(4) } / n
        val kurtExcess = m4 - 3.0

        val lowerFence = stats.q1 - 1.5 * stats.iqr
        val upperFence = stats.q3 + 1.5 * stats.iqr
        val iqrOut = values.count { it < lowerFence || it > upperFence }
        val zOut = if (sd == 0.0) 0 else values.count { abs((it - mean) / sd) > 3.0 }

        // Jarque-Bera / D'Agostino-style normality test
        val jb = (n / 6.0) * (m3 * m3 + (kurtExcess * kurtExcess) / 4.0)
        val pNorm = chiSqUpperP(jb, 2.0)

        val rec = when {
            pNorm >= 0.05 && iqrOut <= max(1, n / 20) -> "Data cenderung normal (p = ${fmt(pNorm)}). Uji parametrik (t-test, Pearson, ANOVA) sesuai."
            else -> "Data menyimpang dari normalitas atau memiliki outlier (p = ${fmt(pNorm)}, $iqrOut outlier IQR). Pertimbangkan uji non-parametrik (Mann-Whitney, Spearman, Kruskal-Wallis)."
        }

        val total = n + missingCount
        return AssumptionCheckReport(
            columnName = columnName,
            nValid = n,
            missingPct = if (total == 0) 0.0 else (missingCount * 100.0) / total,
            mean = mean,
            median = stats.median,
            sd = sd,
            skewness = m3,
            excessKurtosis = kurtExcess,
            iqrOutliers = iqrOut,
            zOutliers = zOut,
            normalityStat = jb,
            normalityPValue = pNorm,
            recommendation = rec
        )
    }

    // ---- Bivariate & Comparative Tests ----
    fun pearsonCorrelation(x: List<Double>, y: List<Double>): StatTestResult? {
        val n = min(x.size, y.size)
        if (n < 3) return null
        val mx = x.take(n).average()
        val my = y.take(n).average()
        var num = 0.0; var dx2 = 0.0; var dy2 = 0.0
        for (i in 0 until n) {
            val dx = x[i] - mx
            val dy = y[i] - my
            num += dx * dy
            dx2 += dx * dx
            dy2 += dy * dy
        }
        val denom = sqrt(dx2 * dy2)
        if (denom == 0.0) return null
        val r = (num / denom).coerceIn(-1.0, 1.0)
        val df = (n - 2).toDouble()
        val t = if (abs(r) >= 1.0) Double.POSITIVE_INFINITY else r * sqrt(df / (1.0 - r * r))
        val p = if (t.isInfinite()) 0.0 else tTwoTailedP(t, df)
        return StatTestResult(
            testName = "Korelasi Pearson (r)",
            primaryStatLabel = "r",
            primaryStatValue = r,
            pValue = p,
            effectSizeLabel = "R²",
            effectSizeValue = r * r,
            details = listOf("n" to "$n", "df" to "${n - 2}", "t" to fmt(t), "p" to fmtP(p)),
            interpretation = if (p < 0.05) "Terdapat hubungan linier signifikan (r = ${fmt(r)}, p = ${fmtP(p)})."
            else "Belum ada bukti hubungan linier signifikan (r = ${fmt(r)}, p = ${fmtP(p)})."
        )
    }

    private fun averageRanks(vals: List<Double>): List<Double> {
        val indexed = vals.mapIndexed { idx, v -> idx to v }.sortedBy { it.second }
        val ranks = MutableList(vals.size) { 0.0 }
        var i = 0
        while (i < indexed.size) {
            var j = i
            while (j + 1 < indexed.size && indexed[j + 1].second == indexed[i].second) j++
            val avgRank = (i + 1 + j + 1) / 2.0
            for (k in i..j) ranks[indexed[k].first] = avgRank
            i = j + 1
        }
        return ranks
    }

    fun spearmanRho(x: List<Double>, y: List<Double>): StatTestResult? {
        val n = min(x.size, y.size)
        if (n < 3) return null
        val rx = averageRanks(x.take(n))
        val ry = averageRanks(y.take(n))
        val base = pearsonCorrelation(rx, ry) ?: return null
        return base.copy(
            testName = "Korelasi Spearman (ρ)",
            primaryStatLabel = "ρ",
            interpretation = if ((base.pValue ?: 1.0) < 0.05) "Terdapat hubungan monoton signifikan (ρ = ${fmt(base.primaryStatValue)}, p = ${fmtP(base.pValue ?: 1.0)})."
            else "Belum ada bukti hubungan monoton signifikan (ρ = ${fmt(base.primaryStatValue)}, p = ${fmtP(base.pValue ?: 1.0)})."
        )
    }

    fun oneSampleTTest(x: List<Double>, mu0: Double): StatTestResult? {
        val stats = CitationAndStatsUtils.computeStats(x) ?: return null
        val sd = stats.sampleStdDev ?: return null
        if (stats.count < 2 || sd == 0.0) return null
        val se = sd / sqrt(stats.count.toDouble())
        val t = (stats.mean - mu0) / se
        val df = (stats.count - 1).toDouble()
        val p = tTwoTailedP(t, df)
        val d = (stats.mean - mu0) / sd
        return StatTestResult(
            testName = "One-Sample t-test (μ₀ = ${fmt(mu0)})",
            primaryStatLabel = "t",
            primaryStatValue = t,
            pValue = p,
            effectSizeLabel = "Cohen's d",
            effectSizeValue = d,
            details = listOf("n" to "${stats.count}", "Mean" to fmt(stats.mean), "SD" to fmt(sd), "df" to "${stats.count - 1}", "p" to fmtP(p)),
            interpretation = if (p < 0.05) "Rata-rata berbeda signifikan dari μ₀ = ${fmt(mu0)} (p = ${fmtP(p)})."
            else "Rata-rata tidak berbeda signifikan dari μ₀ = ${fmt(mu0)} (p = ${fmtP(p)})."
        )
    }

    fun independentTTest(g1: List<Double>, g2: List<Double>): StatTestResult? {
        val s1 = CitationAndStatsUtils.computeStats(g1) ?: return null
        val s2 = CitationAndStatsUtils.computeStats(g2) ?: return null
        val v1 = s1.sampleVariance ?: return null
        val v2 = s2.sampleVariance ?: return null
        val n1 = s1.count.toDouble(); val n2 = s2.count.toDouble()
        val seSq = v1 / n1 + v2 / n2
        if (seSq <= 0.0) return null
        val t = (s1.mean - s2.mean) / sqrt(seSq)
        // Welch-Satterthwaite df
        val dfNum = seSq * seSq
        val dfDen = (v1 / n1).pow(2) / (n1 - 1.0) + (v2 / n2).pow(2) / (n2 - 1.0)
        val df = if (dfDen > 0.0) dfNum / dfDen else n1 + n2 - 2.0
        val p = tTwoTailedP(t, df)
        val pooledSd = sqrt((((n1 - 1.0) * v1 + (n2 - 1.0) * v2) / (n1 + n2 - 2.0)).coerceAtLeast(1e-12))
        val d = (s1.mean - s2.mean) / pooledSd
        return StatTestResult(
            testName = "Independent Welch t-test",
            primaryStatLabel = "t",
            primaryStatValue = t,
            pValue = p,
            effectSizeLabel = "Cohen's d",
            effectSizeValue = d,
            details = listOf("n1 / n2" to "${s1.count} / ${s2.count}", "Mean diff" to fmt(s1.mean - s2.mean), "df (Welch)" to fmt(df), "p" to fmtP(p)),
            interpretation = if (p < 0.05) "Perbedaan rata-rata kedua kelompok signifikan (t = ${fmt(t)}, p = ${fmtP(p)}, d = ${fmt(d)})."
            else "Tidak terdapat perbedaan rata-rata signifikan (t = ${fmt(t)}, p = ${fmtP(p)})."
        )
    }

    fun pairedTTest(x: List<Double>, y: List<Double>): StatTestResult? {
        val n = min(x.size, y.size)
        if (n < 2) return null
        val diffs = (0 until n).map { x[it] - y[it] }
        val res = oneSampleTTest(diffs, 0.0) ?: return null
        return res.copy(
            testName = "Paired-Samples t-test",
            effectSizeLabel = "Cohen's dz",
            interpretation = if ((res.pValue ?: 1.0) < 0.05) "Perubahan berpasangan signifikan (p = ${fmtP(res.pValue ?: 1.0)})."
            else "Tidak terdapat perubahan berpasangan signifikan (p = ${fmtP(res.pValue ?: 1.0)})."
        )
    }

    fun mannWhitneyU(g1: List<Double>, g2: List<Double>): StatTestResult? {
        if (g1.isEmpty() || g2.isEmpty()) return null
        val combined = g1 + g2
        val ranks = averageRanks(combined)
        val r1 = ranks.take(g1.size).sum()
        val n1 = g1.size.toDouble(); val n2 = g2.size.toDouble()
        val u1 = r1 - n1 * (n1 + 1.0) / 2.0
        val u2 = n1 * n2 - u1
        val u = min(u1, u2)
        val muU = n1 * n2 / 2.0
        val sdU = sqrt(n1 * n2 * (n1 + n2 + 1.0) / 12.0)
        val z = if (sdU == 0.0) 0.0 else (u - muU) / sdU
        val p = twoTailedNormalP(z)
        return StatTestResult(
            testName = "Mann-Whitney U Test",
            primaryStatLabel = "U",
            primaryStatValue = u,
            pValue = p,
            effectSizeLabel = "r = |z|/√N",
            effectSizeValue = abs(z) / sqrt(n1 + n2),
            details = listOf("n1 / n2" to "${g1.size} / ${g2.size}", "z" to fmt(z), "p" to fmtP(p)),
            interpretation = if (p < 0.05) "Distribusi peringkat kedua kelompok berbeda signifikan (U = ${fmt(u)}, p = ${fmtP(p)})."
            else "Tidak ada perbedaan peringkat signifikan (U = ${fmt(u)}, p = ${fmtP(p)})."
        )
    }

    fun oneWayAnova(groups: List<List<Double>>): StatTestResult? {
        val valid = groups.filter { it.size >= 2 }
        if (valid.size < 2) return null
        val k = valid.size
        val nTotal = valid.sumOf { it.size }
        val grandMean = valid.flatten().average()
        val ssBetween = valid.sumOf { g -> g.size * (g.average() - grandMean).pow(2) }
        val ssWithin = valid.sumOf { g ->
            val gm = g.average()
            g.sumOf { (it - gm).pow(2) }
        }
        val df1 = (k - 1).toDouble()
        val df2 = (nTotal - k).toDouble()
        if (df2 <= 0.0) return null
        val msBetween = ssBetween / df1
        val msWithin = ssWithin / df2
        val f = if (msWithin <= 0.0) 0.0 else msBetween / msWithin
        val p = fUpperP(f, df1, df2)
        val etaSq = if (ssBetween + ssWithin <= 0.0) 0.0 else ssBetween / (ssBetween + ssWithin)
        return StatTestResult(
            testName = "One-Way ANOVA",
            primaryStatLabel = "F",
            primaryStatValue = f,
            pValue = p,
            effectSizeLabel = "η²",
            effectSizeValue = etaSq,
            details = listOf("df1 / df2" to "${k - 1} / ${nTotal - k}", "SS Between" to fmt(ssBetween), "SS Within" to fmt(ssWithin), "p" to fmtP(p)),
            interpretation = if (p < 0.05) "Terdapat perbedaan signifikan pada setidaknya satu pasang kelompok (F = ${fmt(f)}, p = ${fmtP(p)}, η² = ${fmt(etaSq)})."
            else "Tidak ada perbedaan signifikan antarkelompok (F = ${fmt(f)}, p = ${fmtP(p)})."
        )
    }

    fun kruskalWallis(groups: List<List<Double>>): StatTestResult? {
        val valid = groups.filter { it.isNotEmpty() }
        if (valid.size < 2) return null
        val combined = valid.flatten()
        val ranks = averageRanks(combined)
        val n = combined.size.toDouble()
        var offset = 0
        var sumR2OverNi = 0.0
        valid.forEach { g ->
            val rSum = ranks.subList(offset, offset + g.size).sum()
            sumR2OverNi += (rSum * rSum) / g.size
            offset += g.size
        }
        val h = (12.0 / (n * (n + 1.0))) * sumR2OverNi - 3.0 * (n + 1.0)
        val df = (valid.size - 1).toDouble()
        val p = chiSqUpperP(h, df)
        return StatTestResult(
            testName = "Kruskal-Wallis H Test",
            primaryStatLabel = "H",
            primaryStatValue = h,
            pValue = p,
            effectSizeLabel = "ε²",
            effectSizeValue = ((h - valid.size + 1.0) / (n - valid.size)).coerceAtLeast(0.0),
            details = listOf("k kelompok" to "${valid.size}", "df" to "${valid.size - 1}", "p" to fmtP(p)),
            interpretation = if (p < 0.05) "Ada perbedaan distribusi signifikan antarkelompok (H = ${fmt(h)}, p = ${fmtP(p)})."
            else "Tidak ada perbedaan distribusi signifikan (H = ${fmt(h)}, p = ${fmtP(p)})."
        )
    }

    fun chiSquareIndependence(table: List<List<Int>>): StatTestResult? {
        val rCount = table.size
        if (rCount < 2) return null
        val cCount = table.first().size
        if (cCount < 2) return null
        val rowSums = table.map { it.sum().toDouble() }
        val colSums = (0 until cCount).map { c -> table.sumOf { it.getOrElse(c) { 0 } }.toDouble() }
        val grand = rowSums.sum()
        if (grand <= 0.0) return null
        var chi2 = 0.0
        for (r in 0 until rCount) {
            for (c in 0 until cCount) {
                val exp = (rowSums[r] * colSums[c]) / grand
                if (exp > 0.0) {
                    val obs = table[r].getOrElse(c) { 0 }.toDouble()
                    chi2 += (obs - exp).pow(2) / exp
                }
            }
        }
        val df = ((rCount - 1) * (cCount - 1)).toDouble()
        val p = chiSqUpperP(chi2, df)
        val cramersV = sqrt(chi2 / (grand * min(rCount - 1, cCount - 1)))
        return StatTestResult(
            testName = "Chi-Square Independensi",
            primaryStatLabel = "χ²",
            primaryStatValue = chi2,
            pValue = p,
            effectSizeLabel = "Cramér's V",
            effectSizeValue = cramersV,
            details = listOf("N" to "${grand.toInt()}", "df" to "${df.toInt()}", "p" to fmtP(p)),
            interpretation = if (p < 0.05) "Ada asosiasi signifikan antarvariabel kategori (χ² = ${fmt(chi2)}, p = ${fmtP(p)}, V = ${fmt(cramersV)})."
            else "Tidak ada asosiasi signifikan antarvariabel (χ² = ${fmt(chi2)}, p = ${fmtP(p)})."
        )
    }

    // ---- Multiple Linear Regression (OLS) + Classical Assumptions ----
    private fun invertMatrix(a: Array<DoubleArray>): Array<DoubleArray>? {
        val n = a.size
        val aug = Array(n) { r ->
            DoubleArray(2 * n) { c -> if (c < n) a[r][c] else if (c - n == r) 1.0 else 0.0 }
        }
        for (col in 0 until n) {
            var pivotRow = col
            for (r in col + 1 until n) {
                if (abs(aug[r][col]) > abs(aug[pivotRow][col])) pivotRow = r
            }
            if (abs(aug[pivotRow][col]) < 1e-12) return null
            val tmp = aug[col]; aug[col] = aug[pivotRow]; aug[pivotRow] = tmp
            val pivot = aug[col][col]
            for (c in 0 until 2 * n) aug[col][c] /= pivot
            for (r in 0 until n) {
                if (r == col) continue
                val factor = aug[r][col]
                for (c in 0 until 2 * n) aug[r][c] -= factor * aug[col][c]
            }
        }
        return Array(n) { r -> DoubleArray(n) { c -> aug[r][c + n] } }
    }

    fun multipleLinearRegressionOls(y: List<Double>, predictors: List<List<Double>>): OlsRegressionResult? {
        val p = predictors.size
        val n = y.size
        if (p < 1 || n <= p + 2 || predictors.any { it.size < n }) return null
        val k = p + 1 // intercept + predictors

        // Build X (n x k)
        val X = Array(n) { i ->
            DoubleArray(k) { j -> if (j == 0) 1.0 else predictors[j - 1][i] }
        }
        // X'X (k x k)
        val xtx = Array(k) { r ->
            DoubleArray(k) { c ->
                var s = 0.0
                for (i in 0 until n) s += X[i][r] * X[i][c]
                s
            }
        }
        val xtxInv = invertMatrix(xtx) ?: return null
        val xty = DoubleArray(k) { r ->
            var s = 0.0
            for (i in 0 until n) s += X[i][r] * y[i]
            s
        }
        val beta = DoubleArray(k) { r ->
            var s = 0.0
            for (c in 0 until k) s += xtxInv[r][c] * xty[c]
            s
        }

        val yMean = y.average()
        val residuals = MutableList(n) { i ->
            var pred = 0.0
            for (j in 0 until k) pred += X[i][j] * beta[j]
            y[i] - pred
        }
        val sse = residuals.sumOf { it * it }
        val sst = y.sumOf { (it - yMean).pow(2) }
        val ssr = max(0.0, sst - sse)
        val dfRes = (n - k).toDouble()
        val mse = sse / dfRes
        val r2 = if (sst <= 0.0) 0.0 else (1.0 - sse / sst).coerceIn(0.0, 1.0)
        val adjR2 = 1.0 - (1.0 - r2) * ((n - 1.0) / dfRes)
        val fStat = if (mse <= 0.0) 0.0 else (ssr / p) / mse
        val fP = fUpperP(fStat, p.toDouble(), dfRes)

        val se = List(k) { j -> sqrt(max(0.0, mse * xtxInv[j][j])) }
        val tStats = List(k) { j -> if (se[j] == 0.0) 0.0 else beta[j] / se[j] }
        val pVals = tStats.map { tTwoTailedP(it, dfRes) }

        // Durbin-Watson
        var dwNum = 0.0
        for (i in 1 until n) dwNum += (residuals[i] - residuals[i - 1]).pow(2)
        val dw = if (sse <= 0.0) 2.0 else dwNum / sse

        // VIF per predictor
        val vifs = (0 until p).map { idx ->
            if (p == 1) 1.0 else {
                val others = predictors.filterIndexed { j, _ -> j != idx }
                val aux = multipleLinearRegressionSimpleR2(predictors[idx], others)
                (1.0 / max(1e-6, 1.0 - aux)).coerceAtMost(999.0)
            }
        }

        // Glejser quick check: max |r| between |residual| and each predictor
        val absRes = residuals.map { abs(it) }
        val glejserMax = predictors.maxOfOrNull { pred -> abs(pearsonCorrelation(absRes, pred)?.primaryStatValue ?: 0.0) } ?: 0.0
        val resNormP = checkAssumptions("Residuals", residuals)?.normalityPValue ?: 1.0

        return OlsRegressionResult(
            coefficients = beta.toList(),
            stdErrors = se,
            tStats = tStats,
            pValues = pVals,
            vifs = vifs,
            rSquared = r2,
            adjustedRSquared = adjR2,
            fStat = fStat,
            fPValue = fP,
            durbinWatson = dw,
            glejserMaxAbsCorr = glejserMax,
            residualNormalityP = resNormP,
            residuals = residuals
        )
    }

    private fun multipleLinearRegressionSimpleR2(y: List<Double>, predictors: List<List<Double>>): Double {
        val p = predictors.size
        val n = y.size
        val k = p + 1
        val X = Array(n) { i -> DoubleArray(k) { j -> if (j == 0) 1.0 else predictors[j - 1][i] } }
        val xtx = Array(k) { r -> DoubleArray(k) { c -> var s = 0.0; for (i in 0 until n) s += X[i][r] * X[i][c]; s } }
        val inv = invertMatrix(xtx) ?: return 0.999
        val xty = DoubleArray(k) { r -> var s = 0.0; for (i in 0 until n) s += X[i][r] * y[i]; s }
        val beta = DoubleArray(k) { r -> var s = 0.0; for (c in 0 until k) s += inv[r][c] * xty[c]; s }
        val ym = y.average()
        var sse = 0.0; var sst = 0.0
        for (i in 0 until n) {
            var pred = 0.0
            for (j in 0 until k) pred += X[i][j] * beta[j]
            sse += (y[i] - pred).pow(2)
            sst += (y[i] - ym).pow(2)
        }
        return if (sst <= 0.0) 0.0 else (1.0 - sse / sst).coerceIn(0.0, 1.0)
    }

    // ---- Likert Validity & Reliability (Cronbach's Alpha) ----
    private fun cronbachAlphaForMatrix(rows: List<List<Double>>, includeIndices: List<Int>): Double {
        val k = includeIndices.size
        if (k < 2 || rows.size < 2) return 0.0
        val itemVars = includeIndices.map { col ->
            val vals = rows.map { it[col] }
            CitationAndStatsUtils.computeStats(vals)?.sampleVariance ?: 0.0
        }
        val totals = rows.map { r -> includeIndices.sumOf { r[it] } }
        val totalVar = CitationAndStatsUtils.computeStats(totals)?.sampleVariance ?: 0.0
        if (totalVar <= 0.0) return 0.0
        return (k.toDouble() / (k - 1.0)) * (1.0 - itemVars.sum() / totalVar)
    }

    fun likertReliabilityAndValidity(rows: List<List<Double>>): LikertReliabilityResult? {
        if (rows.size < 3) return null
        val k = rows.first().size
        if (k < 2 || rows.any { it.size != k }) return null
        val allIdx = (0 until k).toList()
        val alpha = cronbachAlphaForMatrix(rows, allIdx)

        val correctedRs = (0 until k).map { col ->
            val itemVals = rows.map { it[col] }
            val restTotals = rows.map { r -> r.indices.filter { it != col }.sumOf { r[it] } }
            pearsonCorrelation(itemVals, restTotals)?.primaryStatValue ?: 0.0
        }
        val alphaDel = (0 until k).map { col ->
            val rest = allIdx.filter { it != col }
            if (rest.size < 2) 0.0 else cronbachAlphaForMatrix(rows, rest)
        }
        val interp = when {
            alpha >= 0.90 -> "Sangat baik (Excellent)"
            alpha >= 0.80 -> "Baik (Good)"
            alpha >= 0.70 -> "Dapat diterima (Acceptable)"
            alpha >= 0.60 -> "Meragukan (Questionable)"
            else -> "Rendah (Poor — evaluasi item)"
        }
        return LikertReliabilityResult(rows.size, k, alpha, interp, correctedRs, alphaDel)
    }

    fun fmt(v: Double): String = String.format(Locale.US, "%.3f", v)
    fun fmtP(p: Double): String = if (p < 0.001) "< 0.001" else String.format(Locale.US, "%.3f", p)
}
