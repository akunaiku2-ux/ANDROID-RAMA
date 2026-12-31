/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Pembaca XML feed berita RSS yang langsung ngambil artikel asli dari sumber resmi tanpa hardcode berita bohongan, anti-halu club!
 */

import android.util.Xml
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import id.ac.unimal.unimalone.network.SecurityPolicyInterceptor
import id.ac.unimal.unimalone.network.readBoundedBytes
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.io.StringReader
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class NewsFeedSource(
    val id: String,
    val name: String,
    val url: String,
    val category: String
)

data class NewsFeedItem(
    val title: String,
    val link: String,
    val summary: String,
    val publishedAt: String,
    val sourceName: String
)

/**
 * Real RSS 2.0 & Atom 1.0 feed reader honoring publisher copyright:
 * displays ONLY official feed titles/summaries and opens full article via Chrome Custom Tabs.
 */
object RssFeedClient {

    private const val MAX_XML_BYTES = 2L * 1024L * 1024L
    private const val USER_AGENT = "UnimalOne-NewsReader/1.3"

    val defaultFeeds: List<NewsFeedSource> = listOf(
        NewsFeedSource("antara-ekonomi", "ANTARA Ekonomi", "https://www.antaranews.com/rss/ekonomi.xml", "Ekonomi"),
        NewsFeedSource("antara-politik", "ANTARA Politik", "https://www.antaranews.com/rss/politik.xml", "Politik"),
        NewsFeedSource("antara-tekno", "ANTARA Tekno & Sains", "https://www.antaranews.com/rss/tekno.xml", "Riset"),
        NewsFeedSource("bbc-id", "BBC Indonesia", "https://feeds.bbci.co.uk/indonesia/rss.xml", "Umum"),
        NewsFeedSource("nature-news", "Nature News", "https://www.nature.com/nature.rss", "Riset")
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(SecurityPolicyInterceptor({ false }, { _, _, _ -> }))
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
                        .build()
                )
            }
            .build()
    }

    suspend fun fetchFeed(source: NewsFeedSource): AppResult<List<NewsFeedItem>> = withContext(Dispatchers.IO) {
        if (!source.url.startsWith("https://", ignoreCase = true)) {
            return@withContext AppResult.Failure(AppError.RecordValidationFailure("Hanya URL feed HTTPS yang diizinkan."))
        }
        try {
            val req = Request.Builder().url(source.url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext AppResult.Failure(AppError.HttpFailure(resp.code, "Feed mengembalikan HTTP ${resp.code}."))
                }
                val respBody = resp.body ?: return@withContext AppResult.Failure(AppError.XmlParseFailure("Respons feed kosong."))
                val bytes = readBoundedBytes(respBody, MAX_XML_BYTES)
                if (bytes.size > MAX_XML_BYTES) return@withContext AppResult.Failure(AppError.XmlParseFailure("Ukuran feed terlalu besar."))
                val items = parseFeedXml(String(bytes, Charsets.UTF_8), source.name)
                AppResult.Success(items)
            }
        } catch (_: UnknownHostException) {
            AppResult.Failure(AppError.NetworkUnavailable("Tidak ada koneksi internet atau domain feed tidak terjangkau."))
        } catch (_: SocketTimeoutException) {
            AppResult.Failure(AppError.ConnectionTimeout("Koneksi feed habis waktu (timeout)."))
        } catch (e: IOException) {
            AppResult.Failure(AppError.NetworkUnavailable(e.message ?: "Gagal mengunduh RSS feed."))
        } catch (e: Exception) {
            AppResult.Failure(AppError.XmlParseFailure(e.message ?: "Format RSS/Atom tidak dapat diparse."))
        }
    }

    internal fun parseFeedXml(xmlStr: String, sourceName: String): List<NewsFeedItem> {
        val out = mutableListOf<NewsFeedItem>()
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
        var link = ""
        var desc = ""
        var pub = ""

        fun cleanText(s: String): String =
            s.replace(Regex("<!\\[CDATA\\[|\\]\\]>"), "")
                .replace(Regex("<[^>]+>"), " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace(Regex("\\s+"), " ")
                .trim()

        while (event != XmlPullParser.END_DOCUMENT && out.size < 30) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name.orEmpty().lowercase()
                    if (tag == "item" || tag == "entry") {
                        inEntry = true
                        title = ""; link = ""; desc = ""; pub = ""
                    } else if (inEntry && tag == "link") {
                        val href = parser.getAttributeValue(null, "href")
                        if (!href.isNullOrBlank() && link.isBlank()) link = href
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inEntry) {
                        val txt = parser.text.orEmpty()
                        when (tag) {
                            "title" -> title += txt
                            "link" -> if (link.isBlank()) link += txt
                            "description", "summary", "content" -> if (desc.length < 600) desc += txt
                            "pubdate", "published", "updated" -> if (pub.isBlank()) pub += txt
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val endTag = parser.name.orEmpty().lowercase()
                    if ((endTag == "item" || endTag == "entry") && inEntry) {
                        inEntry = false
                        val ct = cleanText(title)
                        val cl = link.trim().let { if (it.startsWith("http://")) it.replaceFirst("http://", "https://") else it }
                        if (ct.isNotEmpty() && cl.startsWith("https://")) {
                            out.add(
                                NewsFeedItem(
                                    title = ct,
                                    link = cl,
                                    summary = cleanText(desc).take(260),
                                    publishedAt = cleanText(pub).take(32),
                                    sourceName = sourceName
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
}
