/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.portal

/**
 * Mesin pembaca file portal_selectors.toml plus mode diagnostik untuk ngecek apakah CSS selector Portal Akademik masih cocok sama halaman asli.
 */

import android.content.Context
import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.domain.CampusLink
import id.ac.unimal.unimalone.domain.PortalPageSelector
import id.ac.unimal.unimalone.domain.PortalParseStatus
import id.ac.unimal.unimalone.domain.PortalSelectorProfile
import id.ac.unimal.unimalone.network.HttpClientFactory
import id.ac.unimal.unimalone.network.SecurityPolicyException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

data class PageSelectorDiagnostic(
    val pageKey: String,
    val pageName: String,
    val tableSelector: String,
    val expectedColumns: Int,
    val detectedRows: Int?,
    val detectedColumns: Int?,
    val verified: Boolean,
    val passedCheck: Boolean,
    val message: String
)

data class TomlDiagnosticReport(
    val profile: PortalSelectorProfile,
    val validPageCount: Int,
    val totalPageCount: Int,
    val pageDiagnostics: List<PageSelectorDiagnostic>,
    val summaryMessage: String,
    val canSyncScheduleOrGpa: Boolean
)

class PortalSelectorEngine(
    private val context: Context,
    private val httpFactory: HttpClientFactory
) {
    fun loadDefaultProfile(): PortalSelectorProfile {
        return try {
            val raw = context.assets.open("portal_selectors.toml").bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseTomlProfile(raw)
        } catch (_: Exception) {
            defaultUnverifiedProfile()
        }
    }

    fun parseTomlProfile(tomlContent: String): PortalSelectorProfile =
        parseTomlProfileStatic(tomlContent)

    fun inspectTomlProfile(tomlContent: String, sampleHtml: String? = null): TomlDiagnosticReport =
        inspectTomlProfileStatic(tomlContent, sampleHtml)

    suspend fun probePortalHttps(): AppResult<String> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(AppConstants.PORTAL_HTTPS_URL)
                .head()
                .build()
            httpFactory.client.newCall(req).execute().use { response ->
                AppResult.Success("HTTPS aktif (HTTP ${response.code})")
            }
        } catch (e: SecurityPolicyException) {
            AppResult.Failure(e.appError)
        } catch (_: SSLException) {
            AppResult.Failure(AppError.InsecureTransportRequiresConsent())
        } catch (_: UnknownHostException) {
            AppResult.Failure(AppError.NetworkUnavailable())
        } catch (_: SocketTimeoutException) {
            AppResult.Failure(AppError.ConnectionTimeout())
        } catch (_: Exception) {
            AppResult.Failure(AppError.UnexpectedFailure("Gagal memeriksa koneksi HTTPS Portal."))
        }
    }

    fun officialCampusDirectory(): List<CampusLink> = listOf(
        CampusLink("portal", "Portal Akademik", "KRS, KHS, jadwal, transkrip, cuti & bimbingan", "KRS, KHS, schedule, transcript & advising", AppConstants.PORTAL_HTTPS_URL, "Akademik"),
        CampusLink("rama", "RAMA Repository", "Repositori karya ilmiah mahasiswa Unimal", "Unimal student thesis repository", AppConstants.RAMA_BASE_URL, "Riset"),
        CampusLink("elearning", "E-Learning Unimal", "Sistem pembelajaran daring & tugas kuliah", "Online learning & coursework platform", "https://elearning.unimal.ac.id/", "Akademik"),
        CampusLink("library", "Perpustakaan Unimal", "Katalog buku & layanan pustaka digital", "Library catalog & digital resources", "https://library.unimal.ac.id/", "Riset"),
        CampusLink("simail", "SIMAIL", "Layanan surat-menyurat akademik", "Academic correspondence service", "https://simail.unimal.ac.id/", "Administrasi"),
        CampusLink("mail", "Email Kampus", "Layanan email resmi mahasiswa/dosen", "Official campus email service", "https://mail.unimal.ac.id/", "Komunikasi"),
        CampusLink("ukt", "Portal UKT", "Informasi pembayaran Uang Kuliah Tunggal", "Tuition fee payment information", "https://ukt.unimal.ac.id/", "Keuangan"),
        CampusLink("pumaba", "PUMABA", "Informasi penerimaan mahasiswa baru", "New student admissions info", "https://pumaba.unimal.ac.id/", "Informasi")
    )

    companion object {
        private val TR_REGEX = Regex("""<tr\b[^>]*>([\s\S]*?)</tr>""", RegexOption.IGNORE_CASE)
        private val CELL_REGEX = Regex("""<t[dh]\b[^>]*>""", RegexOption.IGNORE_CASE)

        fun defaultUnverifiedProfile(): PortalSelectorProfile = PortalSelectorProfile(
            profileVersion = "1.0.0",
            status = PortalParseStatus.UNVERIFIED_DEFAULT,
            verifiedDate = "",
            allowedHost = AppConstants.PORTAL_HOST,
            allowedUrlPattern = "^https?://portal\\.unimal\\.ac\\.id(/.*)?$",
            notes = "Default safe profile. Native parsing disabled until verified HTML fixtures are imported.",
            pages = emptyMap()
        )

        fun parseTomlProfileStatic(tomlContent: String): PortalSelectorProfile {
            var section = ""
            var version = "1.0.0"
            var status = PortalParseStatus.UNVERIFIED_DEFAULT
            var verifiedDate = ""
            var allowedHost = AppConstants.PORTAL_HOST
            var allowedUrlPattern = ""
            var notes = ""

            val pageBuilders = mutableMapOf<String, MutableMap<String, String>>()

            for (rawLine in tomlContent.lines()) {
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) continue
                if (line.startsWith("[") && line.endsWith("]")) {
                    section = line.removePrefix("[").removeSuffix("]").trim()
                    if (section.startsWith("pages.")) {
                        val key = section.removePrefix("pages.")
                        pageBuilders.putIfAbsent(key, mutableMapOf())
                    }
                    continue
                }
                val eqIdx = line.indexOf('=')
                if (eqIdx <= 0) continue
                val key = line.substring(0, eqIdx).trim()
                val value = line.substring(eqIdx + 1).trim().trim('"')

                if (section == "meta") {
                    when (key) {
                        "profile_version" -> version = value
                        "status" -> status = runCatching { PortalParseStatus.valueOf(value) }
                            .getOrDefault(PortalParseStatus.PROFILE_INVALID)
                        "verified_date" -> verifiedDate = value
                        "allowed_host" -> allowedHost = value
                        "allowed_url_pattern" -> allowedUrlPattern = value
                        "notes" -> notes = value
                    }
                } else if (section.startsWith("pages.")) {
                    val pageKey = section.removePrefix("pages.")
                    pageBuilders.getOrPut(pageKey) { mutableMapOf() }[key] = value
                }
            }

            val pages = pageBuilders.mapValues { (k, m) ->
                PortalPageSelector(
                    pageName = m["page_name"] ?: k,
                    tableSelector = m["table_selector"].orEmpty(),
                    headerSelector = m["header_selector"].orEmpty(),
                    rowSelector = m["row_selector"].orEmpty(),
                    expectedColumnCount = m["expected_column_count"]?.toIntOrNull() ?: 0,
                    dateFormat = m["date_format"].orEmpty(),
                    numberFormat = m["number_format"].orEmpty(),
                    gradeScale = m["grade_scale"].orEmpty(),
                    verified = m["verified"]?.equals("true", ignoreCase = true) == true
                )
            }

            // Security invariant: never allow VERIFIED without at least one verified page selector & non-empty tableSelector
            val effectiveStatus = if (status == PortalParseStatus.VERIFIED &&
                pages.values.none { it.verified && it.tableSelector.isNotBlank() && it.expectedColumnCount > 0 }
            ) {
                PortalParseStatus.PROFILE_INVALID
            } else {
                status
            }

            return PortalSelectorProfile(
                profileVersion = version,
                status = effectiveStatus,
                verifiedDate = verifiedDate,
                allowedHost = allowedHost,
                allowedUrlPattern = allowedUrlPattern,
                notes = notes,
                pages = pages
            )
        }

        /**
         * Validates a custom TOML profile and optionally previews table rows & columns
         * against user-provided sample HTML. Never fabricates selectors or row counts.
         */
        fun inspectTomlProfileStatic(tomlContent: String, sampleHtml: String? = null): TomlDiagnosticReport {
            val profile = parseTomlProfileStatic(tomlContent)
            val html = sampleHtml?.takeIf { it.isNotBlank() }

            val diagnostics = profile.pages.map { (key, page) ->
                val hasValidSelector = page.tableSelector.isNotBlank() && page.expectedColumnCount > 0
                val preview = if (html != null && hasValidSelector) {
                    previewTableSelector(html, page.tableSelector)
                } else null

                val rows = preview?.first
                val cols = preview?.second
                val columnMatch = if (cols != null && page.expectedColumnCount > 0) {
                    cols == page.expectedColumnCount
                } else null

                val passed = page.verified && hasValidSelector && (html == null || (rows != null && rows > 0 && columnMatch == true))
                val msg = when {
                    !page.verified -> "Belum ditandai verified = true (dikunci ke Mode Browser)."
                    page.tableSelector.isBlank() -> "table_selector kosong — parser tidak dapat dijalankan."
                    page.expectedColumnCount <= 0 -> "expected_column_count harus > 0."
                    html == null -> "Selector valid secara struktural (tambahkan sampel HTML untuk pratinjau baris)."
                    rows == null || rows == 0 -> "Selector '${page.tableSelector}' tidak cocok dengan baris <tr> mana pun pada HTML sampel."
                    cols != page.expectedColumnCount -> "Kolom tidak cocok: terbaca $cols kolom, diharapkan ${page.expectedColumnCount} kolom ($rows baris)."
                    else -> "Lolos pemeriksaan: $rows baris terbaca dengan $cols kolom sesuai spesifikasi."
                }
                PageSelectorDiagnostic(
                    pageKey = key,
                    pageName = page.pageName,
                    tableSelector = page.tableSelector,
                    expectedColumns = page.expectedColumnCount,
                    detectedRows = rows,
                    detectedColumns = cols,
                    verified = page.verified,
                    passedCheck = passed,
                    message = msg
                )
            }

            val validCount = diagnostics.count { it.passedCheck }
            val canSync = profile.status == PortalParseStatus.VERIFIED && validCount > 0
            val summary = when {
                profile.status == PortalParseStatus.PROFILE_INVALID ->
                    "Profil ditolak (PROFILE_INVALID): klaim VERIFIED palsu atau selector halaman kosong."
                profile.status == PortalParseStatus.UNVERIFIED_DEFAULT ->
                    "Profil berstatus UNVERIFIED_DEFAULT. Tab KRS/KHS/Transkrip tetap terkunci ke Mode Browser resmi."
                canSync ->
                    "Profil VERIFIED: $validCount/${diagnostics.size} halaman lolos pemeriksaan parser."
                else ->
                    "Profil belum lolos validasi baris/kolom HTML. Sinkronisasi jadwal/IPK dinonaktifkan."
            }

            return TomlDiagnosticReport(
                profile = profile,
                validPageCount = validCount,
                totalPageCount = diagnostics.size,
                pageDiagnostics = diagnostics,
                summaryMessage = summary,
                canSyncScheduleOrGpa = canSync
            )
        }

        private fun previewTableSelector(html: String, tableSelector: String): Pair<Int, Int>? {
            val sel = tableSelector.trim()
            val tableRegex = Regex("""<table\b([^>]*)>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            val idMatch = Regex("""#([A-Za-z0-9_-]+)""").find(sel)?.groupValues?.get(1)
            val classMatches = Regex("""\.([A-Za-z0-9_-]+)""").findAll(sel).map { it.groupValues[1] }.toList()

            val matchedTable = tableRegex.findAll(html).firstOrNull { match ->
                val attrs = match.groupValues[1]
                val idOk = idMatch == null || Regex("""id\s*=\s*["']${Regex.escape(idMatch)}["']""", RegexOption.IGNORE_CASE).containsMatchIn(attrs)
                val classOk = classMatches.all { cls ->
                    Regex("""class\s*=\s*["'][^"']*\b${Regex.escape(cls)}\b[^"']*["']""", RegexOption.IGNORE_CASE).containsMatchIn(attrs)
                }
                idOk && classOk
            } ?: return 0 to 0

            val rows = TR_REGEX.findAll(matchedTable.groupValues[2]).toList()
            if (rows.isEmpty()) return 0 to 0
            val maxCols = rows.maxOfOrNull { tr -> CELL_REGEX.findAll(tr.groupValues[1]).count() } ?: 0
            return rows.size to maxCols
        }
    }
}
