/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Klien riset publik awal buat World Bank indicators, preset negara/topik, dan pencarian artikel cepat dengan struktur data yang bersih.
 */

import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import id.ac.unimal.unimalone.network.SecurityPolicyInterceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class JournalArticle(
    val id: String,
    val title: String,
    val authors: List<String>,
    val year: Int?,
    val venue: String?,
    val citedByCount: Int,
    val doi: String?,
    val landingUrl: String?,
    val openAccessPdfUrl: String?,
    val abstractText: String?
)

data class DataPoint(
    val year: Int,
    val value: Double
)

data class DataSeriesResult(
    val indicatorCode: String,
    val indicatorName: String,
    val countryName: String,
    val countryCode: String,
    val points: List<DataPoint>,
    val sourceNote: String = "World Bank Open Data"
)

data class CountryOption(
    val code: String,
    val label: String
)

data class WorldBankTopic(
    val id: String,
    val label: String
)

data class IndicatorPreset(
    val code: String,
    val shortLabel: String,
    val fullName: String,
    val unitHint: String,
    val category: String
)

data class CitationDraft(
    val title: String = "",
    val authors: String = "",
    val year: String = "",
    val container: String = "",
    val volume: String = "",
    val issue: String = "",
    val pages: String = "",
    val publisher: String = "",
    val doi: String = "",
    val url: String = ""
)

enum class JournalSort(val label: String, val apiValue: String) {
    RELEVANCE("Relevansi", "relevance_score:desc"),
    MOST_CITED("Sitasi Terbanyak", "cited_by_count:desc"),
    NEWEST("Terbaru", "publication_date:desc")
}

object PublicResearchClient {

    private const val MAX_JSON_BYTES = 3L * 1024L * 1024L
    private const val USER_AGENT = "UnimalOne-StudentResearch/1.2 (mailto:student-tools@unimal-one.invalid)"

    val countryOptions: List<CountryOption> = listOf(
        CountryOption("IDN", "Indonesia"),
        CountryOption("MYS", "Malaysia"),
        CountryOption("SGP", "Singapura"),
        CountryOption("THA", "Thailand"),
        CountryOption("VNM", "Vietnam"),
        CountryOption("PHL", "Filipina"),
        CountryOption("JPN", "Jepang"),
        CountryOption("KOR", "Korea Selatan"),
        CountryOption("CHN", "Tiongkok"),
        CountryOption("IND", "India"),
        CountryOption("USA", "Amerika Serikat"),
        CountryOption("EAS", "Asia Timur & Pasifik"),
        CountryOption("WLD", "Dunia")
    )

    val worldBankTopics: List<WorldBankTopic> = listOf(
        WorldBankTopic("3", "Ekonomi & Pertumbuhan"),
        WorldBankTopic("19", "Perubahan Iklim"),
        WorldBankTopic("4", "Pendidikan"),
        WorldBankTopic("5", "Energi & Tambang"),
        WorldBankTopic("6", "Lingkungan"),
        WorldBankTopic("8", "Kesehatan"),
        WorldBankTopic("1", "Pertanian"),
        WorldBankTopic("14", "Sains & Teknologi"),
        WorldBankTopic("15", "Perlindungan Sosial"),
        WorldBankTopic("16", "Perkotaan")
    )

