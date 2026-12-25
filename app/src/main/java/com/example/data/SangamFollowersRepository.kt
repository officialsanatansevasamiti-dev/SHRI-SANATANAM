package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder

data class SangamFollowerPerson(
    val sangamId: Long,
    val username: String,
    val displayName: String,
    val photoUrl: String = "",
    val badgeUrl: String = "",
    val accountType: String = "",
    val profileUrl: String = "",
    val messageUrl: String = "",
    val isFollowing: Boolean = false,
    val isSelf: Boolean = false
)

data class SangamFollowersPageData(
    val targetUsername: String,
    val targetDisplayName: String = "",
    val followersCountText: String = "",
    val isLoggedIn: Boolean = false,
    val followers: List<SangamFollowerPerson> = emptyList(),
    val suggestions: List<SangamFollowerPerson> = emptyList()
)

enum class SangamConnectionsMode(
    val pathSegment: String,
    val listDivId: String
) {
    FOLLOWERS(pathSegment = "followers", listDivId = "followersList"),
    FOLLOWINGS(pathSegment = "followings", listDivId = "followingsList")
}

/**
 * Pure native backend client & HTML parser matching /sangam/followers.php
 * and /sangam/followings.php 100%.
 */
object SangamFollowersRepository {

    private val USER_SANITIZE = Regex("[^a-zA-Z0-9._\\-]")

    fun sanitizeUsername(raw: String): String =
        raw.trim().trimStart('@').replace(USER_SANITIZE, "")

    fun buildFollowersUrl(username: String): String =
        buildConnectionsUrl(username, SangamConnectionsMode.FOLLOWERS)

    fun buildFollowingsUrl(username: String): String =
        buildConnectionsUrl(username, SangamConnectionsMode.FOLLOWINGS)

    fun buildConnectionsUrl(username: String, mode: SangamConnectionsMode): String {
        val clean = sanitizeUsername(username)
        val enc = URLEncoder.encode(clean, "UTF-8").replace("+", "%20")
        return "https://shrisanatanam.com/sangam/${mode.pathSegment}/$enc"
    }

    fun buildMessageUrl(username: String): String {
        val clean = sanitizeUsername(username)
        val enc = URLEncoder.encode(clean, "UTF-8").replace("+", "%20")
        return "https://shrisanatanam.com/sangam/messages/$enc"
    }

    suspend fun fetchFollowersPage(
        context: Context,
        username: String,
        fallbackDisplayName: String = "",
        fallbackCount: Int = 0
    ): Result<SangamFollowersPageData> = fetchConnectionsPage(
        context = context,
        username = username,
        mode = SangamConnectionsMode.FOLLOWERS,
        fallbackDisplayName = fallbackDisplayName,
        fallbackCount = fallbackCount
    )

    suspend fun fetchFollowingsPage(
        context: Context,
        username: String,
        fallbackDisplayName: String = "",
        fallbackCount: Int = 0
    ): Result<SangamFollowersPageData> = fetchConnectionsPage(
        context = context,
        username = username,
        mode = SangamConnectionsMode.FOLLOWINGS,
        fallbackDisplayName = fallbackDisplayName,
        fallbackCount = fallbackCount
    )

