package com.example.data

import com.example.data.SimpleJson.boolVal
import com.example.data.SimpleJson.doubleVal
import com.example.data.SimpleJson.intVal
import com.example.data.SimpleJson.longVal
import com.example.data.SimpleJson.str

/**
 * Pure-Kotlin HTML + embedded JS parsers for all Shri Sanatanam Granthalay PHP pages
 * (dashboard.php, search.php, books.php, my-books.php, history.php, category_view.php,
 * book.php, read.php). Zero Android dependencies -> 100% JVM unit-testable.
 */
object GranthalayParsers {

    val SCRIPT_STYLE_REGEX = Regex("(?is)<(script|style|noscript)[^>]*>.*?</\\1>")
    val TAG_REGEX = Regex("(?is)<[^>]+>")
    val WHITESPACE_REGEX = Regex("\\s+")
    val SECTION_BLOCK_REGEX =
        Regex("(?is)<section\\b[^>]*class=[\"'][^\"']*\\bsection-block\\b[^\"']*[\"'][^>]*>(.*?)</section>")
    val AUTOPLAY_SCRIPT_REGEX =
        Regex("initSanatanamSlider\\s*\\([^,]+,\\s*(\\d+)\\)")
    val ASPECT_RATIO_REGEX =
        Regex("aspect-ratio\\s*:\\s*(\\d+(?:\\.\\d+)?)\\s*/\\s*(\\d+(?:\\.\\d+)?)")
    val ANCHOR_REGEX = Regex("(?is)<a\\b([^>]*)>(.*?)</a>")
    val IMG_REGEX = Regex("(?is)<img\\b([^>]*)/?>")
    val ATTR_HREF_REGEX = Regex("(?is)\\bhref\\s*=\\s*[\"']([^\"']*)[\"']")
    val ATTR_SRC_REGEX = Regex("(?is)\\bsrc\\s*=\\s*[\"']([^\"']*)[\"']")
    val ATTR_ALT_REGEX = Regex("(?is)\\balt\\s*=\\s*[\"']([^\"']*)[\"']")
    val ATTR_CLASS_REGEX = Regex("(?is)\\bclass\\s*=\\s*[\"']([^\"']*)[\"']")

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
        val withLineHints = Regex("(?is)<(?:br\\s*/?|/p|/div|/li|/tr)>").replace(noScripts, "\n")
        val noTags = TAG_REGEX.replace(withLineHints, " ")
        return decodeHtmlEntities(noTags)
            .replace(Regex("[ \\t\\x0B\\f\\r]+"), " ")
            .replace(Regex("\\n\\s+"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    fun stripInlineHtml(raw: String): String {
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

    fun isSangamProfileUrl(url: String): Boolean = url.lowercase().contains("/sangam/")

    fun isGranthalayBookOrCategoryUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("/granthalay") && !isSangamProfileUrl(lower)
    }

    fun extractCategoryCode(url: String): String {
        val match = Regex("[?&]cat=([^&#]+)", RegexOption.IGNORE_CASE).find(url)
        return match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    fun extractBalancedTagBlock(html: String, startIndex: Int, tagName: String): String? {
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
        return html.substring(startIndex, (startIndex + 25000).coerceAtMost(html.length))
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
                    .find(slideBlock)?.groupValues?.getOrNull(1)?.let(::stripInlineHtml).orEmpty()
            }
            slides.add(GranthalaySlide(imageUrl = imageUrl, caption = caption, linkUrl = linkUrl))
        }

        return GranthalaySlideshow(slides = slides, aspectRatio = aspectRatio, autoplayMs = autoMs)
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

        val sectionMatches = Regex("(?is)<section\\b[^>]*class=[\"'][^\"']*\\bsection-block\\b[^\"']*[\"'][^>]*>").findAll(html).toList()
        for (secMatch in sectionMatches) {
            val sectionHtml = extractBalancedTagBlock(html, secMatch.range.first, "section") ?: continue
            val headBlock = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bsection-head\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                .find(sectionHtml)?.groupValues?.getOrNull(1).orEmpty()
            val headingText = stripInlineHtml(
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
                    val catBooks = parseFeaturedBookCards(sectionHtml).ifEmpty { parseMiniBookCards(sectionHtml) }
                    if (catBooks.isNotEmpty()) {
                        val cleanTitle = headingText.replace("📂", "").trim()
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

    fun parseSearchPageHtml(html: String, query: String = ""): GranthalaySearchPageData {
        val booksCatalogRaw = SimpleJson.extractJsAssignment(html, "BOOKS_DATA")
        val allBooksCatalog = if (booksCatalogRaw != null) {
            SimpleJson.parseArray(booksCatalogRaw).mapNotNull { obj ->
                val map = obj as? Map<*, *> ?: return@mapNotNull null
                val title = map.str("title").ifBlank { map.str("title_en") }.ifBlank { map.str("title_sa") }
                if (title.isBlank()) return@mapNotNull null
                val titleEn = map.str("title_en")
                val titleSa = map.str("title_sa").ifBlank { map.str("sanskrit_title") }.ifBlank { map.str("title_sanskrit") }
                val url = resolveGranthalayPageUrl(map.str("url"))
                val code = map.str("code")
                val extraHay = listOf(map.str("search_hay"), map.str("search"), map.str("authors"), map.str("category"))
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                GranthalayBook(
                    id = map.intVal("id"),
                    title = title,
                    titleEn = titleEn,
                    titleSa = titleSa,
                    bookUrl = url,
                    detailUrl = url,
                    coverUrl = resolveGranthalayMediaUrl(map.str("image")),
                    bookCode = code,
                    authorName = map.str("authors"),
                    searchHay = "$title $titleEn $titleSa $code $extraHay".lowercase().trim()
                )
            }
        } else {
            emptyList()
        }

        val profilesCatalogRaw = SimpleJson.extractJsAssignment(html, "PROFILES_DATA")
        val allProfilesCatalog = if (profilesCatalogRaw != null) {
            SimpleJson.parseArray(profilesCatalogRaw).mapNotNull { obj ->
                val map = obj as? Map<*, *> ?: return@mapNotNull null
                val name = map.str("name")
                if (name.isBlank()) return@mapNotNull null
                GranthalayProfileItem(
                    type = map.str("type", "प्रोफ़ाइल"),
                    name = name,
                    subtitle = map.str("sub"),
                    photoUrl = resolveGranthalayMediaUrl(map.str("photo")),
                    profileUrl = resolveGranthalayPageUrl(map.str("url")),
                    searchText = map.str("search", name.lowercase())
                )
            }
        } else {
            emptyList()
        }

        val categories = mutableListOf<GranthalayCategoryItem>()
        val deities = mutableListOf<GranthalayProfileItem>()
        val followedAuthors = mutableListOf<GranthalayProfileItem>()
        val matchedBooks = mutableListOf<GranthalayBook>()
        val matchedProfiles = mutableListOf<GranthalayProfileItem>()

        // Category cards
        val catCards = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bcat-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>").findAll(html)
        for (c in catCards) {
            val href = ATTR_HREF_REGEX.find(c.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
            val url = resolveGranthalayPageUrl(href)
            val code = extractCategoryCode(url)
            val inner = c.groupValues[2]
            val icon = stripInlineHtml(
                Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\bcat-ico\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                    .find(inner)?.groupValues?.getOrNull(1).orEmpty()
            ).ifBlank { "📂" }
            val name = stripInlineHtml(
                Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\bcat-name\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                    .find(inner)?.groupValues?.getOrNull(1) ?: inner
            )
            if (name.isNotBlank()) {
                categories.add(GranthalayCategoryItem(code = code, icon = icon, nameHi = name, url = url))
            }
        }

        // Parse search sections by heading title to distinguish matched books vs deities vs followed authors vs matched profiles
        val sectionHeaders = Regex("(?is)<section\\b[^>]*class=[\"'][^\"']*\\bdir-sec\\b[^\"']*[\"'][^>]*>").findAll(html).toList()
        for (sec in sectionHeaders) {
            val block = extractBalancedTagBlock(html, sec.range.first, "section") ?: continue
            val secTitle = stripInlineHtml(
                Regex("(?is)<h2\\b[^>]*class=[\"'][^\"']*\\bdir-sec-title\\b[^\"']*[\"'][^>]*>(.*?)</h2>")
                    .find(block)?.groupValues?.getOrNull(1).orEmpty()
            )
            when {
                secTitle.contains("मिली हुई पुस्तकें") || secTitle.contains("पुस्तकें (") -> {
                    val bookRows = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bresult-book-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>").findAll(block)
                    for (r in bookRows) {
                        val url = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(r.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                        val inner = r.groupValues[2]
                        val cover = resolveGranthalayMediaUrl(
                            ATTR_SRC_REGEX.find(IMG_REGEX.find(inner)?.groupValues?.getOrNull(1).orEmpty())?.groupValues?.getOrNull(1).orEmpty()
                        )
                        val title = stripInlineHtml(
                            Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bresult-book-title\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                                .find(inner)?.groupValues?.getOrNull(1).orEmpty()
                        )
                        val titleEn = stripInlineHtml(
                            Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bresult-book-sub\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                                .find(inner)?.groupValues?.getOrNull(1).orEmpty()
                        )
                        val codeText = stripInlineHtml(
                            Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\bresult-book-code\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                                .find(inner)?.groupValues?.getOrNull(1).orEmpty()
                        ).removePrefix("कोड:").trim()
                        if (title.isNotBlank() && url.isNotBlank()) {
                            matchedBooks.add(
                                GranthalayBook(
                                    title = title,
                                    titleEn = titleEn,
                                    bookUrl = url,
                                    detailUrl = url,
                                    coverUrl = cover,
                                    bookCode = codeText
                                )
                            )
                        }
                    }
                }
                secTitle.contains("देवी-देवता") && !secTitle.contains("लेखक") -> {
                    deities.addAll(parseProfileCards(block, defaultType = "देवी-देवता"))
                }
                secTitle.contains("फ़ॉलो") || secTitle.contains("लेखकों को आपने") -> {
                    followedAuthors.addAll(parseProfileCards(block, defaultType = "फ़ॉलो किए गए लेखक"))
                }
                secTitle.contains("लेखक, पब्लिशर") -> {
                    matchedProfiles.addAll(parseProfileCards(block, defaultType = "प्रोफ़ाइल"))
                }
            }
        }

        return GranthalaySearchPageData(
            query = query,
            categories = categories.distinctBy { it.code + "|" + it.nameHi },
            deities = deities.distinctBy { it.name + "|" + it.profileUrl },
            followedAuthors = followedAuthors.distinctBy { it.name + "|" + it.profileUrl },
            allBooksCatalog = allBooksCatalog.distinctBy { it.bookUrl },
            allProfilesCatalog = allProfilesCatalog.distinctBy { it.name + "|" + it.profileUrl },
            serverMatchedBooks = matchedBooks.distinctBy { it.bookUrl },
            serverMatchedProfiles = matchedProfiles.distinctBy { it.name + "|" + it.profileUrl }
        )
    }

    private fun parseProfileCards(containerHtml: String, defaultType: String): List<GranthalayProfileItem> {
        val out = mutableListOf<GranthalayProfileItem>()
        val cards = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bprofile-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>").findAll(containerHtml)
        for (c in cards) {
            val url = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(c.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
            val inner = c.groupValues[2]
            val photo = resolveGranthalayMediaUrl(
                ATTR_SRC_REGEX.find(IMG_REGEX.find(inner)?.groupValues?.getOrNull(1).orEmpty())?.groupValues?.getOrNull(1).orEmpty()
            )
            val name = stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bprofile-name\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(inner)?.groupValues?.getOrNull(1).orEmpty()
            )
            val role = stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bprofile-role\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(inner)?.groupValues?.getOrNull(1).orEmpty()
            )
            if (name.isNotBlank()) {
                out.add(
                    GranthalayProfileItem(
                        type = role.ifBlank { defaultType },
                        name = name,
                        roleOrTitle = role.ifBlank { defaultType },
                        photoUrl = photo,
                        profileUrl = url
                    )
                )
            }
        }
        return out
    }

    fun parseAllBooksHtml(html: String, pageUrl: String = PortalUrls.GRANTHALAY_BOOKS): GranthalayBookGridResult {
        val allBooksJson = SimpleJson.extractJsAssignment(html, "ALL_BOOKS")
        if (allBooksJson != null) {
            val books = SimpleJson.parseArray(allBooksJson).mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val title = map.str("title")
                if (title.isBlank()) return@mapNotNull null
                val detailUrl = resolveGranthalayPageUrl(map.str("detail_url"))
                val targetUrl = resolveGranthalayPageUrl(map.str("target_url")).ifBlank { detailUrl }
                val isFree = map.boolVal("is_free")
                val isPurchased = map.boolVal("is_purchased")
                val isUnlocked = map.boolVal("is_unlocked", default = isFree || isPurchased)
                val price = map.doubleVal("price", 0.0)
                val priceText = when {
                    isFree -> "निःशुल्क"
                    isPurchased -> "✓ खरीदी गई"
                    price > 0 -> "₹${formatCleanAmount(price)}"
                    else -> "प्रीमियम"
                }
                GranthalayBook(
                    id = map.intVal("id"),
                    title = title,
                    bookUrl = detailUrl.ifBlank { targetUrl },
                    detailUrl = detailUrl.ifBlank { targetUrl },
                    targetUrl = targetUrl,
                    readUrl = if (isUnlocked) targetUrl else "",
                    coverUrl = resolveGranthalayMediaUrl(map.str("image")),
                    bookCode = map.str("code"),
                    slug = map.str("slug"),
                    authorName = map.str("authors"),
                    priceNum = price,
                    priceText = priceText,
                    isFree = isFree,
                    isPurchased = isPurchased,
                    isUnlocked = isUnlocked,
                    hasAccess = isUnlocked,
                    isFeatured = !isUnlocked && price > 0,
                    createdTimestamp = map.longVal("created_ts"),
                    searchHay = map.str("search_hay")
                )
            }
            if (books.isNotEmpty()) {
                return GranthalayBookGridResult(
                    title = "📖 सभी पुस्तकें (All Books)",
                    books = books,
                    pageUrl = pageUrl,
                    isAllBooksMode = true
                )
            }
        }
        return parseBookGridHtml(html, "📖 सभी पुस्तकें (All Books)", pageUrl = pageUrl)
            .copy(isAllBooksMode = true)
    }

    fun parseMyBooksHtml(html: String, pageUrl: String = PortalUrls.GRANTHALAY_MY_BOOKS): GranthalayBookGridResult {
        val purchasedJson = SimpleJson.extractJsAssignment(html, "PURCHASED_BOOKS")
        val viewerName = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bsum-label\\b[^\"']*[\"'][^>]*>(.*?)</div>")
            .find(html)?.groupValues?.getOrNull(1)?.let(::stripInlineHtml)
            ?.substringAfter("(")?.substringBefore(")")?.trim().orEmpty()
            .ifBlank { "पाठक" }
        val statVals = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bsum-val\\b[^\"']*[\"'][^>]*>(.*?)</div>")
            .findAll(html).map { stripInlineHtml(it.groupValues[1]) }.toList()

        val books = if (purchasedJson != null) {
            SimpleJson.parseArray(purchasedJson).mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val title = map.str("title")
                if (title.isBlank()) return@mapNotNull null
                val detailUrl = resolveGranthalayPageUrl(map.str("detail_url"))
                val readUrl = resolveGranthalayPageUrl(map.str("read_url")).ifBlank { detailUrl }
                val paidAmount = map.doubleVal("paid_amount", 0.0)
                val paidFormatted = if (paidAmount == paidAmount.toLong().toDouble()) {
                    paidAmount.toLong().toString()
                } else {
                    String.format(java.util.Locale.US, "%.2f", paidAmount)
                }
                GranthalayBook(
                    id = map.intVal("id"),
                    title = title,
                    bookUrl = detailUrl,
                    detailUrl = detailUrl,
                    readUrl = readUrl,
                    targetUrl = readUrl,
                    coverUrl = resolveGranthalayMediaUrl(map.str("image")),
                    bookCode = map.str("code"),
                    slug = map.str("slug"),
                    isFree = paidAmount <= 0.0,
                    isPurchased = true,
                    isUnlocked = true,
                    hasAccess = true,
                    priceNum = paidAmount,
                    paidAmountText = paidFormatted,
                    priceText = "✓ अनलॉक (₹$paidFormatted)",
                    purchasedAt = map.str("purchased_at"),
                    purchasedTimestamp = map.longVal("purchased_ts"),
                    searchHay = map.str("search_hay")
                )
            }
        } else {
            emptyList()
        }

        val totalSpent = statVals.getOrNull(1)?.replace("₹", "")?.trim().orEmpty().ifBlank {
            val sum = books.sumOf { it.priceNum }
            String.format(java.util.Locale.US, "%.2f", sum)
        }

        val resolvedBooks = if (books.isNotEmpty()) {
            books
        } else {
            parseBookGridHtml(html, "खरीदी गई पुस्तकें", pageUrl = pageUrl).books.map {
                it.copy(isPurchased = true, isUnlocked = true, hasAccess = true)
            }
        }

        return GranthalayBookGridResult(
            title = "📚 मेरी खरीदी गई पुस्तकें",
            books = resolvedBooks,
            pageUrl = pageUrl,
            purchasedData = GranthalayPurchasedBooksData(
                viewerName = viewerName,
                totalPurchasedCount = resolvedBooks.size,
                totalSpentFormatted = totalSpent,
                books = resolvedBooks
            )
        )
    }

    fun parseCategoryViewHtml(html: String, pageUrl: String): GranthalayBookGridResult {
        val catCode = extractCategoryCode(pageUrl)
        val heroBlock = Regex("(?is)<section\\b[^>]*class=[\"'][^\"']*\\bcat-hero\\b[^\"']*[\"'][^>]*>").find(html)?.let {
            extractBalancedTagBlock(html, it.range.first, "section")
        }.orEmpty()
        val titleHi = stripInlineHtml(
            Regex("(?is)<h1[^>]*>(.*?)</h1>").find(heroBlock.ifBlank { html })?.groupValues?.getOrNull(1).orEmpty()
        )
        val descHi = stripInlineHtml(
            Regex("(?is)<p\\b[^>]*class=[\"'][^\"']*\\bcat-desc\\b[^\"']*[\"'][^>]*>(.*?)</p>")
                .find(heroBlock)?.groupValues?.getOrNull(1).orEmpty()
        )
        val subText = stripInlineHtml(
            Regex("(?is)<p\\b[^>]*class=[\"'][^\"']*\\bcat-sub\\b[^\"']*[\"'][^>]*>(.*?)</p>")
                .find(heroBlock)?.groupValues?.getOrNull(1).orEmpty()
        )

        val chipCategories = mutableListOf<GranthalayCategoryItem>()
        val chips = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bcat-chip\\b[^\"']*[\"'][^>]*)>(.*?)</a>").findAll(html)
        for (c in chips) {
            val href = ATTR_HREF_REGEX.find(c.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
            val resolved = resolveGranthalayPageUrl(href)
            val code = extractCategoryCode(resolved)
            val text = stripInlineHtml(c.groupValues[2])
            if (text.isNotBlank()) {
                chipCategories.add(
                    GranthalayCategoryItem(
                        code = code,
                        nameHi = text,
                        url = resolved
                    )
                )
            }
        }

        val books = mutableListOf<GranthalayBook>()
        val bookCards = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bbook-card\\b[^\"']*[\"'][^>]*)>").findAll(html)
        for (m in bookCards) {
            val cardHtml = extractBalancedTagBlock(html, m.range.first, "a") ?: continue
            val href = ATTR_HREF_REGEX.find(m.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
            val url = resolveGranthalayPageUrl(href)
            val cover = resolveGranthalayMediaUrl(
                ATTR_SRC_REGEX.find(IMG_REGEX.find(cardHtml)?.groupValues?.getOrNull(1).orEmpty())?.groupValues?.getOrNull(1).orEmpty()
            )
            val title = stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bbook-title\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(cardHtml)?.groupValues?.getOrNull(1).orEmpty()
            )
            val tagline = stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bbook-tag\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(cardHtml)?.groupValues?.getOrNull(1).orEmpty()
            )
            val priceCurrent = stripInlineHtml(
                Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\bp-free\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                    .find(cardHtml)?.groupValues?.getOrNull(1)
                    ?: Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\bp-amt\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                        .find(cardHtml)?.groupValues?.getOrNull(1)
                    ?: ""
            )
            val priceOld = stripInlineHtml(
                Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\bp-old\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                    .find(cardHtml)?.groupValues?.getOrNull(1).orEmpty()
            )
            val isFeatured = cardHtml.contains("featured-ribbon", ignoreCase = true)
            val isFree = priceCurrent.contains("निःशुल्क") || priceCurrent.contains("free", ignoreCase = true)
            if (title.isNotBlank() && url.isNotBlank()) {
                books.add(
                    GranthalayBook(
                        title = title,
                        bookUrl = url,
                        detailUrl = url,
                        coverUrl = cover,
                        tagline = tagline,
                        priceText = priceCurrent,
                        originalPriceText = priceOld,
                        isFree = isFree,
                        hasAccess = isFree,
                        isUnlocked = isFree,
                        isFeatured = isFeatured
                    )
                )
            }
        }

        val resolvedBooks = if (books.isNotEmpty()) books else parseBookGridHtml(html, titleHi.ifBlank { "श्रेणी पुस्तकें" }, pageUrl = pageUrl).books
        val icon = titleHi.firstOrNull()?.let { ch ->
            if (!ch.isLetterOrDigit()) titleHi.substringBefore(" ") else "📂"
        }?.ifBlank { "📂" } ?: "📂"

        val formatMatch = Regex("[?&]format=([^&#]+)", RegexOption.IGNORE_CASE).find(pageUrl)?.groupValues?.getOrNull(1).orEmpty().ifBlank { "all" }
        val sortMatch = Regex("[?&]sort=([^&#]+)", RegexOption.IGNORE_CASE).find(pageUrl)?.groupValues?.getOrNull(1).orEmpty().ifBlank { "latest" }
        val queryMatch = Regex("[?&]q=([^&#]+)", RegexOption.IGNORE_CASE).find(pageUrl)?.groupValues?.getOrNull(1)
            ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }.orEmpty()

        return GranthalayBookGridResult(
            title = titleHi.ifBlank { "श्रेणी पुस्तकें" },
            query = queryMatch,
            books = resolvedBooks,
            pageUrl = pageUrl,
            categoryData = GranthalayCategoryPageData(
                categoryCode = catCode,
                titleHi = titleHi.ifBlank { "श्रेणी पुस्तकें" },
                titleEn = subText,
                icon = icon,
                descHi = descHi,
                query = queryMatch,
                formatFilter = formatMatch,
                sortOption = sortMatch,
                categories = chipCategories,
                books = resolvedBooks,
                totalCount = resolvedBooks.size
            )
        )
    }

    fun parseHistoryHtml(html: String): List<GranthalayHistoryEntry> {
        val out = mutableListOf<GranthalayHistoryEntry>()

        // 1) Official embedded SERVER_HISTORY JSON array from history.php
        val serverHistoryJson = SimpleJson.extractJsAssignment(html, "SERVER_HISTORY")
        if (serverHistoryJson != null) {
            SimpleJson.parseArray(serverHistoryJson).forEach { raw ->
                val map = raw as? Map<*, *> ?: return@forEach
                val title = map.str("title")
                val url = resolveGranthalayPageUrl(map.str("url"))
                if (title.isNotBlank() && url.isNotBlank()) {
                    val slug = map.str("slug")
                    val bookId = map.intVal("book_id")
                    val id = map.str("id").ifBlank { slug.ifBlank { "book_$bookId" } }
                    val progress = map.intVal("progress", 5).coerceIn(0, 100)
                    val completed = map.boolVal("completed", progress >= 95)
                    out.add(
                        GranthalayHistoryEntry(
                            id = id,
                            bookId = bookId,
                            bookCode = map.str("code"),
                            slug = slug,
                            title = title,
                            bookUrl = url,
                            coverUrl = resolveGranthalayMediaUrl(map.str("image")),
                            lastReadAt = map.str("read_at_label").ifBlank { map.str("read_at_iso") },
                            progress = progress,
                            completed = completed,
                            lastPage = map.intVal("last_page", 1).coerceAtLeast(1),
                            timestampMs = map.longVal("timestamp_ms", 0L)
                        )
                    )
                }
            }
        }
        if (out.isNotEmpty()) return out.distinctBy { it.bookUrl }

        // 2) Balanced DOM card fallback
        val rowMarkers = Regex("(?is)<(tr|div|li)\\b[^>]*class=[\"'][^\"']*(?:history|book-row|featured-card|book-card)[^\"']*[\"'][^>]*>")
            .findAll(html).toList()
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
            val title = stripInlineHtml(
                Regex("(?is)<(?:div|h[2-5]|td|span)[^>]*class=[\"'][^\"']*(?:title|name)[^\"']*[\"'][^>]*>(.*?)</(?:div|h[2-5]|td|span)>")
                    .find(block)?.groupValues?.getOrNull(1)
                    ?: anchor.groupValues[2]
            )
            val dateMatch = Regex("(\\d{1,2}\\s+[A-Za-z]{3,9}\\s+\\d{4}|\\d{4}-\\d{2}-\\d{2}[^<]*|आज|कल|\\d+\\s+(?:मिनट|घंटे|दिन)\\s+पहले)")
                .find(stripInlineHtml(block))?.value.orEmpty()
            if (title.isNotBlank()) {
                out.add(
                    GranthalayHistoryEntry(
                        id = url.substringAfterLast('/').ifBlank { title },
                        title = title,
                        bookUrl = url,
                        coverUrl = cover,
                        lastReadAt = dateMatch,
                        progress = 20
                    )
                )
            }
        }

        if (out.isEmpty()) {
            val grid = parseBookGridHtml(html, "Reading History")
            grid.books.forEach { b ->
                out.add(
                    GranthalayHistoryEntry(
                        id = b.slug.ifBlank { b.bookUrl },
                        title = b.title,
                        bookUrl = b.bookUrl,
                        coverUrl = b.coverUrl,
                        subtitle = b.authorName,
                        progress = 15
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
        val h1Title = stripInlineHtml(
            Regex("(?is)<h1\\b[^>]*class=[\"'][^\"']*\\bbook-title\\b[^\"']*[\"'][^>]*>(.*?)</h1>").find(html)?.groupValues?.getOrNull(1)
                ?: Regex("(?is)<h1[^>]*>(.*?)</h1>").find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).ifBlank {
            decodeHtmlEntities(
                Regex("(?is)<meta\\b[^>]*property=[\"']og:title[\"'][^>]*content=[\"']([^\"']*)[\"']")
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
            ).trim()
        }.ifBlank { fallbackTitle.ifBlank { "ग्रंथ विवरण" } }

        val bookCode = stripInlineHtml(
            Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\b(?:sacred-code-pill|code-badge)\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).removePrefix("कोड:").removePrefix("Code:").trim()

        val bookTypeLabel = stripInlineHtml(
            Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:book-type-pill|khand-badge)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        )

        val tagline = stripInlineHtml(
            Regex("(?is)<p\\b[^>]*class=[\"'][^\"']*\\b(?:book-tagline|tagline)\\b[^\"']*[\"'][^>]*>(.*?)</p>")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        )

        // Parse embedded MEDIA array
        val mediaItems = SimpleJson.extractJsAssignment(html, "MEDIA")?.let { raw ->
            SimpleJson.parseArray(raw).mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val src = resolveGranthalayMediaUrl(map.str("src"))
                if (src.isBlank()) return@mapNotNull null
                GranthalayMediaItem(
                    type = map.str("type", "image"),
                    label = map.str("label", "कवर"),
                    src = src
                )
            }
        } ?: emptyList()

        val ogImage = Regex("(?is)<meta\\b[^>]*property=[\"']og:image[\"'][^>]*content=[\"']([^\"']*)[\"']")
            .find(html)?.groupValues?.getOrNull(1).orEmpty()
        val detailImg = Regex("(?is)<img\\b([^>]*class=[\"'][^\"']*(?:cover|book-img|thumb|poster|showcase-img)[^\"']*[\"'][^>]*)>")
            .find(html)?.groupValues?.getOrNull(1)
            ?.let { ATTR_SRC_REGEX.find(it)?.groupValues?.getOrNull(1) }.orEmpty()
        val coverUrl = mediaItems.firstOrNull { it.type == "image" }?.src?.takeIf { it.isNotBlank() }
            ?: resolveGranthalayMediaUrl(detailImg.ifBlank { ogImage }).ifBlank { fallbackCover }

        // Parse JS constants from book.php
        val shareText = SimpleJson.extractJsAssignment(html, "SHARE_TEXT")
            ?.let(SimpleJson::decodeJsStringLiteral).orEmpty()
        val shareUrl = SimpleJson.extractJsAssignment(html, "SHARE_URL")
            ?.let(SimpleJson::decodeJsStringLiteral)
            ?.let(::resolveGranthalayPageUrl).orEmpty().ifBlank { bookUrl }
        val bannerUrl = SimpleJson.extractJsAssignment(html, "BANNER_URL")
            ?.let(SimpleJson::decodeJsStringLiteral)
            ?.let(::resolveGranthalayMediaUrl).orEmpty()
        val videoUrl = SimpleJson.extractJsAssignment(html, "VIDEO_URL")
            ?.let(SimpleJson::decodeJsStringLiteral)
            ?.let(::resolveGranthalayMediaUrl).orEmpty()
        val jsReadUrl = SimpleJson.extractJsAssignment(html, "BOOK_READ_URL")
            ?.let(SimpleJson::decodeJsStringLiteral)
            ?.let(::resolveGranthalayPageUrl).orEmpty()
        val isLoggedInJs = SimpleJson.extractJsAssignment(html, "IS_LOGGED_IN")
            ?.trim()?.lowercase()?.let { if (it == "true") true else if (it == "false") false else null }
        val walletBarText = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bwallet-info-bar\\b[^\"']*[\"'][^>]*>.*?<strong>(.*?)</strong>")
            .find(html)?.groupValues?.getOrNull(1)?.let(::stripInlineHtml).orEmpty()
        val walletBalFromBar = Regex("[\\d,.]+").find(walletBarText)?.value?.replace(",", "")?.toDoubleOrNull()
        val walletBalNum = parseJsNumber(SimpleJson.extractJsAssignment(html, "WALLET_BAL_NUM"))
            ?: walletBalFromBar ?: 0.0
        val walletBalFormattedClean = walletBarText.replace("₹", "").trim()
            .takeIf { it.isNotBlank() && Regex("\\d").containsMatchIn(it) }
            ?: formatCleanAmount(walletBalNum)
        val bookPriceJs = parseJsNumber(SimpleJson.extractJsAssignment(html, "BOOK_PRICE_NUM"))
        val priceOfferJs = parseJsNumber(SimpleJson.extractJsAssignment(html, "PRICE_OFFER"))
        val priceOriginalJs = parseJsNumber(SimpleJson.extractJsAssignment(html, "PRICE_ORIGINAL"))
        val jsBookId = parseJsNumber(SimpleJson.extractJsAssignment(html, "BOOK_ID"))?.toInt()
            ?: Regex("(?is)data-book-id\\s*=\\s*[\"'](\\d+)[\"']").find(html)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: Regex("(?is)<input\\b[^>]*name\\s*=\\s*[\"']book_id[\"'][^>]*value\\s*=\\s*[\"'](\\d+)[\"']").find(html)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: 0
        val parsedSlug = SimpleJson.extractJsAssignment(html, "BOOK_SLUG")
            ?.let(SimpleJson::decodeJsStringLiteral).orEmpty()
            .ifBlank {
                Regex("(?is)<input\\b[^>]*name\\s*=\\s*[\"']slug[\"'][^>]*value\\s*=\\s*[\"']([^\"']+)[\"']")
                    .find(html)?.groupValues?.getOrNull(1).orEmpty().trim()
            }
            .ifBlank { extractSlugFromBookUrl(bookUrl) }
        val jsCanReadBook = SimpleJson.extractJsAssignment(html, "CAN_READ_BOOK")
            ?.trim()?.lowercase()?.let { if (it == "true") true else if (it == "false") false else null }
        val jsIsFreeForUser = SimpleJson.extractJsAssignment(html, "IS_FREE_FOR_USER")
            ?.trim()?.lowercase()?.let { if (it == "true") true else if (it == "false") false else null }
        val jsHasPurchasedBook = SimpleJson.extractJsAssignment(html, "HAS_PURCHASED_BOOK")
            ?.trim()?.lowercase()?.let { if (it == "true") true else if (it == "false") false else null }
        val freePlanCodes = SimpleJson.extractJsAssignment(html, "FREE_PLAN_CODES")?.let { raw ->
            SimpleJson.parseArray(raw).mapNotNull { it?.toString()?.trim()?.takeIf { c -> c.isNotBlank() } }
        } ?: emptyList()

        // Category chips (.cat-chip from book.php OR .cat-tag legacy)
        val categoryChips = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\b(?:cat-chip|cat-tag)\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
            .findAll(html).mapNotNull { m ->
                val url = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(m.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                val name = stripInlineHtml(m.groupValues[2])
                if (name.isBlank()) null
                else GranthalayCategoryItem(
                    code = extractCategoryCode(url),
                    nameHi = name,
                    url = url
                )
            }.distinctBy { it.nameHi + "|" + it.url }.toList()

        // Quick Stats (.stat-item/.stat-label/.stat-val from book.php OR .stat-box/.stat-lbl/.stat-val)
        var languageLabel = "हिन्दी"
        var pageCountText = ""
        var wordCountText = ""
        var priceLabelFromStats = ""
        var originalPriceText = ""
        val statMatches = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\b(?:stat-item|stat-box)\\b[^\"']*[\"'][^>]*>").findAll(html)
        for (st in statMatches) {
            val block = extractBalancedTagBlock(html, st.range.first, "div") ?: continue
            val lbl = stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\b(?:stat-label|stat-lbl)\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(block)?.groupValues?.getOrNull(1).orEmpty()
            )
            val valRaw = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bstat-val\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                .find(block)?.groupValues?.getOrNull(1).orEmpty()
            val valText = stripInlineHtml(valRaw)
            when {
                lbl.contains("भाषा") -> if (valText.isNotBlank()) languageLabel = valText
                lbl.contains("पृष्ठ") -> pageCountText = valText
                lbl.contains("शब्द") -> wordCountText = valText
                lbl.contains("मूल्य") -> {
                    originalPriceText = Regex("(?is)<(?:span|s)\\b[^>]*class=[\"'][^\"']*\\b(?:price-orig|orig-price)\\b[^\"']*[\"'][^>]*>(.*?)</(?:span|s)>")
                        .find(valRaw)?.groupValues?.getOrNull(1)?.let(::stripInlineHtml).orEmpty()
                    val cleanPrice = Regex("(?is)<(?:span|s)\\b[^>]*class=[\"'][^\"']*\\b(?:price-orig|orig-price)\\b[^\"']*[\"'][^>]*>.*?</(?:span|s)>")
                        .replace(valRaw, "").let(::stripInlineHtml)
                    priceLabelFromStats = cleanPrice.ifBlank { valText }
                }
            }
        }

        val ogDesc = decodeHtmlEntities(
            Regex("(?is)<meta\\b[^>]*property=[\"']og:description[\"'][^>]*content=[\"']([^\"']*)[\"']")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).trim()

        // Exclude <script>, <style>, <section class="section-card"> and modal dialogs safely before scanning hero Buy/Read CTA buttons
        val explicitCtaBox = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\b(?:cta-box|action-box)\\b[^\"']*[\"'][^>]*>")
            .find(html)?.let { extractBalancedTagBlock(html, it.range.first, "div") }
        val modalIdsRegex = Regex("(?is)<div\\b[^>]*id=[\"'](?:buyModal|purchaseModal|buyConfirmModal|panel-intro|panel-authors|panel-publisher|panel-khands)[\"'][^>]*>")
        val ctaHtml = if (!explicitCtaBox.isNullOrBlank()) {
            stripBalancedTagBlocks(SCRIPT_STYLE_REGEX.replace(explicitCtaBox, " "), modalIdsRegex, "div")
        } else {
            val withoutScripts = SCRIPT_STYLE_REGEX.replace(html, " ")
            var cleaned = stripBalancedTagBlocks(
                withoutScripts,
                Regex("(?is)<section\\b[^>]*class=[\"'][^\"']*\\b(?:section-card|endless-sec|tab-panel)\\b[^\"']*[\"'][^>]*>"),
                "section"
            )
            cleaned = stripBalancedTagBlocks(cleaned, modalIdsRegex, "div")
            cleaned
        }
        val lowerCtaHtml = ctaHtml.lowercase()

        val hasBuyBtn = Regex("(?is)(?:openbuyconfirmmodal|openbuymodal|id=[\"']buybook(?:btn|form)[\"']|class=[\"'][^\"']*\\bbtn-buy(?:-now)?\\b|class=[\"'][^\"']*\\bbtn-locked-read\\b|पुस्तक खरीदें)")
            .containsMatchIn(lowerCtaHtml)
        val hasReadNowBtn = Regex("(?is)<(?:a|button)\\b[^>]*(?:href=[\"'][^\"']*/read[^\"']*[\"']|class=[\"'][^\"']*\\b(?:btn-read(?:-now)?|read-btn)\\b[^\"']*[\"'])[^>]*>.*?(?:अभी पढ़ें|read now|पढ़ना शुरू करें).*?</(?:a|button)>")
            .containsMatchIn(lowerCtaHtml) ||
            Regex("(?is)<a\\b[^>]*>\\s*(?:📖\\s*)?(?:अभी पढ़ें|read now)\\s*(?:\\(read now\\))?\\s*</a>")
                .containsMatchIn(lowerCtaHtml)
        val hasAlreadyPurchasedBadge = lowerCtaHtml.contains("already purchased") ||
            lowerCtaHtml.contains("खरीदी गई") ||
            lowerCtaHtml.contains("पहले ही खरीद")

        val buyBtnPriceFallback = if (hasBuyBtn) {
            Regex("(?:₹|rs\\.?|inr)\\s*[\\d,.]+", RegexOption.IGNORE_CASE)
                .find(stripInlineHtml(ctaHtml))?.value.orEmpty()
        } else ""
        val rawPriceText = priceLabelFromStats.ifBlank {
            stripInlineHtml(
                Regex("(?is)<(?:span|div)[^>]*class=[\"'][^\"']*(?:price-tag|book-price|price)[^\"']*[\"'][^>]*>(.*?)</(?:span|div)>")
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
            )
        }.ifBlank { buyBtnPriceFallback }
        val priceText = normalizeRupeeText(rawPriceText)
        val effectiveJsPrice = when {
            priceOfferJs != null && priceOfferJs > 0.0 -> priceOfferJs
            bookPriceJs != null -> bookPriceJs
            priceOriginalJs != null -> priceOriginalJs
            else -> null
        }
        val parsedPriceNum = effectiveJsPrice ?: Regex("[\\d,.]+").find(priceText)?.value?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        val isFreeByPrice = priceText.contains("निःशुल्क") ||
            priceText.contains("free", ignoreCase = true) ||
            (parsedPriceNum <= 0.0 && !hasBuyBtn)

        val isLoggedIn = isLoggedInJs ?: !(
            walletBarText.isBlank() &&
                lowerCtaHtml.contains("login.php") &&
                !hasBuyBtn &&
                !hasReadNowBtn
            )

        val isFreeForUser = jsIsFreeForUser ?: isFreeByPrice
        val isPurchased = jsHasPurchasedBook ?: (hasAlreadyPurchasedBadge || (!hasBuyBtn && hasReadNowBtn && !isFreeForUser))
        val canReadBook = jsCanReadBook ?: if (hasBuyBtn && !hasReadNowBtn) false else (isFreeForUser || isPurchased || hasReadNowBtn)
        val isFree = isFreeByPrice

        // Intro tab (#panel-intro <section> or <div> from book.php OR #tab-intro legacy)
        val introTabHtml = extractPanelBlockById(html, "panel-intro", "tab-intro")
        val rawShortIntro = extractRawIntroText(
            Regex("(?is)<p\\b[^>]*class=[\"'][^\"']*\\bintro-short\\b[^\"']*[\"'][^>]*>(.*?)</p>")
                .find(introTabHtml)?.groupValues?.getOrNull(1).orEmpty()
        )
        val rawPanelIntroText = extractRawIntroText(
            Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\b(?:intro-text|full-desc-box)\\b[^\"']*[\"'][^>]*>").find(introTabHtml)?.let {
                extractBalancedTagBlock(introTabHtml, it.range.first, "div")
            } ?: introTabHtml
        ).removePrefix("विस्तृत ग्रंथ परिचय").trim()
        val rawFullIntro = if (rawPanelIntroText.isNotBlank() && rawPanelIntroText != rawShortIntro) rawPanelIntroText else ""
        val descFallback = extractRawIntroText(
            Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*(?:book-description|book-desc|description|synopsis|about-book)[^\"']*[\"'][^>]*>(.*?)</div>")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).ifBlank { ogDesc }
        val introBlocks = parseIntroBlocks(
            rawShort = rawShortIntro,
            rawFull = rawFullIntro,
            fallbackDesc = descFallback
        )
        val shortIntro = if (tryParseIntroJsonValue(rawShortIntro) != null) "" else rawShortIntro
        val fullIntro = if (tryParseIntroJsonValue(rawFullIntro) != null) {
            introBlocksToPlainText(introBlocks)
        } else {
            rawFullIntro
        }
        val combinedDescription = introBlocksToPlainText(introBlocks)
            .ifBlank { listOf(shortIntro, fullIntro).filter { it.isNotBlank() }.distinct().joinToString("\n\n") }
            .ifBlank { descFallback }

        // Deities section (.deities-grid / .deity-grid / .deity-card) — completely separate from authors!
        val deities = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bdeity-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
            .findAll(html).mapNotNull { m ->
                val url = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(m.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                val inner = m.groupValues[2]
                val photo = resolveGranthalayMediaUrl(
                    ATTR_SRC_REGEX.find(IMG_REGEX.find(inner)?.groupValues?.getOrNull(1).orEmpty())?.groupValues?.getOrNull(1).orEmpty()
                )
                val name = stripInlineHtml(
                    Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bdeity-name\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(inner)?.groupValues?.getOrNull(1) ?: inner
                )
                if (name.isBlank()) null
                else GranthalayProfileItem(
                    type = "संबंधित देवी-देवता",
                    name = name,
                    roleOrTitle = "देवी-देवता",
                    photoUrl = photo,
                    profileUrl = url
                )
            }.distinctBy { it.name + "|" + it.profileUrl }.toList()

        // Authors & Contributors (#panel-authors <section> or <div> from book.php OR #tab-authors legacy)
        val authorsTabHtml = extractPanelBlockById(html, "panel-authors", "tab-authors")
        val contributors = parseContributors(authorsTabHtml)

        // Strict author fallback: ONLY inspect author-specific elements or anchors inside #panel-authors (never deity-card or publisher links)
        val htmlWithoutDeitiesOrPublisher = stripBalancedTagBlocks(
            stripBalancedTagBlocks(
                html,
                Regex("(?is)<section\\b[^>]*id=[\"']panel-publisher[\"'][^>]*>"),
                "section"
            ),
            Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\b(?:deity-grid|deities-grid|pub-banner)\\b[^\"']*[\"'][^>]*>"),
            "div"
        )
        val authorAnchor = ANCHOR_REGEX.findAll(authorsTabHtml.ifBlank { htmlWithoutDeitiesOrPublisher }).firstOrNull { a ->
            val attrs = a.groupValues[1]
            val cls = ATTR_CLASS_REGEX.find(attrs)?.groupValues?.getOrNull(1).orEmpty().lowercase()
            val href = ATTR_HREF_REGEX.find(attrs)?.groupValues?.getOrNull(1).orEmpty()
            href.contains("/sangam/", ignoreCase = true) &&
                !cls.contains("deity") &&
                !cls.contains("pub-link") &&
                !cls.contains("sug-book") &&
                !cls.contains("nav")
        }
        val authorName = contributors.joinToString(", ") { it.name }.takeIf { it.isNotBlank() }
            ?: stripInlineHtml(
                Regex("(?is)<(?:div|span|p)[^>]*class=[\"'][^\"']*\\b(?:author-name|person-name|contrib-name)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span|p)>")
                    .find(authorsTabHtml.ifBlank { htmlWithoutDeitiesOrPublisher })?.groupValues?.getOrNull(1)
                    ?: authorAnchor?.groupValues?.getOrNull(2).orEmpty()
            ).takeUnless { candidate ->
                candidate.contains("संस्था प्रोफ़ाइल", ignoreCase = true) ||
                    candidate.contains("प्रोफ़ाइल देखें", ignoreCase = true)
            }.orEmpty()
        val authorProfileUrl = contributors.firstOrNull { it.profileUrl.isNotBlank() }?.profileUrl
            ?: authorAnchor?.let { a ->
                resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
            }.orEmpty()

        // Publisher & Metadata (#panel-publisher <section> or <div> from book.php OR #tab-pub legacy)
        val pubTabHtml = extractPanelBlockById(html, "panel-publisher", "tab-pub")
        val pubBannerHtml = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bpub-banner\\b[^\"']*[\"'][^>]*>").find(pubTabHtml)?.let {
            extractBalancedTagBlock(pubTabHtml, it.range.first, "div")
        }.orEmpty()
        val pubCardMatch = Regex("(?is)<(div|a)\\b[^>]*class=[\"'][^\"']*\\b(?:person-card|pub-card)\\b[^\"']*[\"'][^>]*>").find(pubTabHtml)
        val pubCardHtml = pubCardMatch?.let { m ->
            extractBalancedTagBlock(pubTabHtml, m.range.first, m.groupValues[1].lowercase())
        }.orEmpty()
        val pubLinkBlock = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bpub-link-btn\\b[^\"']*[\"'][^>]*)>(.*?)</a>").find(pubTabHtml)

        val pubBannerWithoutLink = if (pubBannerHtml.isNotBlank()) {
            Regex("(?is)<a\\b[^>]*class=[\"'][^\"']*\\bpub-link-btn\\b[^\"']*[\"'][^>]*>.*?</a>")
                .replace(pubBannerHtml, " ")
        } else ""
        val pubBannerDivTexts = Regex("(?is)<div\\b[^>]*>([^<]+(?:<(?!/?div\\b)[^>]*>[^<]*)*)</div>")
            .findAll(pubBannerWithoutLink)
            .map { stripInlineHtml(it.groupValues[1]) }
            .filter { it.isNotBlank() }
            .toList()
        val pubRoleFromBanner = pubBannerDivTexts.firstOrNull {
            it.contains("प्रकाशक", ignoreCase = true) || it.contains("संस्था", ignoreCase = true) || it.contains("publisher", ignoreCase = true)
        }.orEmpty()
        val pubNameFromBanner = pubBannerDivTexts.lastOrNull { txt ->
            txt != pubRoleFromBanner &&
                !txt.equals("प्रकाशक संस्था", ignoreCase = true) &&
                !txt.equals("publisher", ignoreCase = true)
        }.orEmpty()

        val pubLinkLabelCandidate = stripInlineHtml(
            Regex("(?is)<span[^>]*>(.*?)</span>").find(pubLinkBlock?.groupValues?.getOrNull(2).orEmpty())?.groupValues?.getOrNull(1)
                ?: pubLinkBlock?.groupValues?.getOrNull(2).orEmpty()
        ).takeUnless {
            it.contains("संस्था प्रोफ़ाइल", ignoreCase = true) ||
                it.contains("प्रोफ़ाइल देखें", ignoreCase = true) ||
                it.equals("view profile", ignoreCase = true)
        }.orEmpty()

        val publisherName = pubNameFromBanner.ifBlank {
            stripInlineHtml(
                Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:person-name|contrib-name|pub-name)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                    .find(pubCardHtml.ifBlank { pubTabHtml })?.groupValues?.getOrNull(1).orEmpty()
            )
        }.ifBlank { pubLinkLabelCandidate }

        val publisherRole = stripInlineHtml(
            Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:person-role|contrib-role)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                .find(pubCardHtml)?.groupValues?.getOrNull(1).orEmpty()
        ).ifBlank { pubRoleFromBanner }

        val publisherBannerUrl = resolveGranthalayMediaUrl(
            Regex("(?is)<img\\b([^>]*class=[\"'][^\"']*\\bpub-banner\\b[^\"']*[\"'][^>]*)>")
                .find(pubTabHtml)?.groupValues?.getOrNull(1)?.let { ATTR_SRC_REGEX.find(it)?.groupValues?.getOrNull(1) }
                ?: IMG_REGEX.find(pubBannerHtml)?.groupValues?.getOrNull(1)?.let { ATTR_SRC_REGEX.find(it)?.groupValues?.getOrNull(1) }
                ?: ""
        )
        val publisherPhotoUrl = resolveGranthalayMediaUrl(
            Regex("(?is)<img\\b([^>]*class=[\"'][^\"']*\\b(?:pub-avatar|person-photo)\\b[^\"']*[\"'][^>]*)>")
                .find(pubCardHtml.ifBlank { pubTabHtml })?.groupValues?.getOrNull(1)?.let { ATTR_SRC_REGEX.find(it)?.groupValues?.getOrNull(1) }
                ?: IMG_REGEX.find(pubCardHtml.ifBlank { pubLinkBlock?.groupValues?.getOrNull(2).orEmpty() })?.groupValues?.getOrNull(1)
                    ?.let { ATTR_SRC_REGEX.find(it)?.groupValues?.getOrNull(1) }
                ?: ""
        )
        val publisherProfileUrl = pubLinkBlock?.let { a ->
            resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
        }
            ?: pubCardMatch?.let { m ->
                ATTR_HREF_REGEX.find(m.value)?.groupValues?.getOrNull(1)?.let(::resolveGranthalayPageUrl)
            }
            ?: ANCHOR_REGEX.find(pubCardHtml)?.let { a ->
                resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
            }
            ?: ANCHOR_REGEX.findAll(pubTabHtml).firstOrNull { a ->
                ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty().contains("/sangam/", ignoreCase = true)
            }?.let { a ->
                resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
            }.orEmpty()

        val metadataRows = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bmeta-row\\b[^\"']*[\"'][^>]*>").findAll(pubTabHtml)
            .mapNotNull { m ->
                val block = extractBalancedTagBlock(pubTabHtml, m.range.first, "div") ?: return@mapNotNull null
                val k = stripInlineHtml(
                    Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\b(?:meta-key|meta-k)\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                        .find(block)?.groupValues?.getOrNull(1).orEmpty()
                )
                val v = stripInlineHtml(
                    Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\b(?:meta-val|meta-v)\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                        .find(block)?.groupValues?.getOrNull(1).orEmpty()
                )
                if (k.isBlank() || v.isBlank()) null else GranthalayMetaRow(k, v)
            }.toList()

        // Other Khands (#panel-khands <section> or <div> from book.php OR #tab-khands legacy)
        val khandsTabHtml = extractPanelBlockById(html, "panel-khands", "tab-khands")
        val otherKhands = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bkhand-item\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
            .findAll(khandsTabHtml).mapNotNull { m ->
                val url = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(m.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                val inner = m.groupValues[2]
                val thumb = resolveGranthalayMediaUrl(
                    ATTR_SRC_REGEX.find(IMG_REGEX.find(inner)?.groupValues?.getOrNull(1).orEmpty())?.groupValues?.getOrNull(1).orEmpty()
                )
                val badge = stripInlineHtml(
                    Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:khand-item-badge|khand-num)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                        .find(inner)?.groupValues?.getOrNull(1).orEmpty()
                )
                val title = stripInlineHtml(
                    Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bkhand-item-title\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(inner)?.groupValues?.getOrNull(1)
                        ?: Regex("(?is)<strong[^>]*>(.*?)</strong>").find(inner)?.groupValues?.getOrNull(1)
                        ?: inner
                )
                val price = normalizeRupeeText(
                    stripInlineHtml(
                        Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bkhand-item-price\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                            .find(inner)?.groupValues?.getOrNull(1).orEmpty()
                    )
                )
                if (title.isBlank() || url.isBlank()) null
                else GranthalayBook(
                    title = title,
                    bookUrl = url,
                    detailUrl = url,
                    coverUrl = thumb.ifBlank { coverUrl },
                    tagline = badge,
                    priceText = price,
                    isFree = price.contains("निःशुल्क") || price.contains("free", ignoreCase = true)
                )
            }.toList()

        // Endless category carousels (.section-card / .sug-book-card from book.php OR .endless-sec / .mini-book legacy)
        val endlessRows = Regex("(?is)<section\\b[^>]*class=[\"'][^\"']*\\b(?:section-card|endless-sec)\\b[^\"']*[\"'][^>]*>")
            .findAll(html).mapNotNull { m ->
                val block = extractBalancedTagBlock(html, m.range.first, "section") ?: return@mapNotNull null
                val headA = ANCHOR_REGEX.find(block)?.takeIf { a ->
                    val cls = ATTR_CLASS_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty().lowercase()
                    !cls.contains("sug-book-card") && !cls.contains("mini-book") && !cls.contains("deity-card")
                }
                val headTitle = stripInlineHtml(
                    Regex("(?is)<h2\\b[^>]*class=[\"'][^\"']*\\bsec-title\\b[^\"']*[\"'][^>]*>(.*?)</h2>").find(block)?.groupValues?.getOrNull(1)
                        ?: Regex("(?is)<h[23][^>]*>(.*?)</h[23]>").find(block)?.groupValues?.getOrNull(1)
                        ?: headA?.groupValues?.getOrNull(2).orEmpty()
                )
                val catUrl = headA?.let { a ->
                    resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                }.orEmpty().ifBlank {
                    categoryChips.firstOrNull { chip ->
                        headTitle.contains(chip.nameHi, ignoreCase = true)
                    }?.url.orEmpty()
                }
                val miniCards = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\b(?:sug-book-card|mini-book)\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
                    .findAll(block).mapNotNull { b ->
                        val u = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(b.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                        val inner = b.groupValues[2]
                        val img = resolveGranthalayMediaUrl(
                            ATTR_SRC_REGEX.find(IMG_REGEX.find(inner)?.groupValues?.getOrNull(1).orEmpty())?.groupValues?.getOrNull(1).orEmpty()
                        )
                        val t = stripInlineHtml(
                            Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\b(?:sug-book-title|mini-book-title)\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                                .find(inner)?.groupValues?.getOrNull(1)
                                ?: ATTR_ALT_REGEX.find(IMG_REGEX.find(inner)?.groupValues?.getOrNull(1).orEmpty())?.groupValues?.getOrNull(1)
                                ?: inner
                        )
                        val p = normalizeRupeeText(
                            stripInlineHtml(
                                Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:sug-read-tag|mini-book-price|price-tag)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                                    .find(inner)?.groupValues?.getOrNull(1).orEmpty()
                            )
                        )
                        if (t.isBlank() || u.isBlank() || u == bookUrl) null
                        else GranthalayBook(
                            title = t,
                            bookUrl = u,
                            detailUrl = u,
                            coverUrl = img,
                            priceText = p,
                            isFree = p.contains("निःशुल्क") || p.contains("free", ignoreCase = true) || p.contains("पढ़ें")
                        )
                    }.toList()
                if (miniCards.isEmpty()) null
                else GranthalayCategoryBlock(
                    title = headTitle.ifBlank { "सुझावित पुस्तकें" },
                    categoryCode = extractCategoryCode(catUrl),
                    categoryUrl = catUrl,
                    books = miniCards.distinctBy { it.bookUrl }
                )
            }.toList()

        // Chapters & reader paragraphs (backward compat for older detail HTML)
        val chapters = mutableListOf<GranthalayChapter>()
        val chapterStarts = Regex("(?is)<(div|ul|section)\\b[^>]*class=[\"'][^\"']*(?:chapter|toc|index|adhyaay)[^\"']*[\"'][^>]*>")
            .findAll(html).toList()
        for (c in chapterStarts) {
            val cBlock = extractBalancedTagBlock(html, c.range.first, c.groupValues[1].lowercase()) ?: continue
            for (a in ANCHOR_REGEX.findAll(cBlock)) {
                val url = resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
                val label = stripInlineHtml(a.groupValues[2])
                if (url.isNotBlank() && label.isNotBlank()) {
                    chapters.add(GranthalayChapter(title = label, url = url))
                }
            }
        }
        val readerParagraphs = extractReaderParagraphs(html)

        val pdfUrl = ANCHOR_REGEX.findAll(html).firstOrNull { a ->
            ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty().contains(".pdf", ignoreCase = true)
        }?.let { a ->
            resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
        }.orEmpty()

        val readActionUrl = jsReadUrl.ifBlank {
            ANCHOR_REGEX.findAll(html).firstOrNull { a ->
                val attrs = a.groupValues[1].lowercase()
                val text = stripInlineHtml(a.groupValues[2]).lowercase()
                val href = ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
                href.isNotBlank() && !href.contains("/read.php", ignoreCase = false) && (
                    text.contains("read") || text.contains("पढ़ें") || text.contains("पढ़ना") ||
                        attrs.contains("read-btn") || href.contains("/read", ignoreCase = true) ||
                        href.contains("chapter", ignoreCase = true)
                    ) && !href.contains(".pdf", ignoreCase = true)
            }?.let { a ->
                resolveGranthalayPageUrl(ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty())
            }.orEmpty()
        }

        val related = (parseFeaturedBookCards(html) + endlessRows.flatMap { it.books })
            .filterNot { it.bookUrl == bookUrl }
            .distinctBy { it.bookUrl }

        return GranthalayBookDetail(
            title = h1Title,
            bookUrl = bookUrl,
            coverUrl = coverUrl,
            authorName = authorName,
            authorProfileUrl = authorProfileUrl,
            categoryLabel = categoryChips.firstOrNull()?.nameHi.orEmpty(),
            priceLabel = priceText.ifBlank { if (isFree) "निःशुल्क" else "" },
            isFree = isFree,
            isPurchased = isPurchased,
            description = combinedDescription,
            chapters = chapters.distinctBy { it.url },
            readerParagraphs = readerParagraphs,
            readActionUrl = readActionUrl,
            pdfUrl = pdfUrl,
            relatedBooks = related,
            bookId = jsBookId,
            slug = parsedSlug,
            bookCode = bookCode,
            bookTypeLabel = bookTypeLabel,
            tagline = tagline,
            mediaItems = if (mediaItems.isNotEmpty()) mediaItems else if (coverUrl.isNotBlank()) listOf(GranthalayMediaItem("image", "फ्रंट कवर", coverUrl)) else emptyList(),
            categoryChips = categoryChips,
            languageLabel = languageLabel,
            pageCountText = pageCountText,
            wordCountText = wordCountText,
            originalPriceText = normalizeRupeeText(originalPriceText),
            priceNum = parsedPriceNum,
            canReadBook = canReadBook,
            isFreeForUser = isFreeForUser,
            freePlanCodes = freePlanCodes,
            viewerWalletBalance = walletBalNum,
            viewerWalletFormatted = walletBalFormattedClean,
            isLoggedIn = isLoggedIn,
            shortIntro = shortIntro,
            fullIntro = fullIntro,
            introBlocks = introBlocks,
            deities = deities,
            contributors = contributors,
            publisherName = publisherName,
            publisherRole = publisherRole,
            publisherPhotoUrl = publisherPhotoUrl,
            publisherProfileUrl = publisherProfileUrl,
            publisherBannerUrl = publisherBannerUrl,
            metadataRows = metadataRows,
            otherKhands = otherKhands,
            endlessCategoryRows = endlessRows,
            shareText = shareText,
            shareUrl = shareUrl,
            bannerUrl = bannerUrl,
            videoUrl = videoUrl
        )
    }

    private fun extractPanelBlockById(html: String, vararg ids: String): String {
        val pattern = ids.joinToString("|") { Regex.escape(it) }
        val match = Regex("(?is)<(section|div)\\b[^>]*id=[\"'](?:$pattern)[\"'][^>]*>").find(html)
            ?: return ""
        return extractBalancedTagBlock(html, match.range.first, match.groupValues[1].lowercase()).orEmpty()
    }

    private fun stripBalancedTagBlocks(html: String, regex: Regex, tagName: String): String {
        val matches = regex.findAll(html).toList()
        if (matches.isEmpty()) return html
        val sb = StringBuilder(html.length)
        var cursor = 0
        for (m in matches) {
            if (m.range.first < cursor) continue
            val block = extractBalancedTagBlock(html, m.range.first, tagName) ?: continue
            sb.append(html, cursor, m.range.first)
            sb.append(' ')
            cursor = (m.range.first + block.length).coerceAtMost(html.length)
        }
        if (cursor < html.length) sb.append(html, cursor, html.length)
        return sb.toString()
    }

    fun extractSlugFromBookUrl(url: String): String {
        val clean = url.trim().substringBefore("?").substringBefore("#").trimEnd('/')
        val querySlug = Regex("[?&]slug=([^&#]+)", RegexOption.IGNORE_CASE).find(url)?.groupValues?.getOrNull(1)
        if (!querySlug.isNullOrBlank()) {
            return runCatching { java.net.URLDecoder.decode(querySlug, "UTF-8") }.getOrDefault(querySlug).trim()
        }
        val last = clean.substringAfterLast('/')
        return if (last.isBlank() ||
            last.equals("granthalay", ignoreCase = true) ||
            last.endsWith(".php", ignoreCase = true) ||
            last.equals("read", ignoreCase = true)
        ) {
            ""
        } else {
            last
        }
    }

    private fun parseContributors(containerHtml: String): List<GranthalayContributor> {
        val out = mutableListOf<GranthalayContributor>()
        val cards = Regex("(?is)<(div|a)\\b[^>]*class=[\"'][^\"']*\\b(?:person-card|contrib-card|author-card)\\b[^\"']*[\"'][^>]*>").findAll(containerHtml)
        for (m in cards) {
            val tag = m.groupValues[1].lowercase()
            val block = extractBalancedTagBlock(containerHtml, m.range.first, tag) ?: continue
            val photo = resolveGranthalayMediaUrl(
                ATTR_SRC_REGEX.find(IMG_REGEX.find(block)?.groupValues?.getOrNull(1).orEmpty())?.groupValues?.getOrNull(1).orEmpty()
            )
            val role = stripInlineHtml(
                Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:person-role|contrib-role)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                    .find(block)?.groupValues?.getOrNull(1).orEmpty()
            )
            val name = stripInlineHtml(
                Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:person-name|contrib-name)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                    .find(block)?.groupValues?.getOrNull(1).orEmpty()
            )
            val bio = stripInlineHtml(
                Regex("(?is)<(?:div|span|p)\\b[^>]*class=[\"'][^\"']*\\b(?:person-bio|contrib-bio)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span|p)>")
                    .find(block)?.groupValues?.getOrNull(1).orEmpty()
            )
            val profileUrl = (ATTR_HREF_REGEX.find(m.value)?.groupValues?.getOrNull(1)
                ?: ANCHOR_REGEX.findAll(block).firstOrNull { a ->
                    ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1).orEmpty()
                        .let { it.isNotBlank() && it != "#" }
                }?.let { a -> ATTR_HREF_REGEX.find(a.groupValues[1])?.groupValues?.getOrNull(1) })
                ?.let(::resolveGranthalayPageUrl)
                .orEmpty()
            if (name.isNotBlank()) {
                out.add(GranthalayContributor(name = name, role = role, bio = bio, photoUrl = photo, profileUrl = profileUrl))
            }
        }
        return out
    }

