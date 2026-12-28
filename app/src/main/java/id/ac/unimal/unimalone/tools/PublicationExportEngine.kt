/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Engine ekspor figur ilmiah ke SVG/PDF/PNG lengkap preflight DPI, simulasi buta warna, dan stempel watermark opsional buat data contoh sintetis.
 */

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Journal physical column width presets in millimeters.
 */
enum class FigureColumnPreset(
    val label: String,
    val widthMm: Double,
    val heightMm: Double
) {
    SINGLE_84MM("Single (84 mm)", 84.0, 64.0),
    ONE_HALF_130MM("1.5 Kolom (130 mm)", 130.0, 88.0),
    DOUBLE_174MM("Double (174 mm)", 174.0, 108.0),
    SLIDE_16_9("Slide 16:9", 338.0, 190.0),
    CUSTOM("Kustom", 150.0, 100.0)
}

/**
 * Scientific color palettes designed for print clarity and colorblind safety.
 */
enum class ScientificPalette(
    val label: String,
    val backgroundArgb: Int,
    val foregroundArgb: Int,
    val mutedArgb: Int,
    val gridArgb: Int,
    val seriesArgb: List<Int>
) {
    JOURNAL_CRISP(
        label = "Journal Crisp",
        backgroundArgb = 0xFFFFFFFF.toInt(),
        foregroundArgb = 0xFF1A1C1E.toInt(),
        mutedArgb = 0xFF5A6068.toInt(),
        gridArgb = 0xFFE2E6EC.toInt(),
        seriesArgb = listOf(0xFF1D4E89.toInt(), 0xFFD95F02.toInt(), 0xFF1B9E77.toInt(), 0xFF7570B3.toInt(), 0xFFE7298A.toInt())
    ),
    OKABE_ITO(
        label = "Okabe-Ito",
        backgroundArgb = 0xFFFFFFFF.toInt(),
        foregroundArgb = 0xFF111111.toInt(),
        mutedArgb = 0xFF4D5258.toInt(),
        gridArgb = 0xFFE4E7EB.toInt(),
        seriesArgb = listOf(0xFF0072B2.toInt(), 0xFFE69F00.toInt(), 0xFF009E73.toInt(), 0xFFD55E00.toInt(), 0xFFCC79A7.toInt(), 0xFF56B4E9.toInt())
    ),
    APA_MONO(
        label = "APA Monochrome",
        backgroundArgb = 0xFFFFFFFF.toInt(),
        foregroundArgb = 0xFF000000.toInt(),
        mutedArgb = 0xFF4F4F4F.toInt(),
        gridArgb = 0xFFDDDDDD.toInt(),
        seriesArgb = listOf(0xFF111111.toInt(), 0xFF5C5C5C.toInt(), 0xFF8C8C8C.toInt(), 0xFF333333.toInt(), 0xFFB3B3B3.toInt())
    ),
    VIRIDIS(
        label = "Viridis",
        backgroundArgb = 0xFFFFFFFF.toInt(),
        foregroundArgb = 0xFF14181F.toInt(),
        mutedArgb = 0xFF525A66.toInt(),
        gridArgb = 0xFFE3E7EC.toInt(),
        seriesArgb = listOf(0xFF440154.toInt(), 0xFF31688E.toInt(), 0xFF35B779.toInt(), 0xFFFDE725.toInt(), 0xFF21918C.toInt())
    ),
    PLASMA(
        label = "Plasma",
        backgroundArgb = 0xFFFFFFFF.toInt(),
        foregroundArgb = 0xFF17131D.toInt(),
        mutedArgb = 0xFF595163.toInt(),
        gridArgb = 0xFFE6E2EB.toInt(),
        seriesArgb = listOf(0xFF0D0887.toInt(), 0xFF7E03A8.toInt(), 0xFFCC4778.toInt(), 0xFFF89540.toInt(), 0xFFF0F921.toInt())
    ),
    DARK_PREVIEW(
        label = "Dark Preview",
        backgroundArgb = 0xFF12151C.toInt(),
        foregroundArgb = 0xFFE8ECF2.toInt(),
        mutedArgb = 0xFF9AA3B2.toInt(),
        gridArgb = 0xFF2A313D.toInt(),
        seriesArgb = listOf(0xFF56B4E9.toInt(), 0xFFE69F00.toInt(), 0xFF35B779.toInt(), 0xFFCC79A7.toInt(), 0xFFD55E00.toInt())
    )
}

/**
 * Real-time Viénot (1999) linear-RGB 3x3 color-vision deficiency simulation.
 */
