/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Pengolah matriks framework, tabel triangulasi sumber, dan matriks keselarasan instrumen buat analisis kualitatif & mixed methods yang lebih dalem.
 */

import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

// --- L5: Ritchie & Spencer Framework Matrix ---
data class FrameworkMatrixRow(
    val participantId: String,
    val summariesByTheme: Map<String, String>
)

data class FrameworkMatrixData(
    val themes: List<String>,
    val rows: List<FrameworkMatrixRow>
)

// --- L6: Triangulation Matrix ---
data class TriangulationRow(
    val construct: String,
    val interviewEvidence: String,
    val observationEvidence: String,
    val documentEvidence: String,
    val convergenceStatus: String // Konvergen | Komplementer | Divergen
)

// --- M6: Instrument ↔ Interview Alignment Matrix (Kisi-Kisi) ---
data class AlignmentMatrixRow(
    val researchQuestion: String,
    val construct: String,
    val quantItem: String,
    val interviewPrompt: String
)

/**
 * Extended Qualitative (L5–L7, ordinal Krippendorff's α, Document Portrait, Code Co-occurrence)
 * & Mixed Methods (M2 exporters, M3 Qualitizing, M5 Traffic-Light SVG, M6 Alignment, M7 Narrative) engines.
 */
object QualMixedExtensions {

    // ---- L5: Framework Matrix (Ritchie & Spencer) ----
    fun buildFrameworkMatrix(docs: List<CodedDocument>): FrameworkMatrixData {
        if (docs.isEmpty()) return FrameworkMatrixData(emptyList(), emptyList())
        val themes = docs.flatMap { d -> d.spans.map { it.codeLabel.trim() } }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
        val rows = docs.map { doc ->
            val byTheme = themes.associateWith { theme ->
                doc.spans.filter { it.codeLabel.trim().equals(theme, ignoreCase = true) }
                    .joinToString(" | ") { it.excerpt.trim().take(140) }
            }
            FrameworkMatrixRow(doc.informantId, byTheme)
        }
        return FrameworkMatrixData(themes, rows)
    }

    fun renderFrameworkMatrixCsv(data: FrameworkMatrixData): String = buildString {
        append("Informan")
        data.themes.forEach { append(",").append(csvEsc(it)) }
        appendLine()
        data.rows.forEach { r ->
            append(csvEsc(r.participantId))
            data.themes.forEach { t -> append(",").append(csvEsc(r.summariesByTheme[t].orEmpty())) }
            appendLine()
        }
    }

    // ---- L6: Triangulation Matrix Summary ----
    fun summarizeTriangulation(rows: List<TriangulationRow>): String {
        if (rows.isEmpty()) return "Belum ada baris triangulasi."
        val conv = rows.count { it.convergenceStatus.equals("Konvergen", true) }
        val comp = rows.count { it.convergenceStatus.equals("Komplementer", true) }
        val div = rows.count { it.convergenceStatus.equals("Divergen", true) }
        val complete = rows.count {
            it.interviewEvidence.isNotBlank() && it.observationEvidence.isNotBlank() && it.documentEvidence.isNotBlank()
        }
        return "Konstruk: ${rows.size} · Lengkap 3 sumber: $complete · Konvergen: $conv · Komplementer: $comp · Divergen: $div"
    }

    // ---- L7: Anonymized Participant Table Helpers ----
    fun nextParticipantAlias(existingAliases: List<String>): String {
        val maxNum = existingAliases.mapNotNull { alias ->
            Regex("^P(\\d+)$", RegexOption.IGNORE_CASE).find(alias.trim())?.groupValues?.get(1)?.toIntOrNull()
        }.maxOrNull() ?: 0
        return "P" + (maxNum + 1).toString().padStart(2, '0')
    }

    fun anonymizeTranscript(text: String, realNameToAlias: Map<String, String>): String {
        var out = text
        realNameToAlias.entries
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .sortedByDescending { it.key.length }
            .forEach { (real, alias) ->
                out = out.replace(Regex(Regex.escape(real.trim()), RegexOption.IGNORE_CASE), alias.trim())
            }
        return out
    }

