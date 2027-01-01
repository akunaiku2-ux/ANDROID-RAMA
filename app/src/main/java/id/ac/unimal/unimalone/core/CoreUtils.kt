/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.core

/**
 * Isinya Clock injectable buat ngetes waktu dengan gampang, helper ISO UTC, plus konstanta global biar gak ada magic string nyasar di mana-mana.
 */

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

interface Clock {
    fun nowMillis(): Long
    fun nowUtcIso(): String
}

class SystemClock : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun nowUtcIso(): String = formatUtcIso(nowMillis())
}

fun formatUtcIso(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(millis))
}

/** Reads a picker-supplied stream as UTF-8 text, refusing content larger than [maxBytes].
 * A-08: picked files are untrusted input - never read them unbounded into memory.
 * Throws IllegalArgumentException when the bound is exceeded. */
fun InputStream.readBoundedText(maxBytes: Int): String {
    val buffer = ByteArray(8192)
    val out = ByteArrayOutputStream()
    var total = 0
    while (true) {
        val read = read(buffer)
        if (read == -1) break
        total += read
        if (total > maxBytes) throw IllegalArgumentException("Input exceeds $maxBytes bytes.")
        out.write(buffer, 0, read)
    }
    return out.toString(Charsets.UTF_8.name())
}

fun parseUtcIso(iso: String): Long? {
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd"
    )
    for (pattern in patterns) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val parsed = sdf.parse(iso)
            if (parsed != null) return parsed.time
        } catch (_: Exception) {
            // Try next pattern
        }
    }
    return null
}

/**
 * Memilih datestamp UTC yang lebih baru secara semantik (bukan leksikografis mentah),
 * supaya checkpoint watermark tetap benar walau format OAI menyimpang sedikit
 * (mis. ada milidetik atau hanya tanggal). Fallback terakhir baru perbandingan teks.
 */
fun maxUtcDatestamp(current: String?, candidate: String): String {
    if (current.isNullOrBlank()) return candidate
    val currentMs = parseUtcIso(current)
    val candidateMs = parseUtcIso(candidate)
    return when {
        currentMs != null && candidateMs != null -> if (candidateMs > currentMs) candidate else current
        candidateMs != null -> candidate
        currentMs != null -> current
        else -> maxOf(current, candidate)
    }
}

object AppConstants {
    const val RAMA_OAI_ENDPOINT = "https://rama.unimal.ac.id/cgi/oai2"
    const val RAMA_BASE_URL = "https://rama.unimal.ac.id/"
    const val PORTAL_HTTPS_URL = "https://portal.unimal.ac.id/"
    const val PORTAL_HTTP_URL = "http://portal.unimal.ac.id/"
    const val PORTAL_HOST = "portal.unimal.ac.id"
    const val RAMA_HOST = "rama.unimal.ac.id"

    const val USER_AGENT = "UnimalOne-Android/1.0.0 (Unofficial Academic Companion; OAI-PMH 2.0)"

    const val MAX_OAI_XML_BYTES = 20L * 1024L * 1024L // 20 MiB
    const val MAX_PORTAL_HTML_BYTES = 5L * 1024L * 1024L // 5 MiB
    const val MAX_ATTACHMENT_BYTES = 150L * 1024L * 1024L // 150 MiB
    const val MAX_REDIRECTS = 5

    const val DEFAULT_SYNC_DELAY_MS = 1500L
    const val MIN_SYNC_DELAY_MS = 1000L

    val ALLOWED_UNIMAL_HOSTS = setOf(
        "rama.unimal.ac.id",
        "portal.unimal.ac.id",
        "elearning.unimal.ac.id",
        "library.unimal.ac.id",
        "simail.unimal.ac.id",
        "mail.unimal.ac.id",
        "ukt.unimal.ac.id",
        "pumaba.unimal.ac.id",
        "unimal.ac.id",
        "www.unimal.ac.id"
    )
}