enum class ColorblindSimulation(val label: String) {
    NORMAL("Normal"),
    GRAYSCALE("Grayscale"),
    PROTANOPIA("Protanopia"),
    DEUTERANOPIA("Deuteranopia"),
    TRITANOPIA("Tritanopia")
}

object ColorblindSimulator {
    private fun srgbToLinear(c: Int): Double {
        val s = (c.coerceIn(0, 255)) / 255.0
        return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    private fun linearToSrgb(l: Double): Int {
        val c = l.coerceIn(0.0, 1.0)
        val s = if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - 0.055
        return (s * 255.0).roundToInt().coerceIn(0, 255)
    }

    /**
     * Transforms an ARGB color using Viénot (1999) simulation matrices in linear RGB.
     */
    fun simulate(argb: Int, mode: ColorblindSimulation): Int {
        if (mode == ColorblindSimulation.NORMAL) return argb
        val a = (argb ushr 24) and 0xFF
        val r = srgbToLinear((argb ushr 16) and 0xFF)
        val g = srgbToLinear((argb ushr 8) and 0xFF)
        val b = srgbToLinear(argb and 0xFF)

        val (nr, ng, nb) = when (mode) {
            ColorblindSimulation.NORMAL -> Triple(r, g, b)
            ColorblindSimulation.GRAYSCALE -> {
                val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
                Triple(lum, lum, lum)
            }
            ColorblindSimulation.PROTANOPIA -> Triple(
                0.152286 * r + 1.052583 * g - 0.204868 * b,
                0.114503 * r + 0.786281 * g + 0.099216 * b,
                -0.003882 * r - 0.048116 * g + 1.051998 * b
            )
            ColorblindSimulation.DEUTERANOPIA -> Triple(
                0.367322 * r + 0.860646 * g - 0.227968 * b,
                0.280085 * r + 0.672501 * g + 0.047413 * b,
                -0.011820 * r + 0.042940 * g + 0.968881 * b
            )
            ColorblindSimulation.TRITANOPIA -> Triple(
                1.255528 * r - 0.076749 * g - 0.178779 * b,
                -0.078411 * r + 0.930809 * g + 0.147602 * b,
                0.004733 * r + 0.691367 * g + 0.303900 * b
            )
        }
        return (a shl 24) or
            (linearToSrgb(nr) shl 16) or
            (linearToSrgb(ng) shl 8) or
            linearToSrgb(nb)
    }

    fun argbToHex(argb: Int): String =
        String.format(Locale.US, "#%06X", argb and 0xFFFFFF)
}

sealed interface ExportFigurePrimitive {
    data class Rect(
        val x: Double,
        val y: Double,
        val w: Double,
        val h: Double,
        val fillIndex: Int = 0,
        val customFillArgb: Int? = null,
        val strokeArgb: Int? = null,
        val strokeWidthPt: Double = 0.0,
        val rx: Double = 0.0,
        val layer: String = "data"
    ) : ExportFigurePrimitive

    data class Line(
        val x1: Double,
        val y1: Double,
        val x2: Double,
        val y2: Double,
        val colorIndex: Int? = null,
        val customArgb: Int? = null,
        val strokeWidthPt: Double = 1.0,
        val dashed: Boolean = false,
        val layer: String = "axes"
    ) : ExportFigurePrimitive

    data class Polyline(
        val points: List<Pair<Double, Double>>,
        val colorIndex: Int = 0,
        val strokeWidthPt: Double = 1.4,
        val dashed: Boolean = false,
        val layer: String = "data"
    ) : ExportFigurePrimitive

    data class Circle(
        val cx: Double,
        val cy: Double,
        val r: Double,
        val fillIndex: Int? = null,
        val customFillArgb: Int? = null,
        val strokeArgb: Int? = null,
        val strokeWidthPt: Double = 0.0,
        val layer: String = "data"
    ) : ExportFigurePrimitive

