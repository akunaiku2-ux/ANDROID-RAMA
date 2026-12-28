/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Fixture HTML EPrints buat ngetes verdict login RAMA: sukses, gagal password, CSRF hidden field, sampai redirect halaman login tak terduga.
 */

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RamaAuthParserTest {

    @Test
    fun extractHiddenInputs_preservesCsrfAndEprintsFieldsFromLoginForm() {
        val html = """
            <html>
              <body>
                <form action="/cgi/search/simple" method="get">
                  <input type="hidden" name="ignored_search" value="yes" />
                </form>
                <form action="/cgi/users/login?target=home&amp;foo=1" method="post">
                  <input type="hidden" name="screen" value="Login" />
                  <input type="hidden" name="csrf_token" value="tok_987654&amp;abc" />
                  <input type="hidden" name="loginparams" value="target=https%3A%2F%2Frama.unimal.ac.id%2Fcgi%2Fusers%2Fhome" />
                  <input type="text" name="login_username" />
                  <input type="password" name="login_password" />
                  <input type="submit" name="_action_login" value="Login" />
                </form>
              </body>
            </html>
        """.trimIndent()

        val hidden = RamaAuthHtmlParser.extractHiddenInputs(html)
        assertEquals("Login", hidden["screen"])
        assertEquals("tok_987654&abc", hidden["csrf_token"])
        assertEquals("target=https%3A%2F%2Frama.unimal.ac.id%2Fcgi%2Fusers%2Fhome", hidden["loginparams"])
        assertNull(hidden["ignored_search"])
        assertEquals("/cgi/users/login?target=home&foo=1", RamaAuthHtmlParser.findLoginFormAction(html))
        assertTrue(RamaAuthHtmlParser.hasLoginForm(html))
        assertFalse(RamaAuthHtmlParser.hasLogoutMarker(html))
    }

    @Test
    fun evaluateLoginResponse_detectsSuccessfulRedirectToHome() {
        val html = """
            <html>
              <body>
                <div class="ep_tm_menu">Logged in as <b>210170001</b> | <a href="/cgi/logout">Log Out</a></div>
                <h1>Manage deposits</h1>
              </body>
            </html>
        """.trimIndent()

        val verdict = RamaAuthHtmlParser.evaluateLoginResponse(
            isSuccessful = true,
            finalUrl = "https://rama.unimal.ac.id/cgi/users/home",
            body = html,
            hasSessionCookie = true
        )
        assertEquals(LoginResponseVerdict.AUTHENTICATED, verdict)
        assertTrue(RamaAuthHtmlParser.isAlreadyAuthenticatedPage(true, html))
    }

    @Test
    fun evaluateLoginResponse_detectsWrongPasswordMessageEvenWithCookie() {
        val html = """
            <html>
              <body>
                <div class="ep_msg_error">Incorrect username or password.</div>
                <form action="/cgi/users/login" method="post">
                  <input type="text" name="login_username" />
                  <input type="password" name="login_password" />
                </form>
              </body>
            </html>
        """.trimIndent()

        val verdict = RamaAuthHtmlParser.evaluateLoginResponse(
            isSuccessful = true,
            finalUrl = "https://rama.unimal.ac.id/cgi/users/login",
            body = html,
            hasSessionCookie = true
        )
        assertEquals(LoginResponseVerdict.WRONG_CREDENTIALS, verdict)
        assertTrue(RamaAuthHtmlParser.isWrongPasswordResponse(html))
    }

    @Test
    fun evaluateLoginResponse_requestsHomeVerifyWhenCookiePresentButAmbiguousHtml() {
        val html = """
            <html><body><form><input type="password" name="login_password"/></form></body></html>
        """.trimIndent()
        val verdict = RamaAuthHtmlParser.evaluateLoginResponse(
            isSuccessful = true,
            finalUrl = "https://rama.unimal.ac.id/cgi/users/login",
            body = html,
            hasSessionCookie = true
        )
        assertEquals(LoginResponseVerdict.NEEDS_HOME_VERIFY, verdict)
    }

    @Test
    fun evaluateLoginResponse_rejectsWhenNoSessionCookie() {
        val html = """<html><body><a href="/cgi/logout">Log Out</a></body></html>"""
        val verdict = RamaAuthHtmlParser.evaluateLoginResponse(
            isSuccessful = true,
            finalUrl = "https://rama.unimal.ac.id/cgi/users/home",
            body = html,
            hasSessionCookie = false
        )
        assertEquals(LoginResponseVerdict.REJECTED_OR_UNKNOWN, verdict)
    }
}
