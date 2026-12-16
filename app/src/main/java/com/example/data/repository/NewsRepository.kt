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
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) SmartDeck/1.5.1")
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
            var rawContentEncoded = ""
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
                                rawContentEncoded = ""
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
                            insideItem && (tag == "content:encoded" || tag == "encoded") -> {
                                rawContentEncoded = runCatching { parser.nextText() }.getOrDefault("").trim()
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
                                if (isUsableArticleImageUrl(textImg)) imageUrl = textImg
                            }
                            insideItem && (tag == "media:content" || tag == "media:thumbnail" || tag == "enclosure") -> {
                                val typeAttr = parser.getAttributeValue(null, "type").orEmpty().lowercase(Locale.ROOT)
                                val mediumAttr = parser.getAttributeValue(null, "medium").orEmpty().lowercase(Locale.ROOT)
                                val attrUrl = parser.getAttributeValue(null, "url").orEmpty()
                                    .ifBlank { parser.getAttributeValue(null, "href").orEmpty() }
                                    .trim()
                                val looksLikeImage = typeAttr.isBlank() || typeAttr.startsWith("image/") || mediumAttr == "image"
                                if (looksLikeImage && isUsableArticleImageUrl(attrUrl) && imageUrl.isBlank()) {
                                    imageUrl = attrUrl
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("item", ignoreCase = true) && insideItem) {
                            insideItem = false
                            val extractedImgFromBody = extractImgFromHtml(rawContentEncoded)
                                ?: extractImgFromHtml(rawDesc)
                            val resolvedImage = imageUrl.ifBlank { extractedImgFromBody.orEmpty() }
                            val cleanTitle = cleanHeadline(rawTitle, source)
                            val resolvedSource = source.ifBlank { extractSourceFromTitle(rawTitle) ?: defaultSource }
                            val cleanDesc = cleanSummary(rawDesc.ifBlank { rawContentEncoded }, cleanTitle)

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
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) SmartDeck/1.5.1")
            .get()
            .build()
        return fastMetadataClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val finalUrl = resp.request.url.toString()
            val html = resp.body?.string()?.take(200_000).orEmpty()
            val bestImg = extractBestImageFromHtml(html, baseUrl = finalUrl)
            val bestDesc = extractBestDescriptionFromHtml(html)
            bestImg to bestDesc
        }
    }

    internal fun extractBestImageFromHtml(html: String, baseUrl: String = ""): String {
        if (html.isBlank()) return ""

        // 1. Order-independent <meta ...> tags (og:image, twitter:image, etc.)
        val metaTagRegex = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
        val priorityMetaKeys = listOf("og:image:secure_url", "og:image", "twitter:image:src", "twitter:image")
        val metaCandidates = mutableMapOf<String, String>()
        metaTagRegex.findAll(html).forEach { match ->
            val tag = match.value
            val key = extractHtmlAttr(tag, "property")?.lowercase(Locale.ROOT)
                ?: extractHtmlAttr(tag, "name")?.lowercase(Locale.ROOT)
                ?: extractHtmlAttr(tag, "itemprop")?.lowercase(Locale.ROOT)
            val content = extractHtmlAttr(tag, "content")
            if (key != null && !content.isNullOrBlank()) {
                metaCandidates[key] = content
            }
        }
        for (metaKey in priorityMetaKeys) {
            val raw = metaCandidates[metaKey] ?: continue
            val resolved = resolveAndNormalizeImageUrl(raw, baseUrl)
            if (isUsableArticleImageUrl(resolved)) return resolved
        }

        // 2. <link rel="image_src" href="...">
        val linkTagRegex = Regex("""<link\b[^>]*>""", RegexOption.IGNORE_CASE)
        linkTagRegex.findAll(html).forEach { match ->
            val rel = extractHtmlAttr(match.value, "rel")?.lowercase(Locale.ROOT).orEmpty()
            if (rel == "image_src") {
                val href = extractHtmlAttr(match.value, "href").orEmpty()
                val resolved = resolveAndNormalizeImageUrl(href, baseUrl)
                if (isUsableArticleImageUrl(resolved)) return resolved
            }
        }

        // 3. JSON-LD "image" URL
        val jsonLdImg = Regex(
            """"image"\s*:\s*(?:\[\s*)?"([^"]+\.(?:jpg|jpeg|png|webp|avif)[^"]*)"|(?:"image"\s*:\s*\{[^}]*"url"\s*:\s*"([^"]+)")""",
            RegexOption.IGNORE_CASE
        ).find(html)
        val jsonLdRaw = jsonLdImg?.groupValues?.getOrNull(1).orEmpty()
            .ifBlank { jsonLdImg?.groupValues?.getOrNull(2).orEmpty() }
        val resolvedJsonLd = resolveAndNormalizeImageUrl(jsonLdRaw, baseUrl)
        if (isUsableArticleImageUrl(resolvedJsonLd)) return resolvedJsonLd

        // 4. Prefer images inside <article> or <figure>, then full HTML body
        val articleSection = Regex("""<article\b[^>]*>(.*?)</article>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)
        if (!articleSection.isNullOrBlank()) {
            extractImgFromHtml(articleSection, baseUrl)?.let { return it }
        }
        val figureSection = Regex("""<figure\b[^>]*>(.*?)</figure>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)
        if (!figureSection.isNullOrBlank()) {
            extractImgFromHtml(figureSection, baseUrl)?.let { return it }
        }

        return extractImgFromHtml(html, baseUrl).orEmpty()
    }

    private fun extractBestDescriptionFromHtml(html: String): String {
        val metaTagRegex = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
        val map = mutableMapOf<String, String>()
        metaTagRegex.findAll(html).forEach { match ->
            val tag = match.value
            val key = extractHtmlAttr(tag, "property")?.lowercase(Locale.ROOT)
                ?: extractHtmlAttr(tag, "name")?.lowercase(Locale.ROOT)
            val content = extractHtmlAttr(tag, "content")
            if (key != null && !content.isNullOrBlank()) {
                map[key] = content
            }
        }
        val rawDesc = map["og:description"] ?: map["twitter:description"] ?: map["description"] ?: ""
        return stripHtml(rawDesc).take(220)
    }

    private fun extractHtmlAttr(tag: String, attrName: String): String? {
        val pattern = Regex("""\b$attrName\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""", RegexOption.IGNORE_CASE)
        val match = pattern.find(tag) ?: return null
        return match.groupValues.drop(1).firstOrNull { it.isNotBlank() }?.trim()
    }

    private fun extractImgFromHtml(rawHtml: String, baseUrl: String = ""): String? {
        if (rawHtml.isBlank()) return null
        val imgRegex = Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE)
        imgRegex.findAll(rawHtml).forEach { match ->
            val tag = match.value
            val rawCandidates = listOfNotNull(
                extractHtmlAttr(tag, "data-src"),
                extractHtmlAttr(tag, "data-original"),
                extractHtmlAttr(tag, "data-lazy-src"),
                extractHtmlAttr(tag, "src"),
                extractFirstUrlFromSrcset(extractHtmlAttr(tag, "srcset"))
            )
            for (cand in rawCandidates) {
                val resolved = resolveAndNormalizeImageUrl(cand, baseUrl)
                if (isUsableArticleImageUrl(resolved)) return resolved
            }
        }
        return null
    }

    private fun extractFirstUrlFromSrcset(srcset: String?): String? {
        if (srcset.isNullOrBlank()) return null
        return srcset.split(",")
            .map { it.trim().substringBefore(" ").trim() }
            .lastOrNull { it.isNotBlank() }
    }

    private fun resolveAndNormalizeImageUrl(raw: String, baseUrl: String): String {
        val clean = raw.trim().replace("&amp;", "&")
        if (clean.isBlank() || clean.startsWith("data:", ignoreCase = true)) return ""
        val combined = when {
            clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true) -> clean
            clean.startsWith("//") -> "https:$clean"
            baseUrl.isNotBlank() -> runCatching { java.net.URI(baseUrl).resolve(clean).toString() }.getOrDefault(clean)
            else -> clean
        }
        return normalizeImageUrl(combined)
    }

    private fun isUsableArticleImageUrl(url: String): Boolean {
        val lower = url.trim().lowercase(Locale.ROOT)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        if (lower.endsWith(".svg") || lower.contains(".svg?")) return false
        val bannedTokens = listOf(
            "favicon", "logo", "avatar", "sprite", "1x1", "pixel", "blank.gif",
            "spacer", "icon-", "/icons/", "gstatic.com", "googleusercontent.com/j6_cofbog"
        )
        return bannedTokens.none { lower.contains(it) }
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
