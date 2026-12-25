package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Real backend parser & AJAX client matching /sangam/profile.php and /sangam/profile/sangthan.php.
 */
object SangamOrgRepository {

    /** Matches profile.php username sanitization: [^a-zA-Z0-9._-] */
    fun sanitizeUsername(raw: String): String =
        raw.trim().trimStart('@').replace(Regex("[^a-zA-Z0-9._-]"), "")

    /** Matches profile.php account_type alias normalization. */
    fun normalizeAccountType(raw: String?): String =
        when (raw.orEmpty().trim().lowercase()) {
            "organization", "org", "organisation", "samiti" -> "organisation"
            "personal", "person", "user" -> "user"
            "devalay", "god", "deity" -> "deity"
            "professional", "professional_user", "vibhuti" -> "professional"
            else -> raw.orEmpty().trim().lowercase().ifBlank { "user" }
        }

    fun isUnavailableHtml(html: String): Boolean =
        html.contains("Profile Unavailable", ignoreCase = true) ||
            html.contains("प्रोफ़ाइल को देखना चाहते हैं वह हमारे संगम में उपलब्ध नहीं", ignoreCase = true) ||
            html.contains("आप जिस प्रोफ़ाइल को देखना चाहते हैं", ignoreCase = true)

    fun isOrganisationProfileHtml(html: String): Boolean {
        if (html.isBlank()) return false
        val lower = html.lowercase()
        val hasRealSangthanMarkers =
            lower.contains("id=\"donationiframe\"") ||
                lower.contains("id='donationiframe'") ||
                lower.contains("data-tab=\"padadhikari\"") ||
                lower.contains("data-tab='padadhikari'") ||
                lower.contains("id=\"sub-drishyam\"") ||
                lower.contains("id='sub-drishyam'") ||
                lower.contains("id=\"sub-post\"") ||
                lower.contains("id='sub-post'") ||
                lower.contains("class=\"info-jump-wrap\"") ||
                lower.contains("class='info-jump-wrap'") ||
                lower.contains("class=\"donation-bar\"") ||
                lower.contains("class='donation-bar'") ||
                lower.contains("const sangam_id =") ||
                lower.contains("const sangam_id=") ||
                lower.contains("id=\"detailed-info\"") ||
                lower.contains("id='detailed-info'") ||
                lower.contains("sanatansevasamiti.shrisanatanam.com/") ||
                lower.contains("— समिति | श्री सनातनम्") ||
                lower.contains("/sangam/padadhikari/") ||
                lower.contains("/sangam/profile/daan/") ||
                lower.contains("/sangam/profile/daan-list/")
        val hasUserOnlyMarkers =
            (lower.contains("class=\"profile-shell\"") || lower.contains("class='profile-shell'")) &&
                lower.contains("section-achievements")
        return hasRealSangthanMarkers && !hasUserOnlyMarkers
    }

