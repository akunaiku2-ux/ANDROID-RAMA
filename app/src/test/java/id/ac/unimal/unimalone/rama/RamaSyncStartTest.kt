/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Titik mulai resync RAMA (A-11): token resumption hanya untuk INCREMENTAL yang
 * belum kedaluwarsa (margin 60 dtk); jendela fromDatestamp per mode; jalur restart
 * badResumptionToken (token null) konsisten dengan start awal.
 */

import id.ac.unimal.unimalone.core.formatUtcIso
import id.ac.unimal.unimalone.domain.SyncMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RamaSyncStartTest {

    private val nowMs = 1_700_000_000_000L
    private val watermark = "2026-12-01T00:00:00Z"
    private val ninetyDaysAgo = formatUtcIso(nowMs - 90L * 24L * 3600L * 1000L)

    @Test
    fun incrementalKeepsValidTokenAndSkipsFromDatestamp() {
        val start = resolveRamaSyncStart(
            SyncMode.INCREMENTAL, "tok-1", nowMs + 3_600_000L, watermark, nowMs
        )
        assertEquals("tok-1", start.resumptionToken)
        assertNull(start.fromDatestamp)
    }

    @Test
    fun incrementalKeepsTokenWithoutRecordedExpiry() {
        val start = resolveRamaSyncStart(
            SyncMode.INCREMENTAL, "tok-1", null, watermark, nowMs
        )
        assertEquals("tok-1", start.resumptionToken)
        assertNull(start.fromDatestamp)
    }

    @Test
    fun incrementalDropsExpiredTokenAndResumesFromWatermark() {
        val start = resolveRamaSyncStart(
            SyncMode.INCREMENTAL, "tok-1", nowMs - 1_000L, watermark, nowMs
        )
        assertNull(start.resumptionToken)
        assertEquals(watermark, start.fromDatestamp)
    }

    @Test
    fun tokenExpiryMarginIsStrictlyGreaterThanSixtySeconds() {
        val atMargin = resolveRamaSyncStart(
            SyncMode.INCREMENTAL, "tok-1", nowMs + 60_000L, watermark, nowMs
        )
        assertNull(atMargin.resumptionToken)
        assertEquals(watermark, atMargin.fromDatestamp)

        val pastMargin = resolveRamaSyncStart(
            SyncMode.INCREMENTAL, "tok-1", nowMs + 60_001L, watermark, nowMs
        )
        assertEquals("tok-1", pastMargin.resumptionToken)
        assertNull(pastMargin.fromDatestamp)
    }

    @Test
    fun incrementalWithoutWatermarkFallsBackToNinetyDays() {
        val start = resolveRamaSyncStart(
            SyncMode.INCREMENTAL, null, null, null, nowMs
        )
        assertNull(start.resumptionToken)
        assertEquals(ninetyDaysAgo, start.fromDatestamp)
    }

    @Test
    fun quickModeIgnoresTokenAndUsesNinetyDayWindow() {
        val start = resolveRamaSyncStart(
            SyncMode.QUICK_90_DAYS, "tok-1", nowMs + 3_600_000L, watermark, nowMs
        )
        assertNull(start.resumptionToken)
        assertEquals(ninetyDaysAgo, start.fromDatestamp)
    }

    @Test
    fun fullModeStartsFromBeginning() {
        val start = resolveRamaSyncStart(
            SyncMode.FULL, "tok-1", nowMs + 3_600_000L, watermark, nowMs
        )
        assertNull(start.resumptionToken)
        assertNull(start.fromDatestamp)
    }

    @Test
    fun restartAfterBadResumptionMatchesModeWindows() {
        // Jalur badResumptionToken: token dibuang, jendela dihitung ulang per mode.
        assertEquals(
            ninetyDaysAgo,
            resolveRamaSyncStart(SyncMode.QUICK_90_DAYS, null, null, watermark, nowMs).fromDatestamp
        )
        assertEquals(
            watermark,
            resolveRamaSyncStart(SyncMode.INCREMENTAL, null, null, watermark, nowMs).fromDatestamp
        )
        assertEquals(
            ninetyDaysAgo,
            resolveRamaSyncStart(SyncMode.INCREMENTAL, null, null, null, nowMs).fromDatestamp
        )
        assertNull(
            resolveRamaSyncStart(SyncMode.FULL, null, null, watermark, nowMs).fromDatestamp
        )
    }
}
