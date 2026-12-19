package com.example.data

import android.content.Intent
import android.net.Uri
import java.net.URLDecoder
import java.util.Locale

enum class RegisterDeepLinkForm {
    HUB,
    SANATANAM,
    SAMITI
}

sealed interface SanatanamDeepLinkTarget {
    data object Home : SanatanamDeepLinkTarget
    data object SangamHome : SanatanamDeepLinkTarget
    data object Feed : SanatanamDeepLinkTarget
    data object Drishyam : SanatanamDeepLinkTarget
    data object Shruti : SanatanamDeepLinkTarget
    data object Search : SanatanamDeepLinkTarget
    data object Login : SanatanamDeepLinkTarget
    data class Register(
        val form: RegisterDeepLinkForm = RegisterDeepLinkForm.HUB,
        val referralCode: String = ""
    ) : SanatanamDeepLinkTarget

    data object Dashboard : SanatanamDeepLinkTarget
    data class SangamPostOrUser(
        val postId: Long = 0L,
        val username: String = "",
        val originalUrl: String = ""
    ) : SanatanamDeepLinkTarget

    data class Granthalay(
        val bookTarget: BookPinLaunchTarget
    ) : SanatanamDeepLinkTarget

    data object VedicAstrology : SanatanamDeepLinkTarget
}

object SanatanamDeepLinkRouter {

    private val RESERVED_SANGAM_SEGMENTS = setOf(
        "home", "home.php", "index", "index.php",
        "feed", "feed.php",
        "drishyam", "shruti", "search",
        "liked", "liked.php",
        "namaskar", "namaskar.php",
        "saved", "saved.php",
        "post", "post.php",
        "user", "profile",
        "assets", "media", "uploads"
    )

    private val POST_PATH_REGEX = Regex("""(?:^|/)post(?:=|:|/)(\d+)(?:$|/)""", RegexOption.IGNORE_CASE)

    fun parseIntent(intent: Intent?): SanatanamDeepLinkTarget? {
        if (intent == null) return null

        // Preserve pinned Sanatanam App shortcut intent
        if (intent.action == GranthalayPinStore.ACTION_OPEN_SANATANAM_APP_FROM_PIN) {
            return SanatanamDeepLinkTarget.Home
        }

        // Preserve pinned Granthalay / Book shortcut & widget intents
        val existingBookTarget = GranthalayPinStore.extractBookTargetFromIntent(intent)
        if (existingBookTarget != null) {
            return SanatanamDeepLinkTarget.Granthalay(existingBookTarget)
        }

        return parseUri(intent.data)
    }

    fun parseUri(uri: Uri?): SanatanamDeepLinkTarget? {
        if (uri == null) return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()

        return when {
            scheme == "sanatanam" -> parseSanatanamScheme(uri, host)
            (scheme == "https" || scheme == "http") && isSanatanamWebHost(host) -> parseWebUri(uri)
            else -> null
        }
    }

    private fun isSanatanamWebHost(host: String): Boolean {
        return host == "shrisanatanam.com" || host == "www.shrisanatanam.com"
    }

