/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Pengambil data asli BPS, data.go.id, WHO, dan Open-Meteo lengkap metadata transparansi supaya asal angka riset selalu bisa dipertanggungjawabkan.
 */

import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import id.ac.unimal.unimalone.network.SecurityPolicyInterceptor
import id.ac.unimal.unimalone.network.readBoundedBytes
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class BpsItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val updated: String,
    val webUrl: String
)

data class OpenDatasetEntry(
    val id: String,
    val source: String,
    val title: String,
    val organization: String,
    val summary: String,
    val webUrl: String
)

data class WhoIndicatorEntry(
    val code: String,
    val name: String
)

data class ClimateLocation(
    val name: String,
    val lat: Double,
    val lon: Double
)

data class DataTransparencyMeta(
    val sourceName: String,
    val indicatorCode: String,
    val yearRange: String,
    val accessDate: String,
    val webUrl: String
) {
    fun citationText(): String =
        "$sourceName. Kode: $indicatorCode ($yearRange). Diakses $accessDate melalui $webUrl."
}

object OpenDataExtendedClient {

    private const val MAX_BYTES = 4L * 1024L * 1024L
    private const val USER_AGENT = "UnimalOne-OpenData/1.3"

    val climateLocations: List<ClimateLocation> = listOf(
        ClimateLocation("Lhokseumawe (Aceh)", 5.1801, 97.1507),
        ClimateLocation("Banda Aceh", 5.5483, 95.3238),
        ClimateLocation("Medan", 3.5952, 98.6722),
        ClimateLocation("Jakarta", -6.2088, 106.8456),
        ClimateLocation("Surabaya", -7.2575, 112.7521),
        ClimateLocation("Makassar", -5.1477, 119.4327)
    )