    val indicatorPresets: List<IndicatorPreset> = listOf(
        // Ekonomi & Keuangan
        IndicatorPreset("NY.GDP.MKTP.KD.ZG", "Pertumbuhan PDB", "Pertumbuhan PDB tahunan (%)", "%", "Ekonomi"),
        IndicatorPreset("NY.GDP.PCAP.CD", "PDB per Kapita", "PDB per kapita (USD saat ini)", "USD", "Ekonomi"),
        IndicatorPreset("FP.CPI.TOTL.ZG", "Inflasi", "Inflasi harga konsumen tahunan (%)", "%", "Ekonomi"),
        IndicatorPreset("BX.KLT.DINV.WD.GD.ZS", "Investasi Asing (FDI)", "Aliran masuk FDI bersih (% PDB)", "%", "Ekonomi"),
        IndicatorPreset("NE.EXP.GNFS.ZS", "Ekspor Barang & Jasa", "Ekspor barang dan jasa (% PDB)", "%", "Ekonomi"),
        IndicatorPreset("GC.DOD.TOTL.GD.ZS", "Utang Pemerintah", "Utang pemerintah pusat (% PDB)", "%", "Ekonomi"),
        IndicatorPreset("SI.POV.GINI", "Indeks Gini", "Ketimpangan pendapatan (Indeks Gini)", "indeks", "Ekonomi"),
        IndicatorPreset("SL.UEM.TOTL.ZS", "Pengangguran", "Tingkat pengangguran (% angkatan kerja)", "%", "Ekonomi"),

        // Demografi & Sosial
        IndicatorPreset("SP.POP.TOTL", "Jumlah Penduduk", "Total populasi penduduk", "jiwa", "Sosial"),
        IndicatorPreset("SP.POP.GROW", "Pertumbuhan Penduduk", "Laju pertumbuhan penduduk tahunan (%)", "%", "Sosial"),
        IndicatorPreset("SP.URB.TOTL.IN.ZS", "Urbanisasi", "Penduduk perkotaan (% total)", "%", "Sosial"),
        IndicatorPreset("SP.DYN.LE00.IN", "Harapan Hidup", "Angka harapan hidup saat lahir (tahun)", "tahun", "Sosial"),
        IndicatorPreset("SI.POV.DDAY", "Kemiskinan Ekstrem", "Kemiskinan < $2.15/hari (% populasi)", "%", "Sosial"),
        IndicatorPreset("SL.TLF.CACT.ZS", "Partisipasi Kerja", "Tingkat partisipasi angkatan kerja (%)", "%", "Sosial"),

        // Pendidikan & Riset
        IndicatorPreset("SE.TER.ENRR", "Kuliah (APK)", "Angka partisipasi kasar pendidikan tinggi (%)", "%", "Pendidikan"),
        IndicatorPreset("SE.XPD.TOTL.GD.ZS", "Anggaran Pendidikan", "Belanja pendidikan pemerintah (% PDB)", "%", "Pendidikan"),
        IndicatorPreset("SE.ADT.LITR.ZS", "Melek Huruf", "Tingkat melek huruf dewasa (%)", "%", "Pendidikan"),
        IndicatorPreset("GB.XPD.RSDV.GD.ZS", "Anggaran R&D", "Pengeluaran riset & pengembangan (% PDB)", "%", "Pendidikan"),
        IndicatorPreset("IP.PAT.RESD", "Paten Residen", "Permohonan paten oleh penduduk domestik", "paten", "Pendidikan"),

        // Energi & Lingkungan
        IndicatorPreset("EG.FEC.RNEW.ZS", "Energi Terbarukan", "Konsumsi energi terbarukan (% total)", "%", "Lingkungan"),
        IndicatorPreset("EN.GHG.CO2.MT.CE.AR5", "Emisi CO₂ Total", "Total emisi CO₂ (Mt CO₂e)", "Mt", "Lingkungan"),
        IndicatorPreset("AG.LND.FRST.ZS", "Luas Hutan", "Tutupan hutan (% luas daratan)", "%", "Lingkungan"),
        IndicatorPreset("EG.ELC.ACCS.ZS", "Akses Listrik", "Populasi dengan akses listrik (%)", "%", "Lingkungan"),
        IndicatorPreset("EG.USE.PCAP.KG.OE", "Konsumsi Energi", "Penggunaan energi per kapita (kg setara minyak)", "kg", "Lingkungan"),
        IndicatorPreset("EN.ATM.PM25.MC.M3", "Polusi PM2.5", "Paparan rata-rata PM2.5 (µg/m³)", "µg/m³", "Lingkungan"),

        // Pertanian & Kesehatan
        IndicatorPreset("NV.AGR.TOTL.ZS", "Kontribusi Pertanian", "Nilai tambah pertanian (% PDB)", "%", "Pertanian"),
        IndicatorPreset("AG.YLD.CREL.KG", "Produktivitas Padi/Serealia", "Hasil serealia per hektar (kg/ha)", "kg/ha", "Pertanian"),
        IndicatorPreset("SH.XPD.CHEX.GD.ZS", "Belanja Kesehatan", "Total pengeluaran kesehatan (% PDB)", "%", "Kesehatan"),
        IndicatorPreset("SH.DYN.MORT", "Kematian Balita", "Angka kematian balita per 1.000 kelahiran", "per 1000", "Kesehatan"),

        // Teknologi & Infrastruktur
        IndicatorPreset("IT.NET.USER.ZS", "Pengguna Internet", "Persentase pengguna internet (%)", "%", "Teknologi"),
        IndicatorPreset("IT.CEL.SETS.P2", "Langganan Seluler", "Langganan seluler per 100 penduduk", "per 100", "Teknologi"),
        IndicatorPreset("IT.NET.BBND.P2", "Broadband Tetap", "Langganan broadband tetap per 100 penduduk", "per 100", "Teknologi")
    )

