/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.network

/**
 * Gerbang instalasi jaringan (A-11): host di luar allowlist tidak pernah diteruskan,
 * rantai redirect dibatasi, rahasia query tidak bocor lintas host, dan HTTPS tidak
 * pernah diturunkan diam-diam ke HTTP.
 */

import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.core.AppError
import okhttp3.Call
import okhttp3.Connection
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit

class HttpClientFactoryTest {

    private class FakeChain(initial: Request, responses: List<Response>) : Interceptor.Chain {
        private val queue = ArrayDeque(responses)
        private var current: Request = initial
        val requests = mutableListOf<Request>()

        override fun request(): Request = current

        override fun proceed(request: Request): Response {
            requests += request
            current = request
            return queue.removeFirst()
        }

        override fun connection(): Connection? = null
        override fun call(): Call = throw UnsupportedOperationException("not used in tests")
        override fun connectTimeoutMillis(): Int = 1_000
        override fun readTimeoutMillis(): Int = 1_000
        override fun writeTimeoutMillis(): Int = 1_000
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }

    private fun request(url: String, method: String = "GET"): Request =
        Request.Builder().url(url).method(method, null).build()

    private fun canned(req: Request, code: Int, location: String? = null): Response =
        Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("Canned")
            // Body wajib ada: interceptor memanggil response.close() pada redirect,
            // dan OkHttp melempar IllegalStateException untuk response tanpa body.
            .body("".toResponseBody(null))
            .apply { if (location != null) header("Location", location) }
            .build()

    private fun interceptor(allowHttp: Boolean = false) =
        SecurityPolicyInterceptor({ allowHttp }, { _, _, _ -> })

    private fun expectBlocked(block: () -> Unit): AppError {
        try {
            block()
        } catch (e: SecurityPolicyException) {
            return e.appError
        }
        fail("Expected SecurityPolicyException")
        throw AssertionError("unreachable")
    }

    @Test
    fun blockedHostNeverProceeds() {
        val req = request("https://evil.example.com/secret")
        val chain = FakeChain(req, listOf(canned(req, 200)))
        val err = expectBlocked { interceptor().intercept(chain) }
        assertTrue(err is AppError.HostNotAllowed)
        assertTrue("blocked host must never reach the network", chain.requests.isEmpty())
    }

    @Test
    fun redirectLoopExceedsLimit() {
        val req = request("https://rama.unimal.ac.id/loop")
        val responses = List(10) { canned(req, 302, "/loop") }
        val chain = FakeChain(req, responses)
        val err = expectBlocked { interceptor().intercept(chain) }
        assertTrue(err is AppError.RedirectNotAllowed)
        assertEquals(AppConstants.MAX_REDIRECTS + 1, chain.requests.size)
    }

    @Test
    fun crossHostRedirectStripsSecretQueryParams() {
        val req = request("https://rama.unimal.ac.id/a?api_key=secret&ok=1")
        val chain = FakeChain(
            req,
            listOf(
                canned(req, 302, "https://unimal.ac.id/b?api_key=secret&ok=2"),
                canned(req, 200)
            )
        )
        val response = interceptor().intercept(chain)
        assertEquals(200, response.code)
        assertEquals(2, chain.requests.size)
        val second = chain.requests[1]
        assertEquals("unimal.ac.id", second.url.host)
        assertNull("api_key must not leak cross-host", second.url.queryParameter("api_key"))
        assertEquals("2", second.url.queryParameter("ok"))
    }

    @Test
    fun sameHostRedirectKeepsQueryParams() {
        val req = request("https://rama.unimal.ac.id/a?api_key=x")
        val chain = FakeChain(req, listOf(canned(req, 302, "/b?api_key=x"), canned(req, 200)))
        interceptor().intercept(chain)
        assertEquals("x", chain.requests[1].url.queryParameter("api_key"))
    }

    @Test
    fun httpsDowngradeBlockedEvenWhenHttpAllowed() {
        // Portal host: validator mengizinkan HTTP dengan consent, jadi cabang
        // downgrade HTTPS->HTTP di interceptor yang harus menolak.
        val req = request("https://${AppConstants.PORTAL_HOST}/a")
        val chain = FakeChain(req, listOf(canned(req, 302, "http://${AppConstants.PORTAL_HOST}/b")))
        val err = expectBlocked { interceptor(allowHttp = true).intercept(chain) }
        assertTrue(err is AppError.InsecureTransportRequiresConsent)
    }

    @Test
    fun httpRedirectToNonPortalHostBlockedAsRedirect() {
        val req = request("https://rama.unimal.ac.id/a")
        val chain = FakeChain(req, listOf(canned(req, 302, "http://rama.unimal.ac.id/b")))
        val err = expectBlocked { interceptor(allowHttp = true).intercept(chain) }
        assertTrue(err is AppError.RedirectNotAllowed)
    }

    @Test
    fun userAgentInterceptorStampsHeader() {
        val req = request("https://rama.unimal.ac.id/a")
        val chain = FakeChain(req, listOf(canned(req, 200)))
        UserAgentInterceptor().intercept(chain)
        assertEquals(AppConstants.USER_AGENT, chain.requests.single().header("User-Agent"))
    }

