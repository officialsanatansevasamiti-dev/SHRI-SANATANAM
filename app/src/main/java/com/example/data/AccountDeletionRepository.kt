package com.example.data

import android.content.Context
import android.webkit.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale

data class AccountDeletionPageData(
    val csrfToken: String,
    val displayName: String = "",
    val username: String = "",
    val identity: String = "",
    val photoUrl: String = ""
)

data class AccountDeletionResult(
    val ok: Boolean,
    val deletedName: String = "",
    val deletedUsername: String = "",
    val errors: List<String> = emptyList(),
    val refreshedCsrfToken: String = "",
    val sessionExpired: Boolean = false
)

/**
 * Pure parsing and validation helpers mirroring https://shrisanatanam.com/delete.php.
 */
object AccountDeletionParser {

    fun validateInputs(
        password: String,
        confirmText: String,
        ackPermanent: Boolean
    ): List<String> {
        val errors = mutableListOf<String>()
        if (password.isBlank()) {
            errors.add("कृपया अपना वर्तमान पासवर्ड दर्ज करें।")
        }
        if (confirmText.trim().uppercase(Locale.ROOT) != "DELETE") {
            errors.add("पुष्टि के लिए बॉक्स में सही DELETE लिखें।")
        }
        if (!ackPermanent) {
            errors.add("कृपया स्थायी डिलीशन सहमति चेकबॉक्स को चिह्नित करें।")
        }
        return errors
    }

