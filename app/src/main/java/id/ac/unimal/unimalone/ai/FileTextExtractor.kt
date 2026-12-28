/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.ai

/**
 * Ngambil teks dari lampiran file PDF atau dokumen yang di-upload user supaya bisa langsung diumpankan ke sesi tanya-jawab AI tanpa ribet.
 */

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.util.zip.ZipFile

sealed interface AiAttachmentPayload {
    data class PdfBytes(val bytes: ByteArray, val fileName: String) : AiAttachmentPayload
    data class ExtractedText(val text: String, val fileName: String) : AiAttachmentPayload
}

/**
 * Safely extracts document content for Gemini deep reading:
 * - PDFs <= 18 MiB are sent as native inlineData (application/pdf) so Gemini reads layout, tables, and text directly.
 * - DOCX files are extracted via word/document.xml using ZipFile with bounded output size.
 */
object FileTextExtractor {
    private const val MAX_INLINE_PDF_BYTES = 18L * 1024L * 1024L // Stay safely under Gemini 20 MB inlineData cap
    private const val MAX_DOCX_XML_BYTES = 8L * 1024L * 1024L
    private const val MAX_EXTRACTED_CHARS = 40_000

    suspend fun loadForAi(file: File, extension: String): AiAttachmentPayload? = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.isFile) return@withContext null
        when (extension.lowercase()) {
            "pdf" -> {
                if (file.length() in 1..MAX_INLINE_PDF_BYTES) {
                    AiAttachmentPayload.PdfBytes(file.readBytes(), file.name)
                } else {
                    null
                }
            }
            "docx" -> {
                val text = extractDocxText(file)?.trim().orEmpty()
                if (text.isNotEmpty()) AiAttachmentPayload.ExtractedText(text, file.name) else null
            }
            else -> null
        }
    }

    private fun extractDocxText(file: File): String? {
        return try {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("word/document.xml") ?: return null
                if (entry.size > MAX_DOCX_XML_BYTES) return null
                val out = StringBuilder()
                zip.getInputStream(entry).use { input ->
                    val factory = XmlPullParserFactory.newInstance().apply {
                        isNamespaceAware = true
                    }
                    val parser = factory.newPullParser()
                    parser.setInput(input, "UTF-8")
                    var event = parser.eventType
                    var inText = false
                    while (event != XmlPullParser.END_DOCUMENT && out.length < MAX_EXTRACTED_CHARS) {
                        when (event) {
                            XmlPullParser.START_TAG -> {
                                val name = parser.name
                                if (name == "t") inText = true
                                if (name == "tab") out.append('\t')
                                if (name == "br") out.append('\n')
                            }
                            XmlPullParser.TEXT -> {
                                if (inText) out.append(parser.text)
                            }
                            XmlPullParser.END_TAG -> {
                                val name = parser.name
                                if (name == "t") inText = false
                                if (name == "p") out.append("\n")
                            }
                        }
                        event = parser.next()
                    }
                }
                out.toString().replace(Regex("\n{3,}"), "\n\n").trim()
            }
        } catch (_: Exception) {
            null
        }
    }
}
