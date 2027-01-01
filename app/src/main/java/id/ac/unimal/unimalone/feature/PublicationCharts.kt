/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Komponen grafik siap publikasi di Canvas Compose dari time-series, kurva power, sampai histogram dengan skala sumbu 'nice axis' yang gak jelek angkanya.
 */

import androidx.compose.foundation.Canvas
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.tools.CitationAndStatsUtils
import id.ac.unimal.unimalone.tools.DataPoint
import id.ac.unimal.unimalone.tools.PowerCurvePoint
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

enum class PublicationChartMode(@StringRes val labelRes: Int) {
    LINE(R.string.chart_mode_line),
    BAR(R.string.chart_mode_bar)
}

private data class NiceAxis(
    val min: Double,
    val max: Double,
    val step: Double,
    val ticks: List<Double>
)

private fun computeNiceAxis(rawMin: Double, rawMax: Double, targetTicks: Int = 5, anchorZero: Boolean = false): NiceAxis {
    var lo = if (anchorZero) minOf(0.0, rawMin) else rawMin
    var hi = if (anchorZero) maxOf(0.0, rawMax) else rawMax
    if (lo == hi) {
        val pad = if (lo == 0.0) 1.0 else kotlin.math.abs(lo) * 0.2
        lo -= pad
        hi += pad
    }
    val range = niceNum(hi - lo, round = false)
    val step = niceNum(range / (targetTicks - 1).coerceAtLeast(1), round = true)
    val niceMin = floor(lo / step) * step
    val niceMax = ceil(hi / step) * step
    val ticks = mutableListOf<Double>()
    var v = niceMin
    var guard = 0
    while (v <= niceMax + step * 0.01 && guard < 12) {
        ticks.add(if (kotlin.math.abs(v) < step * 1e-6) 0.0 else v)
        v += step
        guard++
    }
    return NiceAxis(niceMin, niceMax, step, ticks)
}

private fun niceNum(range: Double, round: Boolean): Double {
    val exp = floor(log10(range.coerceAtLeast(1e-12)))
    val frac = range / 10.0.pow(exp)
    val niceFrac = if (round) {
        when {
            frac < 1.5 -> 1.0
            frac < 3.0 -> 2.0
            frac < 7.0 -> 5.0
            else -> 10.0
        }
    } else {
        when {
            frac <= 1.0 -> 1.0
            frac <= 2.0 -> 2.0
            frac <= 5.0 -> 5.0
            else -> 10.0
        }
    }
    return niceFrac * 10.0.pow(exp)
}

/**
 * Publication-style time-series chart supporting single or dual-series comparison,
 * Line+Area or Bar modes, nice Y-axis ticks, dashed horizontal gridlines, clean spines,
 * APA figure caption, source footnote, and interactive touch crosshair tooltip.
 */