    private fun parseSanatanamScheme(uri: Uri, host: String): SanatanamDeepLinkTarget? {
        val rawPath = uri.path.orEmpty().trim('/')
        val segments = rawPath.split('/').filter { it.isNotBlank() }
        val lowerSegs = segments.map { it.lowercase(Locale.ROOT) }
        val postIdFromQuery = extractPostIdFromQuery(uri)
        val userFromQuery = cleanUsername(
            uri.getQueryParameter("user")
                ?: uri.getQueryParameter("username")
                ?: uri.getQueryParameter("author")
                ?: ""
        )

        return when (host) {
            "app", "home" -> SanatanamDeepLinkTarget.Home

            "feed" -> {
                if (postIdFromQuery > 0L || userFromQuery.isNotBlank()) {
                    SanatanamDeepLinkTarget.SangamPostOrUser(
                        postId = postIdFromQuery,
                        username = userFromQuery,
                        originalUrl = buildSangamWebFallbackUrl(postIdFromQuery, userFromQuery)
                    )
                } else {
                    val seg0PostId = segments.firstOrNull()?.toLongOrNull() ?: 0L
                    if (seg0PostId > 0L) {
                        SanatanamDeepLinkTarget.SangamPostOrUser(
                            postId = seg0PostId,
                            originalUrl = buildSangamWebFallbackUrl(seg0PostId, "")
                        )
                    } else {
                        SanatanamDeepLinkTarget.Feed
                    }
                }
            }

            "granthalay" -> {
                val target = GranthalayPinStore.extractBookTargetFromIntent(
                    Intent(Intent.ACTION_VIEW, uri)
                ) ?: BookPinLaunchTarget(url = PortalUrls.GRANTHALAY_DASHBOARD)
                SanatanamDeepLinkTarget.Granthalay(target)
            }

            "book" -> {
                val qSlug = uri.getQueryParameter("slug")?.trim().orEmpty()
                    .ifBlank { segments.firstOrNull().orEmpty() }
                val qId = uri.getQueryParameter("book_id")?.toIntOrNull()
                    ?: uri.getQueryParameter("id")?.toIntOrNull()
                    ?: 0
                val qUrl = uri.getQueryParameter("url")?.trim().orEmpty()
                val bookUrl = when {
                    qUrl.isNotBlank() -> GranthalayParsers.resolveGranthalayPageUrl(qUrl)
                    qSlug.isNotBlank() -> "${PortalUrls.GRANTHALAY_INDEX}$qSlug"
                    qId > 0 -> "${PortalUrls.GRANTHALAY_INDEX}book.php?id=$qId"
                    else -> PortalUrls.GRANTHALAY_DASHBOARD
                }
                SanatanamDeepLinkTarget.Granthalay(
                    BookPinLaunchTarget(
                        url = bookUrl,
                        openReaderDirectly = uri.getQueryParameter("open_reader") == "1"
                    )
                )
            }

            "sangam" -> parseSangamSubpath(segments, lowerSegs, postIdFromQuery, userFromQuery, uri)

            "drishyam" -> SanatanamDeepLinkTarget.Drishyam

            "shruti" -> SanatanamDeepLinkTarget.Shruti

            "vedic-astrology", "astrology", "astro" -> SanatanamDeepLinkTarget.VedicAstrology

            "search" -> SanatanamDeepLinkTarget.Search

            "login" -> SanatanamDeepLinkTarget.Login

            "register" -> {
                val form = when {
                    lowerSegs.any { it.contains("samiti") } -> RegisterDeepLinkForm.SAMITI
                    lowerSegs.any { it.contains("sanatanam") } -> RegisterDeepLinkForm.SANATANAM
                    else -> RegisterDeepLinkForm.HUB
                }
                val ref = uri.getQueryParameter("ref")?.trim().orEmpty()
                SanatanamDeepLinkTarget.Register(form = form, referralCode = ref)
            }

            "dashboard" -> SanatanamDeepLinkTarget.Dashboard

            "post" -> {
                val segId = segments.firstOrNull()?.toLongOrNull()
                    ?: extractPostIdFromPath(rawPath)
                val resolvedId = if (postIdFromQuery > 0L) postIdFromQuery else segId
                if (resolvedId > 0L || userFromQuery.isNotBlank()) {
                    SanatanamDeepLinkTarget.SangamPostOrUser(
                        postId = resolvedId,
                        username = userFromQuery,
                        originalUrl = buildSangamWebFallbackUrl(resolvedId, userFromQuery)
                    )
                } else {
                    SanatanamDeepLinkTarget.Feed
                }
            }

            "user" -> {
                val segUser = cleanUsername(segments.firstOrNull().orEmpty())
                val resolvedUser = userFromQuery.ifBlank { segUser }
                if (resolvedUser.isNotBlank() || postIdFromQuery > 0L) {
                    SanatanamDeepLinkTarget.SangamPostOrUser(
                        postId = postIdFromQuery,
                        username = resolvedUser,
                        originalUrl = buildSangamWebFallbackUrl(postIdFromQuery, resolvedUser)
                    )
                } else {
                    SanatanamDeepLinkTarget.SangamHome
                }
            }

            else -> null
        }
    }

