/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Ngolah jaringan sitasi, bobot edge, klaster topik, dan parser JSON VOSviewer buat dipetakan jadi graf interaktif di layar HP.
 */

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import id.ac.unimal.unimalone.network.SecurityPolicyInterceptor
import id.ac.unimal.unimalone.network.readBoundedUtf8
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure Kotlin + real OpenAlex bibliometric engine:
 * - Seed-Paper similarity / prior / derivative graph
 * - Topic cluster bubble map
 * - Publish-or-Perish mini impact metrics (h, g, m, e, hI_norm, AWCR)
 * - VOSviewer JSON network parser
 */
data class BibWorkNode(
    val id: String,
    val title: String,
    val year: Int,
    val citations: Int,
    val authorCount: Int,
    val primaryAuthor: String,
    val doi: String? = null,
    val journal: String? = null,
    val role: String = "Terkait", // Seed | Prior | Derivative | Terkait
    val x: Double = 0.0,
    val y: Double = 0.0,
    val cluster: Int = 0
)

data class BibEdge(
    val fromId: String,
    val toId: String,
    val weight: Double = 1.0
)

data class SeedPaperMapResult(
    val seed: BibWorkNode,
    val nodes: List<BibWorkNode>,
    val edges: List<BibEdge>,
    val fetchedAtLabel: String = "OpenAlex API"
)

data class TopicBubbleItem(
    val id: String,
    val label: String,
    val worksCount: Int,
    val citedByCount: Int,
    val avgCitations: Double,
    val x: Double,
    val y: Double,
    val cluster: Int
)

data class ImpactMetricsResult(
    val papersCount: Int,
    val totalCitations: Int,
    val meanCitations: Double,
    val spanYears: Int,
    val hIndex: Int,
    val gIndex: Int,
    val mQuotient: Double,
    val eIndex: Double,
    val hINorm: Int,
    val awcr: Double,
    val citationsSortedDesc: List<Int>
)

data class VosNetwork(
    val nodes: List<BibWorkNode>,
    val edges: List<BibEdge>,
    val clusterCount: Int
)

object BibliometricsEngine {

    private const val MAX_RESPONSE_BYTES = 4L * 1024L * 1024L

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor(SecurityPolicyInterceptor({ false }, { _, _, _ -> }))
        .build()

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    /**
     * Exact Publish-or-Perish style citation metrics from a list of (citations, authorCount, year).
     * Never invents data; if empty, returns zeros cleanly.
     */
    fun computeImpactMetrics(
        papers: List<Triple<Int, Int, Int>>, // (citations, authorCount, pubYear)
        referenceYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): ImpactMetricsResult {
        if (papers.isEmpty()) {
            return ImpactMetricsResult(0, 0, 0.0, 0, 0, 0, 0.0, 0.0, 0, 0.0, emptyList())
        }
        val sortedCites = papers.map { max(0, it.first) }.sortedDescending()
        val total = sortedCites.sum()
        val mean = total.toDouble() / sortedCites.size

        // h-index: largest h such that at least h papers have >= h citations
        var h = 0
        for (i in sortedCites.indices) {
            if (sortedCites[i] >= i + 1) h = i + 1 else break
        }

        // g-index: largest g such that top g papers together have >= g^2 citations
        var g = 0
        var cumSum = 0L
        for (i in sortedCites.indices) {
            cumSum += sortedCites[i]
            val rank = (i + 1).toLong()
            if (cumSum >= rank * rank) g = i + 1
        }

        val minYear = papers.map { it.third }.filter { it > 1800 }.minOrNull() ?: referenceYear
        val spanYears = max(1, referenceYear - minYear + 1)
        val mQuotient = h.toDouble() / spanYears.toDouble()

        // e-index: sqrt(sum_{i=1..h} (c_i - h))
        val excess = sortedCites.take(h).sumOf { max(0, it - h) }
        val eIndex = sqrt(excess.toDouble())

        // hI,norm: h-index of individually normalized citations (c_i / max(1, authors_i))
        val normSorted = papers.map { (c, a, _) -> max(0, c).toDouble() / max(1, a).toDouble() }.sortedDescending()
        var hINorm = 0
        for (i in normSorted.indices) {
            if (normSorted[i] >= (i + 1).toDouble()) hINorm = i + 1 else break
        }

        // AWCR (Age-Weighted Citation Rate): sum(c_i / max(1, refYear - pubYear + 1))
        val awcr = papers.sumOf { (c, _, y) ->
            val age = max(1, referenceYear - (if (y > 1800) y else referenceYear) + 1)
            max(0, c).toDouble() / age.toDouble()
        }

        return ImpactMetricsResult(
            papersCount = papers.size,
            totalCitations = total,
            meanCitations = mean,
            spanYears = spanYears,
            hIndex = h,
            gIndex = g,
            mQuotient = mQuotient,
            eIndex = eIndex,
            hINorm = hINorm,
            awcr = awcr,
            citationsSortedDesc = sortedCites
        )
    }