@Composable
fun PublicationTimeSeriesChart(
    figureNumber: String? = null,
    title: String,
    subtitle: String,
    primaryLabel: String,
    primaryPoints: List<DataPoint>,
    comparisonLabel: String? = null,
    comparisonPoints: List<DataPoint> = emptyList(),
    chartMode: PublicationChartMode = PublicationChartMode.LINE,
    sourceText: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val compareColor = MaterialTheme.colorScheme.tertiary
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val gridColor = semantic.hairline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val bgCard = MaterialTheme.colorScheme.surfaceContainerLowest
    val textMeasurer = rememberTextMeasurer()
    val chartLocale = LocalConfiguration.current.locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.US

    val primaryChrono = remember(primaryPoints) { primaryPoints.sortedBy { it.year } }
    val compareChrono = remember(comparisonPoints) { comparisonPoints.sortedBy { it.year } }

    val allYears = remember(primaryChrono, compareChrono) {
        (primaryChrono.map { it.year } + compareChrono.map { it.year }).distinct().sorted()
    }
    val primaryMap = remember(primaryChrono) { primaryChrono.associateBy { it.year } }
    val compareMap = remember(compareChrono) { compareChrono.associateBy { it.year } }

    val allValues = remember(primaryChrono, compareChrono) {
        primaryChrono.map { it.value } + compareChrono.map { it.value }
    }
    val axis = remember(allValues, chartMode) {
        val lo = allValues.minOrNull() ?: 0.0
        val hi = allValues.maxOrNull() ?: 1.0
        computeNiceAxis(lo, hi, targetTicks = 5, anchorZero = chartMode == PublicationChartMode.BAR)
    }

    var selectedYearIdx by remember(allYears) { mutableStateOf<Int?>(null) }

    val axisTextStyle = TextStyle(
        fontSize = 10.sp,
        fontFeatureSettings = "tnum",
        color = labelColor
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgCard)
            .border(1.dp, semantic.hairline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Publication-style figure header
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${figureNumber ?: stringResource(R.string.chart_figure_1)} $title",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 19.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Legend row
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendSwatch(color = primaryColor, label = primaryLabel, isBar = chartMode == PublicationChartMode.BAR)
            if (!comparisonLabel.isNullOrBlank() && compareChrono.isNotEmpty()) {
                LegendSwatch(color = compareColor, label = comparisonLabel, isBar = chartMode == PublicationChartMode.BAR)
            }
        }

        // Interactive hover/tap value readout
        val inspectedYear = selectedYearIdx?.let { allYears.getOrNull(it) }
        if (inspectedYear != null) {
            val pVal = primaryMap[inspectedYear]?.value
            val cVal = compareMap[inspectedYear]?.value
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.chart_inspected_year, inspectedYear),
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle).copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (pVal != null) {
                        Text(
                            text = "$primaryLabel: ${CitationAndStatsUtils.formatCompactNumber(pVal, chartLocale)}",
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                            color = primaryColor
                        )
                    }
                    if (cVal != null && !comparisonLabel.isNullOrBlank()) {
                        Text(
                            text = "$comparisonLabel: ${CitationAndStatsUtils.formatCompactNumber(cVal, chartLocale)}",
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                            color = compareColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Text(
                text = stringResource(R.string.chart_touch_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
        }

        if (allYears.isNotEmpty()) {
            val span = (axis.max - axis.min).takeIf { it > 1e-12 } ?: 1.0
            val chartSummary = stringResource(
                R.string.chart_summary_timeseries, title, allYears.size,
                allYears.first(), allYears.last()
            )
            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp)
                    .semantics { contentDescription = chartSummary }
                    .pointerInput(allYears) {
                        detectTapGestures { pos ->
                            val leftPad = 48.dp.toPx()
                            val rightPad = 12.dp.toPx()
                            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val frac = ((pos.x - leftPad) / plotW).coerceIn(0f, 1f)
                            val idx = (frac * (allYears.lastIndex)).roundToInt().coerceIn(0, allYears.lastIndex)
                            selectedYearIdx = idx
                        }
                    }
                    .pointerInput(allYears) {
                        detectHorizontalDragGestures(
                            onDragEnd = {},
                            onDragCancel = {},
                            onHorizontalDrag = { change, _ ->
                                val leftPad = 48.dp.toPx()
                                val rightPad = 12.dp.toPx()
                                val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                                val frac = ((change.position.x - leftPad) / plotW).coerceIn(0f, 1f)
                                selectedYearIdx = (frac * (allYears.lastIndex)).roundToInt().coerceIn(0, allYears.lastIndex)
                            }
                        )
                    }
            ) {
                val leftPad = 48.dp.toPx()
                val rightPad = 12.dp.toPx()
                val topPad = 10.dp.toPx()
                val bottomPad = 26.dp.toPx()
                val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                fun yFor(v: Double): Float {
                    return topPad + plotH * ((axis.max - v) / span).toFloat()
                }

                fun xForIdx(i: Int): Float {
                    return if (allYears.size == 1) leftPad + plotW / 2f
                    else leftPad + plotW * (i.toFloat() / allYears.lastIndex.toFloat())
                }

                // Horizontal gridlines & Y-axis ticks
                axis.ticks.forEach { tick ->
                    val y = yFor(tick)
                    val isZero = kotlin.math.abs(tick) < axis.step * 1e-6
                    drawLine(
                        color = if (isZero) axisColor.copy(alpha = 0.55f) else gridColor,
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + plotW, y),
                        strokeWidth = if (isZero) 1.5f else 1f,
                        pathEffect = if (isZero) null else dashEffect
                    )
                    val label = CitationAndStatsUtils.formatCompactNumber(tick, chartLocale)
                    val measured = textMeasurer.measure(label, style = axisTextStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                            y = y - measured.size.height / 2f
                        )
                    )
                }

                // Clean left + bottom publication axis spines
                drawLine(
                    color = axisColor,
                    start = Offset(leftPad, topPad),
                    end = Offset(leftPad, topPad + plotH),
                    strokeWidth = 1.6f
                )
                drawLine(
                    color = axisColor,
                    start = Offset(leftPad, topPad + plotH),
                    end = Offset(leftPad + plotW, topPad + plotH),
                    strokeWidth = 1.6f
                )

                // X-axis year tick labels (spaced smartly to avoid overlap)
                val maxLabels = 5
                val stride = ((allYears.size - 1).coerceAtLeast(1) / (maxLabels - 1).coerceAtLeast(1)).coerceAtLeast(1)
                allYears.forEachIndexed { idx, year ->
                    val showLabel = idx == 0 || idx == allYears.lastIndex || (idx % stride == 0 && (allYears.lastIndex - idx) >= stride / 2 + 1)
                    if (showLabel) {
                        val x = xForIdx(idx)
                        drawLine(
                            color = axisColor,
                            start = Offset(x, topPad + plotH),
                            end = Offset(x, topPad + plotH + 4.dp.toPx()),
                            strokeWidth = 1.4f
                        )
                        val yrStr = year.toString()
                        val m = textMeasurer.measure(yrStr, style = axisTextStyle)
                        drawText(
                            textLayoutResult = m,
                            topLeft = Offset(
                                x = (x - m.size.width / 2f).coerceIn(leftPad - 8f, size.width - m.size.width),
                                y = topPad + plotH + 6.dp.toPx()
                            )
                        )
                    }
                }

                val hasCompare = compareChrono.isNotEmpty()
                if (chartMode == PublicationChartMode.BAR) {
                    val zeroY = yFor(0.0).coerceIn(topPad, topPad + plotH)
                    val slotW = plotW / allYears.size.coerceAtLeast(1)
                    val groupW = (slotW * 0.72f).coerceAtLeast(4f)
                    val barW = if (hasCompare) (groupW / 2f - 1.5f).coerceAtLeast(2f) else groupW
                    allYears.forEachIndexed { idx, yr ->
                        val cx = if (allYears.size == 1) leftPad + plotW / 2f else leftPad + idx * slotW + slotW / 2f
                        primaryMap[yr]?.let { pt ->
                            val yVal = yFor(pt.value)
                            val top = minOf(zeroY, yVal)
                            val h = kotlin.math.abs(zeroY - yVal).coerceAtLeast(2f)
                            val left = if (hasCompare) cx - barW - 1f else cx - barW / 2f
                            drawRoundRect(
                                color = primaryColor,
                                topLeft = Offset(left, top),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                        compareMap[yr]?.let { pt ->
                            val yVal = yFor(pt.value)
                            val top = minOf(zeroY, yVal)
                            val h = kotlin.math.abs(zeroY - yVal).coerceAtLeast(2f)
                            drawRoundRect(
                                color = compareColor.copy(alpha = 0.85f),
                                topLeft = Offset(cx + 1f, top),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                } else {
                    // Comparison line (drawn first so primary stays crisp on top)
                    if (hasCompare) {
                        val compPath = Path()
                        var started = false
                        allYears.forEachIndexed { idx, yr ->
                            val pt = compareMap[yr] ?: return@forEachIndexed
                            val x = xForIdx(idx)
                            val y = yFor(pt.value)
                            if (!started) {
                                compPath.moveTo(x, y)
                                started = true
                            } else {
                                compPath.lineTo(x, y)
                            }
                        }
                        drawPath(
                            path = compPath,
                            color = compareColor,
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                            )
                        )
                        allYears.forEachIndexed { idx, yr ->
                            val pt = compareMap[yr] ?: return@forEachIndexed
                            drawCircle(
                                color = compareColor,
                                radius = if (selectedYearIdx == idx) 5.dp.toPx() else 2.6.dp.toPx(),
                                center = Offset(xForIdx(idx), yFor(pt.value))
                            )
                        }
                    }

                    // Primary line + subtle gradient area fill
                    val linePath = Path()
                    val areaPath = Path()
                    var started = false
                    var firstX = leftPad
                    var lastX = leftPad
                    val baseY = topPad + plotH
                    allYears.forEachIndexed { idx, yr ->
                        val pt = primaryMap[yr] ?: return@forEachIndexed
                        val x = xForIdx(idx)
                        val y = yFor(pt.value)
                        if (!started) {
                            linePath.moveTo(x, y)
                            areaPath.moveTo(x, baseY)
                            areaPath.lineTo(x, y)
                            firstX = x
                            started = true
                        } else {
                            linePath.lineTo(x, y)
                            areaPath.lineTo(x, y)
                        }
                        lastX = x
                    }
                    if (started) {
                        areaPath.lineTo(lastX, baseY)
                        areaPath.lineTo(firstX, baseY)
                        areaPath.close()
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.16f),
                                    primaryColor.copy(alpha = 0.01f)
                                ),
                                startY = topPad,
                                endY = baseY
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = primaryColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        allYears.forEachIndexed { idx, yr ->
                            val pt = primaryMap[yr] ?: return@forEachIndexed
                            val cx = xForIdx(idx)
                            val cy = yFor(pt.value)
                            val isSel = selectedYearIdx == idx
                            if (allYears.size <= 24 || isSel || idx == allYears.lastIndex) {
                                drawCircle(color = bgCard, radius = if (isSel) 6.dp.toPx() else 3.8.dp.toPx(), center = Offset(cx, cy))
                                drawCircle(color = primaryColor, radius = if (isSel) 4.4.dp.toPx() else 2.6.dp.toPx(), center = Offset(cx, cy))
                            }
                        }
                    }
                }

                // Vertical inspection crosshair
                selectedYearIdx?.let { selIdx ->
                    val x = xForIdx(selIdx)
                    drawLine(
                        color = primaryColor.copy(alpha = 0.45f),
                        start = Offset(x, topPad),
                        end = Offset(x, topPad + plotH),
                        strokeWidth = 1.4f,
                        pathEffect = dashEffect
                    )
                }
            }
        }

        // Publication-grade source note
        Text(
            text = stringResource(R.string.chart_source_note, sourceText),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = MaterialTheme.colorScheme.outline
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.chart_data_title),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            allYears.forEach { yr ->
                primaryMap[yr]?.let { pt ->
                    Text(
                        text = stringResource(
                            R.string.chart_row_year, yr, primaryLabel,
                            CitationAndStatsUtils.formatStatNumber(pt.value, chartLocale)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (comparisonLabel != null) {
                    compareMap[yr]?.let { pt ->
                        Text(
                            text = stringResource(
                                R.string.chart_row_year, yr, comparisonLabel,
                                CitationAndStatsUtils.formatStatNumber(pt.value, chartLocale)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendSwatch(color: Color, label: String, isBar: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(width = if (isBar) 10.dp else 14.dp, height = if (isBar) 10.dp else 3.dp)
                .clip(if (isBar) RoundedCornerShape(2.dp) else CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Publication-grade Statistical Power Curve chart (G*Power style):
 * Plots Statistical Power (1 - β) against Total Sample Size N with dashed target power threshold
 * and highlighted required minimum sample size marker.
 */
@Composable
fun PublicationPowerCurveChart(
    curvePoints: List<PowerCurvePoint>,
    requiredN: Int,
    targetPower: Double,
    modifier: Modifier = Modifier
) {
    if (curvePoints.size < 2) return
    val semantic = LocalSemanticColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val targetColor = MaterialTheme.colorScheme.tertiary
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val gridColor = semantic.hairline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val bgCard = MaterialTheme.colorScheme.surfaceContainerLowest
    val textMeasurer = rememberTextMeasurer()
    val chartLocale = LocalConfiguration.current.locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.US

    val minN = curvePoints.first().sampleSize.toDouble()
    val maxN = curvePoints.last().sampleSize.toDouble().coerceAtLeast(minN + 1.0)
    val axisTextStyle = TextStyle(fontSize = 10.sp, fontFeatureSettings = "tnum", color = labelColor)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgCard)
            .border(1.dp, semantic.hairline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.chart_power_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(
                R.string.chart_power_subtitle,
                String.format(chartLocale, "%.0f%%", targetPower * 100)
            ),
            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val powerSummary = stringResource(
            R.string.chart_summary_power, curvePoints.size,
            String.format(chartLocale, "%.0f%%", targetPower * 100)
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .semantics { contentDescription = powerSummary }
        ) {
            val leftPad = 38.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = 10.dp.toPx()
            val bottomPad = 24.dp.toPx()
            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

            fun xFor(n: Double): Float = leftPad + plotW * ((n - minN) / (maxN - minN)).toFloat().coerceIn(0f, 1f)
            fun yFor(p: Double): Float = topPad + plotH * (1.0 - p).toFloat().coerceIn(0f, 1f)

            listOf(0.0, 0.25, 0.5, 0.75, 1.0).forEach { tick ->
                val y = yFor(tick)
                drawLine(gridColor, Offset(leftPad, y), Offset(leftPad + plotW, y), 1f, pathEffect = dash)
                val label = String.format(chartLocale, "%.2f", tick)
                val m = textMeasurer.measure(label, style = axisTextStyle)
                drawText(m, topLeft = Offset((leftPad - m.size.width - 5.dp.toPx()).coerceAtLeast(0f), y - m.size.height / 2f))
            }

            // Target power dashed horizontal threshold
            val targetY = yFor(targetPower)
            drawLine(targetColor, Offset(leftPad, targetY), Offset(leftPad + plotW, targetY), 1.8f, pathEffect = dash)

            // Required N vertical marker
            val reqX = xFor(requiredN.toDouble())
            drawLine(primaryColor.copy(alpha = 0.65f), Offset(reqX, topPad), Offset(reqX, topPad + plotH), 1.8f, pathEffect = dash)

            // Axes
            drawLine(axisColor, Offset(leftPad, topPad), Offset(leftPad, topPad + plotH), 1.6f)
            drawLine(axisColor, Offset(leftPad, topPad + plotH), Offset(leftPad + plotW, topPad + plotH), 1.6f)

            // X ticks
            val xTicks = listOf(minN.toInt(), requiredN, maxN.toInt()).distinct()
            xTicks.forEach { xv ->
                val x = xFor(xv.toDouble())
                val m = textMeasurer.measure("N=$xv", style = axisTextStyle.copy(
                    color = if (xv == requiredN) primaryColor else labelColor,
                    fontWeight = if (xv == requiredN) FontWeight.Bold else FontWeight.Normal
                ))
                drawText(
                    m,
                    topLeft = Offset(
                        (x - m.size.width / 2f).coerceIn(leftPad - 10f, size.width - m.size.width),
                        topPad + plotH + 6.dp.toPx()
                    )
                )
            }

            // Power curve path + area
            val line = Path()
            val area = Path()
            curvePoints.forEachIndexed { idx, pt ->
                val x = xFor(pt.sampleSize.toDouble())
                val y = yFor(pt.power)
                if (idx == 0) {
                    line.moveTo(x, y)
                    area.moveTo(x, topPad + plotH)
                    area.lineTo(x, y)
                } else {
                    line.lineTo(x, y)
                    area.lineTo(x, y)
                }
            }
            area.lineTo(xFor(curvePoints.last().sampleSize.toDouble()), topPad + plotH)
            area.close()
            drawPath(
                area,
                brush = Brush.verticalGradient(
                    listOf(primaryColor.copy(alpha = 0.16f), primaryColor.copy(alpha = 0.01f)),
                    startY = topPad,
                    endY = topPad + plotH
                )
            )
            drawPath(line, color = primaryColor, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            // Highlight required N dot
            drawCircle(color = bgCard, radius = 6.dp.toPx(), center = Offset(reqX, targetY))
            drawCircle(color = primaryColor, radius = 4.2.dp.toPx(), center = Offset(reqX, targetY))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.chart_data_title),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            curvePoints.forEach { pt ->
                Text(
                    text = stringResource(
                        R.string.chart_row_power, pt.sampleSize,
                        String.format(Locale.US, "%.2f", pt.power)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(0.dp))
    }
}

/**
 * Publication-grade histogram chart with mean & median vertical reference lines.
 */
@Composable
fun PublicationHistogramChart(
    values: List<Double>,
    mean: Double,
    median: Double,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) return
    val semantic = LocalSemanticColors.current
    val barColor = MaterialTheme.colorScheme.primary
    val meanColor = MaterialTheme.colorScheme.error
    val medianColor = MaterialTheme.colorScheme.tertiary
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val bgCard = MaterialTheme.colorScheme.surfaceContainerLowest
    val textMeasurer = rememberTextMeasurer()
    val chartLocale = LocalConfiguration.current.locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.US

    val minV = values.minOrNull() ?: 0.0
    val maxV = values.maxOrNull() ?: 1.0
    val span = (maxV - minV).takeIf { it > 1e-12 } ?: 1.0
    val binCount = kotlin.math.sqrt(values.size.toDouble()).roundToInt().coerceIn(4, 10)
    val bins = remember(values, binCount) {
        val counts = IntArray(binCount)
        values.forEach { v ->
            val idx = (((v - minV) / span) * binCount).toInt().coerceIn(0, binCount - 1)
            counts[idx]++
        }
        counts
    }
    val maxFreq = (bins.maxOrNull() ?: 1).coerceAtLeast(1)
    val axisTextStyle = TextStyle(fontSize = 10.sp, fontFeatureSettings = "tnum", color = labelColor)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgCard)
            .border(1.dp, semantic.hairline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.chart_histogram_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendSwatch(color = barColor, label = stringResource(R.string.chart_legend_frequency), isBar = true)
            LegendSwatch(color = meanColor, label = stringResource(R.string.chart_legend_mean, CitationAndStatsUtils.formatStatNumber(mean, chartLocale)), isBar = false)
            LegendSwatch(color = medianColor, label = stringResource(R.string.chart_legend_median, CitationAndStatsUtils.formatStatNumber(median, chartLocale)), isBar = false)
        }
        val histSummary = stringResource(
            R.string.chart_summary_histogram, values.size,
            CitationAndStatsUtils.formatStatNumber(mean, chartLocale),
            CitationAndStatsUtils.formatStatNumber(median, chartLocale)
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .semantics { contentDescription = histSummary }
        ) {
            val leftPad = 32.dp.toPx()
            val rightPad = 12.dp.toPx()
            val topPad = 10.dp.toPx()
            val bottomPad = 22.dp.toPx()
            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)

            val binW = plotW / binCount
            bins.forEachIndexed { idx, freq ->
                val h = (freq.toFloat() / maxFreq.toFloat()) * plotH
                drawRoundRect(
                    color = barColor.copy(alpha = 0.78f),
                    topLeft = Offset(leftPad + idx * binW + 2f, topPad + plotH - h),
                    size = Size((binW - 4f).coerceAtLeast(2f), h),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }

            // Mean & median vertical markers
            val meanX = leftPad + plotW * ((mean - minV) / span).toFloat().coerceIn(0f, 1f)
            val medianX = leftPad + plotW * ((median - minV) / span).toFloat().coerceIn(0f, 1f)
            drawLine(meanColor, Offset(meanX, topPad), Offset(meanX, topPad + plotH), 2.2f, pathEffect = dash)
            drawLine(medianColor, Offset(medianX, topPad), Offset(medianX, topPad + plotH), 2.2f)

            // Axes
            drawLine(axisColor, Offset(leftPad, topPad), Offset(leftPad, topPad + plotH), 1.6f)
            drawLine(axisColor, Offset(leftPad, topPad + plotH), Offset(leftPad + plotW, topPad + plotH), 1.6f)

            // Y max + 0
            val mMax = textMeasurer.measure("$maxFreq", style = axisTextStyle)
            drawText(mMax, topLeft = Offset((leftPad - mMax.size.width - 5.dp.toPx()).coerceAtLeast(0f), topPad))
            val mZero = textMeasurer.measure("0", style = axisTextStyle)
            drawText(mZero, topLeft = Offset((leftPad - mZero.size.width - 5.dp.toPx()).coerceAtLeast(0f), topPad + plotH - mZero.size.height))

            // X min + max
            val mMin = textMeasurer.measure(CitationAndStatsUtils.formatCompactNumber(minV, chartLocale), style = axisTextStyle)
            drawText(mMin, topLeft = Offset(leftPad, topPad + plotH + 5.dp.toPx()))
            val mMaxX = textMeasurer.measure(CitationAndStatsUtils.formatCompactNumber(maxV, chartLocale), style = axisTextStyle)
            drawText(mMaxX, topLeft = Offset(leftPad + plotW - mMaxX.size.width, topPad + plotH + 5.dp.toPx()))
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.chart_data_title),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.chart_row_label_value, stringResource(R.string.chart_label_n), values.size.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.chart_row_label_value, stringResource(R.string.chart_label_mean), CitationAndStatsUtils.formatStatNumber(mean, chartLocale)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.chart_row_label_value, stringResource(R.string.chart_label_median), CitationAndStatsUtils.formatStatNumber(median, chartLocale)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.chart_row_label_value, stringResource(R.string.chart_label_min), CitationAndStatsUtils.formatStatNumber(minV, chartLocale)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.chart_row_label_value, stringResource(R.string.chart_label_max), CitationAndStatsUtils.formatStatNumber(maxV, chartLocale)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
