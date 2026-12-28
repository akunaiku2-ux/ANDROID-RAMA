/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Tambahan kasus tepi buat web index dan error handling RAMA biar kegagalan jaringan atau embargo kebaca jelas oleh user.
 */

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RamaWebIndexP1Test {

    @Test
    fun paginateRecords_slicesPagesAndSetsHasMoreAccurately() {
        val html = (1..30).joinToString("\n") { i ->
            val id = 1000 + i
            """<p class="ep_view_citation">Penulis $i (2025) <a href="https://rama.unimal.ac.id/$id/">Judul Skripsi Nomor $i Tentang Teknologi</a>. S1 thesis.</p>"""
        }
        val parsed = RamaWebIndexClient.parseEprintEntries(html, "Teknik Informatika", 2025)
        assertEquals(30, parsed.size)

        val page0 = RamaWebIndexClient.paginateRecords(parsed, page = 0, pageSize = 12)
        assertEquals(12, page0.records.size)
        assertEquals(30, page0.totalAvailable)
        assertTrue(page0.hasMore)

        val page2 = RamaWebIndexClient.paginateRecords(parsed, page = 2, pageSize = 12)
        assertEquals(6, page2.records.size)
        assertFalse(page2.hasMore)
    }

    @Test
    fun detectSelectorMismatch_flagsChangedEprintsMarkup() {
        val brokenHtml = """
            <html><body>
              <div class="ep_view_page">
                <a href="/about">About</a>
                <a href="/help">Help</a>
                <a href="/policies">Policies</a>
                <article data-eprint="new-markup-format">Changed layout on rama.unimal.ac.id</article>
              </div>
              ${" ".repeat(350)}
            </body></html>
        """.trimIndent()
        assertTrue(RamaWebIndexClient.detectSelectorMismatch(brokenHtml, parsedCount = 0))
        assertFalse(RamaWebIndexClient.detectSelectorMismatch(brokenHtml, parsedCount = 5))
    }

    @Test
    fun classifyAuthErrorMessage_distinguishesEmbargoLoginRedirectAndHttpReject() {
        val embargo = AttachmentDownloadManager.classifyAuthErrorMessage(
            AttachmentDownloadManager.AuthFailureReason.EMBARGO_OR_ADMIN, 403, true
        )
        assertTrue(embargo.contains("embargo", ignoreCase = true))

        val redirect = AttachmentDownloadManager.classifyAuthErrorMessage(
            AttachmentDownloadManager.AuthFailureReason.UNEXPECTED_LOGIN_REDIRECT, 200, false
        )
        assertTrue(redirect.contains("login HTML", ignoreCase = true))

        val rejected = AttachmentDownloadManager.classifyAuthErrorMessage(
            AttachmentDownloadManager.AuthFailureReason.REJECTED_HTTP, 401, true
        )
        assertTrue(rejected.contains("401"))
    }

    @Test
    fun verifyFileSignature_supportsPdfDocxDocJpgAndPng() {
        val tmpDir = kotlin.io.path.createTempDirectory("sig_test").toFile()
        try {
            val pdf = File(tmpDir, "a.pdf").apply { writeBytes(byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x2D)) }
            val htmlFakePdf = File(tmpDir, "fake.pdf").apply { writeText("<!DOCTYPE html><html>Login</html>") }
            val jpg = File(tmpDir, "cover.jpg").apply { writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())) }
            val png = File(tmpDir, "cover.png").apply { writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D)) }
            val doc = File(tmpDir, "old.doc").apply { writeBytes(byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte())) }
            val docx = File(tmpDir, "new.docx").apply { writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04)) }

            assertTrue(AttachmentDownloadManager.verifyFileSignature(pdf, "pdf"))
            assertFalse(AttachmentDownloadManager.verifyFileSignature(htmlFakePdf, "pdf"))
            assertTrue(AttachmentDownloadManager.verifyFileSignature(jpg, "jpg"))
            assertTrue(AttachmentDownloadManager.verifyFileSignature(png, "png"))
            assertTrue(AttachmentDownloadManager.verifyFileSignature(doc, "doc"))
            assertTrue(AttachmentDownloadManager.verifyFileSignature(docx, "docx"))
        } finally {
            tmpDir.deleteRecursively()
        }
    }
}
