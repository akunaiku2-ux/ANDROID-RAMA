/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Nanganin login EPrints RAMA termasuk parsing hidden CSRF input dan deteksi verdict jujur antara sukses, salah password, embargo, atau redirect nyasar.
 */

import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.database.DiagnosticLogger
import id.ac.unimal.unimalone.domain.RamaSessionState
import id.ac.unimal.unimalone.domain.RamaSessionStatus
import id.ac.unimal.unimalone.network.HttpClientFactory
import id.ac.unimal.unimalone.network.SecurityPolicyException
import id.ac.unimal.unimalone.network.readBoundedBytes
import id.ac.unimal.unimalone.security.AccountService
import id.ac.unimal.unimalone.security.SecureCredentialStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

internal enum class LoginResponseVerdict {
    AUTHENTICATED,
    WRONG_CREDENTIALS,
    NEEDS_HOME_VERIFY,
    REJECTED_OR_UNKNOWN
}

/**
 * Pure, testable HTML parser utilities for EPrints login pages (rama.unimal.ac.id).
 */
internal object RamaAuthHtmlParser {
    private val inputTagRegex = Regex("""<input\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val attrRegex = Regex("""(\w+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""")
    private val formBlockRegex = Regex("""<form\b[^>]*>[\s\S]*?</form>""", RegexOption.IGNORE_CASE)
    private val formActionRegex = Regex(
        """<form[^>]*action\s*=\s*["']([^"']*)["'][^>]*>""",
        RegexOption.IGNORE_CASE
    )
    private val logoutIndicatorRegex = Regex(
        """/cgi/logout|action=["'][^"']*logout|Log\s*Out|Sign\s*Out|Keluar|logged\s+in\s+as|cgi/users/home""",
        RegexOption.IGNORE_CASE
    )
    private val loginFormIndicatorRegex = Regex(
        """name=["']login_username["']|name=["']login_password["']|type=["']password["']""",
        RegexOption.IGNORE_CASE
    )
    private val wrongCredentialMarkers = listOf(
        "incorrect username or password",
        "invalid username or password",
        "login failed",
        "username atau password salah",
        "kata sandi salah"
    )

    fun extractHiddenInputs(html: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val scopedHtml = formBlockRegex.findAll(html)
            .firstOrNull { loginFormIndicatorRegex.containsMatchIn(it.value) }
            ?.value ?: html

        inputTagRegex.findAll(scopedHtml).forEach { tagMatch ->
            val attrs = mutableMapOf<String, String>()
            attrRegex.findAll(tagMatch.value).forEach { attr ->
                val key = attr.groupValues[1].lowercase()
                val value = attr.groupValues[2].ifEmpty { attr.groupValues[3].ifEmpty { attr.groupValues[4] } }
                attrs[key] = decodeHtmlEntities(value)
            }
            if (attrs["type"].equals("hidden", ignoreCase = true)) {
                val name = attrs["name"]
                if (!name.isNullOrBlank()) {
                    result[name] = attrs["value"].orEmpty()
                }
            }
        }
        return result
    }

    fun findLoginFormAction(html: String): String? {
        val loginForm = formBlockRegex.findAll(html)
            .firstOrNull { loginFormIndicatorRegex.containsMatchIn(it.value) }
            ?.value
        if (loginForm != null) {
            formActionRegex.find(loginForm)?.groupValues?.getOrNull(1)?.let { action ->
                if (action.isNotBlank()) return decodeHtmlEntities(action)
            }
        }
        return Regex("""<form[^>]*action=["']([^"']*login[^"']*)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let(::decodeHtmlEntities)
    }

    fun hasLogoutMarker(html: String): Boolean = logoutIndicatorRegex.containsMatchIn(html)

    fun hasLoginForm(html: String): Boolean = loginFormIndicatorRegex.containsMatchIn(html)

    fun isWrongPasswordResponse(html: String): Boolean =
        wrongCredentialMarkers.any { html.contains(it, ignoreCase = true) }

    fun isAlreadyAuthenticatedPage(isSuccessful: Boolean, html: String): Boolean =
        isSuccessful && hasLogoutMarker(html) && !hasLoginForm(html)

    fun evaluateLoginResponse(
        isSuccessful: Boolean,
        finalUrl: String,
        body: String,
        hasSessionCookie: Boolean
    ): LoginResponseVerdict {
        if (isWrongPasswordResponse(body)) return LoginResponseVerdict.WRONG_CREDENTIALS
        val stillOnLoginForm = hasLoginForm(body)
        val redirectedToHome = finalUrl.lowercase().contains("/cgi/users/home") && !stillOnLoginForm
        val looksLoggedIn = (hasLogoutMarker(body) && !stillOnLoginForm) ||
            redirectedToHome ||
            (isSuccessful && hasSessionCookie && !stillOnLoginForm)

        return when {
            looksLoggedIn && hasSessionCookie -> LoginResponseVerdict.AUTHENTICATED
            hasSessionCookie -> LoginResponseVerdict.NEEDS_HOME_VERIFY
            else -> LoginResponseVerdict.REJECTED_OR_UNKNOWN
        }
    }

    fun decodeHtmlEntities(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}

/**
 * Manages HTTPS-only EPrints session cookies for rama.unimal.ac.id.
 * Cookies live strictly in memory inside HttpClientFactory.cookieJar and allow
 * authenticated downloads/deep-reading of restricted RAMA attachments when signed in.
 */
class RamaAuthManager(
    private val credentialStore: SecureCredentialStore,
    private val httpFactory: HttpClientFactory,
    private val diagnosticLogger: DiagnosticLogger
) {
    private val _sessionState = MutableStateFlow(RamaSessionState())
    val sessionState: StateFlow<RamaSessionState> = _sessionState.asStateFlow()
    private val authMutex = Mutex()

    val isSignedIn: Boolean
        get() = _sessionState.value.isSignedIn && httpFactory.cookieJar.hasCookiesForHost(AppConstants.RAMA_HOST)

    fun hasSavedAccount(): Boolean {
        return credentialStore.getActiveAccountCredentials(AccountService.RAMA) != null
    }

    suspend fun ensureSignedIn(): Boolean = withContext(Dispatchers.IO) {
        if (isSignedIn) return@withContext true
        if (!hasSavedAccount()) return@withContext false
        authMutex.withLock {
            if (isSignedIn) return@withLock true
            signInWithActiveAccountInternal() is AppResult.Success
        }
    }

    suspend fun forceReauthenticate(): Boolean = withContext(Dispatchers.IO) {
        if (!hasSavedAccount()) return@withContext false
        authMutex.withLock {
            signInWithActiveAccountInternal() is AppResult.Success
        }
    }

    suspend fun signInWithActiveAccount(): AppResult<RamaSessionState> = withContext(Dispatchers.IO) {
        authMutex.withLock {
            signInWithActiveAccountInternal()
        }
    }

    private suspend fun signInWithActiveAccountInternal(): AppResult<RamaSessionState> {
        val creds = credentialStore.getActiveAccountCredentials(AccountService.RAMA)
            ?: return AppResult.Failure(
                AppError.UnexpectedFailure("Simpan akun RAMA terlebih dahulu.")
            )
        val (label, username, password) = creds
        return signInInternal(label, username, password)
    }

    suspend fun signIn(
        label: String,
        username: String,
        password: String
    ): AppResult<RamaSessionState> = withContext(Dispatchers.IO) {
        authMutex.withLock {
            signInInternal(label, username, password)
        }
    }

    private suspend fun signInInternal(
        label: String,
        username: String,
        password: String
    ): AppResult<RamaSessionState> {
        _sessionState.value = RamaSessionState(
            status = RamaSessionStatus.SIGNING_IN,
            accountLabel = label,
            username = username
        )
        return try {
            httpFactory.cookieJar.clearHost(AppConstants.RAMA_HOST)

            val loginUrl = "${AppConstants.RAMA_BASE_URL}cgi/users/login"
            val initialGet = Request.Builder()
                .url(loginUrl)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .get()
                .build()

            val hiddenFields = linkedMapOf<String, String>()
            var targetPostUrl = loginUrl
            var refererUrl = loginUrl

            httpFactory.client.newCall(initialGet).execute().use { res ->
                refererUrl = res.request.url.toString()
                val html = res.body?.let { String(readBoundedBytes(it, 2L * 1024L * 1024L), Charsets.UTF_8) }.orEmpty()
                if (RamaAuthHtmlParser.isAlreadyAuthenticatedPage(res.isSuccessful, html)) {
                    val activeState = RamaSessionState(
                        status = RamaSessionStatus.SIGNED_IN,
                        accountLabel = label,
                        username = username,
                        message = "Sesi RAMA aktif."
                    )
                    _sessionState.value = activeState
                    return AppResult.Success(activeState)
                }

                RamaAuthHtmlParser.extractHiddenInputs(html).forEach { (k, v) ->
                    hiddenFields[k] = v
                }

                val matchedFormAction = RamaAuthHtmlParser.findLoginFormAction(html)
                if (!matchedFormAction.isNullOrBlank()) {
                    res.request.url.resolve(matchedFormAction)?.toString()?.let { resolved ->
                        if (resolved.startsWith("https://${AppConstants.RAMA_HOST}", ignoreCase = true)) {
                            targetPostUrl = resolved
                        }
                    }
                }
            }

            val formBuilder = FormBody.Builder()
            hiddenFields.forEach { (key, value) ->
                if (key !in setOf("login_username", "login_password", "_action_login")) {
                    formBuilder.add(key, value)
                }
            }
            if (!hiddenFields.containsKey("loginparams")) {
                formBuilder.add("loginparams", "")
            }
            formBuilder
                .add("login_username", username)
                .add("login_password", password)
                .add("_action_login", "Login")

            val postReq = Request.Builder()
                .url(targetPostUrl)
                .post(formBuilder.build())
                .header("Referer", refererUrl)
                .header("Origin", "https://${AppConstants.RAMA_HOST}")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .build()

            val verdict = httpFactory.client.newCall(postReq).execute().use { res ->
                val body = res.body?.let { String(readBoundedBytes(it, 2L * 1024L * 1024L), Charsets.UTF_8) }.orEmpty()
                val hasSessionCookie = httpFactory.cookieJar.hasCookiesForHost(AppConstants.RAMA_HOST)
                val finalUrl = res.request.url.toString()
                if (res.code == 401 || res.code == 403) {
                    LoginResponseVerdict.WRONG_CREDENTIALS
                } else {
                    RamaAuthHtmlParser.evaluateLoginResponse(
                        isSuccessful = res.isSuccessful,
                        finalUrl = finalUrl,
                        body = body,
                        hasSessionCookie = hasSessionCookie
                    )
                }
            }

            val authenticated = when (verdict) {
                LoginResponseVerdict.AUTHENTICATED -> true
                LoginResponseVerdict.NEEDS_HOME_VERIFY -> verifySessionHome()
                LoginResponseVerdict.WRONG_CREDENTIALS, LoginResponseVerdict.REJECTED_OR_UNKNOWN -> false
            }

            if (authenticated) {
                val signedIn = RamaSessionState(
                    status = RamaSessionStatus.SIGNED_IN,
                    accountLabel = label,
                    username = username,
                    message = "Sesi RAMA aktif."
                )
                _sessionState.value = signedIn
                diagnosticLogger.log("INFO", "RAMA_AUTH", "RAMA session established")
                AppResult.Success(signedIn)
            } else {
                httpFactory.cookieJar.clearHost(AppConstants.RAMA_HOST)
                val errMsg = if (verdict == LoginResponseVerdict.WRONG_CREDENTIALS) {
                    "Akun RAMA ditolak (HTTP 401/403 atau username/password salah)."
                } else {
                    "Login RAMA gagal atau struktur halaman login berubah. Periksa akun atau coba lagi."
                }
                _sessionState.value = RamaSessionState(
                    status = RamaSessionStatus.ERROR,
                    accountLabel = label,
                    username = username,
                    message = errMsg
                )
                diagnosticLogger.log("WARN", "RAMA_AUTH", "RAMA login rejected verdict=$verdict")
                AppResult.Failure(AppError.UnexpectedFailure(errMsg))
            }
        } catch (e: SecurityPolicyException) {
            _sessionState.value = RamaSessionState(
                status = RamaSessionStatus.ERROR,
                accountLabel = label,
                username = username,
                message = e.appError.userMessage
            )
            AppResult.Failure(e.appError)
        } catch (_: SSLException) {
            val err = AppError.TlsFailure()
            _sessionState.value = RamaSessionState(RamaSessionStatus.ERROR, label, username, err.userMessage)
            AppResult.Failure(err)
        } catch (_: SocketTimeoutException) {
            val err = AppError.ConnectionTimeout()
            _sessionState.value = RamaSessionState(RamaSessionStatus.ERROR, label, username, err.userMessage)
            AppResult.Failure(err)
        } catch (_: UnknownHostException) {
            val err = AppError.NetworkUnavailable()
            _sessionState.value = RamaSessionState(RamaSessionStatus.ERROR, label, username, err.userMessage)
            AppResult.Failure(err)
        } catch (_: Exception) {
            val err = AppError.UnexpectedFailure("Tidak dapat terhubung ke server RAMA.")
            _sessionState.value = RamaSessionState(RamaSessionStatus.ERROR, label, username, err.userMessage)
            AppResult.Failure(err)
        }
    }

    private fun verifySessionHome(): Boolean {
        return try {
            val req = Request.Builder()
                .url("${AppConstants.RAMA_BASE_URL}cgi/users/home")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .get()
                .build()
            httpFactory.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return false
                val html = res.body?.let { String(readBoundedBytes(it, 1L * 1024L * 1024L), Charsets.UTF_8) }.orEmpty()
                RamaAuthHtmlParser.hasLogoutMarker(html) && !RamaAuthHtmlParser.hasLoginForm(html)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun signOut() {
        httpFactory.cookieJar.clearHost(AppConstants.RAMA_HOST)
        _sessionState.value = RamaSessionState(status = RamaSessionStatus.SIGNED_OUT)
        diagnosticLogger.log("INFO", "RAMA_AUTH", "RAMA session cleared")
    }
}
