/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Nerjemahin kode hex setSpec OAI-PMH bawaan EPrints jadi label yang masuk akal, biar gak tampil deretan angka acak di layar filter.
 */

import id.ac.unimal.unimalone.domain.RamaStatus

object SetSpecDecoder {

    private val hexSegmentRegex = Regex("^[0-9a-fA-F]+$")

    fun decode(rawSetSpec: String): String {
        val trimmed = rawSetSpec.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.equals("driver", ignoreCase = true)) return "driver"

        val segments = trimmed.split(":")
        val decodedSegments = segments.map { seg ->
            if (seg.equals("driver", ignoreCase = true)) {
                "driver"
            } else if (seg.length >= 2 && seg.length % 2 == 0 && hexSegmentRegex.matches(seg)) {
                tryDecodeHexUtf8(seg) ?: seg
            } else {
                seg
            }
        }
        return decodedSegments.joinToString(":")
    }

    fun extractStatus(rawSetSpecs: List<String>): RamaStatus {
        for (raw in rawSetSpecs) {
            val decoded = decode(raw).lowercase()
            when {
                decoded == "status=pub" || decoded.endsWith(":status=pub") -> return RamaStatus.PUBLISHED
                decoded == "status=unpub" || decoded.endsWith(":status=unpub") -> return RamaStatus.UNPUBLISHED
                decoded == "status=submitted" || decoded.endsWith(":status=submitted") -> return RamaStatus.SUBMITTED
                decoded == "status=inpress" || decoded.endsWith(":status=inpress") -> return RamaStatus.IN_PRESS
            }
        }
        return RamaStatus.UNKNOWN
    }

    fun extractSubjects(rawSetSpecs: List<String>): List<String> {
        val out = mutableListOf<String>()
        for (raw in rawSetSpecs) {
            val decoded = decode(raw)
            if (decoded.startsWith("subjects=", ignoreCase = true)) {
                val value = decoded.substringAfter("=").trim()
                if (value.isNotEmpty()) out.add(value)
            }
        }
        return out
    }

    private fun tryDecodeHexUtf8(hex: String): String? {
        return try {
            val bytes = ByteArray(hex.length / 2)
            for (i in bytes.indices) {
                val hi = Character.digit(hex[i * 2], 16)
                val lo = Character.digit(hex[i * 2 + 1], 16)
                if (hi < 0 || lo < 0) return null
                bytes[i] = ((hi shl 4) + lo).toByte()
            }
            val text = String(bytes, Charsets.UTF_8)
            // Reject control characters that indicate non-text hex
            if (text.any { it.code < 0x20 && it != '\n' && it != '\r' && it != '\t' }) {
                null
            } else {
                text
            }
        } catch (_: Exception) {
            null
        }
    }
}
