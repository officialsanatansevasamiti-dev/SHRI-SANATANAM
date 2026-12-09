package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

class GranthalayRepository(private val context: Context) {
    private val client: OkHttpClient = SanatanamNetworkClient.okHttpClient(context)

    @Volatile
    private var cachedHome: GranthalayHomeData? = null

    fun getCachedHome(): GranthalayHomeData? = cachedHome

    suspend fun fetchHome(forceRefresh: Boolean = false): Result<GranthalayHomeData> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                cachedHome?.let { if (it.hasAnyContent()) return@withContext Result.success(it) }
            }
            val primary = fetchHtmlBlocking(PortalUrls.GRANTHALAY_INDEX)
            val primaryParsed = primary.getOrNull()?.let { parseHomeHtml(it) }
            if (primaryParsed != null && primaryParsed.hasAnyContent()) {
                cachedHome = primaryParsed
                return@withContext Result.success(primaryParsed)
            }

            val secondary = fetchHtmlBlocking(PortalUrls.GRANTHALAY_DASHBOARD)
            val secondaryParsed = secondary.getOrNull()?.let { parseHomeHtml(it) }
            if (secondaryParsed != null && secondaryParsed.hasAnyContent()) {
                cachedHome = secondaryParsed
                return@withContext Result.success(secondaryParsed)
            }

            if (primaryParsed != null) {
                cachedHome = primaryParsed
                Result.success(primaryParsed)
            } else if (secondaryParsed != null) {
                cachedHome = secondaryParsed
                Result.success(secondaryParsed)
            } else {
                cachedHome?.let { Result.success(it) }
                    ?: Result.failure(
                        primary.exceptionOrNull()
                            ?: secondary.exceptionOrNull()
                            ?: IllegalStateException("ग्रंथालय लोड नहीं हो सका।")
                    )
            }
        }

    suspend fun searchBooks(query: String): Result<GranthalayBookGridResult> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val primaryUrl = if (clean.isEmpty()) {
                PortalUrls.GRANTHALAY_SEARCH
            } else {
                "${PortalUrls.GRANTHALAY_SEARCH}?q=$encoded"
            }

            val res = fetchHtmlBlocking(primaryUrl)
            val html = res.getOrNull()
            if (html != null) {
                val parsed = parseBookGridHtml(
                    html = html,
                    fallbackTitle = if (clean.isBlank()) "पुस्तक खोजें" else "\"$clean\" के परिणाम",
                    query = clean,
                    pageUrl = primaryUrl
                )
                if (parsed.books.isNotEmpty() || clean.isBlank()) {
                    return@withContext Result.success(parsed)
                }
                // Try alternate route /granthalay/search?q=... if search.php returned empty shell
                val altUrl = "${PortalUrls.GRANTHALAY_INDEX}search?q=$encoded"
                val altHtml = fetchHtmlBlocking(altUrl).getOrNull()
                if (altHtml != null) {
                    val altParsed = parseBookGridHtml(
                        html = altHtml,
                        fallbackTitle = "\"$clean\" के परिणाम",
                        query = clean,
                        pageUrl = altUrl
                    )
                    if (altParsed.books.isNotEmpty()) {
                        return@withContext Result.success(altParsed)
                    }
                }
                return@withContext Result.success(parsed)
            }
            Result.failure(res.exceptionOrNull() ?: IllegalStateException("खोज असफल रही।"))
        }

    suspend fun fetchBookCollection(
        url: String,
        fallbackTitle: String
    ): Result<GranthalayBookGridResult> = withContext(Dispatchers.IO) {
        val target = resolveGranthalayPageUrl(url).ifBlank { PortalUrls.GRANTHALAY_BOOKS }
        fetchHtmlBlocking(target).map { html ->
            parseBookGridHtml(
                html = html,
                fallbackTitle = fallbackTitle,
                query = "",
                pageUrl = target
            )
        }
    }

    suspend fun fetchHistory(): Result<List<GranthalayHistoryEntry>> = withContext(Dispatchers.IO) {
        val primary = fetchHtmlBlocking(PortalUrls.GRANTHALAY_HISTORY)
        primary.map { html ->
            parseHistoryHtml(html)
        }
    }

    suspend fun fetchBookDetail(
        url: String,
        fallbackTitle: String = "",
        fallbackCover: String = ""
    ): Result<GranthalayBookDetail> = withContext(Dispatchers.IO) {
        val target = resolveGranthalayPageUrl(url)
        if (target.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("पुस्तक का पता अमान्य है।"))
        }
        fetchHtmlBlocking(target).map { html ->
            parseBookDetailHtml(
                html = html,
                bookUrl = target,
                fallbackTitle = fallbackTitle,
                fallbackCover = fallbackCover
            )
        }
    }

    suspend fun fetchAboutInfo(): Result<String> = withContext(Dispatchers.IO) {
        fetchHtmlBlocking(PortalUrls.GRANTHALAY_ABOUT).map { html ->
            val paragraphs = extractReaderParagraphs(html)
            if (paragraphs.isNotEmpty()) {
                paragraphs.joinToString("\n\n")
            } else {
                DEFAULT_GRANTHALAY_ABOUT
            }
        }
    }

    private fun fetchHtmlBlocking(url: String, allowReauth: Boolean = true): Result<String> {
        val request = Request.Builder()
            .url(url)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                val finalPath = response.request.url.encodedPath
                if (finalPath.contains("login.php", ignoreCase = true)) {
                    if (allowReauth && SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                        return@runCatching fetchHtmlBlocking(url, allowReauth = false).getOrThrow()
                    }
                    throw IllegalStateException("कृपया पुनः लॉगिन करें (Session expired)")
                }
                if (!response.isSuccessful && response.code >= 400) {
                    throw IllegalStateException("सर्वर त्रुटि (${response.code})")
                }
                response.body?.string().orEmpty()
            }
        }
    }

    companion object {
        const val DEFAULT_GRANTHALAY_ABOUT =
            "श्री सनातनम् ग्रंथालय एक दिव्य डिजिटल शास्त्र एवं आध्यात्मिक पुस्तकालय है, जहाँ वेद, पुराण, उपनिषद, श्रीरामचरितमानस, श्रीमद्भगवद्गीता, स्तोत्र तथा संतों के अमूल्य ग्रंथ सहज रूप से उपलब्ध हैं।"

        private val SCRIPT_STYLE_REGEX = Regex("(?is)<(script|style|noscript)[^>]*>.*?</\\1>")
        private val TAG_REGEX = Regex("(?is)<[^>]+>")
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val SECTION_BLOCK_REGEX =
            Regex("(?is)<section\\b[^>]*class=[\"'][^\"']*\\bsection-block\\b[^\"']*[\"'][^>]*>(.*?)</section>")
        private val SLIDESHOW_WRAP_REGEX =
            Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bss-wrap\\b[^\"']*[\"'][^>]*>(.*?)</section>|(?is)<div\\b[^>]*class=[\"'][^\"']*\\bss-wrap\\b[^\"']*[\"'][^>]*>(.*?)<div\\b[^>]*class=[\"'][^\"']*\\bformat-buttons-grid\\b")
        private val SLIDE_LINK_REGEX =
            Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bss-slide\\b[^\"']*[\"'][^>]*>(.*?)</div>")
        private val AUTOPLAY_SCRIPT_REGEX =
            Regex("initSanatanamSlider\\s*\\([^,]+,\\s*(\\d+)\\)")
        private val ASPECT_RATIO_REGEX =
            Regex("aspect-ratio\\s*:\\s*(\\d+(?:\\.\\d+)?)\\s*/\\s*(\\d+(?:\\.\\d+)?)")
        private val ANCHOR_REGEX =
            Regex("(?is)<a\\b([^>]*)>(.*?)</a>")
        private val IMG_REGEX =
            Regex("(?is)<img\\b([^>]*)/?>")
        private val ATTR_HREF_REGEX =
            Regex("(?is)\\bhref\\s*=\\s*[\"']([^\"']*)[\"']")
        private val ATTR_SRC_REGEX =
            Regex("(?is)\\bsrc\\s*=\\s*[\"']([^\"']*)[\"']")
        private val ATTR_ALT_REGEX =
            Regex("(?is)\\balt\\s*=\\s*[\"']([^\"']*)[\"']")
        private val ATTR_TITLE_REGEX =
            Regex("(?is)\\btitle\\s*=\\s*[\"']([^\"']*)[\"']")
        private val ATTR_CLASS_REGEX =
            Regex("(?is)\\bclass\\s*=\\s*[\"']([^\"']*)[\"']")

        fun decodeHtmlEntities(input: String): String {
            if (input.isEmpty()) return ""
            var result = input
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&nbsp;", " ")
                .replace("&rsquo;", "’")
                .replace("&lsquo;", "‘")
                .replace("&rdquo;", "”")
                .replace("&ldquo;", "“")
                .replace("&ndash;", "–")
                .replace("&mdash;", "—")
                .replace("&rupee;", "₹")

            result = Regex("&#(\\d+);").replace(result) { match ->
                val code = match.groupValues[1].toIntOrNull()
                if (code != null && code > 0 && code <= 0x10FFFF) {
                    String(Character.toChars(code))
                } else {
                    match.value
                }
            }
            result = Regex("&#x([0-9a-fA-F]+);").replace(result) { match ->
                val code = match.groupValues[1].toIntOrNull(16)
                if (code != null && code > 0 && code <= 0x10FFFF) {
                    String(Character.toChars(code))
                } else {
                    match.value
                }
            }
            return result
        }

        fun stripHtmlTags(raw: String): String {
            if (raw.isBlank()) return ""
            val noScripts = SCRIPT_STYLE_REGEX.replace(raw, " ")
            val noTags = TAG_REGEX.replace(noScripts, " ")
            return decodeHtmlEntities(noTags)
                .replace(WHITESPACE_REGEX, " ")
                .trim()
        }

        fun resolveGranthalayMediaUrl(raw: String): String {
            val clean = decodeHtmlEntities(raw).trim()
            if (clean.isEmpty() || clean.equals("null", ignoreCase = true) || clean.startsWith("data:", ignoreCase = true)) {
                return ""
            }
            return when {
                clean.startsWith("http://", ignoreCase = true) ||
                    clean.startsWith("https://", ignoreCase = true) -> clean
                clean.startsWith("//") -> "https:$clean"
                clean.startsWith("/") -> "${PortalUrls.BASE_URL}$clean"
                clean.startsWith("granthalay/", ignoreCase = true) -> "${PortalUrls.BASE_URL}/$clean"
                else -> "${PortalUrls.GRANTHALAY_INDEX}$clean"
            }
        }

        fun resolveGranthalayPageUrl(raw: String): String {
            val clean = decodeHtmlEntities(raw).trim()
            if (clean.isEmpty() || clean == "#" || clean.startsWith("javascript:", ignoreCase = true)) {
                return ""
            }
            return when {
                clean.startsWith("http://", ignoreCase = true) ||
                    clean.startsWith("https://", ignoreCase = true) -> clean
                clean.startsWith("//") -> "https:$clean"
                clean.startsWith("?") -> "${PortalUrls.GRANTHALAY_INDEX}$clean"
                clean.startsWith("/") -> "${PortalUrls.BASE_URL}$clean"
                clean.startsWith("granthalay/", ignoreCase = true) -> "${PortalUrls.BASE_URL}/$clean"
                else -> "${PortalUrls.GRANTHALAY_INDEX}$clean"
            }
        }

        fun isSangamProfileUrl(url: String): Boolean {
            val lower = url.lowercase()
            return lower.contains("/sangam/")
        }

        fun isGranthalayBookOrCategoryUrl(url: String): Boolean {
            val lower = url.lowercase()
            return lower.contains("/granthalay") && !isSangamProfileUrl(lower)
        }

        fun extractCategoryCode(url: String): String {
            val match = Regex("[?&]cat=([^&#]+)", RegexOption.IGNORE_CASE).find(url)
            return match?.groupValues?.getOrNull(1)?.trim().orEmpty()
        }

        fun parseSlideshow(html: String): GranthalaySlideshow {
            val wrapIdx = html.indexOf("ss-wrap")
            if (wrapIdx < 0) return GranthalaySlideshow()
            val sliceStart = (wrapIdx - 60).coerceAtLeast(0)
            val sliceEndCandidates = listOf(
                html.indexOf("format-buttons-grid", wrapIdx),
                html.indexOf("<section", wrapIdx),
                (wrapIdx + 25000).coerceAtMost(html.length)
            ).filter { it > wrapIdx }
            val sliceEnd = sliceEndCandidates.minOrNull() ?: html.length
            val chunk = html.substring(sliceStart, sliceEnd)

            val aspectMatch = ASPECT_RATIO_REGEX.find(chunk)
            val aspectRatio = if (aspectMatch != null) {
                val w = aspectMatch.groupValues[1].toFloatOrNull() ?: 16f
                val h = aspectMatch.groupValues[2].toFloatOrNull() ?: 7f
                if (w > 0f && h > 0f) (w / h).coerceIn(1.0f, 3.2f) else 16f / 7f
            } else {
                16f / 7f
            }

            val autoMs = AUTOPLAY_SCRIPT_REGEX.find(html)?.groupValues?.getOrNull(1)?.toLongOrNull()
                ?.coerceIn(1800L, 15000L) ?: 4000L

            val slides = mutableListOf<GranthalaySlide>()
            // Split slides cleanly by <div class="ss-slide"> occurrences
            val slideMarkers = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bss-slide\\b[^\"']*[\"'][^>]*>")
                .findAll(chunk)
                .toList()

            for (i in slideMarkers.indices) {
                val start = slideMarkers[i].range.first
                val end = if (i + 1 < slideMarkers.size) slideMarkers[i + 1].range.first else chunk.length
                val slideBlock = chunk.substring(start, end)
                val imgMatch = IMG_REGEX.find(slideBlock) ?: continue
                val imgAttrs = imgMatch.groupValues[1]
                val rawSrc = ATTR_SRC_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty()
                val imageUrl = resolveGranthalayMediaUrl(rawSrc)
                if (imageUrl.isBlank()) continue

                val alt = decodeHtmlEntities(ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty()).trim()
                val hrefRaw = ANCHOR_REGEX.find(slideBlock)?.groupValues?.getOrNull(1)
                    ?.let { ATTR_HREF_REGEX.find(it)?.groupValues?.getOrNull(1) }
                    .orEmpty()
                val linkUrl = resolveGranthalayPageUrl(hrefRaw)

                val caption = alt.ifBlank {
                    Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bss-caption\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(slideBlock)?.groupValues?.getOrNull(1)?.let(::stripHtmlTags).orEmpty()
                }
                slides.add(
                    GranthalaySlide(
                        imageUrl = imageUrl,
                        caption = caption,
                        linkUrl = linkUrl
                    )
                )
            }

            return GranthalaySlideshow(
                slides = slides,
                aspectRatio = aspectRatio,
                autoplayMs = autoMs
            )
        }

        fun parseHomeHtml(html: String): GranthalayHomeData {
            if (html.isBlank()) return GranthalayHomeData()
            val slideshow = parseSlideshow(html)

            var featuredBooks = emptyList<GranthalayBook>()
            var featuredSeeAllUrl = PortalUrls.GRANTHALAY_BOOKS
            var maleDeities = emptyList<GranthalayDeity>()
            var maleDeitiesSeeAllUrl = ""
            var femaleDeities = emptyList<GranthalayDeity>()
            var femaleDeitiesSeeAllUrl = ""
            var followingBooks = emptyList<GranthalayBook>()
            var yourBooks = emptyList<GranthalayBook>()
            var yourBooksSeeAllUrl = PortalUrls.GRANTHALAY_MY_BOOKS
            var authorBlocks = emptyList<GranthalayAuthorBlock>()
            val categoryBlocks = mutableListOf<GranthalayCategoryBlock>()

            val sectionMatches = SECTION_BLOCK_REGEX.findAll(html).toList()
            for (secMatch in sectionMatches) {
                val sectionHtml = secMatch.groupValues[1]
                val headBlock = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bsection-head\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(sectionHtml)?.groupValues?.getOrNull(1).orEmpty()
                val headingText = stripHtmlTags(
                    Regex("(?is)<h[1-4][^>]*>(.*?)</h[1-4]>").find(headBlock)?.groupValues?.getOrNull(1)
                        ?: Regex("(?is)<h[1-4][^>]*>(.*?)</h[1-4]>").find(sectionHtml)?.groupValues?.getOrNull(1)
                        ?: headBlock
                )
                val headLinks = ANCHOR_REGEX.findAll(headBlock).toList()
                val actionUrl = headLinks.lastOrNull()?.let { m ->
                    resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(m.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                }.orEmpty()

                val lowerHead = headingText.lowercase()
                when {
                    lowerHead.contains("featured books") || lowerHead.contains("फ़ीचर्ड") -> {
                        featuredBooks = parseFeaturedBookCards(sectionHtml)
                        if (actionUrl.isNotBlank()) featuredSeeAllUrl = actionUrl
                    }

                    lowerHead.contains("female deities") -> {
                        femaleDeities = parseDeityCards(sectionHtml, isMale = false)
                        if (actionUrl.isNotBlank()) femaleDeitiesSeeAllUrl = actionUrl
                    }

                    Regex("\\bmale\\s+deities\\b").containsMatchIn(lowerHead) -> {
                        maleDeities = parseDeityCards(sectionHtml, isMale = true)
                        if (actionUrl.isNotBlank()) maleDeitiesSeeAllUrl = actionUrl
                    }

                    lowerHead.contains("जिन लेखकों को आप फ़ॉलो") || lowerHead.contains("following") -> {
                        followingBooks = parseMiniBookCards(sectionHtml)
                    }

                    lowerHead.contains("your books") || lowerHead.contains("खरीदी गई पुस्तकें") -> {
                        yourBooks = parseMiniBookCards(sectionHtml)
                        if (actionUrl.isNotBlank()) yourBooksSeeAllUrl = actionUrl
                    }

                    lowerHead.contains("लेखक एवं उनकी पुस्तकें") || lowerHead.contains("authors") -> {
                        authorBlocks = parseAuthorBoxes(sectionHtml)
                    }

                    else -> {
                        val catBooks = parseFeaturedBookCards(sectionHtml)
                            .ifEmpty { parseMiniBookCards(sectionHtml) }
                        if (catBooks.isNotEmpty()) {
                            val cleanTitle = headingText
                                .replace("📂", "")
                                .trim()
                            val headingLinkUrl = headLinks.firstOrNull { m ->
                                m.groupValues[1].contains("section-heading-link", ignoreCase = true) ||
                                    m.groupValues[1].contains("cat=", ignoreCase = true)
                            }?.let { m ->
                                resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(m.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                            }.orEmpty().ifBlank { actionUrl }

                            categoryBlocks.add(
                                GranthalayCategoryBlock(
                                    title = cleanTitle.ifBlank { "श्रेणी" },
                                    categoryCode = extractCategoryCode(headingLinkUrl),
                                    categoryUrl = headingLinkUrl,
                                    books = catBooks
                                )
                            )
                        }
                    }
                }
            }

            return GranthalayHomeData(
                slideshow = slideshow,
                featuredBooks = featuredBooks,
                featuredSeeAllUrl = featuredSeeAllUrl,
                maleDeities = maleDeities,
                maleDeitiesSeeAllUrl = maleDeitiesSeeAllUrl,
                femaleDeities = femaleDeities,
                femaleDeitiesSeeAllUrl = femaleDeitiesSeeAllUrl,
                followingBooks = followingBooks,
                yourBooks = yourBooks,
                yourBooksSeeAllUrl = yourBooksSeeAllUrl,
                authorBlocks = authorBlocks,
                categoryBlocks = categoryBlocks,
                isLive = true
            )
        }

        private fun parseFeaturedBookCards(containerHtml: String): List<GranthalayBook> {
            val out = mutableListOf<GranthalayBook>()
            val markers = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bfeatured-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
                .findAll(containerHtml)
            for (m in markers) {
                val attrs = m.groupValues[1]
                val inner = m.groupValues[2]
                val bookUrl = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(attrs)?.groupValues?.getOrNull(1).orEmpty())
                val imgAttrs = IMG_REGEX.find(inner)?.groupValues?.getOrNull(1).orEmpty()
                val coverUrl = resolveGranthalayMediaUrl(ATTR_SRC_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty())
                val title = stripHtmlTags(
                    Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bfeatured-card-title\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(inner)?.groupValues?.getOrNull(1)
                        ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                        ?: inner
                )
                val priceRaw = stripHtmlTags(
                    Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\bprice-tag\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                        .find(inner)?.groupValues?.getOrNull(1)
                        ?: Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bfeatured-card-price\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                            .find(inner)?.groupValues?.getOrNull(1)
                        ?: ""
                )
                val lowerInner = inner.lowercase()
                val isFree = priceRaw.contains("निःशुल्क") ||
                    priceRaw.contains("free", ignoreCase = true) ||
                    lowerInner.contains("free")
                val hasAccess = isFree || lowerInner.contains("purchased") || lowerInner.contains("खरीदी")
                if (title.isNotBlank() && bookUrl.isNotBlank()) {
                    out.add(
                        GranthalayBook(
                            title = title,
                            bookUrl = bookUrl,
                            coverUrl = coverUrl,
                            priceText = priceRaw,
                            isFree = isFree,
                            hasAccess = hasAccess
                        )
                    )
                }
            }
            return out.distinctBy { it.bookUrl }
        }

        private fun parseMiniBookCards(containerHtml: String): List<GranthalayBook> {
            val out = mutableListOf<GranthalayBook>()
            val markers = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bmini-book-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
                .findAll(containerHtml)
            for (m in markers) {
                val attrs = m.groupValues[1]
                val inner = m.groupValues[2]
                val bookUrl = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(attrs)?.groupValues?.getOrNull(1).orEmpty())
                val imgAttrs = IMG_REGEX.find(inner)?.groupValues?.getOrNull(1).orEmpty()
                val coverUrl = resolveGranthalayMediaUrl(ATTR_SRC_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty())
                val title = stripHtmlTags(
                    Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bmini-book-title\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(inner)?.groupValues?.getOrNull(1)
                        ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                        ?: inner
                )
                if (title.isNotBlank() && bookUrl.isNotBlank()) {
                    out.add(
                        GranthalayBook(
                            title = title,
                            bookUrl = bookUrl,
                            coverUrl = coverUrl
                        )
                    )
                }
            }
            return out.distinctBy { it.bookUrl }
        }

        private fun parseDeityCards(containerHtml: String, isMale: Boolean): List<GranthalayDeity> {
            val out = mutableListOf<GranthalayDeity>()
            val markers = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bdeity-scroll-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
                .findAll(containerHtml)
            for (m in markers) {
                val attrs = m.groupValues[1]
                val inner = m.groupValues[2]
                val profileUrl = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(attrs)?.groupValues?.getOrNull(1).orEmpty())
                val imgAttrs = IMG_REGEX.find(inner)?.groupValues?.getOrNull(1).orEmpty()
                val photoUrl = resolveGranthalayMediaUrl(ATTR_SRC_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty())
                val name = stripHtmlTags(
                    Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bdeity-scroll-name\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(inner)?.groupValues?.getOrNull(1)
                        ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                        ?: inner
                )
                if (name.isNotBlank()) {
                    out.add(
                        GranthalayDeity(
                            name = name,
                            photoUrl = photoUrl,
                            profileUrl = profileUrl,
                            isMale = isMale
                        )
                    )
                }
            }
            return out.distinctBy { it.name + "|" + it.profileUrl }
        }

        private fun parseAuthorBoxes(containerHtml: String): List<GranthalayAuthorBlock> {
            val out = mutableListOf<GranthalayAuthorBlock>()
            val boxStarts = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bauthor-box\\b[^\"']*[\"'][^>]*>")
                .findAll(containerHtml)
                .toList()

            for (i in boxStarts.indices) {
                val start = boxStarts[i].range.first
                val end = if (i + 1 < boxStarts.size) boxStarts[i + 1].range.first else containerHtml.length
                val boxHtml = containerHtml.substring(start, end)

                val imgAttrs = IMG_REGEX.find(boxHtml)?.groupValues?.getOrNull(1).orEmpty()
                val photoUrl = resolveGranthalayMediaUrl(ATTR_SRC_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty())
                val name = stripHtmlTags(
                    Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bauthor-name\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(boxHtml)?.groupValues?.getOrNull(1)
                        ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                        ?: ""
                )
                val role = stripHtmlTags(
                    Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bauthor-role\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(boxHtml)?.groupValues?.getOrNull(1).orEmpty()
                )
                val profileUrl = ANCHOR_REGEX.findAll(boxHtml).firstOrNull { a ->
                    val attrs = a.groupValues[1].lowercase()
                    attrs.contains("view-profile-btn") || attrs.contains("/sangam/")
                }?.let { a ->
                    resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                }.orEmpty()

                val books = parseMiniBookCards(boxHtml).ifEmpty { parseFeaturedBookCards(boxHtml) }
                if (name.isNotBlank() || books.isNotEmpty()) {
                    out.add(
                        GranthalayAuthorBlock(
                            name = name.ifBlank { "लेखक" },
                            role = role,
                            photoUrl = photoUrl,
                            profileUrl = profileUrl,
                            books = books
                        )
                    )
                }
            }
            return out
        }

        fun parseBookGridHtml(
            html: String,
            fallbackTitle: String,
            query: String = "",
            pageUrl: String = ""
        ): GranthalayBookGridResult {
            val h1Title = stripHtmlTags(
                Regex("(?is)<h1[^>]*>(.*?)</h1>").find(html)?.groupValues?.getOrNull(1).orEmpty()
            ).ifBlank { fallbackTitle }

            val collected = mutableListOf<GranthalayBook>()
            collected.addAll(parseFeaturedBookCards(html))
            if (collected.isEmpty()) {
                collected.addAll(parseMiniBookCards(html))
            }

            // Generic card/anchor fallback for books.php, search.php, ebooks, my-books, ?cat=...
            if (collected.isEmpty()) {
                val anchors = ANCHOR_REGEX.findAll(html).toList()
                for (a in anchors) {
                    val attrs = a.groupValues[1]
                    val inner = a.groupValues[2]
                    val cls = ATTR_CLASS_REGEX.find(attrs)?.groupValues?.getOrNull(1).orEmpty().lowercase()
                    if (cls.contains("gl-nav-item") || cls.contains("nav") || cls.contains("drawer")) continue
                    val href = ATTR_HREF_REGEX.find(attrs)?.groupValues?.getOrNull(1).orEmpty()
                    val resolvedUrl = resolveGranthalayPageUrl(href)
                    if (!isLikelyBookUrl(resolvedUrl)) continue

                    val imgMatch = IMG_REGEX.find(inner) ?: continue
                    val imgAttrs = imgMatch.groupValues[1]
                    val coverUrl = resolveGranthalayMediaUrl(ATTR_SRC_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty())
                    val rawTitle = stripHtmlTags(
                        Regex("(?is)<(?:div|h[2-5]|p)[^>]*class=[\"'][^\"']*(?:title|name)[^\"']*[\"'][^>]*>(.*?)</(?:div|h[2-5]|p)>")
                            .find(inner)?.groupValues?.getOrNull(1)
                            ?: Regex("(?is)<h[2-5][^>]*>(.*?)</h[2-5]>").find(inner)?.groupValues?.getOrNull(1)
                            ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                            ?: inner
                    )
                    if (rawTitle.isBlank()) continue
                    val price = Regex("(₹\\s*[\\d,.]+|निःशुल्क|Free)", RegexOption.IGNORE_CASE)
                        .find(stripHtmlTags(inner))?.value.orEmpty()
                    collected.add(
                        GranthalayBook(
                            title = rawTitle,
                            bookUrl = resolvedUrl,
                            coverUrl = coverUrl,
                            priceText = price,
                            isFree = price.contains("निःशुल्क") || price.equals("Free", ignoreCase = true)
                        )
                    )
                }
            }

            val nextPageUrl = ANCHOR_REGEX.findAll(html).firstOrNull { m ->
                val attrs = m.groupValues[1].lowercase()
                val text = stripHtmlTags(m.groupValues[2]).lowercase()
                attrs.contains("rel=\"next\"") ||
                    attrs.contains("rel='next'") ||
                    text == "next" ||
                    text.contains("अगला") ||
                    text.contains("next →")
            }?.let { m ->
                resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(m.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
            }.orEmpty()

            return GranthalayBookGridResult(
                title = h1Title,
                query = query,
                books = collected.distinctBy { it.bookUrl },
                nextPageUrl = nextPageUrl,
                pageUrl = pageUrl
            )
        }

        fun parseHistoryHtml(html: String): List<GranthalayHistoryEntry> {
            val out = mutableListOf<GranthalayHistoryEntry>()
            // 1) Try explicit history rows / cards with balanced tag extraction so nested <div>s never truncate
            val rowMarkers = Regex("(?is)<(tr|div|li)\\b[^>]*class=[\"'][^\"']*(?:history|book-row|featured-card|book-card)[^\"']*[\"'][^>]*>")
                .findAll(html)
                .toList()
            for (marker in rowMarkers) {
                val tag = marker.groupValues[1].lowercase()
                val block = extractBalancedTagBlock(html, marker.range.first, tag) ?: continue
                val anchor = ANCHOR_REGEX.findAll(block).firstOrNull { a ->
                    val url = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                    isLikelyBookUrl(url)
                } ?: continue
                val url = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(anchor.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                val imgAttrs = IMG_REGEX.find(block)?.groupValues?.getOrNull(1).orEmpty()
                val cover = resolveGranthalayMediaUrl(ATTR_SRC_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty())
                val title = stripHtmlTags(
                    Regex("(?is)<(?:div|h[2-5]|td|span)[^>]*class=[\"'][^\"']*(?:title|name)[^\"']*[\"'][^>]*>(.*?)</(?:div|h[2-5]|td|span)>")
                        .find(block)?.groupValues?.getOrNull(1)
                        ?: anchor.groupValues[2]
                )
                val dateMatch = Regex("(\\d{1,2}\\s+[A-Za-z]{3,9}\\s+\\d{4}|\\d{4}-\\d{2}-\\d{2}[^<]*|आज|कल|\\d+\\s+(?:मिनट|घंटे|दिन)\\s+पहले)")
                    .find(stripHtmlTags(block))?.value.orEmpty()
                if (title.isNotBlank()) {
                    out.add(
                        GranthalayHistoryEntry(
                            title = title,
                            bookUrl = url,
                            coverUrl = cover,
                            lastReadAt = dateMatch
                        )
                    )
                }
            }

            // 2) Fallback: parse standard book grid cards inside history.php
            if (out.isEmpty()) {
                val grid = parseBookGridHtml(html, "Reading History")
                grid.books.forEach { b ->
                    out.add(
                        GranthalayHistoryEntry(
                            title = b.title,
                            bookUrl = b.bookUrl,
                            coverUrl = b.coverUrl,
                            subtitle = b.authorName,
                            lastReadAt = ""
                        )
                    )
                }
            }

            return out.distinctBy { it.bookUrl }
        }

        fun parseBookDetailHtml(
            html: String,
            bookUrl: String,
            fallbackTitle: String = "",
            fallbackCover: String = ""
        ): GranthalayBookDetail {
            val h1Title = stripHtmlTags(
                Regex("(?is)<h1[^>]*>(.*?)</h1>").find(html)?.groupValues?.getOrNull(1).orEmpty()
            ).ifBlank {
                decodeHtmlEntities(
                    Regex("(?is)<meta\\b[^>]*property=[\"']og:title[\"'][^>]*content=[\"']([^\"']*)[\"']")
                        .find(html)?.groupValues?.getOrNull(1).orEmpty()
                ).trim()
            }.ifBlank { fallbackTitle.ifBlank { "ग्रंथ विवरण" } }

            val ogImage = Regex("(?is)<meta\\b[^>]*property=[\"']og:image[\"'][^>]*content=[\"']([^\"']*)[\"']")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
            val detailImg = Regex("(?is)<img\\b([^>]*class=[\"'][^\"']*(?:cover|book-img|thumb|poster)[^\"']*[\"'][^>]*)>")
                .find(html)?.groupValues?.getOrNull(1)
                ?.let { ATTR_SRC_REGEX.find(it)?.groupValues?.getOrNull(1) }.orEmpty()
            val coverUrl = resolveGranthalayMediaUrl(detailImg.ifBlank { ogImage })
                .ifBlank { fallbackCover }

            val authorAnchor = ANCHOR_REGEX.findAll(html).firstOrNull { a ->
                val href = ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
                href.contains("/sangam/", ignoreCase = true)
            }
            val authorName = stripHtmlTags(
                Regex("(?is)<(?:div|span|p)[^>]*class=[\"'][^\"']*author-name[^\"']*[\"'][^>]*>(.*?)</(?:div|span|p)>")
                    .find(html)?.groupValues?.getOrNull(1)
                    ?: authorAnchor?.groupValues?.getOrNull(2).orEmpty()
            )
            val authorProfileUrl = authorAnchor?.let { a ->
                resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
            }.orEmpty()

            val ogDesc = decodeHtmlEntities(
                Regex("(?is)<meta\\b[^>]*property=[\"']og:description[\"'][^>]*content=[\"']([^\"']*)[\"']")
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
            ).trim()
            val descBlock = stripHtmlTags(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*(?:book-description|book-desc|description|synopsis|about-book)[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
            ).ifBlank { ogDesc }

            val priceText = stripHtmlTags(
                Regex("(?is)<(?:span|div)[^>]*class=[\"'][^\"']*(?:price-tag|book-price|price)[^\"']*[\"'][^>]*>(.*?)</(?:span|div)>")
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
            )
            val lowerHtml = html.lowercase()
            val isFree = priceText.contains("निःशुल्क") || priceText.contains("free", ignoreCase = true)
            val isPurchased = isFree ||
                lowerHtml.contains("already purchased") ||
                lowerHtml.contains("खरीदी गई") ||
                lowerHtml.contains("read now") ||
                lowerHtml.contains("पढ़ना शुरू करें")

            val chapters = mutableListOf<GranthalayChapter>()
            val chapterStarts = Regex("(?is)<(div|ul|section)\\b[^>]*class=[\"'][^\"']*(?:chapter|toc|index|adhyaay)[^\"']*[\"'][^>]*>")
                .findAll(html).toList()
            for (c in chapterStarts) {
                val cBlock = extractBalancedTagBlock(html, c.range.first, c.groupValues[1].lowercase()) ?: continue
                for (a in ANCHOR_REGEX.findAll(cBlock)) {
                    val url = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                    val label = stripHtmlTags(a.groupValues[2])
                    if (url.isNotBlank() && label.isNotBlank()) {
                        chapters.add(GranthalayChapter(title = label, url = url))
                    }
                }
            }

            // Extract inline chapter/reader paragraphs if viewing a chapter or full e-book reader HTML
            val readerParagraphs = extractReaderParagraphs(html)

            val pdfUrl = ANCHOR_REGEX.findAll(html).firstOrNull { a ->
                val href = ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
                href.contains(".pdf", ignoreCase = true)
            }?.let { a ->
                resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
            }.orEmpty()

            val readActionUrl = ANCHOR_REGEX.findAll(html).firstOrNull { a ->
                val attrs = a.groupValues[1].lowercase()
                val text = stripHtmlTags(a.groupValues[2]).lowercase()
                val href = ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
                href.isNotBlank() && (
                    text.contains("read") ||
                        text.contains("पढ़ें") ||
                        attrs.contains("read-btn") ||
                        href.contains("read", ignoreCase = true) ||
                        href.contains("chapter", ignoreCase = true)
                    ) && !href.contains(".pdf", ignoreCase = true)
            }?.let { a ->
                resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
            }.orEmpty()

            val related = parseFeaturedBookCards(html).filterNot { it.bookUrl == bookUrl }

            return GranthalayBookDetail(
                title = h1Title,
                bookUrl = bookUrl,
                coverUrl = coverUrl,
                authorName = authorName,
                authorProfileUrl = authorProfileUrl,
                priceLabel = priceText.ifBlank { if (isFree) "निःशुल्क" else "" },
                isFree = isFree,
                isPurchased = isPurchased,
                description = descBlock,
                chapters = chapters.distinctBy { it.url },
                readerParagraphs = readerParagraphs,
                readActionUrl = readActionUrl,
                pdfUrl = pdfUrl,
                relatedBooks = related
            )
        }

        fun extractReaderParagraphs(html: String): List<String> {
            val containerMatch = Regex(
                "(?is)<(div|article|main)\\b[^>]*(?:id|class)=[\"'][^\"']*(?:reader-content|chapter-content|chapter-body|chapter-text|book-content|shloka-content|about-content)[^\"']*[\"'][^>]*>"
            ).find(html) ?: return emptyList()
            val containerHtml = extractBalancedTagBlock(
                html,
                containerMatch.range.first,
                containerMatch.groupValues[1].lowercase()
            ) ?: return emptyList()

            val noScripts = SCRIPT_STYLE_REGEX.replace(containerHtml, " ")
            val pMatches = Regex("(?is)<(?:p|h[2-4]|blockquote|li)[^>]*>(.*?)</(?:p|h[2-4]|blockquote|li)>")
                .findAll(noScripts)
                .map { stripHtmlTags(it.groupValues[1]) }
                .filter { it.isNotBlank() }
                .toList()
            if (pMatches.isNotEmpty()) return pMatches

            val plain = stripHtmlTags(noScripts)
            return if (plain.length > 20) listOf(plain) else emptyList()
        }

        private fun extractBalancedTagBlock(html: String, startIndex: Int, tagName: String): String? {
            if (startIndex < 0 || startIndex >= html.length) return null
            val tokenRegex = Regex("(?is)<(/?)\\s*$tagName\\b[^>]*>")
            var depth = 0
            for (m in tokenRegex.findAll(html, startIndex)) {
                val isClosing = m.groupValues[1] == "/"
                if (!isClosing) {
                    depth++
                } else {
                    depth--
                    if (depth <= 0) {
                        return html.substring(startIndex, (m.range.last + 1).coerceAtMost(html.length))
                    }
                }
            }
            return html.substring(startIndex, (startIndex + 20000).coerceAtMost(html.length))
        }

        private fun isLikelyBookUrl(url: String): Boolean {
            if (url.isBlank()) return false
            val lower = url.lowercase()
            if (!lower.contains("/granthalay")) return false
            if (isSangamProfileUrl(lower)) return false
            val path = lower.substringAfter("shrisanatanam.com").substringBefore("?").trimEnd('/')
            val excluded = setOf(
                "/granthalay",
                "/granthalay/index.php",
                "/granthalay/dashboard.php",
                "/granthalay/search",
                "/granthalay/search.php",
                "/granthalay/books",
                "/granthalay/books.php",
                "/granthalay/history",
                "/granthalay/history.php",
                "/granthalay/my-books",
                "/granthalay/ebooks",
                "/granthalay/about"
            )
            if (path in excluded && !lower.contains("book=") && !lower.contains("slug=") && !lower.contains("id=")) {
                return false
            }
            if (lower.contains("?cat=") && !lower.contains("book=")) return false
            return true
        }
    }
}