    data class Label(
        val x: Double,
        val y: Double,
        val text: String,
        val fontSizePt: Double = 8.0,
        val bold: Boolean = false,
        val anchor: String = "start", // start | middle | end
        val isMuted: Boolean = false,
        val customArgb: Int? = null,
        val layer: String = "labels"
    ) : ExportFigurePrimitive
}

/**
 * Pure-Kotlin vector scene in normalized millimeter coordinate space [0..widthMm, 0..heightMm].
 * Can be rendered losslessly to SVG, Android Vector PdfDocument, and 300/600 DPI PNG.
 */
data class ExportFigureScene(
    val title: String,
    val subtitle: String,
    val caption: String,
    val sourceFootnote: String,
    val designWidthPt: Double = 420.0,
    val designHeightPt: Double = 280.0,
    val primitives: List<ExportFigurePrimitive>
)

data class FigurePreflightReport(
    val effectiveMinFontPt: Double,
    val targetDpi: Int,
    val targetWidthPx: Int,
    val targetHeightPx: Int,
    val warnings: List<String>,
    val isReady: Boolean
)

enum class FigureExportFormat(val extension: String, val mimeType: String, val label: String) {
    SVG("svg", "image/svg+xml", "SVG Vektor"),
    PDF("pdf", "application/pdf", "Vector PDF"),
    PNG_300("png", "image/png", "PNG 300 DPI"),
    PNG_600("png", "image/png", "PNG 600 DPI")
}

object PublicationExportEngine {

    private const val MM_TO_PT = 72.0 / 25.4
    private const val MM_TO_INCH = 1.0 / 25.4

    fun runPreflight(
        scene: ExportFigureScene,
        preset: FigureColumnPreset,
        dpi: Int,
        customWidthMm: Double = preset.widthMm,
        customHeightMm: Double = preset.heightMm
    ): FigurePreflightReport {
        val wMm = if (preset == FigureColumnPreset.CUSTOM) customWidthMm.coerceIn(40.0, 420.0) else preset.widthMm
        val hMm = if (preset == FigureColumnPreset.CUSTOM) customHeightMm.coerceIn(30.0, 320.0) else preset.heightMm
        val targetWidthPt = wMm * MM_TO_PT
        val scale = targetWidthPt / max(1.0, scene.designWidthPt)

        val minRawFontPt = scene.primitives
            .filterIsInstance<ExportFigurePrimitive.Label>()
            .minOfOrNull { it.fontSizePt } ?: 8.0
        val effectiveMinPt = minRawFontPt * scale

        val widthPx = ceil(wMm * MM_TO_INCH * dpi).toInt()
        val heightPx = ceil(hMm * MM_TO_INCH * dpi).toInt()

        val warnings = mutableListOf<String>()
        if (effectiveMinPt < 6.0) {
            warnings.add(
                String.format(
                    Locale.US,
                    "Teks terkecil menjadi %.1f pt pada lebar %.0f mm (disarankan ≥ 6 pt). Pilih kolom lebih lebar.",
                    effectiveMinPt, wMm
                )
            )
        }
        if (dpi < 300) {
            warnings.add("Resolusi PNG di bawah 300 DPI ($dpi DPI) tidak memenuhi standar cetak jurnal.")
        }
        if (widthPx > 8200 || heightPx > 8200) {
            warnings.add("Dimensi piksel sangat besar (${widthPx}×${heightPx} px); pertimbangkan SVG atau Vector PDF.")
        }
        return FigurePreflightReport(
            effectiveMinFontPt = effectiveMinPt,
            targetDpi = dpi,
            targetWidthPx = widthPx,
            targetHeightPx = heightPx,
            warnings = warnings,
            isReady = warnings.isEmpty()
        )
    }

