/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Ngetes alat-alat dasar mahasiswa dan perilaku cookie/session terisolasi supaya sitasi, statistik cepat, dan sesi HTTP aman terkendali.
 */

import id.ac.unimal.unimalone.network.IsolatedSessionCookieJar
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StudentToolsAndSessionTest {

    @Test
    fun cookieJarMatchesParentDomainCookiesForSubdomains() {
        val jar = IsolatedSessionCookieJar()
        val loginUrl = "https://rama.unimal.ac.id/cgi/users/login".toHttpUrl()
        val docUrl = "https://rama.unimal.ac.id/id/eprint/1234/1/fulltext.pdf".toHttpUrl()
        val cookie = Cookie.Builder()
            .name("eprints_session")
            .value("abc123")
            .domain("unimal.ac.id")
            .path("/")
            .secure()
            .expiresAt(System.currentTimeMillis() + 3_600_000L)
            .build()

        jar.saveFromResponse(loginUrl, listOf(cookie))
        assertTrue(jar.hasCookiesForHost("rama.unimal.ac.id"))
        assertEquals(1, jar.loadForRequest(docUrl).size)

        jar.clearHost("rama.unimal.ac.id")
        assertFalse(jar.hasCookiesForHost("rama.unimal.ac.id"))
    }

    @Test
    fun citationFormatterProducesValidAcademicOutputs() {
        val draft = CitationDraft(
            title = "ANALISIS ALGORITMA PEMBELAJARAN MESIN DI BIDANG PERTANIAN",
            authors = "Budi Santoso; Siti Aminah",
            year = "2024",
            container = "Jurnal Informatika",
            volume = "12",
            issue = "2",
            pages = "45-56",
            doi = "10.1234/ji.2024.12"
        )
        val apa = CitationAndStatsUtils.formatCitation(draft, CitationStyle.APA7)
        val bib = CitationAndStatsUtils.formatCitation(draft, CitationStyle.BIBTEX)
        val ris = CitationAndStatsUtils.formatCitation(draft, CitationStyle.RIS)
        val ieee = CitationAndStatsUtils.formatCitation(draft, CitationStyle.IEEE)
        val vancouver = CitationAndStatsUtils.formatCitation(draft, CitationStyle.VANCOUVER)

        assertTrue(apa.contains("Santoso, B., & Aminah, S. (2024)."))
        assertTrue(apa.contains("Analisis Algoritma Pembelajaran Mesin di Bidang Pertanian"))
        assertTrue(bib.contains("@article{santoso2024,"))
        assertTrue(bib.contains("doi = {10.1234/ji.2024.12}"))
        assertTrue(ris.contains("TY  - JOUR"))
        assertTrue(ris.contains("SP  - 45"))
        assertTrue(ris.contains("EP  - 56"))
        assertTrue(ieee.contains("B. Santoso and S. Aminah"))
        assertTrue(vancouver.contains("Santoso B, Aminah S."))
    }

    @Test
    fun descriptiveStatsComputesAccurateMetrics() {
        val values = CitationAndStatsUtils.parseNumericInput("10, 20; 20\n30 40")
        val stats = CitationAndStatsUtils.computeStats(values)
        assertNotNull(stats)
        stats!!
        assertEquals(5, stats.count)
        assertEquals(120.0, stats.sum, 1e-6)
        assertEquals(24.0, stats.mean, 1e-6)
        assertEquals(20.0, stats.median, 1e-6)
        assertEquals(listOf(20.0), stats.modes)
        assertEquals(10.0, stats.min, 1e-6)
        assertEquals(40.0, stats.max, 1e-6)
        assertEquals(30.0, stats.range, 1e-6)
        assertEquals(130.0, stats.sampleVariance!!, 1e-6)
    }

    @Test
    fun openAlexAndWorldBankAndCrossrefParsersWork() {
        val oaJson = """
            {
              "results": [
                {
                  "id": "https://openalex.org/W1",
                  "title": "Smart Farming Research",
                  "publication_year": 2024,
                  "cited_by_count": 15,
                  "doi": "https://doi.org/10.1000/test",
                  "authorships": [{"author": {"display_name": "Alice Smith"}}],
                  "primary_location": {
                    "landing_page_url": "https://example.org/paper",
                    "source": {"display_name": "AgriTech Journal"}
                  },
                  "open_access": {"oa_url": "https://example.org/paper.pdf"},
                  "abstract_inverted_index": {"Precision": [0], "agriculture": [1], "helps": [2], "farmers.": [3]}
                }
              ]
            }
        """.trimIndent()
        val articles = PublicResearchClient.parseOpenAlexWorksJson(oaJson)
        assertEquals(1, articles.size)
        assertEquals("Smart Farming Research", articles[0].title)
        assertEquals("Precision agriculture helps farmers.", articles[0].abstractText)
        assertEquals("https://example.org/paper.pdf", articles[0].openAccessPdfUrl)

        val wbJson = """
            [{"page":1}, [
              {"indicator":{"value":"GDP growth"},"country":{"value":"Indonesia"},"date":"2023","value":5.05},
              {"indicator":{"value":"GDP growth"},"country":{"value":"Indonesia"},"date":"2022","value":5.31}
            ]]
        """.trimIndent()
        val wb = PublicResearchClient.parseWorldBankSeriesJson(wbJson, "NY.GDP.MKTP.KD.ZG", "IDN")
        assertEquals(2, wb.points.size)
        assertEquals(2023, wb.points[0].year)
        assertEquals(5.05, wb.points[0].value, 1e-6)

        val crJson = """
            {
              "message": {
                "title": ["Deep Learning for Rice"],
                "container-title": ["Nature Food"],
                "volume": "5",
                "issue": "1",
                "page": "10-20",
                "DOI": "10.1038/s43016-024-0001",
                "published-print": {"date-parts": [[2024, 1]]},
                "author": [{"given": "John", "family": "Doe"}]
              }
            }
        """.trimIndent()
        val draft = PublicResearchClient.parseCrossrefWorkJson(crJson, "10.1038/s43016-024-0001")
        assertEquals("Deep Learning for Rice", draft.title)
        assertEquals("John Doe", draft.authors)
        assertEquals("2024", draft.year)
        assertEquals("10-20", draft.pages)
    }

    @Test
    fun worldBankCatalogParserHandlesValidAndBlankEntries() {
        val catalogJson = """
            [
              {"page": 1, "pages": 1},
              [
                {"id": "NY.GDP.MKTP.KD.ZG", "name": "GDP growth (annual %)", "sourceNote": "Annual percentage growth rate of GDP"},
                {"id": "", "name": "Should skip"},
                {"id": "SE.TER.ENRR", "name": "School enrollment, tertiary (% gross)", "sourceNote": ""}
              ]
            ]
        """.trimIndent()
        val parsed = PublicResearchClient.parseWorldBankCatalogJson(catalogJson, "Ekonomi")
        assertEquals(2, parsed.size)
        assertEquals("NY.GDP.MKTP.KD.ZG", parsed[0].code)
        assertEquals("Ekonomi", parsed[0].category)
        assertEquals("SE.TER.ENRR", parsed[1].code)
    }

    @Test
    fun sampleSizeGeneralFormulasMatchStandardTables() {
        val slovin = SampleSizeCalculator.calculateGeneral(
            method = SampleMethod.SLOVIN,
            populationN = 1000.0,
            marginErrorPct = 5.0,
            confidencePct = 95.0,
            proportionP = 0.5,
            dropoutPct = 10.0
        )!!
        assertEquals(286, slovin.primarySampleSize)
        assertEquals(318, slovin.adjustedWithDropout)

        val km = SampleSizeCalculator.calculateGeneral(
            method = SampleMethod.KREJCIE_MORGAN,
            populationN = 1000.0,
            marginErrorPct = 5.0,
            confidencePct = 95.0,
            proportionP = 0.5,
            dropoutPct = 0.0
        )!!
        assertTrue("Krejcie-Morgan for N=1000 should be ~278, got ${km.primarySampleSize}", km.primarySampleSize in 277..279)

        val cochran = SampleSizeCalculator.calculateGeneral(
            method = SampleMethod.COCHRAN,
            populationN = null,
            marginErrorPct = 5.0,
            confidencePct = 95.0,
            proportionP = 0.5,
            dropoutPct = 0.0
        )!!
        assertEquals(385, cochran.primarySampleSize)

        val lemeshow = SampleSizeCalculator.calculateGeneral(
            method = SampleMethod.LEMESHOW,
            populationN = null,
            marginErrorPct = 5.0,
            confidencePct = 95.0,
            proportionP = 0.5,
            dropoutPct = 0.0
        )!!
        assertEquals(385, lemeshow.primarySampleSize)
    }

    @Test
    fun sampleSizeInferentialMatchesGPowerAndPowerCurveIsMonotonic() {
        // Independent t-test: d=0.5, alpha=0.05, power=0.80, two-tailed -> n1=64, N=128
        val indep = SampleSizeCalculator.calculateInferential(
            method = SampleMethod.T_TEST_INDEPENDENT,
            effectSize = 0.5,
            alpha = 0.05,
            targetPower = 0.80,
            twoTailed = true,
            allocationRatio = 1.0,
            dropoutPct = 10.0
        )!!
        assertTrue("Independent t-test total N should be ~128, got ${indep.primarySampleSize}", indep.primarySampleSize in 126..132)
        assertTrue(indep.adjustedWithDropout > indep.primarySampleSize)
        assertTrue(indep.powerCurve.size >= 5)
        for (i in 1 until indep.powerCurve.size) {
            assertTrue(
                "Power curve should be non-decreasing: ${indep.powerCurve[i - 1]} vs ${indep.powerCurve[i]}",
                indep.powerCurve[i].power >= indep.powerCurve[i - 1].power - 0.01
            )
        }

        // Paired t-test: dz=0.5, alpha=0.05, power=0.80, two-tailed -> n~34
        val paired = SampleSizeCalculator.calculateInferential(
            method = SampleMethod.T_TEST_PAIRED,
            effectSize = 0.5,
            alpha = 0.05,
            targetPower = 0.80,
            twoTailed = true
        )!!
        assertTrue("Paired t-test N should be ~34, got ${paired.primarySampleSize}", paired.primarySampleSize in 32..36)

        // Pearson r=0.30, alpha=0.05, power=0.80, two-tailed -> n~84-85
        val corr = SampleSizeCalculator.calculateInferential(
            method = SampleMethod.PEARSON_CORRELATION,
            effectSize = 0.30,
            alpha = 0.05,
            targetPower = 0.80,
            twoTailed = true
        )!!
        assertTrue("Pearson r=0.30 N should be ~84-85, got ${corr.primarySampleSize}", corr.primarySampleSize in 82..88)

        // One-way ANOVA: f=0.25, k=3, alpha=0.05, power=0.80 -> N~159
        val anova = SampleSizeCalculator.calculateInferential(
            method = SampleMethod.ANOVA_ONE_WAY,
            effectSize = 0.25,
            alpha = 0.05,
            targetPower = 0.80,
            twoTailed = true,
            groupCountK = 3
        )!!
        assertTrue("ANOVA N should be ~159, got ${anova.primarySampleSize}", anova.primarySampleSize in 150..170)

        // Multiple regression: f2=0.15, u=3, alpha=0.05, power=0.80 -> N~77
        val reg = SampleSizeCalculator.calculateInferential(
            method = SampleMethod.MULTIPLE_REGRESSION,
            effectSize = 0.15,
            alpha = 0.05,
            targetPower = 0.80,
            twoTailed = true,
            predictorCountU = 3
        )!!
        assertTrue("Regression N should be ~77, got ${reg.primarySampleSize}", reg.primarySampleSize in 72..84)

        // Two proportions: p1=0.5, p2=0.3, alpha=0.05, power=0.80 -> N~186
        val twoProp = SampleSizeCalculator.calculateInferential(
            method = SampleMethod.TWO_PROPORTIONS,
            effectSize = 0.0,
            alpha = 0.05,
            targetPower = 0.80,
            twoTailed = true,
            propP1 = 0.5,
            propP2 = 0.3
        )!!
        assertTrue("Two proportions N should be ~186, got ${twoProp.primarySampleSize}", twoProp.primarySampleSize in 180..198)
    }
}