    private fun resolveMedia(raw: String?, fallback: String = PortalUrls.OFFICIAL_LOGO): String {
        val clean = raw.orEmpty().replace("\\/", "/").trim()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) return fallback
        return PortalUrls.resolveAssetUrl(clean, fallback)
    }

    private fun stripHtmlAndDecode(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(Regex("(?is)<br\\s*/?>"), "\n")
            .replace(Regex("(?is)</p>\\s*<p[^>]*>"), "\n\n")
            .replace(Regex("(?is)<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("[ \\t]+\\n"), "\n")
            .replace(Regex("\\n[ \\t]+"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun extractAttr(tag: String, attr: String): String {
        val m = Regex("(?is)\\b$attr\\s*=\\s*[\"']([^\"']*)[\"']").find(tag)
        return m?.groupValues?.get(1)?.trim().orEmpty()
    }

    /**
     * Balanced tag-depth extractor so nested <div> / <section> inside sangthan.php
     * (such as #sub-post, #sub-drishyam, .cover-wrap, .info-block, #detailed-info)
     * are extracted completely without truncating at the first closing tag.
     */
    private fun extractBalancedInner(html: String, openTagRegex: Regex, tagName: String): String {
        val match = openTagRegex.find(html) ?: return ""
        val contentStart = match.range.last + 1
        val tokenRegex = Regex("(?is)<(/?)\\s*$tagName\\b[^>]*?(/?)>")
        var depth = 1
        var cursor = contentStart
        while (cursor < html.length) {
            val tok = tokenRegex.find(html, cursor) ?: break
            val isClosing = tok.groupValues[1] == "/"
            val isSelfClosing = tok.groupValues[2] == "/"
            if (!isSelfClosing) {
                if (isClosing) {
                    depth--
                    if (depth == 0) {
                        return html.substring(contentStart, tok.range.first)
                    }
                } else {
                    depth++
                }
            }
            cursor = tok.range.last + 1
        }
        return html.substring(contentStart)
    }

    private fun extractAllBalancedInner(html: String, openTagRegex: Regex, tagName: String): List<String> {
        val results = mutableListOf<String>()
        var searchFrom = 0
        val tokenRegex = Regex("(?is)<(/?)\\s*$tagName\\b[^>]*?(/?)>")
        while (searchFrom < html.length) {
            val match = openTagRegex.find(html, searchFrom) ?: break
            val contentStart = match.range.last + 1
            var depth = 1
            var cursor = contentStart
            var endOfBlock = -1
            while (cursor < html.length) {
                val tok = tokenRegex.find(html, cursor) ?: break
                val isClosing = tok.groupValues[1] == "/"
                val isSelfClosing = tok.groupValues[2] == "/"
                if (!isSelfClosing) {
                    if (isClosing) {
                        depth--
                        if (depth == 0) {
                            results.add(html.substring(contentStart, tok.range.first))
                            endOfBlock = tok.range.last + 1
                            break
                        }
                    } else {
                        depth++
                    }
                }
                cursor = tok.range.last + 1
            }
            searchFrom = if (endOfBlock > searchFrom) endOfBlock else match.range.last + 1
        }
        return results
    }

    private fun extractInnerByClass(html: String, className: String, tag: String = "div"): String {
        val openRegex = Regex("(?is)<$tag\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\b(?:$className)\\b[^\"']*[\"'][^>]*>")
        return extractBalancedInner(html, openRegex, tag)
    }

    private fun extractJsString(js: String, key: String): String {
        val dq = Regex("(?s)\\b$key\\s*[:=]\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(js)
        if (dq != null) {
            return runCatching {
                JSONObject("{\"v\":\"${dq.groupValues[1]}\"}").getString("v")
            }.getOrDefault(dq.groupValues[1].replace("\\/", "/"))
        }
        val sq = Regex("(?s)\\b$key\\s*[:=]\\s*'((?:\\\\.|[^'\\\\])*)'").find(js)
        return sq?.groupValues?.get(1)?.replace("\\/", "/").orEmpty()
    }

    private fun extractJsConstLong(html: String, varName: String): Long {
        val m = Regex("(?:const|let|var)\\s+$varName\\s*=\\s*(\\d+)", RegexOption.IGNORE_CASE).find(html)
        return m?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    }

    private fun extractJsConstBool(html: String, varName: String): Boolean? {
        val m = Regex("(?:const|let|var)\\s+$varName\\s*=\\s*(true|false)", RegexOption.IGNORE_CASE).find(html)
        return m?.groupValues?.get(1)?.equals("true", ignoreCase = true)
    }

    private fun extractJsConstString(html: String, varName: String): String {
        val dq = Regex("(?:const|let|var)\\s+$varName\\s*=\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(html)
        if (dq != null) {
            return runCatching {
                JSONObject("{\"v\":\"${dq.groupValues[1]}\"}").getString("v")
            }.getOrDefault(dq.groupValues[1].replace("\\/", "/"))
        }
        val sq = Regex("(?:const|let|var)\\s+$varName\\s*=\\s*'((?:\\\\.|[^'\\\\])*)'").find(html)
        return sq?.groupValues?.get(1)?.replace("\\/", "/").orEmpty()
    }

    private fun parseFormattedCount(raw: String): Int {
        val clean = raw.trim().uppercase().replace(",", "")
        if (clean.isBlank()) return 0
        return when {
            clean.endsWith("M") -> ((clean.dropLast(1).toDoubleOrNull() ?: 0.0) * 1_000_000).toInt()
            clean.endsWith("K") -> ((clean.dropLast(1).toDoubleOrNull() ?: 0.0) * 1_000).toInt()
            else -> Regex("(\\d+)").find(clean)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        }
    }

    private fun parsePostIdFromUrl(url: String): Long {
        val postEq = Regex("post=(\\d+)").find(url)
        if (postEq != null) return postEq.groupValues[1].toLongOrNull() ?: 0L
        val drishyam = Regex("/drishyam/(\\d+)").find(url)
        if (drishyam != null) return drishyam.groupValues[1].toLongOrNull() ?: 0L
        return 0L
    }

    fun parseOrgProfileHtml(html: String, requestedUsername: String): SangamOrgProfileData {
        val cleanFallbackUser = sanitizeUsername(requestedUsername).ifBlank { requestedUsername.trim().trimStart('@') }

        if (isUnavailableHtml(html)) {
            return SangamOrgProfileData(
                username = cleanFallbackUser,
                isUnavailable = true,
                isFromServer = true
            )
        }

        // Handle: exact <div class="handle">@username</div> or fallback JS/URL
        val handleText = stripHtmlAndDecode(extractInnerByClass(html, "handle", "div"))
            .trimStart('@')
        val uname = sanitizeUsername(handleText)
            .ifBlank { sanitizeUsername(extractJsConstString(html, "ORG_USERNAME")) }
            .ifBlank { cleanFallbackUser }
        val encUser = URLEncoder.encode(uname, "UTF-8").replace("+", "%20")

        // Exact JS globals from sangthan.php
        val sangamId = extractJsConstLong(html, "SANGAM_ID")
            .takeIf { it > 0L }
            ?: Regex("(?is)(?:data-target-id|target_id)\\s*[=:]\\s*[\"']?(\\d+)").find(html)?.groupValues?.get(1)?.toLongOrNull()
            ?: 0L
        val isLoggedInServer = extractJsConstBool(html, "IS_LOGGED_IN") == true
        val loginUrl = extractJsConstString(html, "LOGIN_URL")

        // Follow state & followers count from JS globals + followBtn class + #followerCount
        val followBtnTag = Regex("(?is)<button\\b[^>]*id\\s*=\\s*[\"']followBtn[\"'][^>]*>").find(html)?.value.orEmpty()
        val btnHasFollowingClass = Regex("class\\s*=\\s*[\"'][^\"']*\\bfollowing\\b[^\"']*[\"']", RegexOption.IGNORE_CASE)
            .containsMatchIn(followBtnTag)
        val isFollowing = extractJsConstBool(html, "isFollowing") ?: btnHasFollowingClass

        val ogTitle = stripHtmlAndDecode(
            Regex("(?is)<meta\\b[^>]*property=[\"']og:title[\"'][^>]*content=[\"']([^\"']+)[\"']")
                .find(html)?.groupValues?.get(1)
        )
        val pageTitle = stripHtmlAndDecode(
            Regex("(?is)<title[^>]*>(.*?)</title>").find(html)?.groupValues?.get(1)
        ).substringBefore("—").substringBefore("|").trim()

        val nameHi = stripHtmlAndDecode(extractInnerByClass(html, "name", "h1"))
            .ifBlank { stripHtmlAndDecode(Regex("(?is)<h1\\b[^>]*>(.*?)</h1>").find(html)?.groupValues?.get(1)) }
            .ifBlank { ogTitle }
            .ifBlank { pageTitle }
            .ifBlank { uname }

        val nameEn = extractJsString(html, "nameEn")
            .ifBlank { extractJsString(html, "name_en") }
            .ifBlank { nameHi }

        // Cover photo: <div class="cover-wrap"><img src="...">
        val ogImage = Regex("(?is)<meta\\b[^>]*property=[\"']og:image[\"'][^>]*content=[\"']([^\"']+)[\"']")
            .find(html)?.groupValues?.get(1).orEmpty()
        val coverWrapHtml = extractInnerByClass(html, "cover-wrap", "div")
        val coverImgTag = Regex("(?is)<img\\b[^>]*>").find(coverWrapHtml)?.value.orEmpty()
        val coverUrl = resolveMedia(
            (if (coverImgTag.isNotBlank()) extractAttr(coverImgTag, "src") else "").ifBlank { ogImage },
            ""
        )

        // Avatar photo: <div class="avatar-inner"><img src="...">
        val avatarInnerHtml = extractInnerByClass(html, "avatar-inner", "div")
            .ifBlank { extractInnerByClass(html, "avatar-wrap", "div") }
        val avatarImgTag = Regex("(?is)<img\\b[^>]*>").find(avatarInnerHtml)?.value.orEmpty()
        val avatarUrl = resolveMedia(
            (if (avatarImgTag.isNotBlank()) extractAttr(avatarImgTag, "src") else "").ifBlank { ogImage }
        )

        // Bio: <p class="bio">...</p> preserving <br /> line breaks
        val bio = stripHtmlAndDecode(extractInnerByClass(html, "bio", "p"))
            .ifBlank {
                stripHtmlAndDecode(
                    Regex("(?is)<meta\\b[^>]*name=[\"']description[\"'][^>]*content=[\"']([^\"']+)[\"']")
                        .find(html)?.groupValues?.get(1)
                )
            }

        // Location: <div class="loc"><i ...></i> text</div>
        val location = stripHtmlAndDecode(extractInnerByClass(html, "loc", "div"))
            .replace(Regex("\\s+"), " ")
            .trim()

        // Exact stats from <strong id="postsCount">, <strong id="followerCount">, <strong id="followingCount">
        val postsCountRaw = stripHtmlAndDecode(
            Regex("(?is)<strong\\b[^>]*id\\s*=\\s*[\"']postsCount[\"'][^>]*>(.*?)</strong>").find(html)?.groupValues?.get(1)
        )
        val followerCountRaw = stripHtmlAndDecode(
            Regex("(?is)<strong\\b[^>]*id\\s*=\\s*[\"']followerCount[\"'][^>]*>(.*?)</strong>").find(html)?.groupValues?.get(1)
        )
        val followingCountRaw = stripHtmlAndDecode(
            Regex("(?is)<strong\\b[^>]*id\\s*=\\s*[\"']followingCount[\"'][^>]*>(.*?)</strong>").find(html)?.groupValues?.get(1)
        )

        var postsCount = parseFormattedCount(postsCountRaw)
        var followersCount = extractJsConstLong(html, "followersCount").toInt()
            .takeIf { it > 0 || followerCountRaw.isBlank() }
            ?: parseFormattedCount(followerCountRaw)
        if (followersCount == 0 && followerCountRaw.isNotBlank()) {
            followersCount = parseFormattedCount(followerCountRaw)
        }
        var followingCount = parseFormattedCount(followingCountRaw)

        if (postsCount == 0 && followersCount == 0 && followingCount == 0) {
            val statsHtml = extractInnerByClass(html, "stats", "div")
            val strongVals = Regex("(?is)<strong[^>]*>(.*?)</strong>").findAll(statsHtml)
                .map { stripHtmlAndDecode(it.groupValues[1]) }.toList()
            if (strongVals.isNotEmpty()) postsCount = parseFormattedCount(strongVals[0])
            if (strongVals.size >= 2) followersCount = parseFormattedCount(strongVals[1])
            if (strongVals.size >= 3) followingCount = parseFormattedCount(strongVals[2])
        }

        // Website, Phone, Email from a.sa-link & <div class="contact-row"> a.chip
        val contactRowHtml = extractInnerByClass(html, "contact-row", "div")
        var websiteUrl = Regex("(?is)href=[\"'](https?://sanatansevasamiti\\.shrisanatanam\\.com/[^\"']*)[\"']")
            .find(html)?.groupValues?.get(1).orEmpty()
        var phone = Regex("(?is)href=[\"']tel:([^\"']+)[\"']").find(contactRowHtml.ifBlank { html })
            ?.groupValues?.get(1)?.trim().orEmpty()
        var email = Regex("(?is)href=[\"']mailto:([^\"'?]+)[\"']").find(contactRowHtml.ifBlank { html })
            ?.groupValues?.get(1)?.trim().orEmpty()

        if (contactRowHtml.isNotBlank()) {
            Regex("(?is)<a\\b([^>]*class\\s*=\\s*[\"'][^\"']*\\bchip\\b[^\"']*[\"'][^>]*)>").findAll(contactRowHtml)
                .forEach { m ->
                    val href = extractAttr(m.groupValues[1], "href")
                    when {
                        href.startsWith("tel:", ignoreCase = true) && phone.isBlank() ->
                            phone = href.removePrefix("tel:").trim()
                        href.startsWith("mailto:", ignoreCase = true) && email.isBlank() ->
                            email = href.removePrefix("mailto:").substringBefore("?").trim()
                        (href.startsWith("http://", ignoreCase = true) || href.startsWith("https://", ignoreCase = true)) && websiteUrl.isBlank() ->
                            websiteUrl = href
                    }
                }
        }

        // Posts grid inside <div id="sub-post">
        val subPostInner = extractBalancedInner(
            html,
            Regex("(?is)<div\\b[^>]*id\\s*=\\s*[\"']sub-post[\"'][^>]*>"),
            "div"
        )
        val recentPosts = parseGridTiles(subPostInner, itemClass = "post-item", isReel = false)
            .distinctBy { it.permalink.ifBlank { it.id.toString() } }

        // Drishyam grid inside <div id="sub-drishyam">
        val subDrishyamInner = extractBalancedInner(
            html,
            Regex("(?is)<div\\b[^>]*id\\s*=\\s*[\"']sub-drishyam[\"'][^>]*>"),
            "div"
        )
        val drishyaPosts = parseGridTiles(subDrishyamInner, itemClass = "reel-item", isReel = true)
            .distinctBy { it.permalink.ifBlank { it.id.toString() } }

        // Detailed Info inside <section class="info-card" id="detailed-info">
        val infoBlocksHi = parseInfoBlocksFromRealSangthan(html, isHindi = true)
        val infoBlocksEn = parseInfoBlocksFromRealSangthan(html, isHindi = false)

        // Optional suggestions cards if ever included in HTML
        val suggestions = parseSuggestionsFromHtml(html, excludeUsername = uname)

        // Exact sub-page URLs from iframe#donationIframe (data-daan, data-list) & src attributes
        val donationIframeTag = Regex("(?is)<iframe\\b[^>]*id\\s*=\\s*[\"']donationIframe[\"'][^>]*>").find(html)?.value.orEmpty()
        val daanUrl = extractAttr(donationIframeTag, "data-daan")
            .ifBlank {
                Regex("(?is)(https?://shrisanatanam\\.com/sangam/profile/daan/[^\"'\\s<]+)")
                    .find(html)?.groupValues?.get(1).orEmpty()
            }
            .ifBlank { "https://shrisanatanam.com/sangam/profile/daan/$encUser" }
        val daanListUrl = extractAttr(donationIframeTag, "data-list")
            .ifBlank {
                Regex("(?is)(https?://shrisanatanam\\.com/sangam/profile/daan-list/[^\"'\\s<]+)")
                    .find(html)?.groupValues?.get(1).orEmpty()
            }
            .ifBlank { "https://shrisanatanam.com/sangam/profile/daan-list/$encUser" }
        val eventsUrl = Regex("(?is)(https?://shrisanatanam\\.com/sangam/events/[^\"'\\s<]+)")
            .find(html)?.groupValues?.get(1)
            ?: "https://shrisanatanam.com/sangam/events/$encUser"
        val padadhikariUrl = Regex("(?is)(https?://shrisanatanam\\.com/sangam/padadhikari/[^\"'\\s<]+)")
            .find(html)?.groupValues?.get(1)
            ?: "https://shrisanatanam.com/sangam/padadhikari/$encUser"
        val shareUrl = Regex("(?is)(https?://shrisanatanam\\.com/sangam/profile/share/[^\"'\\s<]+)")
            .find(html)?.groupValues?.get(1)
            ?: "https://shrisanatanam.com/sangam/profile/share/$encUser"

        val profileUrl = "https://shrisanatanam.com/sangam/$encUser"
        val postsListUrl = "https://shrisanatanam.com/sangam/profile/posts/$encUser"
        val followersUrl = "https://shrisanatanam.com/sangam/followers/$encUser"
        val followingUrl = "https://shrisanatanam.com/sangam/followings/$encUser"

        return SangamOrgProfileData(
            username = uname,
            sangamId = sangamId,
            nameHi = nameHi,
            nameEn = nameEn,
            profilePhotoUrl = avatarUrl,
            coverPhotoUrl = coverUrl,
            bio = bio,
            locationText = location,
            postsCount = if (postsCount > 0) postsCount else (recentPosts.size + drishyaPosts.size),
            followersCount = followersCount,
            followingCount = followingCount,
            isFollowing = isFollowing,
            isOwnProfile = false,
            isLoggedInServer = isLoggedInServer,
            loginUrl = loginUrl,
            websiteUrl = websiteUrl.ifBlank { "https://sanatansevasamiti.shrisanatanam.com/$encUser" },
            phone = phone,
            email = email,
            recentPosts = recentPosts,
            drishyaPosts = drishyaPosts,
            infoBlocksHi = infoBlocksHi,
            infoBlocksEn = infoBlocksEn,
            suggestions = suggestions,
            profileUrl = profileUrl,
            postsListUrl = postsListUrl,
            followersUrl = followersUrl,
            followingUrl = followingUrl,
            eventsUrl = eventsUrl,
            daanUrl = daanUrl,
            daanListUrl = daanListUrl,
            padadhikariUrl = padadhikariUrl,
            shareUrl = shareUrl,
            isUnavailable = false,
            isFromServer = true
        )
    }

    private fun parseGridTiles(sectionHtml: String, itemClass: String, isReel: Boolean): List<SangamUserPostTile> {
        if (sectionHtml.isBlank()) return emptyList()
        return Regex("(?is)<a\\b([^>]*class\\s*=\\s*[\"'][^\"']*\\b(?:$itemClass)\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
            .findAll(sectionHtml)
            .mapIndexed { idx, m ->
                val attrs = m.groupValues[1]
                val body = m.groupValues[2]
                val href = resolveMedia(extractAttr(attrs, "href"), PortalUrls.SANGAM)
                val titleAttr = stripHtmlAndDecode(extractAttr(attrs, "title"))
                val imgTag = Regex("(?is)<img\\b[^>]*>").find(body)?.value.orEmpty()
                val videoTag = Regex("(?is)<video\\b[^>]*>").find(body)?.value.orEmpty()
                val coverRaw = when {
                    imgTag.isNotBlank() -> extractAttr(imgTag, "src")
                    videoTag.isNotBlank() -> extractAttr(videoTag, "src").substringBefore("#")
                    else -> ""
                }
                val isVid = videoTag.isNotBlank() ||
                    Regex("\\.(mp4|webm|mov|m4v)(\\?.*)?$", RegexOption.IGNORE_CASE).containsMatchIn(coverRaw)
                val textTile = stripHtmlAndDecode(extractInnerByClass(body, "text-tile", "div"))
                val overlay = stripHtmlAndDecode(extractInnerByClass(body, "post-overlay", "div"))
                val viewsRaw = if (isReel) stripHtmlAndDecode(extractInnerByClass(body, "reel-views", "span")) else ""
                val id = parsePostIdFromUrl(href).let { if (it > 0L) it else (idx + 1).toLong() }

                SangamUserPostTile(
                    id = id,
                    coverUrl = if (coverRaw.isNotBlank()) resolveMedia(coverRaw, "") else "",
                    isVideo = isVid,
                    caption = overlay.ifBlank { textTile }.ifBlank { titleAttr },
                    viewsCount = parseFormattedCount(viewsRaw),
                    permalink = href
                )
            }
            .toList()
    }

    private fun parseInfoBlocksFromRealSangthan(html: String, isHindi: Boolean): List<SangamOrgInfoBlock> {
        val jsKey = if (isHindi) "info_hindi|infoHindi" else "info_english|infoEnglish"
        val jsonRaw = Regex("(?is)(?:$jsKey)\\s*[:=]\\s*(\\[.*?\\]|\\{.*?\\})\\s*[;,]")
            .find(html)?.groupValues?.get(1).orEmpty()
        if (jsonRaw.isNotBlank()) {
            val fromJson = parseInfoJson(jsonRaw)
            if (fromJson.isNotEmpty()) return fromJson
        }

        if (!isHindi) return emptyList()

        // Exact <section class="info-card" id="detailed-info"> ... <div class="info-block">
        val detailSec = extractBalancedInner(
            html,
            Regex("(?is)<section\\b[^>]*id\\s*=\\s*[\"']detailed-info[\"'][^>]*>"),
            "section"
        )
        if (detailSec.isBlank()) return emptyList()

        val blockInners = extractAllBalancedInner(
            detailSec,
            Regex("(?is)<div\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\binfo-block\\b[^\"']*[\"'][^>]*>"),
            "div"
        )

        val blocks = blockInners.mapNotNull { inner ->
            // Exact sangthan.php renders heading in <div style="font-weight:800..."> or <h2-h4>
            val headingFromStyledDiv = Regex("(?is)<div\\b[^>]*style\\s*=\\s*[\"'][^\"']*font-weight\\s*:\\s*(?:700|800|bold)[^\"']*[\"'][^>]*>(.*?)</div>")
                .find(inner)?.groupValues?.get(1)
            val headingFromTag = Regex("(?is)<h[2-4][^>]*>(.*?)</h[2-4]>").find(inner)?.groupValues?.get(1)
            val title = stripHtmlAndDecode(headingFromStyledDiv ?: headingFromTag)

            // Exact sangthan.php renders images inside <div class="info-imgs"><img src="..."></div>
            val imgsSection = extractInnerByClass(inner, "info-imgs", "div").ifBlank { inner }
            val imgs = Regex("(?is)<img\\b[^>]*src\\s*=\\s*[\"']([^\"']+)[\"']").findAll(imgsSection)
                .map { resolveMedia(it.groupValues[1], "") }
                .filter { it.isNotBlank() }
                .distinct()
                .toList()

            val bodyRaw = inner
                .replace(Regex("(?is)<div\\b[^>]*style\\s*=\\s*[\"'][^\"']*font-weight\\s*:\\s*(?:700|800|bold)[^\"']*[\"'][^>]*>.*?</div>"), "")
                .replace(Regex("(?is)<h[2-4][^>]*>.*?</h[2-4]>"), "")
                .replace(Regex("(?is)<div\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\binfo-imgs\\b[^\"']*[\"'][^>]*>.*?</div>"), "")
                .replace(Regex("(?is)<img[^>]*>"), "")
            val body = stripHtmlAndDecode(bodyRaw)

            if (title.isBlank() && body.isBlank() && imgs.isEmpty()) null
            else SangamOrgInfoBlock(title = title, body = body, imageUrls = imgs)
        }

        if (blocks.isNotEmpty()) return blocks

        val fallbackText = stripHtmlAndDecode(
            detailSec.replace(Regex("(?is)<h[2-4][^>]*>.*?</h[2-4]>"), "")
        )
        val fallbackImgs = Regex("(?is)<img\\b[^>]*src\\s*=\\s*[\"']([^\"']+)[\"']").findAll(detailSec)
            .map { resolveMedia(it.groupValues[1], "") }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()
        return if (fallbackText.isNotBlank() || fallbackImgs.isNotEmpty()) {
            listOf(SangamOrgInfoBlock(title = "विस्तृत जानकारी", body = fallbackText, imageUrls = fallbackImgs))
        } else emptyList()
    }

    private fun parseSuggestionsFromHtml(html: String, excludeUsername: String): List<SangamUserSuggestionItem> {
        return Regex("(?is)<a\\b([^>]*class\\s*=\\s*[\"'][^\"']*\\bsuggest-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
            .findAll(html)
            .mapNotNull { m ->
                val href = extractAttr(m.groupValues[1], "href")
                val body = m.groupValues[2]
                val sHandle = stripHtmlAndDecode(extractInnerByClass(body, "suggest-handle", "div"))
                    .trimStart('@')
                    .ifBlank {
                        href.substringAfterLast("/").let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
                    }
                    .let { sanitizeUsername(it) }
                if (sHandle.isBlank() || sHandle.equals(excludeUsername, ignoreCase = true)) return@mapNotNull null
                val sName = stripHtmlAndDecode(extractInnerByClass(body, "suggest-name", "div")).ifBlank { sHandle }
                val sImgTag = Regex("(?is)<img\\b[^>]*>").find(body)?.value.orEmpty()
                val rawPhoto = extractAttr(sImgTag, "src")
                    .ifBlank { extractAttr(sImgTag, "data-src") }
                    .ifBlank { extractAttr(sImgTag, "data-original") }
                val sPhoto = if (isRealProfilePhotoUrl(rawPhoto)) resolveMedia(rawPhoto, "") else ""
                SangamUserSuggestionItem(name = sName, username = sHandle, photoUrl = sPhoto)
            }
            .distinctBy { it.username.lowercase() }
            .toList()
    }

    private fun parseInfoJson(jsonRaw: String): List<SangamOrgInfoBlock> {
        val result = mutableListOf<SangamOrgInfoBlock>()
        runCatching {
            val trimmed = jsonRaw.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    if (item is JSONObject) {
                        val title = item.optString("title").ifBlank { item.optString("heading") }
                        val body = stripHtmlAndDecode(
                            item.optString("content")
                                .ifBlank { item.optString("description") }
                                .ifBlank { item.optString("text") }
                                .ifBlank { item.optString("body") }
                        )
                        val imgs = mutableListOf<String>()
                        val singleImg = item.optString("image").ifBlank { item.optString("img") }
                        if (singleImg.isNotBlank()) imgs.add(resolveMedia(singleImg, ""))
                        val imgArr = item.optJSONArray("images")
                        if (imgArr != null) {
                            for (j in 0 until imgArr.length()) {
                                val u = resolveMedia(imgArr.optString(j), "")
                                if (u.isNotBlank()) imgs.add(u)
                            }
                        }
                        if (title.isNotBlank() || body.isNotBlank() || imgs.isNotEmpty()) {
                            result.add(SangamOrgInfoBlock(title = title, body = body, imageUrls = imgs.filter { it.isNotBlank() }))
                        }
                    } else if (item is String && item.isNotBlank()) {
                        result.add(SangamOrgInfoBlock(body = stripHtmlAndDecode(item)))
                    }
                }
            } else if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.opt(k)
                    val text = when (v) {
                        is String -> stripHtmlAndDecode(v)
                        is JSONObject -> stripHtmlAndDecode(v.optString("content").ifBlank { v.optString("text") })
                        else -> ""
                    }
                    if (text.isNotBlank()) {
                        result.add(SangamOrgInfoBlock(title = k, body = text))
                    }
                }
            }
        }
        return result
    }

    /**
     * Real Padadhikari AJAX endpoint:
     * https://shrisanatanam.com/sangam/padadhikari.php?org={slug}&ajax=1&action=search|rashtriya|states|districts|tehsils|villages|members
     */
    suspend fun fetchPadadhikariList(
        context: Context,
        orgSlug: String,
        action: String,
        extraParams: Map<String, String> = emptyMap()
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val encOrg = URLEncoder.encode(sanitizeUsername(orgSlug), "UTF-8")
            val query = buildString {
                append("https://shrisanatanam.com/sangam/padadhikari.php?org=").append(encOrg)
                append("&ajax=1&action=").append(URLEncoder.encode(action, "UTF-8"))
                extraParams.forEach { (k, v) ->
                    if (v.isNotBlank()) {
                        append("&").append(URLEncoder.encode(k, "UTF-8"))
                            .append("=").append(URLEncoder.encode(v, "UTF-8"))
                    }
                }
            }
            val req = Request.Builder()
                .url(query)
                .header("Accept", "application/json, text/plain, */*")
                .get()
                .build()
            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                if (!resp.isSuccessful || raw.isBlank()) {
                    throw IllegalStateException("पदाधिकारी सूची लोड नहीं हो सकी")
                }
                when {
                    raw.startsWith("{") -> JSONObject(raw)
                    raw.startsWith("[") -> JSONObject().put("items", JSONArray(raw))
                    else -> throw IllegalStateException("अमान्य डेटा प्रारूप")
                }
            }
        }
    }

    fun parseMembersFromJson(json: JSONObject): List<SangamPadadhikariMember> {
        val arr = json.optJSONArray("members")
            ?: json.optJSONArray("items")
            ?: json.optJSONArray("results")
            ?: json.optJSONArray("data")
            ?: return emptyList()

        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val username = sanitizeUsername(obj.optString("username"))
                val name = obj.optString("naam_hindi")
                    .ifBlank { obj.optString("name_hi") }
                    .ifBlank { obj.optString("name_english") }
                    .ifBlank { obj.optString("name") }
                    .ifBlank { obj.optString("full_name") }
                    .ifBlank { username }
                    .trim()
                if (name.isBlank()) continue

                val designation = obj.optString("full_designation_hi")
                    .ifBlank { obj.optString("post_hi") }
                    .ifBlank { obj.optString("pad_title") }
                    .ifBlank { obj.optString("pad") }
                    .ifBlank { obj.optString("designation") }
                    .ifBlank { obj.optString("role") }
                    .trim()

                val rawPhoto = obj.optString("avatar_url")
                    .ifBlank { obj.optString("profile_photo") }
                    .ifBlank { obj.optString("acc_photo") }
                    .ifBlank { obj.optString("photo") }
                    .ifBlank { obj.optString("avatar") }
                    .trim()
                val resolvedPhoto = if (rawPhoto.isBlank()) "" else resolveMedia(rawPhoto, "")
                val cleanPhoto = if (isRealProfilePhotoUrl(resolvedPhoto)) resolvedPhoto else ""

                val rawBadge = obj.optString("badge_url").ifBlank { obj.optString("badge_icon") }.trim()
                val badgeUrl = if (rawBadge.isBlank() || rawBadge.equals("null", ignoreCase = true)) {
                    ""
                } else {
                    resolveMedia(rawBadge, "")
                }

                val rawFrame = obj.optString("frame_url").ifBlank { obj.optString("profile_frame") }.trim()
                val frameUrl = if (rawFrame.isBlank() || rawFrame.equals("null", ignoreCase = true)) {
                    ""
                } else {
                    resolveMedia(rawFrame, "")
                }

                val locParts = listOf(
                    obj.optString("village_name").ifBlank { obj.optString("village") },
                    obj.optString("tehsil_name")
                        .ifBlank { obj.optString("tehsil") }
                        .ifBlank { obj.optString("tahsil") },
                    obj.optString("district_name").ifBlank { obj.optString("district") },
                    obj.optString("state_name").ifBlank { obj.optString("state") }
                ).map { it.trim() }
                    .filter { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

                val loc = obj.optString("location")
                    .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                    ?: locParts.joinToString(", ")

                val levelHi = obj.optString("level_hi")
                    .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                    .orEmpty()
                    .trim()

                val url = obj.optString("profile_url").ifBlank {
                    if (username.isNotBlank()) "https://shrisanatanam.com/sangam/$username" else ""
                }.trim()

                add(
                    SangamPadadhikariMember(
                        name = name,
                        designation = designation,
                        username = username,
                        photoUrl = cleanPhoto,
                        badgeUrl = badgeUrl,
                        frameUrl = frameUrl,
                        levelHi = levelHi,
                        location = loc,
                        profileUrl = url
                    )
                )
            }
        }
    }

    fun parseLocationsFromJson(json: JSONObject): List<SangamPadadhikariLocation> {
        val arr = json.optJSONArray("states")
            ?: json.optJSONArray("districts")
            ?: json.optJSONArray("tehsils")
            ?: json.optJSONArray("villages")
            ?: json.optJSONArray("items")
            ?: json.optJSONArray("data")
            ?: return emptyList()

        return buildList {
            for (i in 0 until arr.length()) {
                when (val item = arr.opt(i)) {
                    is String -> if (item.isNotBlank()) add(SangamPadadhikariLocation(name = item.trim()))
                    is JSONObject -> {
                        val name = item.optString("state_name")
                            .ifBlank { item.optString("district_name") }
                            .ifBlank { item.optString("tehsil_name") }
                            .ifBlank { item.optString("village_name") }
                            .ifBlank { item.optString("name") }
                            .ifBlank { item.optString("state") }
                            .ifBlank { item.optString("district") }
                            .ifBlank { item.optString("tehsil") }
                            .ifBlank { item.optString("tahsil") }
                            .ifBlank { item.optString("village") }
                            .ifBlank { item.optString("label") }
                            .trim()
                        if (name.isNotBlank() && !name.equals("null", ignoreCase = true)) {
                            val id = item.optInt("state_id", 0).takeIf { it > 0 }
                                ?: item.optInt("district_id", 0).takeIf { it > 0 }
                                ?: item.optInt("tehsil_id", 0).takeIf { it > 0 }
                                ?: item.optInt("id", 0)
                            val cnt = item.optInt(
                                "member_count",
                                item.optInt("count", item.optInt("total", 0))
                            )
                            add(SangamPadadhikariLocation(id = id, name = name, count = cnt))
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    /**
     * Exact same-page POST follow contract matching sangthan.php:
     * POST https://shrisanatanam.com/sangam/{uEnc}
     * body: sa_action=toggle_follow&target_id={SANGAM_ID}
     * response: {"ok":true,"following":true,"followers":123,"viewer_following":45}
     */
    suspend fun toggleOrgFollowDirect(
        context: Context,
        username: String,
        sangamId: Long
    ): Result<SangamOrgFollowResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUser = sanitizeUsername(username)
            val enc = URLEncoder.encode(cleanUser, "UTF-8").replace("+", "%20")
            val body = FormBody.Builder()
                .add("sa_action", "toggle_follow")
                .add("target_id", sangamId.toString())
                .build()
            val req = Request.Builder()
                .url("https://shrisanatanam.com/sangam/$enc")
                .post(body)
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Accept", "application/json")
                .build()
            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                val json = JSONObject(raw)
                val ok = json.optBoolean("ok", false)
                val msg = json.optString("msg").ifBlank { json.optString("message") }
                if (!ok) {
                    val friendly = when (msg) {
                        "login" -> "फ़ॉलो करने के लिए पहले लॉगिन करें"
                        "self" -> "आप अपने संगठन को फ़ॉलो नहीं कर सकते"
                        "no_sangam_account" -> "पहले संगम अकाउंट बनाएं"
                        "bad_target", "db", "error" -> "फ़ॉलो अपडेट नहीं हो पाया"
                        else -> msg.ifBlank { "फ़ॉलो अपडेट नहीं हो पाया" }
                    }
                    return@runCatching SangamOrgFollowResult(
                        ok = false,
                        msg = friendly,
                        requiresLogin = msg.equals("login", ignoreCase = true)
                    )
                }
                SangamOrgFollowResult(
                    ok = true,
                    isFollowing = json.optBoolean("following", false),
                    followersCount = if (json.has("followers")) json.optInt("followers", -1) else -1,
                    viewerFollowing = if (json.has("viewer_following")) json.optInt("viewer_following", -1) else -1,
                    msg = msg
                )
            }
        }
    }
}
