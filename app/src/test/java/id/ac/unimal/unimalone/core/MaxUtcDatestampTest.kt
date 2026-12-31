/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 *
 * Catatan dev: watermark checkpoint RAMA sekarang dipilih secara semantik lewat parse UTC, bukan banding teks mentah — test ini jagain kasus milidetik dan tanggal polos yang dulu bisa bikin urutan checkpoint kebalik.
 */
package id.ac.unimal.unimalone.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MaxUtcDatestampTest {

    @Test
    fun nullCurrentTakesCandidate() {
        assertEquals("2026-01-01T00:00:00Z", maxUtcDatestamp(null, "2026-01-01T00:00:00Z"))
        assertEquals("2026-01-01T00:00:00Z", maxUtcDatestamp("", "2026-01-01T00:00:00Z"))
    }

    @Test
    fun laterInstantWinsRegardlessOfMillisSuffix() {
        val current = "2026-01-02T00:00:00Z"
        val candidate = "2026-01-01T23:59:59.999Z"
        assertEquals(current, maxUtcDatestamp(current, candidate))
    }

    @Test
    fun laterCandidateWins() {
        assertEquals(
            "2026-01-03T00:00:00.500Z",
            maxUtcDatestamp("2026-01-02T00:00:00Z", "2026-01-03T00:00:00.500Z")
        )
    }

    @Test
    fun dateOnlyCandidateComparesByInstant() {
        assertEquals("2026-01-05", maxUtcDatestamp("2026-01-04T12:00:00Z", "2026-01-05"))
    }
}