    @Test
    fun boundedStreamRejectsOversize() {
        val oversize = ByteArray(2 * 1024 * 1024) { 'a'.code.toByte() }
        val err = expectBlocked {
            ByteArrayInputStream(oversize).use { readBoundedStream(it, 1024 * 1024L) }
        }
        assertTrue(err is AppError.ResponseTooLarge)
    }

    // ---- Kebijakan publik (R-02): HTTPS-only, tanpa allowlist kampus ----

    private fun publicInterceptor() =
        SecurityPolicyInterceptor({ false }, { _, _, _ -> }, HttpPolicy.PUBLIC_HTTPS)

    @Test
    fun publicHttpsAllowedToAnyPublicHost() {
        val req = request("https://api.openalex.org/works?search=skripsi")
        val chain = FakeChain(req, listOf(canned(req, 200)))
        val response = publicInterceptor().intercept(chain)
        assertEquals(200, response.code)
        assertEquals(1, chain.requests.size)
    }

    @Test
    fun publicHttpBlockedBeforeProceed() {
        val req = request("http://api.openalex.org/works")
        val chain = FakeChain(req, listOf(canned(req, 200)))
        val err = expectBlocked { publicInterceptor().intercept(chain) }
        assertTrue(err is AppError.HostNotAllowed)
        assertTrue(chain.requests.isEmpty())
    }

    @Test
    fun publicPrivateIpBlocked() {
        val req = request("https://127.0.0.1/admin")
        val chain = FakeChain(req, listOf(canned(req, 200)))
        val err = expectBlocked { publicInterceptor().intercept(chain) }
        assertTrue(err is AppError.HostNotAllowed)
        assertTrue(chain.requests.isEmpty())
    }

    @Test
    fun publicNonStandardPortBlocked() {
        val req = request("https://api.openalex.org:8443/works")
        val chain = FakeChain(req, listOf(canned(req, 200)))
        val err = expectBlocked { publicInterceptor().intercept(chain) }
        assertTrue(err is AppError.HostNotAllowed)
        assertTrue(chain.requests.isEmpty())
    }

    @Test
    fun publicRedirectDowngradeBlocked() {
        val req = request("https://api.openalex.org/a")
        val chain = FakeChain(req, listOf(canned(req, 302, "http://api.openalex.org/b")))
        val err = expectBlocked { publicInterceptor().intercept(chain) }
        assertTrue(err is AppError.RedirectNotAllowed)
    }

    @Test
    fun publicCrossHostRedirectStripsSecretQueryParams() {
        val req = request("https://api.openalex.org/a?api_key=secret")
        val chain = FakeChain(
            req,
            listOf(
                canned(req, 302, "https://api.crossref.org/b?api_key=secret&ok=1"),
                canned(req, 200)
            )
        )
        val response = publicInterceptor().intercept(chain)
        assertEquals(200, response.code)
        val second = chain.requests[1]
        assertEquals("api.crossref.org", second.url.host)
        assertNull("api_key must not leak cross-host", second.url.queryParameter("api_key"))
        assertEquals("1", second.url.queryParameter("ok"))
    }

    private fun seedCookies(factory: HttpClientFactory) {
        fun cookie(domain: String, name: String) =
            Cookie.Builder().name(name).value("v-$name").domain(domain).path("/").build()
        factory.cookieJar.saveFromResponse(
            "https://${AppConstants.PORTAL_HOST}/".toHttpUrl(),
            listOf(cookie(AppConstants.PORTAL_HOST, "portal_session"))
        )
        factory.cookieJar.saveFromResponse(
            "https://${AppConstants.RAMA_HOST}/".toHttpUrl(),
            listOf(cookie(AppConstants.RAMA_HOST, "rama_session"))
        )
    }

    @Test
    fun clearPortalSessionPreservesRamaCookies() {
        val factory = HttpClientFactory()
        seedCookies(factory)
        assertTrue(factory.cookieJar.hasCookiesForHost(AppConstants.PORTAL_HOST))
        assertTrue(factory.cookieJar.hasCookiesForHost(AppConstants.RAMA_HOST))

        factory.clearPortalSession()

        assertEquals(false, factory.cookieJar.hasCookiesForHost(AppConstants.PORTAL_HOST))
        assertTrue(
            "RAMA session must survive a portal session reset",
            factory.cookieJar.hasCookiesForHost(AppConstants.RAMA_HOST)
        )
    }

    @Test
    fun clearHostOnlyRemovesTargetHost() {
        val factory = HttpClientFactory()
        seedCookies(factory)
        factory.cookieJar.clearHost(AppConstants.RAMA_HOST)
        assertEquals(false, factory.cookieJar.hasCookiesForHost(AppConstants.RAMA_HOST))
        assertTrue(factory.cookieJar.hasCookiesForHost(AppConstants.PORTAL_HOST))
    }

    @Test
    fun factoryPublicClientHasExpectedShape() {
        val client = HttpClientFactory().createPublicHttpsClient(
            connectTimeoutSec = 12,
            readTimeoutSec = 18,
            callTimeoutSec = null,
            userAgent = "UA-Test",
            acceptHeader = "application/json"
        )
        assertEquals(12_000, client.connectTimeoutMillis)
        assertEquals(18_000, client.readTimeoutMillis)
        assertEquals(false, client.followRedirects)
        assertEquals(false, client.followSslRedirects)
        assertTrue(client.interceptors.any { it is SecurityPolicyInterceptor })
    }
}