    val bpsDomains: List<Pair<String, String>> = listOf(
        "0000" to "Nasional (Indonesia)",
        "1100" to "Provinsi Aceh",
        "1174" to "Kota Lhokseumawe",
        "1111" to "Kab. Aceh Utara",
        "1200" to "Sumatera Utara",
        "3100" to "DKI Jakarta",
        "3200" to "Jawa Barat",
        "3500" to "Jawa Timur"
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(SecurityPolicyInterceptor({ false }, { _, _, _ -> }))
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .build()
                )
            }
            .build()
    }

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /**
     * Searches the real World Bank /v2/indicator catalog directly by keyword (up to 300 entries scanned client-side).
     */
    suspend fun searchWorldBankIndicatorCatalog(keyword: String): AppResult<List<IndicatorPreset>> = withContext(Dispatchers.IO) {
        val kw = keyword.trim().lowercase(Locale.ROOT)
        if (kw.isEmpty()) return@withContext AppResult.Failure(AppError.RecordValidationFailure("Masukkan kata kunci indikator World Bank."))
        // Fetch live catalog slice from World Bank API v2
        val url = "https://api.worldbank.org/v2/indicator?format=json&per_page=1000&source=2"
        executeGet(url) { body ->
            val all = PublicResearchClient.parseWorldBankCatalogJson(body, "Katalog WB")
            all.filter {
                it.fullName.lowercase(Locale.ROOT).contains(kw) ||
                    it.code.lowercase(Locale.ROOT).contains(kw) ||
                    it.unitHint.lowercase(Locale.ROOT).contains(kw)
            }.take(40)
        }
    }

    /**
     * Queries official BPS WebAPI (requires user BYOK API Key stored in Android Keystore).
     */
    suspend fun searchBpsPressReleases(
        domain: String,
        keyword: String,
        apiKey: String?
    ): AppResult<List<BpsItem>> = withContext(Dispatchers.IO) {
        if (apiKey.isNullOrBlank()) {
            return@withContext AppResult.Failure(
                AppError.RecordValidationFailure("API Key BPS WebAPI belum diisi. Tambahkan key gratis Anda melalui menu Kunci API (webapi.bps.go.id).")
            )
        }
        val cleanDomain = domain.trim().filter(Char::isDigit).ifBlank { "0000" }
        val url = "https://webapi.bps.go.id/v1/api/list/model/pressrelease/lang/ind/domain/$cleanDomain/keyword/${java.net.URLEncoder.encode(keyword.trim(), "UTF-8")}/key/${apiKey.trim()}"
        executeGet(url) { body -> parseBpsListJson(body, "https://www.bps.go.id/id/pressrelease") }
    }

    suspend fun searchBpsStaticTables(
        domain: String,
        keyword: String,
        apiKey: String?
    ): AppResult<List<BpsItem>> = withContext(Dispatchers.IO) {
        if (apiKey.isNullOrBlank()) {
            return@withContext AppResult.Failure(
                AppError.RecordValidationFailure("API Key BPS WebAPI belum diisi. Tambahkan melalui ikon Kunci API.")
            )
        }
        val cleanDomain = domain.trim().filter(Char::isDigit).ifBlank { "0000" }
        val url = "https://webapi.bps.go.id/v1/api/list/model/statictable/lang/ind/domain/$cleanDomain/keyword/${java.net.URLEncoder.encode(keyword.trim(), "UTF-8")}/key/${apiKey.trim()}"
        executeGet(url) { body -> parseBpsListJson(body, "https://www.bps.go.id/id/statistics-table") }
    }

    internal fun parseBpsListJson(jsonStr: String, fallbackUrl: String): List<BpsItem> {
        val root = JSONObject(jsonStr)
        if (root.optString("status") == "Error") return emptyList()
        val dataArr = root.optJSONArray("data") ?: return emptyList()
        if (dataArr.length() < 2) return emptyList()
        val rows = dataArr.optJSONArray(1) ?: return emptyList()
        val out = mutableListOf<BpsItem>()
        for (i in 0 until rows.length()) {
            val o = rows.optJSONObject(i) ?: continue
            val id = o.optString("brs_id").ifBlank { o.optString("table_id") }.ifBlank { "bps-$i" }
            val title = o.optString("title", "").trim()
            if (title.isEmpty()) continue
            val sub = o.optString("subj", o.optString("abstract", "")).replace(Regex("<[^>]+>"), " ").trim()
            val upd = o.optString("rl_date", o.optString("updt_date", ""))
            val link = o.optString("pdf", "").takeIf { it.startsWith("https://") } ?: fallbackUrl
            out.add(BpsItem(id = id, title = title, subtitle = sub.take(160), updated = upd, webUrl = link))
        }
        return out
    }

    /**
     * Queries WHO Global Health Observatory (GHO) OData API (free, no key).
     */
    suspend fun searchWhoIndicators(keyword: String): AppResult<List<WhoIndicatorEntry>> = withContext(Dispatchers.IO) {
        val kw = keyword.trim().replace("'", "")
        if (kw.isEmpty()) return@withContext AppResult.Failure(AppError.RecordValidationFailure("Masukkan kata kunci indikator WHO."))
        val url = "https://ghoapi.azureedge.net/api/Indicator".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("\$filter", "contains(IndicatorName,'$kw')")
            .addQueryParameter("\$top", "20")
            .build().toString()
        executeGet(url) { body ->
            val arr = JSONObject(body).optJSONArray("value") ?: return@executeGet emptyList()
            val out = mutableListOf<WhoIndicatorEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val code = o.optString("IndicatorCode", "").trim()
                val name = o.optString("IndicatorName", "").trim()
                if (code.isNotEmpty() && name.isNotEmpty()) out.add(WhoIndicatorEntry(code, name))
            }
            out
        }
    }

    /**
     * Queries Indonesia Satu Data (data.go.id) public CKAN API (no key).
     */
    suspend fun searchDataGoId(keyword: String): AppResult<List<OpenDatasetEntry>> = withContext(Dispatchers.IO) {
        val url = "https://data.go.id/api/3/action/package_search".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("q", keyword.trim())
            .addQueryParameter("rows", "15")
            .build().toString()
        executeGet(url) { body ->
            val results = JSONObject(body).optJSONObject("result")?.optJSONArray("results") ?: return@executeGet emptyList()
            val out = mutableListOf<OpenDatasetEntry>()
            for (i in 0 until results.length()) {
                val o = results.optJSONObject(i) ?: continue
                val title = o.optString("title", "").trim()
                if (title.isEmpty()) continue
                val name = o.optString("name", "")
                val org = o.optJSONObject("organization")?.optString("title", "data.go.id").orEmpty()
                val notes = o.optString("notes", "").replace(Regex("<[^>]+>"), " ").trim()
                out.add(
                    OpenDatasetEntry(
                        id = o.optString("id", "dg-$i"),
                        source = "data.go.id (CKAN)",
                        title = title,
                        organization = org,
                        summary = notes.take(180),
                        webUrl = if (name.isNotBlank()) "https://data.go.id/dataset/$name" else "https://data.go.id"
                    )
                )
            }
            out
        }
    }

    /**
     * Fetches historical annual rainfall (sum mm) or mean temperature (°C) from Open-Meteo Archive API (free, no key).
     */
    suspend fun fetchOpenMeteoAnnualSeries(
        location: ClimateLocation,
        startYear: Int,
        endYear: Int,
        precipitation: Boolean
    ): AppResult<DataSeriesResult> = withContext(Dispatchers.IO) {
        val y0 = startYear.coerceIn(1950, 2025)
        val y1 = endYear.coerceIn(y0, 2025)
        val dailyParam = if (precipitation) "precipitation_sum" else "temperature_2m_mean"
        val url = "https://archive-api.open-meteo.com/v1/archive".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("latitude", location.lat.toString())
            .addQueryParameter("longitude", location.lon.toString())
            .addQueryParameter("start_date", "$y0-01-01")
            .addQueryParameter("end_date", "$y1-12-31")
            .addQueryParameter("daily", dailyParam)
            .addQueryParameter("timezone", "Asia/Jakarta")
            .build().toString()
        executeGet(url) { body ->
            val daily = JSONObject(body).optJSONObject("daily") ?: return@executeGet DataSeriesResult(
                dailyParam, if (precipitation) "Curah Hujan Tahunan (mm)" else "Suhu Rata-rata Tahunan (°C)",
                location.name, dailyParam, emptyList(), "Open-Meteo Archive API"
            )
            val times = daily.optJSONArray("time") ?: JSONArray()
            val vals = daily.optJSONArray(dailyParam) ?: JSONArray()
            val buckets = sortedMapOf<Int, MutableList<Double>>()
            for (i in 0 until minOf(times.length(), vals.length())) {
                val yr = times.optString(i).take(4).toIntOrNull() ?: continue
                if (vals.isNull(i)) continue
                val v = vals.optDouble(i, Double.NaN)
                if (!v.isNaN()) buckets.getOrPut(yr) { mutableListOf() }.add(v)
            }
            val pts = buckets.map { (yr, list) ->
                val agg = if (precipitation) list.sum() else list.average()
                DataPoint(yr, agg)
            }
            DataSeriesResult(
                indicatorCode = dailyParam,
                indicatorName = if (precipitation) "Curah Hujan Tahunan (mm/thn)" else "Suhu Rata-rata Tahunan (°C)",
                countryName = location.name,
                countryCode = "${location.lat},${location.lon}",
                points = pts,
                sourceNote = "Open-Meteo Historical Weather API (ERA5)"
            )
        }
    }

    private fun <T> executeGet(url: String, parser: (String) -> T): AppResult<T> {
        return try {
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 429) return AppResult.Failure(AppError.HttpFailure(429, "Batas permintaan (HTTP 429) tercapai. Tunggu sebentar lalu coba lagi."))
                if (resp.code == 401 || resp.code == 403) {
                    return AppResult.Failure(AppError.HttpFailure(resp.code, "Akses ditolak (HTTP ${resp.code}). Periksa API key Anda."))
                }
                if (!resp.isSuccessful) {
                    return AppResult.Failure(AppError.HttpFailure(resp.code, "Server mengembalikan HTTP ${resp.code}."))
                }
                val bytes = resp.body?.let { readBoundedBytes(it, MAX_BYTES) } ?: return AppResult.Failure(AppError.XmlParseFailure("Respons kosong."))
                if (bytes.size > MAX_BYTES) return AppResult.Failure(AppError.XmlParseFailure("Respons terlalu besar."))
                AppResult.Success(parser(String(bytes, Charsets.UTF_8)))
            }
        } catch (_: UnknownHostException) {
            AppResult.Failure(AppError.NetworkUnavailable("Tidak ada koneksi internet atau host tidak terjangkau."))
        } catch (_: SocketTimeoutException) {
            AppResult.Failure(AppError.ConnectionTimeout("Koneksi timeout."))
        } catch (e: IOException) {
            AppResult.Failure(AppError.NetworkUnavailable(e.message ?: "Gagal menghubungi server."))
        } catch (e: Exception) {
            AppResult.Failure(AppError.XmlParseFailure(e.message ?: "Gagal memproses data API."))
        }
    }
}
