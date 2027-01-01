/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone

/**
 * Gerbang A-08: input dari picker/zip tidak boleh dibaca tanpa batas ke memori,
 * dan ekspor CSV tidak boleh membawa formula spreadsheet dari teks pengguna.
 */

import id.ac.unimal.unimalone.core.readBoundedText
import id.ac.unimal.unimalone.tools.FrameworkMatrixData
import id.ac.unimal.unimalone.tools.FrameworkMatrixRow
import id.ac.unimal.unimalone.tools.QualMixedExtensions
import id.ac.unimal.unimalone.tools.StatisticsStudioEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class InputBoundariesTest {

    @Test
    fun boundedReadAcceptsSmallInput() {
        val text = ByteArrayInputStream("halo dunia".toByteArray(Charsets.UTF_8)).readBoundedText(1024)
        assertEquals("halo dunia", text)
    }

    @Test
    fun boundedReadRejectsOversizeInput() {
        val big = ByteArray(2048) { 'a'.code.toByte() }
        assertThrows(IllegalArgumentException::class.java) {
            ByteArrayInputStream(big).readBoundedText(1024)
        }
    }

    @Test
    fun xlsxEntryBeyondCapYieldsEmptyTable() {
        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
                // 17 MiB of highly compressible content: tiny zip, huge decompressed entry.
                val chunk = ByteArray(1024 * 1024) { 'a'.code.toByte() }
                repeat(17) { zos.write(chunk) }
                zos.closeEntry()
            }
            baos.toByteArray()
        }
        val table = StatisticsStudioEngine.parseXlsxStream(ByteArrayInputStream(zipBytes))
        assertTrue("oversize xlsx entry must not be parsed into a table", table.rows.isEmpty())
    }

    @Test
    fun frameworkCsvNeutralizesFormulaCells() {
        val data = FrameworkMatrixData(
            themes = listOf("Tema"),
            rows = listOf(
                FrameworkMatrixRow(
                    participantId = "=2+5",
                    summariesByTheme = mapOf("Tema" to "  @SUM(A1:A2)")
                )
            )
        )
        val csv = QualMixedExtensions.renderFrameworkMatrixCsv(data)
        assertTrue("leading '=' cell must be quote-guarded: $csv", csv.contains("\"'=2+5\""))
        assertTrue("leading '@' after spaces must be quote-guarded: $csv", csv.contains("\"'  @SUM(A1:A2)\""))
    }

}