    // ---- Ordinal Krippendorff's Alpha (exact cumulative-frequency squared difference) ----
    fun computeOrdinalKrippendorffAlpha(ratings: List<List<Double?>>): Double? {
        val validRows = ratings.map { r -> r.filterNotNull().filter { it.isFinite() } }.filter { it.size >= 2 }
        if (validRows.isEmpty()) return null
        val allValues = validRows.flatten().sorted()
        val levels = allValues.distinct()
        if (levels.size < 2) return null

        val freq = levels.associateWith { lv -> allValues.count { it == lv }.toDouble() }
        val totalN = allValues.size.toDouble()
        if (totalN <= 1.0) return null

        val idxMap = levels.withIndex().associate { (i, v) -> v to i }
        fun ordinalDeltaSq(c: Double, k: Double): Double {
            if (c == k) return 0.0
            val i = idxMap[c] ?: return 0.0
            val j = idxMap[k] ?: return 0.0
            val lo = min(i, j)
            val hi = max(i, j)
            var sumMid = 0.0
            for (g in lo..hi) sumMid += freq[levels[g]] ?: 0.0
            val nc = freq[c] ?: 0.0
            val nk = freq[k] ?: 0.0
            val diff = sumMid - (nc + nk) / 2.0
            return diff * diff
        }

        var dObsNum = 0.0
        validRows.forEach { row ->
            val m = row.size.toDouble()
            var rowSum = 0.0
            for (a in row.indices) {
                for (b in row.indices) {
                    if (a != b) rowSum += ordinalDeltaSq(row[a], row[b])
                }
            }
            dObsNum += rowSum / (m - 1.0)
        }
        val dObs = dObsNum / totalN

        var dExpNum = 0.0
        for (i in levels.indices) {
            for (j in levels.indices) {
                if (i != j) {
                    dExpNum += (freq[levels[i]] ?: 0.0) * (freq[levels[j]] ?: 0.0) * ordinalDeltaSq(levels[i], levels[j])
                }
            }
        }
        val dExp = dExpNum / (totalN * (totalN - 1.0))
        if (dExp <= 1e-12) return 1.0
        return (1.0 - dObs / dExp).coerceIn(-1.0, 1.0)
    }

    // ---- Document Portrait Strip SVG ----
    fun buildDocumentPortraitScene(title: String, segmentCodes: List<String>): ExportFigureScene {
        val w = 400.0; val h = 150.0
        val padL = 16.0; val padR = 16.0; val stripY = 48.0; val stripH = 42.0
        val pw = w - padL - padR
        val clean = segmentCodes.map { it.trim() }.filter { it.isNotEmpty() }
        val unique = clean.distinct()
        val colorIdxMap = unique.withIndex().associate { (i, c) -> c to i }
        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(padL, 22.0, title, fontSizePt = 10.0, bold = true))
        prims.add(ExportFigurePrimitive.Label(padL, 34.0, "${clean.size} segmen · ${unique.size} kode unik", fontSizePt = 7.0, isMuted = true))