    /**
     * Generates a clean, layered SVG document (<g id="layer-*">) editable in Inkscape/Illustrator.
     */
    fun renderSvg(
        scene: ExportFigureScene,
        preset: FigureColumnPreset,
        palette: ScientificPalette,
        simulation: ColorblindSimulation = ColorblindSimulation.NORMAL,
        includeFootnote: Boolean = true,
        customWidthMm: Double = preset.widthMm,
        customHeightMm: Double = preset.heightMm,
        sampleWatermarkText: String? = null
    ): String {
        val wMm = if (preset == FigureColumnPreset.CUSTOM) customWidthMm.coerceIn(40.0, 420.0) else preset.widthMm
        val hMm = if (preset == FigureColumnPreset.CUSTOM) customHeightMm.coerceIn(30.0, 320.0) else preset.heightMm

        fun col(argb: Int): String = ColorblindSimulator.argbToHex(ColorblindSimulator.simulate(argb, simulation))
        fun seriesCol(idx: Int): String = col(palette.seriesArgb[idx.mod(palette.seriesArgb.size)])
        fun esc(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
        fun fmt(v: Double): String = String.format(Locale.US, "%.2f", v)

        val extraFootPt = if (includeFootnote && scene.sourceFootnote.isNotBlank()) 18.0 else 0.0
        val vbW = scene.designWidthPt
        val vbH = scene.designHeightPt + extraFootPt

        val byLayer = scene.primitives.groupBy {
            when (it) {
                is ExportFigurePrimitive.Rect -> it.layer
                is ExportFigurePrimitive.Line -> it.layer
                is ExportFigurePrimitive.Polyline -> it.layer
                is ExportFigurePrimitive.Circle -> it.layer
                is ExportFigurePrimitive.Label -> it.layer
            }
        }
        val layerOrder = listOf("background", "grid", "axes", "data", "annotations", "labels")
        val allLayers = (layerOrder + byLayer.keys).distinct()

        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine(
                """<svg xmlns="http://www.w3.org/2000/svg" width="${fmt(wMm)}mm" height="${fmt(hMm)}mm" viewBox="0 0 ${fmt(vbW)} ${fmt(vbH)}">"""
            )
            appendLine("  <title>${esc(scene.title)}</title>")
            appendLine("""  <g id="layer-background">""")
            appendLine("""    <rect x="0" y="0" width="${fmt(vbW)}" height="${fmt(vbH)}" fill="${col(palette.backgroundArgb)}"/>""")
            appendLine("  </g>")

            allLayers.filter { it != "background" }.forEach { layer ->
                val items = byLayer[layer].orEmpty()
                if (items.isEmpty()) return@forEach
                appendLine("""  <g id="layer-${esc(layer)}">""")
                items.forEach { p ->
                    when (p) {
                        is ExportFigurePrimitive.Rect -> {
                            val fill = p.customFillArgb?.let(::col) ?: seriesCol(p.fillIndex)
                            val strokeAttr = p.strokeArgb?.let {
                                """ stroke="${col(it)}" stroke-width="${fmt(p.strokeWidthPt)}""""
                            }.orEmpty()
                            val rxAttr = if (p.rx > 0.0) """ rx="${fmt(p.rx)}"""" else ""
                            appendLine("""    <rect x="${fmt(p.x)}" y="${fmt(p.y)}" width="${fmt(max(0.0, p.w))}" height="${fmt(max(0.0, p.h))}" fill="$fill"$rxAttr$strokeAttr/>""")
                        }
                        is ExportFigurePrimitive.Line -> {
                            val stroke = when {
                                p.customArgb != null -> col(p.customArgb)
                                p.colorIndex != null -> seriesCol(p.colorIndex)
                                p.layer == "grid" -> col(palette.gridArgb)
                                else -> col(palette.foregroundArgb)
                            }
                            val dash = if (p.dashed) """ stroke-dasharray="3,2.5"""" else ""
                            appendLine("""    <line x1="${fmt(p.x1)}" y1="${fmt(p.y1)}" x2="${fmt(p.x2)}" y2="${fmt(p.y2)}" stroke="$stroke" stroke-width="${fmt(p.strokeWidthPt)}" stroke-linecap="round"$dash/>""")
                        }
                        is ExportFigurePrimitive.Polyline -> {
                            val stroke = seriesCol(p.colorIndex)
                            val dash = if (p.dashed) """ stroke-dasharray="4,3"""" else ""
                            val pts = p.points.joinToString(" ") { "${fmt(it.first)},${fmt(it.second)}" }
                            appendLine("""    <polyline points="$pts" fill="none" stroke="$stroke" stroke-width="${fmt(p.strokeWidthPt)}" stroke-linejoin="round" stroke-linecap="round"$dash/>""")
                        }
                        is ExportFigurePrimitive.Circle -> {
                            val fill = when {
                                p.customFillArgb != null -> col(p.customFillArgb)
                                p.fillIndex != null -> seriesCol(p.fillIndex)
                                else -> "none"
                            }
                            val strokeAttr = p.strokeArgb?.let {
                                """ stroke="${col(it)}" stroke-width="${fmt(p.strokeWidthPt)}""""
                            }.orEmpty()
                            appendLine("""    <circle cx="${fmt(p.cx)}" cy="${fmt(p.cy)}" r="${fmt(p.r)}" fill="$fill"$strokeAttr/>""")
                        }
                        is ExportFigurePrimitive.Label -> {
                            val fill = when {
                                p.customArgb != null -> col(p.customArgb)
                                p.isMuted -> col(palette.mutedArgb)
                                else -> col(palette.foregroundArgb)
                            }
                            val weight = if (p.bold) """ font-weight="700"""" else ""
                            appendLine(
                                """    <text x="${fmt(p.x)}" y="${fmt(p.y)}" fill="$fill" font-family="Inter, Arial, sans-serif" font-size="${fmt(p.fontSizePt)}" text-anchor="${p.anchor}"$weight style="font-variant-numeric: tabular-nums;">${esc(p.text)}</text>"""
                            )
                        }
                    }
                }
                appendLine("  </g>")
            }

            if (!sampleWatermarkText.isNullOrBlank()) {
                appendLine("""  <g id="layer-sample-watermark" opacity="0.22">""")
                appendLine(
                    """    <text x="${fmt(vbW / 2.0)}" y="${fmt(vbH / 2.0)}" fill="${col(palette.mutedArgb)}" font-family="Inter, Arial, sans-serif" font-size="18" font-weight="700" text-anchor="middle" transform="rotate(-20 ${fmt(vbW / 2.0)} ${fmt(vbH / 2.0)})">${esc(sampleWatermarkText)}</text>"""
                )
                appendLine("  </g>")
            }
            if (includeFootnote && scene.sourceFootnote.isNotBlank()) {
                appendLine("""  <g id="layer-footnote">""")
                appendLine(
                    """    <text x="12" y="${fmt(scene.designHeightPt + 11.0)}" fill="${col(palette.mutedArgb)}" font-family="Inter, Arial, sans-serif" font-size="6.5">${esc(scene.sourceFootnote)}</text>"""
                )
                appendLine("  </g>")
            }
            appendLine("</svg>")
        }
    }

