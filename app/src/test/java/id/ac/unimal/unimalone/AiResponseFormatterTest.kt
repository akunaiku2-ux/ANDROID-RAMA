/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.ai

/**
 * Mastiin formatter jawaban AI gak ambyar pas ketemu kombinasi heading, list, tabel markdown, dan blok kode sekaligus.
 */

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiResponseFormatterTest {

    @Test
    fun parseBlocks_convertsRawMarkdownSummaryToCleanBlocks() {
        val raw = """
            ## Inti Penelitian
            ### Fokus Kajian
            Penelitian ini membahas **efisiensi panel surya** di wilayah *Lhokseumawe*.

            ---

            **Metode Penelitian:**
            - Pengukuran radiasi harian menggunakan `sensor_pyranometer`
            * Analisis regresi linear pada [RAMA Unimal](https://rama.unimal.ac.id)

            1. Pengumpulan data lapangan
            2. Validasi model prediksi
        """.trimIndent()

        val blocks = AiResponseFormatter.parseBlocks(raw)
        assertTrue(blocks.any { it == FormattedAiBlock.Heading("Inti Penelitian") })
        assertTrue(blocks.any { it == FormattedAiBlock.Subheading("Fokus Kajian") })
        assertTrue(blocks.any { it == FormattedAiBlock.Heading("Metode Penelitian") })
        assertTrue(blocks.any { it == FormattedAiBlock.Divider })
        assertEquals(2, blocks.count { it is FormattedAiBlock.Bullet })
        assertEquals(2, blocks.count { it is FormattedAiBlock.Numbered })

        val plain = AiResponseFormatter.toCleanPlainText(raw)
        assertFalse(plain.contains("#"))
        assertFalse(plain.contains("**"))
        assertFalse(plain.contains("`"))
        assertFalse(plain.contains("---"))
        assertFalse(plain.contains("https://rama.unimal.ac.id"))
        assertTrue(plain.contains("Fokus Kajian"))
        assertTrue(plain.contains("sensor_pyranometer"))
        assertTrue(plain.contains("RAMA Unimal"))
        assertTrue(plain.contains("• Pengukuran radiasi harian"))
        assertTrue(plain.contains("1. Pengumpulan data lapangan"))
    }

    @Test
    fun parseBlocks_detectsPlainAcademicSectionHeadings() {
        val raw = """
            Inti Penelitian
            Kajian ini meneliti kualitas air tanah menggunakan pendekatan geolistrik.

            Potensi Pengembangan
            Penelitian lanjutan dapat memetakan variasi musiman antar kecamatan.
        """.trimIndent()

        val blocks = AiResponseFormatter.parseBlocks(raw)
        assertEquals(4, blocks.size)
        assertEquals(FormattedAiBlock.Heading("Inti Penelitian"), blocks[0])
        assertEquals(FormattedAiBlock.Heading("Potensi Pengembangan"), blocks[2])
    }

    @Test
    fun toStyledText_stripsPartialStreamingMarkersAndPreservesSnakeCase() {
        val styled = AiResponseFormatter.toStyledText("Format `uketd_dc` dan **hasil utama dengan snake_case_id")
        val text = styled.text
        assertFalse(text.contains("`"))
        assertFalse(text.contains("**"))
        assertTrue(text.contains("uketd_dc"))
        assertTrue(text.contains("snake_case_id"))
    }

    @Test
    fun parseBlocks_parsesMarkdownTablesAndExportsCleanPlainText() {
        val raw = """
            Perbandingan akurasi kedua model:

            | Model | Akurasi | F1-Score |
            | --- | :---: | ---: |
            | SVM | 91.2% | 0.90 |
            | Random Forest | 94.5% |

            Kesimpulan singkat.
        """.trimIndent()

        val blocks = AiResponseFormatter.parseBlocks(raw)
        val table = blocks.filterIsInstance<FormattedAiBlock.Table>().single()
        assertEquals(listOf("Model", "Akurasi", "F1-Score"), table.headers)
        assertEquals(2, table.rows.size)
        assertEquals(listOf("SVM", "91.2%", "0.90"), table.rows[0])
        assertEquals(listOf("Random Forest", "94.5%", ""), table.rows[1])

        val plain = AiResponseFormatter.toCleanPlainText(raw)
        assertFalse(plain.contains("|"))
        assertTrue(plain.contains("Model\tAkurasi\tF1-Score"))
        assertTrue(plain.contains("Random Forest\t94.5%"))
    }

    @Test
    fun parseBlocks_parsesDisplayMathAndLaTeXEnvironments() {
        val raw = """
            $$ E = mc^2 $$

            \[
            \frac{a + b}{c}
            \]

            \begin{bmatrix}
            1 & 0 \\
            0 & 1
            \end{bmatrix}
        """.trimIndent()

        val blocks = AiResponseFormatter.parseBlocks(raw)
        val mathBlocks = blocks.filterIsInstance<FormattedAiBlock.MathBlock>()
        assertEquals(3, mathBlocks.size)
        assertEquals("E = mc^2", mathBlocks[0].latex)
        assertEquals("\\frac{a + b}{c}", mathBlocks[1].latex)
        assertTrue(mathBlocks[2].latex.startsWith("\\begin{bmatrix}"))

        val plain = AiResponseFormatter.toCleanPlainText(raw)
        assertTrue(plain.contains("E = mc^2"))
        assertTrue(plain.contains("(a + b)/(c)"))
    }

    @Test
    fun parseInlineSegments_handlesInlineMathAndCurrencyGuard() {
        val mathSegments = AiResponseFormatter.parseInlineSegments("Nilai \$\\alpha + \\beta\$ dan \\(x^2\\) valid.")
        assertTrue(mathSegments.any { it == InlineSegment.Math("\\alpha + \\beta") })
        assertTrue(mathSegments.any { it == InlineSegment.Math("x^2") })

        val currencySegments = AiResponseFormatter.parseInlineSegments("Biaya penelitian sekitar \$10 sampai \$20 per sampel.")
        assertTrue(currencySegments.none { it is InlineSegment.Math })
    }

    @Test
    fun mathLatexParser_toUnicodeFallback_formatsFractionsRootsGreekAndScripts() {
        assertEquals("(a)/(b)", MathLatexParser.toUnicodeFallback("\\frac{a}{b}"))
        assertEquals("√(x)", MathLatexParser.toUnicodeFallback("\\sqrt{x}"))
        assertEquals("α + β", MathLatexParser.toUnicodeFallback("\\alpha + \\beta"))
        assertEquals("x_i^2", MathLatexParser.toUnicodeFallback("x_i^2"))
    }

    @Test
    fun parseBlocks_handlesEscapedPipesAndBrInTables() {
        val raw = """
            | Ekspresi | Catatan |
            | --- | --- |
            | \|x\| >= 0 | Baris 1<br>Baris 2 |
        """.trimIndent()

        val table = AiResponseFormatter.parseBlocks(raw).filterIsInstance<FormattedAiBlock.Table>().single()
        assertEquals(listOf("|x| >= 0", "Baris 1\nBaris 2"), table.rows[0])
    }
}