    /**
     * Fetch a real Seed-Paper Map (seed + prior referenced works + derivative citing works + related works)
     * from OpenAlex API using DOI or OpenAlex work ID/search query.
     */
    suspend fun fetchSeedPaperMap(
        doiOrQuery: String,
        mailto: String? = null
    ): Result<SeedPaperMapResult> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = doiOrQuery.trim()
                .removePrefix("https://doi.org/")
                .removePrefix("http://doi.org/")
                .removePrefix("doi:")
                .trim()
            require(clean.isNotBlank()) { "Masukkan DOI atau judul makalah terlebih dahulu." }

            val mailParam = mailto?.takeIf { it.contains("@") }?.let { "&mailto=${enc(it)}" }.orEmpty()
            val seedJson: JSONObject = if (clean.startsWith("10.") && clean.contains("/")) {
                getJsonObject("https://api.openalex.org/works/https://doi.org/${enc(clean)}?select=id,title,publication_year,cited_by_count,authorships,doi,primary_location,referenced_works,related_works$mailParam")
            } else if (clean.startsWith("W") && clean.drop(1).all { it.isDigit() }) {
                getJsonObject("https://api.openalex.org/works/$clean?select=id,title,publication_year,cited_by_count,authorships,doi,primary_location,referenced_works,related_works$mailParam")
            } else {
                val res = getJsonObject("https://api.openalex.org/works?search=${enc(clean)}&per-page=1&select=id,title,publication_year,cited_by_count,authorships,doi,primary_location,referenced_works,related_works$mailParam")
                val arr = res.optJSONArray("results") ?: JSONArray()
                if (arr.length() == 0) error("Makalah tidak ditemukan di OpenAlex untuk \"$clean\".")
                arr.getJSONObject(0)
            }

            val seedNode = parseWorkNode(seedJson, role = "Seed", cluster = 0)
            val seedShortId = seedNode.id.substringAfterLast('/')

            val priorIds = mutableListOf<String>()
            val refArr = seedJson.optJSONArray("referenced_works") ?: JSONArray()
            for (i in 0 until min(6, refArr.length())) {
                refArr.optString(i).substringAfterLast('/').takeIf { it.startsWith("W") }?.let { priorIds.add(it) }
            }

            val relatedIds = mutableListOf<String>()
            val relArr = seedJson.optJSONArray("related_works") ?: JSONArray()
            for (i in 0 until min(5, relArr.length())) {
                relArr.optString(i).substringAfterLast('/').takeIf { it.startsWith("W") }?.let { relatedIds.add(it) }
            }

            val priorNodes = if (priorIds.isNotEmpty()) {
                val filter = priorIds.joinToString("|")
                val obj = getJsonObject("https://api.openalex.org/works?filter=openalex:$filter&per-page=6&select=id,title,publication_year,cited_by_count,authorships,doi,primary_location$mailParam")
                val arr = obj.optJSONArray("results") ?: JSONArray()
                (0 until arr.length()).map { parseWorkNode(arr.getJSONObject(it), role = "Prior", cluster = 1) }
            } else emptyList()

            val derivativeNodes = runCatching {
                val obj = getJsonObject("https://api.openalex.org/works?filter=cites:$seedShortId&sort=cited_by_count:desc&per-page=6&select=id,title,publication_year,cited_by_count,authorships,doi,primary_location$mailParam")
                val arr = obj.optJSONArray("results") ?: JSONArray()
                (0 until arr.length()).map { parseWorkNode(arr.getJSONObject(it), role = "Derivative", cluster = 2) }
            }.getOrDefault(emptyList())

