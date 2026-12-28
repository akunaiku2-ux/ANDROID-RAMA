/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Unit test parsing indeks web RAMA biar perubahan ringan HTML atau encoding judul gak langsung bikin daftar repositori kosong.
 */

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RamaWebIndexClientTest {

    @Test
    fun parseYearLinks_extractsDistinctYearsDescending() {
        val html = """
            <ul>
              <li><a href="2023.html">2023</a> (120)</li>
              <li><a href="/view/year/2026.html">2026</a> (45)</li>
              <li><a href="2025.html">2025</a> (310)</li>
              <li><a href="2025.html">2025</a></li>
              <li><a href="1975.html">1975</a></li>
            </ul>
        """.trimIndent()

        assertEquals(listOf(2026, 2025, 2023), RamaWebIndexClient.parseYearLinks(html))
    }

    @Test
    fun parseYearsFromDivisionHtml_fallsBackToParenthesizedYears() {
        val html = """
            <p>Budi, Santoso (2024) <a href="https://rama.unimal.ac.id/101/">Judul A</a>.</p>
            <p>Siti, Rahma (2021) <a href="https://rama.unimal.ac.id/102/">Judul B</a>.</p>
        """.trimIndent()

        assertEquals(listOf(2024, 2021), RamaWebIndexClient.parseYearsFromDivisionHtml(html))
    }

    @Test
    fun parseDivisionLinks_andFindBestDivision_matchesProdiName() {
        val html = """
            <ul>
              <li><a href="ft_teknik_informatika/">Teknik Informatika</a></li>
              <li><a href="/view/divisions/fe_manajemen/">Manajemen</a></li>
              <li><a href="../index.html">Up</a></li>
            </ul>
        """.trimIndent()

        val divisions = RamaWebIndexClient.parseDivisionLinks(html, "https://rama.unimal.ac.id/view/divisions/")
        assertEquals(2, divisions.size)

        val matched = RamaWebIndexClient.findBestDivision(
            divisions = divisions,
            facultyName = "Fakultas Teknik",
            prodiName = "S1 Teknik Informatika"
        )
        assertNotNull(matched)
        assertEquals("ft_teknik_informatika", matched?.slug)
        assertEquals("https://rama.unimal.ac.id/view/divisions/ft_teknik_informatika/", matched?.url)
    }

    @Test
    fun parseEprintEntries_extractsTitleAuthorAndYear() {
        val html = """
            <p class="ep_view_citation">
              Ahmad, Fauzi (2024) <a href="https://rama.unimal.ac.id/id/eprint/12345">Sistem Deteksi Hama Padi Berbasis Citra</a>. Skripsi, Universitas Malikussaleh.
            </p>
            <p class="ep_view_citation">
              Rina, Sari (2022) <a href="https://rama.unimal.ac.id/9876/">Analisis Kualitas Air Sungai Krueng Pase</a>. Tesis.
            </p>
        """.trimIndent()

        val records = RamaWebIndexClient.parseEprintEntries(html, fallbackProdi = "Teknik Informatika", fallbackYear = 2024)
        assertEquals(2, records.size)
        assertEquals(12345L, records[0].eprintId)
        assertEquals(2024, records[0].publicationYear)
        assertEquals("Teknik Informatika", records[0].prodiName)
        assertTrue(records[0].authors.isNotEmpty())
        assertEquals(9876L, records[1].eprintId)
        assertEquals(2022, records[1].publicationYear)
    }
}