    fun extractCsrfToken(html: String): String {
        val inputRegex = Regex("""<input\b[^>]*>""", RegexOption.IGNORE_CASE)
        val nameRegex = Regex("""\bname\s*=\s*["']csrf_token["']""", RegexOption.IGNORE_CASE)
        val valueRegex = Regex("""\bvalue\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

        for (match in inputRegex.findAll(html)) {
            val tag = match.value
            if (nameRegex.containsMatchIn(tag)) {
                val value = valueRegex.find(tag)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                if (value.isNotEmpty()) {
                    return decodeHtmlEntities(value)
                }
            }
        }
        return ""
    }

    fun extractErrors(html: String): List<String> {
        val errBoxRegex = Regex(
            """<div\b[^>]*class\s*=\s*["'][^"']*\berr-box\b[^"']*["'][^>]*>(.*?)</div>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val block = errBoxRegex.find(html)?.groupValues?.getOrNull(1) ?: return emptyList()
        val liRegex = Regex(
            """<li\b[^>]*>(.*?)</li>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val results = mutableListOf<String>()
        for (match in liRegex.findAll(block)) {
            val cleaned = stripTagsAndDecode(match.groupValues[1])
            if (cleaned.isNotBlank()) {
                results.add(cleaned)
            }
        }
        if (results.isEmpty()) {
            val fallback = stripTagsAndDecode(block)
            if (fallback.isNotBlank()) {
                results.add(fallback)
            }
        }
        return results
    }

    fun isDeleteSuccessPage(html: String): Boolean {
        return html.contains("अकाउंट सफलतापूर्वक डिलीट हो गया", ignoreCase = true) ||
            html.contains("स्थायी रूप से हटा दिया गया है", ignoreCase = true)
    }

    fun isLoginRedirect(finalPath: String, html: String): Boolean {
        if (finalPath.contains("login.php", ignoreCase = true)) return true
        val looksLikeDeletePage = html.contains("csrf_token", ignoreCase = true) &&
            html.contains("ack_permanent", ignoreCase = true)
        if (looksLikeDeletePage || isDeleteSuccessPage(html)) return false
        return html.contains("ajax=login", ignoreCase = true) ||
            (html.contains("name=\"password\"", ignoreCase = true) &&
                !html.contains("confirm_text", ignoreCase = true))
    }

    fun extractDeletedUserSummary(html: String): Pair<String, String> {
        val strongMatch = Regex(
            """<strong>(.*?)</strong>\s*\(@([^)<]+)\)""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        ).find(html)
        if (strongMatch != null) {
            return stripTagsAndDecode(strongMatch.groupValues[1]) to
                stripTagsAndDecode(strongMatch.groupValues[2])
        }
        return "" to ""
    }

    fun extractUserCardInfo(html: String): Triple<String, String, String> {
        val name = Regex(
            """<div\b[^>]*class\s*=\s*["'][^"']*\bname\b[^"']*["'][^>]*>(.*?)</div>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        ).find(html)?.groupValues?.getOrNull(1)?.let(::stripTagsAndDecode).orEmpty()

        val meta = Regex(
            """<div\b[^>]*class\s*=\s*["'][^"']*\bmeta\b[^"']*["'][^>]*>(.*?)</div>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        ).find(html)?.groupValues?.getOrNull(1)?.let(::stripTagsAndDecode).orEmpty()

        val username = Regex("""@([A-Za-z0-9_.-]+)""").find(meta)?.groupValues?.getOrNull(1).orEmpty()
        val identity = Regex("""ID:\s*([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE)
            .find(meta)?.groupValues?.getOrNull(1).orEmpty()

        return Triple(name, username, identity)
    }

    private fun stripTagsAndDecode(raw: String): String {
        val withoutTags = raw.replace(Regex("""<[^>]+>"""), " ")
        return decodeHtmlEntities(withoutTags)
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    internal fun decodeHtmlEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .trim()
}

class AccountDeletionRepository(private val context: Context) {
    private val client: OkHttpClient = SanatanamNetworkClient.okHttpClient(context)

    suspend fun loadDeletePage(allowReauth: Boolean = true): Result<AccountDeletionPageData> =
        withContext(Dispatchers.IO) {
            fetchDeletePageBlocking(allowReauth)
        }

    private fun fetchDeletePageBlocking(allowReauth: Boolean): Result<AccountDeletionPageData> {
        val request = Request.Builder()
            .url(PortalUrls.DELETE_ACCOUNT)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                val finalPath = response.request.url.encodedPath
                val html = response.body?.string().orEmpty()

                if (AccountDeletionParser.isLoginRedirect(finalPath, html)) {
                    if (allowReauth && SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                        return fetchDeletePageBlocking(allowReauth = false)
                    }
                    throw IllegalStateException("SESSION_EXPIRED")
                }

                val csrfToken = AccountDeletionParser.extractCsrfToken(html)
                if (csrfToken.isBlank()) {
                    throw IllegalStateException("CSRF_MISSING")
                }

                val (name, username, identity) = AccountDeletionParser.extractUserCardInfo(html)
                AccountDeletionPageData(
                    csrfToken = csrfToken,
                    displayName = name,
                    username = username,
                    identity = identity
                )
            }
        }
    }

    suspend fun submitAccountDeletion(
        password: String,
        confirmText: String,
        ackPermanent: Boolean,
        currentCsrfToken: String = "",
        fallbackDisplayName: String = "",
        fallbackUsername: String = ""
    ): AccountDeletionResult = withContext(Dispatchers.IO) {
        val validationErrors = AccountDeletionParser.validateInputs(
            password = password,
            confirmText = confirmText,
            ackPermanent = ackPermanent
        )
        if (validationErrors.isNotEmpty()) {
            return@withContext AccountDeletionResult(
                ok = false,
                errors = validationErrors,
                refreshedCsrfToken = currentCsrfToken
            )
        }

        val csrfToken = if (currentCsrfToken.isNotBlank()) {
            currentCsrfToken
        } else {
            val loaded = fetchDeletePageBlocking(allowReauth = true)
            loaded.getOrNull()?.csrfToken ?: run {
                val isExpired = loaded.exceptionOrNull()?.message == "SESSION_EXPIRED"
                return@withContext AccountDeletionResult(
                    ok = false,
                    errors = listOf(
                        if (isExpired) {
                            "आपका सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"
                        } else {
                            "सुरक्षा टोकन लोड नहीं हो सका। कृपया इंटरनेट जाँचकर पुनः प्रयास करें।"
                        }
                    ),
                    sessionExpired = isExpired
                )
            }
        }

        val formBody = FormBody.Builder()
            .add("csrf_token", csrfToken)
            .add("password", password)
            .add("confirm_text", confirmText.trim())
            .add("ack_permanent", "1")
            .build()

        val request = Request.Builder()
            .url(PortalUrls.DELETE_ACCOUNT)
            .post(formBody)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Referer", PortalUrls.DELETE_ACCOUNT)
            .header("Origin", PortalUrls.BASE_URL)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val finalPath = response.request.url.encodedPath
                val html = response.body?.string().orEmpty()

                if (AccountDeletionParser.isDeleteSuccessPage(html)) {
                    clearAllLocalAuthData()
                    val (parsedName, parsedUser) = AccountDeletionParser.extractDeletedUserSummary(html)
                    return@use AccountDeletionResult(
                        ok = true,
                        deletedName = parsedName.ifBlank { fallbackDisplayName },
                        deletedUsername = parsedUser.ifBlank { fallbackUsername }
                    )
                }

                if (AccountDeletionParser.isLoginRedirect(finalPath, html)) {
                    return@use AccountDeletionResult(
                        ok = false,
                        errors = listOf("आपका सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"),
                        sessionExpired = true
                    )
                }

                val errors = AccountDeletionParser.extractErrors(html)
                val nextCsrf = AccountDeletionParser.extractCsrfToken(html).ifBlank { csrfToken }
                AccountDeletionResult(
                    ok = false,
                    errors = errors.ifEmpty {
                        listOf("अकाउंट डिलीट नहीं हो सका (${response.code})। कृपया पुनः प्रयास करें।")
                    },
                    refreshedCsrfToken = nextCsrf
                )
            }
        }.getOrElse { ex ->
            AccountDeletionResult(
                ok = false,
                errors = listOf(
                    ex.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "नेटवर्क त्रुटि। कृपया इंटरनेट कनेक्शन जाँचें और पुनः प्रयास करें।"
                ),
                refreshedCsrfToken = csrfToken
            )
        }
    }

    private fun clearAllLocalAuthData() {
        val nextActive = runCatching {
            AccountVault.removeActiveAccountOnLogout(context)
        }.getOrNull()
        if (nextActive == null) {
            runCatching {
                SanatanamNetworkClient.prefs(context).edit()
                    .remove("remembered_identifier")
                    .remove("last_identifier")
                    .remove("remember_checked")
                    .apply()
            }
            runCatching {
                val cm = CookieManager.getInstance()
                cm.removeAllCookies(null)
                cm.flush()
            }
        }
    }
}
