package com.example.data.repository

import android.text.Html
import android.util.Xml
import com.example.data.local.dao.NewsArticleDao
import com.example.data.local.entity.NewsArticleEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

class NewsRepository(
    private val okHttpClient: OkHttpClient,
    private val newsDao: NewsArticleDao
) {
    val cachedNews: Flow<List<NewsArticleEntity>> = newsDao.observeTop5()

    private val fastMetadataClient: OkHttpClient = okHttpClient.newBuilder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun getTop5Once(): List<NewsArticleEntity> = newsDao.getTop5Once()

    /**
     * Fetches up to 5 up-to-date local/regional PT-BR news stories including
     * headline, concise summary description, and thumbnail photo.
     * Automatically refreshes if cache is older than 20 min, empty, missing descriptions, or region changed.
     */
    suspend fun refreshIfDue(regionQuery: String, force: Boolean = false): Result<List<NewsArticleEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val now = System.currentTimeMillis()
                val cleanQuery = regionQuery.trim()
                val lastFetched = newsDao.getLastFetchedAt() ?: 0L
                val existing = newsDao.getTop5Once()
                val sameRegion = existing.firstOrNull()?.queryTag.orEmpty().equals(cleanQuery, ignoreCase = true)
                val hasRichContent = existing.any { it.description.isNotBlank() }

                if (!force && existing.isNotEmpty() && sameRegion && hasRichContent && (now - lastFetched) < REFRESH_CADENCE_MS) {
                    return@runCatching existing
                }

                // 1. Primary: Bing News PT-BR RSS (provides clean summary descriptions + <News:Image> thumbnails)
                var articles = fetchBingNewsRss(cleanQuery, now)

                // 2. Fallback / Supplement: Google News PT-BR RSS or G1 headlines if Bing returned fewer than 3
                if (articles.size < 3) {
                    val googleItems = fetchGoogleNewsRss(cleanQuery, now)
                    val g1Items = if (googleItems.isEmpty()) fetchG1Rss(cleanQuery, now) else emptyList()
                    val merged = (articles + googleItems + g1Items)
                        .distinctBy { it.title.lowercase(Locale.ROOT) }
                        .take(5)
                    articles = merged
                }

                // 3. Enrich any item missing a summary or photo via fast OG meta extraction
                val enriched = enrichArticlesWithImagesAndSummaries(articles.take(5))

                if (enriched.isNotEmpty()) {
                    newsDao.replaceAll5(enriched)
                    enriched
                } else {
                    existing
                }
            }
        }

    private fun fetchBingNewsRss(regionQuery: String, fetchedAt: Long): List<NewsArticleEntity> {
        val url = if (regionQuery.isNotBlank()) {
            val encoded = URLEncoder.encode("$regionQuery noticias", "UTF-8")
            "https://www.bing.com/news/search?q=$encoded&format=rss&mkt=pt-BR&setlang=pt-BR"
        } else {
            "https://www.bing.com/news/search?q=Brasil+ultimas+noticias&format=rss&mkt=pt-BR&setlang=pt-BR"
        }
        val xml = executeGet(url) ?: return emptyList()
        return parseRssFeed(xml, regionQuery, fetchedAt, defaultSource = "Bing Notícias")
    }

    private fun fetchGoogleNewsRss(regionQuery: String, fetchedAt: Long): List<NewsArticleEntity> {
        val url = if (regionQuery.isNotBlank()) {
            val encoded = URLEncoder.encode(regionQuery, "UTF-8")
            "https://news.google.com/rss/search?q=$encoded&hl=pt-BR&gl=BR&ceid=BR:pt-419"
        } else {
            "https://news.google.com/rss?hl=pt-BR&gl=BR&ceid=BR:pt-419"
        }
        val xml = executeGet(url) ?: return emptyList()
        return parseRssFeed(xml, regionQuery, fetchedAt, defaultSource = "Google Notícias")
    }

    private fun fetchG1Rss(regionQuery: String, fetchedAt: Long): List<NewsArticleEntity> {
        val xml = executeGet("https://g1.globo.com/rss/g1/") ?: return emptyList()
        return parseRssFeed(xml, regionQuery, fetchedAt, defaultSource = "G1")
    }

    private fun executeGet(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) SmartDeck/1.3.5")
            .header("Cache-Control", "no-cache")
            .get()
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    private fun parseRssFeed(
        xml: String,
        queryTag: String,
        fetchedAt: Long,
        defaultSource: String
    ): List<NewsArticleEntity> {
        if (xml.isBlank()) return emptyList()
        val results = mutableListOf<NewsArticleEntity>()
        runCatching {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            var insideItem = false
            var rawTitle = ""
            var rawDesc = ""
            var imageUrl = ""
            var link = ""
            var pubDate = ""
            var source = ""

            while (eventType != XmlPullParser.END_DOCUMENT && results.size < 8) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name?.lowercase(Locale.ROOT).orEmpty()
                        when {
                            tag == "item" -> {
                                insideItem = true
                                rawTitle = ""
                                rawDesc = ""
                                imageUrl = ""
                                link = ""
                                pubDate = ""
                                source = ""
                            }
                            insideItem && tag == "title" -> {
                                rawTitle = runCatching { parser.nextText() }.getOrDefault("").trim()
                            }
                            insideItem && tag == "description" -> {
                                rawDesc = runCatching { parser.nextText() }.getOrDefault("").trim()
                            }
                            insideItem && tag == "link" -> {
                                link = runCatching { parser.nextText() }.getOrDefault("").trim()
                            }
                            insideItem && tag == "pubdate" -> {
                                pubDate = runCatching { parser.nextText() }.getOrDefault("").trim()
                            }
                            insideItem && (tag == "source" || tag == "news:source") -> {
                                source = runCatching { parser.nextText() }.getOrDefault("").trim()
                            }
                            insideItem && (tag == "news:image" || tag == "image") -> {
                                val textImg = runCatching { parser.nextText() }.getOrDefault("").trim()
                                if (textImg.startsWith("http")) imageUrl = textImg
                            }
                            insideItem && (tag == "media:content" || tag == "media:thumbnail" || tag == "enclosure") -> {
                                val attrUrl = parser.getAttributeValue(null, "url").orEmpty().trim()
                                if (attrUrl.startsWith("http") && imageUrl.isBlank()) {
                                    imageUrl = attrUrl
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("item", ignoreCase = true) && insideItem) {
                            insideItem = false
                            val extractedImgFromDesc = extractImgFromHtml(rawDesc)
                            val resolvedImage = imageUrl.ifBlank { extractedImgFromDesc.orEmpty() }
                            val cleanTitle = cleanHeadline(rawTitle, source)
                            val resolvedSource = source.ifBlank { extractSourceFromTitle(rawTitle) ?: defaultSource }
                            val cleanDesc = cleanSummary(rawDesc, cleanTitle)

                            if (cleanTitle.isNotBlank()) {
                                results.add(
                                    NewsArticleEntity(
                                        title = cleanTitle,
                                        description = cleanDesc,
                                        imageUrl = normalizeImageUrl(resolvedImage),
                                        source = resolvedSource,
                                        link = unwrapBingOrGoogleLink(link),
                                        pubDate = formatRssTime(pubDate),
                                        queryTag = queryTag,
                                        fetchedAtMillis = fetchedAt
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        }
        return results.take(5)
    }

    private suspend fun enrichArticlesWithImagesAndSummaries(
        list: List<NewsArticleEntity>
    ): List<NewsArticleEntity> = coroutineScope {
        list.map { article ->
            async {
                if ((article.imageUrl.isNotBlank() && article.description.length >= 28) || article.link.isBlank()) {
                    article.copy(
                        description = article.description.ifBlank {
                            "Acompanhe os detalhes desta notícia publicada por ${article.source}."
                        }
                    )
                } else {
                    val scraped = runCatching { fetchOgMetadata(article.link) }.getOrNull()
                    article.copy(
                        imageUrl = article.imageUrl.ifBlank { scraped?.first.orEmpty() },
                        description = article.description.ifBlank {
                            scraped?.second?.takeIf { it.isNotBlank() }
                                ?: "Confira os detalhes completos desta matéria em ${article.source}."
                        }
                    )
                }
            }
        }.awaitAll()
    }

    private fun fetchOgMetadata(pageUrl: String): Pair<String, String>? {
        val req = Request.Builder()
            .url(pageUrl)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) SmartDeck/1.3.5")
            .get()
            .build()
        return fastMetadataClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val html = resp.body?.string()?.take(65_000).orEmpty()
            val ogImage = Regex(
                """<meta[^>]+(?:property|name)=["'](?:og:image|twitter:image)["'][^>]+content=["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.getOrNull(1).orEmpty()
            val ogDesc = Regex(
                """<meta[^>]+(?:property|name)=["'](?:og:description|description)["'][^>]+content=["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.getOrNull(1).orEmpty()
            normalizeImageUrl(ogImage) to stripHtml(ogDesc).take(220)
        }
    }

    private fun extractImgFromHtml(rawHtml: String): String? {
        return Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(rawHtml)?.groupValues?.getOrNull(1)
    }

    private fun normalizeImageUrl(raw: String): String {
        val trimmed = raw.trim().replace("&amp;", "&")
        val normalized = when {
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("http://") -> "https://${trimmed.removePrefix("http://")}"
            else -> trimmed
        }
        if (!normalized.startsWith("https://")) return ""
        return normalized
    }

    private fun unwrapBingOrGoogleLink(rawLink: String): String {
        val urlParam = Regex("""[?&]url=([^&]+)""").find(rawLink)?.groupValues?.getOrNull(1)
        return if (!urlParam.isNullOrBlank()) {
            runCatching { java.net.URLDecoder.decode(urlParam, "UTF-8") }.getOrDefault(rawLink)
        } else rawLink
    }

    private fun cleanSummary(rawDesc: String, title: String): String {
        val plain = stripHtml(rawDesc)
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (plain.isBlank() || plain.equals(title, ignoreCase = true)) return ""
        val trimmed = if (plain.startsWith(title, ignoreCase = true)) {
            plain.removePrefix(title).trim(' ', '-', '·', ':')
        } else {
            plain
        }
        return if (trimmed.length > 220) trimmed.take(217).trimEnd() + "..." else trimmed
    }

    private fun stripHtml(raw: String): String {
        if (raw.isBlank()) return ""
        return Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString().trim()
    }

    private fun cleanHeadline(rawTitle: String, source: String): String {
        val trimmed = stripHtml(rawTitle).trim()
        if (source.isNotBlank() && trimmed.endsWith(" - $source")) {
            return trimmed.removeSuffix(" - $source").trim()
        }
        val dashIdx = trimmed.lastIndexOf(" - ")
        return if (dashIdx > 20) trimmed.substring(0, dashIdx).trim() else trimmed
    }

    private fun extractSourceFromTitle(rawTitle: String): String? {
        val idx = rawTitle.lastIndexOf(" - ")
        return if (idx in 21 until rawTitle.length - 3) {
            rawTitle.substring(idx + 3).trim().takeIf { it.isNotBlank() }
        } else null
    }

    private fun formatRssTime(rawDate: String): String {
        if (rawDate.isBlank()) return "Agora"
        return runCatching {
            val inFmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH)
            val date = inFmt.parse(rawDate) ?: return@runCatching rawDate.take(16)
            SimpleDateFormat("HH:mm · dd/MM", Locale("pt", "BR")).format(date)
        }.getOrElse { rawDate.take(16) }
    }

    companion object {
        const val REFRESH_CADENCE_MS = 20L * 60L * 1000L
    }
}
