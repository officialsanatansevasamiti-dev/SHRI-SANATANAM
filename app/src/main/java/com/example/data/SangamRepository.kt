package com.example.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

object SangamRepository {

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val resolvedAccountIdsByUsername = mutableMapOf<String, Long>()

    @Synchronized
    fun clearCachedAccountIds() {
        resolvedAccountIdsByUsername.clear()
    }

    suspend fun fetchInitialFeed(
        context: Context,
        forceRefresh: Boolean = false
    ): Result<SangamFeedPageResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val client = SanatanamNetworkClient.okHttpClient(context)
                val reqBuilder = Request.Builder()
                    .url(PortalUrls.SANGAM_FEED)
                    .header("Accept", "text/html,application/xhtml+xml")
                    .get()
                if (forceRefresh) {
                    reqBuilder.cacheControl(CacheControl.FORCE_NETWORK)
                        .header("Cache-Control", "no-cache")
                }
                val req = reqBuilder.build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("HTTP ${resp.code}")
                    }
                    val html = resp.body?.string().orEmpty()
                    val parsed = SangamParsers.parseInitialFeedHtml(html)
                    parsed.posts.forEach { post ->
                        if (post.owner.username.isNotBlank() && post.owner.id > 0L) {
                            resolvedAccountIdsByUsername[post.owner.username.lowercase()] = post.owner.id
                        }
                    }
                    parsed.stories.forEach { story ->
                        if (story.username.isNotBlank() && story.accountId > 0L) {
                            resolvedAccountIdsByUsername[story.username.lowercase()] = story.accountId
                        }
                    }
                    parsed
                }
            }
        }

    suspend fun fetchInitialFeedForUser(
        context: Context,
        username: String
    ): Result<SangamFeedPageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUser = username.trim().trimStart('@')
            val client = SanatanamNetworkClient.okHttpClient(context)
            val encodedUser = java.net.URLEncoder.encode(cleanUser, "UTF-8")
            val req = Request.Builder()
                .url("${PortalUrls.SANGAM_FEED}?user=$encodedUser")
                .header("Accept", "text/html,application/xhtml+xml")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val html = resp.body?.string().orEmpty()
                val parsed = SangamParsers.parseInitialFeedHtml(html)
                parsed.posts.forEach { post ->
                    if (post.owner.username.isNotBlank() && post.owner.id > 0L) {
                        resolvedAccountIdsByUsername[post.owner.username.lowercase()] = post.owner.id
                    }
                }
                parsed.copy(userFilter = parsed.userFilter.ifBlank { cleanUser })
            }
        }
    }

    suspend fun resolveDeepLinkedPostOrUser(
        context: Context,
        postId: Long,
        username: String,
        originalUrl: String
    ): Result<SangamDeepLinkResolutionResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUser = username.trim().trimStart('@')
            val client = SanatanamNetworkClient.okHttpClient(context)
            var matchedPost: SangamPost? = null
            var userPage: SangamFeedPageResult? = null

            // 1) Try original permalink URL if provided (e.g. /sangam/{user}/feed/post={id})
            val safePermalink = PortalUrls.resolveAssetUrl(originalUrl, "")
            if (safePermalink.startsWith("https://", ignoreCase = true) ||
                safePermalink.startsWith("http://", ignoreCase = true)
            ) {
                runCatching {
                    val req = Request.Builder()
                        .url(safePermalink)
                        .header("Accept", "text/html,application/xhtml+xml")
                        .cacheControl(CacheControl.FORCE_NETWORK)
                        .get()
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val html = resp.body?.string().orEmpty()
                            val parsed = SangamParsers.parseInitialFeedHtml(html)
                            if (postId > 0L) {
                                matchedPost = parsed.posts.firstOrNull { it.id == postId }
                            } else if (parsed.posts.size == 1) {
                                matchedPost = parsed.posts.first()
                            }
                            if (cleanUser.isNotBlank() && parsed.posts.isNotEmpty()) {
                                userPage = parsed.copy(
                                    posts = parsed.posts.filter {
                                        it.owner.username.equals(cleanUser, ignoreCase = true) ||
                                            it.owner.username.isBlank()
                                    }.ifEmpty { parsed.posts },
                                    userFilter = cleanUser
                                )
                            }
                        }
                    }
                }
            }

            // 2) If username is known, fetch that user's filtered feed & AJAX posts
            if (cleanUser.isNotBlank() && (matchedPost == null || userPage == null)) {
                val fetchedUserPage = fetchInitialFeedForUser(context, cleanUser).getOrNull()
                if (fetchedUserPage != null) {
                    val filteredPosts = fetchedUserPage.posts.filter {
                        it.owner.username.equals(cleanUser, ignoreCase = true)
                    }.ifEmpty { fetchedUserPage.posts }
                    userPage = fetchedUserPage.copy(posts = filteredPosts, userFilter = cleanUser)
                    if (postId > 0L && matchedPost == null) {
                        matchedPost = fetchedUserPage.posts.firstOrNull { it.id == postId }
                    }
                }
                if (postId > 0L && matchedPost == null) {
                    val moreUserPosts = fetchMoreFeedPosts(context, offset = 0, limit = 25, user = cleanUser).getOrNull()
                    if (moreUserPosts != null && moreUserPosts.posts.isNotEmpty()) {
                        matchedPost = moreUserPosts.posts.firstOrNull { it.id == postId }
                        if (userPage == null || userPage!!.posts.isEmpty()) {
                            userPage = SangamFeedPageResult(
                                posts = moreUserPosts.posts,
                                nextOffset = moreUserPosts.nextOffset,
                                hasMore = moreUserPosts.hasMore,
                                userFilter = cleanUser
                            )
                        }
                    }
                }
            }

            // 3) Fallback: search initial feed + load_posts batch when only postId was provided
            if (postId > 0L && matchedPost == null) {
                val initial = fetchInitialFeed(context, forceRefresh = true).getOrNull()
                matchedPost = initial?.posts?.firstOrNull { it.id == postId }
                if (matchedPost == null) {
                    val more = fetchMoreFeedPosts(context, offset = 0, limit = 30, user = "").getOrNull()
                    matchedPost = more?.posts?.firstOrNull { it.id == postId }
                }
            }

            val resolvedUser = matchedPost?.owner?.username?.ifBlank { cleanUser } ?: cleanUser
            val notFoundMsg = when {
                postId > 0L && matchedPost == null && resolvedUser.isNotBlank() ->
                    "पोस्ट #$postId सीधे उपलब्ध नहीं हुई — @$resolvedUser की पोस्ट्स दिखाई जा रही हैं।"
                postId > 0L && matchedPost == null ->
                    "लिंक की गई पोस्ट (#$postId) उपलब्ध नहीं है या हटाई जा चुकी है।"
                else -> null
            }

            SangamDeepLinkResolutionResult(
                focusedPost = matchedPost,
                userFeed = userPage,
                resolvedUsername = resolvedUser,
                notFoundMessage = notFoundMsg
            )
        }
    }

    suspend fun fetchMoreFeedPosts(
        context: Context,
        offset: Int,
        limit: Int = 15,
        user: String = ""
    ): Result<SangamLoadMoreResult> = withContext(Dispatchers.IO) {
        runCatching {
            val client = SanatanamNetworkClient.okHttpClient(context)
            val cleanUser = user.trim().trimStart('@')
            val encodedUser = if (cleanUser.isNotBlank()) {
                "&user=" + java.net.URLEncoder.encode(cleanUser, "UTF-8")
            } else {
                ""
            }
            val url = "${PortalUrls.SANGAM_FEED}?ajax=load_posts&offset=$offset&limit=$limit$encodedUser"
            val payload = JSONObject().apply {
                put("ajax", "load_posts")
                put("action", "load_posts")
                put("offset", offset)
                put("limit", limit)
                put("user", cleanUser)
            }.toString()
            val postReq = Request.Builder()
                .url(url)
                .header("Accept", "application/json, text/plain, */*")
                .header("X-Requested-With", "XMLHttpRequest")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            val postParsed = client.newCall(postReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val raw = resp.body?.string().orEmpty()
                SangamParsers.parseLoadMorePostsResponse(raw)
            }

            // Some PHP deployments handle ?ajax=load_posts exclusively on GET.
            // If POST returned "Unknown action", retry once with GET seamlessly.
            val parsed = if (!postParsed.ok && postParsed.isUnknownAction) {
                val getReq = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json, text/plain, */*")
                    .header("X-Requested-With", "XMLHttpRequest")
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .get()
                    .build()
                runCatching {
                    client.newCall(getReq).execute().use { resp ->
                        if (!resp.isSuccessful) postParsed
                        else {
                            val raw = resp.body?.string().orEmpty()
                            SangamParsers.parseLoadMorePostsResponse(raw)
                        }
                    }
                }.getOrDefault(postParsed)
            } else {
                postParsed
            }

            parsed.posts.forEach { post ->
                if (post.owner.username.isNotBlank() && post.owner.id > 0L) {
                    resolvedAccountIdsByUsername[post.owner.username.lowercase()] = post.owner.id
                }
            }
            parsed
        }
    }

    suspend fun fetchInitialCollection(
        context: Context,
        kind: SangamCollectionKind
    ): Result<SangamCollectionPageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val client = SanatanamNetworkClient.okHttpClient(context)
            val req = Request.Builder()
                .url(kind.url)
                .header("Accept", "text/html,application/xhtml+xml")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val html = resp.body?.string().orEmpty()
                SangamParsers.parseInitialCollectionHtml(html, kind)
            }
        }
    }

    suspend fun fetchMoreCollectionPosts(
        context: Context,
        kind: SangamCollectionKind,
        offset: Int,
        limit: Int = 12
    ): Result<SangamLoadMoreResult> = withContext(Dispatchers.IO) {
        runCatching {
            val client = SanatanamNetworkClient.okHttpClient(context)
            val payload = JSONObject().apply {
                put("offset", offset)
                put("limit", limit)
            }.toString()
            val req = Request.Builder()
                .url("${kind.url}?ajax=${kind.ajaxAction}&offset=$offset&limit=$limit")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val raw = resp.body?.string().orEmpty()
                SangamParsers.parseLoadMorePostsResponse(raw)
            }
        }
    }

    suspend fun performPostAction(
        context: Context,
        action: String,
        postId: Long
    ): Result<SangamPostActionResult> = withContext(Dispatchers.IO) {
        runCatching {
            val client = SanatanamNetworkClient.okHttpClient(context)
            val payload = JSONObject().apply {
                put("ajax", action)
                put("action", action)
                put("post_id", postId)
            }.toString()
            val req = Request.Builder()
                .url("${PortalUrls.SANGAM_FEED}?ajax=$action")
                .header("Accept", "application/json, text/plain, */*")
                .header("X-Requested-With", "XMLHttpRequest")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val raw = resp.body?.string().orEmpty()
                val json = SangamParsers.extractJsonObject(raw)
                    ?: return@runCatching SangamPostActionResult(
                        ok = false,
                        message = SangamParsers.friendlyServerError(rawBody = raw)
                    )
                val ok = json.optBoolean("ok", false)
                val rawMsg = json.optString("msg", "").ifBlank { json.optString("error", "") }
                val active = when (action) {
                    "like" -> json.optBoolean("liked", false)
                    "namaskar" -> json.optBoolean("done", json.optBoolean("namaskar", false))
                    "save" -> json.optBoolean("saved", false)
                    else -> ok
                }
                SangamPostActionResult(
                    ok = ok,
                    activeState = active,
                    count = json.optInt("count", 0),
                    icon = json.optString("icon", ""),
                    message = if (ok) rawMsg else SangamParsers.friendlyServerError(raw, rawMsg)
                )
            }
        }
    }

    suspend fun toggleFollow(
        context: Context,
        username: String,
        knownSangamId: Long
    ): Result<SangamFollowResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUsername = username.trim().trimStart('@')
            if (cleanUsername.isBlank()) {
                return@runCatching SangamFollowResult(ok = false, message = "अमान्य उपयोगकर्ता")
            }
            val client = SanatanamNetworkClient.okHttpClient(context)
            var targetId = if (knownSangamId > 0L) {
                knownSangamId
            } else {
                resolvedAccountIdsByUsername[cleanUsername.lowercase()] ?: 0L
            }
            if (targetId <= 0L) {
                val profileReq = Request.Builder()
                    .url("${PortalUrls.SANGAM}$cleanUsername")
                    .header("Accept", "text/html")
                    .get()
                    .build()
                client.newCall(profileReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val html = resp.body?.string().orEmpty()
                        targetId = SangamParsers.parseSangamAccountIdFromProfileHtml(html)
                        if (targetId > 0L) {
                            resolvedAccountIdsByUsername[cleanUsername.lowercase()] = targetId
                        }
                    }
                }
            }
            if (targetId <= 0L) {
                return@runCatching SangamFollowResult(
                    ok = false,
                    message = "फ़ॉलो विवरण उपलब्ध नहीं"
                )
            }

            val form = FormBody.Builder()
                .add("target_sangam_id", targetId.toString())
                .build()
            val req = Request.Builder()
                .url("${PortalUrls.SANGAM}$cleanUsername?ajax=toggle_follow")
                .header("Accept", "application/json")
                .post(form)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val raw = resp.body?.string().orEmpty()
                val json = SangamParsers.extractJsonObject(raw)
                    ?: return@runCatching SangamFollowResult(
                        ok = false,
                        resolvedAccountId = targetId,
                        message = SangamParsers.friendlyServerError(rawBody = raw)
                    )
                val ok = json.optBoolean("ok", false)
                val msg = json.optString("msg", "").ifBlank { json.optString("error", "") }
                val requiresLogin = msg.equals("login_required", ignoreCase = true)
                SangamFollowResult(
                    ok = ok,
                    isFollowing = json.optBoolean("is_following", false),
                    followersCount = json.optInt("followers_count", 0),
                    resolvedAccountId = targetId,
                    requiresLogin = requiresLogin,
                    message = if (requiresLogin) {
                        "फ़ॉलो करने के लिए लॉगिन करें"
                    } else if (ok) {
                        if (json.optBoolean("is_following", false)) "अब आप फ़ॉलो कर रहे हैं" else "अनफ़ॉलो किया गया"
                    } else {
                        if (msg.isNotBlank()) SangamParsers.friendlyServerError(raw, msg) else "फ़ॉलो अपडेट नहीं हो पाया"
                    }
                )
            }
        }
    }

    suspend fun saveImageToGallery(
        context: Context,
        imageUrl: String,
        title: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolved = PortalUrls.resolveAssetUrl(imageUrl, "")
            if (resolved.isBlank()) throw IllegalArgumentException("कोई चित्र उपलब्ध नहीं")

            val client = SanatanamNetworkClient.okHttpClient(context)
            val req = Request.Builder().url(resolved).get().build()
            val bytes = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("डाउनलोड विफल (${resp.code})")
                resp.body?.bytes() ?: throw IOException("खाली छवि डेटा")
            }

            val safeName = (title.ifBlank { "sanatanam_post" })
                .replace(Regex("[^A-Za-z0-9_\\-]"), "_")
                .take(36)
                .ifBlank { "sanatanam_post" } + "_${System.currentTimeMillis()}.jpg"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ShriSanatanam")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("गैलरी में स्थान नहीं मिला")
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "गैलरी में सेव हो गया 🖼️"
            } else {
                val outDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir
                val outFile = java.io.File(outDir, safeName)
                outFile.writeBytes(bytes)
                "चित्र सेव हो गया 🖼️"
            }
        }
    }
}