    /**
     * Draws an ExportFigureScene onto any Android Canvas (used for PdfDocument vector PDF and Bitmap PNG).
     */
    fun drawToCanvas(
        canvas: Canvas,
        widthPx: Float,
        heightPx: Float,
        scene: ExportFigureScene,
        palette: ScientificPalette,
        simulation: ColorblindSimulation = ColorblindSimulation.NORMAL,
        includeFootnote: Boolean = true,
        sampleWatermarkText: String? = null
    ) {
        val extraFootPt = if (includeFootnote && scene.sourceFootnote.isNotBlank()) 18.0 else 0.0
        val totalH = scene.designHeightPt + extraFootPt
        val scaleX = widthPx / max(1.0, scene.designWidthPt).toFloat()
        val scaleY = heightPx / max(1.0, totalH).toFloat()
        val s = min(scaleX, scaleY)
        val offsetX = (widthPx - scene.designWidthPt.toFloat() * s) / 2f
        val offsetY = (heightPx - totalH.toFloat() * s) / 2f

        fun sim(argb: Int): Int = ColorblindSimulator.simulate(argb, simulation)
        fun seriesCol(idx: Int): Int = sim(palette.seriesArgb[idx.mod(palette.seriesArgb.size)])

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sim(palette.backgroundArgb)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, widthPx, heightPx, bgPaint)

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(s, s)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val dashEffect = DashPathEffect(floatArrayOf(3f, 2.5f), 0f)