    private fun parseWebUri(uri: Uri): SanatanamDeepLinkTarget? {
        val rawPath = uri.path.orEmpty().trim('/')
        val segments = rawPath.split('/').filter { it.isNotBlank() }
        val lowerSegs = segments.map { it.lowercase(Locale.ROOT) }
        val postIdFromQuery = extractPostIdFromQuery(uri)
        val userFromQuery = cleanUsername(
            uri.getQueryParameter("user")
                ?: uri.getQueryParameter("username")
                ?: uri.getQueryParameter("author")
                ?: ""
        )

        if (segments.isEmpty()) return SanatanamDeepLinkTarget.Home
        val first = lowerSegs[0]

        return when (first) {
            "index.php", "portal", "app" -> {
                val second = lowerSegs.getOrNull(1).orEmpty()
                when {
                    first == "portal" && (second == "dashboard" || second == "dashboard.php") ->
                        SanatanamDeepLinkTarget.Dashboard
                    else -> SanatanamDeepLinkTarget.Home
                }
            }

            "dashboard", "dashboard.php" -> SanatanamDeepLinkTarget.Dashboard

            "login", "login.php" -> SanatanamDeepLinkTarget.Login

            "register" -> {
                val sub = lowerSegs.getOrNull(1).orEmpty()
                val form = when {
                    sub.contains("samiti") -> RegisterDeepLinkForm.SAMITI
                    sub.contains("sanatanam") -> RegisterDeepLinkForm.SANATANAM
                    else -> RegisterDeepLinkForm.HUB
                }
                val ref = uri.getQueryParameter("ref")?.trim().orEmpty()
                SanatanamDeepLinkTarget.Register(form = form, referralCode = ref)
            }

            "library.php", "granthalay" -> {
                val target = GranthalayPinStore.extractBookTargetFromIntent(
                    Intent(Intent.ACTION_VIEW, uri)
                ) ?: BookPinLaunchTarget(url = PortalUrls.GRANTHALAY_DASHBOARD)
                SanatanamDeepLinkTarget.Granthalay(target)
            }

            "drishyam" -> SanatanamDeepLinkTarget.Drishyam

            "shruti" -> SanatanamDeepLinkTarget.Shruti

            "vedic-astrology-&-guidance", "vedic-astrology-%26-guidance", "astrology", "astro" ->
                SanatanamDeepLinkTarget.VedicAstrology

            "sangam" -> {
                val subSegs = segments.drop(1)
                val subLower = lowerSegs.drop(1)
                parseSangamSubpath(subSegs, subLower, postIdFromQuery, userFromQuery, uri)
            }

            else -> null
        }
    }

