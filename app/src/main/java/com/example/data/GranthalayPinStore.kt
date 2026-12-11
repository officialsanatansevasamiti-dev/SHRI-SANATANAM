package com.example.data

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.ShortcutManagerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

data class PinnedBookEntry(
    val stableId: String,
    val bookId: Int = 0,
    val slug: String = "",
    val bookCode: String = "",
    val title: String,
    val coverUrl: String = "",
    val bookUrl: String,
    val readUrl: String = "",
    val authorName: String = "",
    val priceText: String = "",
    val isFree: Boolean = false,
    val isPurchased: Boolean = false,
    val openReaderDirectly: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val shortcutId: String
        get() = GranthalayPinStore.shortcutIdFor(stableId)

    val canonicalWebUrl: String
        get() = GranthalayPinStore.canonicalWebBookUrl(this)

    fun toJson(): JSONObject = JSONObject().apply {
        put("stableId", stableId)
        put("bookId", bookId)
        put("slug", slug)
        put("bookCode", bookCode)
        put("title", title)
        put("coverUrl", coverUrl)
        put("bookUrl", bookUrl)
        put("readUrl", readUrl)
        put("authorName", authorName)
        put("priceText", priceText)
        put("isFree", isFree)
        put("isPurchased", isPurchased)
        put("openReaderDirectly", openReaderDirectly)
        put("updatedAtMs", updatedAtMs)
    }

    companion object {
        fun fromJson(obj: JSONObject): PinnedBookEntry? {
            val title = obj.optString("title", "").trim()
            val bookUrl = obj.optString("bookUrl", "").trim()
            val stableId = obj.optString("stableId", "").trim()
            if (title.isBlank() || bookUrl.isBlank() || stableId.isBlank()) return null
            return PinnedBookEntry(
                stableId = stableId,
                bookId = obj.optInt("bookId", 0),
                slug = obj.optString("slug", "").trim(),
                bookCode = obj.optString("bookCode", "").trim(),
                title = title,
                coverUrl = obj.optString("coverUrl", "").trim(),
                bookUrl = bookUrl,
                readUrl = obj.optString("readUrl", "").trim(),
                authorName = obj.optString("authorName", "").trim(),
                priceText = obj.optString("priceText", "").trim(),
                isFree = obj.optBoolean("isFree", false),
                isPurchased = obj.optBoolean("isPurchased", false),
                openReaderDirectly = obj.optBoolean("openReaderDirectly", false),
                updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
            )
        }
    }
}

data class BookPinLaunchTarget(
    val url: String,
    val fallbackTitle: String = "",
    val fallbackCover: String = "",
    val openReaderDirectly: Boolean = false
)

data class MetadataSyncResult(
    val shortcutNeedsRefresh: Boolean = false,
    val affectedWidgetIds: List<Int> = emptyList()
)

object GranthalayPinStore {
    private const val PREFS_NAME = "sanatanam_granthalay_pins_v1"
    private const val KEY_SHORTCUTS = "pinned_shortcuts_json"
    private const val KEY_WIDGETS = "widget_bindings_json"
    private const val KEY_PENDING_WIDGET_PIN = "pending_widget_pin_json"

    const val SHORTCUT_ID_PREFIX = "sanatanam_book_"
    const val SHORTCUT_ID_SANATANAM_APP = "sanatanam_personalized_app"
    const val SHORTCUT_ID_GRANTHALAY_APP = "sanatanam_granthalay_app"
    const val ACTION_OPEN_BOOK_FROM_PIN = "com.example.action.OPEN_BOOK_FROM_PIN"
    const val ACTION_OPEN_SANATANAM_APP_FROM_PIN = "com.example.action.OPEN_SANATANAM_APP_FROM_PIN"
    const val ACTION_OPEN_GRANTHALAY_FROM_PIN = "com.example.action.OPEN_GRANTHALAY_FROM_PIN"
    const val EXTRA_BOOK_STABLE_ID = "extra_book_stable_id"
    const val EXTRA_BOOK_ID = "extra_book_id"
    const val EXTRA_BOOK_SLUG = "extra_book_slug"
    const val EXTRA_BOOK_URL = "extra_book_url"
    const val EXTRA_BOOK_READ_URL = "extra_book_read_url"
    const val EXTRA_BOOK_TITLE = "extra_book_title"
    const val EXTRA_BOOK_COVER = "extra_book_cover"
    const val EXTRA_OPEN_DIRECT_READER = "extra_open_direct_reader"

