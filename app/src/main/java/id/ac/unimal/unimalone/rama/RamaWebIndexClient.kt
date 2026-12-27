package id.ac.unimal.unimalone.rama

import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.domain.AttachmentTier
import id.ac.unimal.unimalone.domain.MetadataSource
import id.ac.unimal.unimalone.domain.PersonName
import id.ac.unimal.unimalone.domain.RamaRecord
import id.ac.unimal.unimalone.domain.RamaStatus
import id.ac.unimal.unimalone.network.HttpClientFactory
import id.ac.unimal.unimalone.network.readBoundedBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class RamaDivisionEntry(
    val slug: String,
    val name: String,
    val url: String,
    val facultyName: String
)

data class RamaWebYearsSnapshot(
    val years: List<Int>,
    val fromWeb: Boolean
)

/**
 * Fetches realtime publication years, division structure, and record listings directly
 * from the live EPrints repository web interface (rama.unimal.ac.id/view/).
 */
class RamaWebIndexClient(
    private val httpFactory: HttpClientFactory
) {
    private val globalYearsCache = CachedValue<List<Int>>(TTL_MS = 5 * 60_000L)
    private val divisionsCache = CachedValue<List<RamaDivisionEntry>>(TTL_MS = 10 * 60_000L)
    private val divisionYearsCache = ConcurrentHashMap<String, TimedEntry<List<Int>>>()
    private val recordsCache = ConcurrentHashMap<String, TimedEntry<List<RamaRecord>>>()

    suspend fun fetchGlobalYears(forceRefresh: Boolean = false): RamaWebYearsSnapshot =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                globalYearsCache.get()?.let { return@withContext RamaWebYearsSnapshot(it, fromWeb = true) }
            }
            val html = fetchHtml("${AppConstants.RAMA_BASE_URL}view/year/") ?: return@withContext RamaWebYearsSnapshot(
                emptyList(),
                fromWeb = false
            )
            val years = parseYearLinks(html)
            if (years.isNotEmpty()) {
                globalYearsCache.set(years)
                RamaWebYearsSnapshot(years, fromWeb = true)
            } else {
                RamaWebYearsSnapshot(emptyList(), fromWeb = false)
            }
        }

    suspend fun fetchDivisions(forceRefresh: Boolean = false): List<RamaDivisionEntry> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                divisionsCache.get()?.let { return@withContext it }
            }
            val url = "${AppConstants.RAMA_BASE_URL}view/divisions/"
            val html = fetchHtml(url) ?: return@withContext emptyList()
            val parsed = parseDivisionLinks(html, url)
            if (parsed.isNotEmpty()) {
                divisionsCache.set(parsed)
            }
            parsed
        }

    suspend fun fetchYearsForFilter(
        facultyName: String?,
        prodiName: String?,
        forceRefresh: Boolean = false
    ): RamaWebYearsSnapshot = withContext(Dispatchers.IO) {
        if (facultyName.isNullOrBlank() && prodiName.isNullOrBlank()) {
            return@withContext fetchGlobalYears(forceRefresh)
        }

        val divisions = fetchDivisions(forceRefresh)
        val matched = findBestDivision(divisions, facultyName, prodiName)

        if (matched != null) {
            val cacheKey = matched.slug
            if (!forceRefresh) {
                divisionYearsCache[cacheKey]?.takeIf { !it.isExpired(5 * 60_000L) }?.let {
                    return@withContext RamaWebYearsSnapshot(it.value, fromWeb = true)
                }
            }
            val html = fetchHtml(matched.url)
            if (html != null) {
                val years = parseYearsFromDivisionHtml(html)
                if (years.isNotEmpty()) {
                    divisionYearsCache[cacheKey] = TimedEntry(years)
                    return@withContext RamaWebYearsSnapshot(years, fromWeb = true)
                }
            }
        }

        // Fallback to global web year index if division slug could not be resolved
        fetchGlobalYears(forceRefresh)
    }

    suspend fun fetchLiveRecords(
        facultyName: String?,
        prodiName: String?,
        year: Int?,
        forceRefresh: Boolean = false
    ): List<RamaRecord> = withContext(Dispatchers.IO) {
        val targetYear = year ?: return@withContext emptyList()
        val divisions = if (!facultyName.isNullOrBlank() || !prodiName.isNullOrBlank()) {
            fetchDivisions(forceRefresh = false)
        } else {
            emptyList()
        }
        val matched = findBestDivision(divisions, facultyName, prodiName)
        val targetUrl = when {
            matched != null -> "${matched.url.trimEnd('/')}/$targetYear.html"
            !prodiName.isNullOrBlank() -> "${AppConstants.RAMA_BASE_URL}view/year/$targetYear.html"
            else -> "${AppConstants.RAMA_BASE_URL}view/year/$targetYear.html"
        }

        if (!forceRefresh) {
            recordsCache[targetUrl]?.takeIf { !it.isExpired(3 * 60_000L) }?.let { return@withContext it.value }
        }

        val html = fetchHtml(targetUrl) ?: return@withContext emptyList()
        val parsed = parseEprintEntries(
            html = html,
            fallbackProdi = matched?.name ?: prodiName,
            fallbackYear = targetYear
        )
        val filtered = if (!prodiName.isNullOrBlank() && matched == null) {
            val needle = normalizeForMatch(prodiName)
            parsed.filter { rec ->
                rec.prodiName?.let { normalizeForMatch(it).contains(needle) } == true ||
                    normalizeForMatch(rec.titleClean).contains(needle)
            }
        } else {
            parsed
        }
        if (filtered.isNotEmpty()) {
            recordsCache[targetUrl] = TimedEntry(filtered)
        }
        filtered
    }

    fun clearCaches() {
        globalYearsCache.clear()
        divisionsCache.clear()
        divisionYearsCache.clear()
        recordsCache.clear()
    }

    private fun fetchHtml(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
                .get()
                .build()
            httpFactory.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body ?: return null
                val bytes = readBoundedBytes(body, MAX_VIEW_HTML_BYTES)
                String(bytes, Charsets.UTF_8)
            }
        } catch (_: Exception) {
            null
        }
    }

    private class TimedEntry<T>(val value: T, val createdAtMs: Long = System.currentTimeMillis()) {
        fun isExpired(ttlMs: Long): Boolean = System.currentTimeMillis() - createdAtMs > ttlMs
    }

    private class CachedValue<T>(private val TTL_MS: Long) {
        @Volatile
        private var entry: TimedEntry<T>? = null
        fun get(): T? = entry?.takeIf { !it.isExpired(TTL_MS) }?.value
        fun set(value: T) { entry = TimedEntry(value) }
        fun clear() { entry = null }
    }

    companion object {
        private const val MAX_VIEW_HTML_BYTES = 4L * 1024L * 1024L
        private val MIN_VALID_YEAR = 1980

        private val YEAR_HREF_REGEX = Regex(
            """href\s*=\s*["'](?:[^"']*/)?(\d{4})\.html(?:[?#][^"']*)?["']""",
            RegexOption.IGNORE_CASE
        )
        private val ANCHOR_REGEX = Regex(
            """<a\b[^>]*href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        private val PARAGRAPH_REGEX = Regex(
            """<(?:p|div)\b[^>]*(?:class\s*=\s*["'][^"']*ep_view_citation[^"']*["'])?[^>]*>(.*?)</(?:p|div)>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        private val EPRINT_URL_REGEX = Regex(
            """(?:https?://rama\.unimal\.ac\.id)?/(?:id/eprint/)?(\d{1,8})/?$""",
            RegexOption.IGNORE_CASE
        )
        private val YEAR_IN_PARENS_REGEX = Regex("""\((\d{4})\)""")
        private val TAG_REGEX = Regex("""<[^>]+>""")
        private val WHITESPACE_REGEX = Regex("""\s+""")

        private val GENERIC_WORDS = listOf(
            "program studi", "prodi", "jurusan", "fakultas",
            "d3", "s1", "s2", "s3", "diploma", "sarjana", "magister", "doktor",
            "ilmu", "dan"
        )

        fun parseYearLinks(html: String): List<Int> {
            val maxYear = Calendar.getInstance().get(Calendar.YEAR) + 1
            return YEAR_HREF_REGEX.findAll(html)
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .filter { it in MIN_VALID_YEAR..maxYear }
                .distinct()
                .sortedDescending()
                .toList()
        }

        fun parseYearsFromDivisionHtml(html: String): List<Int> {
            val maxYear = Calendar.getInstance().get(Calendar.YEAR) + 1
            val fromLinks = parseYearLinks(html)
            if (fromLinks.size >= 2) return fromLinks

            val combined = LinkedHashSet<Int>()
            combined.addAll(fromLinks)
            YEAR_IN_PARENS_REGEX.findAll(stripTags(html)).forEach { match ->
                val y = match.groupValues[1].toIntOrNull()
                if (y != null && y in MIN_VALID_YEAR..maxYear) combined.add(y)
            }
            return combined.sortedDescending()
        }

        fun parseDivisionLinks(html: String, baseUrl: String): List<RamaDivisionEntry> {
            val base = baseUrl.trimEnd('/') + "/"
            val seenSlugs = LinkedHashSet<String>()
            val out = mutableListOf<RamaDivisionEntry>()

            ANCHOR_REGEX.findAll(html).forEach { match ->
                val rawHref = match.groupValues[1].trim()
                val label = cleanHtmlText(match.groupValues[2])
                if (label.length < 3 || label.length > 140) return@forEach
                if (rawHref.startsWith("#") || rawHref.startsWith("javascript:", true) ||
                    rawHref.startsWith("mailto:", true) || rawHref.contains("?") ||
                    rawHref.endsWith(".html", true) || rawHref.startsWith("..") ||
                    rawHref.contains("/cgi/", true)
                ) return@forEach

                val absoluteUrl = when {
                    rawHref.startsWith("https://rama.unimal.ac.id/view/divisions/", true) -> rawHref
                    rawHref.startsWith("/view/divisions/", true) -> "https://rama.unimal.ac.id$rawHref"
                    rawHref.startsWith("http", true) || rawHref.startsWith("/") -> return@forEach
                    else -> base + rawHref.trimStart('/')
                }

                val slug = absoluteUrl
                    .substringAfter("/view/divisions/", "")
                    .trim('/')
                if (slug.isEmpty() || slug.equals("index", true)) return@forEach
                if (!seenSlugs.add(slug)) return@forEach

                val lowerLabel = label.lowercase(Locale.ROOT)
                if (lowerLabel in setOf("up", "home", "browse", "login", "divisions", "divisi", "beranda")) {
                    return@forEach
                }

                out += RamaDivisionEntry(
                    slug = slug,
                    name = label,
                    url = absoluteUrl.trimEnd('/') + "/",
                    facultyName = RamaFacultyMapper.resolveFaculty(
                        prodiName = label,
                        prodiCode = slug,
                        setSpecs = listOf(slug)
                    )
                )
            }
            return out
        }

        fun findBestDivision(
            divisions: List<RamaDivisionEntry>,
            facultyName: String?,
            prodiName: String?
        ): RamaDivisionEntry? {
            if (divisions.isEmpty()) return null

            if (!prodiName.isNullOrBlank()) {
                val target = normalizeForMatch(prodiName)
                divisions.firstOrNull { normalizeForMatch(it.name) == target }?.let { return it }
                divisions.firstOrNull {
                    val d = normalizeForMatch(it.name)
                    d.isNotEmpty() && target.isNotEmpty() && (d.contains(target) || target.contains(d))
                }?.let { return it }
            }

            if (!facultyName.isNullOrBlank()) {
                val targetFac = normalizeForMatch(facultyName)
                divisions.firstOrNull { normalizeForMatch(it.name) == targetFac }?.let { return it }
                divisions.firstOrNull {
                    val d = normalizeForMatch(it.name)
                    d.isNotEmpty() && targetFac.isNotEmpty() && (d.contains(targetFac) || targetFac.contains(d))
                }?.let { return it }
                divisions.firstOrNull { it.facultyName == facultyName }?.let { return it }
            }

            return null
        }

        fun parseEprintEntries(
            html: String,
            fallbackProdi: String?,
            fallbackYear: Int?
        ): List<RamaRecord> {
            val seenIds = LinkedHashSet<Long>()
            val out = mutableListOf<RamaRecord>()
            val blocks = PARAGRAPH_REGEX.findAll(html).map { it.groupValues[1] }.toList()
                .ifEmpty { listOf(html) }

            for (block in blocks) {
                val links = ANCHOR_REGEX.findAll(block).toList()
                val match = links.firstOrNull { link ->
                    EPRINT_URL_REGEX.matches(link.groupValues[1].trim())
                } ?: continue

                val rawHref = match.groupValues[1].trim()
                val eprintId = EPRINT_URL_REGEX.find(rawHref)?.groupValues?.get(1)?.toLongOrNull() ?: continue
                if (!seenIds.add(eprintId)) continue

                val titleRaw = cleanHtmlText(match.groupValues[2])
                if (titleRaw.length < 4) continue
                val (cleanTitle, isOcrNoisy) = RamaNormalizer.normalizeTitle(titleRaw)

                val plainBlock = cleanHtmlText(block)
                val beforeTitle = plainBlock.substringBefore(titleRaw, "").trim().trimEnd('.', ',')
                val year = YEAR_IN_PARENS_REGEX.find(plainBlock)?.groupValues?.get(1)?.toIntOrNull()
                    ?: fallbackYear

                val authorText = beforeTitle
                    .replace(Regex("""\(\d{4}\).*$"""), "")
                    .trim()
                    .trimEnd(',', '.', ';')
                val authors = if (authorText.isNotEmpty() && authorText.length <= 160) {
                    authorText.split(Regex("""\s*(?:;|,\s+and\s+|\s+dan\s+)\s*"""))
                        .map { it.trim() }
                        .filter { it.length >= 2 }
                        .take(5)
                        .map { RamaNormalizer.normalizePersonName(it) }
                } else {
                    emptyList()
                }

                val canonicalUrl = "https://rama.unimal.ac.id/$eprintId/"
                val oaiId = "oai:rama.unimal.ac.id:$eprintId"

                out += RamaRecord(
                    oaiIdentifier = oaiId,
                    eprintId = eprintId,
                    datestampUtc = year?.let { "$it-01-01T00:00:00Z" }.orEmpty(),
                    isDeleted = false,
                    status = RamaStatus.PUBLISHED,
                    recordType = "thesis",
                    qualificationLevel = null,
                    qualificationName = null,
                    prodiCode = null,
                    prodiName = fallbackProdi,
                    titleRaw = titleRaw,
                    titleClean = cleanTitle,
                    titleIsOcrNoisy = isOcrNoisy,
                    abstractRaw = null,
                    abstractClean = null,
                    authors = authors,
                    advisors = emptyList(),
                    subjects = emptyList(),
                    setSpecs = emptyList(),
                    dateRaw = year?.toString(),
                    issuedRaw = year?.toString(),
                    publicationYear = year,
                    eprintUrl = canonicalUrl,
                    attachments = emptyList(),
                    tier = AttachmentTier.METADATA_ONLY,
                    source = MetadataSource.UKETD_DC,
                    isBookmarked = false
                )
            }
            return out
        }

        private fun normalizeForMatch(input: String): String {
            var s = input.lowercase(Locale.ROOT)
                .replace(Regex("""[^a-z0-9\s]"""), " ")
            GENERIC_WORDS.forEach { word ->
                s = s.replace(Regex("""\b${Regex.escape(word)}\b"""), " ")
            }
            return s.replace(WHITESPACE_REGEX, " ").trim()
        }

        private fun stripTags(html: String): String =
            TAG_REGEX.replace(html, " ")

        private fun cleanHtmlText(html: String): String =
            decodeHtmlEntities(stripTags(html))
                .replace(WHITESPACE_REGEX, " ")
                .trim()

        private fun decodeHtmlEntities(input: String): String {
            return input
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&nbsp;", " ")
                .replace(Regex("""&#(\d+);""")) { m ->
                    m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
                }
        }
    }
}