    private fun parseSangamSubpath(
        segments: List<String>,
        lowerSegs: List<String>,
        postIdFromQuery: Long,
        userFromQuery: String,
        uri: Uri
    ): SanatanamDeepLinkTarget {
        if (segments.isEmpty()) {
            return if (postIdFromQuery > 0L || userFromQuery.isNotBlank()) {
                SanatanamDeepLinkTarget.SangamPostOrUser(
                    postId = postIdFromQuery,
                    username = userFromQuery,
                    originalUrl = uri.toString()
                )
            } else {
                SanatanamDeepLinkTarget.SangamHome
            }
        }

        val first = lowerSegs[0]
        val second = lowerSegs.getOrNull(1).orEmpty()

        return when {
            first == "home" || first == "home.php" || first == "index" || first == "index.php" -> {
                if (postIdFromQuery > 0L || userFromQuery.isNotBlank()) {
                    SanatanamDeepLinkTarget.SangamPostOrUser(
                        postId = postIdFromQuery,
                        username = userFromQuery,
                        originalUrl = uri.toString()
                    )
                } else {
                    SanatanamDeepLinkTarget.SangamHome
                }
            }

            first == "feed" || first == "feed.php" -> {
                val pathPostId = extractPostIdFromPath(segments.drop(1).joinToString("/"))
                val resolvedId = if (postIdFromQuery > 0L) postIdFromQuery else pathPostId
                if (resolvedId > 0L || userFromQuery.isNotBlank()) {
                    SanatanamDeepLinkTarget.SangamPostOrUser(
                        postId = resolvedId,
                        username = userFromQuery,
                        originalUrl = uri.toString()
                    )
                } else {
                    SanatanamDeepLinkTarget.Feed
                }
            }

            first == "drishyam" -> SanatanamDeepLinkTarget.Drishyam

            first == "shruti" -> SanatanamDeepLinkTarget.Shruti

            first == "search" -> SanatanamDeepLinkTarget.Search

            first == "post" || first == "post.php" -> {
                val segId = segments.getOrNull(1)?.toLongOrNull()
                    ?: extractPostIdFromPath(segments.joinToString("/"))
                val resolvedId = if (postIdFromQuery > 0L) postIdFromQuery else segId
                if (resolvedId > 0L || userFromQuery.isNotBlank()) {
                    SanatanamDeepLinkTarget.SangamPostOrUser(
                        postId = resolvedId,
                        username = userFromQuery,
                        originalUrl = uri.toString()
                    )
                } else {
                    SanatanamDeepLinkTarget.Feed
                }
            }

            (first == "profile" || first == "user") && segments.size >= 2 -> {
                val username = cleanUsername(segments[1])
                val pathPostId = extractPostIdFromPath(segments.drop(2).joinToString("/"))
                val resolvedId = if (postIdFromQuery > 0L) postIdFromQuery else pathPostId
                if (username.isNotBlank() || resolvedId > 0L) {
                    SanatanamDeepLinkTarget.SangamPostOrUser(
                        postId = resolvedId,
                        username = username,
                        originalUrl = uri.toString()
                    )
                } else {
                    SanatanamDeepLinkTarget.SangamHome
                }
            }

            first !in RESERVED_SANGAM_SEGMENTS -> {
                val username = cleanUsername(segments[0])
                val tailPath = segments.drop(1).joinToString("/")
                val pathPostId = extractPostIdFromPath(tailPath)
                val resolvedId = if (postIdFromQuery > 0L) postIdFromQuery else pathPostId
                // e.g. /sangam/sachchidanand_ji/feed/post=5 OR /sangam/sachchidanand_ji
                SanatanamDeepLinkTarget.SangamPostOrUser(
                    postId = resolvedId,
                    username = username.ifBlank { userFromQuery },
                    originalUrl = uri.toString()
                )
            }

            second.isNotBlank() && first == "feed" -> {
                val pathPostId = extractPostIdFromPath(segments.drop(1).joinToString("/"))
                if (pathPostId > 0L) {
                    SanatanamDeepLinkTarget.SangamPostOrUser(
                        postId = pathPostId,
                        username = userFromQuery,
                        originalUrl = uri.toString()
                    )
                } else {
                    SanatanamDeepLinkTarget.Feed
                }
            }

            else -> SanatanamDeepLinkTarget.SangamHome
        }
    }

    private fun extractPostIdFromQuery(uri: Uri): Long {
        val raw = uri.getQueryParameter("post_id")
            ?: uri.getQueryParameter("post")
            ?: uri.getQueryParameter("id")
            ?: return 0L
        return raw.trim().toLongOrNull() ?: 0L
    }

    private fun extractPostIdFromPath(path: String): Long {
        if (path.isBlank()) return 0L
        val decoded = runCatching { URLDecoder.decode(path, "UTF-8") }.getOrDefault(path)
        val match = POST_PATH_REGEX.find(decoded) ?: return 0L
        return match.groupValues.getOrNull(1)?.toLongOrNull() ?: 0L
    }

    private fun cleanUsername(raw: String): String {
        return raw.trim().trimStart('@').substringBefore('?').substringBefore('#')
    }

    private fun buildSangamWebFallbackUrl(postId: Long, username: String): String {
        return when {
            username.isNotBlank() && postId > 0L ->
                "${PortalUrls.SANGAM}$username/feed/post=$postId"
            username.isNotBlank() ->
                "${PortalUrls.SANGAM}feed.php?user=$username"
            postId > 0L ->
                "${PortalUrls.SANGAM}post.php?id=$postId"
            else -> PortalUrls.SANGAM_FEED
        }
    }
}
