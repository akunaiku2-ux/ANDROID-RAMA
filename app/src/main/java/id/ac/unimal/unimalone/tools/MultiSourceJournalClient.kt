/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Klien pencari jurnal gabungan lintas OpenAlex, Crossref, DOAJ, arXiv, PubMed, dan lainnya dengan laporan status jujur tiap sumber tanpa data palsu.
 */

import android.util.Xml
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import id.ac.unimal.unimalone.network.SecurityPolicyInterceptor
import id.ac.unimal.unimalone.network.readBoundedBytes
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.io.StringReader
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max

enum class JournalSource(
    val label: String,
    val requiresKey: Boolean = false,
    val attribution: String? = null
) {
    OPENALEX("OpenAlex"),
    CROSSREF("Crossref"),
    DOAJ("DOAJ v4"),
    ARXIV("arXiv", attribution = "Thank you to arXiv for use of its open access interoperability."),
    EUROPE_PMC("Europe PMC"),
    PUBMED("PubMed"),
    OPENAIRE("OpenAIRE Graph"),
    SEMANTIC_SCHOLAR("Semantic Scholar", requiresKey = false),
    SPRINGER("Springer API", requiresKey = true),
    ELSEVIER("Elsevier API", requiresKey = true)
}

enum class PublisherFilter(val label: String, val doiPrefix: String?) {
    ALL("Semua", null),
    ELSEVIER("Elsevier", "10.1016"),
    WILEY("Wiley", "10.1002"),
    TAYLOR_FRANCIS("T&F", "10.1080"),
    SAGE("SAGE", "10.1177"),
    CAMBRIDGE("CUP", "10.1017"),
    OXFORD("OUP", "10.1093"),
    SPRINGER("Springer", "10.1007"),
    IEEE("IEEE", "10.1109"),
    MDPI("MDPI", "10.3390")
}

enum class AccessStatus(val badgeLabel: String) {
    OPEN_ACCESS("Open Access"),
    GREEN_OA("Green OA (Unpaywall)"),
    SUBSCRIPTION("Berlangganan — Buka di Penerbit"),
    UNKNOWN("Status Akses Tidak Diketahui")
}

data class MultiSourceArticle(
    val id: String,
    val source: JournalSource,
    val sourcesFoundIn: List<JournalSource>,
    val title: String,
    val authors: List<String>,
    val year: Int?,
    val venue: String?,
    val publisherName: String?,
    val citedByCount: Int,
    val doi: String?,
    val landingUrl: String?,
    val openAccessPdfUrl: String?,
    val abstractText: String?,
    val accessStatus: AccessStatus,
    val isRetracted: Boolean = false,
    val isApcFree: Boolean? = null
)

data class MultiSourceSearchReport(
    val articles: List<MultiSourceArticle>,
    val sourceErrors: Map<JournalSource, String>,
    val notices: List<String>,
    val rawCountBeforeDedup: Int
)

data class DeepLinkPortal(
    val label: String,
    val url: String
)

/**
 * Real HTTPS multi-source scholarly search client.
 * Zero mock data, strict rate limiting for arXiv (1 req/3s) and PubMed/S2,
 * honest HTTP 401/403/429 handling, and DOI + title-similarity deduplication.
 */
object MultiSourceJournalClient {

    private const val MAX_BYTES = 4L * 1024L * 1024L
    private const val USER_AGENT = "UnimalOne-AcademicWorkbench/1.3 (mailto:academic-tools@unimal.ac.id)"

    private val arxivMutex = Mutex()
    private var lastArxivRequestMs = 0L

    private val pubmedMutex = Mutex()
    private var lastPubmedRequestMs = 0L

