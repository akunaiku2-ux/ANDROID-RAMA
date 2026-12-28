/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Jaring uji buat mesin ekspansi alat riset (Boolean translator, Data Doctor, bibliometrik, KWIC) biar tiap engine siap dipakai di produksi.
 */

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ToolsExpansionEnginesTest {

    // --- Tahap 1: Publication Graphics Engine & Colorblind Simulator ---
    @Test
    fun colorblindSimulator_grayscaleAndProtanopia_produceValidOpaqueColors() {
        val pureRed = 0xFFFF0000.toInt()
        val gray = ColorblindSimulator.simulate(pureRed, ColorblindSimulation.GRAYSCALE)
        val r = (gray ushr 16) and 0xFF
        val g = (gray ushr 8) and 0xFF
        val b = gray and 0xFF
        assertEquals(r, g)
        assertEquals(g, b)
        assertTrue("Linear-RGB luminance of pure red (0.2126) converts to sRGB ~127, got $r", r in 120..135)

        val protan = ColorblindSimulator.simulate(pureRed, ColorblindSimulation.PROTANOPIA)
        val pg = (protan ushr 8) and 0xFF
        assertTrue("Protanopia shifts red luminance into green channel", pg > 0)
    }

    @Test
    fun publicationExport_svgAndPreflight_containLayersAndDetectSmallFont() {
        val scene = ExportFigureScene(
            title = "Uji Grafik",
            subtitle = "Subjudul",
            caption = "Gambar 1. Uji.",
            sourceFootnote = "Sumber: BPS 2025.",
            designWidthPt = 420.0,
            designHeightPt = 280.0,
            primitives = listOf(
                ExportFigurePrimitive.Label(20.0, 20.0, "Tiny", fontSizePt = 5.0),
                ExportFigurePrimitive.Rect(20.0, 40.0, 100.0, 30.0, fillIndex = 0)
            )
        )
        val svg = PublicationExportEngine.renderSvg(scene, FigureColumnPreset.SINGLE_84MM, ScientificPalette.OKABE_ITO, ColorblindSimulation.NORMAL, true)
        assertTrue(svg.contains("<svg"))
        assertTrue(svg.contains("id=\"layer-labels\""))
        assertTrue(svg.contains("id=\"layer-data\""))
        assertTrue(svg.contains("Sumber: BPS 2025."))

        val preflight = PublicationExportEngine.runPreflight(scene, FigureColumnPreset.SINGLE_84MM, 300)
        assertTrue("Scaled 5pt font on 84mm column should trigger <6pt warning", preflight.effectiveMinFontPt < 6.0)
        assertTrue(preflight.warnings.isNotEmpty())
    }

    // --- Tahap 2: Boolean Translator, Multi-Source Parsers, Citations, Writing ---
    @Test
    fun booleanTranslator_convertsNotAndFieldTagsAcrossDatabases() {
        val raw = "(\"machine learning\" OR rice*) NOT medical"
        val outputs = BooleanSearchTranslator.translateAll(raw).associateBy { it.db }
        assertTrue(outputs[SearchTargetDb.SCOPUS]!!.query.contains("AND NOT"))
        assertTrue(outputs[SearchTargetDb.SCOPUS]!!.query.contains("TITLE-ABS-KEY"))
        assertTrue(outputs[SearchTargetDb.ARXIV]!!.query.contains("ANDNOT"))
        assertTrue(outputs[SearchTargetDb.PUBMED]!!.query.contains("[Title/Abstract]"))
        assertTrue(outputs[SearchTargetDb.OPENALEX_OQL]!!.query.contains("NOT"))
    }

    @Test
    fun multiSourceParsers_crossrefDoajArxivAndDedup_workOnRealSchemas() {
        val crossrefJson = """{"message":{"items":[{"DOI":"10.1000/xyz","title":["Sample Paper"],"author":[{"given":"A.","family":"Budi"}],"issued":{"date-parts":[[2024]]},"container-title":["Jurnal Uji"],"is-referenced-by-count":12}]}}"""
        val cr = MultiSourceJournalClient.parseCrossrefWorksList(crossrefJson)
        assertEquals(1, cr.size)
        assertEquals("10.1000/xyz", cr[0].doi)
        assertEquals(2024, cr[0].year)

        val doajJson = """{"results":[{"id":"d1","bibjson":{"title":"Open Rice Study","year":"2023","author":[{"name":"Siti Aminah"}],"journal":{"title":"Aceh Sci"},"identifier":[{"type":"doi","id":"10.2000/doaj1"}],"link":[{"type":"fulltext","url":"https://example.org/p.pdf"}]}}]}"""
        val dj = MultiSourceJournalClient.parseDoajV4Json(doajJson)
        assertEquals(1, dj.size)
        assertEquals("10.2000/doaj1", dj[0].doi)

        val arxivXml = """<feed xmlns="http://www.w3.org/2005/Atom"><entry><id>http://arxiv.org/abs/2401.00001v1</id><title>Neural Crop</title><summary>Abstract text here.</summary><published>2024-01-05T00:00:00Z</published><author><name>Raka Pratama</name></author></entry></feed>"""
        val ax = MultiSourceJournalClient.parseArxivAtomXml(arxivXml)
        assertEquals(1, ax.size)
        assertEquals("Neural Crop", ax[0].title)
    }

    @Test
    fun citationFormatter_supportsChicagoHarvardMla9AndCorporateAuthor() {
        val draft = CitationDraft(
            title = "Statistik Indonesia 2024",
            authors = "Badan Pusat Statistik",
            year = "",
            container = "BPS",
            doi = "10.1234/bps2024"
        )
        val apa = CitationAndStatsUtils.formatCitation(draft, CitationStyle.APA7)
        assertTrue(apa.contains("Badan Pusat Statistik"))
        assertTrue("Missing year must use t.t./n.d.", apa.contains("t.t.") || apa.contains("n.d."))

        val chicago = CitationAndStatsUtils.formatCitation(draft, CitationStyle.CHICAGO)
        val harvard = CitationAndStatsUtils.formatCitation(draft, CitationStyle.HARVARD)
        val mla = CitationAndStatsUtils.formatCitation(draft, CitationStyle.MLA9)
        assertTrue(chicago.isNotBlank() && harvard.isNotBlank() && mla.isNotBlank())
    }

    @Test
    fun academicWriting_kwicAndAutoCaption_areDeterministic() {
        val kwic = AcademicWritingUtils.buildKwic("Penelitian ini menguji dampak inflasi terhadap konsumsi rumah tangga.", "inflasi", windowSize = 2)
        assertEquals(1, kwic.size)
        assertEquals("inflasi", kwic[0].keyword)
        val (cap, _, _) = AcademicWritingUtils.generateAutoCaption("2", "Inflasi Tahunan", "BPS", "Time Series", "n = 5", "", false)
        assertTrue(cap.contains("Gambar 2"))
        assertTrue(cap.contains("BPS"))
    }

    // --- Tahap 3: Sampling Extras, PRISMA, Cohen's Kappa, Qualitative Matrix ---
    @Test
    fun samplingExtras_yamaneAndStratifiedAndDeterministicSeed() {
        // Yamane: N = 1000, e = 0.05 -> 1000 / (1 + 1000*0.0025) = 285.71 -> ceil = 286
        val y = SamplingExtrasEngine.computeExtended(ExtendedSampleFormula.YAMANE, 1000.0, 5.0, 95.0, 0.5, 1.0, 3)
        assertEquals(286, y.roundedSample)

        // Rule of thumb Green: 50 + 8*4 = 82
        val rot = SamplingExtrasEngine.computeExtended(ExtendedSampleFormula.RULE_OF_THUMB_REG, 1000.0, 5.0, 95.0, 0.5, 1.0, 4)
        assertEquals(82, rot.roundedSample)

        // Stratified proportional allocation sums cleanly to total sample (100)
        val strata = SamplingExtrasEngine.computeStratifiedAllocation(listOf("A" to 300, "B" to 500, "C" to 200), 100)
        assertEquals(100, strata.sumOf { it.proportionalSample })

        // Deterministic seed yields identical draw
        val s1 = SamplingExtrasEngine.generateRandomSampleIds(500, 10, seed = 42L, systematic = false)
        val s2 = SamplingExtrasEngine.generateRandomSampleIds(500, 10, seed = 42L, systematic = false)
        assertEquals(s1, s2)
    }

    @Test
    fun slr_prismaValidationAndCohensKappa_matchKnownValues() {
        val balanced = PrismaCounts(100, 20, 30, 90, 50, 40, 5, 35, 15, 20)
        assertTrue(SlrAndQualitativeEngine.validatePrisma(balanced).isBalanced)

        val unbalanced = PrismaCounts(100, 20, 30, 80, 50, 40, 5, 35, 15, 20)
        assertFalse(SlrAndQualitativeEngine.validatePrisma(unbalanced).isBalanced)

        // Known 2x2 table: a=20, b=5, c=10, d=15 -> n=50, Po=0.70, Pe=((25*30)+(25*20))/2500=0.50 -> kappa = 0.40
        val k = SlrAndQualitativeEngine.computeCohensKappa(20, 5, 10, 15)!!
        assertEquals(0.70, k.observedAgreement, 1e-6)
        assertEquals(0.50, k.expectedAgreement, 1e-6)
        assertEquals(0.40, k.kappa, 1e-6)
    }

    // --- Tahap 4: BPS JSON & RSS/Atom XML ---
    @Test
    fun openDataAndRssParsers_extractRealFields() {
        val bps = """{"data":[{},[{"brs_id":"1","title":"Inflasi Aceh","rl_date":"2025-01-02","pdf":"https://bps.go.id/a.pdf"}]]}"""
        val bpsItems = OpenDataExtendedClient.parseBpsListJson(bps, "https://bps.go.id")
        assertEquals(1, bpsItems.size)
        assertEquals("Inflasi Aceh", bpsItems[0].title)

        val rss = """<rss version="2.0"><channel><item><title>Riset Unimal</title><link>https://news.unimal.ac.id/1</link><pubDate>Mon, 01 Jan 2025</pubDate><description>Ringkasan.</description></item></channel></rss>"""
        val items = RssFeedClient.parseFeedXml(rss, "Unimal News")
        assertEquals(1, items.size)
        assertEquals("Riset Unimal", items[0].title)
    }

    // --- Tahap 5: Statistics Studio Engine ---
    @Test
    fun statisticsStudio_pearsonSpearmanTtestAnovaChiSqOlsAlpha_matchReference() {
        // Pearson perfect positive r = 1.0
        val x = listOf(1.0, 2.0, 3.0, 4.0, 5.0)
        val y = listOf(2.0, 4.0, 6.0, 8.0, 10.0)
        assertEquals(1.0, StatisticsStudioEngine.pearsonCorrelation(x, y)!!.primaryStatValue, 1e-6)
        assertEquals(1.0, StatisticsStudioEngine.spearmanRho(x, y)!!.primaryStatValue, 1e-6)

        // Independent Welch t-test on clearly separated groups
        val g1 = listOf(10.0, 11.0, 12.0, 11.0, 10.5)
        val g2 = listOf(20.0, 21.0, 22.0, 21.0, 20.5)
        val tRes = StatisticsStudioEngine.independentTTest(g1, g2)!!
        assertTrue(abs(tRes.primaryStatValue) > 10.0)
        assertTrue(tRes.pValue!! < 0.001)

        // Paired t-test (with non-zero pair difference variance)
        val g2Paired = listOf(20.2, 20.8, 22.4, 21.1, 20.3)
        val paired = StatisticsStudioEngine.pairedTTest(g1, g2Paired)!!
        assertTrue(paired.pValue!! < 0.001)

        // Mann-Whitney U
        val mwu = StatisticsStudioEngine.mannWhitneyU(g1, g2)!!
        assertEquals(0.0, mwu.primaryStatValue, 1e-6)

        // One-way ANOVA & Kruskal-Wallis on 3 distinct groups
        val g3 = listOf(30.0, 31.0, 32.0, 31.0, 30.5)
        val anova = StatisticsStudioEngine.oneWayAnova(listOf(g1, g2, g3))!!
        assertTrue(anova.pValue!! < 0.001)
        val kw = StatisticsStudioEngine.kruskalWallis(listOf(g1, g2, g3))!!
        assertTrue(kw.pValue!! < 0.01)

        // Chi-square independence: [[30,10],[10,30]] -> chi2 = 20.0
        val chi = StatisticsStudioEngine.chiSquareIndependence(listOf(listOf(30, 10), listOf(10, 30)))!!
        assertEquals(20.0, chi.primaryStatValue, 1e-6)

        // OLS exact linear recovery: y = 3 + 2*x1 - 1*x2 + tiny non-zero noise for variance
        val x1 = listOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0)
        val x2 = listOf(2.0, 1.0, 4.0, 3.0, 6.0, 5.0, 8.0, 7.0)
        val yOls = x1.indices.map { i -> 3.0 + 2.0 * x1[i] - 1.0 * x2[i] + if (i % 2 == 0) 0.01 else -0.01 }
        val ols = StatisticsStudioEngine.multipleLinearRegressionOls(yOls, listOf(x1, x2))!!
        assertEquals(3.0, ols.coefficients[0], 0.05)
        assertEquals(2.0, ols.coefficients[1], 0.05)
        assertEquals(-1.0, ols.coefficients[2], 0.05)
        assertTrue(ols.rSquared > 0.999)

        // Cronbach's alpha on strongly consistent 4-item Likert dataset (> 0.85)
        val likert = listOf(
            listOf(1.0, 1.0, 2.0, 1.0),
            listOf(2.0, 2.0, 2.0, 3.0),
            listOf(3.0, 3.0, 4.0, 3.0),
            listOf(4.0, 4.0, 4.0, 5.0),
            listOf(5.0, 5.0, 5.0, 4.0)
        )
        val rel = StatisticsStudioEngine.likertReliabilityAndValidity(likert)!!
        assertTrue("Expected high Cronbach's alpha, got ${rel.cronbachAlpha}", rel.cronbachAlpha > 0.85)
        assertEquals(4, rel.correctedItemTotalR.size)
        assertEquals(4, rel.alphaIfDeleted.size)
    }

    // --- Tahap 6: Bibliometrics (h/g/m/e/hI,norm/AWCR), VOSviewer & Data Doctor ---
    @Test
    fun bibliometrics_impactMetricsAndVosParser_matchKnownDataset() {
        // Papers: citations = [10, 8, 5, 4, 3], authors = [1, 2, 1, 2, 1], years = [2020..2024], refYear = 2024
        // h = 4 (top 4 have >= 4 citations; 5th has 3)
        // cumSum: 10>=1, 18>=4, 23>=9, 27>=16, 30>=25 -> g = 5
        // span = 2024-2020+1 = 5 -> m = 4/5 = 0.8
        // excess for top 4: (10-4)+(8-4)+(5-4)+(4-4) = 6+4+1+0 = 11 -> e = sqrt(11) ≈ 3.3166
        val papers = listOf(
            Triple(10, 1, 2020),
            Triple(8, 2, 2021),
            Triple(5, 1, 2022),
            Triple(4, 2, 2023),
            Triple(3, 1, 2024)
        )
        val m = BibliometricsEngine.computeImpactMetrics(papers, referenceYear = 2024)
        assertEquals(4, m.hIndex)
        assertEquals(5, m.gIndex)
        assertEquals(0.8, m.mQuotient, 1e-6)
        assertEquals(kotlin.math.sqrt(11.0), m.eIndex, 1e-6)
        assertEquals(3, m.hINorm) // normalized: [10, 5, 4, 3, 2] -> hI,norm = 3
        assertEquals(10.0 / 5 + 8.0 / 4 + 5.0 / 3 + 4.0 / 2 + 3.0 / 1, m.awcr, 1e-6)

        val vosJson = """{"network":{"items":[{"id":"1","label":"AI","x":-1.0,"y":0.0,"cluster":1,"weights":{"Citations":20}},{"id":"2","label":"Rice","x":1.0,"y":0.5,"cluster":2,"weights":{"Citations":10}}],"links":[{"source_id":"1","target_id":"2","strength":3}]}}"""
        val vos = BibliometricsEngine.parseVosViewerJson(vosJson).getOrThrow()
        assertEquals(2, vos.nodes.size)
        assertEquals(1, vos.edges.size)
        assertEquals(2, vos.clusterCount)
    }

    @Test
    fun dataDoctor_auditsDuplicatesWeirdYearsAndSkripsiFormatting() {
        val ris = """
            TY  - JOUR
            TI  - Analisis Inflasi Aceh
            AU  - Budi Santoso
            PY  - 2024
            DO  - 10.1000/a
            ER  - 

            TY  - JOUR
            TI  - Analisis Inflasi Aceh
            AU  - Budi Santoso
            PY  - 2099
            DO  - 10.1000/a
            ER  - 
        """.trimIndent()
        val rep = DataDoctorEngine.auditBibliography(ris)
        assertEquals("RIS", rep.formatDetected)
        assertEquals(2, rep.totalRecords)
        assertEquals(1, rep.duplicateCount)
        assertEquals(1, rep.weirdYearCount)
        assertTrue(rep.healthScore < 100)

        val csv = DataDoctorEngine.convertRecords(rep.records, "CSV")
        assertTrue(csv.startsWith("title,authors,year"))

        val format = DataDoctorEngine.auditSkripsiText("BAB 1 Pendahuluan. Lihat Tabel 1 dan Tabel 3 serta Gambar 1.")
        assertTrue(format.babIssues.isNotEmpty())
        assertTrue(format.tableIssues.isNotEmpty())
    }
}