        scene.primitives.forEach { p ->
            when (p) {
                is ExportFigurePrimitive.Rect -> {
                    paint.pathEffect = null
                    paint.style = Paint.Style.FILL
                    paint.color = p.customFillArgb?.let(::sim) ?: seriesCol(p.fillIndex)
                    val rect = RectF(p.x.toFloat(), p.y.toFloat(), (p.x + p.w).toFloat(), (p.y + p.h).toFloat())
                    if (p.rx > 0.0) {
                        canvas.drawRoundRect(rect, p.rx.toFloat(), p.rx.toFloat(), paint)
                    } else {
                        canvas.drawRect(rect, paint)
                    }
                    if (p.strokeArgb != null && p.strokeWidthPt > 0.0) {
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = p.strokeWidthPt.toFloat()
                        paint.color = sim(p.strokeArgb)
                        if (p.rx > 0.0) {
                            canvas.drawRoundRect(rect, p.rx.toFloat(), p.rx.toFloat(), paint)
                        } else {
                            canvas.drawRect(rect, paint)
                        }
                    }
                }
                is ExportFigurePrimitive.Line -> {
                    paint.style = Paint.Style.STROKE
                    paint.strokeCap = Paint.Cap.ROUND
                    paint.strokeWidth = p.strokeWidthPt.toFloat()
                    paint.color = when {
                        p.customArgb != null -> sim(p.customArgb)
                        p.colorIndex != null -> seriesCol(p.colorIndex)
                        p.layer == "grid" -> sim(palette.gridArgb)
                        else -> sim(palette.foregroundArgb)
                    }
                    paint.pathEffect = if (p.dashed) dashEffect else null
                    canvas.drawLine(p.x1.toFloat(), p.y1.toFloat(), p.x2.toFloat(), p.y2.toFloat(), paint)
                }
                is ExportFigurePrimitive.Polyline -> {
                    if (p.points.size >= 2) {
                        paint.style = Paint.Style.STROKE
                        paint.strokeCap = Paint.Cap.ROUND
                        paint.strokeJoin = Paint.Join.ROUND
                        paint.strokeWidth = p.strokeWidthPt.toFloat()
                        paint.color = seriesCol(p.colorIndex)
                        paint.pathEffect = if (p.dashed) DashPathEffect(floatArrayOf(4f, 3f), 0f) else null
                        val path = android.graphics.Path().apply {
                            moveTo(p.points[0].first.toFloat(), p.points[0].second.toFloat())
                            for (i in 1 until p.points.size) {
                                lineTo(p.points[i].first.toFloat(), p.points[i].second.toFloat())
                            }
                        }
                        canvas.drawPath(path, paint)
                    }
                }
                is ExportFigurePrimitive.Circle -> {
                    paint.pathEffect = null
                    if (p.customFillArgb != null || p.fillIndex != null) {
                        paint.style = Paint.Style.FILL
                        paint.color = p.customFillArgb?.let(::sim) ?: seriesCol(p.fillIndex!!)
                        canvas.drawCircle(p.cx.toFloat(), p.cy.toFloat(), p.r.toFloat(), paint)
                    }
                    if (p.strokeArgb != null && p.strokeWidthPt > 0.0) {
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = p.strokeWidthPt.toFloat()
                        paint.color = sim(p.strokeArgb)
                        canvas.drawCircle(p.cx.toFloat(), p.cy.toFloat(), p.r.toFloat(), paint)
                    }
                }
                is ExportFigurePrimitive.Label -> {
                    paint.pathEffect = null
                    paint.style = Paint.Style.FILL
                    paint.textSize = p.fontSizePt.toFloat()
                    paint.typeface = if (p.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    paint.textAlign = when (p.anchor) {
                        "middle" -> Paint.Align.CENTER
                        "end" -> Paint.Align.RIGHT
                        else -> Paint.Align.LEFT
                    }
                    paint.color = when {
                        p.customArgb != null -> sim(p.customArgb)
                        p.isMuted -> sim(palette.mutedArgb)
                        else -> sim(palette.foregroundArgb)
                    }
                    canvas.drawText(p.text, p.x.toFloat(), p.y.toFloat(), paint)
                }
            }
        }

        if (!sampleWatermarkText.isNullOrBlank()) {
            canvas.save()
            canvas.rotate(-20f, (scene.designWidthPt / 2.0).toFloat(), (scene.designHeightPt / 2.0).toFloat())
            paint.pathEffect = null
            paint.style = Paint.Style.FILL
            paint.textSize = 18f
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textAlign = Paint.Align.CENTER
            val baseCol = sim(palette.mutedArgb)
            paint.color = (0x38 shl 24) or (baseCol and 0xFFFFFF)
            canvas.drawText(
                sampleWatermarkText,
                (scene.designWidthPt / 2.0).toFloat(),
                (scene.designHeightPt / 2.0).toFloat(),
                paint
            )
            canvas.restore()
        }
        if (includeFootnote && scene.sourceFootnote.isNotBlank()) {
            paint.pathEffect = null
            paint.style = Paint.Style.FILL
            paint.textSize = 6.5f
            paint.typeface = Typeface.DEFAULT
            paint.textAlign = Paint.Align.LEFT
            paint.color = sim(palette.mutedArgb)
            canvas.drawText(scene.sourceFootnote, 12f, (scene.designHeightPt + 11.0).toFloat(), paint)
        }
        canvas.restore()
    }