    private val NON_ALNUM_REGEX = Regex("[^a-z0-9_]+")

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun extractSlugFromUrl(url: String): String {
        val clean = url.trim()
        if (clean.isEmpty()) return ""
        val querySlug = Regex("[?&]slug=([^&#]+)", RegexOption.IGNORE_CASE)
            .find(clean)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            .orEmpty()
        if (querySlug.isNotBlank()) return querySlug

        val noQuery = clean.substringBefore("?").substringBefore("#").trimEnd('/')
        val idx = noQuery.indexOf("/granthalay/", ignoreCase = true)
        if (idx >= 0) {
            var tail = noQuery.substring(idx + "/granthalay/".length).trim('/')
            if (tail.endsWith("/read", ignoreCase = true)) {
                tail = tail.removeSuffix("/read").removeSuffix("/READ").trim('/')
            }
            if (tail.isNotBlank() &&
                !tail.endsWith(".php", ignoreCase = true) &&
                tail.lowercase(Locale.ROOT) !in setOf(
                    "books", "ebooks", "my-books", "history", "search", "about", "scan-search", "index"
                ) &&
                !tail.contains("/")
            ) {
                return tail
            }
        }
        return ""
    }

    fun stableBookId(bookId: Int = 0, slug: String = "", bookUrl: String = ""): String {
        val resolvedSlug = slug.trim().ifBlank { extractSlugFromUrl(bookUrl) }
        val normalizedSlug = resolvedSlug.lowercase(Locale.ROOT)
            .replace("-", "_")
            .replace(NON_ALNUM_REGEX, "_")
            .trim('_')
        if (normalizedSlug.isNotBlank()) {
            return "s_$normalizedSlug"
        }
        if (bookId > 0) {
            return "id_$bookId"
        }
        val normalizedUrl = GranthalayParsers.resolveGranthalayPageUrl(bookUrl)
            .ifBlank { bookUrl.trim() }
            .substringBefore("#")
            .trimEnd('/')
            .removeSuffix("/read")
            .lowercase(Locale.ROOT)
        return "u_${normalizedUrl.hashCode().toUInt().toString(16)}"
    }

    fun shortcutIdFor(stableId: String): String = "$SHORTCUT_ID_PREFIX$stableId"

    fun entryFromDetail(
        detail: GranthalayBookDetail,
        openReaderDirectly: Boolean = false
    ): PinnedBookEntry {
        val resolvedBookUrl = GranthalayParsers.resolveGranthalayPageUrl(detail.bookUrl)
            .ifBlank { detail.bookUrl.trim() }
        val slug = detail.slug.trim().ifBlank { extractSlugFromUrl(resolvedBookUrl) }
        val resolvedReadUrl = GranthalayParsers.resolveGranthalayPageUrl(detail.readActionUrl)
            .ifBlank {
                if (slug.isNotBlank()) "${PortalUrls.GRANTHALAY_INDEX}$slug/read" else ""
            }
        val resolvedCover = GranthalayParsers.resolveGranthalayMediaUrl(detail.coverUrl)
            .ifBlank { PortalUrls.FALLBACK_LOGO }
        val priceLabel = when {
            detail.isFree -> "निःशुल्क"
            detail.isPurchased -> "खरीदी गई"
            detail.priceLabel.isNotBlank() -> detail.priceLabel
            detail.priceNum > 0.0 -> "₹${GranthalayParsers.formatCleanAmount(detail.priceNum)}"
            else -> ""
        }
        return PinnedBookEntry(
            stableId = stableBookId(detail.bookId, slug, resolvedBookUrl),
            bookId = detail.bookId,
            slug = slug,
            bookCode = detail.bookCode,
            title = detail.title.trim().ifBlank { "सनातन ग्रंथ" },
            coverUrl = resolvedCover,
            bookUrl = resolvedBookUrl,
            readUrl = resolvedReadUrl,
            authorName = detail.authorName.trim(),
            priceText = priceLabel,
            isFree = detail.isFree,
            isPurchased = detail.isPurchased,
            openReaderDirectly = openReaderDirectly
        )
    }