        if (clean.isNotEmpty()) {
            val segW = pw / clean.size
            clean.forEachIndexed { i, code ->
                prims.add(
                    ExportFigurePrimitive.Rect(
                        x = padL + i * segW,
                        y = stripY,
                        w = max(1.0, segW - 0.5),
                        h = stripH,
                        fillIndex = colorIdxMap[code] ?: 0
                    )
                )
            }
        }
        // Compact legend
        var lx = padL
        unique.take(6).forEachIndexed { i, code ->
            prims.add(ExportFigurePrimitive.Rect(lx, 108.0, 9.0, 9.0, fillIndex = i))
            prims.add(ExportFigurePrimitive.Label(lx + 12.0, 115.5, code.take(10), fontSizePt = 6.5))
            lx += 62.0
        }
        return ExportFigureScene(
            title = title,
            subtitle = "Document Portrait Strip",
            caption = "Urutan visual kemunculan kode di sepanjang transkrip (${clean.size} segmen).",
            sourceFootnote = "Pola strip terinspirasi analisis potret dokumen kualitatif.",
            designWidthPt = w, designHeightPt = h, primitives = prims
        )
    }

    // ---- Code Co-occurrence Mini-Map SVG ----
    fun buildCodeCooccurrenceScene(docs: List<CodedDocument>, title: String = "Peta Ko-okurensi Kode"): ExportFigureScene {
        val codes = docs.flatMap { d -> d.spans.map { it.codeLabel.trim() } }.filter { it.isNotEmpty() }.distinct().take(6)
        val k = codes.size
        val w = 380.0; val h = 250.0
        val padL = 78.0; val padT = 44.0; val padR = 20.0; val padB = 34.0
        val pw = w - padL - padR; val ph = h - padT - padB
        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(16.0, 20.0, title, fontSizePt = 10.0, bold = true))
        prims.add(ExportFigurePrimitive.Label(16.0, 32.0, "Frekuensi muncul bersama per informan (${docs.size} dokumen)", fontSizePt = 7.0, isMuted = true))

        if (k > 0) {
            val coMat = Array(k) { IntArray(k) }
            var maxVal = 1
            docs.forEach { doc ->
                val present = doc.spans.map { it.codeLabel.trim() }.toSet()
                for (i in 0 until k) {
                    if (codes[i] !in present) continue
                    for (j in 0 until k) {
                        if (codes[j] in present) {
                            coMat[i][j]++
                            if (coMat[i][j] > maxVal) maxVal = coMat[i][j]
                        }
                    }
                }
            }
            val cw = pw / k; val ch = ph / k
            for (r in 0 until k) {
                for (c in 0 until k) {
                    val v = coMat[r][c]
                    val t = v.toDouble() / maxVal.toDouble()
                    val tint = blendArgb(0xFFF3F6FA.toInt(), 0xFF0072B2.toInt(), t)
                    prims.add(ExportFigurePrimitive.Rect(padL + c * cw, padT + r * ch, cw, ch, customFillArgb = tint, strokeArgb = 0xFFFFFFFF.toInt(), strokeWidthPt = 1.0))
                    prims.add(
                        ExportFigurePrimitive.Label(
                            padL + c * cw + cw / 2.0,
                            padT + r * ch + ch / 2.0 + 2.5,
                            "$v",
                            fontSizePt = 7.0,
                            anchor = "middle",
                            customArgb = if (t > 0.55) 0xFFFFFFFF.toInt() else 0xFF1A1C1E.toInt()
                        )
                    )
                }
                prims.add(ExportFigurePrimitive.Label(padL - 5.0, padT + r * ch + ch / 2.0 + 2.5, codes[r].take(11), fontSizePt = 6.5, anchor = "end"))
                prims.add(ExportFigurePrimitive.Label(padL + r * cw + cw / 2.0, padT + ph + 12.0, codes[r].take(8), fontSizePt = 6.2, anchor = "middle"))
            }
        }
        return ExportFigureScene(
            title = title,
            subtitle = "Co-occurrence Matrix",
            caption = "Matriks ko-okurensi ${k} kode utama lintas ${docs.size} dokumen informan.",
            sourceFootnote = "Dihitung secara lokal dari segmen terkode pengguna.",
            designWidthPt = w, designHeightPt = h, primitives = prims
        )
    }

    // ---- M3: Qualitizing (numeric scores → qualitative typologies) ----
    fun qualitizeNumericScores(
        labels: List<String>,
        values: List<Double>,
        lowCut: Double = 2.5,
        highCut: Double = 3.5
    ): Map<String, List<String>> {
        val buckets = linkedMapOf(
            "Rendah (< $lowCut)" to mutableListOf<String>(),
            "Sedang ($lowCut–$highCut)" to mutableListOf<String>(),
            "Tinggi (> $highCut)" to mutableListOf<String>()
        )
        values.forEachIndexed { i, v ->
            val name = labels.getOrElse(i) { "P${(i + 1).toString().padStart(2, '0')}" }
            val key = when {
                v < lowCut -> "Rendah (< $lowCut)"
                v > highCut -> "Tinggi (> $highCut)"
                else -> "Sedang ($lowCut–$highCut)"
            }
            buckets[key]?.add("$name (${String.format(Locale.US, "%.2f", v)})")
        }
        return buckets
    }

    // ---- M7: Integration Narrative / Divergence Logger ----
    fun generateIntegrationNarrative(rows: List<JointDisplayRow>, design: MixedMethodsDesign): String {
        if (rows.isEmpty()) return "Tambahkan minimal satu baris Joint Display untuk membentuk narasi integrasi."
        val conv = rows.filter { it.status.equals("Konvergen", true) }
        val exp = rows.filter { it.status.equals("Ekspansi", true) }
        val div = rows.filter { it.status.equals("Divergen", true) }
        return buildString {
            append("Integrasi ${design.label} (${design.notation}) mencakup ${rows.size} konstruk: ")
            append("${conv.size} konvergen, ${exp.size} ekspansi, dan ${div.size} divergen.\n")
            if (conv.isNotEmpty()) append("• Konvergen: ${conv.joinToString("; ") { it.construct }}.\n")
            if (exp.isNotEmpty()) append("• Ekspansi: ${exp.joinToString("; ") { it.construct }} memperkaya penjelasan kuantitatif.\n")
            if (div.isNotEmpty()) {
                append("• Divergensi (perlu tindak lanjut/rekonsiliasi): ")
                append(div.joinToString("; ") { "${it.construct} (${it.metaInference.take(80)})" })
                append(".")
            }
        }
    }

    // ---- M2: Joint Display Exporters (HTML, SVG Scene, XLSX) ----
    fun exportJointDisplayHtml(rows: List<JointDisplayRow>, title: String = "Joint Display Matrix"): String = buildString {
        appendLine("<!DOCTYPE html><html lang=\"id\"><head><meta charset=\"UTF-8\">")
        appendLine("<title>${xmlEsc(title)}</title>")
        appendLine("<style>body{font-family:Inter,Arial,sans-serif;margin:24px;color:#1a1c1e;}table{border-collapse:collapse;width:100%;}th,td{border:1px solid #cbd5e1;padding:8px;text-align:left;vertical-align:top;font-size:13px;}th{background:#f1f5f9;}</style>")
        appendLine("</head><body><h2>${xmlEsc(title)}</h2><table><thead><tr><th>Konstruk</th><th>QUAN</th><th>QUAL</th><th>Meta-Inference</th><th>Status</th></tr></thead><tbody>")
        rows.forEach { r ->
            appendLine("<tr><td>${xmlEsc(r.construct)}</td><td>${xmlEsc(r.quantFinding)}</td><td>${xmlEsc(r.qualQuote)}</td><td>${xmlEsc(r.metaInference)}</td><td><b>${xmlEsc(r.status)}</b></td></tr>")
        }
        appendLine("</tbody></table></body></html>")
    }

    fun buildJointDisplayScene(rows: List<JointDisplayRow>, title: String = "Joint Display Matrix"): ExportFigureScene {
        val w = 440.0
        val rowH = 34.0
        val hdrY = 42.0
        val h = max(140.0, hdrY + 26.0 + rows.size * rowH + 16.0)
        val colXs = listOf(12.0, 92.0, 192.0, 294.0, 384.0)
        val colWs = listOf(80.0, 100.0, 102.0, 90.0, 44.0)
        val headers = listOf("Konstruk", "QUAN", "QUAL", "Meta-Inf", "Status")
        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(12.0, 22.0, title, fontSizePt = 10.5, bold = true))
        prims.add(ExportFigurePrimitive.Label(12.0, 33.0, "${rows.size} konstruk terintegrasi (M2)", fontSizePt = 7.0, isMuted = true))

        headers.forEachIndexed { i, hTxt ->
            prims.add(ExportFigurePrimitive.Rect(colXs[i], hdrY, colWs[i], 20.0, customFillArgb = 0xFF1D4E89.toInt(), strokeArgb = 0xFFFFFFFF.toInt(), strokeWidthPt = 0.6))
            prims.add(ExportFigurePrimitive.Label(colXs[i] + 4.0, hdrY + 13.0, hTxt, fontSizePt = 6.5, bold = true, customArgb = 0xFFFFFFFF.toInt()))
        }
        rows.forEachIndexed { rIdx, r ->
            val y = hdrY + 20.0 + rIdx * rowH
            val bg = if (rIdx % 2 == 0) 0xFFFFFFFF.toInt() else 0xFFF4F6F9.toInt()
            val vals = listOf(r.construct, r.quantFinding, r.qualQuote, r.metaInference, r.status)
            vals.forEachIndexed { cIdx, txt ->
                val fill = if (cIdx == 4) statusColor(r.status) else bg
                val txtCol = if (cIdx == 4) 0xFFFFFFFF.toInt() else 0xFF1A1C1E.toInt()
                prims.add(ExportFigurePrimitive.Rect(colXs[cIdx], y, colWs[cIdx], rowH, customFillArgb = fill, strokeArgb = 0xFFD0D7DE.toInt(), strokeWidthPt = 0.5))
                prims.add(ExportFigurePrimitive.Label(colXs[cIdx] + 3.0, y + 13.0, txt.take(22), fontSizePt = 5.6, customArgb = txtCol))
                if (txt.length > 22) {
                    prims.add(ExportFigurePrimitive.Label(colXs[cIdx] + 3.0, y + 23.0, txt.drop(22).take(22), fontSizePt = 5.4, customArgb = txtCol))
                }
            }
        }
        return ExportFigureScene(
            title = title,
            subtitle = "Mixed Methods Joint Display",
            caption = "Joint Display Matrix (${rows.size} baris integrasi QUAN + QUAL).",
            sourceFootnote = "Diekspor dari Unimal One Mixed Methods Suite.",
            designWidthPt = w, designHeightPt = h, primitives = prims
        )
    }

    /**
     * Minimal dependency-free OpenXML .xlsx exporter using ZipOutputStream.
     */
    fun exportJointDisplayXlsx(rows: List<JointDisplayRow>, out: OutputStream) {
        val allRows = buildList {
            add(listOf("Konstruk", "Temuan Kuantitatif (QUAN)", "Kutipan Kualitatif (QUAL)", "Meta-Inference", "Status"))
            rows.forEach { add(listOf(it.construct, it.quantFinding, it.qualQuote, it.metaInference, it.status)) }
        }
        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            allRows.forEachIndexed { rIdx, cols ->
                val rNum = rIdx + 1
                append("""<row r="$rNum">""")
                cols.forEachIndexed { cIdx, cellVal ->
                    val ref = "${('A'.code + cIdx).toChar()}$rNum"
                    append("""<c r="$ref" t="inlineStr"><is><t>${xmlEsc(cellVal)}</t></is></c>""")
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
        val wbRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""
        val workbook = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="JointDisplay" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""

        ZipOutputStream(out).use { zos ->
            fun put(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            put("[Content_Types].xml", contentTypes)
            put("_rels/.rels", rels)
            put("xl/_rels/workbook.xml.rels", wbRels)
            put("xl/workbook.xml", workbook)
            put("xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    // ---- M5: MMAT 2018 Traffic-Light SVG ----
    fun buildMmatTrafficLightScene(checks: Map<String, Boolean>, judgments: Map<String, String> = emptyMap()): ExportFigureScene {
        val criteria = QualMixedMethodsEngine.mmatMixedCriteria
        val w = 400.0
        val rowH = 26.0
        val h = 76.0 + criteria.size * rowH
        val prims = mutableListOf<ExportFigurePrimitive>()
        val yesCount = criteria.count { checks[it.id] == true || judgments[it.id] == "YA" }
        prims.add(ExportFigurePrimitive.Label(16.0, 22.0, "Penilaian MMAT 2018 (Mixed Methods)", fontSizePt = 10.5, bold = true))
        prims.add(ExportFigurePrimitive.Label(16.0, 34.0, "Terpenuhi: $yesCount / ${criteria.size} kriteria", fontSizePt = 7.2, isMuted = true))

        criteria.forEachIndexed { idx, crit ->
            val y = 46.0 + idx * rowH
            val state = judgments[crit.id] ?: if (checks[crit.id] == true) "YA" else "TIDAK"
            val color = when (state) {
                "YA" -> 0xFF1B9E77.toInt()
                "RAGU" -> 0xFFE69F00.toInt()
                else -> 0xFFD55E00.toInt()
            }
            prims.add(ExportFigurePrimitive.Rect(16.0, y, 368.0, rowH - 4.0, customFillArgb = 0xFFF4F6F9.toInt(), rx = 4.0))
            prims.add(ExportFigurePrimitive.Circle(30.0, y + (rowH - 4.0) / 2.0, 6.0, customFillArgb = color))
            prims.add(ExportFigurePrimitive.Label(44.0, y + 14.0, "${crit.id} · ${crit.label.take(48)}", fontSizePt = 6.8))
            prims.add(ExportFigurePrimitive.Label(374.0, y + 14.0, state, fontSizePt = 6.5, bold = true, anchor = "end", customArgb = color))
        }
        return ExportFigureScene(
            title = "MMAT 2018 Traffic-Light",
            subtitle = "Mixed Methods Appraisal Tool",
            caption = "Ringkasan kualitas metodologi MMAT 2018 ($yesCount/${criteria.size} terpenuhi).",
            sourceFootnote = "Adaptasi Hong et al. (2018) MMAT v2018.",
            designWidthPt = w, designHeightPt = h, primitives = prims
        )
    }

    private fun statusColor(status: String): Int = when {
        status.equals("Konvergen", true) -> 0xFF1B9E77.toInt()
        status.equals("Ekspansi", true) -> 0xFF0072B2.toInt()
        else -> 0xFFD55E00.toInt()
    }

    private fun blendArgb(from: Int, to: Int, t: Double): Int {
        val f = t.coerceIn(0.0, 1.0)
        val r = (((from ushr 16) and 0xFF) * (1 - f) + ((to ushr 16) and 0xFF) * f).toInt()
        val g = (((from ushr 8) and 0xFF) * (1 - f) + ((to ushr 8) and 0xFF) * f).toInt()
        val b = ((from and 0xFF) * (1 - f) + (to and 0xFF) * f).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun csvEsc(s: String): String {
        // A-08: spreadsheet formula-injection guard (leading formula chars after whitespace).
        val firstMeaningful = s.firstOrNull { it != ' ' && it != '\t' && it != '\r' && it != '\n' }
        val guarded = if (firstMeaningful != null && firstMeaningful in "=+-@|%") "'$s" else s
        return "\"" + guarded.replace("\"", "\"\"") + "\""
    }

    private fun xmlEsc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