    /**
     * Convenience builder converting time-series points to a publication ExportFigureScene.
     */
    fun buildTimeSeriesScene(
        title: String,
        subtitle: String,
        sourceFootnote: String,
        primaryLabel: String,
        primaryPoints: List<DataPoint>,
        compareLabel: String? = null,
        comparePoints: List<DataPoint> = emptyList(),
        asBar: Boolean = false
    ): ExportFigureScene {
        val w = 420.0
        val h = 265.0
        val padL = 48.0
        val padR = 16.0
        val padT = 44.0
        val padB = 34.0
        val plotW = w - padL - padR
        val plotH = h - padT - padB
        val primitives = mutableListOf<ExportFigurePrimitive>()

        primitives.add(ExportFigurePrimitive.Label(padL, 18.0, title, fontSizePt = 10.5, bold = true, layer = "labels"))
        if (subtitle.isNotBlank()) {
            primitives.add(ExportFigurePrimitive.Label(padL, 30.0, subtitle, fontSizePt = 7.5, isMuted = true, layer = "labels"))
        }

        val allYears = (primaryPoints.map { it.year } + comparePoints.map { it.year }).distinct().sorted()
        val allVals = primaryPoints.map { it.value } + comparePoints.map { it.value }
        if (allYears.isNotEmpty() && allVals.isNotEmpty()) {
            val minV = min(0.0, allVals.minOrNull() ?: 0.0)
            val maxV = max(1e-6, allVals.maxOrNull() ?: 1.0)
            val spanV = (maxV - minV).coerceAtLeast(1e-6)
            val yLo = minV
            val yHi = maxV + spanV * 0.08
            val ySpan = yHi - yLo

            // Grid & Y labels
            val ticks = 4
            for (i in 0..ticks) {
                val frac = i.toDouble() / ticks
                val v = yLo + frac * ySpan
                val y = padT + plotH - frac * plotH
                if (i > 0) {
                    primitives.add(ExportFigurePrimitive.Line(padL, y, padL + plotW, y, strokeWidthPt = 0.5, dashed = true, layer = "grid"))
                }
                primitives.add(
                    ExportFigurePrimitive.Label(
                        padL - 5.0, y + 2.5, CitationAndStatsUtils.formatCompactNumber(v),
                        fontSizePt = 7.0, anchor = "end", isMuted = true, layer = "labels"
                    )
                )
            }
            // Axes
            primitives.add(ExportFigurePrimitive.Line(padL, padT, padL, padT + plotH, strokeWidthPt = 0.85, layer = "axes"))
            primitives.add(ExportFigurePrimitive.Line(padL, padT + plotH, padL + plotW, padT + plotH, strokeWidthPt = 0.85, layer = "axes"))

            val pMap = primaryPoints.associateBy { it.year }
            val cMap = comparePoints.associateBy { it.year }
            val slotW = plotW / max(1, allYears.size)

            if (asBar) {
                val hasCompare = comparePoints.isNotEmpty()
                val barW = if (hasCompare) slotW * 0.36 else slotW * 0.62
                val yZero = padT + plotH - ((0.0 - yLo) / ySpan).coerceIn(0.0, 1.0) * plotH
                allYears.forEachIndexed { idx, yr ->
                    val cx = padL + slotW * idx + slotW / 2.0
                    pMap[yr]?.let { pt ->
                        val yVal = padT + plotH - ((pt.value - yLo) / ySpan).coerceIn(0.0, 1.0) * plotH
                        val x = if (hasCompare) cx - barW - 0.8 else cx - barW / 2.0
                        primitives.add(ExportFigurePrimitive.Rect(x, min(yVal, yZero), barW, kotlin.math.abs(yZero - yVal), fillIndex = 0, rx = 1.0))
                    }
                    if (hasCompare) {
                        cMap[yr]?.let { pt ->
                            val yVal = padT + plotH - ((pt.value - yLo) / ySpan).coerceIn(0.0, 1.0) * plotH
                            primitives.add(ExportFigurePrimitive.Rect(cx + 0.8, min(yVal, yZero), barW, kotlin.math.abs(yZero - yVal), fillIndex = 1, rx = 1.0))
                        }
                    }
                }
            } else {
                val pCoords = allYears.mapIndexedNotNull { idx, yr ->
                    pMap[yr]?.let { pt ->
                        val x = if (allYears.size == 1) padL + plotW / 2.0 else padL + plotW * idx / (allYears.size - 1)
                        val y = padT + plotH - ((pt.value - yLo) / ySpan) * plotH
                        x to y
                    }
                }
                primitives.add(ExportFigurePrimitive.Polyline(pCoords, colorIndex = 0, strokeWidthPt = 1.8))
                if (pCoords.size <= 24) {
                    pCoords.forEach { (x, y) ->
                        primitives.add(ExportFigurePrimitive.Circle(x, y, 2.2, fillIndex = 0))
                    }
                }
                if (comparePoints.isNotEmpty()) {
                    val cCoords = allYears.mapIndexedNotNull { idx, yr ->
                        cMap[yr]?.let { pt ->
                            val x = if (allYears.size == 1) padL + plotW / 2.0 else padL + plotW * idx / (allYears.size - 1)
                            val y = padT + plotH - ((pt.value - yLo) / ySpan) * plotH
                            x to y
                        }
                    }
                    primitives.add(ExportFigurePrimitive.Polyline(cCoords, colorIndex = 1, strokeWidthPt = 1.6, dashed = true))
                }
            }

            // X labels (up to 7)
            val step = max(1, ceil(allYears.size / 7.0).toInt())
            allYears.forEachIndexed { idx, yr ->
                if (idx % step == 0 || idx == allYears.lastIndex) {
                    val x = if (asBar) padL + slotW * idx + slotW / 2.0
                    else if (allYears.size == 1) padL + plotW / 2.0
                    else padL + plotW * idx / (allYears.size - 1)
                    primitives.add(ExportFigurePrimitive.Label(x, padT + plotH + 12.0, yr.toString(), fontSizePt = 6.8, anchor = "middle", isMuted = true))
                }
            }

            // Legend
            primitives.add(ExportFigurePrimitive.Rect(padL, h - 13.0, 10.0, 4.0, fillIndex = 0, layer = "labels"))
            primitives.add(ExportFigurePrimitive.Label(padL + 14.0, h - 9.0, primaryLabel, fontSizePt = 7.0, layer = "labels"))
            if (!compareLabel.isNullOrBlank() && comparePoints.isNotEmpty()) {
                val lx = padL + 130.0
                primitives.add(ExportFigurePrimitive.Rect(lx, h - 13.0, 10.0, 4.0, fillIndex = 1, layer = "labels"))
                primitives.add(ExportFigurePrimitive.Label(lx + 14.0, h - 9.0, compareLabel, fontSizePt = 7.0, layer = "labels"))
            }
        }

        return ExportFigureScene(
            title = title,
            subtitle = subtitle,
            caption = "$title. $subtitle",
            sourceFootnote = sourceFootnote,
            designWidthPt = w,
            designHeightPt = h,
            primitives = primitives
        )
    }

