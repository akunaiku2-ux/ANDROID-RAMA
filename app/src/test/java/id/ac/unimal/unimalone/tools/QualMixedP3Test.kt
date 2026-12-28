/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Ngetes fitur kualitatif & mixed methods lanjutan (saturasi, multi-koder, triangulasi) pakai data hitung eksplisit biar hasilnya valid.
 */

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class QualMixedP3Test {

    @Test
    fun ordinalKrippendorffAlpha_handlesPerfectAndMissingData() {
        val perfect = listOf(
            listOf(1.0, 1.0, 1.0),
            listOf(2.0, 2.0, 2.0),
            listOf(3.0, 3.0, 3.0),
            listOf(4.0, 4.0, 4.0)
        )
        assertEquals(1.0, QualMixedExtensions.computeOrdinalKrippendorffAlpha(perfect)!!, 1e-6)

        val partial = listOf(
            listOf(1.0, 1.0, 2.0),
            listOf(2.0, 2.0, null),
            listOf(3.0, 4.0, 4.0),
            listOf(5.0, 5.0, 5.0)
        )
        val alpha = QualMixedExtensions.computeOrdinalKrippendorffAlpha(partial)
        assertNotNull(alpha)
        assertTrue(alpha!! in 0.5..1.0)
    }

    @Test
    fun frameworkMatrix_andCsvExport_workCorrectly() {
        val docs = listOf(
            CodedDocument("P01", "", listOf(CodingSpan(0, 5, "Biaya", "Terlalu mahal, kata \"warga\""))),
            CodedDocument("P02", "", listOf(CodingSpan(0, 5, "Akses", "Jauh dari kota")))
        )
        val fm = QualMixedExtensions.buildFrameworkMatrix(docs)
        assertEquals(listOf("Akses", "Biaya"), fm.themes)
        assertEquals(2, fm.rows.size)
        val csv = QualMixedExtensions.renderFrameworkMatrixCsv(fm)
        assertTrue(csv.contains("\"\"warga\"\""))
    }

    @Test
    fun participantAliasAndAnonymizer_replacesLongestFirst() {
        assertEquals("P04", QualMixedExtensions.nextParticipantAlias(listOf("P01", "P03")))
        val anonymized = QualMixedExtensions.anonymizeTranscript(
            "Saya bicara dengan Budi Santoso dan budi kemarin.",
            mapOf("Budi" to "P02", "Budi Santoso" to "P01")
        )
        assertEquals("Saya bicara dengan P01 dan P02 kemarin.", anonymized)
    }

    @Test
    fun triangulationAndPortraitAndCooccurrence_generateValidOutputs() {
        val tri = listOf(
            TriangulationRow("K1", "W1", "O1", "D1", "Konvergen"),
            TriangulationRow("K2", "W2", "", "D2", "Divergen")
        )
        val sum = QualMixedExtensions.summarizeTriangulation(tri)
        assertTrue(sum.contains("Lengkap 3 sumber: 1"))
        assertTrue(sum.contains("Divergen: 1"))

        val portrait = QualMixedExtensions.buildDocumentPortraitScene("Strip", listOf("A", "B", "A", "C"))
        assertTrue(PublicationExportEngine.renderSvg(portrait, FigureColumnPreset.SINGLE_84MM, ScientificPalette.OKABE_ITO).contains("<svg"))

        val docs = listOf(
            CodedDocument("P01", "", listOf(CodingSpan(0, 1, "A", "x"), CodingSpan(0, 1, "B", "y"))),
            CodedDocument("P02", "", listOf(CodingSpan(0, 1, "A", "z")))
        )
        val co = QualMixedExtensions.buildCodeCooccurrenceScene(docs)
        assertTrue(PublicationExportEngine.renderSvg(co, FigureColumnPreset.SINGLE_84MM, ScientificPalette.OKABE_ITO).contains("<svg"))
    }

    @Test
    fun qualitizingAndNarrative_categorizeProperly() {
        val q = QualMixedExtensions.qualitizeNumericScores(listOf("A", "B", "C"), listOf(1.5, 3.0, 4.2))
        assertEquals(1, q["Rendah (< 2.5)"]?.size)
        assertEquals(1, q["Sedang (2.5–3.5)"]?.size)
        assertEquals(1, q["Tinggi (> 3.5)"]?.size)

        val rows = listOf(
            JointDisplayRow("Adopsi", "β=0.4", "Cepat", "Sejalan", "Konvergen"),
            JointDisplayRow("Kepercayaan", "r=0.05", "Ragu", "Berbeda", "Divergen")
        )
        val nar = QualMixedExtensions.generateIntegrationNarrative(rows, MixedMethodsDesign.CONVERGENT)
        assertTrue(nar.contains("1 konvergen"))
        assertTrue(nar.contains("1 divergen"))
    }

    @Test
    fun jointDisplayExporters_andMmatTrafficLight_produceValidArtifacts() {
        val rows = listOf(JointDisplayRow("Akses", "Mean=4.1", "\"Mudah\"", "Konvergen", "Konvergen"))
        val html = QualMixedExtensions.exportJointDisplayHtml(rows)
        assertTrue(html.contains("<table") && html.contains("Akses"))

        val scene = QualMixedExtensions.buildJointDisplayScene(rows)
        assertTrue(PublicationExportEngine.renderSvg(scene, FigureColumnPreset.DOUBLE_174MM, ScientificPalette.JOURNAL_CRISP).contains("<svg"))

        val baos = ByteArrayOutputStream()
        QualMixedExtensions.exportJointDisplayXlsx(rows, baos)
        val entries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            var e = zis.nextEntry
            while (e != null) { entries.add(e.name); e = zis.nextEntry }
        }
        assertTrue(entries.contains("xl/worksheets/sheet1.xml"))
        assertTrue(entries.contains("[Content_Types].xml"))

        val mmat = QualMixedExtensions.buildMmatTrafficLightScene(mapOf("5.1" to true, "5.2" to true, "5.4" to false))
        assertTrue(PublicationExportEngine.renderSvg(mmat, FigureColumnPreset.SINGLE_84MM, ScientificPalette.JOURNAL_CRISP).contains("<svg"))
    }
}
