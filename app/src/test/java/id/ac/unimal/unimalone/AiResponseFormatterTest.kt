package id.ac.unimal.unimalone.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiResponseFormatterTest {

    @Test
    fun parseBlocks_convertsRawMarkdownSummaryToCleanBlocks() {
        val raw = """
            ### Inti Penelitian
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
}
