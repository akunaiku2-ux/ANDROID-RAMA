/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.network

/**
 * Pabrik OkHttpClient lengkap sama cookie jar terisolasi, batas ukuran respons biar anti-OOM, dan interceptor keamanan host/redirect yang ketat.
 */

import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.security.LogRedactor
import id.ac.unimal.unimalone.security.UrlSecurityValidator
import id.ac.unimal.unimalone.security.UrlValidationResult
import okhttp3.Cache
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class IsolatedSessionCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    private fun domainMatchesHost(cookieDomain: String, host: String): Boolean {
        val d = cookieDomain.lowercase().trimStart('.')
        val h = host.lowercase()
        return h == d || h.endsWith(".$d")
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val now = System.currentTimeMillis()
        cookies.forEach { newCookie ->
            if (!newCookie.matches(url)) return@forEach
            val domainKey = newCookie.domain.lowercase().trimStart('.').ifBlank { url.host.lowercase() }
            val domainList = store.getOrPut(domainKey) { mutableListOf() }
            synchronized(domainList) {
                domainList.removeAll { it.name == newCookie.name && it.path == newCookie.path && it.domain == newCookie.domain }
                if (newCookie.expiresAt > now) {
                    domainList.add(newCookie)
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val host = url.host.lowercase()
        val now = System.currentTimeMillis()
        val result = mutableListOf<Cookie>()
        store.entries.forEach { (domainKey, list) ->
            if (domainMatchesHost(domainKey, host)) {
                synchronized(list) {
                    list.removeAll { it.expiresAt <= now }
                    list.forEach { cookie ->
                        if (cookie.matches(url) && (!cookie.secure || url.isHttps)) {
                            result.add(cookie)
                        }
                    }
                }
            }
        }
        return result
    }

    fun clearHost(host: String) {
        val target = host.lowercase()
        val keysToRemove = store.keys.filter { domainKey ->
            domainKey == target || target.endsWith(".$domainKey") || domainKey.endsWith(".$target")
        }
        keysToRemove.forEach { key ->
            val list = store[key] ?: return@forEach
            synchronized(list) {
                list.removeAll { domainMatchesHost(it.domain, target) || it.domain.equals(target, ignoreCase = true) }
                if (list.isEmpty()) store.remove(key)
            }
        }
    }

    fun hasCookiesForHost(host: String): Boolean {
        val target = host.lowercase()
        val now = System.currentTimeMillis()
        return store.entries.any { (domainKey, list) ->
            if (!domainMatchesHost(domainKey, target)) return@any false
            synchronized(list) {
                list.removeAll { it.expiresAt <= now }
                list.isNotEmpty()
            }
        }
    }

    fun clearAll() {
        store.clear()
    }
}

class HttpClientFactory(
    private val allowPortalHttpProvider: () -> Boolean = { false },
    private val onDiagnosticLog: (severity: String, subsystem: String, message: String) -> Unit = { _, _, _ -> },
    httpCacheDir: File? = null
) {
    val cookieJar = IsolatedSessionCookieJar()

    // A-10: lazy agar konstruksi factory (Application.onCreate, main thread) tidak
    // melakukan disk IO; direktori cache dibuat saat client pertama dibangun.
    private val httpCache: Cache? by lazy {
        httpCacheDir?.let { dir ->
            runCatching {
                if (!dir.exists()) dir.mkdirs()
                Cache(dir, HTTP_CACHE_SIZE_BYTES)
            }.getOrNull()
        }
    }

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(55, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .cookieJar(cookieJar)
            .apply { httpCache?.let { cache(it) } }
            .addInterceptor(UserAgentInterceptor())
            .addInterceptor(SecurityPolicyInterceptor(allowPortalHttpProvider, onDiagnosticLog))
            .build()
    }

    /**
     * R-02: satu-satunya jalur pembuatan klien untuk API publik (OpenAlex, Crossref,
     * WorldBank, RSS, dst). Cookie-free & tanpa cache HTTP; HTTPS-only lewat
     * [HttpPolicy.PUBLIC_HTTPS] pada interceptor yang sama dengan klien kampus.
     * Timeout dalam detik; callTimeoutSec null = tanpa batas panggilan (perilaku lama klien alat).
     */
    fun createPublicHttpsClient(
        connectTimeoutSec: Long = 20L,
        readTimeoutSec: Long = 35L,
        callTimeoutSec: Long? = 55L,
        userAgent: String? = null,
        acceptHeader: String? = null
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(
                SecurityPolicyInterceptor(allowPortalHttpProvider, onDiagnosticLog, HttpPolicy.PUBLIC_HTTPS)
            )
        if (callTimeoutSec != null) builder.callTimeout(callTimeoutSec, TimeUnit.SECONDS)
        if (userAgent != null || acceptHeader != null) {
            builder.addInterceptor { chain ->
                val req = chain.request().newBuilder().apply {
                    userAgent?.let { header("User-Agent", it) }
                    acceptHeader?.let { header("Accept", it) }
                }.build()
                chain.proceed(req)
            }
        }
        return builder.build()
    }

    /**
     * R-02: reset sesi Portal saja (ganti/hapus akun portal) tanpa membunuh sesi
     * RAMA. Cache HTTP tetap dievakuasi penuh agar halaman portal akun lama tidak
     * tersaji ke akun baru; cookies RAMA (host terpisah) tidak tersentuh.
     */
    fun clearPortalSession() {
        cookieJar.clearHost(AppConstants.PORTAL_HOST)
        runCatching { httpCache?.evictAll() }
    }

    companion object {
        private const val HTTP_CACHE_SIZE_BYTES = 10L * 1024L * 1024L // 10 MB
    }
}

internal class UserAgentInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request().newBuilder()
            .header("User-Agent", AppConstants.USER_AGENT)
            .build()
        return chain.proceed(req)
    }
}

