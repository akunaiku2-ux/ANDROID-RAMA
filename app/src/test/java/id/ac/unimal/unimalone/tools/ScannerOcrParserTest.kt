/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Ngecek logika ekstraksi ISBN/DOI/teks dari output ScannerOcrParser supaya noise hasil kamera gak ikut nyangkut.
 */

import id.ac.unimal.unimalone.feature.ScannerOcrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScannerOcrParserTest {

    @Test
    fun extractIsbnOrDoi_handlesDoiUrlPlainDoiIsbn13AndIsbn10() {
        assertEquals("10.1016/j.compedu.2024.104999", ScannerOcrParser.extractIsbnOrDoi("https://doi.org/10.1016/j.compedu.2024.104999."))
        assertEquals("10.1038/s41586-020-2649-2", ScannerOcrParser.extractIsbnOrDoi("DOI: 10.1038/s41586-020-2649-2"))
        assertEquals("9780134685991", ScannerOcrParser.extractIsbnOrDoi("978-0-13-468599-1"))
        assertEquals("0134685997", ScannerOcrParser.extractIsbnOrDoi("ISBN 0-13468599-7"))
        assertNull(ScannerOcrParser.extractIsbnOrDoi("tidak ada kode di sini"))
    }

    @Test
    fun normalizeOcrTableText_convertsSpacesTabsAndPipesToCsv() {
        val raw = """
            X1   X2   Y
            4 | 5 | 18
            5	4	20
        """.trimIndent()
        val expected = "X1,X2,Y\n4,5,18\n5,4,20"
        assertEquals(expected, ScannerOcrParser.normalizeOcrTableText(raw))
    }
}