            val relatedNodes = if (relatedIds.isNotEmpty()) {
                val filter = relatedIds.joinToString("|")
                runCatching {
                    val obj = getJsonObject("https://api.openalex.org/works?filter=openalex:$filter&per-page=5&select=id,title,publication_year,cited_by_count,authorships,doi,primary_location$mailParam")
                    val arr = obj.optJSONArray("results") ?: JSONArray()
                    (0 until arr.length()).map { parseWorkNode(arr.getJSONObject(it), role = "Terkait", cluster = 3) }
                }.getOrDefault(emptyList())
            } else emptyList()

            // Deduplicate and assign clean deterministic timeline coordinates (X = year, Y = role lane)
            val combined = (listOf(seedNode) + priorNodes + derivativeNodes + relatedNodes)
                .distinctBy { it.id }

            val years = combined.map { it.year }.filter { it > 1800 }
            val minY = years.minOrNull() ?: (seedNode.year - 5)
            val maxY = years.maxOrNull() ?: (seedNode.year + 2)
            val spanY = max(1, maxY - minY).toDouble()

            val roleCounters = mutableMapOf<String, Int>()
            val positioned = combined.map { node ->
                val idx = roleCounters.getOrDefault(node.role, 0)
                roleCounters[node.role] = idx + 1
                val x = if (node.year > 1800) ((node.year - minY) / spanY).coerceIn(0.05, 0.95) else 0.5
                val y = when (node.role) {
                    "Seed" -> 0.50
                    "Prior" -> (0.14 + (idx % 3) * 0.14).coerceIn(0.10, 0.42)
                    "Derivative" -> (0.60 + (idx % 3) * 0.14).coerceIn(0.58, 0.90)
                    else -> (0.20 + idx * 0.15).coerceIn(0.15, 0.88)
                }
                node.copy(x = x, y = y)
            }

            val edges = positioned.filter { it.id != seedNode.id }.map { node ->
                when (node.role) {
                    "Prior" -> BibEdge(fromId = node.id, toId = seedNode.id, weight = 1.0)
                    "Derivative" -> BibEdge(fromId = seedNode.id, toId = node.id, weight = 1.0)
                    else -> BibEdge(fromId = seedNode.id, toId = node.id, weight = 0.5)
                }
            }