/**
 * Mode kebijakan interceptor jaringan bersama (R-02): CAMPUS = allowlist host
 * Unimal (+ consent HTTP khusus Portal); PUBLIC_HTTPS = HTTPS-only untuk API
 * publik mana pun (tanpa allowlist, tetap tanpa IP privat/port aneh).
 * Batas redirect, strip rahasia lintas-host, dan larangan downgrade berlaku di keduanya.
 */
internal enum class HttpPolicy {
    CAMPUS,
    PUBLIC_HTTPS
}

internal class SecurityPolicyInterceptor(
    private val allowPortalHttpProvider: () -> Boolean,
    private val onDiagnosticLog: (String, String, String) -> Unit,
    private val policy: HttpPolicy = HttpPolicy.CAMPUS
) : Interceptor {

    private fun validateForPolicy(url: String): UrlValidationResult = when (policy) {
        HttpPolicy.CAMPUS -> UrlSecurityValidator.validateUrl(
            url, allowPortalHttp = allowPortalHttpProvider()
        )
        HttpPolicy.PUBLIC_HTTPS -> UrlSecurityValidator.validatePublicHttpsUrl(url)
    }
    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        var redirectCount = 0

        while (true) {
            val urlStr = request.url.toString()
            when (val validation = validateForPolicy(urlStr)) {
                is UrlValidationResult.Blocked -> {
                    onDiagnosticLog("WARN", "NETWORK", LogRedactor.redact("Blocked URL host=${request.url.host} reason=${validation.reason}"))
                    throw SecurityPolicyException(
                        if (validation.requiresHttpConsent) {
                            AppError.InsecureTransportRequiresConsent()
                        } else {
                            AppError.HostNotAllowed(request.url.host)
                        }
                    )
                }
                is UrlValidationResult.Allowed -> Unit
            }

            val response = chain.proceed(request)
            if (response.code in listOf(301, 302, 303, 307, 308)) {
                val location = response.header("Location")
                val statusCode = response.code
                response.close()
                if (location.isNullOrBlank()) {
                    throw SecurityPolicyException(AppError.RedirectNotAllowed())
                }
                redirectCount++
                if (redirectCount > AppConstants.MAX_REDIRECTS) {
                    throw SecurityPolicyException(AppError.RedirectNotAllowed("Terlalu banyak pengalihan URL."))
                }
                val resolvedRaw = request.url.resolve(location)
                    ?: throw SecurityPolicyException(AppError.RedirectNotAllowed())
                // Secrets in the query (e.g. api_key for APIs that require it) must never
                // leak to a different host on redirect.
                val resolved = if (resolvedRaw.host.equals(request.url.host, ignoreCase = true)) {
                    resolvedRaw
                } else {
                    resolvedRaw.newBuilder().apply {
                        listOf("api_key", "apikey", "api-key", "token", "access_token", "access-token")
                            .forEach { removeAllQueryParameters(it) }
                    }.build()
                }
                val redirectValidation = validateForPolicy(resolved.toString())
                if (redirectValidation is UrlValidationResult.Blocked) {
                    onDiagnosticLog("WARN", "NETWORK", LogRedactor.redact("Blocked redirect to host=${resolved.host}"))
                    throw SecurityPolicyException(AppError.RedirectNotAllowed())
                }
                // Never downgrade HTTPS -> HTTP silently
                if (request.url.isHttps && !resolved.isHttps) {
                    throw SecurityPolicyException(AppError.InsecureTransportRequiresConsent())
                }
                val previousMethod = request.method
                val shouldSwitchToGet = (statusCode == 303 && previousMethod != "HEAD") ||
                    ((statusCode == 301 || statusCode == 302) && previousMethod == "POST")
                val nextBuilder = request.newBuilder().url(resolved)
                if (shouldSwitchToGet) {
                    nextBuilder
                        .method("GET", null)
                        .removeHeader("Content-Type")
                        .removeHeader("Content-Length")
                        .removeHeader("Content-Encoding")
                        .removeHeader("Transfer-Encoding")
                }
                request = nextBuilder.build()
                continue
            }

            return response
        }
    }
}

class SecurityPolicyException(val appError: AppError) : IOException(appError.userMessage)

fun ResponseBody.readBoundedUtf8(maxBytes: Long): String =
    readBoundedBytes(this, maxBytes).toString(Charsets.UTF_8)

fun readBoundedBytes(body: ResponseBody, maxBytes: Long): ByteArray {
    val contentLength = body.contentLength()
    if (contentLength > maxBytes) {
        throw SecurityPolicyException(AppError.ResponseTooLarge(maxBytes))
    }
    return body.byteStream().use { input ->
        readBoundedStream(input, maxBytes)
    }
}

fun readBoundedStream(input: InputStream, maxBytes: Long): ByteArray {
    val buffer = ByteArray(16 * 1024)
    val out = java.io.ByteArrayOutputStream()
    var total = 0L
    while (true) {
        val read = input.read(buffer)
        if (read == -1) break
        total += read
        if (total > maxBytes) {
            throw SecurityPolicyException(AppError.ResponseTooLarge(maxBytes))
        }
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}
