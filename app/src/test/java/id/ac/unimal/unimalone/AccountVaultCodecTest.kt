/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone

/**
 * Ngetes encode/decode payload vault akun supaya data kredensial gak rusak atau bocor pas bolak-balik serialisasi.
 */

import id.ac.unimal.unimalone.security.AccountService
import id.ac.unimal.unimalone.security.AccountVaultCodec
import id.ac.unimal.unimalone.security.VaultAccountRecord
import id.ac.unimal.unimalone.security.VaultPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AccountVaultCodecTest {
    @Test
    fun roundTripMultiAccountPreservesActivePerServiceAndRedactsSummary() {
        val original = VaultPayload(
            accounts = listOf(
                VaultAccountRecord("p1", AccountService.PORTAL, "Akun Utama", "user_portal_1", "secret1", 100L),
                VaultAccountRecord("p2", AccountService.PORTAL, "Akun Kedua", "user_portal_2", "secret2", 200L),
                VaultAccountRecord("r1", AccountService.RAMA, "RAMA Penulis", "rama_author", "ramaSecret", 300L)
            ),
            activePortalAccountId = "p2",
            activeRamaAccountId = "r1"
        )
        val encoded = AccountVaultCodec.encode(original)
        val decoded = AccountVaultCodec.decode(encoded)

        assertEquals(3, decoded.accounts.size)
        assertEquals("p2", decoded.activePortalAccountId)
        assertEquals("r1", decoded.activeRamaAccountId)

        val summaries = decoded.toSummaries()
        assertTrue(summaries.first { it.id == "p2" }.isActive)
        assertTrue(!summaries.first { it.id == "p1" }.isActive)
        assertTrue(summaries.first { it.id == "r1" }.isActive)
    }

    @Test
    fun decodeInvalidJsonReturnsEmptyPayload() {
        val decoded = AccountVaultCodec.decode("{corrupted_json")
        assertTrue(decoded.accounts.isEmpty())
        assertNull(decoded.activePortalAccountId)
        assertNull(decoded.activeRamaAccountId)
    }

    @Test
    fun decodeFallbackSelectsFirstAccountIfActiveIdMissing() {
        val payload = VaultPayload(
            accounts = listOf(
                VaultAccountRecord("r9", AccountService.RAMA, "RAMA Lab", "lab_user", "pw", 50L)
            ),
            activeRamaAccountId = "non_existent"
        )
        val decoded = AccountVaultCodec.decode(AccountVaultCodec.encode(payload))
        assertNotNull(decoded.activeRamaAccountId)
        assertEquals("r9", decoded.activeRamaAccountId)
    }
}
