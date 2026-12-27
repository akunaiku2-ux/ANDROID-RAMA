package id.ac.unimal.unimalone.tools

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
}