    private val s2Mutex = Mutex()
    private var lastS2RequestMs = 0L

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
                        .header("Accept", "application/json, application/atom+xml, text/xml;q=0.9, */*;q=0.5")
                        .build()
                )
            }
            .build()
    }

    fun buildExternalDeepLinks(query: String): List<DeepLinkPortal> {
        val enc = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        return listOf(
            DeepLinkPortal("Google Scholar", "https://scholar.google.com/scholar?q=$enc"),
            DeepLinkPortal("Garuda Kemdiktisaintek", "https://garuda.kemdiktisaintek.go.id/documents?q=$enc"),
            DeepLinkPortal("SINTA", "https://sinta.kemdiktisaintek.go.id/journals?q=$enc")
        )
    }

    fun normalizeDoi(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .removePrefix("https://doi.org/")
            .removePrefix("http://doi.org/")
            .removePrefix("https://dx.doi.org/")
            .removePrefix("doi:")
            .trim()
            .lowercase(Locale.ROOT)
        return cleaned.takeIf { it.startsWith("10.") && it.contains('/') }
    }

    private fun titleTokens(title: String): Set<String> =
        title.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 }
            .toSet()

    internal fun titleSimilarity(a: String, b: String): Double {
        val ta = titleTokens(a)
        val tb = titleTokens(b)
        if (ta.isEmpty() || tb.isEmpty()) return 0.0
        val inter = ta.intersect(tb).size.toDouble()
        val union = ta.union(tb).size.toDouble()
        return inter / max(1.0, union)
    }

    /**
     * Deduplicates articles across sources by normalized DOI first, then Jaccard title similarity >= 0.86.
     */
    fun deduplicate(items: List<MultiSourceArticle>): List<MultiSourceArticle> {
        val out = mutableListOf<MultiSourceArticle>()
        val byDoi = mutableMapOf<String, Int>()

        items.forEach { art ->
            val normDoi = normalizeDoi(art.doi)
            val existingIdx = when {
                normDoi != null && byDoi.containsKey(normDoi) -> byDoi[normDoi]
                else -> out.indexOfFirst { existing ->
                    (normDoi == null || normalizeDoi(existing.doi) == null) &&
                        titleSimilarity(existing.title, art.title) >= 0.86
                }.takeIf { it >= 0 }
            }

            if (existingIdx == null) {
                val idx = out.size
                out.add(art.copy(doi = normDoi ?: art.doi))
                if (normDoi != null) byDoi[normDoi] = idx
            } else {
                val prev = out[existingIdx]
                val mergedSources = (prev.sourcesFoundIn + art.sourcesFoundIn).distinct()
                val betterPdf = prev.openAccessPdfUrl ?: art.openAccessPdfUrl
                val betterAbstract = if ((prev.abstractText?.length ?: 0) >= (art.abstractText?.length ?: 0)) prev.abstractText else art.abstractText
                val betterAccess = when {
                    prev.accessStatus == AccessStatus.OPEN_ACCESS || art.accessStatus == AccessStatus.OPEN_ACCESS -> AccessStatus.OPEN_ACCESS
                    prev.accessStatus == AccessStatus.GREEN_OA || art.accessStatus == AccessStatus.GREEN_OA -> AccessStatus.GREEN_OA
                    else -> prev.accessStatus
                }
                out[existingIdx] = prev.copy(
                    sourcesFoundIn = mergedSources,
                    citedByCount = max(prev.citedByCount, art.citedByCount),
                    openAccessPdfUrl = betterPdf,
                    abstractText = betterAbstract,
                    venue = prev.venue ?: art.venue,
                    publisherName = prev.publisherName ?: art.publisherName,
                    doi = prev.doi ?: normDoi,
                    accessStatus = betterAccess,
                    isRetracted = prev.isRetracted || art.isRetracted,
                    isApcFree = prev.isApcFree ?: art.isApcFree
                )
            }
        }
        return out
    }

    suspend fun searchMultiSource(
        query: String,
        sources: Set<JournalSource>,
        publisher: PublisherFilter = PublisherFilter.ALL,
        yearFrom: Int? = null,
        openAccessOnly: Boolean = false,
        openAlexKey: String? = null,
        ncbiKey: String? = null,
        semanticScholarKey: String? = null,
        springerKey: String? = null,
        elsevierKey: String? = null,
        elsevierInstToken: String? = null
    ): MultiSourceSearchReport = withContext(Dispatchers.IO) {
        val collected = mutableListOf<MultiSourceArticle>()
        val errors = linkedMapOf<JournalSource, String>()
        val notices = mutableListOf<String>()

        if (JournalSource.ARXIV in sources) {
            notices.add("Thank you to arXiv for use of its open access interoperability.")
        }
        if (JournalSource.DOAJ in sources) {
            notices.add("DOAJ v4 menampilkan maks 1.000 hasil publik per jendela pencarian.")
        }

        sources.forEach { src ->
            val res: AppResult<List<MultiSourceArticle>> = when (src) {
                JournalSource.OPENALEX -> searchOpenAlex(query, publisher, yearFrom, openAccessOnly, openAlexKey)
                JournalSource.CROSSREF -> searchCrossref(query, publisher, yearFrom)
                JournalSource.DOAJ -> searchDoajV4(query)
                JournalSource.ARXIV -> searchArxiv(query)
                JournalSource.EUROPE_PMC -> searchEuropePmc(query, openAccessOnly)
                JournalSource.PUBMED -> searchPubMed(query, ncbiKey)
                JournalSource.OPENAIRE -> searchOpenAireGraph(query)
                JournalSource.SEMANTIC_SCHOLAR -> searchSemanticScholar(query, semanticScholarKey)
                JournalSource.SPRINGER -> searchSpringer(query, springerKey)
                JournalSource.ELSEVIER -> searchElsevier(query, elsevierKey, elsevierInstToken)
            }
            when (res) {
                is AppResult.Success -> collected.addAll(res.data)
                is AppResult.Failure -> errors[src] = res.error.userMessage
            }
        }

        val deduped = deduplicate(collected)
        MultiSourceSearchReport(
            articles = deduped,
            sourceErrors = errors,
            notices = notices,
            rawCountBeforeDedup = collected.size
        )
    }

    private suspend fun searchOpenAlex(
        query: String,
        publisher: PublisherFilter,
        yearFrom: Int?,
        openAccessOnly: Boolean,
        apiKey: String?
    ): AppResult<List<MultiSourceArticle>> {
        val urlBuilder = "https://api.openalex.org/works".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("search", query)
            .addQueryParameter("per-page", "15")
            .addQueryParameter("select", "id,title,publication_year,cited_by_count,doi,authorships,primary_location,open_access,abstract_inverted_index,is_retracted")
        val filters = mutableListOf<String>()
        if (openAccessOnly) filters.add("is_oa:true")
        if (yearFrom != null) filters.add("publication_year:>=$yearFrom")
        if (publisher.doiPrefix != null) filters.add("primary_location.source.publisher_lineage:all|*")
        if (filters.isNotEmpty() && !(filters.size == 1 && filters[0].contains("publisher_lineage"))) {
            urlBuilder.addQueryParameter("filter", filters.filterNot { it.contains("publisher_lineage") }.joinToString(","))
        }
        if (!apiKey.isNullOrBlank()) urlBuilder.addQueryParameter("api_key", apiKey.trim())

        return executeGet(urlBuilder.build().toString()) { body ->
            val list = parseOpenAlexWorksMulti(body)
            if (publisher.doiPrefix != null) {
                val filtered = list.filter { it.doi?.startsWith(publisher.doiPrefix) == true }
                if (filtered.isNotEmpty()) filtered else list
            } else list
        }
    }

    internal fun parseOpenAlexWorksMulti(jsonStr: String): List<MultiSourceArticle> {
        val root = JSONObject(jsonStr)
        val arr = root.optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<MultiSourceArticle>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val title = o.optString("title", "").trim()
            if (title.isEmpty()) continue
            val doi = normalizeDoi(o.optString("doi", "").takeIf { it.isNotBlank() && it != "null" })
            val authorsArr = o.optJSONArray("authorships")
            val authors = mutableListOf<String>()
            if (authorsArr != null) {
                for (j in 0 until authorsArr.length()) {
                    val name = authorsArr.optJSONObject(j)?.optJSONObject("author")?.optString("display_name", "").orEmpty()
                    if (name.isNotBlank()) authors.add(name)
                }
            }
            val loc = o.optJSONObject("primary_location")
            val venue = loc?.optJSONObject("source")?.optString("display_name", "")?.takeIf { it.isNotBlank() && it != "null" }
            val landing = loc?.optString("landing_page_url", "")?.takeIf { it.isNotBlank() && it != "null" }
                ?: doi?.let { "https://doi.org/$it" }
            val oa = o.optJSONObject("open_access")
            val isOa = oa?.optBoolean("is_oa", false) == true
            val oaPdf = oa?.optString("oa_url", "")?.takeIf { it.isNotBlank() && it != "null" }
            val abs = reconstructAbstract(o.optJSONObject("abstract_inverted_index"))
            out.add(
                MultiSourceArticle(
                    id = o.optString("id", doi ?: "oa-$i"),
                    source = JournalSource.OPENALEX,
                    sourcesFoundIn = listOf(JournalSource.OPENALEX),
                    title = title,
                    authors = authors,
                    year = o.optInt("publication_year", 0).takeIf { it > 1800 },
                    venue = venue,
                    publisherName = null,
                    citedByCount = o.optInt("cited_by_count", 0),
                    doi = doi,
                    landingUrl = landing,
                    openAccessPdfUrl = oaPdf,
                    abstractText = abs,
                    accessStatus = if (isOa || oaPdf != null) AccessStatus.OPEN_ACCESS else AccessStatus.SUBSCRIPTION,
                    isRetracted = o.optBoolean("is_retracted", false)
                )
            )
        }
        return out
    }

    private fun reconstructAbstract(inv: JSONObject?): String? {
        if (inv == null) return null
        val words = sortedMapOf<Int, String>()
        val keys = inv.keys()
        while (keys.hasNext()) {
            val w = keys.next()
            val posArr = inv.optJSONArray(w) ?: continue
            for (k in 0 until posArr.length()) {
                val p = posArr.optInt(k, -1)
                if (p >= 0) words[p] = w
            }
        }
        return words.values.joinToString(" ").trim().takeIf { it.isNotEmpty() }
    }

    private suspend fun searchCrossref(
        query: String,
        publisher: PublisherFilter,
        yearFrom: Int?
    ): AppResult<List<MultiSourceArticle>> {
        val urlBuilder = "https://api.crossref.org/works".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("query", query)
            .addQueryParameter("rows", "15")
        val filters = mutableListOf<String>()
        publisher.doiPrefix?.let { filters.add("prefix:$it") }
        yearFrom?.let { filters.add("from-pub-date:$it") }
        if (filters.isNotEmpty()) {
            urlBuilder.addQueryParameter("filter", filters.joinToString(","))
        }
        return executeGet(urlBuilder.build().toString()) { body -> parseCrossrefWorksList(body) }
    }

    internal fun parseCrossrefWorksList(jsonStr: String): List<MultiSourceArticle> {
        val items = JSONObject(jsonStr).optJSONObject("message")?.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<MultiSourceArticle>()
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val title = o.optJSONArray("title")?.optString(0, "").orEmpty().trim()
            if (title.isEmpty()) continue
            val doi = normalizeDoi(o.optString("DOI", ""))
            val authorsArr = o.optJSONArray("author")
            val authors = mutableListOf<String>()
            if (authorsArr != null) {
                for (j in 0 until authorsArr.length()) {
                    val a = authorsArr.optJSONObject(j) ?: continue
                    val full = listOfNotNull(
                        a.optString("given", "").takeIf { it.isNotBlank() },
                        a.optString("family", "").takeIf { it.isNotBlank() }
                    ).joinToString(" ")
                    if (full.isNotBlank()) authors.add(full)
                }
            }
            val year = o.optJSONObject("published-print")?.optJSONArray("date-parts")?.optJSONArray(0)?.optInt(0, 0)
                ?.takeIf { it > 1800 }
                ?: o.optJSONObject("issued")?.optJSONArray("date-parts")?.optJSONArray(0)?.optInt(0, 0)
                    ?.takeIf { it > 1800 }
            val absRaw = o.optString("abstract", "").replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
            val updateTo = o.optJSONArray("update-to")
            var retracted = false
            if (updateTo != null) {
                for (u in 0 until updateTo.length()) {
                    val ut = updateTo.optJSONObject(u)?.optString("type", "").orEmpty().lowercase(Locale.ROOT)
                    if ("retraction" in ut) retracted = true
                }
            }
            out.add(
                MultiSourceArticle(
                    id = doi ?: "cr-$i",
                    source = JournalSource.CROSSREF,
                    sourcesFoundIn = listOf(JournalSource.CROSSREF),
                    title = title,
                    authors = authors,
                    year = year,
                    venue = o.optJSONArray("container-title")?.optString(0, "")?.takeIf { it.isNotBlank() },
                    publisherName = o.optString("publisher", "").takeIf { it.isNotBlank() },
                    citedByCount = o.optInt("is-referenced-by-count", 0),
                    doi = doi,
                    landingUrl = doi?.let { "https://doi.org/$it" } ?: o.optString("URL", "").takeIf { it.isNotBlank() },
                    openAccessPdfUrl = null,
                    abstractText = absRaw.takeIf { it.isNotEmpty() },
                    accessStatus = AccessStatus.UNKNOWN,
                    isRetracted = retracted
                )
            )
        }
        return out
    }

    private suspend fun searchDoajV4(query: String): AppResult<List<MultiSourceArticle>> {
        val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        val url = "https://doaj.org/api/v4/search/articles/$encoded?pageSize=15&page=1"
        return executeGet(url) { body -> parseDoajV4Json(body) }
    }

    internal fun parseDoajV4Json(jsonStr: String): List<MultiSourceArticle> {
        val arr = JSONObject(jsonStr).optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<MultiSourceArticle>()
        for (i in 0 until arr.length()) {
            val bib = arr.optJSONObject(i)?.optJSONObject("bibjson") ?: continue
            val title = bib.optString("title", "").trim()
            if (title.isEmpty()) continue
            val authorsArr = bib.optJSONArray("author")
            val authors = mutableListOf<String>()
            if (authorsArr != null) {
                for (j in 0 until authorsArr.length()) {
                    val name = authorsArr.optJSONObject(j)?.optString("name", "").orEmpty().trim()
                    if (name.isNotEmpty()) authors.add(name)
                }
            }
            var doi: String? = null
            val ids = bib.optJSONArray("identifier")
            if (ids != null) {
                for (j in 0 until ids.length()) {
                    val idObj = ids.optJSONObject(j) ?: continue
                    if (idObj.optString("type").equals("doi", ignoreCase = true)) {
                        doi = normalizeDoi(idObj.optString("id"))
                    }
                }
            }
            var fullUrl: String? = null
            val links = bib.optJSONArray("link")
            if (links != null) {
                for (j in 0 until links.length()) {
                    val lk = links.optJSONObject(j) ?: continue
                    if (lk.optString("type") == "fulltext") {
                        fullUrl = lk.optString("url").takeIf { it.startsWith("https://") }
                        break
                    }
                }
            }
            val year = bib.optString("year", "").toIntOrNull()
            val journal = bib.optJSONObject("journal")
            out.add(
                MultiSourceArticle(
                    id = arr.optJSONObject(i)?.optString("id", "doaj-$i") ?: "doaj-$i",
                    source = JournalSource.DOAJ,
                    sourcesFoundIn = listOf(JournalSource.DOAJ),
                    title = title,
                    authors = authors,
                    year = year,
                    venue = journal?.optString("title", "")?.takeIf { it.isNotBlank() },
                    publisherName = journal?.optString("publisher", "")?.takeIf { it.isNotBlank() },
                    citedByCount = 0,
                    doi = doi,
                    landingUrl = fullUrl ?: doi?.let { "https://doi.org/$it" },
                    openAccessPdfUrl = fullUrl?.takeIf { it.endsWith(".pdf", ignoreCase = true) },
                    abstractText = bib.optString("abstract", "").trim().takeIf { it.isNotEmpty() },
                    accessStatus = AccessStatus.OPEN_ACCESS,
                    isApcFree = if (journal?.has("apc") == true) !journal.optJSONObject("apc")!!.optBoolean("has_apc", true) else null
                )
            )
        }
        return out
    }

    private suspend fun searchArxiv(query: String): AppResult<List<MultiSourceArticle>> {
        // Strict arXiv policy: max 1 request every 3 seconds
        arxivMutex.withLock {
            val now = System.currentTimeMillis()
            val wait = 3050L - (now - lastArxivRequestMs)
            if (wait > 0) delay(wait)
            lastArxivRequestMs = System.currentTimeMillis()
        }
        val url = "https://export.arxiv.org/api/query".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("search_query", "all:${query.trim()}")
            .addQueryParameter("start", "0")
            .addQueryParameter("max_results", "12")
            .build()
            .toString()
        return executeGet(url) { body -> parseArxivAtomXml(body) }
    }

    internal fun parseArxivAtomXml(xmlStr: String): List<MultiSourceArticle> {
        val out = mutableListOf<MultiSourceArticle>()
        val parser: XmlPullParser = try {
            Xml.newPullParser()
        } catch (_: Throwable) {
            org.xmlpull.v1.XmlPullParserFactory.newInstance().newPullParser()
        }
        parser.setInput(StringReader(xmlStr))
        var event = parser.eventType
        var inEntry = false
        var tag = ""
        var title = ""
        var summary = ""
        var idUrl = ""
        var published = ""
        var authors = mutableListOf<String>()
        var doi: String? = null
        var pdfUrl: String? = null

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name.orEmpty()
                    if (tag == "entry") {
                        inEntry = true
                        title = ""; summary = ""; idUrl = ""; published = ""
                        authors = mutableListOf(); doi = null; pdfUrl = null
                    } else if (inEntry && tag == "link") {
                        val rel = parser.getAttributeValue(null, "rel")
                        val t = parser.getAttributeValue(null, "title")
                        val href = parser.getAttributeValue(null, "href")
                        if (t == "pdf" && !href.isNullOrBlank()) pdfUrl = href.replace("http://", "https://")
                        else if (rel == "alternate" && !href.isNullOrBlank()) idUrl = href.replace("http://", "https://")
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inEntry) {
                        val txt = parser.text.orEmpty()
                        when (tag) {
                            "title" -> title += txt
                            "summary" -> summary += txt
                            "id" -> if (idUrl.isBlank()) idUrl += txt
                            "published" -> published += txt
                            "name" -> if (txt.isNotBlank()) authors.add(txt.trim())
                            "doi" -> doi = normalizeDoi(txt)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "entry" && inEntry) {
                        inEntry = false
                        val cleanTitle = title.replace(Regex("\\s+"), " ").trim()
                        if (cleanTitle.isNotEmpty()) {
                            val yr = published.take(4).toIntOrNull()
                            out.add(
                                MultiSourceArticle(
                                    id = idUrl.trim().ifBlank { "arxiv-${out.size}" },
                                    source = JournalSource.ARXIV,
                                    sourcesFoundIn = listOf(JournalSource.ARXIV),
                                    title = cleanTitle,
                                    authors = authors.toList(),
                                    year = yr,
                                    venue = "arXiv Preprint",
                                    publisherName = "arXiv",
                                    citedByCount = 0,
                                    doi = doi,
                                    landingUrl = idUrl.trim().replace("http://", "https://"),
                                    openAccessPdfUrl = pdfUrl,
                                    abstractText = summary.replace(Regex("\\s+"), " ").trim().takeIf { it.isNotEmpty() },
                                    accessStatus = AccessStatus.OPEN_ACCESS
                                )
                            )
                        }
                    }
                    tag = ""
                }
            }
            event = parser.next()
        }
        return out
    }

    private suspend fun searchEuropePmc(query: String, oaOnly: Boolean): AppResult<List<MultiSourceArticle>> {
        val fullQ = if (oaOnly) "($query) AND OPEN_ACCESS:y" else query
        val url = "https://www.ebi.ac.uk/europepmc/webservices/rest/search".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("query", fullQ)
            .addQueryParameter("format", "json")
            .addQueryParameter("pageSize", "12")
            .addQueryParameter("resultType", "core")
            .build()
            .toString()
        return executeGet(url) { body ->
            val arr = JSONObject(body).optJSONObject("resultList")?.optJSONArray("result") ?: return@executeGet emptyList()
            val out = mutableListOf<MultiSourceArticle>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "").trim().trimEnd('.')
                if (title.isEmpty()) continue
                val doi = normalizeDoi(o.optString("doi", ""))
                val isOa = o.optString("isOpenAccess", "N") == "Y"
                val authors = o.optString("authorString", "").split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val pmcid = o.optString("pmcid", "").takeIf { it.isNotBlank() }
                out.add(
                    MultiSourceArticle(
                        id = o.optString("id", "epmc-$i"),
                        source = JournalSource.EUROPE_PMC,
                        sourcesFoundIn = listOf(JournalSource.EUROPE_PMC),
                        title = title,
                        authors = authors,
                        year = o.optString("pubYear", "").toIntOrNull(),
                        venue = o.optString("journalTitle", "").takeIf { it.isNotBlank() },
                        publisherName = null,
                        citedByCount = o.optInt("citedByCount", 0),
                        doi = doi,
                        landingUrl = doi?.let { "https://doi.org/$it" } ?: pmcid?.let { "https://europepmc.org/article/PMC/$it" },
                        openAccessPdfUrl = pmcid?.takeIf { isOa }?.let { "https://europepmc.org/articles/$it?pdf=render" },
                        abstractText = o.optString("abstractText", "").takeIf { it.isNotBlank() },
                        accessStatus = if (isOa) AccessStatus.OPEN_ACCESS else AccessStatus.SUBSCRIPTION
                    )
                )
            }
            out
        }
    }

    private suspend fun searchPubMed(query: String, apiKey: String?): AppResult<List<MultiSourceArticle>> {
        val minIntervalMs = if (!apiKey.isNullOrBlank()) 110L else 350L
        pubmedMutex.withLock {
            val wait = minIntervalMs - (System.currentTimeMillis() - lastPubmedRequestMs)
            if (wait > 0) delay(wait)
            lastPubmedRequestMs = System.currentTimeMillis()
        }
        val esearchUrl = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esearch.fcgi".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("db", "pubmed")
            .addQueryParameter("retmode", "json")
            .addQueryParameter("retmax", "10")
            .addQueryParameter("term", query)
            .apply { if (!apiKey.isNullOrBlank()) addQueryParameter("api_key", apiKey.trim()) }
            .build().toString()

        val idResult = executeGet(esearchUrl) { body ->
            val idList = JSONObject(body).optJSONObject("esearchresult")?.optJSONArray("idlist") ?: return@executeGet emptyList()
            (0 until idList.length()).mapNotNull { idList.optString(it).takeIf { s -> s.isNotBlank() } }
        }
        val ids = when (idResult) {
            is AppResult.Success -> idResult.data
            is AppResult.Failure -> return idResult
        }
        if (ids.isEmpty()) return AppResult.Success(emptyList())

        val sumUrl = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esummary.fcgi".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("db", "pubmed")
            .addQueryParameter("retmode", "json")
            .addQueryParameter("id", ids.joinToString(","))
            .apply { if (!apiKey.isNullOrBlank()) addQueryParameter("api_key", apiKey.trim()) }
            .build().toString()

        return executeGet(sumUrl) { body ->
            val resultObj = JSONObject(body).optJSONObject("result") ?: return@executeGet emptyList()
            ids.mapNotNull { pmid ->
                val o = resultObj.optJSONObject(pmid) ?: return@mapNotNull null
                val title = o.optString("title", "").trim().trimEnd('.')
                if (title.isEmpty()) return@mapNotNull null
                val authorsArr = o.optJSONArray("authors")
                val authors = mutableListOf<String>()
                if (authorsArr != null) {
                    for (j in 0 until authorsArr.length()) {
                        val n = authorsArr.optJSONObject(j)?.optString("name", "").orEmpty()
                        if (n.isNotBlank()) authors.add(n)
                    }
                }
                val articleIds = o.optJSONArray("articleids")
                var doi: String? = null
                if (articleIds != null) {
                    for (j in 0 until articleIds.length()) {
                        val idObj = articleIds.optJSONObject(j) ?: continue
                        if (idObj.optString("idtype") == "doi") doi = normalizeDoi(idObj.optString("value"))
                    }
                }
                MultiSourceArticle(
                    id = "pmid-$pmid",
                    source = JournalSource.PUBMED,
                    sourcesFoundIn = listOf(JournalSource.PUBMED),
                    title = title,
                    authors = authors,
                    year = o.optString("pubdate", "").take(4).toIntOrNull(),
                    venue = o.optString("fulljournalname", "").takeIf { it.isNotBlank() },
                    publisherName = null,
                    citedByCount = 0,
                    doi = doi,
                    landingUrl = "https://pubmed.ncbi.nlm.nih.gov/$pmid/",
                    openAccessPdfUrl = null,
                    abstractText = null,
                    accessStatus = AccessStatus.UNKNOWN
                )
            }
        }
    }

    private suspend fun searchOpenAireGraph(query: String): AppResult<List<MultiSourceArticle>> {
        // Modern OpenAIRE Graph v2 endpoint (replacing legacy Search API)
        val url = "https://api.openaire.eu/graph/v2/researchProducts".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("search", query)
            .addQueryParameter("pageSize", "12")
            .build().toString()
        return executeGet(url) { body ->
            val arr = JSONObject(body).optJSONArray("results") ?: return@executeGet emptyList()
            val out = mutableListOf<MultiSourceArticle>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("mainTitle", "").trim()
                if (title.isEmpty()) continue
                val authorsArr = o.optJSONArray("authors")
                val authors = mutableListOf<String>()
                if (authorsArr != null) {
                    for (j in 0 until authorsArr.length()) {
                        val a = authorsArr.optJSONObject(j)
                        val fn = a?.optString("fullName", "").orEmpty().trim()
                        if (fn.isNotEmpty()) authors.add(fn)
                    }
                }
                var doi: String? = null
                val pids = o.optJSONArray("pids")
                if (pids != null) {
                    for (j in 0 until pids.length()) {
                        val p = pids.optJSONObject(j) ?: continue
                        if (p.optString("scheme").equals("doi", true)) doi = normalizeDoi(p.optString("value"))
                    }
                }
                val bestAccess = o.optJSONObject("bestAccessRight")?.optString("code", "").orEmpty()
                val isOa = bestAccess.equals("OPEN", true)
                val desc = o.optJSONArray("descriptions")?.optString(0, "")?.trim()
                out.add(
                    MultiSourceArticle(
                        id = o.optString("id", "oaire-$i"),
                        source = JournalSource.OPENAIRE,
                        sourcesFoundIn = listOf(JournalSource.OPENAIRE),
                        title = title,
                        authors = authors,
                        year = o.optString("publicationDate", "").take(4).toIntOrNull(),
                        venue = o.optJSONObject("container")?.optString("name", "")?.takeIf { it.isNotBlank() },
                        publisherName = o.optString("publisher", "").takeIf { it.isNotBlank() },
                        citedByCount = 0,
                        doi = doi,
                        landingUrl = doi?.let { "https://doi.org/$it" },
                        openAccessPdfUrl = null,
                        abstractText = desc?.takeIf { it.isNotEmpty() },
                        accessStatus = if (isOa) AccessStatus.OPEN_ACCESS else AccessStatus.SUBSCRIPTION
                    )
                )
            }
            out
        }
    }

    private suspend fun searchSemanticScholar(query: String, apiKey: String?): AppResult<List<MultiSourceArticle>> {
        s2Mutex.withLock {
            val wait = 1050L - (System.currentTimeMillis() - lastS2RequestMs)
            if (wait > 0) delay(wait)
            lastS2RequestMs = System.currentTimeMillis()
        }
        val url = "https://api.semanticscholar.org/graph/v1/paper/search".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("query", query)
            .addQueryParameter("limit", "10")
            .addQueryParameter("fields", "title,authors,year,venue,citationCount,externalIds,openAccessPdf,abstract,url")
            .build().toString()
        val headers = if (!apiKey.isNullOrBlank()) mapOf("x-api-key" to apiKey.trim()) else emptyMap()
        return executeGet(url, extraHeaders = headers) { body ->
            val arr = JSONObject(body).optJSONArray("data") ?: return@executeGet emptyList()
            val out = mutableListOf<MultiSourceArticle>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "").trim()
                if (title.isEmpty()) continue
                val authorsArr = o.optJSONArray("authors")
                val authors = (0 until (authorsArr?.length() ?: 0)).mapNotNull {
                    authorsArr?.optJSONObject(it)?.optString("name", "")?.takeIf { s -> s.isNotBlank() }
                }
                val doi = normalizeDoi(o.optJSONObject("externalIds")?.optString("DOI"))
                val pdf = o.optJSONObject("openAccessPdf")?.optString("url", "")?.takeIf { it.startsWith("https://") }
                out.add(
                    MultiSourceArticle(
                        id = o.optString("paperId", "s2-$i"),
                        source = JournalSource.SEMANTIC_SCHOLAR,
                        sourcesFoundIn = listOf(JournalSource.SEMANTIC_SCHOLAR),
                        title = title,
                        authors = authors,
                        year = o.optInt("year", 0).takeIf { it > 1800 },
                        venue = o.optString("venue", "").takeIf { it.isNotBlank() },
                        publisherName = null,
                        citedByCount = o.optInt("citationCount", 0),
                        doi = doi,
                        landingUrl = o.optString("url", "").takeIf { it.isNotBlank() } ?: doi?.let { "https://doi.org/$it" },
                        openAccessPdfUrl = pdf,
                        abstractText = o.optString("abstract", "").takeIf { it.isNotBlank() && it != "null" },
                        accessStatus = if (pdf != null) AccessStatus.OPEN_ACCESS else AccessStatus.UNKNOWN
                    )
                )
            }
            out
        }
    }

    private suspend fun searchSpringer(query: String, apiKey: String?): AppResult<List<MultiSourceArticle>> {
        if (apiKey.isNullOrBlank()) {
            return AppResult.Failure(AppError.RecordValidationFailure("API Key Springer Nature belum diisi di menu Kunci API (BYOK)."))
        }
        val url = "https://api.springernature.com/meta/v2/json".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("p", "10")
            .addQueryParameter("api_key", apiKey.trim())
            .build().toString()
        return executeGet(url) { body ->
            val arr = JSONObject(body).optJSONArray("records") ?: return@executeGet emptyList()
            val out = mutableListOf<MultiSourceArticle>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "").trim()
                if (title.isEmpty()) continue
                val creators = o.optJSONArray("creators")
                val authors = (0 until (creators?.length() ?: 0)).mapNotNull {
                    creators?.optJSONObject(it)?.optString("creator", "")?.takeIf { s -> s.isNotBlank() }
                }
                val doi = normalizeDoi(o.optString("doi", ""))
                val isOa = o.optString("openaccess", "false").equals("true", true)
                val urlObj = o.optJSONArray("url")?.optJSONObject(0)?.optString("value", "")
                out.add(
                    MultiSourceArticle(
                        id = doi ?: "sp-$i",
                        source = JournalSource.SPRINGER,
                        sourcesFoundIn = listOf(JournalSource.SPRINGER),
                        title = title,
                        authors = authors,
                        year = o.optString("publicationDate", "").take(4).toIntOrNull(),
                        venue = o.optString("publicationName", "").takeIf { it.isNotBlank() },
                        publisherName = o.optString("publisher", "Springer Nature"),
                        citedByCount = 0,
                        doi = doi,
                        landingUrl = urlObj?.replace("http://", "https://") ?: doi?.let { "https://doi.org/$it" },
                        openAccessPdfUrl = null,
                        abstractText = o.optString("abstract", "").takeIf { it.isNotBlank() },
                        accessStatus = if (isOa) AccessStatus.OPEN_ACCESS else AccessStatus.SUBSCRIPTION
                    )
                )
            }
            out
        }
    }

    private suspend fun searchElsevier(
        query: String,
        apiKey: String?,
        instToken: String?
    ): AppResult<List<MultiSourceArticle>> {
        if (apiKey.isNullOrBlank()) {
            return AppResult.Failure(AppError.RecordValidationFailure("API Key Elsevier belum diisi di menu Kunci API (BYOK)."))
        }
        val url = "https://api.elsevier.com/content/search/scopus".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("query", "TITLE-ABS-KEY($query)")
            .addQueryParameter("count", "10")
            .build().toString()
        val headers = buildMap {
            put("X-ELS-APIKey", apiKey.trim())
            if (!instToken.isNullOrBlank()) put("X-ELS-Insttoken", instToken.trim())
        }
        return executeGet(url, extraHeaders = headers) { body ->
            val arr = JSONObject(body).optJSONObject("search-results")?.optJSONArray("entry") ?: return@executeGet emptyList()
            val out = mutableListOf<MultiSourceArticle>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("dc:title", "").trim()
                if (title.isEmpty()) continue
                val doi = normalizeDoi(o.optString("prism:doi", ""))
                val creator = o.optString("dc:creator", "").takeIf { it.isNotBlank() }
                out.add(
                    MultiSourceArticle(
                        id = doi ?: "els-$i",
                        source = JournalSource.ELSEVIER,
                        sourcesFoundIn = listOf(JournalSource.ELSEVIER),
                        title = title,
                        authors = listOfNotNull(creator),
                        year = o.optString("prism:coverDate", "").take(4).toIntOrNull(),
                        venue = o.optString("prism:publicationName", "").takeIf { it.isNotBlank() },
                        publisherName = "Elsevier",
                        citedByCount = o.optString("citedby-count", "0").toIntOrNull() ?: 0,
                        doi = doi,
                        landingUrl = doi?.let { "https://doi.org/$it" },
                        openAccessPdfUrl = null,
                        abstractText = null,
                        accessStatus = if (o.optString("openaccess", "0") == "1") AccessStatus.OPEN_ACCESS else AccessStatus.SUBSCRIPTION
                    )
                )
            }
            out
        }
    }

    /**
     * Checks Unpaywall for a legal Green/Gold Open Access PDF URL. Requires polite user email.
     */
    suspend fun lookupUnpaywallPdf(doi: String, email: String): AppResult<String?> = withContext(Dispatchers.IO) {
        val norm = normalizeDoi(doi) ?: return@withContext AppResult.Failure(AppError.RecordValidationFailure("DOI tidak valid."))
        if (!email.contains('@')) return@withContext AppResult.Failure(AppError.RecordValidationFailure("Isi email Unpaywall valid di menu Kunci API."))
        val url = "https://api.unpaywall.org/v2/$norm".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("email", email.trim())
            .build().toString()
        executeGet(url) { body ->
            val best = JSONObject(body).optJSONObject("best_oa_location")
            best?.optString("url_for_pdf", "")?.takeIf { it.startsWith("https://") }
                ?: best?.optString("url", "")?.takeIf { it.startsWith("https://") }
        }
    }

    /**
     * Pulls public works from ORCID Public API v3.0.
     */
    suspend fun fetchOrcidWorks(orcid: String): AppResult<List<MultiSourceArticle>> = withContext(Dispatchers.IO) {
        val clean = orcid.trim().removePrefix("https://orcid.org/").uppercase(Locale.ROOT)
        if (!Regex("""^\d{4}-\d{4}-\d{4}-\d{3}[\dX]$""").matches(clean)) {
            return@withContext AppResult.Failure(AppError.RecordValidationFailure("Format ORCID tidak valid (contoh: 0000-0002-1825-0097)."))
        }
        val url = "https://pub.orcid.org/v3.0/$clean/works"
        executeGet(url, extraHeaders = mapOf("Accept" to "application/json")) { body ->
            val groups = JSONObject(body).optJSONArray("group") ?: return@executeGet emptyList()
            val out = mutableListOf<MultiSourceArticle>()
            for (i in 0 until groups.length()) {
                val sum = groups.optJSONObject(i)?.optJSONArray("work-summary")?.optJSONObject(0) ?: continue
                val title = sum.optJSONObject("title")?.optJSONObject("title")?.optString("value", "").orEmpty().trim()
                if (title.isEmpty()) continue
                val yr = sum.optJSONObject("publication-date")?.optJSONObject("year")?.optString("value", "")?.toIntOrNull()
                var doi: String? = null
                val extIds = sum.optJSONObject("external-ids")?.optJSONArray("external-id")
                if (extIds != null) {
                    for (j in 0 until extIds.length()) {
                        val ex = extIds.optJSONObject(j) ?: continue
                        if (ex.optString("external-id-type").equals("doi", true)) {
                            doi = normalizeDoi(ex.optString("external-id-value"))
                        }
                    }
                }
                out.add(
                    MultiSourceArticle(
                        id = doi ?: "orcid-$clean-$i",
                        source = JournalSource.OPENALEX,
                        sourcesFoundIn = listOf(JournalSource.OPENALEX),
                        title = title,
                        authors = listOf(clean),
                        year = yr,
                        venue = sum.optJSONObject("journal-title")?.optString("value", "")?.takeIf { it.isNotBlank() },
                        publisherName = null,
                        citedByCount = 0,
                        doi = doi,
                        landingUrl = doi?.let { "https://doi.org/$it" } ?: "https://orcid.org/$clean",
                        openAccessPdfUrl = null,
                        abstractText = null,
                        accessStatus = AccessStatus.UNKNOWN
                    )
                )
            }
            out
        }
    }

    /**
     * Verifies retraction status via Crossref metadata.
     */
    suspend fun checkRetractionStatus(doi: String): AppResult<Boolean> = withContext(Dispatchers.IO) {
        val norm = normalizeDoi(doi) ?: return@withContext AppResult.Failure(AppError.RecordValidationFailure("DOI tidak valid."))
        executeGet("https://api.crossref.org/works/$norm") { body ->
            val msg = JSONObject(body).optJSONObject("message") ?: return@executeGet false
            val updateTo = msg.optJSONArray("update-to")
            if (updateTo != null) {
                for (i in 0 until updateTo.length()) {
                    val t = updateTo.optJSONObject(i)?.optString("type", "").orEmpty().lowercase(Locale.ROOT)
                    if ("retraction" in t) return@executeGet true
                }
            }
            val title = msg.optJSONArray("title")?.optString(0, "").orEmpty().lowercase(Locale.ROOT)
            title.startsWith("retracted:") || title.startsWith("retraction notice")
        }
    }

    private fun <T> executeGet(
        url: String,
        extraHeaders: Map<String, String> = emptyMap(),
        parser: (String) -> T
    ): AppResult<T> {
        return try {
            val req = Request.Builder().url(url).apply {
                extraHeaders.forEach { (k, v) -> header(k, v) }
            }.get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 429) {
                    return AppResult.Failure(AppError.HttpFailure(429, "Batas permintaan (HTTP 429) tercapai. Tunggu sebentar lalu coba lagi."))
                }
                if (resp.code == 401 || resp.code == 403) {
                    return AppResult.Failure(
                        AppError.HttpFailure(resp.code, "Akses ditolak (HTTP ${resp.code}): API key tidak valid atau tidak memiliki hak akses (lacks entitlement). Gunakan OpenAlex/Crossref sebagai fallback.")
                    )
                }
                if (!resp.isSuccessful) {
                    return AppResult.Failure(AppError.HttpFailure(resp.code, "Server mengembalikan HTTP ${resp.code}."))
                }
                val bytes = resp.body?.let { readBoundedBytes(it, MAX_BYTES) } ?: return AppResult.Failure(AppError.XmlParseFailure("Respons kosong."))
                if (bytes.size > MAX_BYTES) return AppResult.Failure(AppError.XmlParseFailure("Respons terlalu besar."))
                AppResult.Success(parser(String(bytes, Charsets.UTF_8)))
            }
        } catch (_: UnknownHostException) {
            AppResult.Failure(AppError.NetworkUnavailable("Tidak ada koneksi internet atau server tidak terjangkau."))
        } catch (_: SocketTimeoutException) {
            AppResult.Failure(AppError.ConnectionTimeout("Koneksi habis waktu (timeout)."))
        } catch (e: IOException) {
            AppResult.Failure(AppError.NetworkUnavailable(e.message ?: "Gagal menghubungi server."))
        } catch (e: Exception) {
            AppResult.Failure(AppError.XmlParseFailure(e.message ?: "Gagal memproses respons API."))
        }
    }
}
