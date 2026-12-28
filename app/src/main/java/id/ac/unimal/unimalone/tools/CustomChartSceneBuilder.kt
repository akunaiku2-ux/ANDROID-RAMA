/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Ngerakit struktur scene grafik siap ekspor (bar, scatter, line, dll.) biar bisa digambar mulus ke SVG, PDF, maupun bitmap PNG resolusi tinggi.
 */

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

enum class CustomChartType(val label: String) {
    HISTOGRAM("Histogram"),
    KDE("Kernel Density"),
    BOX_PLOT("Box Plot"),
    VIOLIN("Violin Plot"),
    RAINCLOUD("Raincloud"),
    SCATTER_OLS("Scatter + OLS"),
    CORR_HEATMAP("Corr Heatmap"),
    LIKERT_DIVERGENT("Likert Divergent"),
    LOLLIPOP("Lollipop"),
    ERROR_BAR("Error Bar (95% CI)"),
    QQ_PLOT("Q-Q Plot"),
    ECDF("ECDF"),
    COEFFICIENT_PLOT("Coefficient Plot (OLS)")
}

/**
 * Pure-Kotlin generator converting real user datasets into publication-grade ExportFigureScenes
 * ready for live preview, Viénot colorblind check, and SVG / Vector PDF / 300–600 DPI PNG export.
 */
object CustomChartSceneBuilder {

