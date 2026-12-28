/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Rangkaian tes menyeluruh buat engine kuantitatif dan mixed methods biar angka p-value, CI, dan matriks display tetap presisi.
 */

import id.ac.unimal.unimalone.ai.AiContextPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class QuantitativeAndQualMixedTest {

    // ---- Welford ----
    @Test
    fun welfordMatchesKnownMeanAndSampleVariance() {
        val values = listOf(100000000.0, 100000001.0, 100000002.0)
        val res = QuantitativeSuiteEngine.welford(values)
        assertNotNull(res)
        assertEquals(3, res!!.count)
        assertEquals(100000001.0, res.mean, 1e-6)
        assertEquals(1.0, res.variance, 1e-6)
        assertEquals(1.0, res.stdDev, 1e-6)
    }

    // ---- Q1–Q3 Power Analysis ----
    @Test
    fun powerTwoGroupAprioriMatchesKnownReference() {
        // Cohen's d = 0.5, alpha = 0.05 (two-tailed), power = 0.80 => ~64 per group (total 128)
        val res = QuantitativeSuiteEngine.powerTwoGroupTTest(effectD = 0.5, alpha = 0.05, targetPower = 0.80)
        assertEquals("A priori", res.mode)
        assertTrue("Expected total N in 124..132, got ${res.sampleSizeN}", res.sampleSizeN in 124..132)
    }

    @Test
    fun powerPostHocMatchesAprioriSampleSize() {
        val ap = QuantitativeSuiteEngine.powerTwoGroupTTest(effectD = 0.5, alpha = 0.05, targetPower = 0.80)
        val ph = QuantitativeSuiteEngine.powerPostHocTwoGroup(nTotal = ap.sampleSizeN, effectD = 0.5, alpha = 0.05)
        assertTrue("Post-hoc power should be >= 0.79, got ${ph.power}", ph.power >= 0.79)
        assertTrue(ph.power <= 1.0)
    }

    @Test
    fun sensitivityMdeDecreasesAsSampleSizeGrows() {
        val small = QuantitativeSuiteEngine.sensitivityMdeTwoGroup(nTotal = 40)
        val large = QuantitativeSuiteEngine.sensitivityMdeTwoGroup(nTotal = 200)
        assertTrue(large.effectSize < small.effectSize)
    }

    // ---- Effect Size Converter ----
    @Test
    fun effectSizeConverterZeroAndPositiveD() {
        val zero = QuantitativeSuiteEngine.convertFromCohensD(0.0, totalN = 60)
        assertEquals(0.0, zero.hedgesG, 1e-6)
        assertEquals(0.0, zero.pearsonR, 1e-6)
        assertEquals(1.0, zero.oddsRatio, 1e-6)
        assertEquals(0.5, zero.cles, 1e-4)
        assertTrue(zero.nnt.isInfinite())

        val pos = QuantitativeSuiteEngine.convertFromCohensD(0.8, totalN = 60)
        assertTrue(pos.hedgesG in 0.75..0.80)
        assertEquals(0.8 / kotlin.math.sqrt(4.64), pos.pearsonR, 1e-4)
        assertTrue(pos.oddsRatio > 1.0)
        assertTrue(pos.cles > 0.70)
        assertTrue(pos.nnt.isFinite() && pos.nnt > 1.0)
    }

    // ---- Multiple Testing Correction ----
    @Test
    fun multipleTestingBonferroniHolmBhOrderingAndBounds() {
        val raw = listOf(0.001, 0.01, 0.04, 0.20)
        val rows = QuantitativeSuiteEngine.correctMultipleTesting(raw, alpha = 0.05)
        assertEquals(4, rows.size)
        rows.forEach { r ->
            assertTrue(r.rawP <= r.bhFdrQ + 1e-12)
            assertTrue(r.bhFdrQ <= r.bonferroniP + 1e-12)
            assertTrue(r.holmP <= r.bonferroniP + 1e-12)
            assertTrue(r.bonferroniP in 0.0..1.0)
        }
        assertEquals(0.004, rows[0].bonferroniP, 1e-6)
        assertTrue(rows[0].rejectAt05)
        assertFalse(rows[3].rejectAt05)
    }

    // ---- Proportion CI ----
    @Test
    fun proportionCiWilsonBoundsValid() {
        val ci = QuantitativeSuiteEngine.proportionCi(successes = 50, total = 100, confidencePct = 95.0)
        assertNotNull(ci)
        assertEquals(0.5, ci!!.proportion, 1e-6)
        assertTrue(ci.wilsonLower in 0.39..0.41)
        assertTrue(ci.wilsonUpper in 0.59..0.61)
        assertTrue(ci.clopperLower <= ci.wilsonLower)
        assertTrue(ci.clopperUpper >= ci.wilsonUpper)
        assertNull(QuantitativeSuiteEngine.proportionCi(10, 0))
    }

    // ---- Fisher's Exact 2x2 ----
    @Test
    fun fisherExactLadyTastingTeaKnownValue() {
        // Classic Lady Tasting Tea table (4, 0; 0, 4): two-sided p = 2 / C(8,4) = 2 / 70 ≈ 0.02857
        val p = QuantitativeSuiteEngine.fisherExact2x2(4, 0, 0, 4)
        assertEquals(2.0 / 70.0, p, 1e-4)

        val pEqual = QuantitativeSuiteEngine.fisherExact2x2(5, 5, 5, 5)
        assertEquals(1.0, pEqual, 1e-4)
    }

    // ---- McNemar ----
    @Test
    fun mcnemarDetectsStrongDiscordance() {
        val res = QuantitativeSuiteEngine.mcnemarTest(discordantB = 25, discordantC = 4)
        assertNotNull(res)
        // (|25-4|-1)^2 / 29 = 400 / 29 ≈ 13.793
        assertEquals(400.0 / 29.0, res!!.primaryStatValue, 1e-3)
        assertTrue(res.pValue!! < 0.001)
    }

    // ---- Wilcoxon Signed-Rank ----
    @Test
    fun wilcoxonSignedRankDetectsShift() {
        val before = listOf(10.0, 12.0, 11.0, 13.0, 9.0, 14.0, 12.0, 10.0)
        val after = listOf(15.0, 18.0, 16.0, 19.0, 14.0, 20.0, 17.0, 15.0)
        val res = QuantitativeSuiteEngine.wilcoxonSignedRank(before, after)
        assertNotNull(res)
        assertEquals(0.0, res!!.primaryStatValue, 1e-6)
        assertTrue(res.pValue!! < 0.02)
    }

    // ---- Friedman ----
    @Test
    fun friedmanDetectsConsistentRankOrdering() {
        val blocks = listOf(
            listOf(1.0, 2.0, 3.0),
            listOf(2.0, 4.0, 6.0),
            listOf(1.5, 2.5, 3.5),
            listOf(3.0, 5.0, 7.0),
            listOf(0.5, 1.5, 2.5)
        )
        val res = QuantitativeSuiteEngine.friedmanTest(blocks)
        assertNotNull(res)
        // Perfect agreement across 5 blocks, 3 conditions: chi2 = 10.0, Kendall's W = 1.0
        assertEquals(10.0, res!!.primaryStatValue, 1e-6)
        assertEquals(1.0, res.effectSizeValue!!, 1e-6)
        assertTrue(res.pValue!! < 0.01)
    }

    // ---- Chi-Square Goodness-of-Fit ----
    @Test
    fun chiSquareGoodnessOfFitMatchesExpected() {
        val exact = QuantitativeSuiteEngine.chiSquareGoodnessOfFit(listOf(25.0, 25.0, 25.0, 25.0), listOf(25.0, 25.0, 25.0, 25.0))
        assertNotNull(exact)
        assertEquals(0.0, exact!!.primaryStatValue, 1e-6)
        assertEquals(1.0, exact.pValue!!, 1e-6)

        val skewed = QuantitativeSuiteEngine.chiSquareGoodnessOfFit(listOf(50.0, 10.0, 10.0), listOf(23.33, 23.33, 23.34))
        assertNotNull(skewed)
        assertTrue(skewed!!.pValue!! < 0.001)
    }

    // ---- Diagnostic Metrics ----
    @Test
    fun diagnosticMetricsMatchesManualCalculation() {
        val res = QuantitativeSuiteEngine.diagnosticMetrics(tp = 80, fp = 20, fn = 10, tn = 90)
        assertEquals(0.85, res.accuracy, 1e-6)
        assertEquals(80.0 / 90.0, res.sensitivity, 1e-6)
        assertEquals(90.0 / 110.0, res.specificity, 1e-6)
        assertEquals(0.80, res.ppv, 1e-6)
        assertEquals(90.0 / 100.0, res.npv, 1e-6)
        assertEquals(160.0 / 190.0, res.f1, 1e-6)
        assertTrue(res.mcc in 0.69..0.71)
    }

    // ---- Mann-Kendall & Sen's Slope ----
    @Test
    fun mannKendallDetectsMonotonicIncreasingSeries() {
        val series = listOf(2.0, 4.0, 6.0, 8.0, 10.0, 12.0, 14.0, 16.0)
        val res = QuantitativeSuiteEngine.mannKendallTrend(series)
        assertNotNull(res)
        assertEquals(28.0, res!!.s, 1e-6)
        assertEquals(1.0, res.tau, 1e-6)
        assertEquals(2.0, res.sensSlope, 1e-6)
        assertTrue(res.pValue < 0.005)
        assertEquals("Tren Naik Signifikan", res.trend)
    }

    // ---- Reliability Extras ----
    @Test
    fun reliabilityExtrasProducesConsistentEstimates() {
        // High internal consistency binary items (0/1)
        val rows = listOf(
            listOf(1.0, 1.0, 1.0, 1.0),
            listOf(1.0, 1.0, 1.0, 1.0),
            listOf(0.0, 0.0, 0.0, 0.0),
            listOf(0.0, 0.0, 0.0, 0.0),
            listOf(1.0, 1.0, 1.0, 0.0),
            listOf(0.0, 0.0, 1.0, 0.0)
        )
        val res = QuantitativeSuiteEngine.reliabilityExtras(rows)
        assertNotNull(res)
        assertTrue("KR-20 expected > 0.7, got ${res!!.kr20}", res.kr20 > 0.7)
        assertTrue(res.kr21 > 0.6)
        assertTrue(res.splitHalfSpearmanBrown > 0.7)
        assertTrue(res.mcdonaldsOmega > 0.7)
        assertTrue(res.iccOneWay > 0.5)
    }

    // ---- Meta-Analysis (DerSimonian-Laird) & Forest Plot ----
    @Test
    fun metaAnalysisHomogeneousAndHeterogeneousStudies() {
        val homo = listOf(
            MetaStudyInput("S1", effect = 0.50, stdError = 0.10),
            MetaStudyInput("S2", effect = 0.50, stdError = 0.10),
            MetaStudyInput("S3", effect = 0.50, stdError = 0.10)
        )
        val resH = QuantitativeSuiteEngine.runMetaAnalysis(homo)
        assertNotNull(resH)
        assertEquals(0.50, resH!!.fixedEffect, 1e-6)
        assertEquals(0.50, resH.randomEffect, 1e-6)
        assertEquals(0.0, resH.qStat, 1e-6)
        assertEquals(0.0, resH.tauSquared, 1e-6)
        assertEquals(0.0, resH.iSquaredPct, 1e-6)

        val hetero = listOf(
            MetaStudyInput("A", effect = 0.1, stdError = 0.1),
            MetaStudyInput("B", effect = 0.8, stdError = 0.1),
            MetaStudyInput("C", effect = -0.3, stdError = 0.1)
        )
        val resHet = QuantitativeSuiteEngine.runMetaAnalysis(hetero)
        assertNotNull(resHet)
        assertTrue(resHet!!.tauSquared > 0.0)
        assertTrue(resHet.iSquaredPct > 80.0)
        assertEquals(100.0, resHet.studyWeightsRandomPct.sum(), 1e-4)

        val scene = QuantitativeSuiteEngine.buildForestPlotScene(resHet)
        assertTrue(scene.primitives.isNotEmpty())
        assertTrue(scene.caption.contains("I²"))
    }

    // ---- Qualitative L1 Saturation ----
    @Test
    fun saturationCurveReachesThresholdGuest2020() {
        val newThemes = listOf(6, 5, 4, 3, 1, 0, 0, 0)
        val res = QualMixedMethodsEngine.computeSaturation(newThemes, baseSize = 4, runLength = 2, thresholdPct = 5.0)
        assertNotNull(res)
        assertEquals(18, res!!.baseUniqueThemes)
        assertEquals(listOf(6, 11, 15, 18, 19, 19, 19, 19), res.cumulativeThemes)
        // Run ending at idx 6 has sum 0+0 = 0% <= 5%
        assertEquals(6, res.saturationReachedAtIndex)
        val scene = QualMixedMethodsEngine.buildSaturationScene(res)
        assertTrue(scene.primitives.isNotEmpty())
    }

    // ---- Qualitative L2 Multi-Coder Reliability ----
    @Test
    fun multiCoderReliabilityPerfectAgreementAndMissing() {
        val ratings = listOf(
            listOf("A", "A", "A"),
            listOf("B", "B", null),
            listOf("A", "A", "A"),
            listOf("C", "C", "C")
        )
        val res = QualMixedMethodsEngine.computeMultiCoderReliability(ratings)
        assertNotNull(res)
        assertEquals(100.0, res!!.percentAgreement, 1e-6)
        assertEquals(1.0, res.fleissKappa, 1e-6)
        assertEquals(1.0, res.krippendorffAlpha, 1e-6)
    }

    @Test
    fun multiCoderReliabilityDetectsDisagreement() {
        val ratings = listOf(
            listOf("A", "B", "A"),
            listOf("B", "A", "B"),
            listOf("A", "A", "B"),
            listOf("B", "B", "A")
        )
        val res = QualMixedMethodsEngine.computeMultiCoderReliability(ratings)
        assertNotNull(res)
        assertTrue(res!!.krippendorffAlpha < 0.5)
    }

    // ---- Qualitative L8 Codebook Validator ----
    @Test
    fun codebookValidatorFlagsDuplicatesAndMissingFields() {
        val entries = listOf(
            CodebookEntry("KODE_A", "Definisi lengkap", "Inklusi jelas", "Kutipan"),
            CodebookEntry("kode_a", "", "Inklusi", ""),
            CodebookEntry("", "Ada definisi", "", "")
        )
        val issues = QualMixedMethodsEngine.validateCodebook(entries)
        assertTrue(issues.any { it.contains("duplikat", ignoreCase = true) })
        assertTrue(issues.any { it.contains("definisi", ignoreCase = true) })
        assertTrue(issues.any { it.contains("tanpa nama", ignoreCase = true) })
        assertTrue(issues.any { it.contains("inklusi", ignoreCase = true) })
    }

    // ---- Mixed Methods M1, M3, M4 ----
    @Test
    fun mixedMethodsDiagramQuantitizeAndExtremeCases() {
        val scene = QualMixedMethodsEngine.buildMixedDesignScene(MixedMethodsDesign.EXPLANATORY_SEQ)
        assertTrue(scene.primitives.isNotEmpty())
        assertTrue(scene.title.contains("Explanatory Sequential"))

        val freq = QualMixedMethodsEngine.quantitizeThemes(listOf("Akses, Biaya", "Biaya; Kualitas", "Akses"))
        assertEquals(2, freq["Akses"])
        assertEquals(2, freq["Biaya"])
        assertEquals(1, freq["Kualitas"])

        val extremes = QualMixedMethodsEngine.selectExtremeCases(listOf(10.0, 10.0, 11.0, 9.0, 50.0, 10.0), topK = 2)
        assertEquals(4, extremes.first().first)
        assertTrue(abs(extremes.first().second) > 1.5)
    }

    // ---- AiToolBridge Privacy Separation ----
    @Test
    fun aiContextPayloadHonorsRawTextPrivacyFlag() {
        val payload = AiContextPayload(
            toolId = "stats",
            toolTitle = "Studio Statistik",
            category = "Kuantitatif",
            structuredInputs = "t-test dua kelompok",
            computedOutputs = "t = 2.45, p = 0.018",
            warnings = listOf("Periksa homogenitas varians"),
            rawTextSnippet = "DATA_RAHASIA_RESPONDEN_123"
        )
        val hidden = payload.buildPromptBlock("Apa artinya?", includeRawText = false)
        assertFalse(hidden.contains("DATA_RAHASIA_RESPONDEN_123"))
        assertTrue(hidden.contains("disembunyikan oleh pengguna"))
        assertTrue(hidden.contains("t = 2.45, p = 0.018"))

        val shown = payload.buildPromptBlock("Apa artinya?", includeRawText = true)
        assertTrue(shown.contains("DATA_RAHASIA_RESPONDEN_123"))
    }
}
