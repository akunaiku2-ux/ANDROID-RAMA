package id.ac.unimal.unimalone.rama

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

    private val inputTagRegex = Regex("""<input\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val attrRegex = Regex("""(\w+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""")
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

    val isSignedIn: Boolean
        get() = _sessionState.value.isSignedIn && httpFactory.cookieJar.hasCookiesForHost(AppConstants.RAMA_HOST)

    fun hasSavedAccount(): Boolean {
        return credentialStore.getActiveAccountCredentials(AccountService.RAMA) != null
    }

    /**
     * Ensures an active in-memory RAMA session exists whenever an account is stored locally.
     * Protected by a mutex so concurrent attachment operations perform a single login handshake.
     */
    suspend fun ensureSignedIn(): Boolean = withContext(Dispatchers.IO) {
        if (isSignedIn) return@withContext true
        if (!hasSavedAccount()) return@withContext false
        authMutex.withLock {
            if (isSignedIn) return@withLock true
            signInWithActiveAccountInternal() is AppResult.Success
        }
    }

    /**
     * Forces a fresh login using the saved RAMA account (e.g., after an expired cookie or 401/403).
     */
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
            // Clear stale RAMA cookies before fresh login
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
                if (res.isSuccessful && hasLogoutMarker(html) && !loginFormIndicatorRegex.containsMatchIn(html)) {
                    val activeState = RamaSessionState(
                        status = RamaSessionStatus.SIGNED_IN,
                        accountLabel = label,
                        username = username,
                        message = "Sesi RAMA aktif."
                    )
                    _sessionState.value = activeState
                    return AppResult.Success(activeState)
                }

                // Extract all hidden form inputs so EPrints preserves screen, target, loginparams, CSRF tokens, etc.
                extractHiddenInputs(html).forEach { (k, v) ->
                    hiddenFields[k] = v
                }

                // Prefer the form containing login_username/login_password if present
                val matchedFormAction = findLoginFormAction(html)
                if (!matchedFormAction.isNullOrBlank()) {
                    res.request.url.resolve(matchedFormAction)?.toString()?.let { resolved ->
                        if (resolved.startsWith("https://${AppConstants.RAMA_HOST}", ignoreCase = true)) {
                            targetPostUrl = resolved
                        }
                    }
                }
            }

            // Build standard EPrints authentication POST payload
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

            val authenticated = httpFactory.client.newCall(postReq).execute().use { res ->
                val body = res.body?.let { String(readBoundedBytes(it, 2L * 1024L * 1024L), Charsets.UTF_8) }.orEmpty()
                val hasSessionCookie = httpFactory.cookieJar.hasCookiesForHost(AppConstants.RAMA_HOST)
                val finalUrl = res.request.url.toString().lowercase()
                val wrongPassword = body.contains("incorrect username or password", ignoreCase = true) ||
                    body.contains("login failed", ignoreCase = true) ||
                    body.contains("username atau password salah", ignoreCase = true)
                val stillOnLoginForm = loginFormIndicatorRegex.containsMatchIn(body)
                val redirectedToHome = finalUrl.contains("/cgi/users/home") && !stillOnLoginForm
                val looksLoggedIn = (hasLogoutMarker(body) && !stillOnLoginForm) || redirectedToHome ||
                    (res.isSuccessful && hasSessionCookie && !stillOnLoginForm)

                when {
                    wrongPassword -> false
                    looksLoggedIn && hasSessionCookie -> true
                    hasSessionCookie -> verifySessionHome()
                    else -> false
                }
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
                val errMsg = "Login RAMA gagal. Periksa username/password akun."
                _sessionState.value = RamaSessionState(
                    status = RamaSessionStatus.ERROR,
                    accountLabel = label,
                    username = username,
                    message = errMsg
                )
                diagnosticLogger.log("WARN", "RAMA_AUTH", "RAMA login rejected")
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

    private fun extractHiddenInputs(html: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        // Prefer scanning inside the login form block if we can isolate it
        val scopedHtml = Regex("""<form\b[^>]*>[\s\S]*?</form>""", RegexOption.IGNORE_CASE)
            .findAll(html)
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

    private fun findLoginFormAction(html: String): String? {
        val loginForm = Regex("""<form\b[^>]*>[\s\S]*?</form>""", RegexOption.IGNORE_CASE)
            .findAll(html)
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

    private fun hasLogoutMarker(html: String): Boolean {
        return logoutIndicatorRegex.containsMatchIn(html)
    }

    private fun decodeHtmlEntities(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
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
                hasLogoutMarker(html) && !loginFormIndicatorRegex.containsMatchIn(html)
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
