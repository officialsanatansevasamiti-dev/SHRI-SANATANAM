package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.data.SimpleJson.boolVal
import com.example.data.SimpleJson.intVal
import com.example.data.SimpleJson.longVal
import com.example.data.SimpleJson.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

class GranthalayRepository(private val context: Context) {
    private val client: OkHttpClient = SanatanamNetworkClient.okHttpClient(context)
    private val historyPrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_HISTORY_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedHome: GranthalayHomeData? = null

    @Volatile
    private var cachedSearchPage: GranthalaySearchPageData? = null

    fun getCachedHome(): GranthalayHomeData? = cachedHome

    suspend fun fetchHome(forceRefresh: Boolean = false): Result<GranthalayHomeData> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                cachedHome?.let { if (it.hasAnyContent()) return@withContext Result.success(it) }
            }
            val primary = fetchHtmlBlocking(PortalUrls.GRANTHALAY_INDEX)
            val primaryParsed = primary.getOrNull()?.let { parseHomeHtml(it) }
            if (primaryParsed != null && primaryParsed.hasAnyContent()) {
                cachedHome = primaryParsed
                return@withContext Result.success(primaryParsed)
            }

            val secondary = fetchHtmlBlocking(PortalUrls.GRANTHALAY_DASHBOARD)
            val secondaryParsed = secondary.getOrNull()?.let { parseHomeHtml(it) }
            if (secondaryParsed != null && secondaryParsed.hasAnyContent()) {
                cachedHome = secondaryParsed
                return@withContext Result.success(secondaryParsed)
            }

            if (primaryParsed != null) {
                cachedHome = primaryParsed
                Result.success(primaryParsed)
            } else if (secondaryParsed != null) {
                cachedHome = secondaryParsed
                Result.success(secondaryParsed)
            } else {
                cachedHome?.let { Result.success(it) }
                    ?: Result.failure(
                        primary.exceptionOrNull()
                            ?: secondary.exceptionOrNull()
                            ?: IllegalStateException("ग्रंथालय लोड नहीं हो सका।")
                    )
            }
        }

    suspend fun fetchSearchPage(query: String, forceRefresh: Boolean = false): Result<GranthalaySearchPageData> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty() && !forceRefresh) {
                cachedSearchPage?.let { return@withContext Result.success(it) }
            }
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val primaryUrl = if (clean.isEmpty()) {
                PortalUrls.GRANTHALAY_SEARCH
            } else {
                "${PortalUrls.GRANTHALAY_SEARCH}?q=$encoded"
            }

            val res = fetchHtmlBlocking(primaryUrl)
            val html = res.getOrNull()
            if (html != null) {
                val parsed = parseSearchPageHtml(html, clean)
                if (clean.isEmpty() || cachedSearchPage == null) {
                    cachedSearchPage = parsed
                }
                return@withContext Result.success(parsed)
            }
            cachedSearchPage?.let { Result.success(it.copy(query = clean)) }
                ?: Result.failure(res.exceptionOrNull() ?: IllegalStateException("खोज असफल रही।"))
        }

    suspend fun searchBooks(query: String): Result<GranthalayBookGridResult> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val primaryUrl = if (clean.isEmpty()) {
                PortalUrls.GRANTHALAY_SEARCH
            } else {
                "${PortalUrls.GRANTHALAY_SEARCH}?q=$encoded"
            }
            val res = fetchHtmlBlocking(primaryUrl)
            val html = res.getOrNull()
            if (html != null) {
                val parsed = parseBookGridHtml(
                    html = html,
                    fallbackTitle = if (clean.isBlank()) "पुस्तक खोजें" else "\"$clean\" के परिणाम",
                    query = clean,
                    pageUrl = primaryUrl
                )
                return@withContext Result.success(parsed)
            }
            Result.failure(res.exceptionOrNull() ?: IllegalStateException("खोज असफल रही।"))
        }

    suspend fun fetchBookCollection(
        url: String,
        fallbackTitle: String
    ): Result<GranthalayBookGridResult> = withContext(Dispatchers.IO) {
        val target = resolveGranthalayPageUrl(url).ifBlank { PortalUrls.GRANTHALAY_BOOKS }
        val lower = target.lowercase()
        fetchHtmlBlocking(target).map { html ->
            when {
                lower.contains("books.php") || lower.endsWith("/granthalay/books") -> {
                    parseAllBooksHtml(html, target)
                }
                lower.contains("my-books") -> {
                    parseMyBooksHtml(html, target)
                }
                lower.contains("?cat=") || lower.contains("&cat=") -> {
                    parseCategoryViewHtml(html, target)
                }
                else -> {
                    parseBookGridHtml(
                        html = html,
                        fallbackTitle = fallbackTitle,
                        query = "",
                        pageUrl = target
                    )
                }
            }
        }
    }

    suspend fun fetchCategoryView(
        categoryCode: String,
        query: String = "",
        format: String = "all",
        sort: String = "latest"
    ): Result<GranthalayBookGridResult> = withContext(Dispatchers.IO) {
        val url = buildString {
            append(PortalUrls.GRANTHALAY_INDEX)
            append("?cat=").append(URLEncoder.encode(categoryCode, "UTF-8"))
            if (query.isNotBlank()) append("&q=").append(URLEncoder.encode(query.trim(), "UTF-8"))
            if (format.isNotBlank() && format != "all") append("&format=").append(URLEncoder.encode(format, "UTF-8"))
            if (sort.isNotBlank() && sort != "latest") append("&sort=").append(URLEncoder.encode(sort, "UTF-8"))
        }
        fetchHtmlBlocking(url).map { html ->
            parseCategoryViewHtml(html, url)
        }
    }

    suspend fun fetchHistory(): Result<List<GranthalayHistoryEntry>> = withContext(Dispatchers.IO) {
        val localEntries = loadLocalHistory()
        val clearedAt = historyPrefs.getLong(KEY_HISTORY_CLEARED_AT, 0L)
        val removedIds = loadRemovedHistoryIds()

        val primary = fetchHtmlBlocking(PortalUrls.GRANTHALAY_HISTORY)
        val serverEntries = primary.getOrNull()?.let { html ->
            parseHistoryHtml(html).filter { entry ->
                val id = entry.id.ifBlank { entry.slug.ifBlank { entry.bookUrl } }
                val isAfterClear = entry.timestampMs == 0L || entry.timestampMs >= clearedAt
                id !in removedIds && entry.bookUrl !in removedIds && isAfterClear
            }
        }

        if (serverEntries != null) {
            val merged = mergeHistories(localEntries, serverEntries)
            return@withContext Result.success(merged)
        }
        if (localEntries.isNotEmpty()) {
            return@withContext Result.success(localEntries)
        }
        Result.failure(primary.exceptionOrNull() ?: IllegalStateException("पठन इतिहास लोड नहीं हो सका।"))
    }

    fun removeLocalHistoryEntry(entry: GranthalayHistoryEntry) {
        val id = entry.id.ifBlank { entry.slug.ifBlank { entry.bookUrl } }
        val removed = loadRemovedHistoryIds().toMutableSet()
        removed.add(id)
        if (entry.bookUrl.isNotBlank()) removed.add(entry.bookUrl)
        historyPrefs.edit()
            .putStringSet(KEY_HISTORY_REMOVED_IDS, removed)
            .apply()
        val updated = loadLocalHistory().filterNot {
            it.id == entry.id || it.bookUrl == entry.bookUrl || (entry.bookId > 0 && it.bookId == entry.bookId)
        }
        saveLocalHistoryList(updated)
    }

    fun clearAllLocalHistory() {
        historyPrefs.edit()
            .putString(KEY_HISTORY_LIST, "[]")
            .putLong(KEY_HISTORY_CLEARED_AT, System.currentTimeMillis())
            .remove(KEY_HISTORY_REMOVED_IDS)
            .apply()
    }

    fun saveLocalHistoryProgress(entry: GranthalayHistoryEntry) {
        val list = loadLocalHistory().toMutableList()
        list.removeAll {
            (entry.bookId > 0 && it.bookId == entry.bookId) ||
                (entry.slug.isNotBlank() && it.slug == entry.slug) ||
                it.bookUrl == entry.bookUrl
        }
        list.add(0, entry)
        saveLocalHistoryList(list.take(60))

        // Un-remove if user re-reads the book
        val removed = loadRemovedHistoryIds().toMutableSet()
        removed.remove(entry.id)
        removed.remove(entry.bookUrl)
        if (entry.slug.isNotBlank()) removed.remove(entry.slug)
        historyPrefs.edit().putStringSet(KEY_HISTORY_REMOVED_IDS, removed).apply()
    }

    suspend fun recordReadingHistory(
        recordUrl: String,
        entry: GranthalayHistoryEntry,
        blockIndex: Int,
        totalBlocks: Int
    ) = withContext(Dispatchers.IO) {
        saveLocalHistoryProgress(entry)
        if (recordUrl.isBlank()) return@withContext
        val body = FormBody.Builder()
            .add("book_id", entry.bookId.toString())
            .add("code", entry.bookCode)
            .add("slug", entry.slug)
            .add("title", entry.title)
            .add("url", entry.bookUrl)
            .add("image", entry.coverUrl)
            .add("progress", entry.progress.toString())
            .add("completed", if (entry.completed) "1" else "0")
            .add("actually_read", "true")
            .add("last_page", entry.lastPage.toString())
            .add("block_index", blockIndex.toString())
            .add("total_blocks", totalBlocks.coerceAtLeast(1).toString())
            .build()
        val req = Request.Builder()
            .url(recordUrl)
            .post(body)
            .header("X-Requested-With", "XMLHttpRequest")
            .build()
        runCatching { client.newCall(req).execute().close() }
    }

    suspend fun refreshLiveWalletBalance(): Result<InrWalletData> = withContext(Dispatchers.IO) {
        val walletRepo = InrWalletRepository(context)
        val cachedBal = SanatanamNetworkClient.loadCachedWallet(context)?.balanceFormatted
            ?: SanatanamNetworkClient.loadCachedProfile(context)?.inrWallet
            ?: "0.00"
        walletRepo.fetchWallet(cachedBal)
    }

    suspend fun fetchBookDetail(
        url: String,
        fallbackTitle: String = "",
        fallbackCover: String = ""
    ): Result<GranthalayBookDetail> = withContext(Dispatchers.IO) {
        val target = resolveGranthalayPageUrl(url)
        if (target.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("पुस्तक का पता अमान्य है।"))
        }
        val htmlRes = fetchHtmlBlocking(target)
        val initialHtml = htmlRes.getOrNull()
            ?: return@withContext Result.failure(htmlRes.exceptionOrNull() ?: IllegalStateException("पुस्तक विवरण लोड नहीं हो सका।"))

        var parsed = parseBookDetailHtml(
            html = initialHtml,
            bookUrl = target,
            fallbackTitle = fallbackTitle,
            fallbackCover = fallbackCover
        )

        // book.php may render publicly with IS_LOGGED_IN=false if PHP session expired; silently re-auth and re-fetch once
        if (!parsed.isLoggedIn && SanatanamNetworkClient.isLoggedIn(context)) {
            if (SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                fetchHtmlBlocking(target, allowReauth = false).getOrNull()?.let { authedHtml ->
                    parsed = parseBookDetailHtml(
                        html = authedHtml,
                        bookUrl = target,
                        fallbackTitle = fallbackTitle,
                        fallbackCover = fallbackCover
                    )
                }
            }
        }

        // Cross-check with live INR Wallet so book purchase popup & wallet display always reflect the real balance
        val walletRepo = InrWalletRepository(context)
        val cachedFallback = SanatanamNetworkClient.loadCachedWallet(context)?.balanceFormatted
            ?: SanatanamNetworkClient.loadCachedProfile(context)?.inrWallet
            ?: parsed.viewerWalletFormatted
        val liveWallet = runCatching { walletRepo.fetchWallet(cachedFallback).getOrNull() }.getOrNull()
        val effectiveBalance = when {
            liveWallet != null && liveWallet.isLive -> liveWallet.balanceAmount
            parsed.viewerWalletBalance > 0.0 -> parsed.viewerWalletBalance
            else -> SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount ?: parsed.viewerWalletBalance
        }
        val effectiveFormatted = GranthalayParsers.formatCleanAmount(effectiveBalance)

        // Check approved debit entry [BOOK_ID:...] / [BOOK_CODE:...] in INR wallet ledger if available
        val approvedBookDebitInWallet = liveWallet?.transactions.orEmpty().any { tx ->
            !tx.isCredit &&
                tx.status == WalletTxStatus.APPROVED &&
                (
                    (parsed.bookId > 0 && tx.customLabel.contains("[BOOK_ID:${parsed.bookId}]", ignoreCase = true)) ||
                        (parsed.bookCode.isNotBlank() && tx.customLabel.contains("[BOOK_CODE:${parsed.bookCode}]", ignoreCase = true))
                    )
        }
        val profile = SanatanamNetworkClient.loadCachedProfile(context)
        val freeViaMembership = profile != null &&
            profile.membershipStatus.equals("active", ignoreCase = true) &&
            profile.currentPlanCode.isNotBlank() &&
            parsed.freePlanCodes.any { it.equals(profile.currentPlanCode.trim(), ignoreCase = true) }

        val mergedFreeForUser = parsed.isFreeForUser || parsed.isFree || freeViaMembership
        val mergedPurchased = parsed.isPurchased || approvedBookDebitInWallet
        val mergedCanRead = parsed.canReadBook || mergedFreeForUser || mergedPurchased

        if (effectiveBalance != parsed.viewerWalletBalance ||
            parsed.viewerWalletFormatted != effectiveFormatted ||
            mergedFreeForUser != parsed.isFreeForUser ||
            mergedPurchased != parsed.isPurchased ||
            mergedCanRead != parsed.canReadBook
        ) {
            parsed = parsed.copy(
                viewerWalletBalance = effectiveBalance,
                viewerWalletFormatted = effectiveFormatted,
                isFreeForUser = mergedFreeForUser,
                isPurchased = mergedPurchased,
                canReadBook = mergedCanRead
            )
        }

        Result.success(parsed)
    }

    suspend fun buyBook(
        bookUrl: String,
        slug: String = "",
        bookId: Int = 0
    ): Result<GranthalayPurchaseResult> =
        withContext(Dispatchers.IO) {
            val rawTarget = resolveGranthalayPageUrl(bookUrl)
            if (rawTarget.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("अमान्य पुस्तक लिंक"))
            }
            val cleanTarget = if (!rawTarget.contains("book.php", ignoreCase = true) && rawTarget.endsWith("/")) {
                rawTarget.trimEnd('/')
            } else {
                rawTarget
            }
            val effectiveSlug = slug.trim().ifBlank { GranthalayParsers.extractSlugFromBookUrl(cleanTarget) }
            buyBookInternal(
                target = cleanTarget,
                slugHint = effectiveSlug,
                bookIdHint = bookId,
                allowReauth = true,
                allowPhpFallback = true
            )
        }

    private suspend fun buyBookInternal(
        target: String,
        slugHint: String,
        bookIdHint: Int,
        allowReauth: Boolean,
        allowPhpFallback: Boolean
    ): Result<GranthalayPurchaseResult> {
        val bodyBuilder = FormBody.Builder()
            .add("action", "buy_book")
            .add("ajax", "1")
        if (slugHint.isNotBlank()) bodyBuilder.add("slug", slugHint)
        if (bookIdHint > 0) bodyBuilder.add("book_id", bookIdHint.toString())

        val request = Request.Builder()
            .url(target)
            .post(bodyBuilder.build())
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Accept", "application/json, text/plain, */*")
            .header("Origin", PortalUrls.BASE_URL)
            .header("Referer", target)
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        return runCatching {
            client.newCall(request).execute().use { resp ->
                val finalPath = resp.request.url.encodedPath
                if (finalPath.contains("login.php", ignoreCase = true)) {
                    if (allowReauth && SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                        return@runCatching buyBookInternal(target, slugHint, bookIdHint, allowReauth = false, allowPhpFallback = allowPhpFallback).getOrThrow()
                    }
                    return@use GranthalayPurchaseResult(
                        ok = false,
                        notLoggedIn = true,
                        message = "आपका सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"
                    )
                }

                val raw = resp.body?.string().orEmpty().trim()
                val hasJsonShape = raw.contains("{") && (raw.contains("\"ok\"") || raw.contains("\"success\"") || raw.contains("\"status\""))
                val looksLikeLoginHtml = !hasJsonShape &&
                    (raw.contains("login.php", ignoreCase = true) ||
                        raw.contains("not_logged_in", ignoreCase = true) ||
                        raw.contains("\"loggedIn\":false", ignoreCase = true))

                if ((resp.code == 401 || looksLikeLoginHtml) && allowReauth) {
                    if (SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                        return@runCatching buyBookInternal(target, slugHint, bookIdHint, allowReauth = false, allowPhpFallback = allowPhpFallback).getOrThrow()
                    }
                }

                // If rewrite rule caused a redirect (POST -> GET) or returned non-JSON HTML, retry directly against book.php?slug=...
                if (allowPhpFallback && !hasJsonShape && !target.contains("book.php", ignoreCase = true)) {
                    val fallbackPhpUrl = when {
                        slugHint.isNotBlank() -> "${PortalUrls.BASE_URL}/granthalay/book.php?slug=${URLEncoder.encode(slugHint, "UTF-8")}"
                        bookIdHint > 0 -> "${PortalUrls.BASE_URL}/granthalay/book.php?id=$bookIdHint"
                        else -> ""
                    }
                    if (fallbackPhpUrl.isNotBlank()) {
                        return@runCatching buyBookInternal(
                            target = fallbackPhpUrl,
                            slugHint = slugHint,
                            bookIdHint = bookIdHint,
                            allowReauth = allowReauth,
                            allowPhpFallback = false
                        ).getOrThrow()
                    }
                }

                var parsed = GranthalayParsers.parsePurchaseResponse(raw)

                if (parsed.notLoggedIn && allowReauth) {
                    if (SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                        return@runCatching buyBookInternal(target, slugHint, bookIdHint, allowReauth = false, allowPhpFallback = allowPhpFallback).getOrThrow()
                    }
                }

                if (resp.code == 401 && !parsed.ok) {
                    parsed = parsed.copy(
                        notLoggedIn = true,
                        insufficientBalance = false,
                        message = parsed.message.ifBlank { "आपका सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।" }
                    )
                } else if (!resp.isSuccessful && !parsed.ok && !hasJsonShape) {
                    parsed = parsed.copy(
                        message = parsed.message.ifBlank { "सर्वर त्रुटि (${resp.code})। कृपया पुनः प्रयास करें।" }
                    )
                }

                if (parsed.ok) {
                    cachedHome = null
                    val cleanFormatted = GranthalayParsers.stripRupeePrefix(parsed.walletFormatted)
                        .ifBlank { GranthalayParsers.formatCleanAmount(parsed.walletBalance) }
                    val existingWallet = SanatanamNetworkClient.loadCachedWallet(context)
                    SanatanamNetworkClient.saveCachedWallet(
                        context,
                        (existingWallet ?: InrWalletData()).copy(
                            balanceAmount = parsed.walletBalance,
                            balanceFormatted = cleanFormatted,
                            isLive = true
                        )
                    )
                    SanatanamNetworkClient.loadCachedProfile(context)?.let { prof ->
                        SanatanamNetworkClient.saveCachedProfile(
                            context,
                            prof.copy(inrWallet = cleanFormatted)
                        )
                    }
                    // Refresh live ledger synchronously so Wallet screen reflects purchase immediately
                    runCatching { InrWalletRepository(context).fetchWallet(cleanFormatted) }
                } else if (parsed.insufficientBalance && parsed.hasWalletBalance) {
                    val cleanFormatted = GranthalayParsers.stripRupeePrefix(parsed.walletFormatted)
                        .ifBlank { GranthalayParsers.formatCleanAmount(parsed.walletBalance) }
                    val existingWallet = SanatanamNetworkClient.loadCachedWallet(context)
                    SanatanamNetworkClient.saveCachedWallet(
                        context,
                        (existingWallet ?: InrWalletData()).copy(
                            balanceAmount = parsed.walletBalance,
                            balanceFormatted = cleanFormatted,
                            isLive = true
                        )
                    )
                    SanatanamNetworkClient.loadCachedProfile(context)?.let { prof ->
                        SanatanamNetworkClient.saveCachedProfile(context, prof.copy(inrWallet = cleanFormatted))
                    }
                }

                parsed
            }
        }
    }

    suspend fun fetchSangamProfile(
        profileUrl: String,
        fallbackName: String = "",
        fallbackRole: String = "",
        fallbackPhoto: String = ""
    ): Result<SangamProfileData> = withContext(Dispatchers.IO) {
        val target = resolveGranthalayPageUrl(profileUrl).ifBlank { PortalUrls.SANGAM }
        val res = fetchHtmlBlocking(target)
        res.map { html ->
            parseSangamProfileHtml(
                html = html,
                profileUrl = target,
                fallbackName = fallbackName,
                fallbackRole = fallbackRole,
                fallbackPhoto = fallbackPhoto
            )
        }
    }

    suspend fun fetchReader(
        readUrl: String,
        fallbackTitle: String = "",
        fallbackCover: String = "",
        fallbackDetailUrl: String = ""
    ): Result<GranthalayReaderData> = withContext(Dispatchers.IO) {
        val target = resolveGranthalayPageUrl(readUrl)
        if (target.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("पाठक लिंक अमान्य है।"))
        }
        fetchHtmlBlocking(target).map { html ->
            parseReaderHtml(
                html = html,
                readUrl = target,
                fallbackTitle = fallbackTitle,
                fallbackCover = fallbackCover,
                fallbackDetailUrl = fallbackDetailUrl
            )
        }
    }

    suspend fun fetchAboutInfo(): Result<String> = withContext(Dispatchers.IO) {
        fetchHtmlBlocking(PortalUrls.GRANTHALAY_ABOUT).map { html ->
            val paragraphs = extractReaderParagraphs(html)
            if (paragraphs.isNotEmpty()) paragraphs.joinToString("\n\n") else DEFAULT_GRANTHALAY_ABOUT
        }
    }

    private fun loadLocalHistory(): List<GranthalayHistoryEntry> {
        val raw = historyPrefs.getString(KEY_HISTORY_LIST, null) ?: return emptyList()
        return SimpleJson.parseArray(raw).mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val title = m.str("title")
            val url = m.str("bookUrl")
            if (title.isBlank() || url.isBlank()) return@mapNotNull null
            GranthalayHistoryEntry(
                id = m.str("id"),
                bookId = m.intVal("bookId"),
                bookCode = m.str("bookCode"),
                slug = m.str("slug"),
                title = title,
                bookUrl = url,
                coverUrl = m.str("coverUrl"),
                subtitle = m.str("subtitle"),
                lastReadAt = m.str("lastReadAt"),
                progress = m.intVal("progress", 5),
                completed = m.boolVal("completed"),
                lastPage = m.intVal("lastPage", 1),
                timestampMs = m.longVal("timestampMs")
            )
        }
    }

    private fun saveLocalHistoryList(items: List<GranthalayHistoryEntry>) {
        val mapped = items.map { e ->
            mapOf(
                "id" to e.id,
                "bookId" to e.bookId,
                "bookCode" to e.bookCode,
                "slug" to e.slug,
                "title" to e.title,
                "bookUrl" to e.bookUrl,
                "coverUrl" to e.coverUrl,
                "subtitle" to e.subtitle,
                "lastReadAt" to e.lastReadAt,
                "progress" to e.progress,
                "completed" to e.completed,
                "lastPage" to e.lastPage,
                "timestampMs" to e.timestampMs
            )
        }
        historyPrefs.edit().putString(KEY_HISTORY_LIST, SimpleJson.toJson(mapped)).apply()
    }

    private fun loadRemovedHistoryIds(): Set<String> {
        return historyPrefs.getStringSet(KEY_HISTORY_REMOVED_IDS, emptySet()) ?: emptySet()
    }

    private fun mergeHistories(
        local: List<GranthalayHistoryEntry>,
        server: List<GranthalayHistoryEntry>
    ): List<GranthalayHistoryEntry> {
        val byKey = LinkedHashMap<String, GranthalayHistoryEntry>()
        for (item in (local + server)) {
            val key = item.slug.ifBlank { item.bookUrl }
            val existing = byKey[key]
            if (existing == null || item.timestampMs >= existing.timestampMs) {
                byKey[key] = item
            }
        }
        return byKey.values.sortedByDescending { it.timestampMs }
    }

    private fun fetchHtmlBlocking(url: String, allowReauth: Boolean = true): Result<String> {
        val request = Request.Builder()
            .url(url)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                val finalPath = response.request.url.encodedPath
                if (finalPath.contains("login.php", ignoreCase = true)) {
                    if (allowReauth && SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                        return@runCatching fetchHtmlBlocking(url, allowReauth = false).getOrThrow()
                    }
                    throw IllegalStateException("कृपया पुनः लॉगिन करें (Session expired)")
                }
                if (!response.isSuccessful && response.code >= 400) {
                    throw IllegalStateException("सर्वर त्रुटि (${response.code})")
                }
                response.body?.string().orEmpty()
            }
        }
    }

    companion object {
        private const val PREFS_HISTORY_NAME = "sanatanam_granthalay_reading_history_v1"
        private const val KEY_HISTORY_LIST = "entries_json"
        private const val KEY_HISTORY_CLEARED_AT = "cleared_at_ms"
        private const val KEY_HISTORY_REMOVED_IDS = "removed_ids"

        const val DEFAULT_GRANTHALAY_ABOUT =
            "श्री सनातनम् ग्रंथालय एक दिव्य डिजिटल शास्त्र एवं आध्यात्मिक पुस्तकालय है, जहाँ वेद, पुराण, उपनिषद, श्रीरामचरितमानस, श्रीमद्भगवद्गीता, स्तोत्र तथा संतों के अमूल्य ग्रंथ सहज रूप से उपलब्ध हैं।"

        fun decodeHtmlEntities(input: String): String = GranthalayParsers.decodeHtmlEntities(input)
        fun stripHtmlTags(raw: String): String = GranthalayParsers.stripHtmlTags(raw)
        fun resolveGranthalayMediaUrl(raw: String): String = GranthalayParsers.resolveGranthalayMediaUrl(raw)
        fun resolveGranthalayPageUrl(raw: String): String = GranthalayParsers.resolveGranthalayPageUrl(raw)
        fun isSangamProfileUrl(url: String): Boolean = GranthalayParsers.isSangamProfileUrl(url)
        fun isGranthalayBookOrCategoryUrl(url: String): Boolean = GranthalayParsers.isGranthalayBookOrCategoryUrl(url)
        fun extractCategoryCode(url: String): String = GranthalayParsers.extractCategoryCode(url)
        fun parseSlideshow(html: String): GranthalaySlideshow = GranthalayParsers.parseSlideshow(html)
        fun parseHomeHtml(html: String): GranthalayHomeData = GranthalayParsers.parseHomeHtml(html)
        fun parseSearchPageHtml(html: String, query: String = ""): GranthalaySearchPageData =
            GranthalayParsers.parseSearchPageHtml(html, query)
        fun parseAllBooksHtml(html: String, pageUrl: String = PortalUrls.GRANTHALAY_BOOKS): GranthalayBookGridResult =
            GranthalayParsers.parseAllBooksHtml(html, pageUrl)
        fun parseMyBooksHtml(html: String, pageUrl: String = PortalUrls.GRANTHALAY_MY_BOOKS): GranthalayBookGridResult =
            GranthalayParsers.parseMyBooksHtml(html, pageUrl)
        fun parseCategoryViewHtml(html: String, pageUrl: String): GranthalayBookGridResult =
            GranthalayParsers.parseCategoryViewHtml(html, pageUrl)
        fun parseBookGridHtml(
            html: String,
            fallbackTitle: String,
            query: String = "",
            pageUrl: String = ""
        ): GranthalayBookGridResult = GranthalayParsers.parseBookGridHtml(html, fallbackTitle, query, pageUrl)
        fun parseHistoryHtml(html: String): List<GranthalayHistoryEntry> = GranthalayParsers.parseHistoryHtml(html)
        fun parseBookDetailHtml(
            html: String,
            bookUrl: String,
            fallbackTitle: String = "",
            fallbackCover: String = ""
        ): GranthalayBookDetail = GranthalayParsers.parseBookDetailHtml(html, bookUrl, fallbackTitle, fallbackCover)
        fun parseReaderHtml(
            html: String,
            readUrl: String,
            fallbackTitle: String = "",
            fallbackCover: String = "",
            fallbackDetailUrl: String = ""
        ): GranthalayReaderData = GranthalayParsers.parseReaderHtml(html, readUrl, fallbackTitle, fallbackCover, fallbackDetailUrl)
        fun extractReaderParagraphs(html: String): List<String> = GranthalayParsers.extractReaderParagraphs(html)
        fun parseSangamProfileHtml(
            html: String,
            profileUrl: String,
            fallbackName: String = "",
            fallbackRole: String = "",
            fallbackPhoto: String = ""
        ): SangamProfileData = GranthalayParsers.parseSangamProfileHtml(
            html = html,
            profileUrl = profileUrl,
            fallbackName = fallbackName,
            fallbackRole = fallbackRole,
            fallbackPhoto = fallbackPhoto
        )
    }
}
