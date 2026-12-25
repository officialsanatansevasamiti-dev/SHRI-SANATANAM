package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object SangamParsers {

    private val SUGGESTION_CARD_REGEX = Regex(
        "(?is)<div\\b[^>]*>\\s*<span\\b[^>]*>\\s*सुझाव\\s*</span>(.*?)</div>\\s*(?=<div\\b[^>]*class=[\"'][^\"']*shrink-0|</div>\\s*</section>)"
    )
    private val IMG_SRC_REGEX = Regex("(?is)<img\\b[^>]*\\b(?:src|data-src|data-original|data-lazy-src)=[\"']([^\"']*)[\"']")
    private val BG_IMG_REGEX = Regex("(?is)background-image\\s*:\\s*url\\([\"']?([^\"')]+)[\"']?\\)")
    private val HREF_SANGAM_REGEX = Regex("(?is)\\bhref=[\"'](?:https?://[^/\"']+)?/?sangam/(?:profile/)?([^\"'/?#]+)[\"']")
    private val FOLLOW_HANDLE_REGEX = Regex("@([A-Za-z0-9_.-]+)")
    private val ATTR_DATA_OFFSET = Regex("(?is)\\bdata-offset=[\"'](\\d+)[\"']")
    private val ATTR_DATA_HAS_MORE = Regex("(?is)\\bdata-has-more=[\"']([01])[\"']")
    private val ATTR_DATA_USER = Regex("(?is)\\bdata-user=[\"']([^\"']*)[\"']")
    private val SANGAM_ID_REGEX = Regex("""sangamId\s*:\s*(\d+)""")
    private val TAG_STRIP_REGEX = Regex("(?is)<[^>]+>")

    fun extractBalancedJsonArrayAfter(html: String, varName: String): String? {
        val declRegex = Regex("""\b(?:const|let|var)\s+${Regex.escape(varName)}\s*=\s*""")
        val match = declRegex.find(html) ?: return null
        var idx = match.range.last + 1
        while (idx < html.length && html[idx].isWhitespace()) idx++
        if (idx >= html.length || html[idx] != '[') return null

        var depth = 0
        var inString = false
        var escaped = false
        for (i in idx until html.length) {
            val c = html[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
            } else {
                when (c) {
                    '"' -> inString = true
                    '[' -> depth++
                    ']' -> {
                        depth--
                        if (depth == 0) {
                            return html.substring(idx, i + 1)
                        }
                    }
                }
            }
        }
        return null
    }

    fun parseInitialFeedHtml(html: String): SangamFeedPageResult {
        val storiesJson = extractBalancedJsonArrayAfter(html, "FEED_STORIES") ?: "[]"
        val postsJson = extractBalancedJsonArrayAfter(html, "FEED_POSTS") ?: "[]"
        val stories = parseStoriesArray(storiesJson)
        val posts = parsePostsArray(postsJson)
        val htmlSuggestions = parseSuggestionsFromHtml(html, posts, stories)
        val suggestions = mergeUnlimitedSuggestions(
            existing = emptyList(),
            incoming = htmlSuggestions,
            posts = posts,
            stories = stories
        )
        val attrs = parseLoadMoreMetadata(html, "feedLoadMore", defaultOffset = posts.size)
        return SangamFeedPageResult(
            stories = stories,
            suggestions = suggestions,
            posts = posts,
            nextOffset = attrs.offset,
            hasMore = attrs.hasMore,
            userFilter = attrs.user
        )
    }

    fun parseInitialCollectionHtml(
        html: String,
        kind: SangamCollectionKind
    ): SangamCollectionPageResult {
        val postsJson = extractBalancedJsonArrayAfter(html, kind.jsVarName) ?: "[]"
        val posts = parsePostsArray(postsJson)
        val attrs = parseLoadMoreMetadata(html, kind.loadMoreElementId, defaultOffset = posts.size)
        val badgeCountRegex = Regex(
            "(?is)id=[\"']${Regex.escape(kind.countBadgeId)}[\"'][^>]*>\\s*(\\d+)\\s*<"
        )
        val totalCount = badgeCountRegex.find(html)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: posts.size
        return SangamCollectionPageResult(
            kind = kind,
            posts = posts,
            totalCount = totalCount.coerceAtLeast(posts.size),
            nextOffset = attrs.offset,
            hasMore = attrs.hasMore
        )
    }

    fun extractJsonObject(raw: String): JSONObject? {
        val trimmed = raw.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return null
        // Fast path: pure JSON object
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            return runCatching { JSONObject(trimmed) }.getOrNull()
        }
        // Fallback: server may have emitted PHP notice/whitespace before JSON body
        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        if (firstBrace in 0 until lastBrace) {
            val candidate = trimmed.substring(firstBrace, lastBrace + 1)
            return runCatching { JSONObject(candidate) }.getOrNull()
        }
        return null
    }

    fun isUnknownActionMessage(message: String): Boolean {
        val lower = message.trim().lowercase()
        return lower == "unknown action" ||
            lower.contains("unknown action") ||
            lower.contains("invalid action")
    }

    fun friendlyServerError(rawBody: String, jsonMessage: String = ""): String {
        val cleanMsg = jsonMessage.trim()
        if (cleanMsg.isNotEmpty()) {
            val lower = cleanMsg.lowercase()
            return when {
                isUnknownActionMessage(cleanMsg) ->
                    "सर्वर पर फ़ीड एक्शन उपलब्ध नहीं है (feed.php अपडेट आवश्यक)।"
                lower.contains("database") || lower.contains("sql") || lower.contains("pdo") ->
                    "सर्वर डेटाबेस में अस्थायी समस्या है। कृपया कुछ देर बाद पुनः प्रयास करें।"
                lower.contains("login_required") || lower.contains("unauthorized") ->
                    "कृपया आगे बढ़ने के लिए लॉगिन करें।"
                else -> cleanMsg
            }
        }

        val sample = rawBody.trim().take(240).lowercase()
        return when {
            sample.isEmpty() -> "सर्वर से कोई उत्तर नहीं मिला। कृपया पुनः प्रयास करें।"
            sample.contains("database") || sample.contains("pdo") || sample.contains("sqlstate") || sample.contains("mysql") ->
                "सर्वर डेटाबेस में अस्थायी समस्या है। कृपया कुछ देर बाद पुनः प्रयास करें।"
            sample.contains("unknown action") ->
                "सर्वर पर फ़ीड एक्शन उपलब्ध नहीं है (feed.php अपडेट आवश्यक)।"
            sample.startsWith("<") || sample.contains("<html") || sample.contains("<!doctype") ->
                "सर्वर से अमान्य पेज उत्तर प्राप्त हुआ। कृपया रिफ़्रेश करें।"
            else -> "और पोस्ट लोड नहीं हो सकीं। कृपया पुनः प्रयास करें।"
        }
    }

    fun parseLoadMorePostsResponse(jsonStr: String): SangamLoadMoreResult {
        val obj = extractJsonObject(jsonStr)
            ?: return SangamLoadMoreResult(
                ok = false,
                message = friendlyServerError(rawBody = jsonStr)
            )
        return runCatching {
            val ok = obj.optBoolean("ok", false)
            val rawMsg = obj.optString("msg", "").ifBlank { obj.optString("error", "") }.ifBlank { obj.optString("message", "") }
            val arr = obj.optJSONArray("posts")
            val posts = if (arr != null) parsePostsJsonArray(arr) else emptyList()
            val hasMore = obj.optBoolean("has_more", false) || obj.optInt("has_more", 0) == 1
            val offset = obj.optInt("offset", posts.size)
            val friendlyMsg = if (ok) {
                rawMsg
            } else {
                friendlyServerError(rawBody = jsonStr, jsonMessage = rawMsg)
            }
            SangamLoadMoreResult(
                ok = ok,
                posts = posts,
                nextOffset = offset,
                hasMore = hasMore,
                message = friendlyMsg,
                isUnknownAction = !ok && isUnknownActionMessage(rawMsg)
            )
        }.getOrElse {
            SangamLoadMoreResult(
                ok = false,
                message = friendlyServerError(rawBody = jsonStr)
            )
        }
    }

    fun parseStoriesArray(jsonArrayStr: String): List<SangamStoryUser> {
        return runCatching {
            val arr = JSONArray(jsonArrayStr)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val slidesArr = obj.optJSONArray("slides")
                        ?: obj.optJSONArray("stories")
                        ?: JSONArray()
                    val slides = buildList {
                        for (j in 0 until slidesArr.length()) {
                            val sObj = slidesArr.optJSONObject(j) ?: continue
                            val rawSrc = sObj.optString("src", sObj.optString("url", ""))
                            if (rawSrc.isBlank()) continue
                            val rawThumb = sObj.optString("thumb", "")
                                .ifBlank { sObj.optString("thumbnail", "") }
                                .ifBlank { sObj.optString("poster", "") }
                                .ifBlank { sObj.optString("cover", "") }
                                .ifBlank { sObj.optString("cover_url", "") }
                            add(
                                SangamStorySlide(
                                    id = sObj.optLong("id", 0L),
                                    type = sObj.optString("type", "image"),
                                    src = PortalUrls.resolveAssetUrl(rawSrc, ""),
                                    thumb = if (rawThumb.isBlank()) "" else PortalUrls.resolveAssetUrl(rawThumb, ""),
                                    caption = sObj.optString("caption", "").trim(),
                                    link = sObj.optString("link", "").trim(),
                                    time = sObj.optString("time", "").trim()
                                )
                            )
                        }
                    }
                    if (slides.isEmpty()) continue
                    val rawUserPhoto = obj.optString("photo", "")
                        .ifBlank { obj.optString("profile_photo", "") }
                        .ifBlank { obj.optString("avatar", "") }
                    val resolvedUserPhoto = if (rawUserPhoto.isBlank()) "" else PortalUrls.resolveAssetUrl(rawUserPhoto, "")
                    add(
                        SangamStoryUser(
                            accountId = obj.optLong("account_id", obj.optLong("id", 0L)),
                            username = obj.optString("username", "").trim(),
                            name = obj.optString("name", "भक्त").trim().ifBlank { "भक्त" },
                            photo = if (isRealProfilePhotoUrl(resolvedUserPhoto)) resolvedUserPhoto else "",
                            type = obj.optString("type", "user"),
                            slides = slides
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun parsePostsArray(jsonArrayStr: String): List<SangamPost> {
        return runCatching {
            parsePostsJsonArray(JSONArray(jsonArrayStr))
        }.getOrElse { emptyList() }
    }

    private fun parsePostsJsonArray(arr: JSONArray): List<SangamPost> {
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(parsePostJson(obj))
            }
        }
    }

    fun parsePostJson(obj: JSONObject): SangamPost {
        val ownerObj = obj.optJSONObject("owner") ?: JSONObject()
        val rawUsername = ownerObj.optString("username", "").trim()
        val owner = SangamPostOwner(
            id = ownerObj.optLong("id", 0L),
            username = rawUsername,
            name = ownerObj.optString("name", rawUsername).trim().ifBlank { "सनातन सदस्य" },
            photo = PortalUrls.resolveAssetUrl(ownerObj.optString("photo", ""), ""),
            type = ownerObj.optString("type", "user"),
            code = ownerObj.optString("code", ""),
            badge = ownerObj.optString("badge", ""),
            frame = ownerObj.optString("frame", "").let {
                if (it.isBlank()) "" else PortalUrls.resolveAssetUrl(it, "")
            },
            badgeLabel = ownerObj.optString("badge_label", "").trim(),
            followers = ownerObj.optInt("followers", 0)
        )

        val mediaArr = obj.optJSONArray("media") ?: JSONArray()
        val mediaList = buildList {
            for (i in 0 until mediaArr.length()) {
                val mObj = mediaArr.optJSONObject(i) ?: continue
                val rawUrl = mObj.optString("url", mObj.optString("src", ""))
                val rawSrc = mObj.optString("src", rawUrl)
                if (rawUrl.isBlank() && rawSrc.isBlank()) continue
                val rawThumb = mObj.optString("thumb", "")
                    .ifBlank { mObj.optString("thumbnail", "") }
                    .ifBlank { mObj.optString("poster", "") }
                    .ifBlank { mObj.optString("cover", "") }
                    .ifBlank { mObj.optString("video_thumb", "") }
                add(
                    SangamMediaItem(
                        type = mObj.optString("type", "image"),
                        src = PortalUrls.resolveAssetUrl(rawSrc, ""),
                        url = PortalUrls.resolveAssetUrl(rawUrl, ""),
                        thumb = if (rawThumb.isBlank()) "" else PortalUrls.resolveAssetUrl(rawThumb, "")
                    )
                )
            }
        }

        val postId = obj.optLong("id", 0L)
        val defaultPermalink = if (rawUsername.isNotBlank()) {
            "${PortalUrls.BASE_URL}/sangam/$rawUsername/feed/post=$postId"
        } else {
            PortalUrls.SANGAM_FEED
        }

        val allowCommentsInt = obj.opt("allow_comments")
        val allowComments = when (allowCommentsInt) {
            is Boolean -> allowCommentsInt
            is Number -> allowCommentsInt.toInt() != 0
            is String -> allowCommentsInt != "0" && !allowCommentsInt.equals("false", ignoreCase = true)
            else -> true
        }

        val viewerLiked = obj.optBoolean("viewer_liked", obj.optBoolean("liked", false))
        val viewerNamaskar = obj.optBoolean("viewer_namaskar", obj.optBoolean("namaskar", false))
        val viewerSaved = obj.optBoolean("viewer_saved", obj.optBoolean("saved", false))

        return SangamPost(
            id = postId,
            code = obj.optString("code", ""),
            type = obj.optString("type", "post"),
            aspect = obj.optString("aspect", "4:5"),
            orientation = obj.optString("orientation", "portrait"),
            title = obj.optString("title", "").trim(),
            caption = obj.optString("caption", "").trim(),
            cover = obj.optString("cover", "").let {
                if (it.isBlank()) "" else PortalUrls.resolveAssetUrl(it, "")
            },
            media = mediaList,
            linkUrl = obj.optString("link_url", "").trim(),
            ogImage = obj.optString("og_image", "").let {
                if (it.isBlank()) "" else PortalUrls.resolveAssetUrl(it, "")
            },
            ogTitle = obj.optString("og_title", "").trim(),
            ogDesc = obj.optString("og_desc", "").trim(),
            place = obj.optString("place", "").trim(),
            likes = obj.optInt("likes", 0),
            comments = obj.optInt("comments", 0),
            shares = obj.optInt("shares", 0),
            views = obj.optInt("views", 0),
            namaskars = obj.optInt("namaskars", 0),
            viewerLiked = viewerLiked,
            viewerNamaskar = viewerNamaskar,
            viewerSaved = viewerSaved,
            hideLike = obj.optBoolean("hide_like", false) || obj.optInt("hide_like", 0) == 1,
            hideNamaskar = obj.optBoolean("hide_namaskar", false) || obj.optInt("hide_namaskar", 0) == 1,
            allowComments = allowComments,
            publishedAt = obj.optString("published_at", ""),
            timeAgo = obj.optString("time_ago", "").trim(),
            drishyamMode = obj.optString("drishyam_mode", "single"),
            drishyamSeriesId = obj.optLong("drishyam_series_id", 0L),
            isBoosted = obj.optBoolean("is_boosted", false) || obj.optInt("is_boosted", 0) == 1,
            isFollowed = obj.optBoolean("is_followed", false) || obj.optInt("is_followed", 0) == 1,
            owner = owner,
            permalink = PortalUrls.resolveAssetUrl(obj.optString("permalink", ""), defaultPermalink),
            shareSamvad = obj.optString("share_samvad", obj.optString("samvad_share", "")).trim()
        )
    }

    fun parseSuggestionsFromHtml(
        html: String,
        posts: List<SangamPost> = emptyList(),
        stories: List<SangamStoryUser> = emptyList()
    ): List<SangamSuggestion> {
        val knownIdByUsername = buildMap {
            posts.forEach { if (it.owner.username.isNotBlank() && it.owner.id > 0L) put(it.owner.username.lowercase(), it.owner.id) }
            stories.forEach { if (it.username.isNotBlank() && it.accountId > 0L) put(it.username.lowercase(), it.accountId) }
        }
        val knownPhotoByUsername = buildMap {
            posts.forEach {
                if (it.owner.username.isNotBlank() && isRealProfilePhotoUrl(it.owner.photo)) {
                    put(it.owner.username.lowercase(), PortalUrls.resolveAssetUrl(it.owner.photo, ""))
                }
            }
            stories.forEach {
                if (it.username.isNotBlank() && isRealProfilePhotoUrl(it.photo)) {
                    putIfAbsent(it.username.lowercase(), PortalUrls.resolveAssetUrl(it.photo, ""))
                }
            }
        }
        val knownFollowedByUsername = buildMap {
            posts.forEach { if (it.owner.username.isNotBlank()) put(it.owner.username.lowercase(), it.isFollowed) }
        }

        val results = mutableListOf<SangamSuggestion>()
        val seen = mutableSetOf<String>()

        fun extractSuggestionFromBlock(block: String) {
            val hrefUser = HREF_SANGAM_REGEX.find(block)?.groupValues?.getOrNull(1)
                ?.takeIf { it.lowercase() !in setOf("feed", "feed.php", "profile", "liked", "saved", "namaskar", "search", "events", "padadhikari", "daan", "daan-list", "followers", "followings", "posts", "share") }
                .orEmpty()
            val handleUser = FOLLOW_HANDLE_REGEX.find(block)?.groupValues?.getOrNull(1).orEmpty()
            val username = hrefUser.ifBlank { handleUser }.trim().trimStart('@')
            if (username.isBlank() || !seen.add(username.lowercase())) return

            val key = username.lowercase()
            val rawImg = IMG_SRC_REGEX.findAll(block)
                .map { it.groupValues[1].trim() }
                .firstOrNull { isRealProfilePhotoUrl(it) }
                ?: BG_IMG_REGEX.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val resolvedPhoto = rawImg
                .takeIf { isRealProfilePhotoUrl(it) }
                ?.let { PortalUrls.resolveAssetUrl(it, "") }
                ?: knownPhotoByUsername[key].orEmpty()

            val pMatches = Regex("(?is)<(?:p|h[3-5]|div)\\b[^>]*class=[\"'][^\"']*(?:name|title)[^\"']*[\"'][^>]*>(.*?)</(?:p|h[3-5]|div)>")
                .findAll(block)
                .map { cleanHtmlText(it.groupValues[1]) }
                .filter { it.isNotBlank() && !it.startsWith("@") && it != "सुझाव" }
                .toList()
                .ifEmpty {
                    Regex("(?is)<p\\b[^>]*>(.*?)</p>").findAll(block)
                        .map { cleanHtmlText(it.groupValues[1]) }
                        .filter { it.isNotBlank() && !it.startsWith("@") && it != "सुझाव" }
                        .toList()
                }
            val name = pMatches.firstOrNull()?.ifBlank { username } ?: username

            results.add(
                SangamSuggestion(
                    name = name,
                    username = username,
                    photo = resolvedPhoto,
                    accountId = knownIdByUsername[key] ?: 0L,
                    isFollowed = knownFollowedByUsername[key] ?: false
                )
            )
        }

        // Strategy 1: Explicit suggest-card / suggestion-card blocks
        val cardClassRegex = Regex("(?is)<(?:a|div|article|li)\\b[^>]*class=[\"'][^\"']*(?:suggest-card|suggestion-card|sangam-suggest)[^\"']*[\"'][^>]*>(.*?)</(?:a|div|article|li)>")
        for (match in cardClassRegex.findAll(html)) {
            extractSuggestionFromBlock(match.value)
        }

        // Strategy 2: "<span ...>सुझाव</span>" blocks — search outward safely so nested <div> never cuts off <img>!
        val spanRegex = Regex("(?is)<span\\b[^>]*>\\s*सुझाव\\s*</span>")
        for (match in spanRegex.findAll(html)) {
            val anchorAfter = html.indexOf("</a>", match.range.last)
            val end = if (anchorAfter > 0 && anchorAfter - match.range.last < 900) {
                anchorAfter + 4
            } else {
                (match.range.last + 700).coerceAtMost(html.length)
            }
            // Look backwards up to 900 chars or previous suggestion badge so we always capture the card's <img> & <a href>
            val prevBadge = html.lastIndexOf("सुझाव", (match.range.first - 1).coerceAtLeast(0))
            val minStart = if (prevBadge >= 0 && match.range.first - prevBadge < 1000) prevBadge + 5 else (match.range.first - 900).coerceAtLeast(0)
            val openDiv = html.indexOf("<div", minStart)
            val openA = html.indexOf("<a ", minStart)
            val start = when {
                openDiv in minStart..match.range.first -> openDiv
                openA in minStart..match.range.first -> openA
                else -> minStart
            }
            extractSuggestionFromBlock(html.substring(start, end))
        }
        return results
    }

    /**
     * Builds a rich, NEVER-capped suggestions list by combining:
     * 1) Existing discovered suggestions (across previous pages)
     * 2) Newly parsed HTML suggestions
     * 3) Unique real creators from feed posts (including paginated loadMore batches)
     * 4) Unique real creators from stories
     * Automatically upgrades any missing/placeholder photo to a real photo when discovered!
     */
    fun mergeUnlimitedSuggestions(
        existing: List<SangamSuggestion>,
        incoming: List<SangamSuggestion>,
        posts: List<SangamPost>,
        stories: List<SangamStoryUser>,
        excludeUsername: String = ""
    ): List<SangamSuggestion> {
        val excludeKey = excludeUsername.trim().trimStart('@').lowercase()
        val ordered = LinkedHashMap<String, SangamSuggestion>()

        fun upsert(candidate: SangamSuggestion) {
            val uname = candidate.username.trim().trimStart('@')
            val key = uname.lowercase()
            if (uname.isBlank() || (excludeKey.isNotBlank() && key == excludeKey)) return
            val existingItem = ordered[key]
            val candidatePhoto = if (isRealProfilePhotoUrl(candidate.photo)) {
                PortalUrls.resolveAssetUrl(candidate.photo, "")
            } else ""
            if (existingItem == null) {
                ordered[key] = candidate.copy(
                    username = uname,
                    name = candidate.name.ifBlank { uname },
                    photo = candidatePhoto
                )
            } else {
                val upgradedPhoto = when {
                    isRealProfilePhotoUrl(existingItem.photo) -> existingItem.photo
                    candidatePhoto.isNotBlank() -> candidatePhoto
                    else -> ""
                }
                ordered[key] = existingItem.copy(
                    name = if (existingItem.name == existingItem.username && candidate.name.isNotBlank()) candidate.name else existingItem.name,
                    photo = upgradedPhoto,
                    accountId = if (existingItem.accountId > 0L) existingItem.accountId else candidate.accountId,
                    isFollowed = existingItem.isFollowed || candidate.isFollowed
                )
            }
        }

        existing.forEach(::upsert)
        incoming.forEach(::upsert)

        // Mine real unique creators from stories (prioritize unfollowed / real photos)
        stories.forEach { st ->
            if (st.username.isNotBlank()) {
                upsert(
                    SangamSuggestion(
                        name = st.name.ifBlank { st.username },
                        username = st.username,
                        photo = st.photo,
                        accountId = st.accountId,
                        isFollowed = false
                    )
                )
            }
        }

        // Mine real unique creators from posts (unfollowed first, then all others so list never runs dry!)
        val sortedPosts = posts.sortedBy { if (it.isFollowed) 1 else 0 }
        sortedPosts.forEach { p ->
            if (p.owner.username.isNotBlank()) {
                upsert(
                    SangamSuggestion(
                        name = p.owner.name.ifBlank { p.owner.username },
                        username = p.owner.username,
                        photo = p.owner.photo,
                        accountId = p.owner.id,
                        isFollowed = p.isFollowed
                    )
                )
            }
        }

        return ordered.values.toList()
    }

    fun parseSangamAccountIdFromProfileHtml(html: String): Long {
        return SANGAM_ID_REGEX.find(html)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
    }

    internal data class LoadMoreMetadata(
        val offset: Int,
        val hasMore: Boolean,
        val user: String
    )

    internal fun parseLoadMoreMetadata(
        html: String,
        elementId: String,
        defaultOffset: Int = 0
    ): LoadMoreMetadata {
        val tagRegex = Regex("(?is)<[^>]*\\bid=[\"']${Regex.escape(elementId)}[\"'][^>]*>")
        val tag = tagRegex.find(html)?.value.orEmpty()
        val offset = ATTR_DATA_OFFSET.find(tag)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: defaultOffset
        val hasMore = ATTR_DATA_HAS_MORE.find(tag)?.groupValues?.getOrNull(1) == "1"
        val user = ATTR_DATA_USER.find(tag)?.groupValues?.getOrNull(1).orEmpty()
        return LoadMoreMetadata(offset = offset, hasMore = hasMore, user = user)
    }

    private fun cleanHtmlText(raw: String): String {
        return TAG_STRIP_REGEX.replace(raw, " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