    fun parseReaderHtml(
        html: String,
        readUrl: String,
        fallbackTitle: String = "",
        fallbackCover: String = "",
        fallbackDetailUrl: String = ""
    ): GranthalayReaderData {
        val bookMetaRaw = SimpleJson.extractJsAssignment(html, "BOOK_META")
        val bookMeta = if (bookMetaRaw != null) SimpleJson.parseObject(bookMetaRaw) else emptyMap()
        val canReadJs = SimpleJson.extractJsAssignment(html, "CAN_READ_BOOK")?.trim()?.equals("true", ignoreCase = true)
        val langCode = SimpleJson.extractJsAssignment(html, "BOOK_LANG")
            ?.let(SimpleJson::decodeJsStringLiteral).orEmpty().ifBlank { "hi" }

        val bookId = bookMeta.intVal("id")
        val bookCode = bookMeta.str("code").ifBlank {
            stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\br-book-sub\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
            ).removePrefix("कोड:").trim()
        }
        val slug = bookMeta.str("slug")
        val title = bookMeta.str("title").ifBlank {
            stripInlineHtml(
                Regex("(?is)<h1\\b[^>]*class=[\"'][^\"']*\\br-book-title\\b[^\"']*[\"'][^>]*>(.*?)</h1>")
                    .find(html)?.groupValues?.getOrNull(1)
                    ?: Regex("(?is)<h1[^>]*>(.*?)</h1>").find(html)?.groupValues?.getOrNull(1).orEmpty()
            )
        }.ifBlank { fallbackTitle.ifBlank { "ग्रंथ पाठ" } }

