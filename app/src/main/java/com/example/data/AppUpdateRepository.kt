package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Request
import org.json.JSONObject

object AppUpdateRepository {

    private const val PREFS_NAME = "sanatanam_app_update_prefs"
    private const val KEY_LATEST_CODE = "latest_version_code"
    private const val KEY_LATEST_NAME = "latest_version_name"
    private const val KEY_MIN_CODE = "min_version_code"
    private const val KEY_FORCE_UPDATE = "force_update"
    private const val KEY_UPDATE_URL = "update_url"
    private const val KEY_TITLE_HI = "title_hi"
    private const val KEY_TITLE_EN = "title_en"
    private const val KEY_MSG_HI = "message_hi"
    private const val KEY_MSG_EN = "message_en"
    private const val KEY_CHECKED_AT = "checked_at"
    private const val KEY_DISMISSED_OPTIONAL_CODE = "dismissed_optional_code"

    private val META_TAG_REGEX = Regex(
        """<meta[^>]+name=["']([^"']+)["'][^>]+content=["']([^"']*)["'][^>]*>|<meta[^>]+content=["']([^"']*)["'][^>]+name=["']([^"']+)["'][^>]*>""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Checks live server update policy:
     * 1. https://shrisanatanam.com/app/version.json?t=...
     * 2. https://shrisanatanam.com/app?check_update=1&t=... (supports JSON or HTML meta tags)
     * Falls back to cached Force Update lock so offline mode cannot bypass a mandatory block.
     */
    suspend fun checkForUpdate(
        context: Context,
        currentVersionCode: Int,
        currentVersionName: String
    ): AppUpdateStatus = withContext(Dispatchers.IO) {
        val ts = System.currentTimeMillis()
        val candidates = listOf(
            "${PortalUrls.APP_VERSION_JSON}?t=$ts",
            "${PortalUrls.APP_DOWNLOAD}?check_update=1&t=$ts"
        )

        var fetchedConfig: AppUpdateConfig? = null
        val client = SanatanamNetworkClient.okHttpClient(context)

        for (url in candidates) {
            val attempt = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .header("Cache-Control", "no-cache, no-store, must-revalidate")
                    .header("Pragma", "no-cache")
                    .header("Accept", "application/json, text/html;q=0.8, */*;q=0.5")
                    .get()
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string().orEmpty().trim()
                    if (body.isBlank()) return@use null
                    parseUpdateConfig(body, checkedAtMillis = ts)
                }
            }.getOrNull()

            if (attempt != null && (attempt.latestVersionCode > 0 || attempt.minVersionCode > 0)) {
                fetchedConfig = attempt
                break
            }
        }

        if (fetchedConfig != null) {
            saveCachedConfig(context, fetchedConfig)
            return@withContext evaluateUpdateStatus(
                config = fetchedConfig,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName
            )
        }

        // Offline / unreachable fallback: keep enforcing any previously required force update
        val cached = loadCachedConfig(context)
        if (cached != null) {
            val cachedStatus = evaluateUpdateStatus(
                config = cached,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName
            )
            if (cachedStatus is AppUpdateStatus.ForceUpdateRequired) {
                return@withContext cachedStatus
            }
        }

        AppUpdateStatus.UpToDate
    }

    /**
     * Pure testable version comparison.
     */
    fun evaluateUpdateStatus(
        config: AppUpdateConfig,
        currentVersionCode: Int,
        currentVersionName: String
    ): AppUpdateStatus {
        val belowMin = config.minVersionCode > 0 && currentVersionCode < config.minVersionCode
        val belowLatest = config.latestVersionCode > 0 && currentVersionCode < config.latestVersionCode
        val mustForce = belowMin || (config.forceUpdate && belowLatest)

        return when {
            mustForce -> AppUpdateStatus.ForceUpdateRequired(
                config = config,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName
            )
            belowLatest -> AppUpdateStatus.OptionalUpdate(
                config = config,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName
            )
            else -> AppUpdateStatus.UpToDate
        }
    }

    /**
     * Pure testable parser accepting either JSON payload or HTML <meta name="sanatanam-*"> tags.
     */
    fun parseUpdateConfig(
        rawBody: String,
        checkedAtMillis: Long = System.currentTimeMillis()
    ): AppUpdateConfig? {
        val trimmed = rawBody.trim().removePrefix("\uFEFF")
        if (trimmed.isBlank()) return null

        if (trimmed.startsWith("{")) {
            return parseUpdateJson(trimmed, checkedAtMillis)
        }

        // Fallback: if PHP page wraps JSON or emits meta tags
        val metaMap = mutableMapOf<String, String>()
        META_TAG_REGEX.findAll(trimmed).forEach { match ->
            val name = match.groupValues[1].ifBlank { match.groupValues[4] }.trim().lowercase()
            val content = match.groupValues[2].ifBlank { match.groupValues[3] }.trim()
            if (name.startsWith("sanatanam-")) {
                metaMap[name] = content
            }
        }
        if (metaMap.isNotEmpty()) {
            val latestCode = metaMap["sanatanam-latest-version"]?.toIntOrNull() ?: 0
            val minCode = metaMap["sanatanam-min-version"]?.toIntOrNull() ?: 0
            if (latestCode <= 0 && minCode <= 0) return null
            val force = metaMap["sanatanam-force-update"].equals("true", ignoreCase = true) ||
                metaMap["sanatanam-force-update"] == "1"
            val url = sanitizeUpdateUrl(metaMap["sanatanam-update-url"].orEmpty())
            return AppUpdateConfig(
                latestVersionCode = latestCode.coerceAtLeast(minCode),
                latestVersionName = metaMap["sanatanam-latest-version-name"].orEmpty(),
                minVersionCode = minCode,
                forceUpdate = force,
                updateUrl = url,
                titleHi = metaMap["sanatanam-update-title-hi"].orEmpty(),
                titleEn = metaMap["sanatanam-update-title-en"].orEmpty(),
                messageHi = metaMap["sanatanam-update-message-hi"]
                    ?: metaMap["sanatanam-update-message"].orEmpty(),
                messageEn = metaMap["sanatanam-update-message-en"].orEmpty(),
                checkedAtMillis = checkedAtMillis
            )
        }

        // Try extracting embedded JSON object only if it looks like our version payload
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start >= 0 && end > start) {
            val candidate = trimmed.substring(start, end + 1)
            if (candidate.contains("version_code", ignoreCase = true) ||
                candidate.contains("versionCode", ignoreCase = true)
            ) {
                return parseUpdateJson(candidate, checkedAtMillis)
            }
        }
        return null
    }

    fun parseUpdateJson(
        rawJson: String,
        checkedAtMillis: Long = System.currentTimeMillis()
    ): AppUpdateConfig? {
        return runCatching {
            val obj = JSONObject(rawJson)
            val latestCode = obj.optInt(
                "latest_version_code",
                obj.optInt("latestVersionCode", obj.optInt("version_code", 0))
            )
            val minCode = obj.optInt(
                "min_version_code",
                obj.optInt("minVersionCode", 0)
            )
            if (latestCode <= 0 && minCode <= 0) return@runCatching null

            val latestName = obj.optString(
                "latest_version_name",
                obj.optString("latestVersionName", obj.optString("version_name", ""))
            ).trim()
            val force = obj.optBoolean(
                "force_update",
                obj.optBoolean("forceUpdate", false)
            )
            val rawUrl = obj.optString(
                "update_url",
                obj.optString("updateUrl", PortalUrls.APP_DOWNLOAD)
            )
            val msgFallback = obj.optString("message", "").trim()
            val titleFallback = obj.optString("title", "").trim()

            AppUpdateConfig(
                latestVersionCode = latestCode.coerceAtLeast(minCode),
                latestVersionName = latestName,
                minVersionCode = minCode,
                forceUpdate = force,
                updateUrl = sanitizeUpdateUrl(rawUrl),
                titleHi = obj.optString("title_hi", obj.optString("titleHi", titleFallback)).trim(),
                titleEn = obj.optString("title_en", obj.optString("titleEn", titleFallback)).trim(),
                messageHi = obj.optString("message_hi", obj.optString("messageHi", msgFallback)).trim(),
                messageEn = obj.optString("message_en", obj.optString("messageEn", msgFallback)).trim(),
                checkedAtMillis = checkedAtMillis
            )
        }.getOrNull()
    }

    /**
     * Strictly allows only http(s) URLs; defaults safely to https://shrisanatanam.com/app.
     */
    fun sanitizeUpdateUrl(rawUrl: String): String {
        val clean = rawUrl.trim().replace("\\/", "/")
        if (clean.startsWith("https://", ignoreCase = true) ||
            clean.startsWith("http://", ignoreCase = true)
        ) {
            return clean
        }
        return PortalUrls.APP_DOWNLOAD
    }

    fun openUpdatePage(context: Context, updateUrl: String) {
        val safeUrl = sanitizeUpdateUrl(updateUrl)
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun saveCachedConfig(context: Context, config: AppUpdateConfig) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_LATEST_CODE, config.latestVersionCode)
            .putString(KEY_LATEST_NAME, config.latestVersionName)
            .putInt(KEY_MIN_CODE, config.minVersionCode)
            .putBoolean(KEY_FORCE_UPDATE, config.forceUpdate)
            .putString(KEY_UPDATE_URL, config.updateUrl)
            .putString(KEY_TITLE_HI, config.titleHi)
            .putString(KEY_TITLE_EN, config.titleEn)
            .putString(KEY_MSG_HI, config.messageHi)
            .putString(KEY_MSG_EN, config.messageEn)
            .putLong(KEY_CHECKED_AT, config.checkedAtMillis)
            .apply()
    }

    fun loadCachedConfig(context: Context): AppUpdateConfig? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val latest = prefs.getInt(KEY_LATEST_CODE, 0)
        val min = prefs.getInt(KEY_MIN_CODE, 0)
        if (latest <= 0 && min <= 0) return null
        return AppUpdateConfig(
            latestVersionCode = latest,
            latestVersionName = prefs.getString(KEY_LATEST_NAME, "").orEmpty(),
            minVersionCode = min,
            forceUpdate = prefs.getBoolean(KEY_FORCE_UPDATE, false),
            updateUrl = sanitizeUpdateUrl(prefs.getString(KEY_UPDATE_URL, PortalUrls.APP_DOWNLOAD).orEmpty()),
            titleHi = prefs.getString(KEY_TITLE_HI, "").orEmpty(),
            titleEn = prefs.getString(KEY_TITLE_EN, "").orEmpty(),
            messageHi = prefs.getString(KEY_MSG_HI, "").orEmpty(),
            messageEn = prefs.getString(KEY_MSG_EN, "").orEmpty(),
            checkedAtMillis = prefs.getLong(KEY_CHECKED_AT, 0L)
        )
    }

    fun dismissOptionalUpdateForVersion(context: Context, latestVersionCode: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_DISMISSED_OPTIONAL_CODE, latestVersionCode).apply()
    }

    fun isOptionalUpdateDismissed(context: Context, latestVersionCode: Int): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_DISMISSED_OPTIONAL_CODE, -1) == latestVersionCode
    }
}
