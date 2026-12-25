package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder

object SangamUserProfileRepository {

    private fun resolveMedia(raw: String?, fallback: String = PortalUrls.OFFICIAL_LOGO): String {
        val clean = raw.orEmpty().trim()
        if (clean.isBlank() || clean.equals("null", ignoreCase = true)) return fallback
        return PortalUrls.resolveAssetUrl(clean, fallback)
    }

    private fun stripHtmlAndDecode(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(Regex("(?is)<br\\s*/?>"), "\n")
            .replace(Regex("(?is)<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+\\n"), "\n")
            .replace(Regex("\\n\\s+"), "\n")
            .trim()
    }

    private fun extractAttr(tag: String, attr: String): String {
        val m = Regex("(?is)\\b$attr\\s*=\\s*[\"']([^\"']*)[\"']").find(tag)
        return m?.groupValues?.get(1)?.trim().orEmpty()
    }

    private fun extractInnerHtmlByClass(html: String, className: String, tag: String = "[a-z0-9]+"): String {
        val m = Regex("(?is)<($tag)\\b[^>]*class=[\"'][^\"']*\\b$className\\b[^\"']*[\"'][^>]*>(.*?)</\\1>").find(html)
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

    private fun parsePostIdFromUrl(url: String): Long {
        val postEq = Regex("post=(\\d+)").find(url)
        if (postEq != null) return postEq.groupValues[1].toLongOrNull() ?: 0L
        val drishyam = Regex("/drishyam/(\\d+)").find(url)
        if (drishyam != null) return drishyam.groupValues[1].toLongOrNull() ?: 0L
        return 0L
    }

    suspend fun fetchUserProfile(
        context: Context,
        username: String,
        seed: SangamUserProfileData? = null
    ): Result<SangamUserProfileData> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUser = SangamOrgRepository.sanitizeUsername(username)
            require(cleanUser.isNotBlank()) { "Username is blank" }
            val enc = URLEncoder.encode(cleanUser, "UTF-8").replace("+", "%20")
            val client = SanatanamNetworkClient.okHttpClient(context)

            coroutineScope {
                val profileDeferred = async {
                    val req = Request.Builder()
                        .url("https://shrisanatanam.com/sangam/$enc")
                        .header("Accept", "text/html,application/xhtml+xml")
                        .get()
                        .build()
                    runCatching {
                        client.newCall(req).execute().use { resp ->
                            resp.code to resp.body?.string().orEmpty()
                        }
                    }.getOrNull()
                }

                val idCardDeferred = async {
                    val req = Request.Builder()
                        .url("https://shrisanatanam.com/sangam/profile/id-card/$enc")
                        .header("Accept", "text/html,application/xhtml+xml")
                        .get()
                        .build()
                    runCatching {
                        client.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                        }
                    }.getOrDefault("")
                }

                val profileResp = profileDeferred.await()
                val idCardHtml = idCardDeferred.await()

                val parsedProfile = if (profileResp != null && profileResp.second.isNotBlank()) {
                    val rawHtml = profileResp.second
                    if (SangamOrgRepository.isOrganisationProfileHtml(rawHtml) ||
                        (seed?.isOrganisation == true && !rawHtml.contains("class=\"profile-shell\""))
                    ) {
                        SangamOrgRepository.parseOrgProfileHtml(rawHtml, cleanUser)
                            .toShareableUserProfileData()
                    } else {
                        parseUserProfileHtml(rawHtml, cleanUser)
                    }
                } else {
                    seed?.copy(isFromServer = false) ?: throw IllegalStateException("प्रोफ़ाइल लोड नहीं हो सकी")
                }

                if (parsedProfile.isOrganisation) {
                    parsedProfile
                } else {
                    val parsedIdCard = if (idCardHtml.isNotBlank()) {
                        parseIdCardHtml(idCardHtml, parsedProfile.username)
                    } else null

                    if (parsedIdCard != null) {
                        parsedProfile.copy(idCardData = parsedIdCard)
                    } else {
                        parsedProfile
                    }
                }
            }
        }
    }

    fun parseUserProfileHtml(html: String, requestedUsername: String): SangamUserProfileData {
        val cleanFallbackUser = SangamOrgRepository.sanitizeUsername(requestedUsername).ifBlank {
            requestedUsername.trim().trimStart('@')
        }

        // Unavailable soft-page detection from profile.php
        val isUnavailable = SangamOrgRepository.isUnavailableHtml(html) ||
            (!html.contains("class=\"profile-shell\"") && !html.contains("const PROFILE ="))

        if (isUnavailable) {
            return SangamUserProfileData(
                username = cleanFallbackUser,
                isUnavailable = true,
                isFromServer = true
            )
        }

        // 1) Extract const PROFILE = { ... };
        val profileJsBlock = Regex("(?is)const\\s+PROFILE\\s*=\\s*\\{(.*?)\\};").find(html)?.groupValues?.get(1).orEmpty()
        val uname = extractJsString(profileJsBlock, "username").ifBlank { cleanFallbackUser }
        val nameHi = extractJsString(profileJsBlock, "nameHi").ifBlank {
            stripHtmlAndDecode(Regex("(?is)<h1[^>]*id=[\"']profileName[\"'][^>]*>(.*?)</h1>").find(html)?.groupValues?.get(1))
        }
        val nameEn = extractJsString(profileJsBlock, "nameEn").ifBlank { nameHi }
        val rawProfileUrl = extractJsString(profileJsBlock, "profileUrl")
            .replace("\\/", "/")
            .trim()
        val profileUrl = when {
            rawProfileUrl.startsWith("https://", ignoreCase = true) -> rawProfileUrl
            rawProfileUrl.startsWith("http://", ignoreCase = true) -> rawProfileUrl
            rawProfileUrl.startsWith("/") -> "https://shrisanatanam.com$rawProfileUrl"
            else -> "https://shrisanatanam.com/sangam/$uname"
        }
        val rawDetectedType = extractJsString(profileJsBlock, "accountType")
            .ifBlank { extractJsString(profileJsBlock, "profileType") }
            .ifBlank { extractJsString(profileJsBlock, "type") }
            .ifBlank {
                when {
                    html.contains("देवालय", ignoreCase = true) && html.contains("deity", ignoreCase = true) -> "deity"
                    html.contains("विभूति", ignoreCase = true) && html.contains("vibhuti", ignoreCase = true) -> "professional"
                    else -> "user"
                }
            }
        val detectedType = SangamOrgRepository.normalizeAccountType(rawDetectedType)
        val coverUrl = resolveMedia(extractJsString(profileJsBlock, "cover"))
        val avatarUrl = resolveMedia(extractJsString(profileJsBlock, "avatar"))
        val postsCount = extractJsInt(profileJsBlock, "posts")
        val followersCount = extractJsInt(profileJsBlock, "followers")
        val followingCount = extractJsInt(profileJsBlock, "following")
        val sangamId = extractJsInt(profileJsBlock, "sangamId").toLong()
        val isOwn = extractJsBool(profileJsBlock, "isOwn")
        val isFollowing = Regex("let\\s+isFollowing\\s*=\\s*(true|false)", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.equals("true", ignoreCase = true) == true

        // 2) Frame / Ribbon / Verified Badge
        val frameTag = Regex("(?is)<img\\b[^>]*class=[\"'][^\"']*\\bframe-overlay\\b[^\"']*[\"'][^>]*>").find(html)?.value.orEmpty()
        val frameUrl = if (frameTag.isNotBlank()) resolveMedia(extractAttr(frameTag, "src"), "") else ""
        val frameRibbon = stripHtmlAndDecode(extractInnerHtmlByClass(html, "frame-ribbon", "span"))
        val badgeWrap = extractInnerHtmlByClass(html, "verified-badge", "span")
        val badgeTag = Regex("(?is)<img\\b[^>]*>").find(badgeWrap)?.value.orEmpty()
        val badgeUrl = if (badgeTag.isNotBlank()) resolveMedia(extractAttr(badgeTag, "src"), "") else ""

        // 3) Membership / Pad / SSS ID Pills
        val detailsBlock = extractInnerHtmlByClass(html, "details", "div")
        var membershipLabel = ""
        var padTitle = ""
        var sssId = ""
        Regex("(?is)<span\\b([^>]*)>(.*?)</span>").findAll(detailsBlock).forEach { m ->
            val attrs = m.groupValues[1]
            val txt = stripHtmlAndDecode(m.groupValues[2]).replace(Regex("\\s+"), " ").trim()
            when {
                attrs.contains("pad") -> padTitle = txt.removePrefix("पद:").trim()
                attrs.contains("id") -> sssId = txt
                txt.startsWith("सदस्यता:") -> membershipLabel = txt.removePrefix("सदस्यता:").trim()
                membershipLabel.isBlank() && txt.isNotBlank() -> membershipLabel = txt
            }
        }

        // 4) Bio & Location
        val bio = stripHtmlAndDecode(extractInnerHtmlByClass(html, "bio", "p"))
        val location = stripHtmlAndDecode(extractInnerHtmlByClass(html, "location-pill", "div"))
            .replace(Regex("\\s+"), " ").trim()

        // 5) Org Card
        val orgBlock = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\borg-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>").find(html)
        val orgLink = orgBlock?.let { resolveMedia(extractAttr(it.groupValues[1], "href")) }.orEmpty()
            .ifBlank { "https://shrisanatanam.com/sangam/shri_sanatanam" }
        val orgInner = orgBlock?.groupValues?.get(2).orEmpty()
        val orgImgTag = Regex("(?is)<img\\b[^>]*class=[\"'][^\"']*\\borg-logo\\b[^\"']*[\"'][^>]*>").find(orgInner)?.value.orEmpty()
        val orgPhoto = resolveMedia(extractAttr(orgImgTag, "src"))
        val orgName = stripHtmlAndDecode(extractInnerHtmlByClass(orgInner, "org-name", "div")).ifBlank { "Shri Sanatanam" }
        val orgTagline = stripHtmlAndDecode(extractInnerHtmlByClass(orgInner, "org-tag", "div")).ifBlank { "सनातन का शाश्वत मार्ग" }

        // 6) Suggestions (unlimited — never cap, real photo via src/data-src/data-original)
        val suggestionsHtml = Regex("(?is)<div\\b[^>]*class=[\"'][^\"']*\\bsuggestions\\b[^\"']*[\"'][^>]*>(.*?)</div>\\s*(?:<!--|<nav)").find(html)?.groupValues?.get(1).orEmpty()
        val suggestions = Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\bsuggest-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
            .findAll(suggestionsHtml.ifBlank { html })
            .mapNotNull { m ->
                val href = extractAttr(m.groupValues[1], "href")
                val body = m.groupValues[2]
                val sHandle = stripHtmlAndDecode(extractInnerHtmlByClass(body, "suggest-handle", "div"))
                    .trimStart('@')
                    .ifBlank {
                        href.substringAfterLast("/").let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
                    }
                if (sHandle.isBlank()) return@mapNotNull null
                val sName = stripHtmlAndDecode(extractInnerHtmlByClass(body, "suggest-name", "div")).ifBlank { sHandle }
                val sImgTag = Regex("(?is)<img\\b[^>]*>").find(body)?.value.orEmpty()
                val rawPhoto = extractAttr(sImgTag, "src")
                    .ifBlank { extractAttr(sImgTag, "data-src") }
                    .ifBlank { extractAttr(sImgTag, "data-original") }
                val sPhoto = if (isRealProfilePhotoUrl(rawPhoto)) resolveMedia(rawPhoto, "") else ""
                SangamUserSuggestionItem(name = sName, username = sHandle, photoUrl = sPhoto)
            }
            .distinctBy { it.username.lowercase() }
            .toList()

        // 7) Recent Posts (4:5 grid inside #section-posts)
        val postsSection = Regex("(?is)<div\\s+id=[\"']section-posts[\"'][^>]*>(.*?)</div>\\s*<!--\\s*DRISHYAM").find(html)?.groupValues?.get(1).orEmpty()
        val recentPosts = parseGridTiles(postsSection, "post-item", isReel = false)

        // 8) Drishyam Reels (9:16 grid inside #section-reels)
        val reelsSection = Regex("(?is)<div\\s+id=[\"']section-reels[\"'][^>]*>(.*?)</div>\\s*<!--\\s*ACHIEVEMENTS").find(html)?.groupValues?.get(1).orEmpty()
        val drishyaPosts = parseGridTiles(reelsSection, "reel-item", isReel = true)

        return SangamUserProfileData(
            username = uname,
            sangamId = sangamId,
            nameHi = nameHi.ifBlank { uname },
            nameEn = nameEn.ifBlank { nameHi.ifBlank { uname } },
            profilePhotoUrl = avatarUrl,
            coverPhotoUrl = coverUrl,
            profileFrameUrl = frameUrl,
            frameRibbon = frameRibbon,
            badgeIconUrl = badgeUrl,
            membershipLabel = membershipLabel,
            padTitle = padTitle,
            sssId = sssId,
            bio = bio,
            locationText = location,
            postsCount = if (postsCount > 0) postsCount else (recentPosts.size + drishyaPosts.size),
            followersCount = followersCount,
            followingCount = followingCount,
            isOwnProfile = isOwn,
            isFollowing = isFollowing,
            orgName = orgName,
            orgTagline = orgTagline,
            orgPhotoUrl = orgPhoto,
            orgLink = orgLink,
            suggestions = suggestions,
            recentPosts = recentPosts,
            drishyaPosts = drishyaPosts,
            profileUrl = profileUrl,
            profileType = detectedType,
            isOrganisation = detectedType.equals("organisation", ignoreCase = true),
            isUnavailable = false,
            isFromServer = true
        )
    }

    private fun parseGridTiles(sectionHtml: String, itemClass: String, isReel: Boolean): List<SangamUserPostTile> {
        if (sectionHtml.isBlank()) return emptyList()
        return Regex("(?is)<a\\b([^>]*class=[\"'][^\"']*\\b$itemClass\\b[^\"']*[\"'][^>]*)>(.*?)</a>")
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
                val textTile = stripHtmlAndDecode(extractInnerHtmlByClass(body, "text-tile", "div"))
                val overlay = stripHtmlAndDecode(extractInnerHtmlByClass(body, "post-overlay", "div"))
                val viewsRaw = if (isReel) stripHtmlAndDecode(extractInnerHtmlByClass(body, "reel-views", "span")) else ""
                val viewsNum = parseFormattedCount(viewsRaw)
                val id = parsePostIdFromUrl(href).let { if (it > 0L) it else (idx + 1).toLong() }

                SangamUserPostTile(
                    id = id,
                    coverUrl = if (coverRaw.isNotBlank()) resolveMedia(coverRaw, "") else "",
                    isVideo = isVid,
                    caption = overlay.ifBlank { textTile }.ifBlank { titleAttr },
                    viewsCount = viewsNum,
                    permalink = href
                )
            }
            .toList()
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

    fun parseIdCardHtml(html: String, username: String): SangamRoyalIdCardData? {
        if (!html.contains("frontCard") && !html.contains("vip-card-exact")) return null

        val frontSection = Regex("(?is)id=[\"']frontCard[\"'][^>]*>(.*?)<!--\\s*=+\\s*BACK").find(html)?.groupValues?.get(1) ?: html
        val isLocked = frontSection.contains("class=\"lock-overlay\"")
        val lockReason = when {
            !isLocked -> "none"
            frontSection.contains("सदस्यता समाप्त") -> "expired"
            else -> "not_member"
        }

        val leftLogoTag = Regex("(?is)<img\\b[^>]*alt=[\"']Sangathan[\"'][^>]*>").find(frontSection)?.value.orEmpty()
        val rightLogoTag = Regex("(?is)<img\\b[^>]*alt=[\"']Sanatanam[\"'][^>]*>").find(frontSection)?.value.orEmpty()
        val profileTag = Regex("(?is)<img\\b[^>]*alt=[\"']Profile[\"'][^>]*>").find(frontSection)?.value.orEmpty()

        val sangathanName = stripHtmlAndDecode(
            Regex("(?is)class=[\"'][^\"']*font-cinzel[^\"']*text-\\[15px\\][^\"']*[\"'][^>]*>(.*?)</div>").find(frontSection)?.groupValues?.get(1)
        ).ifBlank { "Sanatan Seva Samiti" }

        val fullName = stripHtmlAndDecode(
            Regex("(?is)gold-foil-text[^>]*>(.*?)</h3>").find(frontSection)?.groupValues?.get(1)
        )
        val designation = stripHtmlAndDecode(
            Regex("(?is)designation-plaque[^>]*>.*?<div[^>]*>.*?</div>\\s*<div[^>]*>(.*?)</div>").find(frontSection)?.groupValues?.get(1)
        ).ifBlank { "सदस्य" }

        val sssId = stripHtmlAndDecode(
            Regex("(?is)engraved-id-plaque[^>]*>.*?<span[^>]*class=[\"'][^\"']*font-cinzel[^\"']*[\"'][^>]*>(.*?)</span>").find(frontSection)?.groupValues?.get(1)
        ).ifBlank { "SSS — — —" }

        val location = stripHtmlAndDecode(
            Regex("(?is)fa-location-dot.*?<span[^>]*>(.*?)</span>").find(frontSection)?.groupValues?.get(1)
        ).ifBlank { "India" }

        val isLifetime = frontSection.contains("आजीवन सदस्यता")
        val expiryMatch = Regex("वैधता:\\s*([0-9/]+|EXPIRED)").find(frontSection)
        val expiryDisplay = when {
            lockReason == "expired" -> "EXPIRED"
            isLifetime -> "LIFETIME"
            expiryMatch != null -> expiryMatch.groupValues[1]
            else -> "LIFETIME"
        }

        val qrUrlJs = Regex("const\\s+QR_TARGET_URL\\s*=\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(html)?.groupValues?.get(1)
            ?.replace("\\/", "/")
            ?.ifBlank { null }
            ?: "https://shrisanatanam.com/sangam/profile/$username"

        val isMainSamiti = rightLogoTag.isBlank()

        return SangamRoyalIdCardData(
            username = username,
            sangathanName = sangathanName,
            isMainSamiti = isMainSamiti,
            leftLogoUrl = if (leftLogoTag.isNotBlank()) resolveMedia(extractAttr(leftLogoTag, "src")) else "https://shrisanatanam.com/sanatansevasamiti/sanatansevasamiti.png",
            rightLogoUrl = if (rightLogoTag.isNotBlank()) resolveMedia(extractAttr(rightLogoTag, "src"), "") else "",
            profilePhotoUrl = if (profileTag.isNotBlank()) resolveMedia(extractAttr(profileTag, "src"), "") else "",
            fullName = fullName.ifBlank { username },
            designation = designation,
            sssId = sssId,
            location = location,
            expiryDisplay = expiryDisplay,
            isLifetime = isLifetime,
            isCardLocked = isLocked,
            lockReason = lockReason,
            qrTargetUrl = qrUrlJs
        )
    }
}
