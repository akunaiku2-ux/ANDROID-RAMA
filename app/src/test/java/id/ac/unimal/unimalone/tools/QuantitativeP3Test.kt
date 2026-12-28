/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Menguji ekstensi kuantitatif kayak Welch ANOVA, ROC/AUC, ICC, dan meta-analisis — lumayan kritis biar hitungan statistik gak meleset.
 */

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuantitativeP3Test {

    @Test
    fun householderQrOls_recoversTrueCoefficientsOnCollinearData_andComputesRamseyReset() {
        // y = 2 + 3*x1 + 1.5*x2 with x2 closely tracking x1 + small jitter
        val x1 = (1..20).map { it.toDouble() }
        val x2 = x1.mapIndexed { i, v -> v * 1.0 + (if (i % 2 == 0) 0.05 else -0.05) + (i % 5) * 0.02 }
        val y = x1.indices.map { i -> 2.0 + 3.0 * x1[i] + 1.5 * x2[i] + (if (i % 3 == 0) 0.01 else -0.01) }
        val res = StatisticsStudioEngine.multipleLinearRegressionOls(y, listOf(x1, x2))
        assertNotNull(res)
        res!!
        assertEquals(2.0, res.coefficients[0], 0.1)
        assertEquals(3.0, res.coefficients[1], 0.1)
        assertEquals(1.5, res.coefficients[2], 0.1)
        assertTrue(res.rSquared > 0.999)
        assertNotNull(res.ramseyResetF)
        assertNotNull(res.ramseyResetP)
    }

    @Test
    fun clopperPearson_matchesExactBinomialReferenceValues() {
        // R: binom.test(28, 50)$conf.int -> [0.4125, 0.7001]
        val mid = QuantitativeSuiteEngine.proportionCi(28, 50, 95.0)
        assertNotNull(mid)
        mid!!
        assertEquals(0.4125, mid.clopperLower, 0.002)
        assertEquals(0.7001, mid.clopperUpper, 0.002)

        // R: binom.test(0, 10)$conf.int -> [0.0, 0.3085]
        val zero = QuantitativeSuiteEngine.proportionCi(0, 10, 95.0)!!
        assertEquals(0.0, zero.clopperLower, 1e-6)
        assertEquals(0.3085, zero.clopperUpper, 0.002)

        // R: binom.test(10, 10)$conf.int -> [0.6915, 1.0]
        val full = QuantitativeSuiteEngine.proportionCi(10, 10, 95.0)!!
        assertEquals(0.6915, full.clopperLower, 0.002)
        assertEquals(1.0, full.clopperUpper, 1e-6)
    }

    @Test
    fun tableOne_computesSummaryWithAndWithoutGrouping() {
        val raw = """
            Group,Age,Score
            0,20,70
            0,22,74
            0,21,72
            1,25,88
            1,27,92
            1,26,90
        """.trimIndent()
        val tbl = StatisticsStudioEngine.parseTableText(raw)
        val ungrouped = QuantitativeExtensions.buildTableOne(tbl, null)
        assertEquals(3, ungrouped.rows.size)
        val grouped = QuantitativeExtensions.buildTableOne(tbl, 0)
        assertEquals(listOf("0", "1"), grouped.groupLabels)
        assertEquals(2, grouped.rows.size)
        val scoreRow = grouped.rows.first { it.variable == "Score" }
        assertEquals("Welch t", scoreRow.testUsed)
        assertTrue((scoreRow.pValue ?: 1.0) < 0.01)
    }

    @Test
    fun cochransQ_matchesTextbookExample() {
        // 6 subjects × 3 conditions
        val mat = listOf(
            listOf(1, 1, 0),
            listOf(1, 1, 0),
            listOf(1, 0, 0),
            listOf(1, 1, 0),
            listOf(0, 1, 0),
            listOf(1, 1, 1)
        )
        // T = [5, 5, 1], sumT=11, sumT2=51, L=[2,2,1,2,1,3], sumL=11, sumL2=23
        // Q = 2*(3*51 - 121)/(3*11 - 23) = 2*32/10 = 6.4
        val res = QuantitativeExtensions.cochransQ(mat)
        assertNotNull(res)
        assertEquals(6.4, res!!.primaryStatValue, 1e-6)
        assertTrue((res.pValue ?: 1.0) < 0.05)
    }

    @Test
    fun welchAnovaAndPostHoc_detectsGroupDifferences() {
        val g1 = listOf(10.0, 11.0, 9.5, 10.5, 10.2)
        val g2 = listOf(15.0, 16.5, 14.0, 17.0, 15.5)
        val g3 = listOf(22.0, 24.0, 21.0, 25.0, 23.0)
        val res = QuantitativeExtensions.welchAnovaAndPostHoc(listOf(g1, g2, g3), listOf("A", "B", "C"))
        assertNotNull(res)
        res!!
        assertTrue(res.welchF > 50.0)
        assertTrue(res.pValue < 0.001)
        assertEquals(3, res.pairwise.size)
        assertTrue(res.pairwise.all { it.gamesHowellSignificant && it.tukeySignificant })
    }

    @Test
    fun rocCurve_perfectSeparationGivesAucOne_andBuildsScene() {
        val labels = listOf(1, 1, 1, 0, 0, 0)
        val scores = listOf(0.9, 0.8, 0.7, 0.3, 0.2, 0.1)
        val roc = QuantitativeExtensions.computeRocCurve(labels, scores)
        assertNotNull(roc)
        roc!!
        assertEquals(1.0, roc.auc, 1e-6)
        assertEquals(1.0, roc.bestYoudenJ, 1e-6)
        val scene = QuantitativeExtensions.buildRocPlotScene(roc)
        assertTrue(scene.primitives.isNotEmpty())
    }

    @Test
    fun iccTwoWay_distinguishesSystematicBiasBetweenAgreementAndConsistency() {
        // Rater 2 always gives exactly +2 higher than Rater 1
        val rows = listOf(
            listOf(1.0, 3.0),
            listOf(2.0, 4.0),
            listOf(3.0, 5.0),
            listOf(4.0, 6.0),
            listOf(5.0, 7.0)
        )
        val res = QuantitativeExtensions.computeIccTwoWay(rows)
        assertNotNull(res)
        res!!
        // Consistency ignores constant rater offset -> 1.0
        assertEquals(1.0, res.icc31Consistency, 1e-6)
        // Agreement penalizes constant rater offset -> < 1.0
        assertTrue(res.icc21Agreement < 0.85)
    }

    @Test
    fun extendedPowerAnalyses_returnSensibleSampleSizes() {
        val anova = QuantitativeExtensions.powerOneWayAnova(effectF = 0.25, groups = 3, alpha = 0.05, targetPower = 0.80)
        assertTrue(anova.sampleSizeN in 120..190)

        val corr = QuantitativeExtensions.powerCorrelationR(effectR = 0.30, alpha = 0.05, targetPower = 0.80)
        assertTrue(corr.sampleSizeN in 75..95)

        val chi = QuantitativeExtensions.powerChiSquare(effectW = 0.30, df = 1, alpha = 0.05, targetPower = 0.80)
        assertTrue(chi.sampleSizeN in 75..100)

        val reg = QuantitativeExtensions.powerRegressionF2(effectF2 = 0.15, predictors = 3, alpha = 0.05, targetPower = 0.80)
        assertTrue(reg.sampleSizeN in 65..95)
    }

    @Test
    fun funnelPlotAndCoefficientPlot_buildNonEmptySvg() {
        val meta = QuantitativeSuiteEngine.runMetaAnalysis(
            listOf(
                MetaStudyInput("S1", 0.3, 0.12),
                MetaStudyInput("S2", 0.5, 0.18),
                MetaStudyInput("S3", 0.4, 0.15)
            )
        )!!
        val funnel = QuantitativeExtensions.buildFunnelPlotScene(meta)
        val funnelSvg = PublicationExportEngine.renderSvg(funnel, FigureColumnPreset.SINGLE_84MM, ScientificPalette.OKABE_ITO)
        assertTrue(funnelSvg.contains("<svg"))

        val tbl = StatisticsStudioEngine.parseTableText("X1,X2,Y\n1,2,6\n2,3,9\n3,5,14\n4,6,17\n5,8,22\n6,9,25")
        val coef = CustomChartSceneBuilder.build(CustomChartType.COEFFICIENT_PLOT, tbl, 0, 2, "Coef", "Src")
        val coefSvg = PublicationExportEngine.renderSvg(coef, FigureColumnPreset.SINGLE_84MM, ScientificPalette.OKABE_ITO)
        assertTrue(coefSvg.contains("<svg"))
    }
}
