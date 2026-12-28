/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Automated test buat ngecek 21 file data contoh di assets/samples/ satu per satu:
 * ukuran wajib di bawah 1 MB, JSON/CSV/RIS harus kebaca mulus tanpa NaN/Infinity,
 * plus angka PRISMA kudu balance. Biar kalau ada aset rusak langsung ketauan duluan.
 */
import id.ac.unimal.unimalone.ai.AiContextPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SampleAssetsTest {

    private val samplesDir: File by lazy {
        val candidates = listOf(
            File("src/main/assets/samples"),
            File("app/src/main/assets/samples")
        )
        candidates.firstOrNull { it.isDirectory }
            ?: error("Folder assets/samples tidak ditemukan dari cwd=${File(".").absolutePath}")
    }

    private fun read(name: String): String = File(samplesDir, name).readText(Charsets.UTF_8)

    @Test
    fun `all 21 required sample assets exist and total size stays strictly under 1 MB`() {
        val expected = listOf(
            "citations_demo.json",
            "boolean_presets.json",
            "kwic_sample_id.txt",
            "sample_presets.json",
            "power_demo.json",
            "stats_survey_120.csv",
            "likert_100x12.csv",
            "quiz_binary_60x10.csv",
            "timeseries_climate_30y.csv",
            "meta_8_studies.csv",
            "qual_interviews_6.json",
            "qual_codebook_demo.json",
            "qual_saturation_8.csv",
            "qual_coders_3.csv",
            "qual_framework_demo.json",
            "slr_records_30.json",
            "mixed_methods_demo.json",
            "vos_demo_30nodes.json",
            "doctor_dirty_sample.ris",
            "gpa_sample.json",
            "live_query_presets.json"
        )
        expected.forEach { name ->
            val f = File(samplesDir, name)
            assertTrue("Missing asset: $name", f.exists() && f.length() > 0L)
        }
        val totalBytes = samplesDir.listFiles().orEmpty().filter { it.isFile }.sumOf { it.length() }
        assertTrue("Expected total samples < 1 MB (1048576 B), got $totalBytes B", totalBytes < 1_048_576L)
    }

    @Test
    fun `literature and writing sample assets parse cleanly without real DOIs`() {
        val citations = SampleAssetsLoader.parseCitations(read("citations_demo.json"))
        assertEquals(6, citations.size)
        citations.forEach { c ->
            assertTrue("Expected synthetic DOI 10.0000/contoh.*", c.draft.doi.startsWith("10.0000/contoh."))
            val formatted = CitationAndStatsUtils.formatCitation(c.draft, CitationStyle.APA7, c.docType)
            assertTrue(formatted.isNotBlank())
        }

        val booleans = SampleAssetsLoader.parseBooleanPresets(read("boolean_presets.json"))
        assertEquals(3, booleans.size)
        booleans.forEach { p ->
            val translated = BooleanSearchTranslator.translateAll(p.rawQuery)
            assertTrue(translated.isNotEmpty())
        }

        val kwicText = read("kwic_sample_id.txt")
        val kwicHits = AcademicWritingUtils.buildKwic(kwicText, "sintetis", windowSize = 5)
        assertTrue("Expected KWIC hits for 'sintetis'", kwicHits.isNotEmpty())
    }

    @Test
    fun `quantitative sample assets run through real engines with finite numbers`() {
        val samp = SampleAssetsLoader.parseSamplingPresets(read("sample_presets.json"))
        assertEquals(4, samp.size)
        val slovin = SamplingExtrasEngine.computeExtended(
            formula = ExtendedSampleFormula.SLOVIN,
            populationN = samp[0].populationN.toDouble(),
            marginErrorPct = samp[0].marginErrorPct,
            confidencePct = samp[0].confidencePct,
            proportionP = samp[0].proportionP,
            sigma = 10.0,
            predictorsM = 4
        )
        assertTrue(slovin.roundedSample in 250..350)

        val power = SampleAssetsLoader.parsePowerDemo(read("power_demo.json"))
        assertEquals(3, power.scenarios.size)
        assertEquals(5, power.rawPValues.size)
        val pwrRes = QuantitativeSuiteEngine.powerTwoGroupTTest(power.scenarios[0].effectSize, power.scenarios[0].alpha, power.scenarios[0].power)
        assertTrue(pwrRes.sampleSizeN > 0)
        val adj = QuantitativeSuiteEngine.correctMultipleTesting(power.rawPValues)
        assertEquals(5, adj.size)
        assertTrue(adj.all { it.bonferroniP.isFinite() && it.holmP.isFinite() && it.bhFdrQ.isFinite() })
        val ci = QuantitativeSuiteEngine.proportionCi(power.propSuccesses, power.propTotal, power.propConfidencePct)
        assertNotNull(ci)
        assertTrue(ci!!.wilsonLower.isFinite() && ci.clopperUpper.isFinite() && ci.wilsonLower < ci.wilsonUpper)

        // stats_survey_120.csv: 120 rows x 14 cols, intentional missing values & outliers
        val surveyLines = read("stats_survey_120.csv").lineSequence().filter { it.isNotBlank() }.toList()
        assertEquals(121, surveyLines.size)
        assertEquals(14, surveyLines.first().split(',').size)
        val postScores = surveyLines.drop(1).mapNotNull { it.split(',').getOrNull(4)?.toDoubleOrNull() }
        assertTrue("Expected 119 non-missing post_scores", postScores.size == 119)
        val stats = CitationAndStatsUtils.computeStats(postScores)
        assertNotNull(stats)
        assertTrue(stats!!.mean.isFinite() && (stats.sampleStdDev ?: 0.0).isFinite())

        // likert_100x12.csv: 100 rows x 12 items
        val likertRaw = read("likert_100x12.csv").lineSequence()
            .drop(1)
            .filter { it.isNotBlank() }
            .map { line -> line.split(',').drop(1).map { it.toDouble() } }
            .toList()
        assertEquals(100, likertRaw.size)
        assertEquals(12, likertRaw.first().size)
        val rel = StatisticsStudioEngine.likertReliabilityAndValidity(likertRaw)
        assertNotNull(rel)
        assertTrue(rel!!.cronbachAlpha.isFinite())
        assertTrue("Expected weak/reversed item #12 to lower alpha (alphaIfDeleted[11] > alpha)", rel.alphaIfDeleted[11] > rel.cronbachAlpha)

        // quiz_binary_60x10.csv: 60 respondents x 10 binary items
        val quizRaw = read("quiz_binary_60x10.csv").lineSequence()
            .drop(1)
            .filter { it.isNotBlank() }
            .map { line -> line.split(',').drop(1).map { it.toDouble() } }
            .toList()
        assertEquals(60, quizRaw.size)
        assertEquals(10, quizRaw.first().size)
        val kr = QuantitativeSuiteEngine.reliabilityExtras(quizRaw)
        assertNotNull(kr)
        assertTrue(kr!!.kr20.isFinite() && kr.kr21.isFinite())

        // timeseries_climate_30y.csv: 30 years with upward trend & ties
        val tsVals = read("timeseries_climate_30y.csv").lineSequence()
            .drop(1)
            .filter { it.isNotBlank() }
            .mapNotNull { it.split(',').getOrNull(1)?.toDoubleOrNull() }
            .toList()
        assertEquals(30, tsVals.size)
        val mk = QuantitativeSuiteEngine.mannKendallTrend(tsVals)
        assertNotNull(mk)
        assertTrue(mk!!.pValue.isFinite() && mk.sensSlope.isFinite() && mk.sensSlope > 0.0)

        // meta_8_studies.csv: 8 studies incl. 1 zero-cell
        val metaLines = read("meta_8_studies.csv").lineSequence().drop(1).filter { it.isNotBlank() }.toList()
        assertEquals(8, metaLines.size)
        assertTrue("Expected zero-cell row in meta_8_studies.csv", metaLines.any { it.split(',')[8] == "0" })
    }

    @Test
    fun `qualitative, SLR PRISMA balance, mixed methods, VOSviewer, Data Doctor, GPA, and live presets parse validly`() {
        val interviews = SampleAssetsLoader.parseQualInterviews(read("qual_interviews_6.json"))
        assertEquals(6, interviews.size)
        val codebook = SampleAssetsLoader.parseQualCodebook(read("qual_codebook_demo.json"))
        assertTrue(codebook.size >= 5)
        val satCounts = SampleAssetsLoader.parseQualSaturationCsv(read("qual_saturation_8.csv"))
        assertEquals(8, satCounts.size)
        val sat = QualMixedMethodsEngine.computeSaturation(satCounts)
        assertNotNull(sat)
        assertNotNull("Expected Guest 2020 saturation reached", sat!!.saturationReachedAtIndex)
        val coders = SampleAssetsLoader.parseQualCodersCsv(read("qual_coders_3.csv"))
        assertEquals(25, coders.size)
        val (fwCols, fwRows) = SampleAssetsLoader.parseQualFramework(read("qual_framework_demo.json"))
        assertEquals(3, fwCols.size)
        assertEquals(4, fwRows.size)

        val slr = SampleAssetsLoader.parseSlrDemo(read("slr_records_30.json"))
        assertEquals(30, slr.records.size)
        assertEquals(6, slr.robAssessments.size)
        assertTrue("Expected intentional conflicts", slr.conflictCount >= 2)
        val prismaCheck = SlrAndQualitativeEngine.validatePrisma(slr.prismaCounts)
        assertTrue("PRISMA counts must balance: ${prismaCheck.issues}", prismaCheck.isBalanced)

        val mixed = SampleAssetsLoader.parseMixedDemo(read("mixed_methods_demo.json"))
        assertEquals(MixedMethodsDesign.EXPLANATORY_SEQ, mixed.design)
        assertEquals(3, mixed.jointDisplay.size)
        assertEquals(4, mixed.mmatStudies.size)

        val vos = BibliometricsEngine.parseVosViewerJson(read("vos_demo_30nodes.json")).getOrThrow()
        assertEquals(30, vos.nodes.size)
        assertEquals(3, vos.clusterCount)
        assertTrue("Expected ~75 edges, got ${vos.edges.size}", vos.edges.size >= 70)

        val doctor = DataDoctorEngine.auditBibliography(read("doctor_dirty_sample.ris"))
        assertEquals(15, doctor.totalRecords)
        assertTrue(doctor.duplicateCount >= 1)
        assertTrue(doctor.weirdYearCount >= 1)
        assertTrue(doctor.mojibakeCount >= 1)
        assertTrue(doctor.missingDoiCount >= 1)
        assertTrue(doctor.missingAbstractCount >= 1)

        val gpa = SampleAssetsLoader.parseGpaDemo(read("gpa_sample.json"))
        assertEquals(16, gpa.courses.size)
        assertTrue(gpa.courses.all { it.courseName.startsWith("[Contoh]") })

        val live = SampleAssetsLoader.parseLiveQueryPresets(read("live_query_presets.json"))
        assertTrue(live.worldBank.any { it.code == "NY.GDP.MKTP.KD.ZG" })
        assertTrue(live.worldBank.any { it.code == "SP.POP.TOTL" })
        assertTrue(live.worldBank.any { it.code == "SE.XPD.TOTL.GD.ZS" })
        assertTrue(live.journals.isNotEmpty())
        assertTrue(live.rssPresetIds.isNotEmpty())
    }

    @Test
    fun `AiContextPayload discloses synthetic data and SVG export renders sample watermark`() {
        val payload = AiContextPayload(
            toolId = "STATS_STUDIO",
            toolTitle = "Studio Statistik",
            category = "Kuantitatif",
            structuredInputs = "stats_survey_120.csv",
            computedOutputs = "Mean=78.1",
            isSampleData = true
        )
        val prompt = payload.buildPromptBlock("Apa arti mean ini?", includeRawText = false)
        assertTrue(prompt.contains("data contoh sintetis", ignoreCase = true))
        assertFalse(
            AiContextPayload("X", "X", "X", "", "", isSampleData = false)
                .buildPromptBlock("Q", false)
                .contains("data contoh sintetis", ignoreCase = true)
        )

        val scene = ExportFigureScene(
            title = "Contoh",
            subtitle = "Demo",
            caption = "Demo",
            sourceFootnote = "Sumber: simulasi",
            primitives = listOf(ExportFigurePrimitive.Label(10.0, 20.0, "Hello"))
        )
        val svgWithWm = PublicationExportEngine.renderSvg(
            scene = scene,
            preset = FigureColumnPreset.SINGLE_84MM,
            palette = ScientificPalette.OKABE_ITO,
            sampleWatermarkText = "Data Contoh Sintetis"
        )
        assertTrue(svgWithWm.contains("layer-sample-watermark"))
        assertTrue(svgWithWm.contains("Data Contoh Sintetis"))

        val svgNoWm = PublicationExportEngine.renderSvg(
            scene = scene,
            preset = FigureColumnPreset.SINGLE_84MM,
            palette = ScientificPalette.OKABE_ITO,
            sampleWatermarkText = null
        )
        assertFalse(svgNoWm.contains("layer-sample-watermark"))
    }
}
