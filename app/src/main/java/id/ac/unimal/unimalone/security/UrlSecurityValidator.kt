/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.security

/**
 * Satpam URL yang ngecek skema, daftar host resmi, dan arah redirect biar klien HTTP gak ketipu SSRF atau nyasar ke situs mencurigakan.
 */

import id.ac.unimal.unimalone.core.AppConstants
import java.net.InetAddress
import java.net.URI
import java.util.Locale

sealed interface UrlValidationResult {
    data class Allowed(val normalizedUrl: String, val host: String, val isHttps: Boolean) : UrlValidationResult
    data class Blocked(val reason: String, val requiresHttpConsent: Boolean = false) : UrlValidationResult
}

object UrlSecurityValidator {

    fun validateUrl(
        rawUrl: String,
        allowedHosts: Set<String> = AppConstants.ALLOWED_UNIMAL_HOSTS,
        allowPortalHttp: Boolean = false,
        checkDnsLiteralIp: Boolean = true
    ): UrlValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return UrlValidationResult.Blocked("URL kosong")

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return UrlValidationResult.Blocked("Format URL tidak valid")
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return UrlValidationResult.Blocked("Skema URL tidak ada")
        val host = uri.host?.lowercase(Locale.ROOT) ?: return UrlValidationResult.Blocked("Hostname tidak valid")
        val port = uri.port

        if (scheme != "https" && scheme != "http") {
            return UrlValidationResult.Blocked("Skema '$scheme' tidak diizinkan")
        }

        if (isForbiddenHostLiteral(host)) {
            return UrlValidationResult.Blocked("Alamat lokal/privat diblokir")
        }

        if (checkDnsLiteralIp && isIpLiteralPrivateOrLoopback(host)) {
            return UrlValidationResult.Blocked("IP privat/loopback/metadata diblokir")
        }

        val hostAllowed = allowedHosts.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
        if (!hostAllowed) {
            return UrlValidationResult.Blocked("Host '$host' tidak berada dalam daftar izin resmi")
        }

        if (port != -1 && port != 443 && port != 80) {
            return UrlValidationResult.Blocked("Port non-standar ($port) tidak diizinkan")
        }

        if (scheme == "http") {
            if (host == AppConstants.PORTAL_HOST && allowPortalHttp) {
                return UrlValidationResult.Allowed(uri.toASCIIString(), host, isHttps = false)
            }
            if (host == AppConstants.PORTAL_HOST) {
                return UrlValidationResult.Blocked(
                    reason = "Portal HTTP memerlukan persetujuan eksplisit pengguna",
                    requiresHttpConsent = true
                )
            }
            return UrlValidationResult.Blocked("Koneksi HTTP tidak terenkripsi ditolak")
        }

        return UrlValidationResult.Allowed(uri.toASCIIString(), host, isHttps = true)
    }

    /**
     * Kebijakan API publik (R-02): HTTPS-only untuk host publik mana pun, tanpa
     * allowlist kampus. IP privat/loopback & port non-standar tetap ditolak.
     */
    fun validatePublicHttpsUrl(
        rawUrl: String,
        checkDnsLiteralIp: Boolean = true
    ): UrlValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return UrlValidationResult.Blocked("URL kosong")

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return UrlValidationResult.Blocked("Format URL tidak valid")
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return UrlValidationResult.Blocked("Skema URL tidak ada")
        val host = uri.host?.lowercase(Locale.ROOT) ?: return UrlValidationResult.Blocked("Hostname tidak valid")
        val port = uri.port

        if (scheme != "https") {
            return UrlValidationResult.Blocked("Koneksi HTTP tidak terenkripsi ditolak untuk API publik")
        }
        if (isForbiddenHostLiteral(host)) {
            return UrlValidationResult.Blocked("Alamat lokal/privat diblokir")
        }
        if (checkDnsLiteralIp && isIpLiteralPrivateOrLoopback(host)) {
            return UrlValidationResult.Blocked("IP privat/loopback/metadata diblokir")
        }
        if (port != -1 && port != 443) {
            return UrlValidationResult.Blocked("Port non-standar ($port) tidak diizinkan")
        }
        return UrlValidationResult.Allowed(uri.toASCIIString(), host, isHttps = true)
    }

    fun isForbiddenHostLiteral(host: String): Boolean {
        val lower = host.lowercase(Locale.ROOT).trim('[', ']')
        return lower == "localhost" ||
            lower.endsWith(".localhost") ||
            lower.endsWith(".local") ||
            lower == "metadata.google.internal" ||
            lower == "169.254.169.254" ||
            lower == "0.0.0.0" ||
            lower == "::1"
    }

    fun isIpLiteralPrivateOrLoopback(host: String): Boolean {
        val clean = host.trim('[', ']')
        val looksLikeIpv4 = clean.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$"))
        val looksLikeIpv6 = clean.contains(":")
        if (!looksLikeIpv4 && !looksLikeIpv6) return false
        return try {
            val addr = InetAddress.getByName(clean)
            addr.isLoopbackAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isAnyLocalAddress ||
                addr.isMulticastAddress
        } catch (_: Exception) {
            true
        }
    }

    fun sanitizeFileName(rawName: String, fallback: String = "document.pdf"): String {
        val base = rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
            .replace(Regex("\\.{2,}"), ".")
            .trim()
            .trimStart('.')
            .take(120)
        return if (base.isBlank() || base == "." || base == "..") fallback else base
    }

    fun isSafeChildPath(baseDirPath: String, targetPath: String): Boolean {
        return try {
            val baseCanonical = java.io.File(baseDirPath).canonicalPath
            val targetCanonical = java.io.File(targetPath).canonicalPath
            targetCanonical.startsWith(baseCanonical + java.io.File.separator)
        } catch (_: Exception) {
            false
        }
    }
}