    fun entryFromBook(
        book: GranthalayBook,
        openReaderDirectly: Boolean = false
    ): PinnedBookEntry {
        val resolvedBookUrl = GranthalayParsers.resolveGranthalayPageUrl(book.detailUrl.ifBlank { book.bookUrl })
            .ifBlank { book.bookUrl.trim() }
        val slug = book.slug.trim().ifBlank { extractSlugFromUrl(resolvedBookUrl) }
        val resolvedReadUrl = GranthalayParsers.resolveGranthalayPageUrl(book.readUrl)
            .ifBlank {
                if (slug.isNotBlank()) "${PortalUrls.GRANTHALAY_INDEX}$slug/read" else ""
            }
        val resolvedCover = GranthalayParsers.resolveGranthalayMediaUrl(book.coverUrl)
            .ifBlank { PortalUrls.FALLBACK_LOGO }
        return PinnedBookEntry(
            stableId = stableBookId(book.id, slug, resolvedBookUrl),
            bookId = book.id,
            slug = slug,
            bookCode = book.bookCode,
            title = book.title.trim().ifBlank { "सनातन ग्रंथ" },
            coverUrl = resolvedCover,
            bookUrl = resolvedBookUrl,
            readUrl = resolvedReadUrl,
            authorName = book.authorName.trim(),
            priceText = book.priceText.trim(),
            isFree = book.isFree,
            isPurchased = book.isPurchased,
            openReaderDirectly = openReaderDirectly
        )
    }

    fun canonicalWebBookUrl(entry: PinnedBookEntry): String {
        val slug = entry.slug.trim().ifBlank { extractSlugFromUrl(entry.bookUrl) }
        return if (slug.isNotBlank()) {
            val cleanSlug = URLEncoder.encode(slug, "UTF-8").replace("+", "%20")
            "${PortalUrls.GRANTHALAY_INDEX}$cleanSlug"
        } else {
            GranthalayParsers.resolveGranthalayPageUrl(entry.bookUrl)
                .ifBlank { PortalUrls.GRANTHALAY_INDEX }
        }
    }

    fun buildDeepLinkUri(entry: PinnedBookEntry, openReader: Boolean = entry.openReaderDirectly): Uri {
        val builder = Uri.Builder()
            .scheme("sanatanam")
            .authority("granthalay")
            .appendPath("book")
        if (entry.slug.isNotBlank()) builder.appendQueryParameter("slug", entry.slug)
        if (entry.bookId > 0) builder.appendQueryParameter("book_id", entry.bookId.toString())
        if (entry.bookUrl.isNotBlank()) builder.appendQueryParameter("url", entry.bookUrl)
        if (openReader && entry.readUrl.isNotBlank()) {
            builder.appendQueryParameter("read_url", entry.readUrl)
            builder.appendQueryParameter("open_reader", "1")
        }
        return builder.build()
    }