    fun build(
        type: CustomChartType,
        table: ParsedDataTable,
        xCol: Int,
        yCol: Int,
        title: String,
        sourceFootnote: String
    ): ExportFigureScene {
        val w = 420.0; val h = 270.0
        val padL = 48.0; val padR = 18.0; val padT = 40.0; val padB = 34.0
        val plotW = w - padL - padR; val plotH = h - padT - padB
        val prims = mutableListOf<ExportFigurePrimitive>()

        prims.add(ExportFigurePrimitive.Label(padL, 18.0, title.ifBlank { type.label }, fontSizePt = 10.5, bold = true))
        val colNameX = table.headers.getOrNull(xCol) ?: "X"
        val colNameY = table.headers.getOrNull(yCol) ?: "Y"
        val xs = table.columnValues(xCol)
        val ys = table.columnValues(yCol)

        fun axes(sub: String) {
            prims.add(ExportFigurePrimitive.Label(padL, 29.0, sub, fontSizePt = 7.2, isMuted = true))
            prims.add(ExportFigurePrimitive.Line(padL, padT, padL, padT + plotH, strokeWidthPt = 0.85))
            prims.add(ExportFigurePrimitive.Line(padL, padT + plotH, padL + plotW, padT + plotH, strokeWidthPt = 0.85))
        }

        when (type) {
            CustomChartType.HISTOGRAM -> {
                axes("Distribusi $colNameX (n = ${xs.size})")
                if (xs.size >= 2) {
                    val minV = xs.minOrNull()!!; val maxV = xs.maxOrNull()!!
                    val bins = sqrt(xs.size.toDouble()).toInt().coerceIn(5, 14)
                    val span = (maxV - minV).coerceAtLeast(1e-6)
                    val bw = span / bins
                    val counts = IntArray(bins)
                    xs.forEach { v -> counts[(((v - minV) / bw).toInt()).coerceIn(0, bins - 1)]++ }
                    val maxC = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
                    val barW = plotW / bins
                    counts.forEachIndexed { i, c ->
                        val bh = (c.toDouble() / maxC) * plotH
                        prims.add(ExportFigurePrimitive.Rect(padL + i * barW + 1.0, padT + plotH - bh, barW - 2.0, bh, fillIndex = 0, rx = 1.0))
                    }
                    prims.add(ExportFigurePrimitive.Label(padL, padT + plotH + 12.0, fmt(minV), fontSizePt = 6.8, isMuted = true))
                    prims.add(ExportFigurePrimitive.Label(padL + plotW, padT + plotH + 12.0, fmt(maxV), fontSizePt = 6.8, anchor = "end", isMuted = true))
                }
            }

            CustomChartType.KDE -> {
                axes("Estimasi kepadatan kernel · $colNameX")
                val stats = CitationAndStatsUtils.computeStats(xs)
                if (stats != null && (stats.sampleStdDev ?: 0.0) > 0.0) {
                    val bw = (1.06 * stats.sampleStdDev!! * xs.size.toDouble().pow(-0.2)).coerceAtLeast(1e-6)
                    val lo = stats.min - 1.5 * bw; val hi = stats.max + 1.5 * bw
                    val pts = (0..50).map { i ->
                        val x = lo + (hi - lo) * i / 50.0
                        val d = xs.sumOf { xi -> exp(-0.5 * ((x - xi) / bw).pow(2)) / sqrt(2.0 * PI) } / (xs.size * bw)
                        x to d
                    }
                    val maxD = pts.maxOf { it.second }.coerceAtLeast(1e-9)
                    val coords = pts.map { (x, d) ->
                        (padL + (x - lo) / (hi - lo) * plotW) to (padT + plotH - (d / maxD) * plotH * 0.92)
                    }
                    prims.add(ExportFigurePrimitive.Polyline(coords, colorIndex = 0, strokeWidthPt = 1.8))
                }
            }

            CustomChartType.BOX_PLOT, CustomChartType.VIOLIN, CustomChartType.RAINCLOUD -> {
                axes("${type.label} · ${table.headers.take(4).joinToString(", ")}")
                val cols = table.headers.indices.take(4).map { it to table.columnValues(it) }.filter { it.second.size >= 3 }
                val allV = cols.flatMap { it.second }
                if (allV.isNotEmpty()) {
                    val lo = allV.minOrNull()!!; val hi = allV.maxOrNull()!!
                    val span = (hi - lo).coerceAtLeast(1e-6)
                    val slotW = plotW / cols.size
                    val rng = Random(42)
                    cols.forEachIndexed { idx, (cIdx, vals) ->
                        val st = CitationAndStatsUtils.computeStats(vals) ?: return@forEachIndexed
                        val cx = padL + slotW * idx + slotW / 2.0
                        fun yOf(v: Double) = padT + plotH - ((v - lo) / span) * plotH

                        if (type == CustomChartType.VIOLIN || type == CustomChartType.RAINCLOUD) {
                            val sd = (st.sampleStdDev ?: 1.0).coerceAtLeast(1e-4)
                            val bw = 1.06 * sd * vals.size.toDouble().pow(-0.2)
                            val samples = (0..22).map { s ->
                                val v = st.min + (st.max - st.min) * s / 22.0
                                val d = vals.sumOf { xi -> exp(-0.5 * ((v - xi) / bw).pow(2)) }
                                v to d
                            }
                            val maxD = samples.maxOf { it.second }.coerceAtLeast(1e-9)
                            val halfW = slotW * 0.28
                            val rightSide = samples.map { (v, d) -> (cx + (d / maxD) * halfW) to yOf(v) }
                            prims.add(ExportFigurePrimitive.Polyline(rightSide, colorIndex = idx, strokeWidthPt = 1.5))
                            if (type == CustomChartType.VIOLIN) {
                                val leftSide = samples.map { (v, d) -> (cx - (d / maxD) * halfW) to yOf(v) }
                                prims.add(ExportFigurePrimitive.Polyline(leftSide, colorIndex = idx, strokeWidthPt = 1.5))
                            } else {
                                // Seeded jitter dots (rain)
                                vals.take(45).forEach { v ->
                                    val jx = cx - 4.0 - rng.nextDouble(0.0, slotW * 0.22)
                                    prims.add(ExportFigurePrimitive.Circle(jx, yOf(v), 1.8, fillIndex = idx))
                                }
                            }
                        }

                        // Whiskers & IQR box
                        prims.add(ExportFigurePrimitive.Line(cx, yOf(st.min), cx, yOf(st.max), colorIndex = idx, strokeWidthPt = 1.0))
                        val bwBox = slotW * 0.24
                        val yQ3 = yOf(st.q3); val yQ1 = yOf(st.q1)
                        prims.add(ExportFigurePrimitive.Rect(cx - bwBox / 2.0, yQ3, bwBox, max(1.0, yQ1 - yQ3), fillIndex = idx, rx = 1.0))
                        prims.add(ExportFigurePrimitive.Line(cx - bwBox / 2.0, yOf(st.median), cx + bwBox / 2.0, yOf(st.median), customArgb = 0xFFFFFFFF.toInt(), strokeWidthPt = 1.4))
                        prims.add(ExportFigurePrimitive.Label(cx, padT + plotH + 12.0, table.headers[cIdx].take(10), fontSizePt = 6.8, anchor = "middle"))
                    }
                }
            }

            CustomChartType.SCATTER_OLS -> {
                val n = min(xs.size, ys.size)
                val corr = StatisticsStudioEngine.pearsonCorrelation(xs, ys)
                axes("$colNameX vs $colNameY · r = ${corr?.let { fmt(it.primaryStatValue) } ?: "-"}")
                if (n >= 2) {
                    val xLo = xs.take(n).minOrNull()!!; val xHi = xs.take(n).maxOrNull()!!
                    val yLo = ys.take(n).minOrNull()!!; val yHi = ys.take(n).maxOrNull()!!
                    val xsSpan = (xHi - xLo).coerceAtLeast(1e-6); val ysSpan = (yHi - yLo).coerceAtLeast(1e-6)
                    fun px(v: Double) = padL + ((v - xLo) / xsSpan) * plotW
                    fun py(v: Double) = padT + plotH - ((v - yLo) / ysSpan) * plotH
                    for (i in 0 until n) {
                        prims.add(ExportFigurePrimitive.Circle(px(xs[i]), py(ys[i]), 2.6, fillIndex = 0))
                    }
                    val ols = StatisticsStudioEngine.multipleLinearRegressionOls(ys.take(n), listOf(xs.take(n)))
                    if (ols != null) {
                        val b0 = ols.coefficients[0]; val b1 = ols.coefficients[1]
                        prims.add(ExportFigurePrimitive.Line(px(xLo), py(b0 + b1 * xLo), px(xHi), py(b0 + b1 * xHi), colorIndex = 1, strokeWidthPt = 1.7, layer = "annotations"))
                    }
                }
            }

            CustomChartType.CORR_HEATMAP -> {
                val cols = table.headers.indices.take(6).toList()
                val k = cols.size
                prims.add(ExportFigurePrimitive.Label(padL, 29.0, "Matriks korelasi Pearson (* p<.05, ** p<.01, *** p<.001)", fontSizePt = 6.8, isMuted = true))
                if (k >= 2) {
                    val cellW = plotW / k; val cellH = plotH / k
                    cols.forEachIndexed { r, rc ->
                        val rVals = table.columnValues(rc)
                        cols.forEachIndexed { c, cc ->
                            val cVals = table.columnValues(cc)
                            val res = if (r == c) null else StatisticsStudioEngine.pearsonCorrelation(rVals, cVals)
                            val rv = if (r == c) 1.0 else res?.primaryStatValue ?: 0.0
                            val p = if (r == c) 0.0 else res?.pValue ?: 1.0
                            val stars = when {
                                r == c -> ""
                                p < 0.001 -> "***"
                                p < 0.01 -> "**"
                                p < 0.05 -> "*"
                                else -> ""
                            }
                            val tint = when {
                                rv >= 0.0 -> blendArgb(0xFFFFFFFF.toInt(), 0xFF0072B2.toInt(), rv.coerceIn(0.0, 1.0))
                                else -> blendArgb(0xFFFFFFFF.toInt(), 0xFFD55E00.toInt(), (-rv).coerceIn(0.0, 1.0))
                            }
                            val x = padL + c * cellW; val y = padT + r * cellH
                            prims.add(ExportFigurePrimitive.Rect(x, y, cellW, cellH, customFillArgb = tint, strokeArgb = 0xFFFFFFFF.toInt(), strokeWidthPt = 1.0))
                            prims.add(ExportFigurePrimitive.Label(x + cellW / 2.0, y + cellH / 2.0 + 2.5, "${fmt(rv)}$stars", fontSizePt = 6.5, anchor = "middle", customArgb = if (abs(rv) > 0.55) 0xFFFFFFFF.toInt() else 0xFF111111.toInt()))
                        }
                        prims.add(ExportFigurePrimitive.Label(padL - 4.0, padT + r * cellH + cellH / 2.0 + 2.0, table.headers[rc].take(7), fontSizePt = 6.5, anchor = "end"))
                        prims.add(ExportFigurePrimitive.Label(padL + r * cellW + cellW / 2.0, padT + plotH + 11.0, table.headers[rc].take(7), fontSizePt = 6.5, anchor = "middle"))
                    }
                }
            }

            CustomChartType.LIKERT_DIVERGENT -> {
                val items = table.headers.indices.take(6).toList()
                prims.add(ExportFigurePrimitive.Label(padL, 29.0, "Skala Likert 1–5 (Negatif kiri · Netral tengah · Positif kanan)", fontSizePt = 6.8, isMuted = true))
                val rowH = plotH / max(1, items.size)
                val centerX = padL + plotW / 2.0
                items.forEachIndexed { idx, col ->
                    val vals = table.columnValues(col)
                    if (vals.isEmpty()) return@forEachIndexed
                    val neg = vals.count { it <= 2.0 }.toDouble() / vals.size
                    val neu = vals.count { it == 3.0 }.toDouble() / vals.size
                    val pos = vals.count { it >= 4.0 }.toDouble() / vals.size
                    val y = padT + idx * rowH + rowH * 0.22; val bh = rowH * 0.56
                    val negW = neg * plotW * 0.45; val neuW = neu * plotW * 0.45; val posW = pos * plotW * 0.45
                    prims.add(ExportFigurePrimitive.Rect(centerX - neuW / 2.0 - negW, y, negW, bh, colorIndexOrFill(3)))
                    prims.add(ExportFigurePrimitive.Rect(centerX - neuW / 2.0, y, neuW, bh, customFillArgb = 0xFFB0B7C3.toInt()))
                    prims.add(ExportFigurePrimitive.Rect(centerX + neuW / 2.0, y, posW, bh, fillIndex = 0))
                    prims.add(ExportFigurePrimitive.Label(padL - 4.0, y + bh / 2.0 + 2.5, table.headers[col].take(8), fontSizePt = 6.5, anchor = "end"))
                }
                prims.add(ExportFigurePrimitive.Line(centerX, padT, centerX, padT + plotH, strokeWidthPt = 0.75, dashed = true))
            }

            CustomChartType.LOLLIPOP -> {
                axes("Mean per kolom (Lollipop)")
                val items = table.headers.indices.take(8).map { table.headers[it] to (table.columnValues(it).average().takeIf { !it.isNaN() } ?: 0.0) }
                val maxV = items.maxOfOrNull { it.second }?.coerceAtLeast(1e-6) ?: 1.0
                val rowH = plotH / max(1, items.size)
                items.forEachIndexed { idx, (lbl, v) ->
                    val cy = padT + idx * rowH + rowH / 2.0
                    val xEnd = padL + (v / maxV) * plotW * 0.92
                    prims.add(ExportFigurePrimitive.Line(padL, cy, xEnd, cy, colorIndex = 0, strokeWidthPt = 1.6))
                    prims.add(ExportFigurePrimitive.Circle(xEnd, cy, 3.6, fillIndex = 0))
                    prims.add(ExportFigurePrimitive.Label(padL - 4.0, cy + 2.5, lbl.take(8), fontSizePt = 6.5, anchor = "end"))
                }
            }

            CustomChartType.ERROR_BAR -> {
                axes("Mean ± 95% CI per kolom")
                val cols = table.headers.indices.take(6).mapNotNull { c ->
                    val st = CitationAndStatsUtils.computeStats(table.columnValues(c)) ?: return@mapNotNull null
                    val sd = st.sampleStdDev ?: 0.0
                    val ci = 1.96 * sd / sqrt(st.count.toDouble())
                    Triple(table.headers[c], st.mean, ci)
                }
                if (cols.isNotEmpty()) {
                    val lo = cols.minOf { it.second - it.third }; val hi = cols.maxOf { it.second + it.third }
                    val span = (hi - lo).coerceAtLeast(1e-6)
                    val slotW = plotW / cols.size
                    cols.forEachIndexed { i, (lbl, m, ci) ->
                        val cx = padL + slotW * i + slotW / 2.0
                        fun yOf(v: Double) = padT + plotH - ((v - lo) / span) * plotH
                        prims.add(ExportFigurePrimitive.Line(cx, yOf(m - ci), cx, yOf(m + ci), colorIndex = 0, strokeWidthPt = 1.4))
                        prims.add(ExportFigurePrimitive.Line(cx - 5.0, yOf(m + ci), cx + 5.0, yOf(m + ci), colorIndex = 0, strokeWidthPt = 1.4))
                        prims.add(ExportFigurePrimitive.Line(cx - 5.0, yOf(m - ci), cx + 5.0, yOf(m - ci), colorIndex = 0, strokeWidthPt = 1.4))
                        prims.add(ExportFigurePrimitive.Circle(cx, yOf(m), 3.4, fillIndex = 0))
                        prims.add(ExportFigurePrimitive.Label(cx, padT + plotH + 12.0, lbl.take(9), fontSizePt = 6.5, anchor = "middle"))
                    }
                }
            }

            CustomChartType.QQ_PLOT -> {
                axes("Q-Q Plot Normalitas · $colNameX")
                val sorted = xs.sorted()
                if (sorted.size >= 3) {
                    val st = CitationAndStatsUtils.computeStats(sorted)!!
                    val sd = (st.sampleStdDev ?: 1.0).coerceAtLeast(1e-6)
                    val theo = sorted.indices.map { i -> SampleSizeCalculator.normalQuantile((i + 0.5) / sorted.size) }
                    val stdObs = sorted.map { (it - st.mean) / sd }
                    val lo = min(theo.minOrNull()!!, stdObs.minOrNull()!!); val hi = max(theo.maxOrNull()!!, stdObs.maxOrNull()!!)
                    val span = (hi - lo).coerceAtLeast(1e-6)
                    fun mapX(v: Double) = padL + ((v - lo) / span) * plotW
                    fun mapY(v: Double) = padT + plotH - ((v - lo) / span) * plotH
                    prims.add(ExportFigurePrimitive.Line(mapX(lo), mapY(lo), mapX(hi), mapY(hi), colorIndex = 1, strokeWidthPt = 1.2, dashed = true))
                    theo.zip(stdObs).forEach { (qx, qy) ->
                        prims.add(ExportFigurePrimitive.Circle(mapX(qx), mapY(qy), 2.4, fillIndex = 0))
                    }
                }
            }

            CustomChartType.ECDF -> {
                axes("Empirical CDF · $colNameX")
                val sorted = xs.sorted()
                if (sorted.size >= 2) {
                    val lo = sorted.first(); val hi = sorted.last()
                    val span = (hi - lo).coerceAtLeast(1e-6)
                    val coords = sorted.mapIndexed { i, v ->
                        (padL + ((v - lo) / span) * plotW) to (padT + plotH - ((i + 1).toDouble() / sorted.size) * plotH)
                    }
                    prims.add(ExportFigurePrimitive.Polyline(coords, colorIndex = 0, strokeWidthPt = 1.8))
                }
            }

            CustomChartType.COEFFICIENT_PLOT -> {
                val yIdx = yCol.coerceIn(0, (table.headers.size - 1).coerceAtLeast(0))
                val predCols = table.headers.indices.filter { it != yIdx }.take(6)
                val completeRows = table.rows.filter { r ->
                    r.getOrNull(yIdx) != null && predCols.all { r.getOrNull(it) != null }
                }
                val yVals = completeRows.mapNotNull { it.getOrNull(yIdx) }
                val preds = predCols.map { c -> completeRows.mapNotNull { it.getOrNull(c) } }
                val ols = if (predCols.isNotEmpty() && yVals.size > predCols.size + 2) {
                    StatisticsStudioEngine.multipleLinearRegressionOls(yVals, preds)
                } else null
                axes("OLS β ± 95% CI terhadap ${table.headers.getOrNull(yIdx) ?: "Y"}")
                if (ols != null) {
                    val items = predCols.mapIndexed { i, c ->
                        val b = ols.coefficients[i + 1]
                        val ci = 1.96 * ols.stdErrors[i + 1]
                        Triple(table.headers[c], b, ci)
                    }
                    val lo = min(0.0, items.minOf { it.second - it.third })
                    val hi = max(0.0, items.maxOf { it.second + it.third })
                    val span = (hi - lo).coerceAtLeast(1e-6)
                    fun xOf(v: Double) = padL + ((v - lo) / span) * plotW
                    val xZero = xOf(0.0)
                    prims.add(ExportFigurePrimitive.Line(xZero, padT, xZero, padT + plotH, strokeWidthPt = 0.9, dashed = true))
                    val rowH = plotH / max(1, items.size)
                    items.forEachIndexed { idx, (lbl, b, ci) ->
                        val cy = padT + idx * rowH + rowH / 2.0
                        prims.add(ExportFigurePrimitive.Line(xOf(b - ci), cy, xOf(b + ci), cy, colorIndex = 0, strokeWidthPt = 1.6))
                        prims.add(ExportFigurePrimitive.Circle(xOf(b), cy, 3.6, fillIndex = 0))
                        prims.add(ExportFigurePrimitive.Label(padL - 4.0, cy + 2.5, lbl.take(8), fontSizePt = 6.5, anchor = "end"))
                    }
                }
            }
        }

        return ExportFigureScene(
            title = title.ifBlank { type.label },
            subtitle = "${type.label} · n = ${xs.size}",
            caption = "${type.label} untuk $colNameX" + (if (type == CustomChartType.SCATTER_OLS) " terhadap $colNameY" else ""),
            sourceFootnote = sourceFootnote,
            designWidthPt = w,
            designHeightPt = h,
            primitives = prims
        )
    }

    private fun colorIndexOrFill(idx: Int): Int = idx

    private fun blendArgb(from: Int, to: Int, t: Double): Int {
        val f = t.coerceIn(0.0, 1.0)
        val r = (((from ushr 16) and 0xFF) * (1 - f) + ((to ushr 16) and 0xFF) * f).toInt()
        val g = (((from ushr 8) and 0xFF) * (1 - f) + ((to ushr 8) and 0xFF) * f).toInt()
        val b = ((from and 0xFF) * (1 - f) + (to and 0xFF) * f).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun fmt(v: Double): String = String.format(Locale.US, "%.2f", v)
}
