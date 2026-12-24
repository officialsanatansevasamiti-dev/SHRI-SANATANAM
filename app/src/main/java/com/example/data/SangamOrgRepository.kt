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
 * Real backend parser & AJAX client for Sangam Organisation (sangthan.php) profiles.
 */
object SangamOrgRepository {

    fun isOrganisationProfileHtml(html: String): Boolean {
        if (html.isBlank()) return false
        val lower = html.lowercase()
        val hasOrgLayoutMarkers =
            lower.contains("class=\"sa-hero\"") ||
                lower.contains("class='sa-hero'") ||
                lower.contains("class=\"sa-tabs\"") ||
                lower.contains("class=\"sa-shell\"") ||
                lower.contains("id=\"detailed-info\"") ||
                lower.contains("data-tab=\"donate\"") ||
                lower.contains("data-tab=\"team\"") ||
                lower.contains("sa_action=toggle_follow") ||
                lower.contains("sanatansevasamiti.shrisanatanam.com/") ||
                lower.contains("/sangam/padadhikari/") ||
                lower.contains("/sangam/profile/daan/") ||
                lower.contains("/sangam/profile/daan-list/")
        val hasUserOnlyMarkers =
            lower.contains("class=\"profile-shell\"") && lower.contains("section-achievements")
        return hasOrgLayoutMarkers && !hasUserOnlyMarkers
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
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun extractAttr(tag: String, attr: String): String {
        val m = Regex("(?is)\\b$attr\\s*=\\s*[\"']([^\"']*)[\"']").find(tag)
        return m?.groupValues?.get(1)?.trim().orEmpty()
    }

    private fun extractInnerByClass(html: String, className: String, tag: String = "[a-z0-9]+"): String {
        val m = Regex("(?is)<((?:$tag))\\b[^>]*class=[\"'][^\"']*\\b(?:$className)\\b[^\"']*[\"'][^>]*>(.*?)</\\1>").find(html)
        return m?.groupValues?.get(2).orEmpty()
    }

    private fun extractJsString(js: String, key: String): String {
        val dq = Regex("(?s)\\b$key\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(js)
        if (dq != null) {
            return runCatching {
                JSONObject("{\"v\":\"${dq.groupValues[1]}\"}").getString("v")
            }.getOrDefault(dq.groupValues[1].replace("\\/", "/"))
        }
        val sq = Regex("(?s)\\b$key\\s*:\\s*'((?:\\\\.|[^'\\\\])*)'").find(js)
        return sq?.groupValues?.get(1)?.replace("\\/", "/").orEmpty()
    }

    private fun extractJsInt(js: String, key: String): Int {
        val m = Regex("\\b$key\\s*:\\s*(\\d+)").find(js)
        return m?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    private fun extractJsBool(js: String, key: String): Boolean {
        val m = Regex("\\b$key\\s*:\\s*(true|false)", RegexOption.IGNORE_CASE).find(js)
        return m?.groupValues?.get(1)?.equals("true", ignoreCase = true) == true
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
        val cleanFallbackUser = requestedUsername.trim().trimStart('@')

        val isUnavailable = html.contains("Profile Unavailable", ignoreCase = true) ||
            html.contains("प्रोफ़ाइल को देखना चाहते हैं वह हमारे संगम में उपलब्ध नहीं", ignoreCase = true)
        if (isUnavailable) {
            return SangamOrgProfileData(
                username = cleanFallbackUser,
                isUnavailable = true,
                isFromServer = true
            )
        }

        val jsBlock = Regex("(?is)(?:const|let|var)\\s+(?:PROFILE|ORG_PROFILE|ORG|SA_DATA)\\s*=\\s*\\{(.*?)\\};")
            .find(html)?.groupValues?.get(1).orEmpty()

        val uname = extractJsString(jsBlock, "username")
            .ifBlank {
                Regex("(?is)data-username=[\"']([^\"']+)[\"']").find(html)?.groupValues?.get(1).orEmpty()
            }
            .ifBlank { cleanFallbackUser }

        val sangamId = extractJsInt(jsBlock, "sangamId").toLong()
            .takeIf { it > 0L }
            ?: extractJsInt(jsBlock, "sangam_id").toLong()
            .takeIf { it > 0L }
            ?: Regex("(?is)(?:data-target-id|target_id|data-id)\\s*[=:]\\s*[\"']?(\\d+)").find(html)?.groupValues?.get(1)?.toLongOrNull()
            ?: 0L

        val nameHi = extractJsString(jsBlock, "nameHi")
            .ifBlank { extractJsString(jsBlock, "name_hi") }
            .ifBlank {
                stripHtmlAndDecode(
                    Regex("(?is)<h1\\b[^>]*>(.*?)</h1>").find(html)?.groupValues?.get(1)
                )
            }
            .ifBlank { uname }

        val nameEn = extractJsString(jsBlock, "nameEn")
            .ifBlank { extractJsString(jsBlock, "name_en") }
            .ifBlank { nameHi }

        val ogCover = Regex("(?is)<meta\\b[^>]*property=[\"']og:image[\"'][^>]*content=[\"']([^\"']+)[\"']")
            .find(html)?.groupValues?.get(1).orEmpty()
        val coverTag = Regex("(?is)<img\\b[^>]*class=[\"'][^\"']*\\b(?:sa-cover|cover-img|org-cover)\\b[^\"']*[\"'][^>]*>")
            .find(html)?.value.orEmpty()
        val coverUrl = resolveMedia(
            extractJsString(jsBlock, "cover")
                .ifBlank { if (coverTag.isNotBlank()) extractAttr(coverTag, "src") else "" }
                .ifBlank { ogCover },
            ""
        )

        val avatarTag = Regex("(?is)<img\\b[^>]*class=[\"'][^\"']*\\b(?:sa-logo|sa-avatar|org-avatar|profile-photo)\\b[^\"']*[\"'][^>]*>")
            .find(html)?.value.orEmpty()
        val avatarUrl = resolveMedia(
            extractJsString(jsBlock, "avatar")
                .ifBlank { if (avatarTag.isNotBlank()) extractAttr(avatarTag, "src") else "" }
                .ifBlank { ogCover }
        )

        val bio = extractJsString(jsBlock, "bio")
            .ifBlank { stripHtmlAndDecode(extractInnerByClass(html, "sa-bio", "p|div")) }
            .ifBlank { stripHtmlAndDecode(extractInnerByClass(html, "bio", "p")) }
            .ifBlank {
                stripHtmlAndDecode(
                    Regex("(?is)<meta\\b[^>]*name=[\"']description[\"'][^>]*content=[\"']([^\"']+)[\"']")
                        .find(html)?.groupValues?.get(1)
                )
            }

        val location = extractJsString(jsBlock, "location")
            .ifBlank { stripHtmlAndDecode(extractInnerByClass(html, "sa-loc", "div|span|p")) }
            .ifBlank { stripHtmlAndDecode(extractInnerByClass(html, "location-pill", "div|span")) }
            .replace(Regex("\\s+"), " ")
            .trim()

        var postsCount = extractJsInt(jsBlock, "posts")
        var followersCount = extractJsInt(jsBlock, "followers")
        var followingCount = extractJsInt(jsBlock, "following")

        // Fallback parse from 3-col stats strip
        if (postsCount == 0 && followersCount == 0 && followingCount == 0) {
            val statsHtml = extractInnerByClass(html, "sa-stats", "div")
            val statMatches = Regex("(?is)<b[^>]*>([^<]+)</b>").findAll(statsHtml).map { it.groupValues[1] }.toList()
            if (statMatches.isNotEmpty()) postsCount = parseFormattedCount(statMatches.getOrNull(0).orEmpty())
            if (statMatches.size >= 2) followersCount = parseFormattedCount(statMatches.getOrNull(1).orEmpty())
            if (statMatches.size >= 3) followingCount = parseFormattedCount(statMatches.getOrNull(2).orEmpty())
        }

        val isFollowing = extractJsBool(jsBlock, "isFollowing") ||
            Regex("let\\s+isFollowing\\s*=\\s*(true)", RegexOption.IGNORE_CASE).containsMatchIn(html) ||
            Regex("(?is)class=[\"'][^\"']*\\bis-following\\b[^\"']*[\"']").containsMatchIn(html)
        val isOwn = extractJsBool(jsBlock, "isOwn")

        val encUser = URLEncoder.encode(uname, "UTF-8").replace("+", "%20")

        // Website, Phone, Email contact chips
        val websiteUrl = Regex("(?is)href=[\"'](https?://sanatansevasamiti\\.shrisanatanam\\.com/[^\"']*)[\"']")
            .find(html)?.groupValues?.get(1)
            ?.ifBlank { null }
            ?: extractJsString(jsBlock, "website").ifBlank { "https://sanatansevasamiti.shrisanatanam.com/$encUser" }

        val phone = Regex("(?is)href=[\"']tel:([^\"']+)[\"']").find(html)?.groupValues?.get(1)
            ?.trim().orEmpty()
        val email = Regex("(?is)href=[\"']mailto:([^\"'?]+)[\"']").find(html)?.groupValues?.get(1)
            ?.trim().orEmpty()

        // Posts (4:5 grid) & Drishyam (9:16 grid)
        val postsSection = Regex("(?is)id=[\"'](?:sa-posts|section-posts|tab-posts-grid)[\"'][^>]*>(.*?)(?:<!--\\s*DRISHYAM|id=[\"'](?:sa-drishyam|section-reels|tab-events|sa-detailed))")
            .find(html)?.groupValues?.get(1).orEmpty()
        val recentPosts = parseGridTiles(postsSection.ifBlank { html }, isReel = false)
            .filter { !it.permalink.contains("/drishyam/", ignoreCase = true) }
            .distinctBy { it.permalink.ifBlank { it.id.toString() } }

        val reelsSection = Regex("(?is)id=[\"'](?:sa-drishyam|section-reels)[\"'][^>]*>(.*?)(?:</section>|id=[\"'](?:tab-events|sa-detailed|detailed-info))")
            .find(html)?.groupValues?.get(1).orEmpty()
        val drishyaPosts = parseGridTiles(reelsSection.ifBlank { html }, isReel = true)
            .filter { it.permalink.contains("/drishyam/", ignoreCase = true) || reelsSection.isNotBlank() }
            .distinctBy { it.permalink.ifBlank { it.id.toString() } }

        // Detailed Info blocks (JSON info_hindi / info_english or HTML fallback)
        val infoBlocksHi = parseInfoBlocksFromJsonOrHtml(html, isHindi = true)
        val infoBlocksEn = parseInfoBlocksFromJsonOrHtml(html, isHindi = false)

        val profileUrl = "https://shrisanatanam.com/sangam/$encUser"

        // Dynamic sub-tab URLs from HTML or canonical defaults
        val eventsUrl = Regex("(?is)(https?://shrisanatanam\\.com/sangam/events/[^\"'\\s<]+)")
            .find(html)?.groupValues?.get(1)
            ?: "https://shrisanatanam.com/sangam/events/$encUser"
        val daanUrl = Regex("(?is)(https?://shrisanatanam\\.com/sangam/profile/daan/[^\"'\\s<]+)")
            .find(html)?.groupValues?.get(1)
            ?: "https://shrisanatanam.com/sangam/profile/daan/$encUser"
        val daanListUrl = Regex("(?is)(https?://shrisanatanam\\.com/sangam/profile/daan-list/[^\"'\\s<]+)")
            .find(html)?.groupValues?.get(1)
            ?: "https://shrisanatanam.com/sangam/profile/daan-list/$encUser"
        val padadhikariUrl = Regex("(?is)(https?://shrisanatanam\\.com/sangam/padadhikari/[^\"'\\s<]+)")
            .find(html)?.groupValues?.get(1)
            ?: "https://shrisanatanam.com/sangam/padadhikari/$encUser"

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
            isOwnProfile = isOwn,
            websiteUrl = websiteUrl.ifBlank { "https://sanatansevasamiti.shrisanatanam.com/$encUser" },
            phone = phone,
            email = email,
            recentPosts = recentPosts,
            drishyaPosts = drishyaPosts,
            infoBlocksHi = infoBlocksHi,
            infoBlocksEn = infoBlocksEn,
            profileUrl = profileUrl,
            eventsUrl = eventsUrl,
            daanUrl = daanUrl,
            daanListUrl = daanListUrl,
            padadhikariUrl = padadhikariUrl,
            isUnavailable = false,
            isFromServer = true
        )
    }

    private fun parseGridTiles(sectionHtml: String, isReel: Boolean): List<SangamUserPostTile> {
        if (sectionHtml.isBlank()) return emptyList()
        val classPattern = if (isReel) "sa-reel|reel-item|drishyam-tile" else "sa-post|post-item|sa-tile"
        return Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\b(?:$classPattern)\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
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
                val textTile = stripHtmlAndDecode(extractInnerByClass(body, "sa-text-tile|text-tile", "div|span"))
                val overlay = stripHtmlAndDecode(extractInnerByClass(body, "post-overlay|sa-overlay", "div|span"))
                val viewsRaw = if (isReel) stripHtmlAndDecode(extractInnerByClass(body, "reel-views|sa-views", "span|div")) else ""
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

    private fun parseInfoBlocksFromJsonOrHtml(html: String, isHindi: Boolean): List<SangamOrgInfoBlock> {
        val jsKey = if (isHindi) "info_hindi|infoHindi" else "info_english|infoEnglish"
        val jsonRaw = Regex("(?is)(?:$jsKey)\\s*[:=]\\s*(\\[.*?\\]|\\{.*?\\})\\s*[;,]")
            .find(html)?.groupValues?.get(1).orEmpty()
        if (jsonRaw.isNotBlank()) {
            val fromJson = parseInfoJson(jsonRaw)
            if (fromJson.isNotEmpty()) return fromJson
        }

        if (!isHindi) return emptyList()

        // Fallback: parse #detailed-info HTML blocks
        val detailSec = Regex("(?is)id=[\"']detailed-info[\"'][^>]*>(.*?)(?:</section>|<script|</body>)")
            .find(html)?.groupValues?.get(1).orEmpty()
        if (detailSec.isBlank()) return emptyList()

        val cards = Regex("(?is)<(?:article|div)\\b[^>]*class=[\"'][^\"']*\\b(?:sa-info-card|info-block|sa-block)\\b[^\"']*[\"'][^>]*>(.*?)</(?:article|div)>")
            .findAll(detailSec)
            .mapNotNull { m ->
                val inner = m.groupValues[1]
                val title = stripHtmlAndDecode(
                    Regex("(?is)<h[2-4][^>]*>(.*?)</h[2-4]>").find(inner)?.groupValues?.get(1)
                )
                val body = stripHtmlAndDecode(
                    inner.replace(Regex("(?is)<h[2-4][^>]*>.*?</h[2-4]>"), "")
                        .replace(Regex("(?is)<img[^>]*>"), "")
                )
                val imgs = Regex("(?is)<img\\b[^>]*src=[\"']([^\"']+)[\"']").findAll(inner)
                    .map { resolveMedia(it.groupValues[1], "") }
                    .filter { it.isNotBlank() }
                    .toList()
                if (title.isBlank() && body.isBlank() && imgs.isEmpty()) null
                else SangamOrgInfoBlock(title = title, body = body, imageUrls = imgs)
            }
            .toList()

        if (cards.isNotEmpty()) return cards

        val fallbackText = stripHtmlAndDecode(detailSec)
        val fallbackImgs = Regex("(?is)<img\\b[^>]*src=[\"']([^\"']+)[\"']").findAll(detailSec)
            .map { resolveMedia(it.groupValues[1], "") }
            .filter { it.isNotBlank() }
            .toList()
        return if (fallbackText.isNotBlank() || fallbackImgs.isNotEmpty()) {
            listOf(SangamOrgInfoBlock(title = "विस्तृत जानकारी", body = fallbackText, imageUrls = fallbackImgs))
        } else emptyList()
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
            val encOrg = URLEncoder.encode(orgSlug.trim().trimStart('@'), "UTF-8")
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
                if (raw.startsWith("{")) JSONObject(raw)
                else if (raw.startsWith("[")) JSONObject().put("items", JSONArray(raw))
                else throw IllegalStateException("अमान्य डेटा प्रारूप")
            }
        }
    }

    fun parseMembersFromJson(json: JSONObject): List<SangamPadadhikariMember> {
        val arr = json.optJSONArray("members")
            ?: json.optJSONArray("results")
            ?: json.optJSONArray("items")
            ?: json.optJSONArray("data")
            ?: return emptyList()

        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name_hi")
                    .ifBlank { obj.optString("naam_hindi") }
                    .ifBlank { obj.optString("name") }
                    .ifBlank { obj.optString("full_name") }
                    .ifBlank { obj.optString("username") }
                if (name.isBlank()) continue
                val username = obj.optString("username").trimStart('@')
                val designation = obj.optString("pad_title")
                    .ifBlank { obj.optString("pad") }
                    .ifBlank { obj.optString("designation") }
                    .ifBlank { obj.optString("role") }
                val photo = resolveMedia(
                    obj.optString("photo")
                        .ifBlank { obj.optString("profile_photo") }
                        .ifBlank { obj.optString("avatar") }
                )
                val locParts = listOf(
                    obj.optString("village"),
                    obj.optString("tehsil").ifBlank { obj.optString("tahsil") },
                    obj.optString("district"),
                    obj.optString("state")
                ).filter { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                val loc = obj.optString("location").ifBlank { locParts.joinToString(", ") }
                val url = obj.optString("profile_url").ifBlank {
                    if (username.isNotBlank()) "https://shrisanatanam.com/sangam/$username" else ""
                }
                add(
                    SangamPadadhikariMember(
                        name = name,
                        designation = designation,
                        username = username,
                        photoUrl = photo,
                        location = loc,
                        profileUrl = url
                    )
                )
            }
        }
    }

