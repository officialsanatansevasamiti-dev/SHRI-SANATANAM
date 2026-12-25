package com.example.data

import android.content.Context
import android.content.SharedPreferences
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import com.example.util.NetworkBandwidthHelper
import okhttp3.Cache
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

internal const val USER_AGENT_HEADER =
    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36 ShriSanatanamApp/1.0"

class PersistentCookieJar(private val preferences: SharedPreferences) : CookieJar {
    private val storeKey = "session_cookies_json_v2"
    private val memoryCookies = mutableListOf<Cookie>()
    private var loaded = false

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        ensureLoaded()
        val now = System.currentTimeMillis()
        for (newCookie in cookies) {
            memoryCookies.removeAll {
                it.name == newCookie.name &&
                    it.domain.equals(newCookie.domain, ignoreCase = true) &&
                    it.path == newCookie.path
            }
            if (!newCookie.persistent || newCookie.expiresAt > now) {
                memoryCookies.add(newCookie)
            }
        }
        persistLocked()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        ensureLoaded()
        val now = System.currentTimeMillis()
        val valid = memoryCookies.filter { !it.persistent || it.expiresAt >= now }
        if (valid.size != memoryCookies.size) {
            memoryCookies.clear()
            memoryCookies.addAll(valid)
            persistLocked()
        }
        return valid.filter { cookie ->
            cookie.matches(url) ||
                (url.host.endsWith("shrisanatanam.com", ignoreCase = true) &&
                    cookie.domain.endsWith("shrisanatanam.com", ignoreCase = true) &&
                    url.encodedPath.startsWith(cookie.path))
        }
    }

    @Synchronized
    fun snapshotCookies(): List<Cookie> {
        ensureLoaded()
        val now = System.currentTimeMillis()
        return memoryCookies.filter { !it.persistent || it.expiresAt >= now }
    }

    @Synchronized
    fun exportCookiesJson(): String {
        ensureLoaded()
        val now = System.currentTimeMillis()
        val valid = memoryCookies.filter { !it.persistent || it.expiresAt >= now }
        return serializeCookies(valid)
    }

    @Synchronized
    fun replaceAll(cookies: List<Cookie>) {
        val now = System.currentTimeMillis()
        memoryCookies.clear()
        memoryCookies.addAll(cookies.filter { !it.persistent || it.expiresAt >= now })
        loaded = true
        persistLocked()
    }

    @Synchronized
    fun clear() {
        memoryCookies.clear()
        loaded = true
        preferences.edit().remove(storeKey).remove("session_cookies_json").apply()
    }

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        val raw = preferences.getString(storeKey, null) ?: return
        memoryCookies.addAll(deserializeCookies(raw))
    }

    private fun persistLocked() {
        preferences.edit().putString(storeKey, serializeCookies(memoryCookies)).apply()
    }

    companion object {
        fun serializeCookies(cookies: List<Cookie>): String {
            val arr = JSONArray()
            cookies.forEach { c ->
                arr.put(
                    JSONObject().apply {
                        put("name", c.name)
                        put("value", c.value)
                        put("domain", c.domain)
                        put("path", c.path)
                        put("expiresAt", c.expiresAt)
                        put("persistent", c.persistent)
                        put("secure", c.secure)
                        put("httpOnly", c.httpOnly)
                        put("hostOnly", c.hostOnly)
                    }
                )
            }
            return arr.toString()
        }

        fun deserializeCookies(raw: String?): List<Cookie> {
            if (raw.isNullOrBlank()) return emptyList()
            val now = System.currentTimeMillis()
            val result = mutableListOf<Cookie>()
            runCatching {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val persistent = obj.optBoolean("persistent", false)
                    val expiresAt = obj.optLong("expiresAt", Long.MAX_VALUE)
                    if (persistent && expiresAt < now) continue

                    val domain = obj.getString("domain")
                    val builder = Cookie.Builder()
                        .name(obj.getString("name"))
                        .value(obj.getString("value"))
                        .path(obj.optString("path", "/"))
                    if (persistent) {
                        builder.expiresAt(expiresAt)
                    }
                    if (obj.optBoolean("secure", false)) builder.secure()
                    if (obj.optBoolean("httpOnly", false)) builder.httpOnly()
                    if (obj.optBoolean("hostOnly", false)) {
                        builder.hostOnlyDomain(domain)
                    } else {
                        builder.domain(domain)
                    }
                    result.add(builder.build())
                }
            }
            return result
        }
    }
}

object SanatanamNetworkClient {
    private const val KEY_IS_LOGGED_IN = "is_logged_in_forever"
    private const val KEY_AUTH_ID = "persisted_auth_identifier"
    private const val KEY_AUTH_PASS = "persisted_auth_password"

    @Volatile
    private var prefsInstance: SharedPreferences? = null

    @Volatile
    private var cookieJarInstance: PersistentCookieJar? = null

    @Volatile
    private var okHttpInstance: OkHttpClient? = null

    @Volatile
    private var imageLoaderInstance: ImageLoader? = null

    @Volatile
    var cachedProfile: DashboardProfile? = null

    @Volatile
    var cachedWallet: InrWalletData? = null

    /**
     * Monotonically incremented on every account switch, logout, or fresh login.
     * In-flight network calls check this epoch before writing profile/wallet state so
     * a slow response for Account A can never overwrite Account B.
     */
    val activeSessionEpoch: AtomicLong = AtomicLong(0L)

    fun bumpSessionEpoch(): Long = activeSessionEpoch.incrementAndGet()

    fun cancelPendingNetworkCalls() {
        runCatching { okHttpInstance?.dispatcher?.cancelAll() }
    }

    fun prefs(context: Context): SharedPreferences {
        return prefsInstance ?: synchronized(this) {
            prefsInstance ?: context.applicationContext
                .getSharedPreferences("shri_sanatanam_prefs", Context.MODE_PRIVATE)
                .also { prefsInstance = it }
        }
    }