        val coverUrl = resolveGranthalayMediaUrl(bookMeta.str("image")).ifBlank { fallbackCover }
        val detailUrl = resolveGranthalayPageUrl(bookMeta.str("url")).ifBlank { fallbackDetailUrl }
        val recordUrl = resolveGranthalayPageUrl(bookMeta.str("recordUrl"))
            .ifBlank { if (readUrl.isNotBlank()) "$readUrl${if (readUrl.contains('?')) '&' else '?'}action=record_reading_history" else "" }

        val hasLockWrap = html.contains("class=\"lock-wrap\"", ignoreCase = true) ||
            html.contains("यह ग्रंथ लॉक है")
        val canRead = canReadJs ?: !hasLockWrap

        val lockedMessage = if (!canRead) {
            stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\block-desc\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
            ).ifBlank { "यह पुस्तक पढ़ने के लिए पहले इसे अपने वॉलेट से खरीदें।" }
        } else ""

        val displayPrice = stripInlineHtml(
            Regex("(?is)<a\\b[^>]*class=[\"'][^\"']*\\bbtn-buy\\b[^\"']*[\"'][^>]*>(.*?)</a>")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        )

        // Parse .r-block elements cleanly in exact order
        val blocks = mutableListOf<GranthalayReaderBlock>()
        val blockMatches = Regex("(?is)<div\\b([^>]*class=[\"'][^\"']*\\br-block\\b[^\"']*[\"'][^>]*)>").findAll(html).toList()
        for ((idx, m) in blockMatches.withIndex()) {
            val attrs = m.groupValues[1]
            val id = Regex("(?is)\\bid\\s*=\\s*[\"']([^\"']*)[\"']").find(attrs)?.groupValues?.getOrNull(1)
                ?.ifBlank { "blk-$idx" } ?: "blk-$idx"
            val tag = Regex("(?is)\\bdata-tag\\s*=\\s*[\"']([^\"']*)[\"']").find(attrs)?.groupValues?.getOrNull(1)
                ?.lowercase()?.ifBlank { "p" } ?: "p"
            val blockHtml = extractBalancedTagBlock(html, m.range.first, "div") ?: continue
            val text = stripHtmlTags(blockHtml)
            if (text.isNotBlank()) {
                blocks.add(GranthalayReaderBlock(index = blocks.size, id = id, tag = tag, text = text))
            }
        }

        // Fallback if server rendered standard <p>/<h1-h4>/<blockquote> inside reader-content
        if (blocks.isEmpty() && canRead) {
            extractReaderParagraphs(html).forEachIndexed { idx, para ->
                blocks.add(GranthalayReaderBlock(index = idx, id = "blk-$idx", tag = "p", text = para))
            }
        }

        val tocTree = buildHierarchicalToc(blocks)

        return GranthalayReaderData(
            bookId = bookId,
            bookCode = bookCode,
            slug = slug,
            title = title,
            coverUrl = coverUrl,
            detailUrl = detailUrl,
            readUrl = readUrl,
            langCode = langCode,
            canRead = canRead,
            lockedMessage = lockedMessage,
            displayPrice = displayPrice,
            recordHistoryUrl = recordUrl,
            blocks = blocks,
            tocTree = tocTree
        )
    }

    fun buildHierarchicalToc(blocks: List<GranthalayReaderBlock>): List<GranthalayTocNode> {
        val headingTags = mapOf("h1" to 1, "h2" to 2, "h3" to 3, "h4" to 4)
        val headings = blocks.mapNotNull { blk ->
            val lvl = headingTags[blk.tag.lowercase()] ?: return@mapNotNull null
            if (blk.text.isBlank()) return@mapNotNull null
            Triple(blk, lvl, mutableListOf<Any>())
        }
        if (headings.isEmpty()) return emptyList()

        // Mutable builder node
        class BuilderNode(
            val id: String,
            val blockIndex: Int,
            val title: String,
            val level: Int,
            val children: MutableList<BuilderNode> = mutableListOf()
        ) {
            fun freeze(): GranthalayTocNode = GranthalayTocNode(
                id = id,
                blockIndex = blockIndex,
                title = title,
                level = level,
                children = children.map { it.freeze() }
            )
        }

        val roots = mutableListOf<BuilderNode>()
        val stack = ArrayList<BuilderNode>()

        for ((blk, level, _) in headings) {
            val node = BuilderNode(id = blk.id, blockIndex = blk.index, title = blk.text, level = level)
            while (stack.isNotEmpty() && stack.last().level >= level) {
                stack.removeAt(stack.lastIndex)
            }
            if (stack.isEmpty()) {
                roots.add(node)
            } else {
                stack.last().children.add(node)
            }
            stack.add(node)
        }

        return roots.map { it.freeze() }
    }

    fun parsePurchaseResponse(jsonStr: String): GranthalayPurchaseResult {
        val trimmed = jsonStr.trim()
        val jsonPayload = if (trimmed.startsWith("{")) {
            trimmed
        } else {
            val start = trimmed.indexOf('{')
            val end = trimmed.lastIndexOf('}')
            if (start in 0 until end) trimmed.substring(start, end + 1) else trimmed
        }
        val map = SimpleJson.parseObject(jsonPayload)
        if (map.isEmpty()) {
            return GranthalayPurchaseResult(ok = false, message = "सर्वर से अमान्य प्रतिक्रिया प्राप्त हुई।")
        }

        val statusStr = map.str("status")
        val ok = map.boolVal("ok") ||
            map.boolVal("success") ||
            statusStr.equals("ok", ignoreCase = true) ||
            statusStr.equals("success", ignoreCase = true)

        val rawMessage = listOf("message", "msg", "error", "error_msg")
            .firstNotNullOfOrNull { key -> map.str(key).trim().takeIf { it.isNotEmpty() } }
            .orEmpty()

        val redirectStr = map.str("redirect")
        val loggedInExplicitFalse = ("loggedIn" in map && !map.boolVal("loggedIn")) ||
            ("logged_in" in map && !map.boolVal("logged_in"))
        val msgIndicatesLogin = !ok && (
            rawMessage.contains("login first", ignoreCase = true) ||
                rawMessage.contains("please login", ignoreCase = true) ||
                rawMessage.contains("not logged", ignoreCase = true) ||
                rawMessage.contains("session expired", ignoreCase = true) ||
                rawMessage.contains("लॉगिन", ignoreCase = true)
            )
        val notLoggedIn = map.boolVal("not_logged_in") ||
            map.boolVal("notLoggedIn") ||
            loggedInExplicitFalse ||
            (!ok && redirectStr.contains("login.php", ignoreCase = true)) ||
            msgIndicatesLogin

        val explicitInsufficient = map.boolVal("insufficient_balance") ||
            map.boolVal("insufficientBalance") ||
            map.boolVal("low_balance")
        val msgIndicatesInsufficient = !ok && !notLoggedIn && (
            rawMessage.contains("insufficient", ignoreCase = true) ||
                rawMessage.contains("not enough balance", ignoreCase = true) ||
                rawMessage.contains("low balance", ignoreCase = true) ||
                rawMessage.contains("अपर्याप्त", ignoreCase = true) ||
                rawMessage.contains("पर्याप्त राशि नहीं", ignoreCase = true) ||
                rawMessage.contains("बैलेंस कम", ignoreCase = true)
            )
        val insufficientBalance = explicitInsufficient || msgIndicatesInsufficient

        val balanceKeys = listOf("wallet_balance", "new_balance", "wallet_bal", "balance", "inr_balance", "inr_wallet")
        val matchedBalanceKey = balanceKeys.firstOrNull { key -> map.containsKey(key) && map[key] != null }
        val walletBalance = matchedBalanceKey?.let { parseMoneyDouble(map[it]) } ?: 0.0
        val hasWalletBalance = matchedBalanceKey != null && parseMoneyDouble(map[matchedBalanceKey]) != null

        val rawWalletFormatted = listOf("wallet_formatted", "balance_formatted", "new_balance_formatted")
            .firstNotNullOfOrNull { key -> map.str(key).trim().takeIf { it.isNotEmpty() } }
            .orEmpty()
        val walletFormatted = stripRupeePrefix(rawWalletFormatted).ifBlank {
            if (hasWalletBalance) formatCleanAmount(walletBalance) else ""
        }

        val rawAmountFormatted = listOf("amount_formatted", "paid_formatted", "amount", "paid_amount", "price")
            .firstNotNullOfOrNull { key -> map.str(key).trim().takeIf { it.isNotEmpty() } }
            .orEmpty()
        val txId = listOf("tx_id", "txId", "transaction_id", "txn_id")
            .firstNotNullOfOrNull { key -> map.str(key).trim().takeIf { it.isNotEmpty() } }
            .orEmpty()
        val rawReadUrl = listOf("read_url", "readUrl")
            .firstNotNullOfOrNull { key -> map.str(key).trim().takeIf { it.isNotEmpty() } }
            .orEmpty()
            .ifBlank { if (ok) map.str("redirect_url") else "" }

        val finalMessage = when {
            notLoggedIn && (rawMessage.isBlank() || rawMessage.equals("Please login first", ignoreCase = true)) ->
                "आपका सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"
            else -> rawMessage
        }

        return GranthalayPurchaseResult(
            ok = ok,
            insufficientBalance = insufficientBalance,
            notLoggedIn = notLoggedIn,
            message = finalMessage,
            amountFormatted = stripRupeePrefix(rawAmountFormatted),
            walletBalance = walletBalance,
            walletFormatted = walletFormatted,
            txId = txId,
            readUrl = resolveGranthalayPageUrl(rawReadUrl),
            hasWalletBalance = hasWalletBalance
        )
    }

    fun parseBookGridHtml(
        html: String,
        fallbackTitle: String,
        query: String = "",
        pageUrl: String = ""
    ): GranthalayBookGridResult {
        val h1Title = stripInlineHtml(
            Regex("(?is)<h1[^>]*>(.*?)</h1>").find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).ifBlank { fallbackTitle }

        val collected = mutableListOf<GranthalayBook>()
        collected.addAll(parseFeaturedBookCards(html))
        if (collected.isEmpty()) collected.addAll(parseMiniBookCards(html))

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
                val rawTitle = stripInlineHtml(
                    Regex("(?is)<(?:div|h[2-5]|p)[^>]*class=[\"'][^\"']*(?:title|name)[^\"']*[\"'][^>]*>(.*?)</(?:div|h[2-5]|p)>")
                        .find(inner)?.groupValues?.getOrNull(1)
                        ?: Regex("(?is)<h[2-5][^>]*>(.*?)</h[2-5]>").find(inner)?.groupValues?.getOrNull(1)
                        ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                        ?: inner
                )
                if (rawTitle.isBlank()) continue
                val price = Regex("(₹\\s*[\\d,.]+|निःशुल्क|Free)", RegexOption.IGNORE_CASE)
                    .find(stripInlineHtml(inner))?.value.orEmpty()
                collected.add(
                    GranthalayBook(
                        title = rawTitle,
                        bookUrl = resolvedUrl,
                        detailUrl = resolvedUrl,
                        coverUrl = coverUrl,
                        priceText = price,
                        isFree = price.contains("निःशुल्क") || price.equals("Free", ignoreCase = true)
                    )
                )
            }
        }

        val nextPageUrl = ANCHOR_REGEX.findAll(html).firstOrNull { m ->
            val attrs = m.groupValues[1].lowercase()
            val text = stripInlineHtml(m.groupValues[2]).lowercase()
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
            val title = stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bfeatured-card-title\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(inner)?.groupValues?.getOrNull(1)
                    ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                    ?: inner
            )
            val priceRaw = stripInlineHtml(
                Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\bprice-tag\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                    .find(inner)?.groupValues?.getOrNull(1)
                    ?: Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bfeatured-card-price\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(inner)?.groupValues?.getOrNull(1)
                    ?: ""
            )
            val lowerInner = inner.lowercase()
            val isFree = priceRaw.contains("निःशुल्क") || priceRaw.contains("free", ignoreCase = true) || lowerInner.contains("free")
            val hasAccess = isFree || lowerInner.contains("purchased") || lowerInner.contains("खरीदी")
            if (title.isNotBlank() && bookUrl.isNotBlank()) {
                out.add(
                    GranthalayBook(
                        title = title,
                        bookUrl = bookUrl,
                        detailUrl = bookUrl,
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
            val title = stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bmini-book-title\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(inner)?.groupValues?.getOrNull(1)
                    ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                    ?: inner
            )
            if (title.isNotBlank() && bookUrl.isNotBlank()) {
                out.add(GranthalayBook(title = title, bookUrl = bookUrl, detailUrl = bookUrl, coverUrl = coverUrl))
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
            val name = stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bdeity-scroll-name\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(inner)?.groupValues?.getOrNull(1)
                    ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                    ?: inner
            )
            if (name.isNotBlank()) {
                out.add(GranthalayDeity(name = name, photoUrl = photoUrl, profileUrl = profileUrl, isMale = isMale))
            }
        }
        return out.distinctBy { it.name + "|" + it.profileUrl }
    }

    private fun parseAuthorBoxes(containerHtml: String): List<GranthalayAuthorBlock> {
        val out = mutableListOf<GranthalayAuthorBlock>()
        val boxStarts = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bauthor-box\\b[^\"']*[\"'][^>]*>")
            .findAll(containerHtml).toList()

        for (boxMarker in boxStarts) {
            val boxHtml = extractBalancedTagBlock(containerHtml, boxMarker.range.first, "div") ?: continue
            val imgAttrs = IMG_REGEX.find(boxHtml)?.groupValues?.getOrNull(1).orEmpty()
            val photoUrl = resolveGranthalayMediaUrl(ATTR_SRC_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty())
            val name = stripInlineHtml(
                Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bauthor-name\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                    .find(boxHtml)?.groupValues?.getOrNull(1)
                    ?: ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1)
                    ?: ""
            )
            val role = stripInlineHtml(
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

    fun parseSangamProfileHtml(
        html: String,
        profileUrl: String,
        fallbackName: String = "",
        fallbackRole: String = "",
        fallbackPhoto: String = ""
    ): SangamProfileData {
        val ogTitle = decodeHtmlEntities(
            Regex("(?is)<meta\\b[^>]*property=[\"']og:title[\"'][^>]*content=[\"']([^\"']*)[\"']")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).substringBefore("| Shri").substringBefore("- Shri").trim()
        val ogDesc = decodeHtmlEntities(
            Regex("(?is)<meta\\b[^>]*property=[\"']og:description[\"'][^>]*content=[\"']([^\"']*)[\"']")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).trim()
        val ogImage = resolveGranthalayMediaUrl(
            Regex("(?is)<meta\\b[^>]*property=[\"']og:image[\"'][^>]*content=[\"']([^\"']*)[\"']")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        )

        val rawH1Inner = Regex("(?is)<h1\\b[^>]*class=[\"'][^\"']*\\b(?:profile-name|user-name|entity-name|sangam-name|display-name)\\b[^\"']*[\"'][^>]*>(.*?)</h1>")
            .find(html)?.groupValues?.getOrNull(1)
            ?: Regex("(?is)<(?:div|h[1-2])\\b[^>]*class=[\"'][^\"']*\\b(?:profile-name|sangam-title|org-name|person-name)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|h[1-2])>")
                .find(html)?.groupValues?.getOrNull(1)
            ?: Regex("(?is)<h1[^>]*>(.*?)</h1>").find(html)?.groupValues?.getOrNull(1).orEmpty()
        val h1Name = stripInlineHtml(
            Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\b(?:verified-badge|blue-tick)\\b[^\"']*[\"'][^>]*>.*?</span>")
                .replace(rawH1Inner, "")
        ).replace(Regex("[✓✔]"), "").trim()
        val displayName = h1Name
            .ifBlank { ogTitle }
            .ifBlank { fallbackName }
            .ifBlank { "संगम प्रोफ़ाइल" }

        val cleanPath = profileUrl.substringBefore("?").substringBefore("#").trimEnd('/')
        val urlUsername = cleanPath.substringAfterLast('/').takeIf {
            it.isNotBlank() && !it.equals("sangam", ignoreCase = true) && !it.equals("profile", ignoreCase = true)
        }.orEmpty()
        val handleText = stripInlineHtml(
            Regex("(?is)<(?:div|span|p)\\b[^>]*class=[\"'][^\"']*\\b(?:username|handle|profile-handle|user-handle)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span|p)>")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).trim().trimStart('@').ifBlank { urlUsername }

        val roleBadge = stripInlineHtml(
            Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:role-badge|profile-role|user-badge|entity-type|pad-badge|category-pill)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                .find(html)?.groupValues?.getOrNull(1)
                ?: Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*(?<![-])\\bbadge\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).ifBlank { fallbackRole }

        val avatarImg = resolveGranthalayMediaUrl(
            Regex("(?is)<img\\b([^>]*class=[\"'][^\"']*(?:avatar|profile-photo|profile-img|dp-img|user-photo|org-logo)[^\"']*[\"'][^>]*)>")
                .find(html)?.groupValues?.getOrNull(1)?.let { ATTR_SRC_REGEX.find(it)?.groupValues?.getOrNull(1) }.orEmpty()
        ).ifBlank { ogImage }.ifBlank { fallbackPhoto }

        val coverImg = resolveGranthalayMediaUrl(
            Regex("(?is)<img\\b([^>]*class=[\"'][^\"']*(?:cover|banner|hero-bg|profile-cover)[^\"']*[\"'][^>]*)>")
                .find(html)?.groupValues?.getOrNull(1)?.let { ATTR_SRC_REGEX.find(it)?.groupValues?.getOrNull(1) }.orEmpty()
        )

        val bioText = extractRawIntroText(
            Regex("(?is)<(?:div|p)\\b[^>]*class=[\"'][^\"']*\\b(?:bio|profile-bio|about-text|user-bio|description|tagline)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|p)>")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        ).ifBlank { ogDesc }

        val locationText = stripInlineHtml(
            Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:location|city|address|place)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        )

        val isVerified = html.contains("verified-badge", ignoreCase = true) ||
            html.contains("blue-tick", ignoreCase = true) ||
            html.contains("bi-patch-check", ignoreCase = true)

        val stats = mutableListOf<SangamProfileStat>()
        Regex("(?is)<(?:div|a)\\b[^>]*class=[\"'][^\"']*\\b(?:stat-box|stat-item|metric-item|profile-stat)\\b[^\"']*[\"'][^>]*>")
            .findAll(html).forEach { m ->
                val tag = if (m.value.lowercase().startsWith("<a")) "a" else "div"
                val blk = extractBalancedTagBlock(html, m.range.first, tag) ?: return@forEach
                val valTxt = stripInlineHtml(
                    Regex("(?is)<(?:div|span|strong)\\b[^>]*class=[\"'][^\"']*\\b(?:stat-val|stat-num|count|val)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span|strong)>")
                        .find(blk)?.groupValues?.getOrNull(1).orEmpty()
                )
                val lblTxt = stripInlineHtml(
                    Regex("(?is)<(?:div|span)\\b[^>]*class=[\"'][^\"']*\\b(?:stat-label|stat-lbl|lbl|label)\\b[^\"']*[\"'][^>]*>(.*?)</(?:div|span)>")
                        .find(blk)?.groupValues?.getOrNull(1).orEmpty()
                )
                if (valTxt.isNotBlank() && lblTxt.isNotBlank()) {
                    stats.add(SangamProfileStat(label = lblTxt, value = valTxt))
                }
            }

        val infoRows = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bmeta-row\\b[^\"']*[\"'][^>]*>").findAll(html)
            .mapNotNull { m ->
                val block = extractBalancedTagBlock(html, m.range.first, "div") ?: return@mapNotNull null
                val k = stripInlineHtml(
                    Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\b(?:meta-key|meta-k)\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                        .find(block)?.groupValues?.getOrNull(1).orEmpty()
                )
                val v = stripInlineHtml(
                    Regex("(?is)<span\\b[^>]*class=[\"'][^\"']*\\b(?:meta-val|meta-v)\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                        .find(block)?.groupValues?.getOrNull(1).orEmpty()
                )
                if (k.isBlank() || v.isBlank()) null else GranthalayMetaRow(k, v)
            }.toList()

        val books = (parseFeaturedBookCards(html) + parseMiniBookCards(html) + parseBookGridHtml(html, displayName).books)
            .filter { it.title.isNotBlank() && isLikelyBookUrl(it.bookUrl) }
            .distinctBy { it.bookUrl }

        return SangamProfileData(
            profileUrl = profileUrl,
            username = handleText,
            name = displayName,
            roleOrBadge = roleBadge,
            bio = bioText,
            photoUrl = avatarImg,
            coverUrl = coverImg,
            locationText = locationText,
            isVerified = isVerified,
            stats = stats.distinctBy { it.label }.take(6),
            infoRows = infoRows.distinctBy { it.label },
            books = books,
            rawHtmlAvailable = html.isNotBlank()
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
            .map { stripInlineHtml(it.groupValues[1]) }
            .filter { it.isNotBlank() }
            .toList()
        if (pMatches.isNotEmpty()) return pMatches

        val plain = stripInlineHtml(noScripts)
        return if (plain.length > 20) listOf(plain) else emptyList()
    }

    fun isLikelyBookUrl(url: String): Boolean {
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
            "/granthalay/scan-search.php",
            "/granthalay/books",
            "/granthalay/books.php",
            "/granthalay/history",
            "/granthalay/history.php",
            "/granthalay/my-books",
            "/granthalay/my-books.php",
            "/granthalay/ebooks",
            "/granthalay/about"
        )
        if (path in excluded && !lower.contains("book=") && !lower.contains("slug=") && !lower.contains("id=")) {
            return false
        }
        if (lower.contains("?cat=") && !lower.contains("book=")) return false
        return true
    }

    fun stripRupeePrefix(raw: String): String {
        return raw.replace("₹", "").trim()
    }

    fun normalizeRupeeText(raw: String): String {
        return raw.replace(Regex("₹\\s*₹+"), "₹").trim()
    }

    fun formatCleanAmount(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value)
        }
    }

    fun hasSufficientBalance(walletBalance: Double, bookPrice: Double): Boolean {
        if (bookPrice <= 0.0) return true
        val walletPaise = kotlin.math.round(walletBalance * 100.0).toLong()
        val pricePaise = kotlin.math.round(bookPrice * 100.0).toLong()
        return walletPaise >= pricePaise
    }

    private fun parseJsNumber(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .trim('"', '\'')
            .replace("₹", "")
            .replace(",", "")
            .replace(Regex("(?i)(rs\\.?|inr)"), "")
            .trim()
        return cleaned.toDoubleOrNull()
    }

    private fun parseMoneyDouble(raw: Any?): Double? {
        return when (raw) {
            is Number -> raw.toDouble()
            is String -> parseJsNumber(raw)
            else -> null
        }
    }

    private fun extractRawIntroText(rawHtml: String): String {
        if (rawHtml.isBlank()) return ""
        val noScripts = SCRIPT_STYLE_REGEX.replace(rawHtml, " ")
        val withBreaks = Regex("(?is)<(?:br\\s*/?|/p|/div|/li|/tr|/h[1-6])>").replace(noScripts, "\n")
        val noTags = TAG_REGEX.replace(withBreaks, "")
        return decodeHtmlEntities(noTags)
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
    }

    private fun tryParseIntroJsonValue(rawText: String): Any? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            val parsed = SimpleJson.parseValue(trimmed)
            if (parsed is Map<*, *> || parsed is List<*>) return parsed
        }
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            val unwrapped = SimpleJson.parseValue(trimmed) as? String
            if (!unwrapped.isNullOrBlank()) {
                val inner = unwrapped.trim()
                if (inner.startsWith("{") || inner.startsWith("[")) {
                    val parsed = SimpleJson.parseValue(inner)
                    if (parsed is Map<*, *> || parsed is List<*>) return parsed
                }
            }
        }
        return null
    }

    fun parseIntroBlocks(
        rawShort: String,
        rawFull: String,
        fallbackDesc: String = ""
    ): List<GranthalayIntroBlock> {
        val out = mutableListOf<GranthalayIntroBlock>()
        if (rawShort.isNotBlank()) {
            val shortJson = tryParseIntroJsonValue(rawShort)
            if (shortJson != null) {
                convertJsonToIntroBlocks(shortJson, out, defaultAsHighlight = true)
            } else {
                val clean = stripHtmlTags(rawShort)
                if (clean.isNotBlank()) {
                    out.add(GranthalayIntroBlock(type = "highlight", title = "संक्षिप्त परिचय", text = clean))
                }
            }
        }

        val bodySource = rawFull.ifBlank { if (out.isEmpty()) fallbackDesc else "" }
        if (bodySource.isNotBlank()) {
            val bodyJson = tryParseIntroJsonValue(bodySource)
            if (bodyJson != null) {
                convertJsonToIntroBlocks(bodyJson, out, defaultAsHighlight = false)
            } else {
                appendPlainTextIntroBlocks(bodySource, out)
            }
        }

        return out.filter {
            it.title.isNotBlank() || it.text.isNotBlank() || it.items.isNotEmpty()
        }
    }

    private fun appendPlainTextIntroBlocks(rawText: String, out: MutableList<GranthalayIntroBlock>) {
        val cleanAll = stripHtmlTags(rawText)
        if (cleanAll.isBlank()) return
        val chunks = cleanAll.split(Regex("\\n{2,}"))
        for (chunk in chunks) {
            val lines = chunk.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            val bulletLines = lines.filter {
                it.startsWith("• ") || it.startsWith("- ") || it.startsWith("* ") ||
                    Regex("^\\d+[.)]\\s+").containsMatchIn(it)
            }
            if (bulletLines.size >= 2 && bulletLines.size == lines.size) {
                out.add(
                    GranthalayIntroBlock(
                        type = "list",
                        items = bulletLines.map { line ->
                            line.replace(Regex("^(?:[•\\-*]|\\d+[.)])\\s+"), "").trim()
                        }.filter { it.isNotBlank() }
                    )
                )
            } else {
                val joined = lines.joinToString("\n")
                when {
                    joined.startsWith("## ") -> out.add(GranthalayIntroBlock(type = "subheading", text = joined.removePrefix("## ").trim()))
                    joined.startsWith("# ") -> out.add(GranthalayIntroBlock(type = "heading", text = joined.removePrefix("# ").trim()))
                    joined.startsWith("॥") && joined.endsWith("॥") && joined.length <= 240 ->
                        out.add(GranthalayIntroBlock(type = "quote", text = joined))
                    else -> out.add(GranthalayIntroBlock(type = "paragraph", text = joined))
                }
            }
        }
    }

    private fun convertJsonToIntroBlocks(
        node: Any?,
        out: MutableList<GranthalayIntroBlock>,
        defaultAsHighlight: Boolean = false
    ) {
        when (node) {
            is List<*> -> {
                val nonNull = node.filterNotNull()
                if (nonNull.isEmpty()) return
                val allPrimitive = nonNull.all { it is String || it is Number || it is Boolean }
                if (allPrimitive) {
                    val items = nonNull.map { cleanJsonScalarText(it) }.filter { it.isNotBlank() }
                    if (items.isNotEmpty()) {
                        out.add(GranthalayIntroBlock(type = "list", items = items))
                    }
                    return
                }
                for (item in nonNull) {
                    convertJsonToIntroBlocks(item, out, defaultAsHighlight)
                }
            }

            is Map<*, *> -> {
                // Case 1: Editor.js { "blocks": [...] }
                val blocksAny = node["blocks"] as? List<*>
                if (blocksAny != null) {
                    for (b in blocksAny) {
                        val bMap = b as? Map<*, *> ?: continue
                        val bType = bMap.str("type").lowercase()
                        val dataMap = (bMap["data"] as? Map<*, *>) ?: bMap
                        appendTypedMapBlock(bType, dataMap, out)
                    }
                    return
                }

                // Case 2: Single typed block { "type": "...", ... }
                val explicitType = node.str("type").ifBlank { node.str("tag").ifBlank { node.str("kind") } }.lowercase()
                if (explicitType.isNotBlank() &&
                    (node.containsKey("text") || node.containsKey("content") || node.containsKey("title") ||
                        node.containsKey("items") || node.containsKey("data") || node.containsKey("body"))
                ) {
                    val payload = (node["data"] as? Map<*, *>) ?: node
                    appendTypedMapBlock(explicitType, payload, out)
                    return
                }

                // Case 3: Structured chapter/section/topic object { "heading": "...", "text": "...", "points": [...] }
                val rootTitle = cleanJsonScalarText(
                    node["heading"] ?: node["title"] ?: node["name"] ?: node["label"] ?: node["शीर्षक"]
                )
                val rootText = cleanJsonScalarText(
                    node["text"] ?: node["content"] ?: node["description"] ?: node["desc"] ?: node["body"] ?: node["meaning"] ?: node["भावार्थ"]
                )
                val rootQuote = cleanJsonScalarText(node["shloka"] ?: node["sloka"] ?: node["quote"] ?: node["mantra"] ?: node["श्लोक"])
                val handledKeys = mutableSetOf(
                    "id", "time", "version", "type", "tag", "kind", "style",
                    "heading", "title", "name", "label", "शीर्षक",
                    "text", "content", "description", "desc", "body", "meaning", "भावार्थ",
                    "shloka", "sloka", "quote", "mantra", "श्लोक"
                )

                if (rootTitle.isNotBlank() && rootText.isNotBlank() && rootText.length <= 70 &&
                    node.keys.none { it !in handledKeys }
                ) {
                    out.add(GranthalayIntroBlock(type = "key_value", title = rootTitle, text = rootText))
                    return
                }

                if (rootTitle.isNotBlank()) {
                    out.add(
                        GranthalayIntroBlock(
                            type = if (defaultAsHighlight) "subheading" else "heading",
                            text = rootTitle
                        )
                    )
                }
                if (rootQuote.isNotBlank()) {
                    out.add(GranthalayIntroBlock(type = "quote", text = rootQuote))
                }
                if (rootText.isNotBlank()) {
                    out.add(
                        GranthalayIntroBlock(
                            type = if (defaultAsHighlight) "highlight" else "paragraph",
                            text = rootText
                        )
                    )
                }

                val listContainer = node["sections"] ?: node["chapters"] ?: node["items"] ?: node["points"] ?: node["highlights"] ?: node["list"]
                if (listContainer != null) {
                    val containerKey = listOf("sections", "chapters", "items", "points", "highlights", "list")
                        .firstOrNull { node[it] != null }
                    if (containerKey != null) handledKeys.add(containerKey)
                    convertJsonToIntroBlocks(listContainer, out, defaultAsHighlight = false)
                }

                // Case 4: Remaining arbitrary key-value fields
                for ((kRaw, vRaw) in node) {
                    val kStr = kRaw?.toString().orEmpty().trim()
                    if (kStr.isBlank() || kStr.lowercase() in handledKeys || vRaw == null) continue
                    val label = prettifyIntroKey(kStr)
                    when (vRaw) {
                        is Map<*, *> -> {
                            out.add(GranthalayIntroBlock(type = "heading", text = label))
                            convertJsonToIntroBlocks(vRaw, out, defaultAsHighlight = false)
                        }
                        is List<*> -> {
                            out.add(GranthalayIntroBlock(type = "subheading", text = label))
                            convertJsonToIntroBlocks(vRaw, out, defaultAsHighlight = false)
                        }
                        else -> {
                            val cleanVal = cleanJsonScalarText(vRaw)
                            if (cleanVal.isBlank()) continue
                            val kLow = kStr.lowercase()
                            when {
                                kLow.contains("summary") || kLow.contains("highlight") || kLow.contains("short") || kLow.contains("सारांश") ->
                                    out.add(GranthalayIntroBlock(type = "highlight", title = label, text = cleanVal))
                                kLow.contains("shloka") || kLow.contains("mantra") || kLow.contains("quote") || kLow.contains("verse") || kLow.contains("श्लोक") ->
                                    out.add(GranthalayIntroBlock(type = "quote", title = label, text = cleanVal))
                                cleanVal.length <= 72 && !cleanVal.contains('\n') ->
                                    out.add(GranthalayIntroBlock(type = "key_value", title = label, text = cleanVal))
                                else -> {
                                    out.add(GranthalayIntroBlock(type = "subheading", text = label))
                                    out.add(GranthalayIntroBlock(type = "paragraph", text = cleanVal))
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val scalar = cleanJsonScalarText(node)
                if (scalar.isNotBlank()) {
                    out.add(
                        GranthalayIntroBlock(
                            type = if (defaultAsHighlight) "highlight" else "paragraph",
                            text = scalar
                        )
                    )
                }
            }
        }
    }

    private fun appendTypedMapBlock(
        bType: String,
        dataMap: Map<*, *>,
        out: MutableList<GranthalayIntroBlock>
    ) {
        val headingText = cleanJsonScalarText(
            dataMap["text"] ?: dataMap["title"] ?: dataMap["heading"] ?: dataMap["label"]
        )
        val bodyText = cleanJsonScalarText(
            dataMap["text"] ?: dataMap["content"] ?: dataMap["body"] ?: dataMap["message"] ?: dataMap["description"]
        )
        val caption = cleanJsonScalarText(dataMap["caption"] ?: dataMap["title"] ?: dataMap["label"])

        when (bType) {
            "header", "heading", "h1", "h2" -> {
                val lvl = dataMap.intVal("level", 2)
                if (headingText.isNotBlank()) {
                    out.add(
                        GranthalayIntroBlock(
                            type = if (lvl <= 2 && bType != "h3" && bType != "h4") "heading" else "subheading",
                            text = headingText
                        )
                    )
                }
            }
            "subheading", "h3", "h4" -> {
                if (headingText.isNotBlank()) out.add(GranthalayIntroBlock(type = "subheading", text = headingText))
            }
            "quote", "shloka", "sloka", "mantra", "verse", "blockquote" -> {
                if (bodyText.isNotBlank()) {
                    out.add(
                        GranthalayIntroBlock(
                            type = "quote",
                            title = if (caption != bodyText) caption else "",
                            text = bodyText
                        )
                    )
                }
            }
            "highlight", "callout", "warning", "summary", "info" -> {
                val msg = cleanJsonScalarText(dataMap["message"] ?: dataMap["text"] ?: dataMap["content"] ?: dataMap["description"])
                val ttl = cleanJsonScalarText(dataMap["title"] ?: dataMap["label"])
                if (msg.isNotBlank() || ttl.isNotBlank()) {
                    out.add(GranthalayIntroBlock(type = "highlight", title = ttl, text = msg))
                }
            }
            "list", "checklist", "ul", "ol" -> {
                val rawItems = (dataMap["items"] as? List<*>) ?: emptyList<Any?>()
                val items = extractListItemsRecursively(rawItems)
                if (items.isNotEmpty()) {
                    out.add(
                        GranthalayIntroBlock(
                            type = "list",
                            title = if (caption.isNotBlank() && caption != items.firstOrNull()) caption else "",
                            items = items
                        )
                    )
                }
            }
            "table" -> {
                val rows = (dataMap["content"] as? List<*>) ?: emptyList<Any?>()
                rows.forEach { r ->
                    val cols = (r as? List<*>)?.map { cleanJsonScalarText(it) }?.filter { it.isNotBlank() }.orEmpty()
                    if (cols.size == 2) {
                        out.add(GranthalayIntroBlock(type = "key_value", title = cols[0], text = cols[1]))
                    } else if (cols.isNotEmpty()) {
                        out.add(GranthalayIntroBlock(type = "paragraph", text = cols.joinToString(" • ")))
                    }
                }
            }
            "key_value", "kv", "meta" -> {
                val k = cleanJsonScalarText(dataMap["key"] ?: dataMap["label"] ?: dataMap["title"])
                val v = cleanJsonScalarText(dataMap["value"] ?: dataMap["text"] ?: dataMap["content"])
                if (k.isNotBlank() && v.isNotBlank()) {
                    out.add(GranthalayIntroBlock(type = "key_value", title = k, text = v))
                }
            }
            "delimiter", "divider", "hr" -> Unit
            else -> {
                if (caption.isNotBlank() && bodyText.isNotBlank() && caption != bodyText) {
                    out.add(GranthalayIntroBlock(type = "subheading", text = caption))
                }
                if (bodyText.isNotBlank()) {
                    out.add(GranthalayIntroBlock(type = "paragraph", text = bodyText))
                } else {
                    val rawItems = (dataMap["items"] as? List<*>) ?: emptyList<Any?>()
                    val items = extractListItemsRecursively(rawItems)
                    if (items.isNotEmpty()) {
                        out.add(GranthalayIntroBlock(type = "list", items = items))
                    }
                }
            }
        }
    }

    private fun extractListItemsRecursively(rawItems: List<*>): List<String> {
        val res = mutableListOf<String>()
        for (item in rawItems) {
            when (item) {
                is Map<*, *> -> {
                    val txt = cleanJsonScalarText(item["content"] ?: item["text"] ?: item["title"] ?: item["label"])
                    if (txt.isNotBlank()) res.add(txt)
                    val sub = item["items"] as? List<*>
                    if (!sub.isNullOrEmpty()) {
                        res.addAll(extractListItemsRecursively(sub))
                    }
                }
                else -> {
                    val txt = cleanJsonScalarText(item)
                    if (txt.isNotBlank()) res.add(txt)
                }
            }
        }
        return res
    }

    private fun cleanJsonScalarText(value: Any?): String {
        if (value == null) return ""
        val raw = when (value) {
            is String -> value
            is Number, is Boolean -> value.toString()
            else -> return ""
        }
        return stripHtmlTags(raw)
    }

    private fun prettifyIntroKey(key: String): String {
        return when (key.trim().lowercase()) {
            "summary", "short_intro", "saransh" -> "मुख्य सारांश"
            "intro", "introduction", "parichay", "about" -> "ग्रंथ परिचय"
            "highlights", "key_points", "features", "visheshta" -> "प्रमुख विशेषताएँ"
            "topics", "subjects", "vishay", "contents" -> "मुख्य विषय"
            "benefits", "laabh" -> "पठन लाभ"
            "audience", "for_whom" -> "किसके लिए उपयोगी"
            "author_note", "note" -> "विशेष टिप्पणी"
            "language", "bhasha" -> "भाषा"
            "chapters", "adhyaya" -> "प्रमुख अध्याय"
            else -> key.replace('_', ' ').trim().replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(java.util.Locale.getDefault()) else ch.toString()
            }
        }
    }

    private fun introBlocksToPlainText(blocks: List<GranthalayIntroBlock>): String {
        if (blocks.isEmpty()) return ""
        return blocks.mapNotNull { b ->
            when {
                b.type == "key_value" && b.title.isNotBlank() -> "${b.title}: ${b.text}"
                b.type == "list" && b.items.isNotEmpty() -> b.items.joinToString("\n") { "• $it" }
                b.title.isNotBlank() && b.text.isNotBlank() -> "${b.title}\n${b.text}"
                b.text.isNotBlank() -> b.text
                b.title.isNotBlank() -> b.title
                else -> null
            }
        }.joinToString("\n\n").trim()
    }
}