    // Strictly cookie-free HTTPS-only client for public zero-key scholarly/open-data APIs
    private val publicClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(SecurityPolicyInterceptor({ false }, { _, _, _ -> }))
            .build()
    }

    suspend fun searchOpenAlexArticles(
        query: String,
        fromYear: Int? = null,
        openAccessOnly: Boolean = false,
        sort: JournalSort = JournalSort.RELEVANCE,
        perPage: Int = 20
    ): AppResult<List<JournalArticle>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) {
            return@withContext AppResult.Failure(AppError.UnexpectedFailure("Masukkan kata kunci pencarian artikel."))
        }
        val urlBuilder = "https://api.openalex.org/works".toHttpUrlOrNull()?.newBuilder()
            ?: return@withContext AppResult.Failure(AppError.UnexpectedFailure("URL pencarian tidak valid."))
        urlBuilder.addQueryParameter("search", clean)
        urlBuilder.addQueryParameter("per-page", perPage.coerceIn(5, 30).toString())
        urlBuilder.addQueryParameter("sort", sort.apiValue)
        val filters = mutableListOf<String>()
        if (fromYear != null) filters.add("from_publication_date:$fromYear-01-01")
        if (openAccessOnly) filters.add("is_oa:true")
        if (filters.isNotEmpty()) {
            urlBuilder.addQueryParameter("filter", filters.joinToString(","))
        }

        when (val raw = executeHttpsGet(urlBuilder.build().toString())) {
            is AppResult.Failure -> raw
            is AppResult.Success -> {
                try {
                    AppResult.Success(parseOpenAlexWorksJson(raw.data))
                } catch (_: Exception) {
                    AppResult.Failure(AppError.UnexpectedFailure("Gagal membaca hasil artikel dari OpenAlex."))
                }
            }
        }
    }

    suspend fun fetchWorldBankIndicator(
        indicatorCode: String,
        countryCode: String = "IDN",
        perPage: Int = 35
    ): AppResult<DataSeriesResult> = withContext(Dispatchers.IO) {
        val cleanCode = indicatorCode.trim().uppercase().replace(Regex("[^A-Z0-9._-]"), "")
        val cleanCountry = countryCode.trim().uppercase().replace(Regex("[^A-Z0-9;]"), "").ifBlank { "IDN" }
        if (cleanCode.length < 3) {
            return@withContext AppResult.Failure(AppError.UnexpectedFailure("Kode indikator World Bank tidak valid."))
        }
        val url = "https://api.worldbank.org/v2/country/$cleanCountry/indicator/$cleanCode"
            .toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("format", "json")
            ?.addQueryParameter("per_page", perPage.coerceIn(5, 65).toString())
            ?.build()
            ?.toString()
            ?: return@withContext AppResult.Failure(AppError.UnexpectedFailure("URL World Bank tidak valid."))

        when (val raw = executeHttpsGet(url)) {
            is AppResult.Failure -> raw
            is AppResult.Success -> {
                try {
                    val parsed = parseWorldBankSeriesJson(raw.data, cleanCode, cleanCountry)
                    if (parsed.points.isEmpty()) {
                        AppResult.Failure(
                            AppError.UnexpectedFailure("Data untuk indikator '$cleanCode' ($cleanCountry) tidak tersedia.")
                        )
                    } else {
                        AppResult.Success(parsed)
                    }
                } catch (_: Exception) {
                    AppResult.Failure(AppError.UnexpectedFailure("Gagal membaca dataset dari World Bank."))
                }
            }
        }
    }

    /**
     * Fetch live indicator catalog straight from World Bank API for a chosen topic ID.
     */
    suspend fun fetchWorldBankTopicCatalog(
        topicId: String,
        categoryLabel: String,
        perPage: Int = 60
    ): AppResult<List<IndicatorPreset>> = withContext(Dispatchers.IO) {
        val cleanId = topicId.trim().filter(Char::isDigit).ifBlank { "3" }
        val url = "https://api.worldbank.org/v2/topic/$cleanId/indicator"
            .toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("format", "json")
            ?.addQueryParameter("per_page", perPage.coerceIn(10, 100).toString())
            ?.build()
            ?.toString()
            ?: return@withContext AppResult.Failure(AppError.UnexpectedFailure("URL katalog World Bank tidak valid."))

        when (val raw = executeHttpsGet(url)) {
            is AppResult.Failure -> raw
            is AppResult.Success -> {
                try {
                    AppResult.Success(parseWorldBankCatalogJson(raw.data, categoryLabel))
                } catch (_: Exception) {
                    AppResult.Failure(AppError.UnexpectedFailure("Gagal memuat katalog indikator World Bank."))
                }
            }
        }
    }

    suspend fun fetchCrossrefByDoi(rawDoi: String): AppResult<CitationDraft> = withContext(Dispatchers.IO) {
        val normalized = rawDoi.trim()
            .removePrefix("https://doi.org/")
            .removePrefix("http://doi.org/")
            .removePrefix("https://dx.doi.org/")
            .removePrefix("http://dx.doi.org/")
            .removePrefix("doi:")
            .removePrefix("DOI:")
            .trim()
        if (!normalized.contains("/") || normalized.length < 5) {
            return@withContext AppResult.Failure(
                AppError.UnexpectedFailure("Format DOI tidak valid. Contoh: 10.1038/s41586-020-2649-2")
            )
        }
        val url = "https://api.crossref.org/works".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addPathSegments(normalized)
            ?.build()
            ?.toString()
            ?: return@withContext AppResult.Failure(AppError.UnexpectedFailure("URL Crossref tidak valid."))

        when (val raw = executeHttpsGet(url)) {
            is AppResult.Failure -> raw
            is AppResult.Success -> {
                try {
                    AppResult.Success(parseCrossrefWorkJson(raw.data, normalized))
                } catch (_: Exception) {
                    AppResult.Failure(AppError.UnexpectedFailure("Metadata DOI tidak ditemukan atau format berubah."))
                }
            }
        }
    }

    internal fun parseWorldBankCatalogJson(jsonStr: String, categoryLabel: String): List<IndicatorPreset> {
        val arr = JSONArray(jsonStr)
        if (arr.length() < 2 || arr.isNull(1)) return emptyList()
        val rows = arr.optJSONArray(1) ?: return emptyList()
        val list = mutableListOf<IndicatorPreset>()
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val code = row.optString("id").trim()
            val name = row.optString("name").trim()
            if (code.isEmpty() || name.isEmpty()) continue
            val short = if (name.length > 38) name.take(36).trimEnd() + "…" else name
            list.add(
                IndicatorPreset(
                    code = code,
                    shortLabel = short,
                    fullName = name,
                    unitHint = row.optString("unit").trim(),
                    category = categoryLabel
                )
            )
        }
        return list
    }

    internal fun parseOpenAlexWorksJson(jsonStr: String): List<JournalArticle> {
        val root = JSONObject(jsonStr)
        val results = root.optJSONArray("results") ?: return emptyList()
        val list = mutableListOf<JournalArticle>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val title = item.optString("title").trim().takeIf { it.isNotEmpty() } ?: continue
            val id = item.optString("id").ifBlank { "oa_$i" }
            val year = item.optInt("publication_year", -1).takeIf { it > 0 }
            val cited = item.optInt("cited_by_count", 0)
            val doi = item.optString("doi").trim().takeIf { it.isNotEmpty() }

            val authorsList = mutableListOf<String>()
            val authorships = item.optJSONArray("authorships")
            if (authorships != null) {
                for (a in 0 until authorships.length()) {
                    val name = authorships.optJSONObject(a)
                        ?.optJSONObject("author")
                        ?.optString("display_name")
                        ?.trim()
                    if (!name.isNullOrEmpty()) authorsList.add(name)
                }
            }

            val primaryLoc = item.optJSONObject("primary_location")
            val venue = primaryLoc?.optJSONObject("source")?.optString("display_name")?.trim()?.takeIf { it.isNotEmpty() }
            val landingUrl = primaryLoc?.optString("landing_page_url")?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                ?: doi?.takeIf { it.startsWith("https://") }
            val oaPdfUrl = item.optJSONObject("open_access")?.optString("oa_url")?.trim()?.takeIf {
                it.startsWith("https://") || it.startsWith("http://")
            } ?: primaryLoc?.optString("pdf_url")?.trim()?.takeIf {
                it.startsWith("https://") || it.startsWith("http://")
            }

            val abstractText = reconstructOpenAlexAbstract(item.optJSONObject("abstract_inverted_index"))

            list.add(
                JournalArticle(
                    id = id,
                    title = title,
                    authors = authorsList,
                    year = year,
                    venue = venue,
                    citedByCount = cited,
                    doi = doi,
                    landingUrl = landingUrl,
                    openAccessPdfUrl = oaPdfUrl,
                    abstractText = abstractText
                )
            )
        }
        return list
    }

    private fun reconstructOpenAlexAbstract(index: JSONObject?): String? {
        if (index == null || index.length() == 0) return null
        val words = sortedMapOf<Int, String>()
        val keys = index.keys()
        while (keys.hasNext()) {
            val word = keys.next()
            val positions = index.optJSONArray(word) ?: continue
            for (p in 0 until positions.length()) {
                val pos = positions.optInt(p, -1)
                if (pos >= 0 && pos < 120) {
                    words[pos] = word
                }
            }
        }
        if (words.isEmpty()) return null
        return words.values.joinToString(" ").trim()
    }

    internal fun parseWorldBankSeriesJson(
        jsonStr: String,
        fallbackCode: String,
        fallbackCountry: String
    ): DataSeriesResult {
        val arr = JSONArray(jsonStr)
        if (arr.length() < 2 || arr.isNull(1)) {
            return DataSeriesResult(
                indicatorCode = fallbackCode,
                indicatorName = fallbackCode,
                countryName = fallbackCountry,
                countryCode = fallbackCountry,
                points = emptyList()
            )
        }
        val rows = arr.optJSONArray(1) ?: JSONArray()
        val points = mutableListOf<DataPoint>()
        var indicatorName = fallbackCode
        var countryName = fallbackCountry

        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val year = row.optString("date").trim().toIntOrNull() ?: continue
            if (row.isNull("value")) continue
            val value = row.optDouble("value", Double.NaN)
            if (value.isNaN() || value.isInfinite()) continue
            row.optJSONObject("indicator")?.optString("value")?.takeIf { it.isNotBlank() }?.let {
                indicatorName = it
            }
            row.optJSONObject("country")?.optString("value")?.takeIf { it.isNotBlank() }?.let {
                countryName = it
            }
            points.add(DataPoint(year = year, value = value))
        }
        return DataSeriesResult(
            indicatorCode = fallbackCode,
            indicatorName = indicatorName,
            countryName = countryName,
            countryCode = fallbackCountry,
            points = points.sortedByDescending { it.year }
        )
    }

    internal fun parseCrossrefWorkJson(jsonStr: String, fallbackDoi: String): CitationDraft {
        val msg = JSONObject(jsonStr).getJSONObject("message")
        val title = msg.optJSONArray("title")?.optString(0)?.trim().orEmpty()
        val container = msg.optJSONArray("container-title")?.optString(0)?.trim().orEmpty()
        val publisher = msg.optString("publisher").trim()
        val volume = msg.optString("volume").trim()
        val issue = msg.optString("issue").trim()
        val pages = msg.optString("page").trim()
        val doi = msg.optString("DOI").trim().ifBlank { fallbackDoi }
        val url = msg.optString("URL").trim().ifBlank { "https://doi.org/$doi" }

        val year = listOf("published-print", "published-online", "issued", "created").firstNotNullOfOrNull { key ->
            msg.optJSONObject(key)
                ?.optJSONArray("date-parts")
                ?.optJSONArray(0)
                ?.optInt(0, -1)
                ?.takeIf { it > 0 }
        }?.toString().orEmpty()

        val authorsList = mutableListOf<String>()
        val authorsArr = msg.optJSONArray("author")
        if (authorsArr != null) {
            for (i in 0 until authorsArr.length()) {
                val a = authorsArr.optJSONObject(i) ?: continue
                val family = a.optString("family").trim()
                val given = a.optString("given").trim()
                val formatted = when {
                    family.isNotEmpty() && given.isNotEmpty() -> "$given $family"
                    family.isNotEmpty() -> family
                    given.isNotEmpty() -> given
                    else -> ""
                }
                if (formatted.isNotEmpty()) authorsList.add(formatted)
            }
        }

        return CitationDraft(
            title = title,
            authors = authorsList.joinToString("; "),
            year = year,
            container = container,
            volume = volume,
            issue = issue,
            pages = pages,
            publisher = publisher,
            doi = doi,
            url = url
        )
    }

    private fun executeHttpsGet(url: String): AppResult<String> {
        if (!url.startsWith("https://", ignoreCase = true)) {
            return AppResult.Failure(AppError.UnexpectedFailure("Koneksi publik wajib menggunakan HTTPS."))
        }
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .get()
                .build()
            publicClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return AppResult.Failure(
                        when (res.code) {
                            404 -> AppError.UnexpectedFailure("Data tidak ditemukan (404).")
                            429 -> AppError.UnexpectedFailure("Terlalu banyak permintaan. Coba beberapa detik lagi.")
                            else -> AppError.HttpFailure(res.code)
                        }
                    )
                }
                val body = res.body ?: return AppResult.Failure(AppError.UnexpectedFailure("Respons kosong dari server."))
                val bytes = body.byteStream().use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(8 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n == -1) break
                        total += n
                        if (total > MAX_JSON_BYTES) throw IOException("Respons melebihi batas ukuran.")
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                }
                AppResult.Success(String(bytes, Charsets.UTF_8))
            }
        } catch (_: SocketTimeoutException) {
            AppResult.Failure(AppError.ConnectionTimeout())
        } catch (_: UnknownHostException) {
            AppResult.Failure(AppError.NetworkUnavailable())
        } catch (e: Exception) {
            AppResult.Failure(AppError.UnexpectedFailure(e.message ?: "Gagal menghubungi layanan data publik."))
        }
    }
}
