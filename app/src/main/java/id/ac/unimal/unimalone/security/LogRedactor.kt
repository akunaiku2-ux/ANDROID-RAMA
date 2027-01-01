/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.security

/**
 * Penyaring regex buat nyensor password, token, cookie, NIM, email, dan HTML gede sebelum masuk log diagnostik supaya privasi gak ketumpahan.
 */

import java.util.UUID

object LogRedactor {
    private val passwordPattern = Regex("(?i)(password|passwd|pwd|secret|token|csrf|cookie|authorization|bearer|api[_\\-]?key|access[_\\-]?token)\\s*[:=]\\s*['\"]?[^\\s,;&'\"]+['\"]?")
    private val nimPattern = Regex("(?i)\\bnim\\s*[:\\-]?\\s*\\d{7,15}\\b")
    private val longDigitPattern = Regex("\\b\\d{9,15}\\b")
    private val emailPattern = Regex("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}")
    private val querySecretPattern = Regex("([?&](?:token|key|api[_\\-]?key|access[_\\-]?token|password|pwd|auth|sid|session|csrf)=)[^&\\s]+", RegexOption.IGNORE_CASE)
    private val htmlTagPattern = Regex("(?is)<html.*?>.*?</html>")

    fun redact(input: String): String {
        var result = input
        result = htmlTagPattern.replace(result, "[REDACTED_HTML]")
        result = passwordPattern.replace(result) { match ->
            val key = match.groupValues.getOrElse(1) { "secret" }
            "$key=[REDACTED]"
        }
        result = querySecretPattern.replace(result) { match ->
            "${match.groupValues[1]}[REDACTED]"
        }
        result = nimPattern.replace(result, "NIM:[REDACTED]")
        result = longDigitPattern.replace(result, "[REDACTED_ID]")
        result = emailPattern.replace(result, "[REDACTED_EMAIL]")
        return result.take(1000)
    }

    fun containsSensitiveData(input: String): Boolean {
        return passwordPattern.containsMatchIn(input) ||
            querySecretPattern.containsMatchIn(input) ||
            nimPattern.containsMatchIn(input) ||
            longDigitPattern.containsMatchIn(input) ||
            emailPattern.containsMatchIn(input)
    }

    fun newCorrelationId(): String = UUID.randomUUID().toString().take(8)
}