    suspend fun fetchConnectionsPage(
        context: Context,
        username: String,
        mode: SangamConnectionsMode,
        fallbackDisplayName: String = "",
        fallbackCount: Int = 0
    ): Result<SangamFollowersPageData> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = sanitizeUsername(username)
            if (clean.isBlank()) throw IllegalArgumentException("अमान्य यूज़रनेम")
            val url = buildConnectionsUrl(clean, mode)
            val req = Request.Builder()
                .url(url)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .get()
                .build()
            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val html = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || html.isBlank()) {
                    val label = if (mode == SangamConnectionsMode.FOLLOWINGS) "फ़ॉलोइंग" else "फ़ॉलोअर्स"
                    throw IllegalStateException("$label सूची लोड नहीं हो सकी (HTTP ${resp.code})")
                }
                val parsed = parseConnectionsHtml(html = html, requestedUsername = clean, mode = mode)
                parsed.copy(
                    targetDisplayName = parsed.targetDisplayName.ifBlank { fallbackDisplayName.ifBlank { clean } },
                    followersCountText = parsed.followersCountText.ifBlank {
                        if (fallbackCount > 0) fallbackCount.toString() else parsed.followers.size.toString()
                    }
                )
            }
        }
    }

    /**
     * Same-page POST sa_action=toggle_follow&target_id={id} matching followers.php & followings.php.
     */
    suspend fun toggleFollow(
        context: Context,
        pageUsername: String,
        targetSangamId: Long,
        mode: SangamConnectionsMode = SangamConnectionsMode.FOLLOWERS
    ): Result<SangamOrgFollowResult> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildConnectionsUrl(pageUsername, mode)
            val body = FormBody.Builder()
                .add("sa_action", "toggle_follow")
                .add("target_id", targetSangamId.toString())
                .build()
            val req = Request.Builder()
                .url(url)
                .post(body)
                .header("Accept", "application/json")
                .header("X-Requested-With", "XMLHttpRequest")
                .build()
            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                val json = JSONObject(raw)
                val ok = json.optBoolean("ok", false)
                val msg = json.optString("msg")
                if (!ok) {
                    val friendly = when (msg) {
                        "login" -> "फ़ॉलो करने के लिए लॉगिन करें"
                        "self" -> "आप स्वयं को फ़ॉलो नहीं कर सकते"
                        else -> "सेव नहीं हो पाया, फिर से कोशिश करें"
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
                    viewerFollowing = if (json.has("viewer_following")) json.optInt("viewer_following", -1) else -1
                )
            }
        }
    }

    /**
     * Pure testable parser for exact `/sangam/followers/{username}` HTML markup.
     */
    fun parseFollowersHtml(html: String, requestedUsername: String): SangamFollowersPageData =
        parseConnectionsHtml(html, requestedUsername, SangamConnectionsMode.FOLLOWERS)

    /**
     * Pure testable parser for exact `/sangam/followings/{username}` HTML markup.
     */
    fun parseFollowingsHtml(html: String, requestedUsername: String): SangamFollowersPageData =
        parseConnectionsHtml(html, requestedUsername, SangamConnectionsMode.FOLLOWINGS)

    fun parseConnectionsHtml(
        html: String,
        requestedUsername: String,
        mode: SangamConnectionsMode
    ): SangamFollowersPageData {
        val cleanTarget = sanitizeUsername(requestedUsername)
        val isLoggedIn = Regex("const\\s+IS_LOGGED_IN\\s*=\\s*(true|false)", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.equals("true", ignoreCase = true) ?: false

        val topTitle = cleanText(
            Regex("(?is)<div\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\btopbar-title\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                .find(html)?.groupValues?.get(1)
        )
        val topSub = cleanText(
            Regex("(?is)<div\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\btopbar-sub\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                .find(html)?.groupValues?.get(1)
        )

        val listHtml = extractBalancedInner(
            html,
            Regex("(?is)<div\\b[^>]*id\\s*=\\s*[\"']${mode.listDivId}[\"'][^>]*>"),
            "div"
        )
        val suggestionsHtml = extractBalancedInner(
            html,
            Regex("(?is)<div\\b[^>]*id\\s*=\\s*[\"']suggestionsList[\"'][^>]*>"),
            "div"
        )

        val people = parsePersonList(listHtml)
        val suggestions = parsePersonList(suggestionsHtml)

        return SangamFollowersPageData(
            targetUsername = cleanTarget,
            targetDisplayName = topTitle.ifBlank { cleanTarget },
            followersCountText = topSub,
            isLoggedIn = isLoggedIn,
            followers = people,
            suggestions = suggestions
        )
    }

    private fun parsePersonList(listHtml: String): List<SangamFollowerPerson> {
        if (listHtml.isBlank()) return emptyList()
        val openRegex = Regex("(?is)<div\\b([^>]*class\\s*=\\s*[\"'][^\"']*\\bperson\\b[^\"']*[\"'][^>]*)>")
        val results = mutableListOf<SangamFollowerPerson>()
        val tokenRegex = Regex("(?is)<(/?)\\s*div\\b[^>]*?(/?)>")
        var searchFrom = 0
        while (searchFrom < listHtml.length) {
            val match = openRegex.find(listHtml, searchFrom) ?: break
            val attrs = match.groupValues[1]
            val contentStart = match.range.last + 1
            var depth = 1
            var cursor = contentStart
            var endOfBlock = -1
            while (cursor < listHtml.length) {
                val tok = tokenRegex.find(listHtml, cursor) ?: break
                val isClosing = tok.groupValues[1] == "/"
                val isSelfClosing = tok.groupValues[2] == "/"
                if (!isSelfClosing) {
                    if (isClosing) {
                        depth--
                        if (depth == 0) {
                            val inner = listHtml.substring(contentStart, tok.range.first)
                            parsePersonRow(attrs, inner)?.let { results.add(it) }
                            endOfBlock = tok.range.last + 1
                            break
                        }
                    } else depth++
                }
                cursor = tok.range.last + 1
            }
            searchFrom = if (endOfBlock > searchFrom) endOfBlock else match.range.last + 1
        }
        return results
    }

    private fun parsePersonRow(attrs: String, inner: String): SangamFollowerPerson? {
        val id = Regex("\\bdata-id\\s*=\\s*[\"']?(\\d+)").find(attrs)?.groupValues?.get(1)?.toLongOrNull()
            ?: Regex("\\bdata-target\\s*=\\s*[\"']?(\\d+)").find(inner)?.groupValues?.get(1)?.toLongOrNull()
            ?: 0L

        val handleRaw = cleanText(
            Regex("(?is)<div\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\bperson-handle\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                .find(inner)?.groupValues?.get(1)
        )
        val hrefUser = Regex("(?is)href\\s*=\\s*[\"'][^\"']*/sangam/([^\"'/?#]+)[\"']")
            .find(inner)?.groupValues?.get(1)
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
            .orEmpty()
        val username = sanitizeUsername(handleRaw.trimStart('@').ifBlank { hrefUser })
        if (username.isBlank()) return null

        val name = cleanText(
            Regex("(?is)<div\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\bperson-name\\b[^\"']*[\"'][^>]*>(.*?)</div>")
                .find(inner)?.groupValues?.get(1)
        ).ifBlank { username }

        val avatarTag = Regex("(?is)<img\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\bperson-avatar\\b[^\"']*[\"'][^>]*>")
            .find(inner)?.value.orEmpty()
        val rawAvatar = extractAttr(avatarTag, "src")
        val resolvedAvatar = if (rawAvatar.isNotBlank()) PortalUrls.resolveAssetUrl(rawAvatar, "") else ""
        val photoUrl = if (isRealProfilePhotoUrl(resolvedAvatar)) resolvedAvatar else ""

        val badgeTag = Regex("(?is)<img\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\bbadge-img\\b[^\"']*[\"'][^>]*>")
            .find(inner)?.value.orEmpty()
        val rawBadge = extractAttr(badgeTag, "src")
        val badgeUrl = if (rawBadge.isNotBlank()) PortalUrls.resolveAssetUrl(rawBadge, "") else ""

        val typeText = cleanText(
            Regex("(?is)<span\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\bperson-type\\b[^\"']*[\"'][^>]*>(.*?)</span>")
                .find(inner)?.groupValues?.get(1)
        )

        val hasMsgBtn = Regex("(?is)\\bclass\\s*=\\s*[\"'][^\"']*\\bbtn-msg\\b[^\"']*[\"']").containsMatchIn(inner)
        val hasFollowBtn = Regex("(?is)\\bclass\\s*=\\s*[\"'][^\"']*\\bbtn-follow\\b[^\"']*[\"']").containsMatchIn(inner)
        val isSelf = !hasMsgBtn && !hasFollowBtn

        val msgHref = Regex("(?is)<a\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\bbtn-msg\\b[^\"']*[\"'][^>]*href\\s*=\\s*[\"']([^\"']+)[\"']")
            .find(inner)?.groupValues?.get(1)
            ?.let { PortalUrls.resolveAssetUrl(it, "") }
            .orEmpty()
            .ifBlank { buildMessageUrl(username) }

        return SangamFollowerPerson(
            sangamId = id,
            username = username,
            displayName = name,
            photoUrl = photoUrl,
            badgeUrl = badgeUrl,
            accountType = typeText,
            profileUrl = "https://shrisanatanam.com/sangam/${URLEncoder.encode(username, "UTF-8").replace("+", "%20")}",
            messageUrl = msgHref,
            isFollowing = hasMsgBtn,
            isSelf = isSelf
        )
    }

    private fun extractAttr(tag: String, attr: String): String =
        Regex("(?is)\\b$attr\\s*=\\s*[\"']([^\"']*)[\"']").find(tag)?.groupValues?.get(1)?.trim().orEmpty()

    private fun cleanText(raw: String?): String = SangamDaanRepository.cleanHtmlToPlainText(raw.orEmpty())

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
                    if (depth == 0) return html.substring(contentStart, tok.range.first)
                } else depth++
            }
            cursor = tok.range.last + 1
        }
        return html.substring(contentStart)
    }
}