            SeedPaperMapResult(
                seed = positioned.first(),
                nodes = positioned,
                edges = edges
            )
        }
    }

    /**
     * Fetch live OpenAlex topic / concept distribution for a search query.
     */
    suspend fun fetchTopicBubbles(
        query: String,
        mailto: String? = null
    ): Result<List<TopicBubbleItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = query.trim()
            require(q.isNotBlank()) { "Masukkan kata kunci topik riset." }
            val mailParam = mailto?.takeIf { it.contains("@") }?.let { "&mailto=${enc(it)}" }.orEmpty()
            val obj = getJsonObject(
                "https://api.openalex.org/works?search=${enc(q)}&group_by=primary_topic.id&per-page=12$mailParam"
            )
            val groups = obj.optJSONArray("group_by") ?: JSONArray()
            if (groups.length() == 0) error("Tidak ada klaster topik ditemukan untuk \"$q\".")

            val items = mutableListOf<TopicBubbleItem>()
            for (i in 0 until min(12, groups.length())) {
                val g = groups.getJSONObject(i)
                val key = g.optString("key")
                val name = g.optString("key_display_name").ifBlank { key.substringAfterLast('/') }
                val count = g.optInt("count", 0)
                if (count <= 0) continue
                // Arrange deterministically in golden-angle spiral so bubbles never pile on one point
                val angle = i * 2.39996
                val radius = 0.14 + 0.30 * sqrt((i + 0.5) / min(12, groups.length()).toDouble())
                val x = (0.5 + radius * kotlin.math.cos(angle)).coerceIn(0.10, 0.90)
                val y = (0.5 + radius * kotlin.math.sin(angle)).coerceIn(0.12, 0.88)
                items.add(
                    TopicBubbleItem(
                        id = key,
                        label = name,
                        worksCount = count,
                        citedByCount = 0,
                        avgCitations = 0.0,
                        x = x,
                        y = y,
                        cluster = i % 5
                    )
                )
            }
            items
        }
    }

    /**
     * Fetch author/query works from OpenAlex to calculate Publish-or-Perish mini metrics.
     */
    suspend fun fetchImpactMetricsForQuery(
        query: String,
        maxWorks: Int = 50,
        mailto: String? = null
    ): Result<Pair<ImpactMetricsResult, List<BibWorkNode>>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = query.trim()
            require(q.isNotBlank()) { "Masukkan nama penulis atau kata kunci." }
            val perPage = maxWorks.coerceIn(10, 100)
            val mailParam = mailto?.takeIf { it.contains("@") }?.let { "&mailto=${enc(it)}" }.orEmpty()
            val obj = getJsonObject(
                "https://api.openalex.org/works?search=${enc(q)}&sort=cited_by_count:desc&per-page=$perPage&select=id,title,publication_year,cited_by_count,authorships,doi,primary_location$mailParam"
            )
            val arr = obj.optJSONArray("results") ?: JSONArray()
            if (arr.length() == 0) error("Tidak ada karya ditemukan di OpenAlex untuk \"$q\".")
            val nodes = (0 until arr.length()).map { parseWorkNode(arr.getJSONObject(it), role = "Terkait", cluster = it % 4) }
            val triples = nodes.map { Triple(it.citations, max(1, it.authorCount), it.year) }
            computeImpactMetrics(triples) to nodes
        }
    }

    /**
     * Parse official VOSviewer JSON network file (`{"network":{"items":[...],"links":[...]}}`).
     */
    fun parseVosViewerJson(jsonText: String): Result<VosNetwork> = runCatching {
        val root = JSONObject(jsonText)
        val network = root.optJSONObject("network") ?: root
        val itemsArr = network.optJSONArray("items") ?: error("Format JSON tidak memiliki array network.items.")
        val linksArr = network.optJSONArray("links") ?: JSONArray()

        val rawNodes = mutableListOf<BibWorkNode>()
        var minX = Double.POSITIVE_INFINITY
        var maxX = Double.NEGATIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY

        for (i in 0 until itemsArr.length()) {
            val itObj = itemsArr.getJSONObject(i)
            val id = itObj.optString("id").ifBlank { "node_$i" }
            val label = itObj.optString("label").ifBlank { id }
            val x = itObj.optDouble("x", 0.0)
            val y = itObj.optDouble("y", 0.0)
            val cluster = itObj.optInt("cluster", 1)
            val weights = itObj.optJSONObject("weights")
            val cites = weights?.optInt("Citations", weights.optInt("Occurrences", weights.optInt("Total link strength", 1))) ?: 1
            if (x.isFinite() && y.isFinite()) {
                minX = min(minX, x); maxX = max(maxX, x)
                minY = min(minY, y); maxY = max(maxY, y)
            }
            rawNodes.add(
                BibWorkNode(
                    id = id,
                    title = label,
                    year = 0,
                    citations = max(0, cites),
                    authorCount = 1,
                    primaryAuthor = "Cluster $cluster",
                    role = "Cluster $cluster",
                    x = x,
                    y = y,
                    cluster = max(0, cluster - 1)
                )
            )
        }

        if (rawNodes.isEmpty()) error("File VOSviewer tidak berisi simpul (items).")
        val spanX = max(1e-6, maxX - minX)
        val spanY = max(1e-6, maxY - minY)
        val normNodes = rawNodes.map { n ->
            n.copy(
                x = if (maxX > minX) (0.08 + ((n.x - minX) / spanX) * 0.84) else 0.5,
                y = if (maxY > minY) (0.10 + ((n.y - minY) / spanY) * 0.80) else 0.5
            )
        }

        val edges = mutableListOf<BibEdge>()
        for (i in 0 until min(linksArr.length(), 400)) {
            val l = linksArr.getJSONObject(i)
            val src = l.optString("source_id").ifBlank { l.optString("source") }
            val tgt = l.optString("target_id").ifBlank { l.optString("target") }
            val w = l.optDouble("strength", 1.0)
            if (src.isNotBlank() && tgt.isNotBlank()) edges.add(BibEdge(src, tgt, max(0.2, w)))
        }

        VosNetwork(
            nodes = normNodes,
            edges = edges,
            clusterCount = normNodes.map { it.cluster }.distinct().size
        )
    }

    /**
     * Build a publication-ready ExportFigureScene for any Bibliometrics network / bubbles / citations.
     */
    fun buildNetworkScene(
        title: String,
        subtitle: String,
        nodes: List<BibWorkNode>,
        edges: List<BibEdge>,
        sourceFootnote: String
    ): ExportFigureScene {
        val w = 360.0
        val h = 230.0
        val padL = 24.0; val padR = 24.0; val padT = 40.0; val padB = 26.0
        val pw = w - padL - padR
        val ph = h - padT - padB

        val byId = nodes.associateBy { it.id }
        val prims = mutableListOf<ExportFigurePrimitive>()
        prims.add(ExportFigurePrimitive.Label(padL, 20.0, title, fontSizePt = 10.0, bold = true))
        prims.add(ExportFigurePrimitive.Label(padL, 31.0, subtitle, fontSizePt = 7.0, isMuted = true))

        edges.forEach { e ->
            val a = byId[e.fromId] ?: return@forEach
            val b = byId[e.toId] ?: return@forEach
            prims.add(
                ExportFigurePrimitive.Line(
                    x1 = padL + a.x * pw,
                    y1 = padT + a.y * ph,
                    x2 = padL + b.x * pw,
                    y2 = padT + b.y * ph,
                    colorIndex = null,
                    strokeWidthPt = (0.5 + min(1.5, e.weight * 0.25)),
                    dashed = e.weight < 0.7
                )
            )
        }

        val maxC = max(1, nodes.maxOfOrNull { it.citations } ?: 1)
        nodes.forEach { n ->
            val cx = padL + n.x * pw
            val cy = padT + n.y * ph
            val r = (3.5 + 5.5 * sqrt(ln(n.citations + 1.0) / ln(maxC + 2.0))).coerceIn(3.5, 11.0)
            prims.add(ExportFigurePrimitive.Circle(cx, cy, r, fillIndex = n.cluster % 5))
            val lbl = if (n.title.length > 20) n.title.take(19) + "…" else n.title
            prims.add(ExportFigurePrimitive.Label(cx, cy + r + 8.0, lbl, fontSizePt = 6.0, anchor = "middle"))
        }

        return ExportFigureScene(
            title = title,
            subtitle = subtitle,
            caption = "$title (${nodes.size} simpul, ${edges.size} relasi).",
            sourceFootnote = sourceFootnote,
            designWidthPt = w,
            designHeightPt = h,
            primitives = prims
        )
    }

    private fun parseWorkNode(obj: JSONObject, role: String, cluster: Int): BibWorkNode {
        val id = obj.optString("id")
        val title = obj.optString("title").ifBlank { "(Tanpa judul)" }
        val year = obj.optInt("publication_year", 0)
        val cites = obj.optInt("cited_by_count", 0)
        val authArr = obj.optJSONArray("authorships") ?: JSONArray()
        val firstAuth = if (authArr.length() > 0) {
            authArr.getJSONObject(0).optJSONObject("author")?.optString("display_name").orEmpty()
        } else ""
        val doi = obj.optString("doi").takeIf { it.isNotBlank() && it != "null" }
        val journal = obj.optJSONObject("primary_location")
            ?.optJSONObject("source")
            ?.optString("display_name")
            ?.takeIf { it.isNotBlank() }

        return BibWorkNode(
            id = id,
            title = title,
            year = year,
            citations = cites,
            authorCount = max(1, authArr.length()),
            primaryAuthor = firstAuth.ifBlank { "Anonim" },
            doi = doi,
            journal = journal,
            role = role,
            cluster = cluster
        )
    }

    private fun getJsonObject(url: String): JSONObject {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "UnimalOne-AcademicApp/1.1 (https://unimal.ac.id)")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("OpenAlex HTTP ${resp.code}: gagal memuat data (${resp.message}).")
            }
            val body = resp.body?.readBoundedUtf8(MAX_RESPONSE_BYTES).orEmpty()
            return JSONObject(body)
        }
    }

    fun formatDecimal(v: Double): String = String.format(Locale.US, "%.2f", v)
}