    fun isLoggedIn(context: Context): Boolean {
        val p = prefs(context)
        if (p.getBoolean(KEY_IS_LOGGED_IN, false)) return true
        val cached = loadCachedProfile(context)
        return cached != null && (cached.isServerSynced || cached.identity.isNotBlank())
    }

    fun setLoggedIn(context: Context, identifier: String = "", password: String = "") {
        prefs(context).edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, true)
            if (identifier.isNotBlank()) {
                putString(KEY_AUTH_ID, identifier.trim())
            }
            if (password.isNotEmpty()) {
                putString(KEY_AUTH_PASS, password)
            }
            apply()
        }
    }

    fun silentReauthenticateBlocking(context: Context): Boolean {
        val p = prefs(context)
        val savedId = p.getString(KEY_AUTH_ID, null).orEmpty().trim()
        val savedPass = p.getString(KEY_AUTH_PASS, null).orEmpty()
        if (savedId.isBlank() || savedPass.isEmpty()) return false

        val payload = JSONObject().apply {
            put("identifier", savedId)
            put("password", savedPass)
            put("remember", true)
        }
        val req = Request.Builder()
            .url(PortalUrls.LOGIN_AJAX)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        return runCatching {
            okHttpClient(context).newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                val start = raw.indexOf('{')
                val end = raw.lastIndexOf('}')
                if (start < 0 || end <= start) return@use false
                val obj = JSONObject(raw.substring(start, end + 1))
                obj.optBoolean("ok", false) ||
                    obj.optBoolean("success", false) ||
                    obj.optString("status").equals("ok", ignoreCase = true) ||
                    obj.optString("status").equals("success", ignoreCase = true)
            }
        }.getOrDefault(false)
    }

    fun cookieJar(context: Context): PersistentCookieJar {
        return cookieJarInstance ?: synchronized(this) {
            cookieJarInstance ?: PersistentCookieJar(prefs(context)).also { cookieJarInstance = it }
        }
    }

    fun syncCookiesToWebView(context: Context, clearFirst: Boolean = false) {
        runCatching {
            val cm = android.webkit.CookieManager.getInstance()
            cm.setAcceptCookie(true)
            val applyCookies = {
                val cookies = cookieJar(context).snapshotCookies()
                for (c in cookies) {
                    val scheme = if (c.secure) "https://" else "http://"
                    val domainClean = c.domain.trimStart('.')
                    val targetUrl = "$scheme$domainClean${c.path}"
                    val header = buildString {
                        append(c.name).append('=').append(c.value)
                        append("; Path=").append(c.path)
                        if (!c.hostOnly) append("; Domain=").append(c.domain)
                        if (c.secure) append("; Secure")
                        if (c.httpOnly) append("; HttpOnly")
                    }
                    cm.setCookie(targetUrl, header)
                    cm.setCookie(PortalUrls.BASE_URL, header)
                }
                cm.flush()
            }
            if (clearFirst) {
                cm.removeAllCookies {
                    runCatching { applyCookies() }
                }
                cm.flush()
            } else {
                applyCookies()
            }
        }
    }

    fun okHttpClient(context: Context): OkHttpClient {
        val appCtx = context.applicationContext
        return okHttpInstance ?: synchronized(this) {
            okHttpInstance ?: run {
                val cacheDir = File(appCtx.cacheDir, "sanatanam_http_cache")
                OkHttpClient.Builder()
                    .cache(Cache(cacheDir, 20L * 1024 * 1024))
                    .cookieJar(cookieJar(appCtx))
                    .addInterceptor { chain ->
                        val req = chain.request().newBuilder()
                            .header("User-Agent", USER_AGENT_HEADER)
                            .build()
                        chain.proceed(req)
                    }
                    .retryOnConnectionFailure(true)
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .writeTimeout(20, TimeUnit.SECONDS)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .build()
                    .also { okHttpInstance = it }
            }
        }
    }

    fun imageLoader(context: Context): ImageLoader {
        val appCtx = context.applicationContext
        return imageLoaderInstance ?: synchronized(this) {
            val isConstrained = NetworkBandwidthHelper.isConstrainedNetwork(appCtx)
            imageLoaderInstance ?: ImageLoader.Builder(appCtx)
                .okHttpClient { okHttpClient(appCtx) }
                .components {
                    add(VideoFrameFetcher.Factory(appCtx))
                }
                .memoryCache {
                    MemoryCache.Builder(appCtx)
                        .maxSizePercent(if (isConstrained) 0.14 else 0.18)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(File(appCtx.cacheDir, "sanatanam_img_cache"))
                        .maxSizeBytes(80L * 1024 * 1024)
                        .build()
                }
                .allowRgb565(isConstrained)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .respectCacheHeaders(false)
                .build()
                .also { imageLoaderInstance = it }
        }
    }

    fun preloadImages(context: Context, vararg urls: String) {
        val appCtx = context.applicationContext
        val netProfile = NetworkBandwidthHelper.inspect(appCtx)
        if (!netProfile.isOnline || netProfile.isDataSaverOn) return
        val maxItems = if (netProfile.isUnmeteredWifi) urls.size else 3
        val loader = imageLoader(appCtx)
        urls.asSequence()
            .map { it.trim() }
            .filter { it.startsWith("http://") || it.startsWith("https://") }
            .distinct()
            .take(maxItems)
            .forEach { url ->
                loader.enqueue(
                    ImageRequest.Builder(appCtx)
                        .data(url)
                        .memoryCacheKey(url)
                        .diskCacheKey(url)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                )
            }
    }

    fun encodeProfileJson(profile: DashboardProfile): String {
        return JSONObject().apply {
            put("identity", profile.identity)
            put("email", profile.email)
            put("naamHindi", profile.naamHindi)
            put("nameEnglish", profile.nameEnglish)
            put("username", profile.username)
            put("profilePhoto1x1", profile.profilePhoto1x1)
            put("coverPhoto16x9", profile.coverPhoto16x9)
            put("profileFrame", profile.profileFrame)
            put("isSamitiUser", profile.isSamitiUser)
            put("membershipStatus", profile.membershipStatus)
            put("currentPlanCode", profile.currentPlanCode)
            put("membershipLabel", profile.membershipLabel)
            put("sadasyata", profile.sadasyata)
            put("padTitle", profile.padTitle)
            put("pad", profile.pad)
            put("bio", profile.bio)
            put("tahsil", profile.tahsil)
            put("district", profile.district)
            put("state", profile.state)
            put("country", profile.country)
            put("isVerified", profile.isVerified)
            put("badgeIcon", profile.badgeIcon)
            put("orgName", profile.orgName)
            put("orgTagline", profile.orgTagline)
            put("orgPhoto", profile.orgPhoto)
            put("orgLink", profile.orgLink)
            put("inrWallet", profile.inrWallet)
            put("ptsWallet", profile.ptsWallet)
            put("referralCodeUpper", profile.referralCodeUpper)
            put("referralLink", profile.referralLink)
            put("preferredLanguage", profile.preferredLanguage)
            put("isServerSynced", profile.isServerSynced)
            put("membershipExpiresAt", profile.membershipExpiresAt)
            put("granthalayShortcutEnabled", profile.granthalayShortcutEnabled)
        }.toString()
    }

    fun decodeProfileJson(raw: String?): DashboardProfile? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val j = JSONObject(raw)
            DashboardProfile(
                identity = j.optString("identity"),
                email = j.optString("email"),
                naamHindi = j.optString("naamHindi", "सनातन सदस्य"),
                nameEnglish = j.optString("nameEnglish", "Sanatan Member"),
                username = j.optString("username", "sanatan_member"),
                profilePhoto1x1 = j.optString("profilePhoto1x1", PortalUrls.FALLBACK_LOGO),
                coverPhoto16x9 = j.optString("coverPhoto16x9", PortalUrls.FALLBACK_LOGO),
                profileFrame = j.optString("profileFrame"),
                isSamitiUser = j.optBoolean("isSamitiUser", false),
                membershipStatus = j.optString("membershipStatus"),
                currentPlanCode = j.optString("currentPlanCode"),
                membershipLabel = j.optString("membershipLabel", "सनातन सदस्य"),
                sadasyata = j.optString("sadasyata", "सनातन सदस्य"),
                padTitle = j.optString("padTitle"),
                pad = j.optString("pad", "सदस्य"),
                bio = j.optString("bio"),
                tahsil = j.optString("tahsil"),
                district = j.optString("district"),
                state = j.optString("state"),
                country = j.optString("country", "India"),
                isVerified = j.optBoolean("isVerified", false),
                badgeIcon = j.optString("badgeIcon"),
                orgName = j.optString("orgName", "Sanatan Seva Samiti"),
                orgTagline = j.optString("orgTagline", "धर्म • संस्कृति • संस्कार • समाजसेवा"),
                orgPhoto = j.optString("orgPhoto", PortalUrls.SAMITI_LOGO),
                orgLink = j.optString("orgLink", PortalUrls.SANGAM),
                inrWallet = j.optString("inrWallet", "0.00"),
                ptsWallet = j.optString("ptsWallet", "0"),
                referralCodeUpper = j.optString("referralCodeUpper", "SNMP-000000"),
                referralLink = j.optString("referralLink", "${PortalUrls.REGISTER_REFERRAL}SNMP-000000"),
                preferredLanguage = j.optString("preferredLanguage"),
                isServerSynced = j.optBoolean("isServerSynced", false),
                membershipExpiresAt = j.optString("membershipExpiresAt"),
                granthalayShortcutEnabled = j.optBoolean("granthalayShortcutEnabled", false)
            )
        }.getOrNull()
    }

    fun saveCachedProfile(context: Context, profile: DashboardProfile) {
        cachedProfile = profile
        prefs(context).edit().putString("cached_profile_json", encodeProfileJson(profile)).apply()
    }

    fun loadCachedProfile(context: Context): DashboardProfile? {
        cachedProfile?.let { return it }
        val raw = prefs(context).getString("cached_profile_json", null) ?: return null
        return decodeProfileJson(raw)?.also { cachedProfile = it }
    }

    fun encodeWalletJson(wallet: InrWalletData): String {
        val txArray = JSONArray()
        wallet.transactions.forEach { tx ->
            txArray.put(
                JSONObject().apply {
                    put("txId", tx.txId)
                    put("isCredit", tx.isCredit)
                    put("amountFormatted", tx.amountFormatted)
                    put("kind", tx.kind.name)
                    put("customLabel", tx.customLabel)
                    put("timestamp", tx.timestamp)
                    put("status", tx.status.name)
                    put("receiptUrl", tx.receiptUrl)
                }
            )
        }
        return JSONObject().apply {
            put("balanceAmount", wallet.balanceAmount)
            put("balanceFormatted", wallet.balanceFormatted)
            put("isLive", wallet.isLive)
            put("transactions", txArray)
        }.toString()
    }

    fun decodeWalletJson(raw: String?): InrWalletData? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            val txArray = root.optJSONArray("transactions") ?: JSONArray()
            val list = buildList {
                for (i in 0 until txArray.length()) {
                    val item = txArray.optJSONObject(i) ?: continue
                    add(
                        WalletTransaction(
                            txId = item.optString("txId"),
                            isCredit = item.optBoolean("isCredit", true),
                            amountFormatted = item.optString("amountFormatted", "0.00"),
                            kind = runCatching { WalletTxKind.valueOf(item.optString("kind")) }
                                .getOrDefault(WalletTxKind.ADD_MONEY),
                            customLabel = item.optString("customLabel"),
                            timestamp = item.optString("timestamp"),
                            status = runCatching { WalletTxStatus.valueOf(item.optString("status")) }
                                .getOrDefault(WalletTxStatus.PENDING),
                            receiptUrl = item.optString("receiptUrl", PortalUrls.INR_WALLET)
                        )
                    )
                }
            }
            InrWalletData(
                balanceAmount = root.optDouble("balanceAmount", 0.0),
                balanceFormatted = root.optString("balanceFormatted", "0.00"),
                isLive = root.optBoolean("isLive", true),
                transactions = list
            )
        }.getOrNull()
    }

    fun saveCachedWallet(context: Context, wallet: InrWalletData) {
        cachedWallet = wallet
        cachedProfile = cachedProfile?.copy(inrWallet = wallet.balanceFormatted)
        prefs(context).edit().putString("cached_wallet_json", encodeWalletJson(wallet)).apply()
    }

    fun loadCachedWallet(context: Context): InrWalletData? {
        cachedWallet?.let { return it }
        val raw = prefs(context).getString("cached_wallet_json", null) ?: return null
        return decodeWalletJson(raw)?.also { cachedWallet = it }
    }

    fun clearSessionCache(context: Context) {
        bumpSessionEpoch()
        cancelPendingNetworkCalls()
        cachedProfile = null
        cachedWallet = null
        prefs(context).edit()
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .remove(KEY_AUTH_ID)
            .remove(KEY_AUTH_PASS)
            .remove("cached_profile_json")
            .remove("cached_wallet_json")
            .apply()
        syncCookiesToWebView(context, clearFirst = true)
    }
}

