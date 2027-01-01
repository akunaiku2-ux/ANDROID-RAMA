/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 *
 * Catatan dev: test ini jagain biar api_key di query URL (dipakai beberapa API riset) nggak pernah lolos utuh ke log diagnostik — regresinya dulu pernah lolos karena pola redaktornya belum kenal api_key.
 */
package id.ac.unimal.unimalone.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogRedactorTest {

    @Test
    fun apiKeyQueryParamIsRedacted() {
        val redacted = LogRedactor.redact("GET https://api.openalex.org/works?search=x&api_key=SECRETKEY123&page=1")
        assertFalse(redacted.contains("SECRETKEY123"))
        assertTrue(redacted.contains("[REDACTED]"))
        assertTrue(redacted.contains("page=1"))
    }

    @Test
    fun apiKeyHyphenVariantIsDetectedAsSensitive() {
        assertTrue(LogRedactor.containsSensitiveData("https://example.com/?api-key=abc123"))
        assertTrue(LogRedactor.containsSensitiveData("https://example.com/?apikey=abc123"))
        assertTrue(LogRedactor.containsSensitiveData("https://example.com/?access_token=abc123"))
    }

    @Test
    fun plainTextIsLeftAlone() {
        val text = "RAMA sync completed pages=3 added=10"
        assertFalse(LogRedactor.containsSensitiveData(text))
        assertTrue(LogRedactor.redact(text).contains("pages=3"))
    }
}
