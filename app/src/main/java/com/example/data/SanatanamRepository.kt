package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class PersistentCookieJar(prefs: SharedPreferences) : CookieJar {
    private val storeKey = "session_cookies_json"
    private val preferences = prefs

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val current = loadAllCookies().toMutableList()
        for (newCookie in cookies) {
            current.removeAll { it.name == newCookie.name && it.domain == newCookie.domain && it.path == newCookie.path }
            if (newCookie.expiresAt > System.currentTimeMillis() || !newCookie.persistent) {
                current.add(newCookie)
            }
        }
        persist(current)
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val valid = loadAllCookies().filter { it.expiresAt >= now }
        return valid.filter { it.matches(url) }
    }

    @Synchronized
    fun clear() {
        preferences.edit().remove(storeKey).apply()
    }

    private fun loadAllCookies(): List<Cookie> {
        val raw = preferences.getString(storeKey, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val builder = Cookie.Builder()
                        .name(obj.getString("name"))
                        .value(obj.getString("value"))
                        .domain(obj.getString("domain"))
                        .path(obj.optString("path", "/"))
                    if (obj.optBoolean("secure", false)) builder.secure()
                    if (obj.optBoolean("httpOnly", false)) builder.httpOnly()
                    if (obj.optBoolean("hostOnly", false)) {
                        builder.hostOnlyDomain(obj.getString("domain"))
                    }
                    add(builder.build())
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persist(cookies: List<Cookie>) {
        val arr = JSONArray()
        cookies.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("name", c.name)
                    put("value", c.value)
                    put("domain", c.domain)
                    put("path", c.path)
                    put("secure", c.secure)
                    put("httpOnly", c.httpOnly)
                    put("hostOnly", c.hostOnly)
                }
            )
        }
        preferences.edit().putString(storeKey, arr.toString()).apply()
    }
}

class SanatanamRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("shri_sanatanam_prefs", Context.MODE_PRIVATE)

    private val cookieJar = PersistentCookieJar(prefs)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private var cachedSeedProfile: DashboardProfile? = null

    fun getRememberedIdentifier(): String = prefs.getString("remembered_identifier", "") ?: ""

    fun isRememberChecked(): Boolean = prefs.getBoolean("remember_checked", true)

    fun saveRememberState(identifier: String, remember: Boolean) {
        prefs.edit().apply {
            putBoolean("remember_checked", remember)
            if (remember && identifier.isNotBlank()) {
                putString("remembered_identifier", identifier.trim())
            } else if (!remember) {
                remove("remembered_identifier")
            }
            apply()
        }
    }

    fun getLastIdentifier(): String = prefs.getString("last_identifier", "") ?: ""

    suspend fun login(
        identifier: String,
        password: String,
        remember: Boolean
    ): ApiActionResult = withContext(Dispatchers.IO) {
        val cleanId = identifier.trim()
        saveRememberState(cleanId, remember)

        val payload = JSONObject().apply {
            put("identifier", cleanId)
            put("password", password)
            put("remember", remember)
        }

        val request = Request.Builder()
            .url(PortalUrls.LOGIN_AJAX)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty().trim()
                val parsed = parseJsonSafe(rawBody)
                if (parsed != null) {
                    val ok = parsed.optBoolean("ok", false) ||
                        parsed.optBoolean("success", false) ||
                        parsed.optString("status").equals("ok", ignoreCase = true) ||
                        parsed.optString("status").equals("success", ignoreCase = true)

                    val msg = firstNonEmpty(
                        parsed.optString("message"),
                        parsed.optString("msg"),
                        parsed.optString("error")
                    )

                    val seed = if (ok) {
                        prefs.edit().putString("last_identifier", cleanId).apply()
                        val userObj = parsed.optJSONObject("user")
                            ?: parsed.optJSONObject("data")
                            ?: parsed
                        parseProfileFromJson(userObj, cleanId).also {
                            cachedSeedProfile = it
                        }
                    } else null

                    ApiActionResult(
                        ok = ok,
                        message = msg.ifBlank {
                            if (ok) "Login successful" else "Invalid credentials. Please try again."
                        },
                        seedProfile = seed
                    )
                } else {
                    ApiActionResult(
                        ok = false,
                        message = if (response.isSuccessful) {
                            "Unexpected server response."
                        } else {
                            "Server error (${response.code}). Please try again."
                        }
                    )
                }
            }
        }.getOrElse { ex ->
            ApiActionResult(
                ok = false,
                message = ex.localizedMessage ?: "Network connection error. Please check your internet."
            )
        }
    }

    suspend fun forgetUsername(contact: String): ApiActionResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply { put("contact", contact.trim()) }
        postJsonAction(PortalUrls.FORGET_USERNAME_AJAX, payload)
    }

    suspend fun forgetPassword(identifier: String): ApiActionResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply { put("identifier", identifier.trim()) }
        postJsonAction(PortalUrls.FORGET_PASSWORD_AJAX, payload)
    }

    private fun postJsonAction(url: String, payload: JSONObject): ApiActionResult {
        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty().trim()
                val parsed = parseJsonSafe(rawBody)
                if (parsed != null) {
                    val ok = parsed.optBoolean("ok", false) ||
                        parsed.optBoolean("success", false) ||
                        parsed.optString("status").equals("ok", ignoreCase = true)
                    val msg = firstNonEmpty(
                        parsed.optString("message"),
                        parsed.optString("msg"),
                        parsed.optString("error")
                    )
                    ApiActionResult(
                        ok = ok,
                        message = msg.ifBlank {
                            if (ok) "Request submitted successfully." else "Could not complete request."
                        }
                    )
                } else {
                    ApiActionResult(
                        ok = false,
                        message = "Server error (${response.code}). Please try again."
                    )
                }
            }
        }.getOrElse { ex ->
            ApiActionResult(
                ok = false,
                message = ex.localizedMessage ?: "Network error. Please check your connection."
            )
        }
    }

    suspend fun fetchDashboard(fallbackIdentifier: String = getLastIdentifier()): Result<DashboardProfile> =
        withContext(Dispatchers.IO) {
            val baseSeed = cachedSeedProfile ?: defaultSeedProfile(fallbackIdentifier)

            val request = Request.Builder()
                .url(PortalUrls.DASHBOARD)
                .get()
                .header("Accept", "application/json, text/html;q=0.9,*/*;q=0.8")
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty().trim()
                    val json = parseJsonSafe(rawBody)
                    val parsed = when {
                        json != null -> {
                            val obj = json.optJSONObject("data")
                                ?: json.optJSONObject("user")
                                ?: json.optJSONObject("profile")
                                ?: json
                            parseProfileFromJson(obj, fallbackIdentifier, baseSeed).copy(isServerSynced = true)
                        }
                        rawBody.isNotBlank() -> {
                            parseProfileFromHtml(rawBody, baseSeed).copy(isServerSynced = true)
                        }
                        else -> baseSeed
                    }
                    cachedSeedProfile = parsed
                    parsed
                }
            }.recoverCatching {
                baseSeed
            }
        }

    suspend fun logout() = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(PortalUrls.LOGOUT).get().build()
            client.newCall(request).execute().close()
        }
        cookieJar.clear()
        cachedSeedProfile = null
    }

    private fun parseJsonSafe(raw: String): JSONObject? {
        if (raw.isEmpty() || (!raw.startsWith("{") && !raw.contains("{"))) return null
        val startIdx = raw.indexOf('{')
        val endIdx = raw.lastIndexOf('}')
        if (startIdx < 0 || endIdx <= startIdx) return null
        return runCatching { JSONObject(raw.substring(startIdx, endIdx + 1)) }.getOrNull()
    }

    private fun defaultSeedProfile(identifier: String): DashboardProfile {
        val handle = identifier.substringBefore("@")
            .trim()
            .replace(Regex("[^A-Za-z0-9_.]"), "")
            .ifBlank { "sanatan_member" }
        val upperCode = handle.uppercase()
        return DashboardProfile(
            naamHindi = "सनातन सदस्य",
            nameEnglish = handle.replaceFirstChar { it.uppercase() },
            username = handle,
            referralCodeUpper = upperCode,
            referralLink = "${PortalUrls.REGISTER}?ref=$upperCode"
        )
    }

    private fun parseProfileFromJson(
        obj: JSONObject,
        fallbackIdentifier: String,
        base: DashboardProfile = defaultSeedProfile(fallbackIdentifier)
    ): DashboardProfile {
        val username = firstNonEmpty(
            obj.optString("username"),
            obj.optString("user_name"),
            base.username
        ).removePrefix("@")

        val refCode = firstNonEmpty(
            obj.optString("referralCodeUpper"),
            obj.optString("referral_code"),
            obj.optString("ref_code"),
            username.uppercase(),
            base.referralCodeUpper
        ).uppercase()

        val refLink = firstNonEmpty(
            obj.optString("referralLink"),
            obj.optString("referral_link"),
            "${PortalUrls.REGISTER}?ref=$refCode"
        )

        return base.copy(
            naamHindi = firstNonEmpty(obj.optString("naam_hindi"), obj.optString("name_hindi"), base.naamHindi),
            nameEnglish = firstNonEmpty(obj.optString("name_english"), obj.optString("full_name"), obj.optString("name"), base.nameEnglish),
            username = username,
            profilePhoto1x1 = resolveUrl(
                firstNonEmpty(obj.optString("profile_photo_1_1"), obj.optString("profile_photo"), obj.optString("avatar")),
                PortalUrls.FALLBACK_LOGO
            ),
            coverPhoto16x9 = resolveUrl(
                firstNonEmpty(obj.optString("cover_photo_16_9"), obj.optString("cover_photo"), obj.optString("cover")),
                PortalUrls.FALLBACK_LOGO
            ),
            profileFrame = resolveUrl(obj.optString("profile_frame"), ""),
            membershipLabel = firstNonEmpty(obj.optString("membershipLabel"), obj.optString("membership_label"), obj.optString("sadasyata"), base.membershipLabel),
            sadasyata = firstNonEmpty(obj.optString("sadasyata"), obj.optString("membership"), base.sadasyata),
            pad = firstNonEmpty(obj.optString("pad"), obj.optString("designation"), base.pad),
            bio = firstNonEmpty(obj.optString("bio"), obj.optString("about"), base.bio),
            tahsil = firstNonEmpty(obj.optString("tahsil"), obj.optString("tehsil"), base.tahsil),
            district = firstNonEmpty(obj.optString("district"), base.district),
            state = firstNonEmpty(obj.optString("state"), base.state),
            country = firstNonEmpty(obj.optString("country"), base.country),
            isVerified = obj.optBoolean("verified", obj.optInt("is_verified", 0) == 1) ||
                obj.optString("badge_icon").isNotBlank(),
            badgeIcon = resolveUrl(obj.optString("badge_icon"), ""),
            orgName = firstNonEmpty(obj.optString("orgName"), obj.optString("org_name"), base.orgName),
            orgTagline = firstNonEmpty(obj.optString("orgTagline"), obj.optString("org_tagline"), base.orgTagline),
            orgLogo = resolveUrl(firstNonEmpty(obj.optString("orgLogo"), obj.optString("org_logo")), PortalUrls.SAMITI_LOGO),
            orgLink = resolveUrl(firstNonEmpty(obj.optString("orgLink"), obj.optString("org_link")), PortalUrls.SANGAM),
            inrWallet = firstNonEmpty(obj.optString("inrWallet"), obj.optString("inr_wallet"), obj.optString("inr_balance"), base.inrWallet),
            ptsWallet = firstNonEmpty(obj.optString("ptsWallet"), obj.optString("pts_wallet"), obj.optString("pts_balance"), obj.optString("points"), base.ptsWallet),
            referralCodeUpper = refCode,
            referralLink = refLink
        )
    }

    private fun parseProfileFromHtml(html: String, base: DashboardProfile): DashboardProfile {
        fun extractJsVar(vararg keys: String): String {
            for (key in keys) {
                val pattern = Regex("""(?:["']?$key["']?\s*[:=]\s*["'])([^"']+)["']""", RegexOption.IGNORE_CASE)
                val match = pattern.find(html)
                if (match != null && match.groupValues[1].isNotBlank()) {
                    return decodeHtmlEntities(match.groupValues[1].trim())
                }
            }
            return ""
        }

        val usernameMatch = Regex("""@([A-Za-z0-9_.-]{2,40})""").find(html)
        val extractedUsername = firstNonEmpty(
            extractJsVar("username"),
            usernameMatch?.groupValues?.getOrNull(1).orEmpty(),
            base.username
        )

        val refCodeMatch = Regex("""REFERRAL\s*:\s*([A-Z0-9_-]{3,32})""", RegexOption.IGNORE_CASE).find(html)
        val refLinkMatch = Regex("""https?://shrisanatanam\.com/register\?ref=[A-Za-z0-9_-]+""").find(html)
        val orgLinkMatch = Regex("""https?://shrisanatanam\.com/sangam/profile/[A-Za-z0-9_/-]+""").find(html)

        val inrMatch = Regex("""₹\s*([0-9,]+(?:\.[0-9]{1,2})?)""").find(html)
        val ptsMatch = Regex("""([0-9,]+(?:\.[0-9]+)?)\s*Pts""", RegexOption.IGNORE_CASE).find(html)

        val sadasyataMatch = Regex("""सदस्यता\s*:\s*([^<\n\r|]{2,60})""").find(html)
        val padMatch = Regex("""पद\s*:\s*([^<\n\r|]{2,60})""").find(html)

        val coverPhoto = firstNonEmpty(
            extractJsVar("cover_photo_16_9", "coverPhoto", "cover_photo"),
            extractImgByHint(html, "cover"),
            base.coverPhoto16x9
        )
        val profilePhoto = firstNonEmpty(
            extractJsVar("profile_photo_1_1", "profilePhoto", "profile_photo", "avatar"),
            extractImgByHint(html, "profile"),
            base.profilePhoto1x1
        )
        val profileFrame = firstNonEmpty(
            extractJsVar("profile_frame", "profileFrame"),
            extractImgByHint(html, "frame")
        )

        val refCode = firstNonEmpty(
            extractJsVar("referralCodeUpper", "referral_code", "refCode"),
            refCodeMatch?.groupValues?.getOrNull(1).orEmpty(),
            extractedUsername.uppercase(),
            base.referralCodeUpper
        ).uppercase()

        val refLink = firstNonEmpty(
            extractJsVar("referralLink", "referral_link"),
            refLinkMatch?.value.orEmpty(),
            "${PortalUrls.REGISTER}?ref=$refCode"
        )

        val naamHindi = firstNonEmpty(
            extractJsVar("naam_hindi", "naamHindi"),
            extractHeadingName(html),
            base.naamHindi
        )

        return base.copy(
            naamHindi = naamHindi,
            nameEnglish = firstNonEmpty(extractJsVar("name_english", "nameEnglish", "full_name"), base.nameEnglish),
            username = extractedUsername,
            profilePhoto1x1 = resolveUrl(profilePhoto, PortalUrls.FALLBACK_LOGO),
            coverPhoto16x9 = resolveUrl(coverPhoto, PortalUrls.FALLBACK_LOGO),
            profileFrame = resolveUrl(profileFrame, ""),
            membershipLabel = firstNonEmpty(extractJsVar("membershipLabel", "membership_label"), base.membershipLabel),
            sadasyata = decodeHtmlEntities(firstNonEmpty(extractJsVar("sadasyata"), sadasyataMatch?.groupValues?.getOrNull(1).orEmpty(), base.sadasyata)),
            pad = decodeHtmlEntities(firstNonEmpty(extractJsVar("pad", "designation"), padMatch?.groupValues?.getOrNull(1).orEmpty(), base.pad)),
            bio = decodeHtmlEntities(firstNonEmpty(extractJsVar("bio"), base.bio)),
            tahsil = decodeHtmlEntities(firstNonEmpty(extractJsVar("tahsil", "tehsil"), base.tahsil)),
            district = decodeHtmlEntities(firstNonEmpty(extractJsVar("district"), base.district)),
            state = decodeHtmlEntities(firstNonEmpty(extractJsVar("state"), base.state)),
            country = decodeHtmlEntities(firstNonEmpty(extractJsVar("country"), base.country)),
            isVerified = html.contains("verified", ignoreCase = true) || extractJsVar("badge_icon").isNotBlank(),
            badgeIcon = resolveUrl(extractJsVar("badge_icon"), ""),
            orgName = decodeHtmlEntities(firstNonEmpty(extractJsVar("orgName", "org_name"), base.orgName)),
            orgTagline = decodeHtmlEntities(firstNonEmpty(extractJsVar("orgTagline", "org_tagline"), base.orgTagline)),
            orgLogo = resolveUrl(extractJsVar("orgLogo", "org_logo"), PortalUrls.SAMITI_LOGO),
            orgLink = resolveUrl(firstNonEmpty(extractJsVar("orgLink", "org_link"), orgLinkMatch?.value.orEmpty()), PortalUrls.SANGAM),
            inrWallet = firstNonEmpty(extractJsVar("inrWallet", "inr_balance"), inrMatch?.groupValues?.getOrNull(1).orEmpty(), base.inrWallet),
            ptsWallet = firstNonEmpty(extractJsVar("ptsWallet", "pts_balance"), ptsMatch?.groupValues?.getOrNull(1).orEmpty(), base.ptsWallet),
            referralCodeUpper = refCode,
            referralLink = refLink
        )
    }

    private fun extractImgByHint(html: String, hint: String): String {
        val pattern = Regex("""<img[^>]+src=["']([^"']*$hint[^"']*)["']""", RegexOption.IGNORE_CASE)
        return pattern.find(html)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun extractHeadingName(html: String): String {
        val hPattern = Regex("""<h[1-3][^>]*class=["'][^"']*(?:name|title|user)[^"']*["'][^>]*>([^<]+)</h[1-3]>""", RegexOption.IGNORE_CASE)
        return decodeHtmlEntities(hPattern.find(html)?.groupValues?.getOrNull(1).orEmpty().trim())
    }

    private fun resolveUrl(raw: String, fallback: String): String {
        val clean = raw.trim()
        if (clean.isEmpty() || clean == "null") return fallback
        return when {
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            clean.startsWith("/") -> "${PortalUrls.BASE_URL}$clean"
            else -> "${PortalUrls.BASE_URL}/$clean"
        }
    }

    private fun decodeHtmlEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .trim()

    private fun firstNonEmpty(vararg values: String): String {
        for (v in values) {
            val trimmed = v.trim()
            if (trimmed.isNotEmpty() && trimmed != "null") return trimmed
        }
        return ""
    }
}