    fun parseLocationsFromJson(json: JSONObject): List<SangamPadadhikariLocation> {
        val arr = json.optJSONArray("items")
            ?: json.optJSONArray("states")
            ?: json.optJSONArray("districts")
            ?: json.optJSONArray("tehsils")
            ?: json.optJSONArray("villages")
            ?: json.optJSONArray("data")
            ?: return emptyList()

        return buildList {
            for (i in 0 until arr.length()) {
                when (val item = arr.opt(i)) {
                    is String -> if (item.isNotBlank()) add(SangamPadadhikariLocation(name = item))
                    is JSONObject -> {
                        val name = item.optString("name")
                            .ifBlank { item.optString("state") }
                            .ifBlank { item.optString("district") }
                            .ifBlank { item.optString("tehsil") }
                            .ifBlank { item.optString("tahsil") }
                            .ifBlank { item.optString("village") }
                            .ifBlank { item.optString("label") }
                        if (name.isNotBlank()) {
                            val cnt = item.optInt("count", item.optInt("total", 0))
                            add(SangamPadadhikariLocation(name = name, count = cnt))
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    /**
     * Live follow toggle fallback for organisation profiles using the exact same-page POST contract.
     */
    suspend fun toggleOrgFollowDirect(
        context: Context,
        username: String,
        sangamId: Long
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val enc = URLEncoder.encode(username.trim().trimStart('@'), "UTF-8")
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
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException(json.optString("message").ifBlank { "फ़ॉलो अपडेट नहीं हो पाया" })
                }
                json.optBoolean("following", json.optBoolean("viewer_following", false))
            }
        }
    }
}
