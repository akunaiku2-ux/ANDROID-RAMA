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

    private val csrfInputRegex = Regex(
        """<input[^>]*name=["'](csrf_token|_token|csrf|login_token)["'][^>]*value=["']([^"']*)["']""",
        RegexOption.IGNORE_CASE
    )
    private val logoutIndicatorRegex = Regex(
        """/cgi/logout|action=["'][^"']*logout|Log\s*Out|Keluar""",
        RegexOption.IGNORE_CASE
    )
    private val loginFormIndicatorRegex = Regex(
        """name=["']login_username["']|name=["']password["'][^>]*type=["']password["']|type=["']password["'][^>]*name=["']password["']""",
        RegexOption.IGNORE_CASE
    )

    val isSignedIn: Boolean
        get() = _sessionState.value.isSignedIn && httpFactory.cookieJar.hasCookiesForHost(AppConstants.RAMA_HOST)

    suspend fun signInWithActiveAccount(): AppResult<RamaSessionState> = withContext(Dispatchers.IO) {
        val creds = credentialStore.getActiveAccountCredentials(AccountService.RAMA)
            ?: return@withContext AppResult.Failure(
                AppError.UnexpectedFailure("Simpan akun RAMA terlebih dahulu.")
            )
        val (label, username, password) = creds
        signIn(label, username, password)
    }

    suspend fun signIn(
        label: String,
        username: String,
        password: String
    ): AppResult<RamaSessionState> = withContext(Dispatchers.IO) {
        _sessionState.value = RamaSessionState(
            status = RamaSessionStatus.SIGNING_IN,
            accountLabel = label,
            username = username
        )
        try {
            // Clear stale RAMA cookies before fresh login
            httpFactory.cookieJar.clearHost(AppConstants.RAMA_HOST)

            val loginUrl = "${AppConstants.RAMA_BASE_URL}cgi/users/home"
            val initialGet = Request.Builder().url(loginUrl).get().build()
            var csrfName: String? = null
            var csrfValue: String? = null
            var targetPostUrl = "${AppConstants.RAMA_BASE_URL}cgi/users/login"

            httpFactory.client.newCall(initialGet).execute().use { res ->
                val html = res.body?.let { String(readBoundedBytes(it, 2L * 1024L * 1024L), Charsets.UTF_8) }.orEmpty()
                if (res.isSuccessful && logoutIndicatorRegex.containsMatchIn(html) && !loginFormIndicatorRegex.containsMatchIn(html)) {
                    val activeState = RamaSessionState(
                        status = RamaSessionStatus.SIGNED_IN,
                        accountLabel = label,
                        username = username,
                        message = "Terhubung ke sesi RAMA."
                    )
                    _sessionState.value = activeState
                    return@withContext AppResult.Success(activeState)
                }
                csrfInputRegex.find(html)?.let { match ->
                    csrfName = match.groupValues[1]
                    csrfValue = match.groupValues[2]
                }
                Regex("""<form[^>]*action=["']([^"']*login[^"']*)["']""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1)?.let { rawAction ->
                        res.request.url.resolve(rawAction)?.toString()?.let { resolved ->
                            if (resolved.startsWith("https://${AppConstants.RAMA_HOST}", ignoreCase = true)) {
                                targetPostUrl = resolved
                            }
                        }
                    }
            }

            // Standard EPrints authentication form fields
            val formBuilder = FormBody.Builder()
                .add("login_username", username)
                .add("login_password", password)
                .add("loginparams", "")
                .add("_action_login", "Login")
            val tokenName = csrfName
            val tokenValue = csrfValue
            if (!tokenName.isNullOrBlank() && tokenValue != null) {
                formBuilder.add(tokenName, tokenValue)
            }

            val postReq = Request.Builder()
                .url(targetPostUrl)
                .post(formBuilder.build())
                .header("Referer", loginUrl)
                .build()

            val authenticated = httpFactory.client.newCall(postReq).execute().use { res ->
                val body = res.body?.let { String(readBoundedBytes(it, 2L * 1024L * 1024L), Charsets.UTF_8) }.orEmpty()
                val hasSessionCookie = httpFactory.cookieJar.hasCookiesForHost(AppConstants.RAMA_HOST)
                val looksLoggedIn = logoutIndicatorRegex.containsMatchIn(body) ||
                    (res.isSuccessful && hasSessionCookie && !loginFormIndicatorRegex.containsMatchIn(body))
                val wrongPassword = body.contains("incorrect username or password", ignoreCase = true) ||
                    body.contains("login failed", ignoreCase = true) ||
                    body.contains("username atau password salah", ignoreCase = true)
                when {
                    wrongPassword -> false
                    looksLoggedIn -> true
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
        } catch (e: SSLException) {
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
            val req = Request.Builder().url("${AppConstants.RAMA_BASE_URL}cgi/users/home").get().build()
            httpFactory.client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return false
                val html = res.body?.let { String(readBoundedBytes(it, 1L * 1024L * 1024L), Charsets.UTF_8) }.orEmpty()
                logoutIndicatorRegex.containsMatchIn(html) && !loginFormIndicatorRegex.containsMatchIn(html)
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