    fun buildLaunchBookIntent(
        context: Context,
        entry: PinnedBookEntry,
        openReader: Boolean = entry.openReaderDirectly
    ): Intent {
        val deepLinkUri = buildDeepLinkUri(entry, openReader = openReader)
        return Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
            setClassName(context.packageName, "com.example.MainActivity")
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(EXTRA_BOOK_STABLE_ID, entry.stableId)
            putExtra(EXTRA_BOOK_ID, entry.bookId)
            putExtra(EXTRA_BOOK_SLUG, entry.slug)
            putExtra(EXTRA_BOOK_URL, entry.bookUrl)
            putExtra(EXTRA_BOOK_READ_URL, entry.readUrl)
            putExtra(EXTRA_BOOK_TITLE, entry.title)
            putExtra(EXTRA_BOOK_COVER, entry.coverUrl)
            putExtra(EXTRA_OPEN_DIRECT_READER, openReader)
        }
    }

    fun buildLaunchSanatanamAppIntent(context: Context): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse("sanatanam://app/home")).apply {
            setClassName(context.packageName, "com.example.MainActivity")
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            action = ACTION_OPEN_SANATANAM_APP_FROM_PIN
        }
    }

    fun buildLaunchGranthalayAppIntent(context: Context): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse("sanatanam://granthalay/dashboard")).apply {
            setClassName(context.packageName, "com.example.MainActivity")
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            action = ACTION_OPEN_GRANTHALAY_FROM_PIN
        }
    }

    fun extractAppHomeDeepLink(intent: Intent?): Boolean {
        if (intent == null) return false
        if (intent.action == ACTION_OPEN_SANATANAM_APP_FROM_PIN) return true
        val uri = intent.data ?: return false
        return uri.scheme.equals("sanatanam", ignoreCase = true) &&
            uri.host.equals("app", ignoreCase = true)
    }

    fun extractBookTargetFromIntent(intent: Intent?): BookPinLaunchTarget? {
        if (intent == null) return null
        if (intent.action == ACTION_OPEN_GRANTHALAY_FROM_PIN) {
            return BookPinLaunchTarget(
                url = PortalUrls.GRANTHALAY_DASHBOARD,
                fallbackTitle = "SANATANAM Granthalay"
            )
        }
        val extraBookUrl = intent.getStringExtra(EXTRA_BOOK_URL)?.trim().orEmpty()
        val extraReadUrl = intent.getStringExtra(EXTRA_BOOK_READ_URL)?.trim().orEmpty()
        val extraTitle = intent.getStringExtra(EXTRA_BOOK_TITLE)?.trim().orEmpty()
        val extraCover = intent.getStringExtra(EXTRA_BOOK_COVER)?.trim().orEmpty()
        val extraSlug = intent.getStringExtra(EXTRA_BOOK_SLUG)?.trim().orEmpty()
        val extraBookId = intent.getIntExtra(EXTRA_BOOK_ID, 0)
        val openReader = intent.getBooleanExtra(EXTRA_OPEN_DIRECT_READER, false)

        val uri = intent.data
        if (uri != null) {
            val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
            val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
            if (scheme == "sanatanam" && host == "granthalay") {
                val pathClean = uri.path.orEmpty().trim('/').lowercase(Locale.ROOT)
                if (pathClean == "dashboard" && extraBookUrl.isBlank() && extraSlug.isBlank() && extraBookId <= 0) {
                    return BookPinLaunchTarget(
                        url = PortalUrls.GRANTHALAY_DASHBOARD,
                        fallbackTitle = "SANATANAM Granthalay"
                    )
                }
                val qUrl = uri.getQueryParameter("url")?.trim().orEmpty()
                val qReadUrl = uri.getQueryParameter("read_url")?.trim().orEmpty()
                val qSlug = uri.getQueryParameter("slug")?.trim().orEmpty()
                val qId = uri.getQueryParameter("book_id")?.trim()?.toIntOrNull() ?: 0
                val qOpenReader = uri.getQueryParameter("open_reader") == "1" || openReader

                val detailUrl = when {
                    extraBookUrl.isNotBlank() -> GranthalayParsers.resolveGranthalayPageUrl(extraBookUrl)
                    qUrl.isNotBlank() -> GranthalayParsers.resolveGranthalayPageUrl(qUrl)
                    qSlug.isNotBlank() -> "${PortalUrls.GRANTHALAY_INDEX}$qSlug"
                    extraSlug.isNotBlank() -> "${PortalUrls.GRANTHALAY_INDEX}$extraSlug"
                    qId > 0 -> "${PortalUrls.GRANTHALAY_INDEX}book.php?id=$qId"
                    extraBookId > 0 -> "${PortalUrls.GRANTHALAY_INDEX}book.php?id=$extraBookId"
                    else -> PortalUrls.GRANTHALAY_INDEX
                }
                val resolvedRead = (extraReadUrl.ifBlank { qReadUrl })
                    .let { GranthalayParsers.resolveGranthalayPageUrl(it) }
                val finalUrl = if (qOpenReader && resolvedRead.isNotBlank()) resolvedRead else detailUrl
                return BookPinLaunchTarget(
                    url = finalUrl,
                    fallbackTitle = extraTitle,
                    fallbackCover = extraCover,
                    openReaderDirectly = qOpenReader
                )
            }

            if ((scheme == "https" || scheme == "http") &&
                host.endsWith("shrisanatanam.com") &&
                (uri.encodedPath?.startsWith("/granthalay") == true)
            ) {
                val resolved = GranthalayParsers.resolveGranthalayPageUrl(uri.toString())
                if (resolved.isNotBlank()) {
                    return BookPinLaunchTarget(
                        url = resolved,
                        fallbackTitle = extraTitle,
                        fallbackCover = extraCover,
                        openReaderDirectly = resolved.trimEnd('/').endsWith("/read", ignoreCase = true)
                    )
                }
            }
        }

        if (extraBookUrl.isNotBlank() || extraSlug.isNotBlank() || extraBookId > 0) {
            val detailUrl = when {
                extraBookUrl.isNotBlank() -> GranthalayParsers.resolveGranthalayPageUrl(extraBookUrl)
                extraSlug.isNotBlank() -> "${PortalUrls.GRANTHALAY_INDEX}$extraSlug"
                else -> "${PortalUrls.GRANTHALAY_INDEX}book.php?id=$extraBookId"
            }
            val resolvedRead = GranthalayParsers.resolveGranthalayPageUrl(extraReadUrl)
            val finalUrl = if (openReader && resolvedRead.isNotBlank()) resolvedRead else detailUrl
            return BookPinLaunchTarget(
                url = finalUrl,
                fallbackTitle = extraTitle,
                fallbackCover = extraCover,
                openReaderDirectly = openReader
            )
        }
        return null
    }

    // ---- Shortcut Storage ----

    @Synchronized
    fun getPinnedShortcutRecords(context: Context): List<PinnedBookEntry> {
        val raw = prefs(context).getString(KEY_SHORTCUTS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { PinnedBookEntry.fromJson(it)?.let(::add) }
                }
            }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun savePinnedShortcutRecord(context: Context, entry: PinnedBookEntry) {
        val list = getPinnedShortcutRecords(context)
            .filterNot { it.stableId == entry.stableId }
            .toMutableList()
        list.add(0, entry.copy(updatedAtMs = System.currentTimeMillis()))
        val arr = JSONArray().apply { list.forEach { put(it.toJson()) } }
        prefs(context).edit().putString(KEY_SHORTCUTS, arr.toString()).apply()
    }

    @Synchronized
    fun removePinnedShortcutRecord(context: Context, stableId: String) {
        val list = getPinnedShortcutRecords(context).filterNot { it.stableId == stableId }
        val arr = JSONArray().apply { list.forEach { put(it.toJson()) } }
        prefs(context).edit().putString(KEY_SHORTCUTS, arr.toString()).apply()
    }

    fun getLiveLauncherPinnedShortcutIds(context: Context): Set<String>? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                ShortcutManagerCompat.getShortcuts(
                    context,
                    ShortcutManagerCompat.FLAG_MATCH_PINNED
                ).map { it.id }.toSet()
            }.getOrNull()
        } else {
            null
        }
    }

    fun isShortcutPinned(context: Context, stableId: String): Boolean {
        val targetId = shortcutIdFor(stableId)
        val liveIds = getLiveLauncherPinnedShortcutIds(context)
        if (liveIds != null && liveIds.contains(targetId)) {
            return true
        }
        // Fallback for pre-Oreo or when launcher reports pinned shortcuts only after user accepts prompt:
        // If liveIds is non-null on API 26+, check if we have a record only when liveIds is empty/unreliable?
        // Actually on API 26+, ShortcutManager.getPinnedShortcuts() returns all currently active pinned shortcuts
        // across the default launcher (unless disabled/removed). Wait: in unit tests / some launchers, checking
        // both liveIds (if non-empty) OR local record keeps state consistent when removed via in-app manager or launcher.
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && liveIds != null) {
            liveIds.contains(targetId)
        } else {
            getPinnedShortcutRecords(context).any { it.stableId == stableId }
        }
    }

    fun isSanatanamAppShortcutPinned(context: Context): Boolean {
        val liveIds = getLiveLauncherPinnedShortcutIds(context)
        return liveIds?.contains(SHORTCUT_ID_SANATANAM_APP) == true
    }

    private fun legacyBrandingPrefs(context: Context) =
        context.applicationContext.getSharedPreferences("sanatanam_personalized_branding_v1", Context.MODE_PRIVATE)

    fun hasRespondedToGranthalayPrompt(context: Context): Boolean {
        val p = prefs(context)
        if (p.contains("granthalay_first_prompt_done")) {
            return p.getBoolean("granthalay_first_prompt_done", false)
        }
        return legacyBrandingPrefs(context).getBoolean("granthalay_first_prompt_done", false)
    }

    fun markGranthalayPromptResponded(context: Context, accepted: Boolean) {
        prefs(context).edit()
            .putBoolean("granthalay_first_prompt_done", true)
            .putBoolean("granthalay_first_prompt_accepted", accepted)
            .apply()
    }

    fun isGranthalayShortcutMarkedAdded(context: Context): Boolean {
        val p = prefs(context)
        if (p.contains("granthalay_shortcut_added")) {
            return p.getBoolean("granthalay_shortcut_added", false)
        }
        return legacyBrandingPrefs(context).getBoolean("granthalay_shortcut_added", false)
    }

    fun setGranthalayShortcutAdded(context: Context, added: Boolean) {
        prefs(context).edit().putBoolean("granthalay_shortcut_added", added).apply()
    }

    fun isGranthalayAppShortcutPinned(context: Context): Boolean {
        val liveIds = getLiveLauncherPinnedShortcutIds(context)
        if (liveIds != null && liveIds.contains(SHORTCUT_ID_GRANTHALAY_APP)) return true
        return isGranthalayShortcutMarkedAdded(context)
    }

    // ---- Widget Bindings (AppWidgetId -> PinnedBookEntry) ----

    @Synchronized
    fun bindWidget(context: Context, appWidgetId: Int, entry: PinnedBookEntry) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val map = getAllWidgetBindings(context).toMutableMap()
        map[appWidgetId] = entry.copy(updatedAtMs = System.currentTimeMillis())
        saveWidgetMapLocked(context, map)
    }

    @Synchronized
    fun getWidgetBinding(context: Context, appWidgetId: Int): PinnedBookEntry? {
        return getAllWidgetBindings(context)[appWidgetId]
    }

    @Synchronized
    fun removeWidgetBinding(context: Context, appWidgetId: Int) {
        val map = getAllWidgetBindings(context).toMutableMap()
        if (map.remove(appWidgetId) != null) {
            saveWidgetMapLocked(context, map)
        }
    }

    @Synchronized
    fun getAllWidgetBindings(context: Context): Map<Int, PinnedBookEntry> {
        val raw = prefs(context).getString(KEY_WIDGETS, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<Int, PinnedBookEntry>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val id = k.toIntOrNull() ?: continue
                val entryObj = obj.optJSONObject(k) ?: continue
                val entry = PinnedBookEntry.fromJson(entryObj) ?: continue
                result[id] = entry
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun getActiveWidgetIds(context: Context, widgetProviderClass: Class<*>): Set<Int> {
        return runCatching {
            val mgr = AppWidgetManager.getInstance(context)
            mgr.getAppWidgetIds(ComponentName(context, widgetProviderClass)).toSet()
        }.getOrDefault(emptySet())
    }

    @Synchronized
    fun pruneInactiveWidgets(context: Context, activeWidgetIds: Set<Int>) {
        val map = getAllWidgetBindings(context)
        val filtered = map.filterKeys { it in activeWidgetIds }
        if (filtered.size != map.size) {
            saveWidgetMapLocked(context, filtered)
        }
    }

    @Synchronized
    fun getWidgetIdsForBook(context: Context, stableId: String): List<Int> {
        return getAllWidgetBindings(context)
            .filterValues { it.stableId == stableId }
            .keys
            .toList()
    }

    private fun saveWidgetMapLocked(context: Context, map: Map<Int, PinnedBookEntry>) {
        val obj = JSONObject()
        map.forEach { (id, entry) ->
            obj.put(id.toString(), entry.toJson())
        }
        prefs(context).edit().putString(KEY_WIDGETS, obj.toString()).apply()
    }

    // ---- Pending In-App Widget Pin Handoff ----

    @Synchronized
    fun savePendingWidgetPin(context: Context, entry: PinnedBookEntry) {
        prefs(context).edit().putString(KEY_PENDING_WIDGET_PIN, entry.toJson().toString()).apply()
    }

    @Synchronized
    fun peekPendingWidgetPin(context: Context): PinnedBookEntry? {
        val raw = prefs(context).getString(KEY_PENDING_WIDGET_PIN, null).orEmpty()
        if (raw.isBlank()) return null
        return runCatching { PinnedBookEntry.fromJson(JSONObject(raw)) }.getOrNull()
    }

    @Synchronized
    fun consumePendingWidgetPin(context: Context): PinnedBookEntry? {
        val entry = peekPendingWidgetPin(context)
        prefs(context).edit().remove(KEY_PENDING_WIDGET_PIN).apply()
        return entry
    }

    // ---- Sync Updated Book Cover / Title ----

    @Synchronized
    fun syncUpdatedBookMetadata(context: Context, latest: PinnedBookEntry): MetadataSyncResult {
        var shortcutNeedsRefresh = false
        val shortcutRecords = getPinnedShortcutRecords(context)
        val existingShortcut = shortcutRecords.firstOrNull { it.stableId == latest.stableId }
        if (existingShortcut != null) {
            val changed = existingShortcut.coverUrl != latest.coverUrl ||
                existingShortcut.title != latest.title ||
                existingShortcut.priceText != latest.priceText
            if (changed) {
                savePinnedShortcutRecord(
                    context,
                    latest.copy(openReaderDirectly = existingShortcut.openReaderDirectly)
                )
                shortcutNeedsRefresh = true
            }
        }

        val widgetMap = getAllWidgetBindings(context).toMutableMap()
        val affectedWidgets = mutableListOf<Int>()
        widgetMap.forEach { (widgetId, bound) ->
            if (bound.stableId == latest.stableId) {
                val changed = bound.coverUrl != latest.coverUrl ||
                    bound.title != latest.title ||
                    bound.priceText != latest.priceText ||
                    bound.isPurchased != latest.isPurchased
                if (changed) {
                    widgetMap[widgetId] = latest.copy(openReaderDirectly = bound.openReaderDirectly)
                    affectedWidgets.add(widgetId)
                }
            }
        }
        if (affectedWidgets.isNotEmpty()) {
            saveWidgetMapLocked(context, widgetMap)
        }
        return MetadataSyncResult(
            shortcutNeedsRefresh = shortcutNeedsRefresh,
            affectedWidgetIds = affectedWidgets
        )
    }
}
