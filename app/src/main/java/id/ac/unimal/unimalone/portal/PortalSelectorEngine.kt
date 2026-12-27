package id.ac.unimal.unimalone.portal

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

    fun parseTomlProfile(tomlContent: String): PortalSelectorProfile {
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
        fun defaultUnverifiedProfile(): PortalSelectorProfile = PortalSelectorProfile(
            profileVersion = "1.0.0",
            status = PortalParseStatus.UNVERIFIED_DEFAULT,
            verifiedDate = "",
            allowedHost = AppConstants.PORTAL_HOST,
            allowedUrlPattern = "^https?://portal\\.unimal\\.ac\\.id(/.*)?$",
            notes = "Default safe profile. Native parsing disabled until verified HTML fixtures are imported.",
            pages = emptyMap()
        )
    }
}
