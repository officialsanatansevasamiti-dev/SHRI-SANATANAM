package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Pure native backend client & HTML parser matching /sangam/events.php 100%.
 */
object SangamEventsRepository {

    private const val PREFS_NAME = "sanatanam_events_prefs"
    private const val KEY_SAVED_POSTS = "sanatan_saved_event_posts"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val FILTER_USER_SANITIZE = Regex("[^a-zA-Z0-9_\\-]")

    fun sanitizeFilterUsername(raw: String): String =
        raw.trim().trimStart('@').replace(FILTER_USER_SANITIZE, "")

    fun buildEventsListUrl(username: String = ""): String {
        val clean = sanitizeFilterUsername(username)
        return if (clean.isBlank()) {
            "https://shrisanatanam.com/sangam/events"
        } else {
            val enc = URLEncoder.encode(clean, "UTF-8").replace("+", "%20")
            "https://shrisanatanam.com/sangam/events/$enc"
        }
    }

    fun buildEventDetailUrl(eventId: Long): String =
        "https://shrisanatanam.com/sangam/events/$eventId"

    // -------------------------------------------------------------------------
    // Local Saved Event Posts (matches localStorage 'sanatan_saved_event_posts')
    // -------------------------------------------------------------------------
    fun getSavedPostIds(context: Context): Set<Long> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SAVED_POSTS, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val id = arr.optLong(i, 0L)
                    if (id > 0L) add(id)
                }
            }
        }.getOrDefault(emptySet())
    }

    /** Returns true if newly saved, false if already saved. */
    fun toggleSavePostId(context: Context, postId: Long): Boolean {
        val current = getSavedPostIds(context).toMutableSet()
        val added = if (current.contains(postId)) {
            current.remove(postId)
            false
        } else {
            current.add(postId)
            true
        }
        val arr = JSONArray()
        current.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_POSTS, arr.toString())
            .apply()
        return added
    }

    // -------------------------------------------------------------------------
    // Network Calls
    // -------------------------------------------------------------------------
    suspend fun fetchEventsList(
        context: Context,
        filterUsername: String = ""
    ): Result<SangamEventListPageData> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUser = sanitizeFilterUsername(filterUsername)
            val url = buildEventsListUrl(cleanUser)
            val req = Request.Builder()
                .url(url)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .get()
                .build()
            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val html = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || html.isBlank()) {
                    throw IllegalStateException("कार्यक्रम सूची लोड नहीं हो सकी (HTTP ${resp.code})")
                }
                parseEventsListHtml(html = html, requestedUsername = cleanUser)
            }
        }
    }

    suspend fun fetchEventDetail(
        context: Context,
        eventId: Long
    ): Result<SangamEventDetail> = withContext(Dispatchers.IO) {
        runCatching {
            if (eventId <= 0L) throw IllegalArgumentException("अमान्य कार्यक्रम आईडी")
            val url = buildEventDetailUrl(eventId)
            val req = Request.Builder()
                .url(url)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .get()
                .build()
            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val html = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || html.isBlank()) {
                    throw IllegalStateException(
                        if (resp.code == 404) "कार्यक्रम उपलब्ध नहीं है।"
                        else "कार्यक्रम विवरण लोड नहीं हो सका (HTTP ${resp.code})"
                    )
                }
                parseEventDetailHtml(html = html, fallbackEventId = eventId)
            }
        }
    }

    /** POST /sangam/events.php?ajax=react */
    suspend fun reactToPost(
        context: Context,
        postId: Long,
        type: String
    ): Result<SangamEventReactCounts> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("post_id", postId)
                .put("type", type)
                .toString()
            val req = Request.Builder()
                .url("https://shrisanatanam.com/sangam/events.php?ajax=react")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json")
                .header("X-Requested-With", "XMLHttpRequest")
                .build()
            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                if (!resp.isSuccessful || raw.isBlank()) {
                    throw IllegalStateException("प्रतिक्रिया अपडेट नहीं हो सकी")
                }
                parseReactResponseJson(raw)
                    ?: throw IllegalStateException("प्रतिक्रिया अपडेट नहीं हो सकी")
            }
        }
    }

    /** GET /sangam/events.php?ajax=wallet_info&event_id={eid} */
    suspend fun fetchWalletInfo(
        context: Context,
        eventId: Long
    ): Result<SangamEventWalletInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://shrisanatanam.com/sangam/events.php?ajax=wallet_info&event_id=$eventId")
                .header("Accept", "application/json")
                .header("X-Requested-With", "XMLHttpRequest")
                .get()
                .build()
            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                if (!resp.isSuccessful || raw.isBlank()) {
                    throw IllegalStateException("वॉलेट जानकारी लोड नहीं हो सकी")
                }
                parseWalletInfoJson(raw)
                    ?: throw IllegalStateException("वॉलेट जानकारी उपलब्ध नहीं है")
            }
        }
    }

    /** POST /sangam/events.php?ajax=book_pass */
    suspend fun bookEventPass(
        context: Context,
        eventId: Long,
        holderName: String
    ): Result<SangamEventBookResult> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("event_id", eventId)
                .put("holder_name", holderName.trim())
                .toString()
            val req = Request.Builder()
                .url("https://shrisanatanam.com/sangam/events.php?ajax=book_pass")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json")
                .header("X-Requested-With", "XMLHttpRequest")
                .build()
            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                if (!resp.isSuccessful || raw.isBlank()) {
                    throw IllegalStateException("बुकिंग पूरी नहीं हो सकी (HTTP ${resp.code})")
                }
                parseBookPassJson(raw)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Pure Testable JSON Parsers
    // -------------------------------------------------------------------------
    fun parseReactResponseJson(raw: String): SangamEventReactCounts? = runCatching {
        val obj = JSONObject(raw)
        if (!obj.optBoolean("ok", false)) return@runCatching null
        val counts = obj.optJSONObject("counts") ?: return@runCatching null
        SangamEventReactCounts(
            likesCount = counts.optInt("likes_count", 0),
            namaskarCount = counts.optInt("namaskar_count", 0),
            sharesCount = counts.optInt("shares_count", 0)
        )
    }.getOrNull()

    fun parseWalletInfoJson(raw: String): SangamEventWalletInfo? = runCatching {
        val obj = JSONObject(raw)
        if (!obj.optBoolean("ok", false)) return@runCatching null
        SangamEventWalletInfo(
            ok = true,
            accountNumber = obj.optString("account_number").ifBlank { "-" },
            inrBalance = obj.optDouble("inr_balance", 0.0),
            entryFeeInr = obj.optDouble("entry_fee_inr", 0.0),
            holderName = obj.optString("holder_name"),
            username = obj.optString("username")
        )
    }.getOrNull()

    fun parseBookPassJson(raw: String): SangamEventBookResult {
        val obj = JSONObject(raw)
        val ok = obj.optBoolean("ok", false)
        return SangamEventBookResult(
            ok = ok,
            passId = obj.optString("pass_id"),
            passUrl = obj.optString("pass_url"),
            message = obj.optString("msg").ifBlank { if (ok) "" else "Booking failed" }
        )
    }

    // -------------------------------------------------------------------------
    // Pure Testable HTML Parsers
    // -------------------------------------------------------------------------
    fun parseEventsListHtml(html: String, requestedUsername: String = ""): SangamEventListPageData {
        val cleanFilter = sanitizeFilterUsername(requestedUsername)
        val h1Text = cleanText(Regex("(?is)<h1[^>]*>(.*?)</h1>").find(html)?.groupValues?.get(1))
            .ifBlank { if (cleanFilter.isNotBlank()) "कार्यक्रम: @$cleanFilter" else "सभी कार्यक्रम (Events)" }

        // Parse <datalist id="orgUsernameSuggestions">
        val datalistHtml = Regex("(?is)<datalist\\b[^>]*id\\s*=\\s*[\"']orgUsernameSuggestions[\"'][^>]*>(.*?)</datalist>")
            .find(html)?.groupValues?.get(1).orEmpty()
        val suggestions = Regex("(?is)<option\\b([^>]*)>(.*?)</option>").findAll(datalistHtml)
            .mapNotNull { m ->
                val value = extractAttr(m.groupValues[1], "value").trim()
                val label = cleanText(m.groupValues[2]).ifBlank { value }
                if (value.isBlank()) null else SangamEventFilterOption(username = value, label = label)
            }
            .distinctBy { it.username.lowercase() }
            .toList()

        // Parse <article class="card ...">
        val events = extractAllBalancedInner(
            html,
            Regex("(?is)<article\\b[^>]*class\\s*=\\s*[\"'][^\"']*\\bcard\\b[^\"']*[\"'][^>]*>"),
            "article"
        ).mapNotNull { articleHtml ->
            val viewHref = Regex("(?is)<a\\b[^>]*href\\s*=\\s*[\"']([^\"']*/sangam/events/(\\d+)[^\"']*)[\"']")
                .find(articleHtml) ?: return@mapNotNull null
            val detailUrl = PortalUrls.resolveAssetUrl(viewHref.groupValues[1], "")
            val id = viewHref.groupValues[2].toLongOrNull() ?: return@mapNotNull null

            val videoTag = Regex("(?is)<video\\b[^>]*>").find(articleHtml)?.value.orEmpty()
            val imgTag = Regex("(?is)<img\\b[^>]*>").find(articleHtml)?.value.orEmpty()
            val bannerIsVideo = videoTag.isNotBlank()
            val rawBanner = when {
                bannerIsVideo -> extractAttr(videoTag, "src")
                imgTag.isNotBlank() -> extractAttr(imgTag, "src").ifBlank { extractAttr(imgTag, "data-src") }
                else -> ""
            }
            val bannerUrl = if (rawBanner.isNotBlank()) PortalUrls.resolveAssetUrl(rawBanner, "") else ""

            val title = cleanText(Regex("(?is)<h2[^>]*>(.*?)</h2>").find(articleHtml)?.groupValues?.get(1))
            if (title.isBlank()) return@mapNotNull null
            val shortDesc = cleanText(Regex("(?is)<p[^>]*>(.*?)</p>").find(articleHtml)?.groupValues?.get(1))

            var startDate = ""
            var hasEntryPass = false
            var entryFeeInr = 0.0
            Regex("(?is)<span\\b[^>]*>(.*?)</span>").findAll(articleHtml).forEach { sp ->
                val txt = cleanText(sp.groupValues[1])
                when {
                    txt.contains("📅") && startDate.isBlank() -> {
                        startDate = txt.replace("📅", "").trim()
                    }
                    txt.contains("🎟") -> {
                        if (txt.contains("₹")) {
                            hasEntryPass = true
                            entryFeeInr = parseAmountDouble(txt)
                        } else {
                            hasEntryPass = false
                            entryFeeInr = 0.0
                        }
                    }
                }
            }

            SangamEventSummary(
                id = id,
                title = title,
                shortDescription = shortDesc,
                startDate = startDate,
                bannerUrl = bannerUrl,
                bannerIsVideo = bannerIsVideo,
                hasEntryPass = hasEntryPass,
                entryFeeInr = entryFeeInr,
                detailUrl = detailUrl.ifBlank { buildEventDetailUrl(id) }
            )
        }

        return SangamEventListPageData(
            filterUsername = cleanFilter,
            headerTitle = h1Text,
            events = events,
            orgSuggestions = suggestions
        )
    }

    fun parseEventDetailHtml(html: String, fallbackEventId: Long = 0L): SangamEventDetail {
        val jsEventId = Regex("const\\s+EVENT_ID\\s*=\\s*(\\d+)").find(html)
            ?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val eventId = if (jsEventId > 0L) jsEventId else fallbackEventId

        val donationOrg = extractJsConstJsonString(html, "DONATION_ORG").let {
            sanitizeFilterUsername(it)
        }
        val shareCoverRaw = extractJsConstJsonString(html, "SHARE_COVER")
        val shareCoverUrl = if (shareCoverRaw.isNotBlank()) {
            PortalUrls.resolveAssetUrl(shareCoverRaw, "")
        } else ""

        val infoSection = extractBalancedInner(
            html,
            Regex("(?is)<div\\b[^>]*id\\s*=\\s*[\"']sec-info[\"'][^>]*>"),
            "div"
        ).ifBlank { html }

        // Banner inside #sec-info
        val infoVideoTag = Regex("(?is)<video\\b[^>]*>").find(infoSection)?.value.orEmpty()
        val infoImgTag = Regex("(?is)<img\\b[^>]*>").find(infoSection.substringBefore("<h1"))?.value.orEmpty()
        val bannerIsVideo = infoVideoTag.isNotBlank()
        val rawBanner = when {
            bannerIsVideo -> extractAttr(infoVideoTag, "src")
            infoImgTag.isNotBlank() -> extractAttr(infoImgTag, "src")
            else -> ""
        }
        val bannerUrl = if (rawBanner.isNotBlank()) PortalUrls.resolveAssetUrl(rawBanner, "") else ""

        val title = cleanText(Regex("(?is)<h1[^>]*>(.*?)</h1>").find(infoSection)?.groupValues?.get(1))
            .ifBlank { cleanText(Regex("(?is)<meta\\b[^>]*property=[\"']og:title[\"'][^>]*content=[\"']([^\"']+)[\"']").find(html)?.groupValues?.get(1)) }

        // First <p> after </h1> is short_description; next <p> with 📅 is date line
        val afterH1 = infoSection.substringAfter("</h1>", infoSection)
        val headerParagraphs = Regex("(?is)<p\\b[^>]*>(.*?)</p>").findAll(afterH1).take(3).toList()
        val shortDesc = headerParagraphs.getOrNull(0)?.let { cleanText(it.groupValues[1]) }.orEmpty()
        val dateLine = headerParagraphs.firstOrNull { it.groupValues[1].contains("📅") }
            ?.let { cleanText(it.groupValues[1]) }.orEmpty()

        // Entry Pass fee detection (from openBookingModal() button text)
        val hasEntryPass = html.contains("openBookingModal()", ignoreCase = true)
        val entryFeeInr = if (hasEntryPass) {
            val btnMatch = Regex("(?is)openBookingModal\\(\\).*?₹\\s*([\\d,]+(?:\\.\\d{1,2})?)").find(html)
            btnMatch?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        } else 0.0

        // Live links (rose pill anchors containing 🔴)
        val liveLinks = Regex("(?is)<a\\b([^>]*href\\s*=\\s*[\"']([^\"']+)[\"'][^>]*)>(.*?)</a>")
            .findAll(infoSection)
            .mapNotNull { m ->
                val rawBody = m.groupValues[3]
                if (!rawBody.contains("🔴")) return@mapNotNull null
                val url = m.groupValues[2].trim()
                val label = cleanText(rawBody).replace("🔴", "").trim()
                if (url.isBlank() || label.isBlank()) null else SangamEventLiveLink(label, url)
            }
            .distinctBy { it.label + "|" + it.url }
            .toList()

        // Long Description JSON block ("विस्तृत जानकारी")
        val longDesc = mutableListOf<Pair<String, String>>()
        val longHeadingIdx = infoSection.indexOf("विस्तृत जानकारी")
        if (longHeadingIdx >= 0) {
            val longSlice = infoSection.substring(longHeadingIdx)
                .substringBefore("</div>")
            Regex("(?is)<p\\b[^>]*>\\s*<strong[^>]*>(.*?)</strong>(.*?)</p>").findAll(longSlice).forEach { pm ->
                val k = cleanText(pm.groupValues[1]).trimEnd(':').trim()
                val v = cleanText(pm.groupValues[2]).trim()
                if (k.isNotBlank() && v.isNotBlank()) longDesc.add(k to v)
            }
        }

        // Timetable rows inside <tbody>
        val timetable = mutableListOf<SangamEventTimetableRow>()
        val tbody = Regex("(?is)<tbody[^>]*>(.*?)</tbody>").find(infoSection)?.groupValues?.get(1).orEmpty()
        Regex("(?is)<tr[^>]*>(.*?)</tr>").findAll(tbody).forEach { tr ->
            val tds = Regex("(?is)<td[^>]*>(.*?)</td>").findAll(tr.groupValues[1])
                .map { cleanText(it.groupValues[1]) }.toList()
            if (tds.size >= 3) {
                timetable.add(SangamEventTimetableRow(day = tds[0], time = tds[1], title = tds[2]))
            }
        }

        // Organisers & Guests inside #sec-info (anchors pointing to /sangam/{username})
        val organisers = mutableListOf<SangamEventPerson>()
        val guests = mutableListOf<SangamEventPerson>()
        val orgHeadingIdx = infoSection.indexOf("आयोजक एवं अतिथि मंडल")
        if (orgHeadingIdx >= 0) {
            val orgSlice = infoSection.substring(orgHeadingIdx)
                .substringBefore("पूरा पता:")
            Regex("(?is)<a\\b([^>]*href\\s*=\\s*[\"']([^\"']*/sangam/([^\"'/?#]+))[\"'][^>]*)>(.*?)</a>")
                .findAll(orgSlice).forEach { am ->
                    val attrs = am.groupValues[1]
                    val href = am.groupValues[2]
                    val uname = decodeUrlSeg(am.groupValues[3])
                    val body = am.groupValues[4]
                    val imgTag = Regex("(?is)<img\\b[^>]*>").find(body)?.value.orEmpty()
                    val rawPhoto = extractAttr(imgTag, "src")
                    val resolvedPhoto = if (rawPhoto.isNotBlank()) PortalUrls.resolveAssetUrl(rawPhoto, "") else ""
                    val photoUrl = if (isRealProfilePhotoUrl(resolvedPhoto)) resolvedPhoto else ""

                    val isGuest = attrs.contains("border-amber-200")
                    val textDivs = Regex("(?is)<div\\b[^>]*class\\s*=\\s*[\"'][^\"']*text-(?:xs|sm)[^\"']*[\"'][^>]*>(.*?)</div>")
                        .findAll(body)
                        .map { cleanText(it.groupValues[1]) }
                        .toList()
                    val roleTitle = textDivs.getOrNull(0).orEmpty()
                    val name = Regex("(?is)<div\\b[^>]*class\\s*=\\s*[\"'][^\"']*font-bold text-sm[^\"']*[\"'][^>]*>(.*?)</div>")
                        .find(body)?.let { cleanText(it.groupValues[1]) }
                        .orEmpty()
                        .ifBlank { uname }
                    val roleDesc = textDivs.firstOrNull {
                        it != roleTitle && !it.startsWith("@") && it != name
                    }.orEmpty()

                    val person = SangamEventPerson(
                        name = name,
                        username = uname,
                        roleTitle = roleTitle,
                        roleDesc = roleDesc,
                        photoUrl = photoUrl,
                        profileUrl = PortalUrls.resolveAssetUrl(href, ""),
                        isGuest = isGuest
                    )
                    if (isGuest) guests.add(person) else organisers.add(person)
                }
        }

        // Mention Orgs
        val mentions = Regex("(?is)<div[^>]*>\\s*<strong>\\s*Mention:\\s*</strong>(.*?)</div>")
            .findAll(infoSection)
            .mapNotNull { m ->
                val raw = cleanText(m.groupValues[1])
                if (raw.isBlank()) null
                else {
                    val parts = raw.split("—", limit = 2)
                    SangamEventMentionOrg(
                        label = parts[0].trim(),
                        note = parts.getOrNull(1)?.trim().orEmpty()
                    )
                }
            }.toList()

        // Address & Contact buttons
        val addressText = Regex("(?is)<strong>\\s*पूरा पता:\\s*</strong>(.*?)</div>")
            .find(infoSection)?.let { cleanText(it.groupValues[1]) }
            ?.trim(' ', ',').orEmpty()

        val contacts = mutableListOf<SangamEventContactAction>()
        val addrIdx = infoSection.indexOf("पूरा पता:")
        if (addrIdx >= 0) {
            val contactSlice = infoSection.substring(addrIdx)
            Regex("(?is)<a\\b[^>]*href\\s*=\\s*[\"']([^\"']+)[\"'][^>]*>(.*?)</a>")
                .findAll(contactSlice).forEach { cm ->
                    val url = cm.groupValues[1].trim()
                    val label = cleanText(cm.groupValues[2])
                    val type = when {
                        url.startsWith("tel:", ignoreCase = true) -> "call"
                        url.contains("wa.me/", ignoreCase = true) -> "whatsapp"
                        url.startsWith("mailto:", ignoreCase = true) -> "email"
                        label.contains("Map", ignoreCase = true) -> "map"
                        else -> ""
                    }
                    if (type.isNotBlank()) {
                        contacts.add(SangamEventContactAction(label = label, url = url, type = type))
                    }
                }
        }

        // Highlights (#sec-highlights)
        val hlSection = extractBalancedInner(
            html,
            Regex("(?is)<section\\b[^>]*id\\s*=\\s*[\"']sec-highlights[\"'][^>]*>"),
            "section"
        )
        val highlights = if (hlSection.isNotBlank()) {
            extractAllBalancedInner(
                hlSection,
                Regex("(?is)<div\\b[^>]*border-l-orange-500[^>]*>"),
                "div"
            ).mapNotNull { body ->
                val hTitle = cleanText(Regex("(?is)<div\\b[^>]*font-bold[^>]*>(.*?)</div>").find(body)?.groupValues?.get(1))
                val hDesc = cleanText(Regex("(?is)<p\\b[^>]*>(.*?)</p>").find(body)?.groupValues?.get(1))
                val imgTag = Regex("(?is)<img\\b[^>]*>").find(body)?.value.orEmpty()
                val rawMedia = extractAttr(imgTag, "src")
                val mediaUrl = if (rawMedia.isNotBlank()) PortalUrls.resolveAssetUrl(rawMedia, "") else ""
                if (hTitle.isBlank() && hDesc.isBlank() && mediaUrl.isBlank()) null
                else SangamEventHighlight(title = hTitle, description = hDesc, mediaUrl = mediaUrl)
            }
        } else emptyList()

        // Posts (#sec-posts)
        val postsSection = extractBalancedInner(
            html,
            Regex("(?is)<section\\b[^>]*id\\s*=\\s*[\"']sec-posts[\"'][^>]*>"),
            "section"
        )
        val posts = if (postsSection.isNotBlank()) {
            Regex("(?is)<article\\b[^>]*id\\s*=\\s*[\"']post-(\\d+)[\"'][^>]*>(.*?)</article>")
                .findAll(postsSection)
                .map { pm ->
                    val postId = pm.groupValues[1].toLongOrNull() ?: 0L
                    val body = pm.groupValues[2]

                    val authorLink = Regex("(?is)<a\\b[^>]*href\\s*=\\s*[\"']([^\"']*/sangam/([^\"'/?#]+))[\"'][^>]*>")
                        .find(body)
                    val authorProfileUrl = authorLink?.groupValues?.get(1)?.let { PortalUrls.resolveAssetUrl(it, "") }.orEmpty()
                    val authorUsername = authorLink?.groupValues?.get(2)?.let { decodeUrlSeg(it) }.orEmpty()
                    val authorName = Regex("(?is)<a\\b[^>]*class\\s*=\\s*[\"'][^\"']*font-bold[^\"']*[\"'][^>]*>(.*?)</a>")
                        .find(body)?.let { cleanText(it.groupValues[1]) }.orEmpty().ifBlank { authorUsername }

                    val imgs = Regex("(?is)<img\\b[^>]*>").findAll(body).map { it.value }.toList()
                    val rawAuthorPhoto = imgs.getOrNull(0)?.let { extractAttr(it, "src") }.orEmpty()
                    val resolvedAuthorPhoto = if (rawAuthorPhoto.isNotBlank()) PortalUrls.resolveAssetUrl(rawAuthorPhoto, "") else ""
                    val authorPhotoUrl = if (isRealProfilePhotoUrl(resolvedAuthorPhoto)) resolvedAuthorPhoto else ""

                    val coverUrl = if (imgs.size >= 2) {
                        extractAttr(imgs[1], "src").takeIf { it.isNotBlank() }?.let { PortalUrls.resolveAssetUrl(it, "") }.orEmpty()
                    } else ""

                    val metaLine = cleanText(Regex("(?is)<div\\b[^>]*text-xs text-stone-500[^>]*>(.*?)</div>").find(body)?.groupValues?.get(1))
                    val createdAt = metaLine.substringAfter("•", "").trim()
                    val postTitle = cleanText(Regex("(?is)<h3[^>]*>(.*?)</h3>").find(body)?.groupValues?.get(1))
                    val caption = cleanText(Regex("(?is)<p\\b[^>]*>(.*?)</p>").find(body)?.groupValues?.get(1))

                    val likes = extractReactCount(body, "like")
                    val namaskar = extractReactCount(body, "namaskar")
                    val shares = extractReactCount(body, "share")

                    SangamEventPost(
                        id = postId,
                        authorName = authorName,
                        authorUsername = authorUsername,
                        authorPhotoUrl = authorPhotoUrl,
                        authorProfileUrl = authorProfileUrl,
                        createdAt = createdAt,
                        postTitle = postTitle,
                        caption = caption,
                        coverUrl = coverUrl,
                        likesCount = likes,
                        namaskarCount = namaskar,
                        sharesCount = shares
                    )
                }.toList()
        } else emptyList()

        // Donors (#sec-donors)
        val donorsSection = extractBalancedInner(
            html,
            Regex("(?is)<section\\b[^>]*id\\s*=\\s*[\"']sec-donors[\"'][^>]*>"),
            "section"
        )
        val donors = if (donorsSection.isNotBlank()) {
            extractAllBalancedInner(
                donorsSection,
                Regex("(?is)<div\\b[^>]*class\\s*=\\s*[\"'][^\"']*py-3 flex justify-between[^\"']*[\"'][^>]*>"),
                "div"
            ).mapNotNull { row ->
                val name = cleanText(Regex("(?is)<span\\b[^>]*class\\s*=\\s*[\"'][^\"']*font-bold[^\"']*[\"'][^>]*>(.*?)</span>").find(row)?.groupValues?.get(1))
                val handleRaw = cleanText(Regex("(?is)<span\\b[^>]*class\\s*=\\s*[\"'][^\"']*text-stone-500[^\"']*[\"'][^>]*>(.*?)</span>").find(row)?.groupValues?.get(1))
                val uname = handleRaw.trim('(', ')', '@', ' ')
                val amt = cleanText(Regex("(?is)<span\\b[^>]*class\\s*=\\s*[\"'][^\"']*text-emerald-700[^\"']*[\"'][^>]*>(.*?)</span>").find(row)?.groupValues?.get(1))
                if (name.isBlank() && amt.isBlank()) null
                else SangamEventDonor(
                    displayName = name.ifBlank { uname.ifBlank { "भक्त" } },
                    username = uname,
                    amountText = amt
                )
            }
        } else emptyList()

        return SangamEventDetail(
            eventId = eventId,
            title = title,
            shortDescription = shortDesc,
            dateLine = dateLine,
            bannerUrl = bannerUrl,
            bannerIsVideo = bannerIsVideo,
            hasEntryPass = hasEntryPass,
            entryFeeInr = entryFeeInr,
            donationOrgUsername = donationOrg,
            shareCoverUrl = shareCoverUrl.ifBlank { bannerUrl },
            shareUrl = buildEventDetailUrl(eventId),
            liveLinks = liveLinks,
            longDescription = longDesc,
            timetable = timetable,
            organisers = organisers,
            guests = guests,
            mentions = mentions,
            fullAddressText = addressText,
            contacts = contacts,
            highlights = highlights,
            posts = posts,
            donors = donors
        )
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private fun extractReactCount(articleBody: String, type: String): Int {
        val m = Regex("(?is)reactPost\\(\\d+\\s*,\\s*'$type'.*?<span>(\\d+)</span>").find(articleBody)
            ?: Regex("(?is)sharePost\\(\\d+.*?<span>(\\d+)</span>").takeIf { type == "share" }?.find(articleBody)
        return m?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    private fun extractJsConstJsonString(html: String, varName: String): String {
        val m = Regex("const\\s+$varName\\s*=\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(html)
            ?: return ""
        return runCatching { JSONObject("{\"v\":\"${m.groupValues[1]}\"}").getString("v") }
            .getOrDefault(m.groupValues[1].replace("\\/", "/"))
    }

    private fun extractAttr(tag: String, attr: String): String =
        Regex("(?is)\\b$attr\\s*=\\s*[\"']([^\"']*)[\"']").find(tag)?.groupValues?.get(1)?.trim().orEmpty()

    private fun cleanText(raw: String?): String = SangamDaanRepository.cleanHtmlToPlainText(raw.orEmpty())

    private fun decodeUrlSeg(raw: String): String =
        runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw).trim()

    private fun parseAmountDouble(raw: String): Double {
        val num = Regex("([\\d,]+(?:\\.\\d{1,2})?)").find(raw)?.groupValues?.get(1)?.replace(",", "")
        return num?.toDoubleOrNull() ?: 0.0
    }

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
                    } else depth++
                }
                cursor = tok.range.last + 1
            }
            searchFrom = if (endOfBlock > searchFrom) endOfBlock else match.range.last + 1
        }
        return results
    }
}
