package id.ac.unimal.unimalone.network

import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.security.LogRedactor
import id.ac.unimal.unimalone.security.UrlSecurityValidator
import id.ac.unimal.unimalone.security.UrlValidationResult
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class IsolatedSessionCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val host = url.host.lowercase()
        val now = System.currentTimeMillis()
        val hostList = store.getOrPut(host) { mutableListOf() }
        synchronized(hostList) {
            cookies.forEach { newCookie ->
                if (newCookie.matches(url)) {
                    hostList.removeAll { it.name == newCookie.name && it.path == newCookie.path }
                    if (newCookie.expiresAt > now) {
                        hostList.add(newCookie)
                    }
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val host = url.host.lowercase()
        val now = System.currentTimeMillis()
        val hostList = store[host] ?: return emptyList()
        synchronized(hostList) {
            hostList.removeAll { it.expiresAt <= now }
            return hostList.filter { it.matches(url) && (!it.secure || url.isHttps) }
        }
    }

    fun clearHost(host: String) {
        store.remove(host.lowercase())
    }

    fun hasCookiesForHost(host: String): Boolean {
        val now = System.currentTimeMillis()
        val list = store[host.lowercase()] ?: return false
        synchronized(list) {
            list.removeAll { it.expiresAt <= now }
            return list.isNotEmpty()
        }
    }

    fun clearAll() {
        store.clear()
    }
}

class HttpClientFactory(
    private val allowPortalHttpProvider: () -> Boolean = { false },
    private val onDiagnosticLog: (severity: String, subsystem: String, message: String) -> Unit = { _, _, _ -> }
) {
    val cookieJar = IsolatedSessionCookieJar()

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(55, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .cookieJar(cookieJar)
            .addInterceptor(UserAgentInterceptor())
            .addInterceptor(SecurityPolicyInterceptor(allowPortalHttpProvider, onDiagnosticLog))
            .build()
    }

    fun clearPortalSession() {
        cookieJar.clearAll()
    }
}

private class UserAgentInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request().newBuilder()
            .header("User-Agent", AppConstants.USER_AGENT)
            .build()
        return chain.proceed(req)
    }
}

private class SecurityPolicyInterceptor(
    private val allowPortalHttpProvider: () -> Boolean,
    private val onDiagnosticLog: (String, String, String) -> Unit
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        var redirectCount = 0

        while (true) {
            val urlStr = request.url.toString()
            when (val validation = UrlSecurityValidator.validateUrl(urlStr, allowPortalHttp = allowPortalHttpProvider())) {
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
                response.close()
                if (location.isNullOrBlank()) {
                    throw SecurityPolicyException(AppError.RedirectNotAllowed())
                }
                redirectCount++
                if (redirectCount > AppConstants.MAX_REDIRECTS) {
                    throw SecurityPolicyException(AppError.RedirectNotAllowed("Terlalu banyak pengalihan URL."))
                }
                val resolved = request.url.resolve(location)
                    ?: throw SecurityPolicyException(AppError.RedirectNotAllowed())
                val redirectValidation = UrlSecurityValidator.validateUrl(
                    resolved.toString(),
                    allowPortalHttp = allowPortalHttpProvider()
                )
                if (redirectValidation is UrlValidationResult.Blocked) {
                    onDiagnosticLog("WARN", "NETWORK", LogRedactor.redact("Blocked redirect to host=${resolved.host}"))
                    throw SecurityPolicyException(AppError.RedirectNotAllowed())
                }
                // Never downgrade HTTPS -> HTTP silently
                if (request.url.isHttps && !resolved.isHttps) {
                    throw SecurityPolicyException(AppError.InsecureTransportRequiresConsent())
                }
                request = request.newBuilder().url(resolved).build()
                continue
            }

            return response
        }
    }
}

class SecurityPolicyException(val appError: AppError) : IOException(appError.userMessage)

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