    /**
     * Writes an exported SVG, Vector PDF, or 300/600 DPI PNG to cache/exports/ and launches Android share sheet.
     */
    fun exportAndShare(
        context: Context,
        scene: ExportFigureScene,
        fileBaseName: String,
        format: FigureExportFormat,
        preset: FigureColumnPreset,
        palette: ScientificPalette,
        simulation: ColorblindSimulation = ColorblindSimulation.NORMAL,
        includeFootnote: Boolean = true,
        customWidthMm: Double = preset.widthMm,
        customHeightMm: Double = preset.heightMm,
        sampleWatermarkText: String? = null
    ): Result<File> = runCatching {
        val safeName = fileBaseName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_-]"), "_")
            .take(40)
            .ifBlank { "figure" }
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "${safeName}.${format.extension}")

        val wMm = if (preset == FigureColumnPreset.CUSTOM) customWidthMm.coerceIn(40.0, 420.0) else preset.widthMm
        val hMm = if (preset == FigureColumnPreset.CUSTOM) customHeightMm.coerceIn(30.0, 320.0) else preset.heightMm

        when (format) {
            FigureExportFormat.SVG -> {
                val svg = renderSvg(scene, preset, palette, simulation, includeFootnote, customWidthMm, customHeightMm, sampleWatermarkText)
                outFile.writeText(svg, Charsets.UTF_8)
            }
            FigureExportFormat.PDF -> {
                val wPt = ceil(wMm * MM_TO_PT).toInt().coerceAtLeast(100)
                val hPt = ceil(hMm * MM_TO_PT).toInt().coerceAtLeast(80)
                val doc = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(wPt, hPt, 1).create()
                val page = doc.startPage(pageInfo)
                drawToCanvas(page.canvas, wPt.toFloat(), hPt.toFloat(), scene, palette, simulation, includeFootnote, sampleWatermarkText)
                doc.finishPage(page)
                FileOutputStream(outFile).use { doc.writeTo(it) }
                doc.close()
            }
            FigureExportFormat.PNG_300, FigureExportFormat.PNG_600 -> {
                val dpi = if (format == FigureExportFormat.PNG_600) 600 else 300
                // Cap bitmap dimension safely on mobile devices to avoid OOM
                val rawW = ceil(wMm * MM_TO_INCH * dpi).toInt()
                val rawH = ceil(hMm * MM_TO_INCH * dpi).toInt()
                val clampScale = min(1.0, 4800.0 / max(rawW, rawH))
                val wPx = max(300, (rawW * clampScale).toInt())
                val hPx = max(200, (rawH * clampScale).toInt())
                val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawToCanvas(canvas, wPx.toFloat(), hPx.toFloat(), scene, palette, simulation, includeFootnote, sampleWatermarkText)
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                bitmap.recycle()
            }
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, scene.title)
            putExtra(Intent.EXTRA_TEXT, scene.caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, "Ekspor ${format.label}"))
        outFile
    }
}