class SanatanamRepository(private val context: Context) {
    private val prefs: SharedPreferences = SanatanamNetworkClient.prefs(context)
    private val cookieJar: PersistentCookieJar = SanatanamNetworkClient.cookieJar(context)
    private val client: OkHttpClient = SanatanamNetworkClient.okHttpClient(context)

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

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

        // Preserve any existing active account before starting a fresh login session
        val hadActiveSession = SanatanamNetworkClient.isLoggedIn(context)
        if (hadActiveSession) {
            AccountVault.snapshotActiveSession(context)
        }
        val previousCookies = cookieJar.snapshotCookies()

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

        // Isolate live cookie jar so server creates a separate PHP session for this account
        cookieJar.clear()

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

                    if (ok) {
                        val userObj = parsed.optJSONObject("user")
                            ?: parsed.optJSONObject("data")
                            ?: parsed
                        val newProfile = parseProfileFromJson(userObj, cleanId)
                        val newCookies = cookieJar.snapshotCookies()
                        val saveResult = AccountVault.upsertAndActivate(
                            context = context,
                            profile = newProfile,
                            authIdentifier = cleanId,
                            authPassword = password,
                            cookies = newCookies
                        )
                        if (!saveResult.saved && saveResult.limitReached) {
                            cookieJar.replaceAll(previousCookies)
                            return@use ApiActionResult(
                                ok = false,
                                message = "एक बार में अधिकतम ${AccountVault.MAX_SAVED_ACCOUNTS} अकाउंट ही लॉगिन किए जा सकते हैं। कृपया पहले किसी एक अकाउंट से लॉगआउट करें।"
                            )
                        }
                        prefs.edit().putString("last_identifier", cleanId).apply()
                        SanatanamNetworkClient.preloadImages(
                            context,
                            newProfile.profilePhoto1x1,
                            newProfile.coverPhoto16x9
                        )
                        ApiActionResult(
                            ok = true,
                            message = msg.ifBlank { "Login successful" },
                            seedProfile = newProfile
                        )
                    } else {
                        if (hadActiveSession) {
                            cookieJar.replaceAll(previousCookies)
                        }
                        ApiActionResult(
                            ok = false,
                            message = msg.ifBlank { "Invalid credentials. Please try again." }
                        )
                    }
                } else {
                    if (hadActiveSession) {
                        cookieJar.replaceAll(previousCookies)
                    }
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
            if (hadActiveSession) {
                cookieJar.replaceAll(previousCookies)
            }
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

    fun getCachedProfile(): DashboardProfile? = SanatanamNetworkClient.loadCachedProfile(context)

    suspend fun fetchDashboard(
        fallbackIdentifier: String = getLastIdentifier(),
        expectedEpoch: Long = SanatanamNetworkClient.activeSessionEpoch.get(),
        expectedAccountKey: String = AccountVault.getActiveAccountKey(context)
    ): Result<DashboardProfile> =
        withContext(Dispatchers.IO) {
            fun isSessionStillValid(): Boolean {
                if (SanatanamNetworkClient.activeSessionEpoch.get() != expectedEpoch) return false
                val currentKey = AccountVault.getActiveAccountKey(context)
                return expectedAccountKey.isBlank() || currentKey.isBlank() ||
                    currentKey.equals(expectedAccountKey, ignoreCase = true)
            }

            if (!isSessionStillValid()) {
                return@withContext Result.failure(CancellationException("ACCOUNT_SWITCHED"))
            }

            val baseSeed = SanatanamNetworkClient.loadCachedProfile(context) ?: defaultSeedProfile(fallbackIdentifier)

            try {
                val mergedResult = coroutineScope {
                    val dashboardDeferred = async {
                        fun executeDashboardRequest(): DashboardProfile? {
                            if (!isSessionStillValid()) return null
                            val request = Request.Builder()
                                .url(PortalUrls.DASHBOARD)
                                .get()
                                .header("Accept", "application/json, text/html;q=0.9,*/*;q=0.8")
                                .build()
                            return client.newCall(request).execute().use { response ->
                                if (!isSessionStillValid()) return@use null
                                val finalPath = response.request.url.encodedPath
                                if (finalPath.contains("login.php", ignoreCase = true)) {
                                    return@use null
                                }
                                val rawBody = response.body?.string().orEmpty().trim()
                                val json = parseJsonSafe(rawBody)
                                when {
                                    json != null -> {
                                        val obj = json.optJSONObject("data")
                                            ?: json.optJSONObject("user")
                                            ?: json.optJSONObject("profile")
                                            ?: json
                                        parseProfileFromJson(obj, fallbackIdentifier, baseSeed).copy(isServerSynced = true)
                                    }
                                    rawBody.isNotBlank() && !isLoginHtmlPage(rawBody) -> {
                                        parseProfileFromHtml(rawBody, baseSeed).copy(isServerSynced = true)
                                    }
                                    isLoginHtmlPage(rawBody) -> null
                                    else -> baseSeed
                                }
                            }
                        }

                        runCatching {
                            val firstTry = executeDashboardRequest()
                            if (!isSessionStillValid()) throw CancellationException("ACCOUNT_SWITCHED")
                            if (firstTry != null) {
                                firstTry
                            } else if (SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                                if (!isSessionStillValid()) throw CancellationException("ACCOUNT_SWITCHED")
                                executeDashboardRequest() ?: baseSeed
                            } else {
                                baseSeed
                            }
                        }.getOrElse { ex ->
                            if (ex is CancellationException) throw ex
                            baseSeed
                        }
                    }

                    val walletDeferred = async {
                        if (!isSessionStillValid()) return@async null
                        InrWalletRepository(context).fetchWallet(
                            fallbackBalance = baseSeed.inrWallet,
                            expectedEpoch = expectedEpoch,
                            expectedAccountKey = expectedAccountKey
                        ).getOrNull()
                    }

                    val dashProfile = dashboardDeferred.await()
                    val liveWallet = walletDeferred.await()

                    if (!isSessionStillValid()) {
                        throw CancellationException("ACCOUNT_SWITCHED")
                    }

                    val merged = if (liveWallet != null) {
                        SanatanamNetworkClient.saveCachedWallet(context, liveWallet)
                        dashProfile.copy(inrWallet = liveWallet.balanceFormatted)
                    } else {
                        dashProfile
                    }

                    SanatanamNetworkClient.saveCachedProfile(context, merged)
                    SanatanamNetworkClient.preloadImages(
                        context,
                        merged.profilePhoto1x1,
                        merged.coverPhoto16x9,
                        merged.orgPhoto
                    )
                    merged
                }
                Result.success(mergedResult)
            } catch (ce: CancellationException) {
                Result.failure(ce)
            } catch (t: Throwable) {
                if (!isSessionStillValid()) {
                    Result.failure(CancellationException("ACCOUNT_SWITCHED"))
                } else {
                    Result.success(baseSeed)
                }
            }
        }

    suspend fun logout(): DashboardProfile? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(PortalUrls.LOGOUT).get().build()
            client.newCall(request).execute().close()
        }
        AccountVault.removeActiveAccountOnLogout(context)
    }

    private fun isLoginHtmlPage(html: String): Boolean {
        return html.contains("ajax=login", ignoreCase = true) &&
            !html.contains("avatarImageEl", ignoreCase = true) &&
            !html.contains("ref-card-photo", ignoreCase = true)
    }

    private fun parseJsonSafe(raw: String): JSONObject? {
        if (raw.isEmpty() || (!raw.startsWith("{") && !raw.contains("{"))) return null
        val startIdx = raw.indexOf('{')
        val endIdx = raw.lastIndexOf('}')
        if (startIdx < 0 || endIdx <= startIdx) return null
        return runCatching { JSONObject(raw.substring(startIdx, endIdx + 1)) }.getOrNull()
    }

    internal fun defaultSeedProfile(identifier: String): DashboardProfile {
        val clean = identifier.trim()
        val isIdentityLike = clean.uppercase().startsWith("SNMP-") || clean.uppercase().startsWith("SSS")
        val handle = clean.substringBefore("@")
            .replace(Regex("[^A-Za-z0-9_.-]"), "")
            .ifBlank { "sanatan_member" }
        val seedIdentity = if (isIdentityLike) clean.uppercase() else ""
        val refCode = seedIdentity.ifBlank { "SNMP-000000" }
        return DashboardProfile(
            identity = seedIdentity,
            email = if (clean.contains("@")) clean else "",
            naamHindi = "सनातन सदस्य",
            nameEnglish = handle.replaceFirstChar { it.uppercase() },
            username = handle,
            referralCodeUpper = refCode,
            referralLink = PortalUrls.buildReferralLink(refCode)
        )
    }

    internal fun parseProfileFromJson(
        obj: JSONObject,
        fallbackIdentifier: String,
        base: DashboardProfile = defaultSeedProfile(fallbackIdentifier)
    ): DashboardProfile {
        val identity = firstNonEmpty(
            obj.optString("identity"),
            obj.optString("sss_id"),
            obj.optString("member_id"),
            obj.optString("user_identity"),
            base.identity
        ).trim().uppercase()

        val email = firstNonEmpty(
            obj.optString("email"),
            obj.optString("user_email"),
            base.email
        )

        val username = firstNonEmpty(
            obj.optString("username"),
            obj.optString("user_name"),
            base.username
        ).removePrefix("@")

        val isSamitiUser = parseFlexibleBoolean(obj, "samiti_user") ||
            parseFlexibleBoolean(obj, "isSamitiUser") ||
            parseFlexibleBoolean(obj, "is_samiti_user") ||
            base.isSamitiUser

        val membershipStatus = firstNonEmpty(
            obj.optString("membership_status"),
            obj.optString("membershipStatus"),
            base.membershipStatus
        )

        val currentPlanCode = firstNonEmpty(
            obj.optString("current_plan_code"),
            obj.optString("currentPlanCode"),
            obj.optString("plan_code"),
            base.currentPlanCode
        )

        val explicitMembership = firstNonEmpty(
            obj.optString("membershipLabel"),
            obj.optString("membership_label"),
            obj.optString("membership_type"),
            obj.optString("plan_title"),
            obj.optString("sadasyata")
        )

        val resolvedMembershipLabel = firstNonEmpty(
            explicitMembership,
            if (isSamitiUser || membershipStatus.equals("active", ignoreCase = true)) "सनातन सदस्य" else "",
            base.membershipLabel,
            "सनातन सदस्य"
        )

        val resolvedSadasyata = firstNonEmpty(
            obj.optString("sadasyata"),
            obj.optString("membership_type"),
            obj.optString("plan_title"),
            obj.optString("membershipLabel"),
            obj.optString("membership_label"),
            obj.optString("membership"),
            resolvedMembershipLabel
        )

        val resolvedPadTitle = firstNonEmpty(
            obj.optString("padTitle"),
            obj.optString("pad_title"),
            obj.optString("pad"),
            obj.optString("designation"),
            base.padTitle,
            base.pad
        )

        val explicitRefCode = firstNonEmpty(
            obj.optString("referralCodeUpper"),
            obj.optString("referral_code"),
            obj.optString("ref_code"),
            obj.optString("refCode")
        )

        val refCode = firstNonEmpty(
            explicitRefCode,
            identity,
            base.referralCodeUpper.takeIf { it.isNotBlank() && it != "SNMP-000000" }.orEmpty(),
            "SNMP-000000"
        ).uppercase()

        val rawRefLink = firstNonEmpty(
            obj.optString("referralLink"),
            obj.optString("referral_link")
        )
        val refLink = if (rawRefLink.contains("sanatanam_user.php", ignoreCase = true)) {
            resolveUrl(rawRefLink, PortalUrls.buildReferralLink(refCode))
        } else {
            PortalUrls.buildReferralLink(refCode)
        }

        val rawProfilePhoto = firstNonEmpty(
            obj.optString("profile_photo_1_1"),
            obj.optString("profilePhoto1x1"),
            obj.optString("profile_photo"),
            obj.optString("profilePhoto"),
            obj.optString("avatar"),
            obj.optString("photo")
        )
        val rawCoverPhoto = firstNonEmpty(
            obj.optString("cover_photo_16_9"),
            obj.optString("coverPhoto16x9"),
            obj.optString("cover_photo"),
            obj.optString("coverPhoto"),
            obj.optString("cover")
        )
        val rawOrgPhoto = firstNonEmpty(
            obj.optString("orgPhoto"),
            obj.optString("org_photo"),
            obj.optString("orgLogo"),
            obj.optString("org_logo")
        )

        val badgeIconUrl = resolveUrl(obj.optString("badge_icon"), base.badgeIcon)

        val prefLangRaw = firstNonEmpty(
            obj.optString("preferred_language"),
            obj.optString("user_lang"),
            obj.optString("app_lang"),
            obj.optString("language"),
            obj.optString("lang"),
            base.preferredLanguage
        ).lowercase()
        val normalizedLang = when {
            prefLangRaw.startsWith("hi") -> "hi"
            prefLangRaw.startsWith("en") -> "en"
            else -> base.preferredLanguage
        }

        return base.copy(
            identity = identity,
            email = email,
            naamHindi = firstNonEmpty(obj.optString("naam_hindi"), obj.optString("name_hindi"), base.naamHindi),
            nameEnglish = firstNonEmpty(obj.optString("name_english"), obj.optString("full_name"), obj.optString("name"), base.nameEnglish),
            username = username,
            profilePhoto1x1 = resolveUrl(rawProfilePhoto, base.profilePhoto1x1.ifBlank { PortalUrls.FALLBACK_LOGO }),
            coverPhoto16x9 = resolveUrl(rawCoverPhoto, base.coverPhoto16x9.ifBlank { PortalUrls.FALLBACK_LOGO }),
            profileFrame = resolveUrl(obj.optString("profile_frame"), base.profileFrame),
            isSamitiUser = isSamitiUser,
            membershipStatus = membershipStatus,
            currentPlanCode = currentPlanCode,
            membershipLabel = resolvedMembershipLabel,
            sadasyata = resolvedSadasyata,
            padTitle = resolvedPadTitle,
            pad = resolvedPadTitle,
            bio = firstNonEmpty(obj.optString("bio"), obj.optString("about"), base.bio),
            tahsil = firstNonEmpty(obj.optString("tahsil"), obj.optString("tehsil"), base.tahsil),
            district = firstNonEmpty(obj.optString("district"), base.district),
            state = firstNonEmpty(obj.optString("state"), base.state),
            country = firstNonEmpty(obj.optString("country"), base.country),
            isVerified = parseFlexibleBoolean(obj, "verified") ||
                parseFlexibleBoolean(obj, "is_verified") ||
                badgeIconUrl.isNotBlank() ||
                base.isVerified,
            badgeIcon = badgeIconUrl,
            orgName = firstNonEmpty(obj.optString("orgName"), obj.optString("org_name"), base.orgName),
            orgTagline = firstNonEmpty(obj.optString("orgTagline"), obj.optString("org_tagline"), base.orgTagline),
            orgPhoto = resolveUrl(rawOrgPhoto, base.orgPhoto.ifBlank { PortalUrls.SAMITI_LOGO }),
            orgLink = resolveUrl(firstNonEmpty(obj.optString("orgLink"), obj.optString("org_link")), base.orgLink),
            inrWallet = firstNonEmpty(obj.optString("inrWallet"), obj.optString("inr_wallet"), obj.optString("inr_balance"), base.inrWallet),
            ptsWallet = firstNonEmpty(obj.optString("ptsWallet"), obj.optString("pts_wallet"), obj.optString("pts_balance"), obj.optString("points"), base.ptsWallet),
            referralCodeUpper = refCode,
            referralLink = refLink,
            preferredLanguage = normalizedLang,
            membershipExpiresAt = firstNonEmpty(
                obj.optString("membership_expires_at"),
                obj.optString("membershipExpiresAt"),
                obj.optString("membership_expiry"),
                obj.optString("plan_expires_at"),
                obj.optString("expires_at"),
                base.membershipExpiresAt
            ),
            granthalayShortcutEnabled = parseFlexibleBoolean(obj, "granthalay_shortcut_enabled") ||
                parseFlexibleBoolean(obj, "granthalayShortcutEnabled") ||
                base.granthalayShortcutEnabled
        )
    }

    internal fun parseProfileFromHtml(html: String, base: DashboardProfile): DashboardProfile {
        fun extractJsVar(vararg keys: String): String {
            for (key in keys) {
                val strPattern = Regex("""(?:["']?$key["']?\s*[:=]\s*["'])([^"']+)["']""", RegexOption.IGNORE_CASE)
                val match = strPattern.find(html)
                if (match != null && match.groupValues[1].isNotBlank()) {
                    return decodeHtmlEntities(match.groupValues[1].trim())
                }
            }
            return ""
        }

        fun extractJsBool(vararg keys: String): Boolean {
            for (key in keys) {
                val boolPattern = Regex("""["']?$key["']?\s*[:=]\s*(true|1|["']1["']|["']true["'])""", RegexOption.IGNORE_CASE)
                if (boolPattern.containsMatchIn(html)) return true
            }
            return false
        }

        val identity = firstNonEmpty(
            extractJsVar("identity", "sss_id", "member_id", "user_identity"),
            Regex("""\b(SNMP-[A-Z0-9_-]{3,24})\b""", RegexOption.IGNORE_CASE).find(html)?.groupValues?.getOrNull(1).orEmpty(),
            base.identity
        ).trim().uppercase()

        val email = firstNonEmpty(
            extractJsVar("email", "user_email"),
            base.email
        )

        val usernameMatch = Regex("""@([A-Za-z0-9_.-]{2,40})""").find(html)
        val extractedUsername = firstNonEmpty(
            extractJsVar("username", "user_name"),
            usernameMatch?.groupValues?.getOrNull(1).orEmpty(),
            base.username
        )

        val refCodeMatch = Regex("""REFERRAL\s*:\s*([A-Z0-9_-]{3,32})""", RegexOption.IGNORE_CASE).find(html)
        val refLinkMatch = Regex("""https?://shrisanatanam\.com/register/sanatanam_user\.php\?ref=[A-Za-z0-9_%-]+""").find(html)
        val orgLinkMatch = Regex("""https?://shrisanatanam\.com/sangam/profile/[A-Za-z0-9_/-]+""").find(html)

        val inrMatch = Regex("""₹\s*([0-9,]+(?:\.[0-9]{1,2})?)""").find(html)
        val ptsMatch = Regex("""([0-9,]+(?:\.[0-9]+)?)\s*Pts""", RegexOption.IGNORE_CASE).find(html)

        val sadasyataMatch = Regex("""सदस्यता\s*:\s*([^<\n\r|]{2,60})""").find(html)
        val padMatch = Regex("""पद\s*:\s*([^<\n\r|]{2,60})""").find(html)

        val coverPhoto = firstNonEmpty(
            extractJsVar("cover_photo_16_9", "coverPhoto16x9", "coverPhoto", "cover_photo"),
            extractImgByIdOrClass(html, "coverImageEl", "cover-photo", "profile-cover"),
            extractCssBgUrlByHint(html, "cover"),
            extractImgByHint(html, "cover"),
            base.coverPhoto16x9
        )

        val profilePhoto = firstNonEmpty(
            extractJsVar("profile_photo_1_1", "profilePhoto1x1", "profilePhoto", "profile_photo", "avatar", "avatarUrl"),
            extractImgByIdOrClass(html, "avatarImageEl", "ref-card-photo", "profile-avatar", "user-avatar"),
            extractImgByHint(html, "profile"),
            extractImgByHint(html, "avatar"),
            base.profilePhoto1x1
        )

        val profileFrame = firstNonEmpty(
            extractJsVar("profile_frame", "profileFrame"),
            extractImgByIdOrClass(html, "profileFrameEl", "profile-frame"),
            extractImgByHint(html, "frame"),
            base.profileFrame
        )

        val orgPhoto = firstNonEmpty(
            extractJsVar("orgPhoto", "org_photo", "orgLogo", "org_logo"),
            extractImgByIdOrClass(html, "orgPhotoEl", "org-photo", "samiti-logo"),
            extractImgByHint(html, "sanatansevasamiti"),
            base.orgPhoto
        )

        val isSamitiUser = extractJsBool("samiti_user", "isSamitiUser", "is_samiti_user") ||
            base.isSamitiUser ||
            html.contains("सनातन सदस्य")
        val membershipStatus = firstNonEmpty(
            extractJsVar("membership_status", "membershipStatus"),
            base.membershipStatus
        )
        val currentPlanCode = firstNonEmpty(
            extractJsVar("current_plan_code", "currentPlanCode", "plan_code"),
            base.currentPlanCode
        )

        val membershipLabelRaw = firstNonEmpty(
            extractJsVar("membershipLabel", "membership_label", "membership_type", "plan_title"),
            decodeHtmlEntities(sadasyataMatch?.groupValues?.getOrNull(1).orEmpty()),
            if (isSamitiUser || membershipStatus.equals("active", ignoreCase = true)) "सनातन सदस्य" else "",
            base.membershipLabel
        )
        val sadasyataRaw = firstNonEmpty(
            extractJsVar("sadasyata", "membership_type", "plan_title", "membershipLabel"),
            decodeHtmlEntities(sadasyataMatch?.groupValues?.getOrNull(1).orEmpty()),
            membershipLabelRaw,
            base.sadasyata
        )
        val padTitleRaw = firstNonEmpty(
            extractJsVar("padTitle", "pad_title", "pad", "designation"),
            decodeHtmlEntities(padMatch?.groupValues?.getOrNull(1).orEmpty()),
            base.padTitle,
            base.pad
        )

        val refCode = firstNonEmpty(
            extractJsVar("referralCodeUpper", "referral_code", "ref_code", "refCode"),
            refCodeMatch?.groupValues?.getOrNull(1).orEmpty(),
            identity,
            base.referralCodeUpper.takeIf { it.isNotBlank() && it != "SNMP-000000" }.orEmpty(),
            "SNMP-000000"
        ).uppercase()

        val refLinkJs = extractJsVar("referralLink", "referral_link")
        val refLink = when {
            refLinkJs.contains("sanatanam_user.php", ignoreCase = true) -> resolveUrl(refLinkJs, PortalUrls.buildReferralLink(refCode))
            refLinkMatch != null -> refLinkMatch.value
            else -> PortalUrls.buildReferralLink(refCode)
        }

        val naamHindi = firstNonEmpty(
            extractJsVar("naam_hindi", "naamHindi", "name_hindi"),
            extractHeadingName(html),
            base.naamHindi
        )

        val badgeIconUrl = resolveUrl(extractJsVar("badge_icon", "badgeIcon"), base.badgeIcon)

        return base.copy(
            identity = identity,
            email = email,
            naamHindi = naamHindi,
            nameEnglish = firstNonEmpty(extractJsVar("name_english", "nameEnglish", "full_name"), base.nameEnglish),
            username = extractedUsername,
            profilePhoto1x1 = resolveUrl(profilePhoto, PortalUrls.FALLBACK_LOGO),
            coverPhoto16x9 = resolveUrl(coverPhoto, PortalUrls.FALLBACK_LOGO),
            profileFrame = resolveUrl(profileFrame, ""),
            isSamitiUser = isSamitiUser,
            membershipStatus = membershipStatus,
            currentPlanCode = currentPlanCode,
            membershipLabel = membershipLabelRaw.ifBlank { "सनातन सदस्य" },
            sadasyata = sadasyataRaw.ifBlank { "सनातन सदस्य" },
            padTitle = padTitleRaw.ifBlank { "सदस्य" },
            pad = padTitleRaw.ifBlank { "सदस्य" },
            bio = decodeHtmlEntities(firstNonEmpty(extractJsVar("bio"), base.bio)),
            tahsil = decodeHtmlEntities(firstNonEmpty(extractJsVar("tahsil", "tehsil"), base.tahsil)),
            district = decodeHtmlEntities(firstNonEmpty(extractJsVar("district"), base.district)),
            state = decodeHtmlEntities(firstNonEmpty(extractJsVar("state"), base.state)),
            country = decodeHtmlEntities(firstNonEmpty(extractJsVar("country"), base.country)),
            isVerified = extractJsBool("verified", "is_verified") ||
                html.contains("verified-badge", ignoreCase = true) ||
                badgeIconUrl.isNotBlank() ||
                base.isVerified,
            badgeIcon = badgeIconUrl,
            orgName = decodeHtmlEntities(firstNonEmpty(extractJsVar("orgName", "org_name"), base.orgName)),
            orgTagline = decodeHtmlEntities(firstNonEmpty(extractJsVar("orgTagline", "org_tagline"), base.orgTagline)),
            orgPhoto = resolveUrl(orgPhoto, PortalUrls.SAMITI_LOGO),
            orgLink = resolveUrl(firstNonEmpty(extractJsVar("orgLink", "org_link"), orgLinkMatch?.value.orEmpty()), PortalUrls.SANGAM),
            inrWallet = firstNonEmpty(extractJsVar("inrWallet", "inr_wallet", "inr_balance"), inrMatch?.groupValues?.getOrNull(1).orEmpty(), base.inrWallet),
            ptsWallet = firstNonEmpty(extractJsVar("ptsWallet", "pts_wallet", "pts_balance"), ptsMatch?.groupValues?.getOrNull(1).orEmpty(), base.ptsWallet),
            referralCodeUpper = refCode,
            referralLink = refLink,
            membershipExpiresAt = firstNonEmpty(
                extractJsVar("membership_expires_at", "membershipExpiresAt", "membership_expiry", "plan_expires_at", "expires_at"),
                base.membershipExpiresAt
            ),
            granthalayShortcutEnabled = extractJsBool("granthalay_shortcut_enabled", "granthalayShortcutEnabled") ||
                base.granthalayShortcutEnabled
        )
    }

    private fun parseFlexibleBoolean(obj: JSONObject, key: String): Boolean {
        if (!obj.has(key)) return false
        val value = obj.opt(key)
        return when (value) {
            is Boolean -> value
            is Number -> value.toInt() != 0
            is String -> value.equals("true", ignoreCase = true) ||
                value == "1" ||
                value.equals("yes", ignoreCase = true) ||
                value.equals("active", ignoreCase = true)
            else -> false
        }
    }

    private fun extractImgByIdOrClass(html: String, vararg tokens: String): String {
        val imgTags = Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(html)
        for (tag in imgTags) {
            val rawTag = tag.value
            val matchesToken = tokens.any { token -> rawTag.contains(token, ignoreCase = true) }
            if (matchesToken) {
                val srcMatch = Regex("""(?:src|data-src)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(rawTag)
                val url = srcMatch?.groupValues?.getOrNull(1).orEmpty().trim()
                if (url.isNotEmpty() && !url.startsWith("data:", ignoreCase = true)) {
                    return decodeHtmlEntities(url)
                }
            }
        }
        return ""
    }

    private fun extractCssBgUrlByHint(html: String, hint: String): String {
        val pattern = Regex(
            """$hint[^>]*background(?:-image)?\s*:\s*[^;]*url\(["']?([^"')]+)["']?\)""",
            RegexOption.IGNORE_CASE
        )
        return decodeHtmlEntities(pattern.find(html)?.groupValues?.getOrNull(1).orEmpty().trim())
    }

    private fun extractImgByHint(html: String, hint: String): String {
        val pattern = Regex("""<img[^>]+(?:src|data-src)=["']([^"']*$hint[^"']*)["']""", RegexOption.IGNORE_CASE)
        return decodeHtmlEntities(pattern.find(html)?.groupValues?.getOrNull(1).orEmpty())
    }

    private fun extractHeadingName(html: String): String {
        val hPattern = Regex("""<h[1-3][^>]*class=["'][^"']*(?:name|title|user)[^"']*["'][^>]*>([^<]+)</h[1-3]>""", RegexOption.IGNORE_CASE)
        return decodeHtmlEntities(hPattern.find(html)?.groupValues?.getOrNull(1).orEmpty().trim())
    }

    internal fun resolveUrl(raw: String, fallback: String): String {
        val clean = raw.trim().replace("\\/", "/")
        if (clean.isEmpty() || clean.equals("null", ignoreCase = true)) return fallback
        return when {
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            clean.startsWith("//") -> "https:$clean"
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
            if (trimmed.isNotEmpty() && !trimmed.equals("null", ignoreCase = true)) return trimmed
        }
        return ""
    }
}
