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

    suspend fun fetchMoreFeedPosts(
        context: Context,
        offset: Int,
        limit: Int = 15,
        user: String = ""
    ): Result<SangamLoadMoreResult> = withContext(Dispatchers.IO) {
        runCatching {
            val client = SanatanamNetworkClient.okHttpClient(context)
            val payload = JSONObject().apply {
                put("offset", offset)
                put("limit", limit)
                put("user", user)
            }.toString()
            val req = Request.Builder()
                .url("${PortalUrls.SANGAM_FEED}?ajax=load_posts&offset=$offset&limit=$limit")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val raw = resp.body?.string().orEmpty()
                val parsed = SangamParsers.parseLoadMorePostsResponse(raw)
                parsed.posts.forEach { post ->
                    if (post.owner.username.isNotBlank() && post.owner.id > 0L) {
                        resolvedAccountIdsByUsername[post.owner.username.lowercase()] = post.owner.id
                    }
                }
                parsed
            }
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
                put("post_id", postId)
            }.toString()
            val req = Request.Builder()
                .url("${PortalUrls.SANGAM_FEED}?ajax=$action")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val ok = json.optBoolean("ok", false)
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
                    message = json.optString("msg", "")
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
                val json = JSONObject(raw)
                val ok = json.optBoolean("ok", false)
                val msg = json.optString("msg", "")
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
                        msg.ifBlank { "फ़ॉलो अपडेट नहीं हो पाया" }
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
